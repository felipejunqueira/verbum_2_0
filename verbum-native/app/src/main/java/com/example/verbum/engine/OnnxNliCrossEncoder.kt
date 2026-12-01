package com.example.verbum.engine

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import com.example.verbum.model.NliProbabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.lang.ref.SoftReference
import java.nio.LongBuffer
import java.util.Locale
import kotlin.math.exp

/**
 * Estado de aquecimento (pre-warming) da sessão ONNX do Cross-Encoder NLI.
 */
enum class NliWarmupState {
    IDLE,
    LOADING,
    READY,
    UNAVAILABLE
}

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
                    val label = m.groupValues[2].lowercase(Locale.US)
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
 * Perfil de arquitetura NLI detectado dinamicamente a partir de `config.json` (`model_type`),
 * nome do arquivo `.onnx` e família do tokenizador carregado.
 */
data class NliModelProfile(
    val architecture: String = ARCH_MINILM,
    val recommendedEntailmentThreshold: Float = DEFAULT_MINILM_ENTAILMENT_THRESHOLD,
    val isQuantizedInt8: Boolean = false
) {
    companion object {
        const val ARCH_MINILM = "minilm"
        const val ARCH_MDEBERTA = "mdeberta"
        const val DEFAULT_MINILM_ENTAILMENT_THRESHOLD = 0.50f
        const val DEFAULT_MDEBERTA_FP16_ENTAILMENT_THRESHOLD = 0.50f
        const val DEFAULT_MDEBERTA_INT8_ENTAILMENT_THRESHOLD = 0.65f

        private val MODEL_TYPE_REGEX = Regex("\"model_type\"\\s*:\\s*\"([^\"]+)\"")

        fun detect(
            configFile: File?,
            modelPath: String? = null,
            tokenizerFamily: String? = null
        ): NliModelProfile {
            val modelType = configFile?.takeIf { it.exists() }?.let { file ->
                runCatching {
                    val text = file.readText(Charsets.UTF_8)
                    MODEL_TYPE_REGEX.find(text)?.groupValues?.get(1)?.lowercase(Locale.US)
                }.getOrNull()
            }
            val fileName = modelPath?.let { File(it).name.lowercase(Locale.US) }.orEmpty()
            val isMdeberta = (modelType?.contains("deberta") == true) ||
                fileName.contains("deberta") ||
                fileName.contains("selective_matmul") ||
                tokenizerFamily == SentencePieceUnigramTokenizer.FAMILY_DEBERTA_V3
            val isInt8 = fileName.contains("int8") ||
                fileName.contains("uint8") ||
                fileName.contains("quant")

            return if (isMdeberta) {
                NliModelProfile(
                    architecture = ARCH_MDEBERTA,
                    recommendedEntailmentThreshold = if (isInt8) {
                        DEFAULT_MDEBERTA_INT8_ENTAILMENT_THRESHOLD
                    } else {
                        DEFAULT_MDEBERTA_FP16_ENTAILMENT_THRESHOLD
                    },
                    isQuantizedInt8 = isInt8
                )
            } else {
                NliModelProfile(
                    architecture = ARCH_MINILM,
                    recommendedEntailmentThreshold = DEFAULT_MINILM_ENTAILMENT_THRESHOLD,
                    isQuantizedInt8 = isInt8
                )
            }
        }
    }
}

/**
 * Implementação real on-device do Cross-Encoder NLI via ONNX Runtime Mobile (FP16 / Selective INT8).
 * Suporta dinamicamente `MiniLMv2` (XLM-R) e `mDeBERTa-v3` (DeBERTa-v2) na CPU em milissegundos,
 * com carregamento sob demanda e `close()` imediato suportado pelo [NeuroSymbolicMemoryManager].
 */
