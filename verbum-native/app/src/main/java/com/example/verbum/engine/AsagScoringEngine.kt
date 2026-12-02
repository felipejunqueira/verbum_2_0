package com.example.verbum.engine

import com.example.verbum.model.TheologicalConcept
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round

/**
 * Objeto Estruturado Imutável com o diagnóstico e pontuação da avaliação ASAG.
 *
 * @param score Nota exata de 0.0 a 10.0 calculada pelo motor.
 * @param isPassed Indica se atingiu o limiar de aprovação (score >= 6.0).
 * @param statusAvaliacao Classificação do desempenho ("CORRETO", "PARCIALMENTE_CORRETO", "EM_DESENVOLVIMENTO").
 * @param matchedConcepts Lista de conceitos da rubrica validados com sucesso.
 * @param missingConcepts Lista de conceitos da rubrica ausentes na resposta.
 * @param negatedConcepts Lista de rótulos dos conceitos anulados por negação textual.
 * @param detectedMisconceptions Descrições analíticas de equívocos conceituais identificados.
 * @param pedagogicalTemplateFallback Feedback pedagógico formativo determinístico de alta qualidade.
 */
data class AsagDiagnosticResult(
    val score: Float,
    val isPassed: Boolean,
    val statusAvaliacao: String,
    val matchedConcepts: List<TheologicalConcept>,
    val missingConcepts: List<TheologicalConcept>,
    val negatedConcepts: List<String>,
    val detectedMisconceptions: List<String>,
    val pedagogicalTemplateFallback: String
) {
    val totalConceptsCount: Int
        get() = matchedConcepts.size + missingConcepts.size

    val progressFraction: Float
        get() = if (totalConceptsCount > 0) matchedConcepts.size.toFloat() / totalConceptsCount else 0f
}

/**
 * Motor Científico de Avaliação Automática de Respostas Curtas (ASAG).
 * Executa fatiamento de sentenças, janela de negação booleana W = 3, detecção de não-resposta,
 * casamento léxico-morfológico estrito e cálculo determinístico da nota com 0 MB de tensores.
 */
