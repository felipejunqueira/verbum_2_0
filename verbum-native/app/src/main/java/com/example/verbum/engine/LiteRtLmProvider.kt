package com.example.verbum.engine

import android.content.Context
import android.util.Log
import com.example.verbum.model.TheologicalConcept
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Content
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.Message
import com.google.ai.edge.litertlm.SamplerConfig
import com.google.ai.edge.litertlm.ThinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.withContext
import java.io.Closeable
import java.io.File
import java.util.Locale

/**
 * Provedor de Inferência Local moderno usando Google LiteRT-LM (`.litertlm`: LFM2.5, Qwen3.5, LFM3, Gemma).
 *
 * Garantias de engenharia mobile:
 * 1. Executa `Engine.initialize()` e inferência exclusivamente em dispatcher sequencial de background
 *    (`Dispatchers.IO.limitedParallelism(1)`), nunca na Main Thread.
 * 2. Lifecycle estrito: instancia um `Engine` fresco por avaliação/conversa e fecha no `finally` apenas
 *    se `initialize()` concluir com sucesso (evita double-close, vazamento de estado recorrente/convolucional
 *    em modelos híbridos LFM2.5/Qwen3.5/LFM3 e libera RAM nativa imediatamente).
 * 3. Template de chat nativo embutido no `.litertlm` via `ConversationConfig(systemInstruction)` + `Message`,
 *    sem tags `<start_of_turn>` hardcoded.
 * 4. Canal de pensamento (`ThinkingConfig(enableThinking = false)` + `extraContext["enable_thinking"] = false`)
 *    explicitamente desativado na realização de superfície (micro-feedback de 2–3 frases).
 * 5. Backend CPU padrão em Tier 1 (`<= 4 GB RAM`), com GPU opcional + fallback automático para CPU em Tier 2/3.
 */
