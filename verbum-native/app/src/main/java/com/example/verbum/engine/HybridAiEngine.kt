package com.example.verbum.engine

import com.example.verbum.model.EvaluationResult
import com.example.verbum.model.TheologicalConcept

/**
 * Motor de IA Local e Matriz Híbrida do Verbum (BioBlocks Hybrid Engine).
 *
 * Integração sinérgica:
 * - Conecta e orquestra o [VerbumEvaluationPipeline], unindo o motor científico ASAG
 *   e a inferência de micro-feedback on-device com MediaPipe Gemma / fallback determinístico.
 * - Mantém 100% de retrocompatibilidade com [QuizViewModel] e fluxos legados.
 */
class HybridAiEngine(
    val pipeline: VerbumEvaluationPipeline = VerbumEvaluationPipeline(),
    private val evaluator: RubricEvaluator? = null,
    private val feedbackGenerator: FeedbackGenerator? = null
) {

    /**
     * Construtor de retrocompatibilidade para injeção direta de componentes legados
     * ([RubricEvaluator] e [FeedbackGenerator]).
     */
    constructor(
        evaluator: RubricEvaluator,
        feedbackGenerator: FeedbackGenerator = FeedbackGenerator()
    ) : this(
        pipeline = VerbumEvaluationPipeline(
            asagEngine = AsagScoringEngine(),
            gemmaProvider = null
        ),
        evaluator = evaluator,
        feedbackGenerator = feedbackGenerator
    )

    /**
     * Avalia uma resposta discursiva do aluno com base na lista de conceitos teológicos.
     * Retorna a nota exata de 0.0 a 10.0, conceitos atendidos e faltantes, e micro-feedback no estilo Duolingo.
     */
    suspend fun evaluateAnswer(
        prompt: String,
        studentAnswer: String,
        concepts: List<TheologicalConcept>
    ): EvaluationResult {
        // Se instanciado com componentes legados customizados, preserva a rota legada
        if (evaluator != null && feedbackGenerator != null) {
            val raw = evaluator.evaluate(concepts, studentAnswer)
            val feedback = feedbackGenerator.generateFeedback(
                prompt = prompt,
                studentAnswer = studentAnswer,
                score = raw.score,
                matched = raw.matched,
                missing = raw.missing,
                negated = raw.negatedConcepts
            )
            return EvaluationResult(
                score = raw.score,
                isPassed = raw.isPassed,
                matchedConcepts = raw.matched,
                missingConcepts = raw.missing,
                formativeFeedback = feedback,
                detectedNegations = raw.negatedConcepts
            )
        }

        // Rota canônica: execução via VerbumEvaluationPipeline
        return pipeline.evaluate(prompt, studentAnswer, concepts)
    }

    /**
     * Avalia utilizando um ID de rubrica pré-cadastrado no repositório teológico.
     */
    suspend fun evaluateByRubricId(
        rubricId: String,
        prompt: String,
        studentAnswer: String
    ): EvaluationResult {
        val concepts = TheologicalRubrics.getRubric(rubricId)
        return evaluateAnswer(prompt, studentAnswer, concepts)
    }

    /**
     * Retorna os conceitos teológicos de uma rubrica específica.
     */
    fun getConceptsForRubric(rubricId: String): List<TheologicalConcept> {
        return TheologicalRubrics.getRubric(rubricId)
    }
}
