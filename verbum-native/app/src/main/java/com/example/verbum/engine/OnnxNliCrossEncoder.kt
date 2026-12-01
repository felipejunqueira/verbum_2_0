package com.example.verbum.engine

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import com.example.verbum.model.NliProbabilities
import java.io.File
import java.lang.ref.SoftReference
import java.nio.LongBuffer
import kotlin.math.exp

/**
 * Mapeamento dinâmico de índices do cabeçalho NLI lido de `config.json`.
 * Corrige o bug clássico de inversão de índices entre modelos MNLI/XNLI:
 * em `MoritzLaurer/multilingual-MiniLMv2-L6-mnli-xnli` e `mDeBERTa-v3-base-xnli-multilingual-nli-2mil7`,
 * o mapeamento real é `{0: entailment, 1: neutral, 2: contradiction}`.
 */
data class NliLabelMapping(
    val entailmentIdx: Int = 0,
    val neutralIdx: Int = 1,
    val contradictionIdx: Int = 2
) {
    companion object {
        fun fromConfigJson(configFile: File?): NliLabelMapping {
            if (configFile == null || !configFile.exists()) return NliLabelMapping()
            return runCatching {
                val text = configFile.readText(Charsets.UTF_8)
                val id2labelIdx = text.indexOf("\"id2label\"")
                if (id2labelIdx < 0) return NliLabelMapping()
                val startBrace = text.indexOf('{', id2labelIdx)
                val endBrace = text.indexOf('}', startBrace)
                if (startBrace < 0 || endBrace < 0) return NliLabelMapping()
                val section = text.substring(startBrace, endBrace + 1)

                var ent = 0
                var neu = 1
                var con = 2
                Regex("\"(\\d+)\"\\s*:\\s*\"([^\"]+)\"").findAll(section).forEach { m ->
                    val idx = m.groupValues[1].toIntOrNull() ?: return@forEach
                    val label = m.groupValues[2].lowercase()
                    when {
                        label.contains("entail") -> ent = idx
                        label.contains("neutral") -> neu = idx
                        label.contains("contra") -> con = idx
                    }
                }
                NliLabelMapping(ent, neu, con)
            }.getOrElse { NliLabelMapping() }
        }
    }
}

/**
 * Implementação real on-device do Cross-Encoder NLI via ONNX Runtime Mobile (INT8).
 * Executa pares `[<s> Resposta_Aluno </s> </s> Proposicao_Atomica </s>]` na CPU em milissegundos,
 * com carregamento sob demanda e `close()` imediato suportado pelo [NeuroSymbolicMemoryManager].
 */