class LiteRtLmProvider(
    private val context: Context,
    private val explicitModelPath: String? = null,
    private val hardwareTier: HardwareTier = NeuroSymbolicMemoryManager.detectMemoryProfile(context).tier,
    private val fallbackProvider: OnDeviceInferenceProvider = TemplateFeedbackProvider()
) : OnDeviceInferenceProvider, Closeable {

    override val providerName: String
        get() = "LiteRT-LM On-Device (${resolveModelShortName()})"

    data class ValidatedFeedback(val text: String, val isNeural: Boolean)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val engineDispatcher = Dispatchers.IO.limitedParallelism(1)

    // Cache seguro exclusivo para modelos da família Gemma (arquitetura Transformer pura, sem bug de estado híbrido).
    // Acessado com trava para permitir close() seguro pelo NeuroSymbolicMemoryManager.
    private val cacheLock = Any()
    private var cachedGemmaEngine: Engine? = null
    private var cachedGemmaModelPath: String? = null

    companion object {
        const val MAX_NUM_TOKENS: Int = 1024
        const val SURFACE_MAX_OUTPUT_TOKENS: Int = 64
        const val CHAT_MAX_OUTPUT_TOKENS: Int = 320
        const val DEFAULT_TEMPERATURE: Float = 0.25f
        const val DEFAULT_TOP_K: Int = 20
        const val DEFAULT_TOP_P: Double = 0.90
        private const val TELEMETRY_TAG = "VerbumTelemetry"

        private val THINK_BLOCK_REGEX = Regex("<think>[\\s\\S]*?</think>", RegexOption.IGNORE_CASE)

        fun buildSurfaceSystemInstruction(): String =
            "Você é um tutor bíblico amigável estilo Duolingo. " +
                "Escreva um parágrafo natural em português de 2 frases curtas falando diretamente com o aluno ('Você...'). " +
                "Use apenas os fatos fornecidos. Nunca escreva listas, rótulos, 'Nota:', 'Erros:', 'Faltou:' ou 'Exclusivo:'."

        fun buildSurfaceUserMessage(
            prompt: String,
            score: Float,
            matched: List<TheologicalConcept>,
            missing: List<TheologicalConcept>,
            negated: List<String>
        ): String {
            val scoreStr = formatScore(score)
            val matchedStr = if (matched.isEmpty()) "Nenhum" else matched.joinToString(", ") { it.label }
            val missingStr = if (missing.isEmpty()) "Nenhum" else missing.joinToString(", ") { it.label }
            val negatedStr = if (negated.isEmpty()) "Nenhum" else negated.joinToString(", ")

            return "Questão: $prompt\n" +
                "Nota calculada: $scoreStr/10.\n" +
                "Acertos: $matchedStr.\n" +
                "Faltou abordar: $missingStr.\n" +
                "Contradições/Equívocos: $negatedStr.\n" +
                "Escreva apenas o micro-feedback final em 2 a 3 frases:"
        }

        fun buildTutorSystemInstruction(): String =
            "Você é Elias, mentor bíblico para jovens de 10 a 16 anos. " +
                "Responda em 2 a 3 frases claras em português usando exclusivamente os fatos bíblicos fornecidos, " +
                "sem inventar versículos ou capítulos."

        fun buildTutorUserMessage(
            userMessage: String,
            atomicFacts: List<String>,
            references: List<String>
        ): String {
            val factsStr = if (atomicFacts.isEmpty()) {
                "- Baseie-se estritamente nas Escrituras Sagradas."
            } else {
                atomicFacts.joinToString("\n") { "- $it" }
            }
            val refsStr = if (references.isEmpty()) "Escrituras Sagradas" else references.joinToString(", ")

            return "Pergunta: $userMessage\n" +
                "Fatos verificados:\n$factsStr\n" +
                "Referências: $refsStr\n" +
                "Resposta clara:"
        }

        fun shouldAttemptGpu(tier: HardwareTier): Boolean =
            tier == HardwareTier.TIER_2_MID || tier == HardwareTier.TIER_3_HIGH

        /**
         * Modelos puramente Transformer da família Gemma não sofrem do vazamento de estado
         * recorrente/convolucional dos modelos híbridos (LFM2.5, Qwen3.5, LFM3) no LiteRT-LM,
         * permitindo reutilizar a instância de [Engine] entre turnos até que [close] seja chamado.
         */
        fun shouldReuseEngine(modelPath: String): Boolean {
            val fileName = File(modelPath).name.lowercase(Locale.US)
            return fileName.contains("gemma")
        }

        fun cleanModelResponse(rawOutput: String): String {
            return rawOutput
                .replace(THINK_BLOCK_REGEX, "")
                .replace("<start_of_turn>model", "")
                .replace("<start_of_turn>user", "")
                .replace("<start_of_turn>", "")
                .replace("<end_of_turn>", "")
                .replace("<|im_start|>assistant", "")
                .replace("<|im_start|>user", "")
                .replace("<|im_start|>", "")
                .replace("<|im_end|>", "")
                .replace("<|end_of_text|>", "")
                .trim()
        }

        private fun formatScore(score: Float): String =
            if (score % 1.0f == 0.0f) score.toInt().toString() else String.format(Locale.US, "%.1f", score)
    }

    fun getResolvedModelPath(): String? {
        val explicit = explicitModelPath
        if (!explicit.isNullOrBlank()) {
            val file = File(explicit)
            if (file.exists() && file.isFile && file.length() > 0) return explicit
        }
        return runCatching { ModelFileManager.getModelPath(context) }.getOrNull()
    }

    private fun resolveModelShortName(): String {
        val name = getResolvedModelPath()?.let { File(it).nameWithoutExtension } ?: return "LiteRT-LM"
        return when {
            name.contains("LFM3", ignoreCase = true) -> "LFM3-1.7B"
            name.contains("LFM2.5", ignoreCase = true) -> "LFM2.5-350M"
            name.contains("Qwen3.5", ignoreCase = true) -> "Qwen3.5-0.8B"
            name.contains("gemma", ignoreCase = true) && name.contains("1b", ignoreCase = true) -> "Gemma 3 1B"
            name.contains("gemma", ignoreCase = true) && name.contains("270m", ignoreCase = true) -> "Gemma 3 270M"
            name.contains("gemma", ignoreCase = true) -> "Gemma 3"
            else -> name.take(18)
        }
    }

    override fun isModelReady(): Boolean {
        val path = getResolvedModelPath() ?: return false
        val file = File(path)
        return file.exists() && file.isFile && file.length() > 0
    }

    /**
     * Executa uma geração em background sequencial:
     * - Para família **Gemma** (Transformer puro): reutiliza o `Engine` entre turnos até `close()`.
     * - Para modelos **híbridos** (`LFM2.5`, `Qwen3.5`, `LFM3`): instancia `Engine` fresco e fecha no `finally`.
     */
    private suspend fun runFreshConversation(
        modelPath: String,
        systemInstruction: String,
        userMessage: String,
        temperature: Float,
        topK: Int,
        maxOutputTokens: Int
    ): String? = withContext(engineDispatcher) {
        val reuseEngine = shouldReuseEngine(modelPath)
        val noThinkMap: Map<String, Any> = mapOf("enable_thinking" to false)
        val noThinkConfig = ThinkingConfig(enableThinking = false)
        val conversationConfig = ConversationConfig(
            systemInstruction = Contents.of(systemInstruction),
            samplerConfig = SamplerConfig(
                topK = topK,
                topP = DEFAULT_TOP_P,
                temperature = temperature.toDouble()
            ),
            extraContext = noThinkMap,
            maxOutputToken = maxOutputTokens,
            thinkingConfig = noThinkConfig
        )

        if (reuseEngine) {
            val engine = getOrInitGemmaEngine(modelPath) ?: return@withContext null
            return@withContext runCatching {
                val rawText = engine.createConversation(conversationConfig).use { conversation ->
                    val reply: Message = conversation.sendMessage(
                        message = Message.user(userMessage),
                        extraContext = noThinkMap,
                        maxOutputToken = maxOutputTokens,
                        thinkingConfig = noThinkConfig
                    )
                    extractMessageText(reply)
                }
                cleanModelResponse(rawText).takeIf { it.isNotBlank() }
            }.getOrElse { err ->
                if (err is CancellationException) throw err
                closeCachedGemmaEngine()
                null
            }
        }

        // Modelos híbridos: descarta eventual cache Gemma anterior e cria Engine fresco por avaliação
        closeCachedGemmaEngine()
        val backends = buildBackendCandidates()
        val cacheDir = resolveCacheDirPath()

        for (backend in backends) {
            var engine: Engine? = null
            var initialized = false
            try {
                val initStart = System.nanoTime()
                val candidateEngine = Engine(
                    EngineConfig(
                        modelPath = modelPath,
                        backend = backend,
                        maxNumTokens = MAX_NUM_TOKENS,
                        cacheDir = cacheDir
                    )
                )
                candidateEngine.initialize()
                val initMs = (System.nanoTime() - initStart) / 1_000_000L
                engine = candidateEngine
                initialized = true

                val genStart = System.nanoTime()
                val rawText = candidateEngine.createConversation(conversationConfig).use { conversation ->
                    val reply: Message = conversation.sendMessage(
                        message = Message.user(userMessage),
                        extraContext = noThinkMap,
                        maxOutputToken = maxOutputTokens,
                        thinkingConfig = noThinkConfig
                    )
                    extractMessageText(reply)
                }
                val genMs = (System.nanoTime() - genStart) / 1_000_000L

                val cleaned = cleanModelResponse(rawText)
                runCatching {
                    Log.i(
                        TELEMETRY_TAG,
                        "LiteRT-LM backend=${backend.name} initMs=$initMs genMs=$genMs chars=${cleaned.length} preview=${cleaned.take(120)}"
                    )
                }
                if (cleaned.isNotBlank()) {
                    return@withContext cleaned
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                // Se GPU falhar em Tier 2/3, tenta o próximo backend (CPU)
            } finally {
                if (initialized && engine != null) {
                    runCatching { engine.close() }
                }
            }
        }
        null
    }

    private fun getOrInitGemmaEngine(modelPath: String): Engine? {
        synchronized(cacheLock) {
            val existing = cachedGemmaEngine
            if (existing != null && cachedGemmaModelPath == modelPath) {
                return existing
            }
        }
        closeCachedGemmaEngine()

        val cacheDir = resolveCacheDirPath()
        for (backend in buildBackendCandidates()) {
            try {
                val candidate = Engine(
                    EngineConfig(
                        modelPath = modelPath,
                        backend = backend,
                        maxNumTokens = MAX_NUM_TOKENS,
                        cacheDir = cacheDir
                    )
                )
                candidate.initialize()
                synchronized(cacheLock) {
                    cachedGemmaEngine = candidate
                    cachedGemmaModelPath = modelPath
                }
                return candidate
            } catch (_: Throwable) {
                // Não fecha Engine cuja inicialização falhou; tenta próximo backend
            }
        }
        return null
    }

    private fun closeCachedGemmaEngine() {
        val toClose: Engine?
        synchronized(cacheLock) {
            toClose = cachedGemmaEngine
            cachedGemmaEngine = null
            cachedGemmaModelPath = null
        }
        if (toClose != null) {
            runCatching { toClose.close() }
        }
    }

    private fun resolveCacheDirPath(): String? = runCatching {
        File(context.cacheDir, "litertlm_cache").apply { if (!exists()) mkdirs() }.absolutePath
    }.getOrNull()

    private fun buildBackendCandidates(): List<Backend> {
        val threads = Runtime.getRuntime().availableProcessors().coerceIn(2, 4)
        val cpuBackend = Backend.CPU(threadCount = threads)
        return if (shouldAttemptGpu(hardwareTier)) {
            listOf(Backend.GPU(), cpuBackend)
        } else {
            listOf(cpuBackend)
        }
    }

    private fun extractMessageText(message: Message): String {
        val parts = message.contents.contents
        if (parts.isEmpty()) return message.toString()
        val sb = StringBuilder()
        for (part in parts) {
            if (part is Content.Text) {
                sb.append(part.text)
            }
        }
        return sb.toString()
    }

    /**
     * Gera rascunho de Realização de Superfície (2–3 frases, thinking desligado) para o [SurfaceRealizerEngine].
     */
    suspend fun generateSurfaceDraft(
        systemInstruction: String,
        userPrompt: String,
        temperature: Float = DEFAULT_TEMPERATURE,
        topK: Int = DEFAULT_TOP_K
    ): String? {
        val modelPath = getResolvedModelPath() ?: return null
        if (!isModelReady()) return null
        return runFreshConversation(
            modelPath = modelPath,
            systemInstruction = systemInstruction,
            userMessage = userPrompt,
            temperature = temperature,
            topK = topK,
            maxOutputTokens = SURFACE_MAX_OUTPUT_TOKENS
        )
    }

    suspend fun generateValidatedMicroFeedback(
        prompt: String,
        studentAnswer: String,
        score: Float,
        matched: List<TheologicalConcept>,
        missing: List<TheologicalConcept>,
        negated: List<String>
    ): ValidatedFeedback {
        val fallback = fallbackProvider.generateMicroFeedback(prompt, studentAnswer, score, matched, missing, negated)
        val modelPath = getResolvedModelPath()
        if (modelPath == null || !isModelReady()) {
            return ValidatedFeedback(fallback, isNeural = false)
        }

        val generated = generateSurfaceDraft(
            systemInstruction = buildSurfaceSystemInstruction(),
            userPrompt = buildSurfaceUserMessage(prompt, score, matched, missing, negated),
            temperature = DEFAULT_TEMPERATURE
        ) ?: return ValidatedFeedback(fallback, isNeural = false)

        val guarded = Orbis4OutputGuard.guardFeedback(
            rawOutput = generated,
            score = score,
            matched = matched,
            missing = missing,
            negated = negated,
            fallback = fallback
        )
        return ValidatedFeedback(guarded, isNeural = guarded.isNotBlank() && guarded != fallback)
    }

    override suspend fun generateMicroFeedback(
        prompt: String,
        studentAnswer: String,
        score: Float,
        matched: List<TheologicalConcept>,
        missing: List<TheologicalConcept>,
        negated: List<String>
    ): String = generateValidatedMicroFeedback(prompt, studentAnswer, score, matched, missing, negated).text

    override suspend fun generateTutorChatReply(
        userMessage: String,
        atomicFacts: List<String>,
        references: List<String>,
        fallbackText: String
    ): String {
        val modelPath = getResolvedModelPath()
        if (modelPath == null || !isModelReady()) return fallbackText

        val generated = runFreshConversation(
            modelPath = modelPath,
            systemInstruction = buildTutorSystemInstruction(),
            userMessage = buildTutorUserMessage(userMessage, atomicFacts, references),
            temperature = 0.25f,
            topK = DEFAULT_TOP_K,
            maxOutputTokens = CHAT_MAX_OUTPUT_TOKENS
        ) ?: return fallbackText

        return Orbis4OutputGuard.guardChatReply(
            rawOutput = generated,
            atomicFacts = atomicFacts,
            references = references,
            fallback = fallbackText,
            userMessage = userMessage
        )
    }

    override fun close() {
        closeCachedGemmaEngine()
    }
}
