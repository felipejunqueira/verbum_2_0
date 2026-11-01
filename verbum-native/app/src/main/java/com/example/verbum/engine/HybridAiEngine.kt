package com.example.verbum.engine

import com.example.verbum.model.EvaluationResult
import com.example.verbum.model.TheologicalConcept

/**
 * Motor de IA Local e Matriz Híbrida do Verbum (BioBlocks Hybrid Engine).
 *
 * Integração sinérgica:
 * - Módulo 1: Avaliador Semântico / Determinístico (<1ms, 0 MB)
 * - Módulo 2: Micro-Feedback Didático Generativo com Fallback Offline Inteligente
 */
class HybridAiEngine(
    private val evaluator: RubricEvaluator = RubricEvaluator(),
    private val feedbackGenerator: FeedbackGenerator = FeedbackGenerator()
) {

    /**
     * Avalia uma resposta discursiva do aluno com base na lista de conceitos teológicos.
     * Retorna a nota exata de 0.0 a 10.0, conceitos atendidos e faltantes, e micro-feedback no estilo Duolingo.
     */
    suspend fun evaluateAnswer(
        prompt: String,
        studentAnswer: String,
        concepts: List<TheologicalConcept>
    ): EvaluationResult {
        // Módulo 1: Avaliação Determinística / Semântica
        val raw = evaluator.evaluate(concepts, studentAnswer)

        // Módulo 2: Geração do Micro-Feedback Didático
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
