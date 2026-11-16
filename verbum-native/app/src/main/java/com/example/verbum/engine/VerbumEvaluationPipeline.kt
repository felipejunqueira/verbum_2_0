package com.example.verbum.engine

import android.content.Context
import com.example.verbum.model.EvaluationResult
import com.example.verbum.model.TheologicalConcept
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Pipeline Integrado de Avaliação Pedagógica do Verbum (BioBlocks 2.0).
 * Conecta o Motor Determinístico ASAG ([AsagScoringEngine]) ao Provedor Neural On-Device
 * ([MediaPipeGemmaProvider]) com fallback instantâneo para a rubrica.
 */
class VerbumEvaluationPipeline(
    val asagEngine: AsagScoringEngine = AsagScoringEngine(),
    val gemmaProvider: OnDeviceInferenceProvider? = null,
    val timeoutMillis: Long = DEFAULT_TIMEOUT_MS
) {

    companion object {
        const val DEFAULT_TIMEOUT_MS: Long = 6000L
    }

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

    val isModelReady: Boolean
        get() = gemmaProvider?.isModelReady() == true

    val providerName: String
        get() = gemmaProvider?.providerName ?: "ASAG Determinístico"

    suspend fun evaluate(
        prompt: String,
        studentAnswer: String,
        concepts: List<TheologicalConcept>
    ): EvaluationResult {
        val diagnostic: AsagDiagnosticResult = asagEngine.evaluateDiagnostic(concepts, studentAnswer)

        var feedback = diagnostic.pedagogicalTemplateFallback
        var isNeural = false
        var engineUsed = "ASAG Determinístico"

        if (gemmaProvider != null && gemmaProvider.isModelReady()) {
            try {
                val resolved = withTimeoutOrNull(timeoutMillis) {
                    if (gemmaProvider is MediaPipeGemmaProvider) {
                        val validated = gemmaProvider.generateValidatedMicroFeedback(
                            prompt = prompt,
                            studentAnswer = studentAnswer,
                            score = diagnostic.score,
                            matched = diagnostic.matchedConcepts,
                            missing = diagnostic.missingConcepts,
                            negated = diagnostic.negatedConcepts
                        )
                        validated.text.trim().takeIf { it.isNotBlank() }?.let { it to validated.isNeural }
                    } else {
                        val raw = gemmaProvider.generateMicroFeedback(
                            prompt = prompt,
                            studentAnswer = studentAnswer,
                            score = diagnostic.score,
                            matched = diagnostic.matchedConcepts,
                            missing = diagnostic.missingConcepts,
                            negated = diagnostic.negatedConcepts
                        )
                        val cleaned = raw.trim().takeIf { it.isNotBlank() }
                        cleaned?.let { it to (gemmaProvider !is TemplateFeedbackProvider) }
                    }
                }
                if (resolved != null) {
                    feedback = resolved.first
                    isNeural = resolved.second
                    engineUsed = if (isNeural) gemmaProvider.providerName else "ASAG Determinístico (Orbis-4 Fallback)"
                } else {
                    engineUsed = "ASAG Determinístico (Timeout Fallback)"
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                feedback = diagnostic.pedagogicalTemplateFallback
                isNeural = false
                engineUsed = "ASAG Determinístico (Fallback)"
            }
        }

        return EvaluationResult(
            score = diagnostic.score,
            isPassed = diagnostic.isPassed,
            matchedConcepts = diagnostic.matchedConcepts,
            missingConcepts = diagnostic.missingConcepts,
            formativeFeedback = feedback,
            detectedNegations = diagnostic.negatedConcepts,
            engineUsed = engineUsed,
            isNeuralFeedback = isNeural
        )
    }

    suspend fun evaluateByRubricId(
        rubricId: String,
        prompt: String,
        studentAnswer: String
    ): EvaluationResult {
        val concepts = TheologicalRubrics.getRubric(rubricId)
        return evaluate(prompt, studentAnswer, concepts)
    }

    suspend fun evaluateAnswer(
        prompt: String,
        studentAnswer: String,
        concepts: List<TheologicalConcept>
    ): EvaluationResult = evaluate(prompt, studentAnswer, concepts)

    fun evaluateDiagnostic(
        concepts: List<TheologicalConcept>,
        studentAnswer: String,
        maxScore: Float = 10.0f
    ): AsagDiagnosticResult = asagEngine.evaluateDiagnostic(concepts, studentAnswer, maxScore)
}
