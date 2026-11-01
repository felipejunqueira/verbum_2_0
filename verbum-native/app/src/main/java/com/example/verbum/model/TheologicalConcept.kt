package com.example.verbum.model

/**
 * Representa um conceito teológico fundamental avaliado pela Matriz Híbrida do BioBlocks.
 *
 * @param id Identificador único do conceito (ex: "ouro_babilonia").
 * @param label Título amigável para exibição ao estudante no checklist.
 * @param description Explicação pedagógica do conceito bíblico.
 * @param keywords Palavras-chave primárias e lemas obrigatórios.
 * @param synonyms Sinônimos aceitáveis e variações contextuais.
 * @param negations Padrões linguísticos que invalidam o conceito caso expressos pelo aluno.
 * @param weight Peso do conceito na pontuação da questão (ex: 2.5f).
 */
data class TheologicalConcept(
    val id: String,
    val label: String,
    val description: String,
    val keywords: List<String>,
    val synonyms: List<String> = emptyList(),
    val negations: List<String> = emptyList(),
    val weight: Float = 1.0f
) {
    /**
     * Retorna todos os termos válidos (palavras-chave + sinônimos).
     */
    fun allValidTerms(): List<String> = (keywords + synonyms).map { it.trim().lowercase() }
}