class OnnxNliCrossEncoder(
    private val context: Context? = null,
    private val explicitBundle: ModelFileManager.NliBundlePaths? = null
) : NliCrossEncoder {

    override val engineName: String
        get() = when {
            loadedProfile.architecture == NliModelProfile.ARCH_MDEBERTA && loadedProfile.isQuantizedInt8 ->
                "Cross-Encoder NLI (mDeBERTa-v3 INT8)"
            loadedProfile.architecture == NliModelProfile.ARCH_MDEBERTA ->
                "Cross-Encoder NLI (mDeBERTa-v3 FP16)"
            else -> "Cross-Encoder NLI (ONNX FP16)"
        }

    private val lock = Any()
    private var ortEnv: OrtEnvironment? = null
    private var ortSession: OrtSession? = null
    private var tokenizerRef: SoftReference<SentencePieceUnigramTokenizer>? = null
    private var loadedTokenizerPath: String? = null
    private var labelMapping: NliLabelMapping = NliLabelMapping()
    private var loadedModelPath: String? = null
    private var acceptsInputIds: Boolean = true
    private var acceptsAttentionMask: Boolean = true
    private var acceptsTokenTypeIds: Boolean = false

    @Volatile
    var loadedProfile: NliModelProfile = NliModelProfile()
        private set

    val loadedArchitecture: String
        get() = loadedProfile.architecture

    val recommendedEntailmentThreshold: Float
        get() = loadedProfile.recommendedEntailmentThreshold

    private val _warmupState = MutableStateFlow(NliWarmupState.IDLE)
    val warmupState: StateFlow<NliWarmupState> = _warmupState.asStateFlow()

    @Volatile
    var lastTokenizerLoadMs: Long = 0L
        private set

    @Volatile
    var lastSessionLoadMs: Long = 0L
        private set

    @Volatile
    var lastInferenceCallCount: Int = 0
        private set

    fun resetBatchMetrics() {
        lastTokenizerLoadMs = 0L
        lastSessionLoadMs = 0L
        lastInferenceCallCount = 0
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

    fun isLoaded(): Boolean = synchronized(lock) {
        val bundle = resolveBundle() ?: return false
        val cachedTok = tokenizerRef?.get()?.takeIf { loadedTokenizerPath == bundle.tokenizerPath }
        ortSession != null && cachedTok != null && loadedModelPath == bundle.modelPath
    }

    suspend fun warmUp(): Boolean {
        if (isLoaded()) {
            _warmupState.value = NliWarmupState.READY
            return true
        }
        if (!isReady()) {
            _warmupState.value = NliWarmupState.UNAVAILABLE
            return false
        }
        _warmupState.value = NliWarmupState.LOADING
        val loaded = withContext(Dispatchers.Default) {
            ensureLoaded()
        }
        _warmupState.value = if (loaded) NliWarmupState.READY else NliWarmupState.UNAVAILABLE
        return loaded
    }

    private fun ensureLoaded(): Boolean {
        val bundle = resolveBundle() ?: return false
        synchronized(lock) {
            val cachedTok = tokenizerRef?.get()?.takeIf { loadedTokenizerPath == bundle.tokenizerPath }
            if (ortSession != null && cachedTok != null && loadedModelPath == bundle.modelPath) {
                _warmupState.value = NliWarmupState.READY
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
                    val threads = Runtime.getRuntime().availableProcessors().coerceIn(1, 4)
                    setIntraOpNumThreads(threads)
                    setInterOpNumThreads(1)
                }
                val session = env.createSession(bundle.modelPath, opts)
                lastSessionLoadMs += (System.nanoTime() - sessStart) / 1_000_000L

                val configFile = bundle.configPath?.let(::File)
                val mapping = NliLabelMapping.fromConfigJson(configFile)
                val profile = NliModelProfile.detect(
                    configFile = configFile,
                    modelPath = bundle.modelPath,
                    tokenizerFamily = tok.modelFamily
                )
                val inputNames = session.inputNames

                ortEnv = env
                ortSession = session
                labelMapping = mapping
                loadedProfile = profile
                loadedModelPath = bundle.modelPath
                acceptsInputIds = inputNames.contains("input_ids")
                acceptsAttentionMask = inputNames.contains("attention_mask")
                acceptsTokenTypeIds = inputNames.contains("token_type_ids")
                val success = tok.vocabSize > 0
                if (success) {
                    _warmupState.value = NliWarmupState.READY
                } else {
                    closeSessionInternal()
                }
                success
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

                lastInferenceCallCount++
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
            if (_warmupState.value == NliWarmupState.READY) {
                _warmupState.value = if (isReady()) NliWarmupState.IDLE else NliWarmupState.UNAVAILABLE
            }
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
