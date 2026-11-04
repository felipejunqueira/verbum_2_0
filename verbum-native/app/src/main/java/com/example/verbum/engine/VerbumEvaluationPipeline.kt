package com.example.verbum.engine

import android.content.Context
import com.example.verbum.model.EvaluationResult
import com.example.verbum.model.TheologicalConcept
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Pipeline Integrado de Avaliação Pedagógica do Verbum (BioBlocks 2.0).
 *
 * Conecta o Motor Científico ASAG ([AsagScoringEngine]) e o Provedor Neural On-Device
 * ([MediaPipeGemmaProvider]), garantindo:
 *
 * 1. Avaliação Diagnóstica ASAG Imediata (< 1 ms):
 *    Executa [AsagScoringEngine.evaluateDiagnostic], determinando a nota exata de 0.0 a 10.0,
 *    os conceitos atendidos, faltantes, negações e o feedback pedagógico determinístico da rubrica.
 *
 * 2. Geração de Micro-Feedback Didático em Dois Níveis:
 *    - Se o provedor neural on-device estiver disponível com modelo carregado ([isModelReady] == true),
 *      aciona a geração neural do micro-feedback via Gemma 3 270M;
 *    - Se o modelo não estiver presente/baixado, ou em caso de exceção/timeout no silício mobile,
 *      recorre instantaneamente (< 1 ms) ao [AsagDiagnosticResult.pedagogicalTemplateFallback]
 *      da rubrica, garantindo 100% de disponibilidade offline com 0 MB de alocação adicional.
 *
 * 3. Invariância e Blindagem da Nota:
 *    A nota do estudante em [EvaluationResult.score] é estrita e imutavelmente a nota matemática
 *    calculada pelo ASAG, protegida contra alucinações ou injeções de prompt do modelo generativo.
 */
class VerbumEvaluationPipeline(
    val asagEngine: AsagScoringEngine = AsagScoringEngine(),
    val gemmaProvider: OnDeviceInferenceProvider? = null,
    val timeoutMillis: Long = DEFAULT_TIMEOUT_MS
) {

    companion object {
        const val DEFAULT_TIMEOUT_MS: Long = 3000L
    }

    /**
     * Construtor secundário para uso em produção com Contexto Android, instanciando
     * automaticamente o [MediaPipeGemmaProvider].
     */
    constructor(
        context: Context,
        asagEngine: AsagScoringEngine = AsagScoringEngine(),
        explicitModelPath: String? = null,
        timeoutMillis: Long = DEFAULT_TIMEOUT_MS
    ) : this(
        asagEngine = asagEngine,
        gemmaProvider = MediaPipeGemmaProvider(context, explicitModelPath),
        timeoutMillis = timeoutMillis
    )

    /**
     * Indica se o modelo neural on-device está carregado e pronto para inferência.
     */
    val isModelReady: Boolean
        get() = gemmaProvider?.isModelReady() == true

    /**
     * Nome identificador do provedor de inferência ativo.
     */
    val providerName: String
        get() = gemmaProvider?.providerName ?: "Deterministic Template Fallback"

    /**
     * Avalia a resposta discursiva do estudante contra os conceitos da rubrica.
     */
    suspend fun evaluate(
        prompt: String,
        studentAnswer: String,
        concepts: List<TheologicalConcept>
    ): EvaluationResult {
        // 1. Executa avaliação diagnóstica ASAG de alta velocidade
        val diagnostic: AsagDiagnosticResult = asagEngine.evaluateDiagnostic(concepts, studentAnswer)

        // 2. Geração do feedback didático com fallback determinístico da rubrica
        val feedback: String = if (gemmaProvider != null && gemmaProvider.isModelReady()) {
            try {
                withTimeoutOrNull(timeoutMillis) {
                    val neuralResponse = gemmaProvider.generateMicroFeedback(
                        prompt = prompt,
                        studentAnswer = studentAnswer,
                        score = diagnostic.score,
                        matched = diagnostic.matchedConcepts,
                        missing = diagnostic.missingConcepts,
                        negated = diagnostic.negatedConcepts
                    )
                    neuralResponse.trim().takeIf { it.isNotBlank() }
                } ?: diagnostic.pedagogicalTemplateFallback
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                // Fallback instantâneo em caso de falha de hardware, JNI ou OOM
                diagnostic.pedagogicalTemplateFallback
            }
        } else {
            // Modelo neural não disponível/baixado -> fallback determinístico imediato
            diagnostic.pedagogicalTemplateFallback
        }

        // 3 e 4. Retorna EvaluationResult com a nota matemática exata e imutável do ASAG
        return EvaluationResult(
            score = diagnostic.score,
            isPassed = diagnostic.isPassed,
            matchedConcepts = diagnostic.matchedConcepts,
            missingConcepts = diagnostic.missingConcepts,
            formativeFeedback = feedback,
            detectedNegations = diagnostic.negatedConcepts
        )
    }

    /**
     * Avalia a resposta utilizando o ID de uma rubrica pré-cadastrada no repositório teológico.
     */
    suspend fun evaluateByRubricId(
        rubricId: String,
        prompt: String,
        studentAnswer: String
    ): EvaluationResult {
        val concepts = TheologicalRubrics.getRubric(rubricId)
        return evaluate(prompt, studentAnswer, concepts)
    }

    /**
     * Alias retrocompatível com a assinatura de avaliação de respostas.
     */
    suspend fun evaluateAnswer(
        prompt: String,
        studentAnswer: String,
        concepts: List<TheologicalConcept>
    ): EvaluationResult = evaluate(prompt, studentAnswer, concepts)

    /**
     * Executa apenas o diagnóstico ASAG puro sem acionar inferência neural.
     */
    fun evaluateDiagnostic(
        concepts: List<TheologicalConcept>,
        studentAnswer: String,
        maxScore: Float = 10.0f
    ): AsagDiagnosticResult = asagEngine.evaluateDiagnostic(concepts, studentAnswer, maxScore)
}
