package com.example.verbum.model

/**
 * Resultado completo gerado pela Matriz Híbrida do BioBlocks (Módulo 1 + Módulo 2).
 *
 * @param score Nota exata de 0.0 a 10.0.
 * @param isPassed Indica se o aluno alcançou o limiar de aprovação (nota >= 6.0).
 * @param matchedConcepts Lista de conceitos teológicos atendidos com sucesso na resposta.
 * @param missingConcepts Lista de conceitos teológicos obrigatórios ausentes.
 * @param formativeFeedback Micro-feedback didático e acolhedor no tom Duolingo (2-3 frases).
 * @param detectedNegations Conceitos que foram invalidados por negações explícitas detectadas.
 * @param engineUsed Identificador do motor responsável pela avaliação e feedback exibido.
 * @param isNeuralFeedback Indica se o micro-feedback textual foi gerado e validado pelo SLM local.
 */
data class EvaluationResult(
    val score: Float,
    val isPassed: Boolean,
    val matchedConcepts: List<TheologicalConcept>,
    val missingConcepts: List<TheologicalConcept>,
    val formativeFeedback: String,
    val detectedNegations: List<String> = emptyList(),
    val engineUsed: String = "ASAG Determinístico",
    val isNeuralFeedback: Boolean = false
) {
    val totalConceptsCount: Int
        get() = matchedConcepts.size + missingConcepts.size

    val progressFraction: Float
        get() = if (totalConceptsCount > 0) matchedConcepts.size.toFloat() / totalConceptsCount else 0f
}
