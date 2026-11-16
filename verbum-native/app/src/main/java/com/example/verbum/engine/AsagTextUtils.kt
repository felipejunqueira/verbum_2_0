package com.example.verbum.engine

import com.example.verbum.model.TheologicalConcept
import java.text.Normalizer
import kotlin.math.max
import kotlin.math.min

/**
 * Utilitários léxico-semânticos e morfológicos determinísticos para o motor ASAG e RAG local.
 */
object AsagTextUtils {

    const val STRICT_FUZZY_MIN_LENGTH = 6
    const val STRICT_STEM_MIN_LENGTH = 5
    const val MIN_FUZZY_SIMILARITY = 0.80f

    val NEGATION_TOKENS = setOf(
        "nao", "nunca", "jamais", "sem", "nem", "tampouco", "nada"
    )

    val NEGATION_PATTERNS = listOf(
        "nao", "não", "jamais", "nunca", "de forma alguma", "de modo algum",
        "nem", "tampouco", "falso que", "nao era", "não era", "nao foi", "não foi",
        "nada de", "sem qualquer"
    )

    val FUZZY_COLLISION_WORDS = setOf(
        "outro", "outra", "outros", "outras",
        "morta", "corta", "porta", "parte", "ponto",
        "forma", "foram", "mundo", "muito", "santo", "santa"
    )

    private val NON_ANSWER_TOKEN_SEQUENCES = listOf(
        listOf("nao", "sei"),
        listOf("nao", "me", "lembro"),
        listOf("sei", "la"),
        listOf("esqueci"),
        listOf("nao", "faco", "ideia")
    )

    private val SENTENCE_SPLIT_REGEX = Regex("[.?!;\\n]+")
    private val WHITESPACE_REGEX = Regex("\\s+")
    private val NON_ALPHANUMERIC_REGEX = Regex("[^a-z0-9\\s]")
    private val DIACRITICAL_MARKS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")

    private val PORTUGUESE_SUFFIXES = listOf(
        "amento", "imento", "idades", "idade", "istas", "ista",
        "acoes", "acao", "icoes", "icao", "mente",
        "ados", "adas", "ado", "ada",
        "idos", "idas", "ido", "ida",
        "icos", "icas", "ico", "ica",
        "osos", "osas", "oso", "osa",
        "eiros", "eiras", "eiro", "eira",
        "avam", "avas", "ava",
        "eram", "eras", "era",
        "iram", "iras", "ira",
        "aria", "eria", "iria",
        "ores", "oras", "or",
        "eza"
    )

    val NORMALIZED_NEGATION_PATTERN_TOKENS: List<List<String>> by lazy {
        NEGATION_PATTERNS.map { tokenize(it) }.filter { it.isNotEmpty() }.distinct()
    }

    fun normalizeText(input: String): String {
        val nfd = Normalizer.normalize(input.lowercase(), Normalizer.Form.NFD)
        val noAccents = nfd.replace(DIACRITICAL_MARKS_REGEX, "")
        return noAccents.replace(NON_ALPHANUMERIC_REGEX, " ")
            .replace(WHITESPACE_REGEX, " ")
            .trim()
    }

    fun tokenize(input: String): List<String> {
        val normalized = normalizeText(input)
        return if (normalized.isBlank()) emptyList() else normalized.split(WHITESPACE_REGEX)
    }

    fun splitIntoSentences(text: String): List<String> {
        if (text.isBlank()) return emptyList()
        return text.split(SENTENCE_SPLIT_REGEX)
            .map { it.trim() }
            .filter { it.isNotBlank() }
    }

    fun isNonAnswer(studentAnswer: String): Boolean {
        val tokens = tokenize(studentAnswer)
        if (tokens.isEmpty()) return true
        return NON_ANSWER_TOKEN_SEQUENCES.any { seq -> containsContiguousSequence(tokens, seq) }
    }

    fun containsContiguousSequence(haystack: List<String>, needle: List<String>): Boolean {
        if (needle.isEmpty() || haystack.size < needle.size) return false
        for (i in 0..(haystack.size - needle.size)) {
            var allEqual = true
            for (j in needle.indices) {
                if (haystack[i + j] != needle[j]) {
                    allEqual = false
                    break
                }
            }
            if (allEqual) return true
        }
        return false
    }

    fun levenshteinDistance(s1: String, s2: String): Int {
        if (s1 == s2) return 0
        if (s1.isEmpty()) return s2.length
        if (s2.isEmpty()) return s1.length

        val len1 = s1.length
        val len2 = s2.length
        var prev = IntArray(len2 + 1) { it }
        var curr = IntArray(len2 + 1)

        for (i in 0 until len1) {
            curr[0] = i + 1
            val c1 = s1[i]
            for (j in 0 until len2) {
                val cost = if (c1 == s2[j]) 0 else 1
                curr[j + 1] = min(curr[j] + 1, min(prev[j + 1] + 1, prev[j] + cost))
            }
            val temp = prev
            prev = curr
            curr = temp
        }
        return prev[len2]
    }

    fun levenshteinSimilarity(s1: String, s2: String): Float {
        if (s1 == s2) return 1.0f
        val maxLen = max(s1.length, s2.length)
        if (maxLen == 0) return 1.0f
        return (maxLen - levenshteinDistance(s1, s2)).toFloat() / maxLen.toFloat()
    }

