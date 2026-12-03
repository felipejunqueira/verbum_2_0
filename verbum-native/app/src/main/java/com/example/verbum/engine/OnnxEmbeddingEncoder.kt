package com.example.verbum.engine

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import java.io.Closeable
import java.io.File
import java.lang.ref.SoftReference
import java.nio.LongBuffer
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Contrato para codificação semântica densa on-device (Bi-Encoder).
 */
interface DenseEmbeddingEncoder : Closeable {
    val engineName: String
    val isAvailable: Boolean
    val embeddingDim: Int

    fun encodeQuery(text: String): FloatArray?
    fun encodePassage(text: String): FloatArray?
    fun encodeRaw(prefixedText: String): FloatArray?
}

/**
 * Codificador denso on-device via ONNX Runtime Mobile para `intfloat/multilingual-e5-small` INT8
 * (`emb_e5_small_int8.onnx` + `emb_e5_tokenizer.json` + `emb_e5_config.json`).
 *
 * - Usa [SentencePieceUnigramTokenizer.encodeSingle] com prefixos E5 (`"query: "` / `"passage: "`).
 * - Alimenta dinamicamente `input_ids`, `attention_mask` e `token_type_ids` (obrigatório no grafo E5).
 * - Aplica Mean Pooling ponderado pela `attention_mask` sobre `last_hidden_state` e normalização L2.
 * - Implementa [Closeable] para descarregamento imediato pelo Guardião de Memória ([NeuroSymbolicMemoryManager]).
 */
