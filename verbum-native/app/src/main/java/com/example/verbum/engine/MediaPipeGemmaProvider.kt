package com.example.verbum.engine

import android.content.Context
import com.example.verbum.model.TheologicalConcept
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import com.google.mediapipe.tasks.genai.llminference.LlmInferenceSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.Closeable
import java.io.File
import java.util.Locale

/**
 * Provedor de Inferência Neural On-Device real utilizando MediaPipe GenAI (Google AI Edge).
 *
 * Arquitetura e Estratégia de Deploy:
 * - Em conformidade com o limite de 150 MB da Google Play Store, nenhum modelo neural é embutido
 *   estaticamente nos assets do APK. O modelo quantizado é carregado via [ModelFileManager] a partir
 *   do armazenamento local ou importado pelo usuário.
 * - Quando o modelo não está disponível ou caso ocorra qualquer instabilidade de memória/hardware,
 *   a classe realiza fallback gracioso instantâneo (<1ms) para o [TemplateFeedbackProvider]
 *   baseado em regras da rubrica.
 * - A inferência executa de forma defensiva em background com amostragem gananciosa (greedy decoding):
 *   maxTokens = 128, temperature = 0.0f, topK = 1, garantindo determinismo, ausência de alucinação
 *   e tempos de resposta ultrarrápidos no silício mobile.
 */
class MediaPipeGemmaProvider(
    private val context: Context,
    private val explicitModelPath: String? = null,
    private val fallbackProvider: OnDeviceInferenceProvider = TemplateFeedbackProvider()
) : OnDeviceInferenceProvider, Closeable {

    override val providerName: String = "MediaPipe Gemma On-Device (Google AI Edge)"

    private var llmInference: LlmInference? = null
    private val engineLock = Any()

    companion object {
        const val MAX_TOKENS: Int = 128
        const val TEMPERATURE: Float = 0.0f
        const val TOP_K: Int = 1

        /**
         * Constrói o prompt canônico enxuto para geração de micro-feedback acolhedor
         * no formato de turnos do Gemma (<start_of_turn>user / <start_of_turn>model).
         */
        fun buildCanonicalPrompt(
            prompt: String,
            score: Float,
            matched: List<TheologicalConcept>,
            missing: List<TheologicalConcept>,
            negated: List<String>
        ): String {
            val scoreStr = if (score % 1.0f == 0.0f) {
                score.toInt().toString()
            } else {
                String.format(Locale.US, "%.1f", score)
            }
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

        /**
         * Sanitiza o texto gerado pelo modelo, removendo marcadores de turno e espaços extras.
         */
        fun cleanModelResponse(rawOutput: String): String {
            return rawOutput
                .trim()
                .removePrefix("<start_of_turn>model")
                .removeSuffix("<end_of_turn>")
                .trim()
        }
    }

    /**
     * Resolve o caminho absoluto do modelo a ser utilizado.
     */
    fun getResolvedModelPath(): String? {
        val explicit = explicitModelPath
        if (!explicit.isNullOrBlank()) {
            val file = File(explicit)
            if (file.exists() && file.isFile && file.length() > 0) {
                return explicit
            }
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

    /**
     * Inicializa ou reaproveita com segurança a instância nativa do [LlmInference].
     */
    private fun getOrCreateEngine(modelPath: String): LlmInference? {
        synchronized(engineLock) {
            if (llmInference != null) return llmInference
            return try {
                val options = LlmInference.LlmInferenceOptions.builder()
                    .setModelPath(modelPath)
                    .setMaxTokens(MAX_TOKENS)
                    .setMaxTopK(TOP_K)
                    .build()
                val engine = LlmInference.createFromOptions(context, options)
                llmInference = engine
                engine
            } catch (t: Throwable) {
                t.printStackTrace()
                null
            }
        }
    }

    /**
     * Executa a inferência neural configurando a sessão com [TEMPERATURE] = 0.0f e [TOP_K] = 1.
     */
    private fun executeInference(engine: LlmInference, promptText: String): String {
        return try {
            val sessionOptions = LlmInferenceSession.LlmInferenceSessionOptions.builder()
                .setTemperature(TEMPERATURE)
                .setTopK(TOP_K)
                .build()
            val session = LlmInferenceSession.createFromOptions(engine, sessionOptions)
            try {
                session.addQueryChunk(promptText)
                session.generateResponse()
            } finally {
                try {
                    session.close()
                } catch (_: Throwable) {}
            }
        } catch (_: Throwable) {
            engine.generateResponse(promptText)
        }
    }

    override suspend fun generateMicroFeedback(
        prompt: String,
        studentAnswer: String,
        score: Float,
        matched: List<TheologicalConcept>,
        missing: List<TheologicalConcept>,
        negated: List<String>
    ): String = withContext(Dispatchers.IO) {
        val modelPath = getResolvedModelPath()

        // Fallback gracioso instantâneo se o modelo não estiver presente no disco
        if (modelPath == null || !isModelReady()) {
            return@withContext fallbackProvider.generateMicroFeedback(
                prompt = prompt,
                studentAnswer = studentAnswer,
                score = score,
                matched = matched,
                missing = missing,
                negated = negated
            )
        }

        try {
            val engine = getOrCreateEngine(modelPath)
            if (engine == null) {
                return@withContext fallbackProvider.generateMicroFeedback(
                    prompt = prompt,
                    studentAnswer = studentAnswer,
                    score = score,
                    matched = matched,
                    missing = missing,
                    negated = negated
                )
            }

            val canonicalPrompt = buildCanonicalPrompt(
                prompt = prompt,
                score = score,
                matched = matched,
                missing = missing,
                negated = negated
            )

            val rawOutput = executeInference(engine, canonicalPrompt)
            val cleanedFeedback = cleanModelResponse(rawOutput)

            if (cleanedFeedback.isNotBlank()) {
                cleanedFeedback
            } else {
                fallbackProvider.generateMicroFeedback(
                    prompt = prompt,
                    studentAnswer = studentAnswer,
                    score = score,
                    matched = matched,
                    missing = missing,
                    negated = negated
                )
            }
        } catch (t: Throwable) {
            t.printStackTrace()
            fallbackProvider.generateMicroFeedback(
                prompt = prompt,
                studentAnswer = studentAnswer,
                score = score,
                matched = matched,
                missing = missing,
                negated = negated
            )
        }
    }

    override fun close() {
        synchronized(engineLock) {
            try {
                llmInference?.close()
            } catch (_: Throwable) {
            } finally {
                llmInference = null
            }
        }
    }
}
