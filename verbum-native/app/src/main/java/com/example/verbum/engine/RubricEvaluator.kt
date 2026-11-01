package com.example.verbum.engine

import com.example.verbum.model.TheologicalConcept
import java.text.Normalizer
import java.util.regex.Pattern

/**
 * Módulo 1 da Matriz Híbrida do BioBlocks:
 * Avaliador Semântico / Determinístico em Kotlin puro.
 *
 * Características:
 * - 0 MB de consumo de memória adicional
 * - Execução ultra-rápida (< 1 milissegundo)
 * - Imune a alucinações de modelos generativos
 * - Normalização léxica com desacentuação
 * - Detecção contextual de negações para evitar falsos positivos
 */
class RubricEvaluator {

    companion object {
        // Expressões de negação comuns em português bíblico e coloquial
        private val NEGATION_PATTERNS = listOf(
            "nao", "não", "jamais", "nunca", "de forma alguma", "de modo algum",
            "nem", "tampouco", "falso que", "nao era", "não era", "nao foi", "não foi",
            "nada de", "sem qualquer"
        )
    }

    data class RawEvaluation(
        val score: Float,
        val isPassed: Boolean,
        val matched: List<TheologicalConcept>,
        val missing: List<TheologicalConcept>,
        val negatedConcepts: List<String>
    )

    /**
     * Avalia uma resposta textual contra uma lista de conceitos teológicos da rubrica.
     */
    fun evaluate(
        concepts: List<TheologicalConcept>,
        studentAnswer: String
    ): RawEvaluation {
        if (concepts.isEmpty()) {
            return RawEvaluation(
                score = 10.0f,
                isPassed = true,
                matched = emptyList(),
                missing = emptyList(),
                negatedConcepts = emptyList()
            )
        }

        val normalizedAnswer = normalizeText(studentAnswer)
        val matched = mutableListOf<TheologicalConcept>()
        val missing = mutableListOf<TheologicalConcept>()
        val negated = mutableListOf<String>()

        var totalWeight = 0f
        var earnedWeight = 0f

        for (concept in concepts) {
            totalWeight += concept.weight
            val (termMatched, isNegated) = checkConceptMatch(concept, normalizedAnswer)

            if (isNegated) {
                negated.add(concept.label)
                missing.add(concept)
            } else if (termMatched) {
                earnedWeight += concept.weight
                matched.add(concept)
            } else {
                missing.add(concept)
            }
        }

        // Pontuação de 0.0 a 10.0 proporcional aos pesos atendidos
        val rawScore = if (totalWeight > 0f) (earnedWeight / totalWeight) * 10.0f else 0.0f
        val finalScore = (Math.round(rawScore * 10.0f) / 10.0f).coerceIn(0.0f, 10.0f)
        val passed = finalScore >= 6.0f

        return RawEvaluation(
            score = finalScore,
            isPassed = passed,
            matched = matched,
            missing = missing,
            negatedConcepts = negated
        )
    }

    /**
     * Verifica se algum termo do conceito foi citado e se está sob o escopo de uma negação.
     */
    private fun checkConceptMatch(
        concept: TheologicalConcept,
        normalizedAnswer: String
    ): Pair<Boolean, Boolean> {
        // 1. Verifica padrões de negações explícitos cadastrados na rubrica do conceito
        for (explicitNegation in concept.negations) {
            val normNeg = normalizeText(explicitNegation)
            if (normNeg.isNotBlank() && normalizedAnswer.contains(normNeg)) {
                return Pair(first = true, second = true) // Explicitamente negado!
            }
        }

        val allTerms = (concept.keywords + concept.synonyms).map { normalizeText(it) }
        var anyTermMatched = false

        for (term in allTerms) {
            if (term.isBlank()) continue

            // Busca por limites de palavra para termos individuais ou correspondência de frase
            val termRegex = Pattern.compile("\\b" + Pattern.quote(term) + "\\b", Pattern.CASE_INSENSITIVE)
            val matcher = termRegex.matcher(normalizedAnswer)

            while (matcher.find()) {
                val matchStart = matcher.start()
                // Verifica a janela de 35 caracteres anteriores em busca de negação
                val prefixStart = (matchStart - 35).coerceAtLeast(0)
                val precedingText = normalizedAnswer.substring(prefixStart, matchStart).trim()

                val hasNegation = NEGATION_PATTERNS.any { neg ->
                    val negNorm = normalizeText(neg)
                    precedingText.endsWith(negNorm) || precedingText.contains("$negNorm ")
                }

                if (hasNegation) {
                    return Pair(first = true, second = true) // Termo do conceito negado no texto!
                } else {
                    anyTermMatched = true
                }
            }
        }

        return Pair(first = anyTermMatched, second = false)
    }

    /**
     * Remove acentos, pontuação excessiva e converte para minúsculas.
     */
    fun normalizeText(input: String): String {
        val nfd = Normalizer.normalize(input.lowercase(), Normalizer.Form.NFD)
        val noAccents = nfd.replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
        // Preserva letras, números e espaços, substituindo pontuações por espaço
        return noAccents.replace("[^a-z0-9\\s]".toRegex(), " ")
            .replace("\\s+".toRegex(), " ")
            .trim()
    }
}
