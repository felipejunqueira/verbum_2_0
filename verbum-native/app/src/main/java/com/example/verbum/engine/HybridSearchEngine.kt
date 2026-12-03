package com.example.verbum.engine

import android.content.Context
import com.example.verbum.model.HybridSearchHit
import com.example.verbum.model.HybridSearchResult
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Motor de Busca Híbrida (Engrenagem 2 do Compound AI — Fluxo 1 Chat de Domínio Fechado):
 * 1. Busca Lexical via `SQLite FTS5 BM25` ([KnowledgeGraphEngine.searchPassagesFts]).
 * 2. Busca Semântica via vetores densos `int8` (`assets/vetores_passagens_int8.bin` ou fallback
 *    dinâmico via [DenseEmbeddingEncoder]).
 * 3. Fusão por `Reciprocal Rank Fusion (RRF, k = 60)` sem necessidade de calibrar escalas incompatíveis.
 *
 * Também expõe [searchFtsOnly] para o Fluxo 2 (Corretor Discursivo ASAG), mantendo 0 MB de RAM
 * extra e deixando o Cross-Encoder NLI residente na memória sem evicção pelo [NeuroSymbolicMemoryManager].
 */
class HybridSearchEngine(
    private val knowledgeGraph: KnowledgeGraphEngine,
    private val embeddingEncoder: DenseEmbeddingEncoder? = null,
    private val context: Context? = null,
    private val memoryManager: NeuroSymbolicMemoryManager? = null,
    private val precomputedAssetName: String = ModelFileManager.PASSAGE_VECTORS_ASSET_NAME,
    precomputedPassageVectors: Map<Int, ByteArray>? = null
) {
    companion object {
        const val RRF_K = 60f
        private const val FTS_CANDIDATES = 20
        private const val VECTOR_CANDIDATES = 20
        private const val MAX_VECTOR_CACHE_SIZE = 64
        private val WHITESPACE_REGEX = Regex("\\s+")
        private val MAGIC_HEADER = byteArrayOf('V'.code.toByte(), 'E'.code.toByte(), 'M'.code.toByte(), 'B'.code.toByte())

        /**
         * Decodifica arquivo binário little-endian `vetores_passagens_int8.bin`:
         * `[4B "VEMB"][int32 count][int32 dim][count * dim int8]`.
         */
        fun parseVectorsBinary(
            bytes: ByteArray,
            orderedPassages: List<GraphPassage>
        ): Map<Int, ByteArray> {
            if (bytes.size < 12 || orderedPassages.isEmpty()) return emptyMap()
            for (i in 0..3) {
                if (bytes[i] != MAGIC_HEADER[i]) return emptyMap()
            }
            val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            buf.position(4)
            val count = buf.int
            val dim = buf.int
            if (count <= 0 || dim <= 0 || count != orderedPassages.size) return emptyMap()
            val expectedBytes = 12L + count.toLong() * dim.toLong()
            if (bytes.size.toLong() < expectedBytes) return emptyMap()

            val out = LinkedHashMap<Int, ByteArray>(count)
            for (i in 0 until count) {
                val vec = ByteArray(dim)
                buf.get(vec)
                out[orderedPassages[i].id] = vec
            }
            return out
        }
    }

    private val vectorLock = Any()
    private var cachedPassageVectors: Map<Int, ByteArray>? = precomputedPassageVectors
    private var attemptedAssetLoad: Boolean = precomputedPassageVectors != null

    private val queryFloatCache = object : LinkedHashMap<String, FloatArray>(MAX_VECTOR_CACHE_SIZE, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, FloatArray>?): Boolean =
            size > MAX_VECTOR_CACHE_SIZE
    }

    val isDenseSearchAvailable: Boolean
        get() = embeddingEncoder?.isAvailable == true

    private suspend fun <T> withEmbedderRuntime(block: () -> T): T {
        val mm = memoryManager
        return if (mm != null) {
            mm.runWith(ActiveEngine.EMBEDDING_ENCODER) { block() }
        } else {
            block()
        }
    }

    private suspend fun ensurePassageVectors(): Map<Int, ByteArray> {
        synchronized(vectorLock) {
            cachedPassageVectors?.let { if (it.isNotEmpty()) return it }
            val ctx = context
            if (!attemptedAssetLoad && ctx != null) {
                attemptedAssetLoad = true
                val allPassages = knowledgeGraph.getAllPassages()
                val loaded = runCatching {
                    ctx.assets.open(precomputedAssetName).use { it.readBytes() }
                }.getOrNull()?.let { bytes ->
                    parseVectorsBinary(bytes, allPassages)
                }
                if (!loaded.isNullOrEmpty()) {
                    cachedPassageVectors = loaded
                    return loaded
                }
            }
        }

        val encoder = embeddingEncoder ?: return emptyMap()
        if (!encoder.isAvailable) return emptyMap()

        val allPassages = knowledgeGraph.getAllPassages()
        if (allPassages.isEmpty()) return emptyMap()

        val computed = withEmbedderRuntime {
            val map = LinkedHashMap<Int, ByteArray>(allPassages.size)
            for (passage in allPassages) {
                val vec = encoder.encodePassage("${passage.reference}. ${passage.text}")
                    ?: encoder.encodePassage(passage.text)
                if (vec != null) {
                    map[passage.id] = OnnxEmbeddingEncoder.quantizeInt8(vec)
                }
            }
            map
        }
        synchronized(vectorLock) {
            if (computed.isNotEmpty()) {
                cachedPassageVectors = computed
            }
            return cachedPassageVectors.orEmpty()
        }
    }

    private suspend fun encodeQueryCached(query: String): FloatArray? {
        val key = query.trim()
        if (key.isEmpty()) return null
        synchronized(vectorLock) {
            queryFloatCache[key]?.let { return it }
        }
        val encoder = embeddingEncoder ?: return null
        if (!encoder.isAvailable) return null
        val encoded = withEmbedderRuntime { encoder.encodeQuery(key) } ?: return null
        synchronized(vectorLock) {
            queryFloatCache[key] = encoded
        }
        return encoded
    }

    /**
     * Executa apenas Busca Lexical `SQLite FTS5 BM25` (Fluxo 2 ASAG — Matriz.pdf Cap. 4.4).
     * Não carrega [DenseEmbeddingEncoder] nem aciona o [NeuroSymbolicMemoryManager], mantendo
     * o Cross-Encoder NLI (`mDeBERTa-v3`) residente em RAM com zero RAM-thrashing.
     */
    fun searchFtsOnly(query: String, topK: Int = 5): HybridSearchResult {
        if (query.isBlank() || topK <= 0) {
            return HybridSearchResult(emptyList(), usedDenseEmbeddings = false, latencyMs = 0L)
        }
        val startNs = System.nanoTime()
        val ftsPassages = knowledgeGraph.searchPassagesFts(query, limit = topK)
        val hits = ftsPassages.mapIndexed { idx, passage ->
            val rank = idx + 1
            HybridSearchHit(
                passageId = passage.id,
                reference = passage.reference,
                snippet = formatSnippet(passage.text),
                ftsRank = rank,
                vectorRank = 0,
                cosineSimilarity = 0f,
                rrfScore = 1f / (RRF_K + rank)
            )
        }
        val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(0L)
        return HybridSearchResult(
            hits = hits,
            usedDenseEmbeddings = false,
            latencyMs = elapsedMs
        )
    }

    /**
     * Executa Busca Híbrida real (`SQLite FTS5 BM25 + Dense Embeddings INT8 + RRF k=60`).
     */
    suspend fun search(query: String, topK: Int = 5): HybridSearchResult {
        if (query.isBlank() || topK <= 0) {
            return HybridSearchResult(emptyList(), usedDenseEmbeddings = false, latencyMs = 0L)
        }
        val startNs = System.nanoTime()

        // 1) Busca Lexical FTS5 / BM25
        val ftsPassages = knowledgeGraph.searchPassagesFts(query, limit = FTS_CANDIDATES)
        val ftsRankById = LinkedHashMap<Int, Int>(ftsPassages.size)
        ftsPassages.forEachIndexed { idx, passage ->
            ftsRankById[passage.id] = idx + 1
        }

        // 2) Busca Semântica Vetorial INT8
        val allPassages = knowledgeGraph.getAllPassages()
        val passageById = allPassages.associateBy { it.id } + ftsPassages.associateBy { it.id }
        val vectorRankById = LinkedHashMap<Int, Int>()
        val cosineById = LinkedHashMap<Int, Float>()
        var usedDense = false

        val encoder = embeddingEncoder
        if (encoder != null && encoder.isAvailable && allPassages.isNotEmpty()) {
            val passageVectors = ensurePassageVectors()
            val queryFloat = encodeQueryCached(query)
            if (queryFloat != null && passageVectors.isNotEmpty()) {
                val queryInt8 = OnnxEmbeddingEncoder.quantizeInt8(queryFloat)
                val scoredVec = allPassages.mapNotNull { passage ->
                    val docVec = passageVectors[passage.id] ?: return@mapNotNull null
                    passage.id to OnnxEmbeddingEncoder.cosineSimilarityInt8(queryInt8, docVec)
                }.sortedWith(
                    compareByDescending<Pair<Int, Float>> { it.second }.thenBy { it.first }
                )
                scoredVec.take(VECTOR_CANDIDATES).forEachIndexed { idx, (id, cos) ->
                    vectorRankById[id] = idx + 1
                    cosineById[id] = cos
                }
                usedDense = scoredVec.isNotEmpty()
            }
        }

        // 3) Fusão Reciprocal Rank Fusion (RRF k=60)
        val candidateIds = (ftsRankById.keys + vectorRankById.keys).distinct()
        val hits = candidateIds.mapNotNull { pid ->
            val passage = passageById[pid] ?: return@mapNotNull null
            val ftsRank = ftsRankById[pid] ?: 0
            val vecRank = vectorRankById[pid] ?: 0
            val ftsContribution = if (ftsRank > 0) 1f / (RRF_K + ftsRank) else 0f
            val vecContribution = if (vecRank > 0) 1f / (RRF_K + vecRank) else 0f
            val rrf = ftsContribution + vecContribution
            HybridSearchHit(
                passageId = passage.id,
                reference = passage.reference,
                snippet = formatSnippet(passage.text),
                ftsRank = ftsRank,
                vectorRank = vecRank,
                cosineSimilarity = cosineById[pid] ?: 0f,
                rrfScore = rrf
            )
        }.sortedWith(
            compareByDescending<HybridSearchHit> { it.rrfScore }
                .thenByDescending { it.cosineSimilarity }
                .thenBy { if (it.ftsRank > 0) it.ftsRank else Int.MAX_VALUE }
                .thenBy { it.passageId }
        ).take(topK)

        val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(0L)
        return HybridSearchResult(
            hits = hits,
            usedDenseEmbeddings = usedDense,
            latencyMs = elapsedMs
        )
    }

    private fun formatSnippet(text: String): String {
        val clean = text.trim().replace(WHITESPACE_REGEX, " ")
        return if (clean.length <= 180) clean else clean.take(177).trimEnd() + "..."
    }
}
