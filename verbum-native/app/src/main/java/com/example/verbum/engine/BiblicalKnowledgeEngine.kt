package com.example.verbum.engine

import kotlin.math.ln
import kotlin.math.max

/**
 * Resultado estruturado da busca determinística na base teológica local ([BiblicalKnowledgeCatalog]).
 */
data class KnowledgeQueryResult(
    val found: Boolean,
    val title: String,
    val atomicFacts: List<String>,
    val conciseAnswer: String,
    val biblicalReferences: List<String>,
    val confidence: Float
)

/**
 * Motor determinístico de RAG local (BM25 + token/stem matching em Kotlin puro, 0 MB de embeddings).
 */
object BiblicalKnowledgeEngine {

    private const val BM25_K1 = 1.5f
    private const val BM25_B = 0.65f
    private const val MIN_RAW_SCORE = 2.4f
    private const val MIN_CONFIDENCE = 0.25f

    private val STOPWORDS = setOf(
        "o", "a", "os", "as", "de", "do", "da", "dos", "das", "em", "no", "na", "nos", "nas",
        "e", "ou", "um", "uma", "uns", "umas", "que", "qual", "quais", "como", "por", "para",
        "com", "sem", "sobre", "entre", "ate", "me", "te", "se", "ao", "aos", "a", "eh", "e",
        "foi", "sao", "ser", "esta", "estao", "tem", "ter", "fale", "explique", "diga", "significa",
        "significam", "quem", "onde", "quando", "porque", "por", "acontece", "aconteceu", "sera"
    )

    private data class IndexedEntry(
        val entry: KnowledgeEntry,
        val primaryPhrases: List<List<String>>,
        val secondaryPhrases: List<List<String>>,
        val weightedTerms: Map<String, Float>,
        val docLength: Int
    )

    private val indexedEntries: List<IndexedEntry> by lazy {
        BiblicalKnowledgeCatalog.ENTRIES.map { entry ->
            val primaryPhrases = entry.primaryKeywords.map { AsagTextUtils.tokenize(it) }.filter { it.isNotEmpty() }
            val secondaryPhrases = entry.secondaryKeywords.map { AsagTextUtils.tokenize(it) }.filter { it.isNotEmpty() }
            val weights = mutableMapOf<String, Float>()

            fun accumulate(text: String, weight: Float) {
                for (tok in filterContentTokens(AsagTextUtils.tokenize(text))) {
                    weights[tok] = max(weights[tok] ?: 0f, weight)
                }
            }

            entry.primaryKeywords.forEach { accumulate(it, 3.2f) }
            entry.secondaryKeywords.forEach { accumulate(it, 1.8f) }
            accumulate(entry.title, 2.2f)
            entry.atomicFacts.forEach { accumulate(it, 0.9f) }

            val len = weights.size.coerceAtLeast(1)
            IndexedEntry(entry, primaryPhrases, secondaryPhrases, weights, len)
        }
    }

    private val avgDocLength: Float by lazy {
        indexedEntries.map { it.docLength }.average().toFloat().coerceAtLeast(1f)
    }

    private val idfByToken: Map<String, Float> by lazy {
        val docFreq = mutableMapOf<String, Int>()
        val n = indexedEntries.size.toFloat()
        for (doc in indexedEntries) {
            val seen = HashSet<String>()
            for (term in doc.weightedTerms.keys) {
                val canonical = stemOrSelf(term)
                if (seen.add(canonical)) {
                    docFreq[canonical] = (docFreq[canonical] ?: 0) + 1
                }
                if (term != canonical && seen.add(term)) {
                    docFreq[term] = (docFreq[term] ?: 0) + 1
                }
            }
        }
        docFreq.mapValues { (_, df) ->
            ln(1.0f + ((n - df + 0.5f) / (df + 0.5f))).coerceAtLeast(0.35f)
        }
    }