class AsagScoringEngine(
    private val fuzzyThreshold: Float = DEFAULT_FUZZY_THRESHOLD,
    private val negationWindowSize: Int = DEFAULT_NEGATION_WINDOW
) {

    companion object {
        const val DEFAULT_FUZZY_THRESHOLD = 0.80f
        const val DEFAULT_NEGATION_WINDOW = 3

        val NEGATION_TOKENS = AsagTextUtils.NEGATION_TOKENS
        val NEGATION_PATTERNS = AsagTextUtils.NEGATION_PATTERNS
    }

    /**
     * Executa a avaliação diagnóstica estruturada de respostas curtas (ASAG).
     */
    fun evaluateDiagnostic(
        concepts: List<TheologicalConcept>,
        studentAnswer: String,
        maxScore: Float = 10.0f
    ): AsagDiagnosticResult = evaluate(concepts, studentAnswer, maxScore)

    /**
     * Avalia uma resposta discursiva do aluno contra uma rubrica de conceitos.
     */
    fun evaluate(
        concepts: List<TheologicalConcept>,
        studentAnswer: String,
        maxScore: Float = 10.0f
    ): AsagDiagnosticResult {
        if (concepts.isEmpty()) {
            return AsagDiagnosticResult(
                score = maxScore,
                isPassed = true,
                statusAvaliacao = "CORRETO",
                matchedConcepts = emptyList(),
                missingConcepts = emptyList(),
                negatedConcepts = emptyList(),
                detectedMisconceptions = emptyList(),
                pedagogicalTemplateFallback = "Nenhum conceito teológico obrigatório foi cadastrado para esta questão."
            )
        }

        val rawSentences = splitIntoSentences(studentAnswer)
        if (rawSentences.isEmpty() || AsagTextUtils.isNonAnswer(studentAnswer)) {
            return zeroScoreResult(concepts)
        }

        val preparedSentences = rawSentences.map { raw ->
            val normalized = normalizeText(raw)
            val tokens = if (normalized.isBlank()) emptyList() else normalized.split(Regex("\\s+"))
            SentenceData(normalized = normalized, tokens = tokens)
        }

        val matched = mutableListOf<TheologicalConcept>()
        val missing = mutableListOf<TheologicalConcept>()
        val negated = mutableListOf<String>()
        val misconceptions = mutableListOf<String>()

        var totalWeight = 0f
        var earnedWeight = 0f

        for (concept in concepts) {
            totalWeight += concept.weight
            val outcome = evaluateConcept(concept, preparedSentences)
            if (outcome.isNegated) {
                negated.add(concept.label)
                misconceptions.add("Equívoco conceitual em '${concept.label}': ${outcome.reason}")
                missing.add(concept)
            } else if (outcome.isMatched) {
                earnedWeight += concept.weight
                matched.add(concept)
            } else {
                missing.add(concept)
            }
        }

        val rawScore = if (totalWeight > 0f) (earnedWeight / totalWeight) * maxScore else 0.0f
        val finalScore = (round(rawScore * 10.0f) / 10.0f).coerceIn(0.0f, maxScore)
        val passed = finalScore >= 6.0f

        val status = when {
            finalScore >= 9.0f -> "CORRETO"
            finalScore >= 6.0f -> "PARCIALMENTE_CORRETO"
            else -> "EM_DESENVOLVIMENTO"
        }

        val feedback = AsagTextUtils.buildPedagogicalFeedback(status, matched, missing, negated)
        return AsagDiagnosticResult(
            score = finalScore,
            isPassed = passed,
            statusAvaliacao = status,
            matchedConcepts = matched,
            missingConcepts = missing,
            negatedConcepts = negated,
            detectedMisconceptions = misconceptions,
            pedagogicalTemplateFallback = feedback
        )
    }

    private fun zeroScoreResult(concepts: List<TheologicalConcept>): AsagDiagnosticResult {
        val status = "EM_DESENVOLVIMENTO"
        return AsagDiagnosticResult(
            score = 0.0f,
            isPassed = false,
            statusAvaliacao = status,
            matchedConcepts = emptyList(),
            missingConcepts = concepts,
            negatedConcepts = emptyList(),
            detectedMisconceptions = emptyList(),
            pedagogicalTemplateFallback = AsagTextUtils.buildPedagogicalFeedback(
                statusAvaliacao = status,
                matched = emptyList(),
                missing = concepts,
                negated = emptyList()
            )
        )
    }

    private fun evaluateConcept(
        concept: TheologicalConcept,
        sentences: List<SentenceData>
    ): ConceptOutcome {
        for (explicitNegation in concept.negations) {
            val negTokens = AsagTextUtils.tokenize(explicitNegation)
            if (negTokens.isNotEmpty() && sentences.any { AsagTextUtils.containsContiguousSequence(it.tokens, negTokens) }) {
                return ConceptOutcome(
                    isMatched = false,
                    isNegated = true,
                    reason = "Declaração de negação explícita: '$explicitNegation'"
                )
            }
        }

        val validTerms = (concept.keywords + concept.synonyms)
            .map { normalizeText(it) }
            .filter { it.isNotBlank() }
        val canonicalSequences = extractCanonicalTokenSequences(concept)

        var matched = false
        for (sentence in sentences) {
            val (termHit, termNegated, reason) = evaluateSentenceForConcept(
                sentence = sentence,
                validTerms = validTerms,
                canonicalSequences = canonicalSequences
            )
            if (termNegated) {
                return ConceptOutcome(isMatched = false, isNegated = true, reason = reason)
            }
            if (termHit) matched = true
        }
        return ConceptOutcome(isMatched = matched, isNegated = false, reason = "")
    }

    private fun evaluateSentenceForConcept(
        sentence: SentenceData,
        validTerms: List<String>,
        canonicalSequences: List<List<String>>
    ): Triple<Boolean, Boolean, String> {
        var matched = false
        for (term in validTerms) {
            val termTokens = term.split(" ").filter { it.isNotBlank() }
            if (termTokens.isEmpty()) continue

            if (termTokens.size == 1) {
                val targetWord = termTokens[0]
                for (i in sentence.tokens.indices) {
                    val token = sentence.tokens[i]
                    if (isWordMatch(token, targetWord)) {
                        if (checkNegationWindow(sentence.tokens, i, i + 1) &&
                            !isCanonicalNegationSpan(sentence.tokens, i, i + 1, canonicalSequences)
                        ) {
                            return Triple(true, true, "Partícula de negação antes de '$token'")
                        }
                        matched = true
                    }
                }
            } else {
                val m = termTokens.size
                if (sentence.tokens.size >= m) {
                    for (i in 0..(sentence.tokens.size - m)) {
                        val slice = sentence.tokens.subList(i, i + m)
                        if (isPhraseMatch(slice, termTokens)) {
                            if (checkNegationWindow(sentence.tokens, i, i + m) &&
                                !isCanonicalNegationSpan(sentence.tokens, i, i + m, canonicalSequences)
                            ) {
                                return Triple(true, true, "Partícula de negação antes de '$term'")
                            }
                            matched = true
                        }
                    }
                }
            }
        }
        return Triple(matched, false, "")
    }

    private fun extractCanonicalTokenSequences(concept: TheologicalConcept): List<List<String>> =
        (listOf(concept.label, concept.description, concept.atomicStatement) +
            concept.keywords + concept.synonyms + concept.alternativeStatements)
            .map { AsagTextUtils.tokenize(it) }
            .filter { it.isNotEmpty() }

    private fun isCanonicalNegationSpan(
        tokens: List<String>,
        startIndex: Int,
        endIndex: Int,
        canonicalSequences: List<List<String>>
    ): Boolean {
        val prevStart = max(0, startIndex - negationWindowSize)
        var foundTrigger = false
        for (k in prevStart until startIndex) {
            val tok = tokens[k]
            val matchesPatternStart = AsagTextUtils.NORMALIZED_NEGATION_PATTERN_TOKENS.any { pat ->
                k + pat.size <= startIndex && tokens.subList(k, k + pat.size) == pat
            }
            if (tok in NEGATION_TOKENS || matchesPatternStart) {
                foundTrigger = true
                val span = tokens.subList(k, endIndex)
                if (canonicalSequences.none { seq -> AsagTextUtils.containsContiguousSequence(seq, span) }) {
                    return false
                }
            }
        }
        if (endIndex < tokens.size && tokens[endIndex] in setOf("nao", "nunca", "jamais")) {
            foundTrigger = true
            val span = tokens.subList(startIndex, endIndex + 1)
            if (canonicalSequences.none { seq -> AsagTextUtils.containsContiguousSequence(seq, span) }) {
                return false
            }
        }
        return foundTrigger
    }

    fun isWordMatch(token: String, target: String): Boolean =
        AsagTextUtils.isWordMatch(token, target, fuzzyThreshold)

    private fun isPhraseMatch(slice: List<String>, targetTokens: List<String>): Boolean {
        if (slice.size != targetTokens.size) return false
        var allMatch = true
        for (j in slice.indices) {
            if (!isWordMatch(slice[j], targetTokens[j])) {
                allMatch = false
                break
            }
        }
        if (allMatch) return true

        val sliceStr = slice.joinToString(" ")
        val targetStr = targetTokens.joinToString(" ")
        if (min(sliceStr.length, targetStr.length) < AsagTextUtils.STRICT_FUZZY_MIN_LENGTH) {
            return false
        }
        val effectiveThreshold = max(fuzzyThreshold, AsagTextUtils.MIN_FUZZY_SIMILARITY)
        return levenshteinSimilarity(sliceStr, targetStr) >= effectiveThreshold
    }

    fun checkNegationWindow(tokens: List<String>, startIndex: Int, endIndex: Int): Boolean =
        AsagTextUtils.checkNegationWindow(tokens, startIndex, endIndex, negationWindowSize)

    fun splitIntoSentences(text: String): List<String> =
        AsagTextUtils.splitIntoSentences(text)

    fun normalizeText(input: String): String =
        AsagTextUtils.normalizeText(input)

    fun levenshteinSimilarity(s1: String, s2: String): Float =
        AsagTextUtils.levenshteinSimilarity(s1, s2)

    fun levenshteinDistance(s1: String, s2: String): Int =
        AsagTextUtils.levenshteinDistance(s1, s2)

    fun isStemMatch(word1: String, word2: String): Boolean =
        AsagTextUtils.isStemMatch(word1, word2)

    private data class SentenceData(val normalized: String, val tokens: List<String>)
    private data class ConceptOutcome(val isMatched: Boolean, val isNegated: Boolean, val reason: String)
}