class OnnxNliCrossEncoder(
    private val context: Context? = null,
    private val explicitBundle: ModelFileManager.NliBundlePaths? = null
) : NliCrossEncoder {

    override val engineName: String = "Cross-Encoder NLI (ONNX FP16)"

    private val lock = Any()
    private var ortEnv: OrtEnvironment? = null
    private var ortSession: OrtSession? = null
    private var tokenizerRef: SoftReference<SentencePieceUnigramTokenizer>? = null
    private var loadedTokenizerPath: String? = null
    private var labelMapping: NliLabelMapping = NliLabelMapping()
    private var loadedModelPath: String? = null
    private var acceptsTokenTypeIds: Boolean = false

    @Volatile
    var lastTokenizerLoadMs: Long = 0L
        private set

    @Volatile
    var lastSessionLoadMs: Long = 0L
        private set

    fun resetBatchMetrics() {
        lastTokenizerLoadMs = 0L
        lastSessionLoadMs = 0L
    }

    private fun resolveBundle(): ModelFileManager.NliBundlePaths? {
        if (explicitBundle != null) {
            val m = File(explicitBundle.modelPath)
            val t = File(explicitBundle.tokenizerPath)
            if (m.exists() && m.length() > 0 && t.exists() && t.length() > 0) return explicitBundle
        }
        return context?.let { runCatching { ModelFileManager.getNliBundlePaths(it) }.getOrNull() }
    }

    override fun isReady(): Boolean = resolveBundle() != null

    private fun ensureLoaded(): Boolean {
        val bundle = resolveBundle() ?: return false
        synchronized(lock) {
            val cachedTok = tokenizerRef?.get()?.takeIf { loadedTokenizerPath == bundle.tokenizerPath }
            if (ortSession != null && cachedTok != null && loadedModelPath == bundle.modelPath) {
                return true
            }
            closeSessionInternal()
            return runCatching {
                val tokStart = System.nanoTime()
                val tok = cachedTok ?: SentencePieceUnigramTokenizer.fromTokenizerJson(File(bundle.tokenizerPath)).also {
                    tokenizerRef = SoftReference(it)
                    loadedTokenizerPath = bundle.tokenizerPath
                }
                if (cachedTok == null) {
                    lastTokenizerLoadMs += (System.nanoTime() - tokStart) / 1_000_000L
                }

                val sessStart = System.nanoTime()
                val env = OrtEnvironment.getEnvironment()
                val opts = OrtSession.SessionOptions().apply {
                    setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
                    val threads = Runtime.getRuntime().availableProcessors().coerceIn(2, 4)
                    setIntraOpNumThreads(threads)
                }
                val session = env.createSession(bundle.modelPath, opts)
                lastSessionLoadMs += (System.nanoTime() - sessStart) / 1_000_000L

                val mapping = NliLabelMapping.fromConfigJson(bundle.configPath?.let(::File))

                ortEnv = env
                ortSession = session
                labelMapping = mapping
                loadedModelPath = bundle.modelPath
                acceptsTokenTypeIds = session.inputNames.contains("token_type_ids")
                tok.vocabSize > 0
            }.getOrElse {
                closeSessionInternal()
                false
            }
        }
    }

    override fun scorePair(premise: String, hypothesis: String): NliProbabilities? {
        if (!ensureLoaded()) return null
        synchronized(lock) {
            val env = ortEnv ?: return null
            val session = ortSession ?: return null
            val tok = tokenizerRef?.get() ?: return null

            val encoded = tok.encodePair(premise, hypothesis, SentencePieceUnigramTokenizer.DEFAULT_MAX_LENGTH)
            val seqLen = encoded.inputIds.size.toLong()
            val shape = longArrayOf(1L, seqLen)

            var idsTensor: OnnxTensor? = null
            var maskTensor: OnnxTensor? = null
            var typeTensor: OnnxTensor? = null

            return try {
                idsTensor = OnnxTensor.createTensor(env, LongBuffer.wrap(encoded.inputIds), shape)
                maskTensor = OnnxTensor.createTensor(env, LongBuffer.wrap(encoded.attentionMask), shape)
                val inputs = HashMap<String, OnnxTensor>(3)
                inputs["input_ids"] = idsTensor
                inputs["attention_mask"] = maskTensor
                if (acceptsTokenTypeIds) {
                    val zeros = LongArray(encoded.inputIds.size)
                    typeTensor = OnnxTensor.createTensor(env, LongBuffer.wrap(zeros), shape)
                    inputs["token_type_ids"] = typeTensor
                }

                session.run(inputs).use { results ->
                    val rawValue = results[0].value
                    val logits = extractLogits(rawValue) ?: return null
                    logitsToProbabilities(logits, labelMapping)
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

    override fun close() {
        synchronized(lock) {
            closeSessionInternal()
        }
    }

    private fun closeSessionInternal() {
        runCatching { ortSession?.close() }
        ortSession = null
        loadedModelPath = null
        // O tokenizer permanece em SoftReference: evita re-parse de 250k peças entre questões,
        // mas é liberado automaticamente pelo GC do Android sob pressão de memória.
    }

    companion object {
        internal fun extractLogits(raw: Any?): FloatArray? = when (raw) {
            is Array<*> -> (raw.firstOrNull() as? FloatArray)
            is FloatArray -> raw
            else -> null
        }

        fun logitsToProbabilities(
            logits: FloatArray,
            mapping: NliLabelMapping = NliLabelMapping()
        ): NliProbabilities {
            if (logits.size < 3) return NliProbabilities(0f, 1f, 0f)
            val maxLogit = maxOf(logits[0], logits[1], logits[2]).toDouble()
            val e0 = exp(logits[0].toDouble() - maxLogit)
            val e1 = exp(logits[1].toDouble() - maxLogit)
            val e2 = exp(logits[2].toDouble() - maxLogit)
            val sum = (e0 + e1 + e2).coerceAtLeast(1e-12)
            val probs = floatArrayOf((e0 / sum).toFloat(), (e1 / sum).toFloat(), (e2 / sum).toFloat())
            return NliProbabilities(
                entailment = probs.getOrElse(mapping.entailmentIdx) { 0f },
                neutral = probs.getOrElse(mapping.neutralIdx) { 0f },
                contradiction = probs.getOrElse(mapping.contradictionIdx) { 0f }
            )
        }
    }
}
