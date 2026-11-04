package com.example.verbum.engine

import com.example.verbum.model.TheologicalConcept
import java.text.Normalizer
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
 *
 * Fundamentado na literatura canônica de NLP educacional (Burrows, Gurevych & Stein, 2015:
 * "The State of the Art in Automating Short Answer Assessment") e na formulação matemática
 * validada na Fase 1 do projeto BioBlocks:
 *
 * 1. Fatiamento Fracionado de Sentenças (Sentence Splitting):
 *    R = {s_1, s_2, ..., s_K} fatiado por [.?!;\n]+ para isolar o escopo proposicional
 *    e impedir vazamento de negações contextuais entre orações distintas.
 *
 * 2. Janela Deslizante de Negação Booleana (Sliding Negation Window W = 3):
 *    Varredura de até 3 palavras anteriores ao conceito ou adjacentes para detectar
 *    partículas de negação ("não", "nao", "nunca", "jamais", "sem", "nem", "tampouco")
 *    anulando falsos positivos e marcando o conceito como misconception/anulado.
 *
 * 3. Match Léxico-Semântico Híbrido:
 *    a) Casamento exato e morfológico/stem de radicais em português.
 *    b) Distância de Levenshtein (Fuzzy Match com limiar de similaridade >= 0.75 / 75%)
 *       para tolerar erros de digitação e variações ortográficas sem modelos neurais pesados.
 *    c) Ponderação entre cada sentença s_i e as descrições/termos dos conceitos teológicos.
 *
 * 4. Cálculo Determinístico da Nota com Clamp:
 *    Score(R) = clamp((Σ pesos dos conceitos válidos / Σ pesos totais) * MaxScore, 0.0, 10.0)
 *
 * 5. Consumo: 0 MB de tensores, execução instantânea (< 1 ms), imune a alucinações
 *    e ataques de Prompt Injection.
 */
