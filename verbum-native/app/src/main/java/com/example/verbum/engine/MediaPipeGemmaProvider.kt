package com.example.verbum.engine

import android.content.Context
import com.example.verbum.model.TheologicalConcept
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import com.google.mediapipe.tasks.genai.llminference.LlmInferenceSession
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.Closeable
import java.io.File
import java.util.Locale

/**
 * Provedor de Inferência Neural On-Device utilizando MediaPipe GenAI (Google AI Edge).
 * Executa preferencialmente em CPU (com fallback para Backend.DEFAULT) devido às restrições
 * de GPU em dispositivos como Adreno 610, e blinda toda saída com [Orbis4OutputGuard].
 */
@Suppress("DEPRECATION")
class MediaPipeGemmaProvider(
    private val context: Context,
    private val explicitModelPath: String? = null,
    private val fallbackProvider: OnDeviceInferenceProvider = TemplateFeedbackProvider()
) : OnDeviceInferenceProvider, Closeable {

    override val providerName: String = "MediaPipe Gemma On-Device (CPU)"

    data class ValidatedFeedback(val text: String, val isNeural: Boolean)

    private var llmInference: LlmInference? = null
    private var loadedModelPath: String? = null
    private val engineLock = Any()

    companion object {
        const val MAX_TOKENS: Int = 1024
        const val TEMPERATURE: Float = 0.0f
        const val TOP_K: Int = 1

        fun buildCanonicalPrompt(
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

            return "<start_of_turn>user\n" +
                "[SISTEMA: Você é um tutor didático conciso. Responda em 2 frases curtas (máximo 45 palavras) sem inventar notas.]\n" +
                "Questão: $prompt\n" +
                "Nota calculada pelo sistema: $scoreStr/10.\n" +
                "Conceitos atendidos: $matchedStr.\n" +
                "Conceitos faltantes: $missingStr.\n" +
                "Negações/Equívocos: $negatedStr.\n" +
                "Escreva apenas o micro-feedback encorajador orientando o aluno sobre o que faltou:<end_of_turn>\n" +
                "<start_of_turn>model\n"
        }

        fun buildRuntimeSessionPrompt(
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

            return "Você é um tutor bíblico conciso para jovens de 10 a 16 anos. " +
                "Responda em 2 frases curtas (máximo 45 palavras) sem alterar a nota.\n" +
                "Questão: $prompt\n" +
                "Nota: $scoreStr/10.\n" +
                "Acertos: $matchedStr.\n" +
                "Faltou: $missingStr.\n" +
                "Negações: $negatedStr.\n" +
                "Escreva apenas o micro-feedback encorajador citando o que acertou ou faltou:"
        }

        fun buildTutorChatPrompt(
            userMessage: String,
            atomicFacts: List<String>,
            references: List<String>
        ): String {
            val factsStr = if (atomicFacts.isEmpty()) {
                "- Baseie-se estritamente nas Escrituras em Daniel e Apocalipse."
            } else {
                atomicFacts.joinToString("\n") { "- $it" }
            }
            val refsStr = if (references.isEmpty()) "Daniel e Apocalipse" else references.joinToString(", ")

            return "Você é Elias, mentor bíblico adventista para jovens de 10 a 16 anos. " +
                "Responda em 2 ou 3 frases fiéis usando somente os fatos verificados abaixo, sem inventar capítulos ou nomes.\n" +
                "Pergunta: $userMessage\n" +
                "Fatos:\n$factsStr\n" +
                "Referências: $refsStr\n" +
                "Resposta clara:"
        }

        fun cleanModelResponse(rawOutput: String): String {
            return rawOutput
                .replace("<start_of_turn>model", "")
                .replace("<start_of_turn>user", "")
                .replace("<start_of_turn>", "")
                .replace("<end_of_turn>", "")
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
        return try {
            ModelFileManager.getModelPath(context)
        } catch (_: Throwable) {
            null
        }
    }

    override fun isModelReady(): Boolean {
        val path = getResolvedModelPath() ?: return false
        val file = File(path)
        return file.exists() && file.isFile && file.length() > 0
    }

    private fun getOrCreateEngine(modelPath: String): LlmInference? {
        synchronized(engineLock) {
            if (llmInference != null && loadedModelPath == modelPath) return llmInference
            if (llmInference != null) {
                try {
                    llmInference?.close()
                } catch (_: Throwable) {}
                llmInference = null
                loadedModelPath = null
            }

            val engine = tryCreateWithBackend(modelPath, LlmInference.Backend.CPU)
                ?: tryCreateWithBackend(modelPath, LlmInference.Backend.DEFAULT)

            if (engine != null) {
                llmInference = engine
                loadedModelPath = modelPath
            }
            return engine
        }
    }

    private fun tryCreateWithBackend(modelPath: String, backend: LlmInference.Backend): LlmInference? {
        return try {
            val options = LlmInference.LlmInferenceOptions.builder()
                .setModelPath(modelPath)
                .setMaxTokens(MAX_TOKENS)
                .setMaxTopK(TOP_K)
                .setPreferredBackend(backend)
                .build()
            LlmInference.createFromOptions(context, options)
        } catch (_: Throwable) {
            null
        }
    }

    private fun executeInference(
        engine: LlmInference,
        sessionPrompt: String,
        legacyPrompt: String = sessionPrompt
    ): String {
        return try {
            val sessionOptions = LlmInferenceSession.LlmInferenceSessionOptions.builder()
                .setTemperature(TEMPERATURE)
                .setTopK(TOP_K)
                .build()
            val session = LlmInferenceSession.createFromOptions(engine, sessionOptions)
            try {
                session.addQueryChunk(sessionPrompt)
                session.generateResponse()
            } finally {
                try {
                    session.close()
                } catch (_: Throwable) {}
            }
        } catch (_: Throwable) {
            engine.generateResponse(legacyPrompt)
        }
    }

    suspend fun generateValidatedMicroFeedback(
        prompt: String,
        studentAnswer: String,
        score: Float,
        matched: List<TheologicalConcept>,
        missing: List<TheologicalConcept>,
        negated: List<String>
    ): ValidatedFeedback = withContext(Dispatchers.IO) {
        val fallback = fallbackProvider.generateMicroFeedback(prompt, studentAnswer, score, matched, missing, negated)
        val modelPath = getResolvedModelPath()
        if (modelPath == null || !isModelReady()) {
            return@withContext ValidatedFeedback(fallback, isNeural = false)
        }

        try {
            val engine = getOrCreateEngine(modelPath)
                ?: return@withContext ValidatedFeedback(fallback, isNeural = false)

            val sessionPrompt = buildRuntimeSessionPrompt(prompt, score, matched, missing, negated)
            val canonicalPrompt = buildCanonicalPrompt(prompt, score, matched, missing, negated)
            val rawOutput = executeInference(engine, sessionPrompt, canonicalPrompt)
            val cleaned = cleanModelResponse(rawOutput)
            val guarded = Orbis4OutputGuard.guardFeedback(
                rawOutput = cleaned,
                score = score,
                matched = matched,
                missing = missing,
                negated = negated,
                fallback = fallback
            )
            val isNeural = guarded.isNotBlank() && guarded != fallback
            ValidatedFeedback(guarded, isNeural = isNeural)
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            ValidatedFeedback(fallback, isNeural = false)
        }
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
    ): String = withContext(Dispatchers.IO) {
        val modelPath = getResolvedModelPath()
        if (modelPath == null || !isModelReady()) return@withContext fallbackText

        try {
            val engine = getOrCreateEngine(modelPath) ?: return@withContext fallbackText
            val tutorPrompt = buildTutorChatPrompt(userMessage, atomicFacts, references)
            val rawOutput = executeInference(engine, tutorPrompt)
            val cleaned = cleanModelResponse(rawOutput)
            Orbis4OutputGuard.guardChatReply(
                rawOutput = cleaned,
                atomicFacts = atomicFacts,
                references = references,
                fallback = fallbackText,
                userMessage = userMessage
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            fallbackText
        }
    }

    override fun close() {
        synchronized(engineLock) {
            try {
                llmInference?.close()
            } catch (_: Throwable) {
            } finally {
                llmInference = null
                loadedModelPath = null
            }
        }
    }
}
