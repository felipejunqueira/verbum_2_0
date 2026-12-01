package com.example.verbum.engine

import com.example.verbum.model.TheologicalConcept

/**
 * Camada determinística de invariantes (Orbis-4 Theory Layer) para blindar saídas de SLMs
 * contra inversão de papéis, contradição de nota, alucinações factuais e respostas vazias.
 */
object Orbis4OutputGuard {

    private val PROMPT_LEAK_MARKERS = listOf(
        "<start_of_turn>", "<end_of_turn>", "[sistema", "nota calculada pelo sistema",
        "fatos verificados:", "referencias biblicas:", "exclusivo:", "significado:",
        "erros: nenhum", "faltou: nenhum", "exemplo de estilo", "nota:",
        "o aluno acertou:", "o acertado", "correcao necessaria:", "faltou:"
    )

    private val ROLE_INVERSION_PHRASES = listOf(
        "voce me ajude", "sua pergunta", "aguardo sua resposta", "me diga qual",
        "espero sua resposta", "pode me responder", "escreva sua resposta"
    )

    private val HALLUCINATION_270M_PHRASES = listOf(
        "saude publica", "peca de ouro", "citrato", "descida dos anjos", "mais pacifica"
    )

    private val FAKE_BIBLICAL_CHAPTER_PHRASES = listOf(
        "daniel 13", "daniel 14", "apocalipse 23", "levitico 23", "john bradwell", "sete seismos"
    )

    private val POSITIVE_PRAISE_PHRASES = listOf("voce acertou", "parabens", "correto", "excelente", "nota 10")
    private val CONTRAST_QUALIFIERS = setOf("mas", "porem", "faltou", "entretanto", "todavia", "falta", "faltam", "precisa")
    private val NEGATIVE_CONTRADICTION_PHRASES = listOf("reprovado", "nota 0", "errou tudo", "nao acertou")
    private val NEGATION_ACK_TOKENS = setOf("mas", "porem", "atencao", "negacao", "contradicao", "equivoco", "revisar", "revise", "faltou")

    private val BOOK_ABBREVIATIONS = mapOf(
        "dn" to "daniel", "ap" to "apocalipse", "gn" to "genesis", "ex" to "exodo",
        "lv" to "levitico", "nm" to "numeros", "ez" to "ezequiel", "hb" to "hebreus",
        "ec" to "eclesiastes", "is" to "isaias", "mt" to "mateus", "lc" to "lucas",
        "jo" to "joao", "ed" to "esdras"
    )

    fun guardFeedback(
        rawOutput: String,
        score: Float,
        matched: List<TheologicalConcept>,
        missing: List<TheologicalConcept>,
        negated: List<String>,
        fallback: String
    ): String {
        val trimmed = rawOutput.trim()
        if (trimmed.length < 12) return fallback

        val normalized = AsagTextUtils.normalizeText(trimmed)
        if (normalized.isBlank()) return fallback
        if (containsAnyPhrase(normalized, PROMPT_LEAK_MARKERS)) return fallback
        if (containsAnyPhrase(normalized, ROLE_INVERSION_PHRASES)) return fallback
        if (containsAnyPhrase(normalized, HALLUCINATION_270M_PHRASES)) return fallback

        val tokens = AsagTextUtils.tokenize(trimmed)
        if (score < 6.0f && containsAnyPhrase(normalized, POSITIVE_PRAISE_PHRASES) && tokens.none { it in CONTRAST_QUALIFIERS }) {
            return fallback
        }
        if (score >= 9.0f && containsAnyPhrase(normalized, NEGATIVE_CONTRADICTION_PHRASES)) {
            return fallback
        }
        if (negated.isNotEmpty() && score < 6.0f && tokens.none { it in NEGATION_ACK_TOKENS }) {
            return fallback
        }

        val expectedKeywords = collectConceptKeywords(matched + missing)
        if (expectedKeywords.isNotEmpty() && !hasKeywordCoherence(tokens, expectedKeywords)) {
            return fallback
        }

        return trimmed
    }

    fun guardChatReply(rawOutput: String, retrievedEntry: KnowledgeEntry?, fallback: String): String =
        guardChatReply(
            rawOutput = rawOutput,
            atomicFacts = retrievedEntry?.atomicFacts.orEmpty(),
            references = retrievedEntry?.biblicalReferences.orEmpty(),
            fallback = fallback
        )