    fun extractPortugueseStem(word: String): String {
        for (suffix in PORTUGUESE_SUFFIXES) {
            if (word.endsWith(suffix) && (word.length - suffix.length) >= STRICT_STEM_MIN_LENGTH) {
                return word.substring(0, word.length - suffix.length)
            }
        }
        if ((word.endsWith("res") || word.endsWith("zes") || word.endsWith("nes") || word.endsWith("les")) &&
            (word.length - 2) >= STRICT_STEM_MIN_LENGTH
        ) {
            return word.substring(0, word.length - 2)
        }
        if ((word.endsWith("as") || word.endsWith("os") || word.endsWith("es")) &&
            (word.length - 1) >= STRICT_STEM_MIN_LENGTH
        ) {
            return word.substring(0, word.length - 1)
        }
        return word
    }

    fun isStemMatch(word1: String, word2: String): Boolean {
        if (word1 == word2) return true
        if (word1.length < STRICT_STEM_MIN_LENGTH || word2.length < STRICT_STEM_MIN_LENGTH) return false
        val stem1 = extractPortugueseStem(word1)
        val stem2 = extractPortugueseStem(word2)
        return stem1.length >= STRICT_STEM_MIN_LENGTH &&
            stem2.length >= STRICT_STEM_MIN_LENGTH &&
            stem1 == stem2
    }

    fun isWordMatch(token: String, target: String, fuzzyThreshold: Float): Boolean {
        if (token == target) return true
        if (isStemMatch(token, target)) return true
        if (token in FUZZY_COLLISION_WORDS || target in FUZZY_COLLISION_WORDS) return false

        val minLen = min(token.length, target.length)
        if (minLen >= STRICT_FUZZY_MIN_LENGTH) {
            val effectiveThreshold = max(fuzzyThreshold, MIN_FUZZY_SIMILARITY)
            return levenshteinSimilarity(token, target) >= effectiveThreshold
        }
        return false
    }

    fun checkNegationWindow(tokens: List<String>, startIndex: Int, endIndex: Int, windowSize: Int): Boolean {
        val prevStart = max(0, startIndex - windowSize)
        val prevTokens = tokens.subList(prevStart, startIndex)

        if (prevTokens.any { it in NEGATION_TOKENS }) {
            return true
        }
        for (patternTokens in NORMALIZED_NEGATION_PATTERN_TOKENS) {
            if (containsContiguousSequence(prevTokens, patternTokens)) {
                return true
            }
        }
        if (endIndex < tokens.size) {
            val nextToken = tokens[endIndex]
            if (nextToken == "nao" || nextToken == "nunca" || nextToken == "jamais") {
                return true
            }
        }
        return false
    }

    fun buildPedagogicalFeedback(
        statusAvaliacao: String,
        matched: List<TheologicalConcept>,
        missing: List<TheologicalConcept>,
        negated: List<String>
    ): String {
        val alertNegation = if (negated.isNotEmpty()) {
            "Atenção à contradição detectada em: ${negated.joinToString(", ") { it.lowercase() }}. "
        } else ""

        return when (statusAvaliacao) {
            "CORRETO" -> {
                val praise = "Excelente raciocínio teológico! Você dominou integralmente este fundamento profético! 📖"
                val details = when {
                    matched.size >= 2 ->
                        "Você articulou perfeitamente os conceitos de ${matched[0].label.lowercase()} e ${matched[1].label.lowercase()}."
                    matched.isNotEmpty() ->
                        "Você explicou com exatidão o conceito de ${matched[0].label.lowercase()}."
                    else ->
                        "Sua resposta expressou com fidelidade os princípios requeridos pela rubrica."
                }
                "$praise $details Continue avançando na jornada profética!"
            }
            "PARCIALMENTE_CORRETO" -> {
                val hit = if (matched.isNotEmpty()) {
                    "Você acertou ao identificar ${matched.first().label.lowercase()}."
                } else ""
                val hint = if (missing.isNotEmpty()) {
                    "Para alcançar a pontuação máxima, certifique-se de fundamentar também ${missing.first().label.lowercase()}."
                } else ""
                listOf(
                    "Muito bem! Sua resposta demonstrou bom discernimento bíblico! 💡",
                    hit,
                    hint,
                    alertNegation.trim(),
                    "Você foi aprovado nesta etapa! Revise os detalhes indicados para gabaritar na próxima!"
                ).filter { it.isNotBlank() }.joinToString(" ")
            }
            else -> {
                if (matched.isNotEmpty()) {
                    "Bom início! Você já compreendeu ${matched.first().label.lowercase()}. " +
                        "${alertNegation}Entretanto, para alcançar a nota de aprovação, é necessário abordar: " +
                        "${missing.take(2).joinToString(" e ") { it.label.lowercase() }}. " +
                        "Releia o texto bíblico com atenção e tente mais uma vez — você consegue!"
                } else {
                    "${alertNegation}Sua resposta ainda não apresentou os conceitos essenciais requeridos pela rubrica. " +
                        "Focalize os seguintes pilares: ${missing.take(2).joinToString(" e ") { it.label.lowercase() }}. " +
                        "Revise a lição e tente novamente!"
                }
            }
        }
    }
}