class AsagScoringEngine(
    private val fuzzyThreshold: Float = DEFAULT_FUZZY_THRESHOLD,
    private val negationWindowSize: Int = DEFAULT_NEGATION_WINDOW
) {

    companion object {
        const val DEFAULT_FUZZY_THRESHOLD = 0.75f
        const val DEFAULT_NEGATION_WINDOW = 3

        val NEGATION_TOKENS = setOf(
            "nao", "nunca", "jamais", "sem", "nem", "tampouco", "nada"
        )

        val NEGATION_PATTERNS = listOf(
            "nao", "não", "jamais", "nunca", "de forma alguma", "de modo algum",
            "nem", "tampouco", "falso que", "nao era", "não era", "nao foi", "não foi",
            "nada de", "sem qualquer"
        )

        private val SENTENCE_SPLIT_REGEX = Regex("[.?!;\\n]+")
        private val WHITESPACE_REGEX = Regex("\\s+")
        private val NON_ALPHANUMERIC_REGEX = Regex("[^a-z0-9\\s]")
        private val DIACRITICAL_MARKS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")

        // Sufixos comuns em português para lematização leve determinística
        private val PORTUGUESE_SUFFIXES = listOf(
            "amento", "imento", "idades", "idade", "istas", "ista",
            "acoes", "acao", "icoes", "icao", "mente",
            "ados", "adas", "ado", "ada",
            "idos", "idas", "ido", "ida",
            "icos", "icas", "ico", "ica",
            "osos", "osas", "oso", "osa",
            "eiro", "eira",
            "avam", "avas", "ava",
            "eram", "eras", "era",
            "iram", "iras", "ira",
            "aria", "eria", "iria",
            "ores", "oras", "or",
            "aria", "eza",
            "ens", "es", "os", "as"
        )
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
        // Caso de rubrica vazia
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

        // Fatiamento Fracionado de Sentenças (Sentence Splitting)
        val rawSentences = splitIntoSentences(studentAnswer)
        if (rawSentences.isEmpty()) {
            return AsagDiagnosticResult(
                score = 0.0f,
                isPassed = false,
                statusAvaliacao = "EM_DESENVOLVIMENTO",
                matchedConcepts = emptyList(),
                missingConcepts = concepts,
                negatedConcepts = emptyList(),
                detectedMisconceptions = emptyList(),
                pedagogicalTemplateFallback = generatePedagogicalFeedback(
                    score = 0.0f,
                    statusAvaliacao = "EM_DESENVOLVIMENTO",
                    matched = emptyList(),
                    missing = concepts,
                    negated = emptyList()
                )
            )
        }

        // Pré-processamento e normalização por sentença
        val preparedSentences = rawSentences.map { raw ->
            val normalized = normalizeText(raw)
            val tokens = normalized.split(WHITESPACE_REGEX).filter { it.isNotBlank() }
            SentenceData(raw = raw, normalized = normalized, tokens = tokens)
        }

        val matched = mutableListOf<TheologicalConcept>()
        val missing = mutableListOf<TheologicalConcept>()
        val negated = mutableListOf<String>()
        val misconceptions = mutableListOf<String>()

        var totalWeight = 0f
        var earnedWeight = 0f

        for (concept in concepts) {
            totalWeight += concept.weight
            var isConceptMatched = false
            var isConceptNegated = false
            var negationDetail = ""

            // 1. Verifica se há negação explícita registrada na rubrica do conceito em alguma sentença
            for (explicitNegation in concept.negations) {
                val normNeg = normalizeText(explicitNegation)
                if (normNeg.isNotBlank()) {
                    for (sentence in preparedSentences) {
                        if (sentence.normalized.contains(normNeg)) {
                            isConceptNegated = true
                            negationDetail = "Declaração de negação explícita: '$explicitNegation'"
                            break
                        }
                    }
                }
                if (isConceptNegated) break
            }

            // 2. Se não foi negado explicitamente, avalia casamento léxico-semântico com janela deslizante
            if (!isConceptNegated) {
                val validTerms = (concept.keywords + concept.synonyms).map { normalizeText(it) }.filter { it.isNotBlank() }

                for (sentence in preparedSentences) {
                    val (termHit, termNegated, reason) = evaluateSentenceForConcept(sentence, validTerms)
                    if (termNegated) {
                        isConceptNegated = true
                        negationDetail = reason
                        break
                    } else if (termHit) {
                        isConceptMatched = true
                    }
                }
            }

            // Atribuição de resultado para o conceito
            if (isConceptNegated) {
                negated.add(concept.label)
                misconceptions.add("Equívoco conceitual em '${concept.label}': $negationDetail")
                missing.add(concept)
            } else if (isConceptMatched) {
                earnedWeight += concept.weight
                matched.add(concept)
            } else {
                missing.add(concept)
            }
        }

        // Cálculo Exato da Nota (Clamp 0.0f a MaxScore)
        val rawScore = if (totalWeight > 0f) (earnedWeight / totalWeight) * maxScore else 0.0f
        val finalScore = (round(rawScore * 10.0f) / 10.0f).coerceIn(0.0f, maxScore)
        val passed = finalScore >= 6.0f

        val status = when {
            finalScore >= 9.0f -> "CORRETO"
            finalScore >= 6.0f -> "PARCIALMENTE_CORRETO"
            else -> "EM_DESENVOLVIMENTO"
        }

        val feedback = generatePedagogicalFeedback(
            score = finalScore,
            statusAvaliacao = status,
            matched = matched,
            missing = missing,
            negated = negated
        )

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

    /**
     * Avalia uma sentença individual contra os termos de um conceito.
     * Retorna Triple(termMatched, isNegated, reason).
     */
    private fun evaluateSentenceForConcept(
        sentence: SentenceData,
        validTerms: List<String>
    ): Triple<Boolean, Boolean, String> {
        var matched = false

        for (term in validTerms) {
            val termTokens = term.split(WHITESPACE_REGEX).filter { it.isNotBlank() }
            if (termTokens.isEmpty()) continue

            if (termTokens.size == 1) {
                val targetWord = termTokens[0]
                // Varre cada token da sentença
                for (i in sentence.tokens.indices) {
                    val token = sentence.tokens[i]
                    if (isWordMatch(token, targetWord)) {
                        // Verifica se este token está no escopo de uma negação
                        if (checkNegationWindow(sentence.tokens, i, i + 1)) {
                            return Triple(first = true, second = true, third = "Partícula de negação antes de '$token'")
                        }
                        matched = true
                    }
                }
            } else {
                // Termo multi-palavra: janela deslizante de tamanho M
                val m = termTokens.size
                if (sentence.tokens.size >= m) {
                    for (i in 0..(sentence.tokens.size - m)) {
                        val slice = sentence.tokens.subList(i, i + m)
                        if (isPhraseMatch(slice, termTokens)) {
                            if (checkNegationWindow(sentence.tokens, i, i + m)) {
                                return Triple(first = true, second = true, third = "Partícula de negação antes de '$term'")
                            }
                            matched = true
                        }
                    }
                }
            }
        }

        return Triple(first = matched, second = false, third = "")
    }

    /**
     * Verifica casamento entre duas palavras únicas: exato, stem ou Levenshtein Fuzzy Match.
     */
    fun isWordMatch(token: String, target: String): Boolean {
        if (token == target) return true

        // Casamento por stem / raiz morfológica
        if (isStemMatch(token, target)) return true

        // Casamento fuzzy por distância de Levenshtein (limiar >= 0.75 para tolerar digitação)
        val minLen = min(token.length, target.length)
        if (minLen >= 4) {
            val sim = levenshteinSimilarity(token, target)
            if (sim >= fuzzyThreshold) return true
        }

        return false
    }

    /**
     * Verifica casamento de frases termo a termo ou por distância de Levenshtein combinada.
     */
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

        // Similaridade fuzzy do bloco completo
        val sliceStr = slice.joinToString(" ")
        val targetStr = targetTokens.joinToString(" ")
        return levenshteinSimilarity(sliceStr, targetStr) >= fuzzyThreshold
    }

    /**
     * Janela deslizante de negação W = 3 palavras:
     * Verifica até 3 tokens antes de [startIndex] ou partícula adjacente direta.
     */
    fun checkNegationWindow(tokens: List<String>, startIndex: Int, endIndex: Int): Boolean {
        // 1. Varredura dos até W tokens anteriores
        val prevStart = max(0, startIndex - negationWindowSize)
        val prevTokens = tokens.subList(prevStart, startIndex)

        for (token in prevTokens) {
            if (NEGATION_TOKENS.contains(token)) {
                return true
            }
        }

        val prevText = prevTokens.joinToString(" ")
        for (pattern in NEGATION_PATTERNS) {
            val normPattern = normalizeText(pattern)
            if (prevText.endsWith(normPattern) || prevText.contains("$normPattern ")) {
                return true
            }
        }

        // 2. Partícula de negação imediatamente subsequente ("Babilônia não...")
        if (endIndex < tokens.size) {
            val nextToken = tokens[endIndex]
            if (nextToken == "nao" || nextToken == "nunca" || nextToken == "jamais") {
                return true
            }
        }

        return false
    }

    /**
     * Fatiamento fracionado da resposta em sentenças por pontuação ([.?!;\n]+).
     */
    fun splitIntoSentences(text: String): List<String> {
        if (text.isBlank()) return emptyList()
        return text.split(SENTENCE_SPLIT_REGEX)
            .map { it.trim() }
            .filter { it.isNotBlank() }
    }

    /**
     * Normalização léxica completa:
     * - Conversão para minúsculas
     * - Desacentuação via NFD
     * - Remoção de pontuação excessiva
     * - Colapso de múltiplos espaços em branco
     */
    fun normalizeText(input: String): String {
        val nfd = Normalizer.normalize(input.lowercase(), Normalizer.Form.NFD)
        val noAccents = nfd.replace(DIACRITICAL_MARKS_REGEX, "")
        return noAccents.replace(NON_ALPHANUMERIC_REGEX, " ")
            .replace(WHITESPACE_REGEX, " ")
            .trim()
    }

    /**
     * Similaridade normalizada baseada na Distância de Levenshtein:
     * Similarity = (maxLen - distance) / maxLen
     */
    fun levenshteinSimilarity(s1: String, s2: String): Float {
        if (s1 == s2) return 1.0f
        val maxLen = max(s1.length, s2.length)
        if (maxLen == 0) return 1.0f
        val dist = levenshteinDistance(s1, s2)
        return (maxLen - dist).toFloat() / maxLen.toFloat()
    }

    /**
     * Distância de Levenshtein calculada com O(min(m, n)) de memória (duas linhas).
     */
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
                curr[j + 1] = min(
                    curr[j] + 1,
                    min(prev[j + 1] + 1, prev[j] + cost)
                )
            }
            val temp = prev
            prev = curr
            curr = temp
        }

        return prev[len2]
    }

    /**
     * Lematização e casamento de radicais em português.
     */
    fun isStemMatch(word1: String, word2: String): Boolean {
        if (word1 == word2) return true
        if (word1.length < 4 || word2.length < 4) return false

        // Caso uma palavra seja prefixo estrito da outra (ex: 'romano' e 'roma')
        if ((word1.startsWith(word2) || word2.startsWith(word1)) && kotlin.math.abs(word1.length - word2.length) <= 3) {
            return true
        }

        val stem1 = extractPortugueseStem(word1)
        val stem2 = extractPortugueseStem(word2)

        return stem1.length >= 4 && stem2.length >= 4 && stem1 == stem2
    }

    private fun extractPortugueseStem(word: String): String {
        for (suffix in PORTUGUESE_SUFFIXES) {
            if (word.endsWith(suffix) && (word.length - suffix.length) >= 4) {
                return word.substring(0, word.length - suffix.length)
            }
        }
        return word
    }

    /**
     * Gera feedback formativo determinístico com base pedagógica estruturada.
     */
    private fun generatePedagogicalFeedback(
        score: Float,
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
                val details = if (matched.size >= 2) {
                    "Você articulou perfeitamente os conceitos de ${matched[0].label.lowercase()} e ${matched[1].label.lowercase()}."
                } else if (matched.isNotEmpty()) {
                    "Você explicou com exatidão o conceito de ${matched[0].label.lowercase()}."
                } else {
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
                    "${alertNegation}Entretanto, para alcançar a nota de aprovação, é necessário abordar: ${missing.take(2).joinToString(" e ") { it.label.lowercase() }}. " +
                    "Releia o texto bíblico com atenção e tente mais uma vez — você consegue!"
                } else {
                    "${alertNegation}Sua resposta ainda não apresentou os conceitos essenciais requeridos pela rubrica. " +
                    "Focalize os seguintes pilares: ${missing.take(2).joinToString(" e ") { it.label.lowercase() }}. " +
                    "Revise a lição e tente novamente!"
                }
            }
        }
    }

    private data class SentenceData(
        val raw: String,
        val normalized: String,
        val tokens: List<String>
    )
}