    fun guardChatReply(
        rawOutput: String,
        atomicFacts: List<String>,
        references: List<String>,
        fallback: String,
        userMessage: String = ""
    ): String {
        val trimmed = rawOutput.trim()
        if (trimmed.length < 15) return fallback

        val normalized = AsagTextUtils.normalizeText(trimmed)
        if (normalized.isBlank()) return fallback
        if (containsAnyPhrase(normalized, PROMPT_LEAK_MARKERS)) return fallback
        if (containsAnyPhrase(normalized, ROLE_INVERSION_PHRASES)) return fallback
        if (containsAnyPhrase(normalized, FAKE_BIBLICAL_CHAPTER_PHRASES)) return fallback
        if (containsAnyPhrase(normalized, HALLUCINATION_270M_PHRASES)) return fallback

        val outputTokens = AsagTextUtils.tokenize(trimmed)
        if (userMessage.isNotBlank() && isEchoReply(normalized, outputTokens, userMessage)) {
            return fallback
        }

        val anchors = collectChatAnchors(atomicFacts, references)
        if (anchors.isNotEmpty() && outputTokens.none { tok -> tok in anchors || anchors.any { AsagTextUtils.isStemMatch(tok, it) } }) {
            return fallback
        }

        return trimmed
    }

    private fun isEchoReply(normalizedOutput: String, outputTokens: List<String>, userMessage: String): Boolean {
        val userTokens = AsagTextUtils.tokenize(userMessage)
        if (userTokens.isEmpty()) return false
        val overlap = outputTokens.count { it in userTokens }.toFloat() / outputTokens.size.coerceAtLeast(1)
        return normalizedOutput == AsagTextUtils.normalizeText(userMessage) ||
            (outputTokens.size <= userTokens.size + 3 && overlap >= 0.80f)
    }

    private fun hasKeywordCoherence(tokens: List<String>, expectedKeywords: List<String>): Boolean =
        expectedKeywords.any { kw ->
            val kwTokens = AsagTextUtils.tokenize(kw)
            if (kwTokens.size > 1) {
                AsagTextUtils.containsContiguousSequence(tokens, kwTokens)
            } else {
                val target = kwTokens.firstOrNull() ?: ""
                target.isNotEmpty() && tokens.any { AsagTextUtils.isWordMatch(it, target, AsagTextUtils.MIN_FUZZY_SIMILARITY) }
            }
        }

    private fun containsAnyPhrase(normalizedText: String, phrases: List<String>): Boolean {
        val tokens = normalizedText.split(" ").filter { it.isNotBlank() }
        return phrases.any { rawPhrase ->
            val normPhrase = AsagTextUtils.normalizeText(rawPhrase)
            val phraseTokens = normPhrase.split(" ").filter { it.isNotBlank() }
            if (phraseTokens.size <= 1) normalizedText.contains(normPhrase)
            else AsagTextUtils.containsContiguousSequence(tokens, phraseTokens)
        }
    }

    private fun collectConceptKeywords(concepts: List<TheologicalConcept>): List<String> {
        val terms = mutableSetOf<String>()
        for (concept in concepts) {
            concept.keywords.mapTo(terms) { AsagTextUtils.normalizeText(it) }
            AsagTextUtils.tokenize(concept.label).filterTo(terms) { it.length >= 5 }
        }
        return terms.filter { it.length >= 4 }
    }

    private fun collectChatAnchors(atomicFacts: List<String>, references: List<String>): Set<String> {
        val anchors = mutableSetOf<String>()
        for (ref in references) {
            for (tok in AsagTextUtils.normalizeText(ref).split(" ")) {
                if (tok.length >= 2 && !tok.all { it.isDigit() }) {
                    BOOK_ABBREVIATIONS[tok]?.let { anchors.add(it) }
                    anchors.add(tok)
                }
            }
        }
        for (fact in atomicFacts) {
            for (tok in AsagTextUtils.tokenize(fact)) {
                if (tok.length >= 5 || (tok.length >= 3 && tok.all { it.isDigit() })) {
                    anchors.add(tok)
                }
            }
        }
        return anchors
    }
}
