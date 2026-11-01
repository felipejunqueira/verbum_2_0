package com.example.verbum.model

/**
 * Interface selada que representa qualquer tipo de exercício pedagógico no Verbum.
 */
sealed interface Question {
    val id: String
    val prompt: String
    val biblicalReference: String
}

/**
 * Questão de Múltipla Escolha dinâmica com feedback imediato.
 */
data class MultipleChoiceQuestion(
    override val id: String,
    override val prompt: String,
    override val biblicalReference: String,
    val options: List<String>,
    val correctOptionIndex: Int,
    val explanation: String,
    val scriptureSnippet: String? = null
) : Question

/**
 * Questão Discursiva avaliada pela Matriz Híbrida do BioBlocks (Módulo 1 & 2).
 */
data class DiscursiveQuestion(
    override val id: String,
    override val prompt: String,
    override val biblicalReference: String,
    val theologicalContext: String,
    val referenceRubricId: String,
    val rubricConcepts: List<TheologicalConcept>,
    val sampleAnswer: String
) : Question