    @JvmStatic
    fun query(userQuery: String): KnowledgeQueryResult {
        val (bestEntry, confidence) = searchBestEntryWithConfidence(userQuery)
        if (bestEntry == null || confidence < MIN_CONFIDENCE) {
            return KnowledgeQueryResult(
                found = false,
                title = "Princípios Gerais de Daniel e Apocalipse",
                atomicFacts = listOf(
                    "Daniel foi selado até o tempo do fim (Dn 12:4) e o Apocalipse descortina seus símbolos em Cristo (Ap 1:1).",
                    "A hermenêutica historicista interpreta as profecias em linha contínua até a Segunda Vinda."
                ),
                conciseAnswer = "Posso ajudar com dúvidas bíblicas sobre Daniel (estátua, fornalha, quatro animais, 2300 dias), Apocalipse (sete igrejas, sete selos, três anjos, Nova Jerusalém), o Santuário Celestial, Gênesis 6 (Dilúvio), o Sábado de Êxodo 20 ou a Segunda Vinda e o estado dos mortos. Sobre qual desses temas você quer estudar agora?",
                biblicalReferences = listOf("Dn 12:4", "Ap 1:1-3", "2Pe 1:19-21"),
                confidence = 0.0f
            )
        }
        return KnowledgeQueryResult(
            found = true,
            title = bestEntry.title,
            atomicFacts = bestEntry.atomicFacts,
            conciseAnswer = bestEntry.conciseAnswer,
            biblicalReferences = bestEntry.biblicalReferences,
            confidence = confidence
        )
    }

    fun searchBestEntry(userQuery: String): KnowledgeEntry? {
        val (entry, confidence) = searchBestEntryWithConfidence(userQuery)
        return if (confidence >= MIN_CONFIDENCE) entry else null
    }

    private fun searchBestEntryWithConfidence(userQuery: String): Pair<KnowledgeEntry?, Float> {
        val fullQueryTokens = AsagTextUtils.tokenize(userQuery)
        val contentTokens = filterContentTokens(fullQueryTokens)
        if (contentTokens.isEmpty()) return null to 0.0f

        var bestDoc: IndexedEntry? = null
        var bestRawScore = 0f

        for (doc in indexedEntries) {
            var raw = 0f

            for (phrase in doc.primaryPhrases) {
                if (AsagTextUtils.containsContiguousSequence(fullQueryTokens, phrase)) {
                    raw += 4.5f * phrase.size.coerceAtMost(3)
                }
            }
            for (phrase in doc.secondaryPhrases) {
                if (AsagTextUtils.containsContiguousSequence(fullQueryTokens, phrase)) {
                    raw += 2.2f * phrase.size.coerceAtMost(3)
                }
            }

            for (qTok in contentTokens) {
                val tokenScore = bestTokenScoreInDoc(qTok, doc)
                if (tokenScore > 0f) {
                    val idf = idfFor(qTok)
                    val normTf = (tokenScore * (BM25_K1 + 1f)) /
                        (tokenScore + BM25_K1 * (1f - BM25_B + BM25_B * (doc.docLength / avgDocLength)))
                    raw += idf * normTf
                }
            }

            if (raw > bestRawScore) {
                bestRawScore = raw
                bestDoc = doc
            }
        }

        if (bestDoc == null || bestRawScore < MIN_RAW_SCORE) {
            return null to 0.0f
        }
        val maxTheoretical = (contentTokens.size * 3.5f).coerceAtLeast(6.0f)
        val confidence = (bestRawScore / maxTheoretical).coerceIn(0.25f, 1.0f)
        return bestDoc.entry to confidence
    }

    private fun bestTokenScoreInDoc(queryToken: String, doc: IndexedEntry): Float {
        doc.weightedTerms[queryToken]?.let { return it }
        if (queryToken.all { it.isDigit() }) return 0f

        var best = 0f
        for ((docToken, weight) in doc.weightedTerms) {
            if (docToken.all { it.isDigit() }) continue
            if (AsagTextUtils.isStemMatch(queryToken, docToken) ||
                AsagTextUtils.isWordMatch(queryToken, docToken, AsagTextUtils.MIN_FUZZY_SIMILARITY)
            ) {
                if (weight > best) best = weight * 0.90f
            }
        }
        return best
    }

    private fun filterContentTokens(tokens: List<String>): List<String> =
        tokens.filter { tok ->
            tok.length >= 2 && tok !in STOPWORDS
        }.distinct()

    private fun stemOrSelf(word: String): String =
        if (word.length >= AsagTextUtils.STRICT_STEM_MIN_LENGTH) {
            AsagTextUtils.extractPortugueseStem(word)
        } else {
            word
        }

    private fun idfFor(token: String): Float =
        idfByToken[token] ?: idfByToken[stemOrSelf(token)] ?: 1.6f
}