class OnnxEmbeddingEncoder(
    private val context: Context? = null,
    private val explicitBundle: ModelFileManager.EmbeddingBundlePaths? = null
) : DenseEmbeddingEncoder {

    override val engineName: String = "Bi-Encoder E5-Small INT8 (ONNX)"

    private val lock = Any()
    private var ortEnv: OrtEnvironment? = null
    private var ortSession: OrtSession? = null
    private var tokenizerRef: SoftReference<SentencePieceUnigramTokenizer>? = null
    private var loadedTokenizerPath: String? = null
    private var loadedModelPath: String? = null
    private var acceptsInputIds: Boolean = true
    private var acceptsAttentionMask: Boolean = true
    private var acceptsTokenTypeIds: Boolean = true
    private var maxSeqLength: Int = DEFAULT_MAX_SEQ_LENGTH

    @Volatile
    override var embeddingDim: Int = DEFAULT_EMBEDDING_DIM
        private set

    private fun resolveBundle(): ModelFileManager.EmbeddingBundlePaths? {
        if (explicitBundle != null) {
            val m = File(explicitBundle.modelPath)
            val t = File(explicitBundle.tokenizerPath)
            if (m.exists() && m.length() > 0 && t.exists() && t.length() > 0) return explicitBundle
        }
        return context?.let { runCatching { ModelFileManager.getEmbeddingBundlePaths(it) }.getOrNull() }
    }

    override val isAvailable: Boolean
        get() = resolveBundle() != null

    fun isLoaded(): Boolean = synchronized(lock) {
        val bundle = resolveBundle() ?: return false
        val cachedTok = tokenizerRef?.get()?.takeIf { loadedTokenizerPath == bundle.tokenizerPath }
        ortSession != null && cachedTok != null && loadedModelPath == bundle.modelPath
    }

    private fun ensureLoaded(): Boolean {
        val bundle = resolveBundle() ?: return false
        synchronized(lock) {
            val cachedTok = tokenizerRef?.get()?.takeIf { loadedTokenizerPath == bundle.tokenizerPath }
            if (ortSession != null && cachedTok != null && loadedModelPath == bundle.modelPath) {
                return true
            }
            closeSessionInternal()
            return runCatching {
                val tok = cachedTok ?: SentencePieceUnigramTokenizer.fromTokenizerJson(File(bundle.tokenizerPath)).also {
                    tokenizerRef = SoftReference(it)
                    loadedTokenizerPath = bundle.tokenizerPath
                }

                val env = OrtEnvironment.getEnvironment()
                val opts = OrtSession.SessionOptions().apply {
                    setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
                    val threads = Runtime.getRuntime().availableProcessors().coerceIn(1, 4)
                    setIntraOpNumThreads(threads)
                    setInterOpNumThreads(1)
                }
                val session = env.createSession(bundle.modelPath, opts)
                val inputNames = session.inputNames

                bundle.configPath?.let(::File)?.takeIf { it.exists() }?.let { cfg ->
                    val txt = runCatching { cfg.readText(Charsets.UTF_8) }.getOrNull().orEmpty()
                    Regex("\"hidden_size\"\\s*:\\s*(\\d+)").find(txt)?.groupValues?.get(1)?.toIntOrNull()?.let {
                        if (it > 0) embeddingDim = it
                    }
                    Regex("\"max_position_embeddings\"\\s*:\\s*(\\d+)").find(txt)?.groupValues?.get(1)?.toIntOrNull()?.let {
                        if (it in 64..512) maxSeqLength = it
                    }
                }

                ortEnv = env
                ortSession = session
                loadedModelPath = bundle.modelPath
                acceptsInputIds = inputNames.contains("input_ids")
                acceptsAttentionMask = inputNames.contains("attention_mask")
                acceptsTokenTypeIds = inputNames.contains("token_type_ids")
                tok.vocabSize > 0
            }.getOrElse {
                closeSessionInternal()
                false
            }
        }
    }

    override fun encodeQuery(text: String): FloatArray? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null
        return encodeRaw("query: $trimmed")
    }

    override fun encodePassage(text: String): FloatArray? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null
        return encodeRaw("passage: $trimmed")
    }

    override fun encodeRaw(prefixedText: String): FloatArray? {
        if (prefixedText.isBlank() || !ensureLoaded()) return null
        synchronized(lock) {
            val env = ortEnv ?: return null
            val session = ortSession ?: return null
            val tok = tokenizerRef?.get() ?: return null

            val encoded = tok.encodeSingle(prefixedText, maxSeqLength)
            val seqLen = encoded.inputIds.size
            if (seqLen == 0) return null
            val shape = longArrayOf(1L, seqLen.toLong())

            var idsTensor: OnnxTensor? = null
            var maskTensor: OnnxTensor? = null
            var typeTensor: OnnxTensor? = null

            return try {
                val inputs = HashMap<String, OnnxTensor>(3)
                if (acceptsInputIds) {
                    idsTensor = OnnxTensor.createTensor(env, LongBuffer.wrap(encoded.inputIds), shape)
                    inputs["input_ids"] = idsTensor
                }
                if (acceptsAttentionMask) {
                    maskTensor = OnnxTensor.createTensor(env, LongBuffer.wrap(encoded.attentionMask), shape)
                    inputs["attention_mask"] = maskTensor
                }
                if (acceptsTokenTypeIds) {
                    typeTensor = OnnxTensor.createTensor(env, LongBuffer.wrap(encoded.tokenTypeIds), shape)
                    inputs["token_type_ids"] = typeTensor
                }

                session.run(inputs).use { results ->
                    val firstOutput = results[0]
                    if (firstOutput is OnnxTensor) {
                        val infoShape = firstOutput.info.shape
                        val buffer = firstOutput.floatBuffer
                        if (buffer != null && infoShape.size == 3) {
                            val outSeq = infoShape[1].toInt()
                            val outDim = infoShape[2].toInt()
                            embeddingDim = outDim
                            val flat = FloatArray(buffer.remaining())
                            buffer.get(flat)
                            return@use meanPoolAndNormalize(flat, outSeq, outDim, encoded.attentionMask)
                        }
                    }
                    extractFromNestedArray(firstOutput.value, encoded.attentionMask)
                }
            } catch (_: Throwable) {
                null
            } finally {
                runCatching { idsTensor?.close() }
                runCatching { maskTensor?.close() }
                runCatching { typeTensor?.close() }
            }
        }
    }

    private fun extractFromNestedArray(raw: Any?, attentionMask: LongArray): FloatArray? {
        val outer = raw as? Array<*> ?: return null
        val firstBatch = outer.firstOrNull() ?: return null
        if (firstBatch is FloatArray) {
            return l2Normalize(firstBatch)
        }
        val tokenRows = firstBatch as? Array<*> ?: return null
        val seqLen = tokenRows.size
        if (seqLen == 0) return null
        val firstVec = tokenRows.firstOrNull() as? FloatArray ?: return null
        val dim = firstVec.size
        embeddingDim = dim
        val pooled = FloatArray(dim)
        var validCount = 0f
        for (t in 0 until seqLen) {
            val maskVal = if (t < attentionMask.size) attentionMask[t] else 1L
            if (maskVal <= 0L) continue
            val row = tokenRows[t] as? FloatArray ?: continue
            validCount += 1f
            for (d in 0 until dim) {
                pooled[d] += row[d]
            }
        }
        val denom = validCount.coerceAtLeast(1f)
        for (d in 0 until dim) {
            pooled[d] /= denom
        }
        return l2Normalize(pooled)
    }

    override fun close() {
        synchronized(lock) {
            closeSessionInternal()
        }
    }

    private fun closeSessionInternal() {
        runCatching { ortSession?.close() }
        ortSession = null
        loadedModelPath = null
    }

    companion object {
        const val DEFAULT_EMBEDDING_DIM = 384
        const val DEFAULT_MAX_SEQ_LENGTH = 512

        fun meanPoolAndNormalize(
            flatHiddenState: FloatArray,
            seqLen: Int,
            dim: Int,
            attentionMask: LongArray
        ): FloatArray {
            if (seqLen <= 0 || dim <= 0 || flatHiddenState.size < seqLen * dim) {
                return FloatArray(dim.coerceAtLeast(0))
            }
            val pooled = FloatArray(dim)
            var validTokens = 0f
            for (t in 0 until seqLen) {
                val mask = if (t < attentionMask.size) attentionMask[t] else 1L
                if (mask <= 0L) continue
                validTokens += 1f
                val offset = t * dim
                for (d in 0 until dim) {
                    pooled[d] += flatHiddenState[offset + d]
                }
            }
            val denom = validTokens.coerceAtLeast(1f)
            for (d in 0 until dim) {
                pooled[d] /= denom
            }
            return l2Normalize(pooled)
        }

        fun l2Normalize(vec: FloatArray): FloatArray {
            var sumSq = 0.0
            for (v in vec) {
                sumSq += v.toDouble() * v.toDouble()
            }
            val norm = sqrt(sumSq).coerceAtLeast(1e-12)
            return FloatArray(vec.size) { i -> (vec[i].toDouble() / norm).toFloat() }
        }

        fun quantizeInt8(vec: FloatArray): ByteArray =
            ByteArray(vec.size) { i ->
                (vec[i].coerceIn(-1f, 1f) * 127f).roundToInt().coerceIn(-127, 127).toByte()
            }

        fun cosineSimilarityInt8(q: ByteArray, d: ByteArray): Float {
            if (q.isEmpty() || q.size != d.size) return 0f
            var dot = 0
            for (i in q.indices) {
                dot += q[i].toInt() * d[i].toInt()
            }
            return (dot.toFloat() / (127f * 127f)).coerceIn(-1f, 1f)
        }

        fun cosineSimilarityFloat(a: FloatArray, b: FloatArray): Float {
            if (a.isEmpty() || a.size != b.size) return 0f
            var dot = 0.0
            var na = 0.0
            var nb = 0.0
            for (i in a.indices) {
                val av = a[i].toDouble()
                val bv = b[i].toDouble()
                dot += av * bv
                na += av * av
                nb += bv * bv
            }
            val denom = (sqrt(na) * sqrt(nb)).coerceAtLeast(1e-12)
            return (dot / denom).toFloat().coerceIn(-1f, 1f)
        }
    }
}
