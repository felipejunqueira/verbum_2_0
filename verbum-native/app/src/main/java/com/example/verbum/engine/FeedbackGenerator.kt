package com.example.verbum.engine

import com.example.verbum.model.EvaluationResult
import com.example.verbum.model.TheologicalConcept

/**
 * Gerador de Micro-Feedbacks Formativos (Módulo 2 do BioBlocks).
 * Orquestra a geração de feedbacks acolhedores de 2-3 frases com o motor de inferência.
 */
class FeedbackGenerator(
    private val inferenceProvider: OnDeviceInferenceProvider = TemplateFeedbackProvider()
) {
    suspend fun generateFeedback(
        prompt: String,
        studentAnswer: String,
        score: Float,
        matched: List<TheologicalConcept>,
        missing: List<TheologicalConcept>,
        negated: List<String>
    ): String {
        return inferenceProvider.generateMicroFeedback(
            prompt = prompt,
            studentAnswer = studentAnswer,
            score = score,
            matched = matched,
            missing = missing,
            negated = negated
        )
    }
}
