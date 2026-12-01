package com.example.verbum.engine

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File
import java.io.FileOutputStream

/**
 * Nó do Grafo de Conhecimento (agnóstico de domínio: Bíblia no Verbum ou Metabólitos/Enzimas no BioBlocks).
 */
data class GraphNode(
    val id: Int,
    val name: String,
    val type: String,
    val aliases: List<String>
)

/**
 * Aresta direcionada do Grafo de Conhecimento com relação tipada e passagem-evidência.
 */
data class GraphEdge(
    val fromId: Int,
    val toId: Int,
    val relation: String,
    val weight: Float = 1.0f,
    val passageId: Int? = null
)

/**
 * Passagem textual vinculada às evidências do grafo.
 */
data class GraphPassage(
    val id: Int,
    val reference: String,
    val text: String
)

/**
 * Resultado da checagem de ordem cronológica/sequencial no grafo (arestas SUCEDIDO_POR).
 */
data class OrderCheckResult(
    val isValid: Boolean,
    val violations: List<String> = emptyList(),
    val matchedEntitiesInOrder: List<String> = emptyList()
)

/**
 * Resultado de navegação relacional (HippoRAG-lite: Âncoras + Personalized PageRank + BFS).
 */
data class GraphQueryResult(
    val anchorNodes: List<GraphNode>,
    val topRankedNodes: List<Pair<GraphNode, Float>>,
    val bridges: List<String>,
    val references: List<String>
)

/**
 * Motor de Grafo de Conhecimento + Personalized PageRank (PPR) + BFS + FTS5.
 * Carrega `assets/conhecimento.db` no Android e mantém um grafo embutido em memória
 * para testes unitários JVM ou inicialização sem Context.
 */
class KnowledgeGraphEngine(
    private val nodes: Map<Int, GraphNode>,
    private val adjacency: Map<Int, List<GraphEdge>>,
    private val passages: Map<Int, GraphPassage> = emptyMap(),
    private val dbFile: File? = null
) {
    val nodeCount: Int get() = nodes.size
    val edgeCount: Int get() = adjacency.values.sumOf { it.size }

    /**
     * Identifica nós âncora no texto do usuário via normalização de acentos e aliases.
     */
    fun findAnchorNodes(text: String): List<GraphNode> {
        val norm = AsagTextUtils.normalizeText(text)
        if (norm.isBlank()) return emptyList()
        val padded = " $norm "
        return nodes.values.filter { node ->
            val candidates = (listOf(node.name.replace("_", " ")) + node.aliases)
                .map { AsagTextUtils.normalizeText(it) }
                .filter { it.length >= 3 }
            candidates.any { alias -> padded.contains(" $alias ") }
        }
    }

    /**
     * Personalized PageRank: r^(t+1) = α * M * r^(t) + (1 - α) * p
     * Executa em < 10 ms na CPU mobile sobre centenas/milhares de nós.
     */
    fun personalizedPageRank(
        anchorNodeIds: List<Int>,
        alpha: Float = 0.85f,
        iterations: Int = 20
    ): Map<Int, Float> {
        if (anchorNodeIds.isEmpty()) return emptyMap()
        val p = anchorNodeIds.associateWith { 1.0f / anchorNodeIds.size }
        var r = p.toMutableMap()
        val outWeightSum = adjacency.mapValues { (_, edges) -> edges.sumOf { it.weight.toDouble() }.toFloat() }

        repeat(iterations) {
            val nextR = HashMap<Int, Float>(nodes.size)
            for ((anc, valP) in p) {
                nextR[anc] = (nextR[anc] ?: 0f) + (1f - alpha) * valP
            }
            for ((u, scoreU) in r) {
                val edges = adjacency[u]
                val totalW = outWeightSum[u] ?: 0f
                if (edges.isNullOrEmpty() || totalW <= 0f) {
                    for ((anc, valP) in p) {
                        nextR[anc] = (nextR[anc] ?: 0f) + alpha * scoreU * valP
                    }
                    continue
                }
                for (edge in edges) {
                    nextR[edge.toId] = (nextR[edge.toId] ?: 0f) + alpha * scoreU * (edge.weight / totalW)
                }
            }
            r = nextR
        }
        return r.entries.sortedByDescending { it.value }.associate { it.key to it.value }
    }

    /**
     * BFS de caminho mínimo (corrigido do Manual de Algoritmos) para verificar pontes de 1 a maxHops saltos.
     */
    fun findShortestPath(originId: Int, targetId: Int, maxHops: Int = 3): List<Int> {
        if (originId == targetId) return listOf(originId)
        val queue = ArrayDeque<List<Int>>()
        val visited = HashSet<Int>()
        queue.addLast(listOf(originId))
        visited.add(originId)

        while (queue.isNotEmpty()) {
            val path = queue.removeFirst()
            val current = path.last()
            if (path.size - 1 >= maxHops) continue
            val neighbors = adjacency[current].orEmpty()
            for (edge in neighbors) {
                if (edge.toId == targetId) return path + edge.toId
                if (visited.add(edge.toId)) {
                    queue.addLast(path + edge.toId)
                }
            }
        }
        return emptyList()
    }

    /**
     * Verifica ordem cronológica/sequencial (arestas SUCEDIDO_POR) na resposta do aluno.
     * Detecta inversões como "Babilônia Grécia médio persa e Roma" de forma determinística.
     */
    fun verifyChronologicalOrder(
        studentAnswer: String,
        orderedNodeNames: List<String>
    ): OrderCheckResult {
        if (orderedNodeNames.size < 2) return OrderCheckResult(isValid = true)
        val norm = AsagTextUtils.normalizeText(studentAnswer)
        if (norm.isBlank()) return OrderCheckResult(isValid = true)

        val positions = mutableListOf<Triple<Int, String, Int>>() // (expectedIdx, displayName, charPos)
        for ((idx, nodeName) in orderedNodeNames.withIndex()) {
            val node = nodes.values.firstOrNull { it.name.equals(nodeName, ignoreCase = true) }
            val aliases = if (node != null) {
                listOf(node.name.replace("_", " ")) + node.aliases
            } else {
                listOf(nodeName.replace("_", " "))
            }
            val firstPos = aliases
                .map { AsagTextUtils.normalizeText(it) }
                .filter { it.length >= 3 }
                .mapNotNull { alias ->
                    val regex = Regex("(^|\\s)${Regex.escape(alias)}(\\s|$)")
                    regex.find(norm)?.range?.first
                }
                .minOrNull()
            if (firstPos != null) {
                positions.add(Triple(idx, nodeName.replace("_", " "), firstPos))
            }
        }

        if (positions.size < 2) {
            return OrderCheckResult(isValid = true, matchedEntitiesInOrder = positions.map { it.second })
        }

        val violations = mutableListOf<String>()
        for (i in 0 until positions.size) {
            for (j in i + 1 until positions.size) {
                val earlierExpected = positions[i]
                val laterExpected = positions[j]
                if (earlierExpected.third > laterExpected.third) {
                    val earlierPretty = prettifyEntityName(earlierExpected.second)
                    val laterPretty = prettifyEntityName(laterExpected.second)
                    violations.add(
                        "Ordem invertida: '$laterPretty' foi citado antes de '$earlierPretty' " +
                            "(na profecia, '$earlierPretty' precede '$laterPretty')."
                    )
                }
            }
        }

        return OrderCheckResult(
            isValid = violations.isEmpty(),
            violations = violations,
            matchedEntitiesInOrder = positions.sortedBy { it.third }.map { prettifyEntityName(it.second) }
        )
    }

    private fun prettifyEntityName(raw: String): String = when (raw.lowercase()) {
        "babilonia" -> "Babilônia"
        "medo persia", "medo_persia" -> "Medo-Pérsia"
        "grecia" -> "Grécia"
        "roma" -> "Roma"
        else -> raw
    }

    /**
     * Consulta relacional completa (Âncoras -> PPR -> Pontes BFS -> Referências Bíblicas).
     */
    fun queryRelationalContext(text: String, topK: Int = 5): GraphQueryResult {
        val anchors = findAnchorNodes(text)
        if (anchors.isEmpty()) {
            return GraphQueryResult(emptyList(), emptyList(), emptyList(), emptyList())
        }
        val scores = personalizedPageRank(anchors.map { it.id })
        val topRanked = scores.entries
            .take(topK)
            .mapNotNull { (id, score) -> nodes[id]?.let { it to score } }

        val bridges = mutableListOf<String>()
        val refSet = LinkedHashSet<String>()
        for (anchor in anchors.take(3)) {
            val edges = adjacency[anchor.id].orEmpty().take(3)
            for (edge in edges) {
                val target = nodes[edge.toId] ?: continue
                val rel = edge.relation.lowercase().replace("_", " ")
                bridges.add("${anchor.name.replace("_", " ")} → $rel → ${target.name.replace("_", " ")}")
                edge.passageId?.let { passages[it]?.reference }?.let { refSet.add(it) }
            }
        }

        if (anchors.size >= 2) {
            val path = findShortestPath(anchors[0].id, anchors[1].id, maxHops = 3)
            if (path.size >= 2) {
                val formatted = path.mapNotNull { nodes[it]?.name?.replace("_", " ") }.joinToString(" → ")
                if (formatted.isNotBlank()) bridges.add(0, "Ponte no grafo: $formatted")
            }
        }

        return GraphQueryResult(
            anchorNodes = anchors,
            topRankedNodes = topRanked,
            bridges = bridges.distinct().take(4),
            references = refSet.toList()
        )
    }

    /**
     * Busca lexical FTS5 BM25 sobre `passagens_fts` quando `conhecimento.db` está disponível no Android.
     */
    fun searchPassagesFts(query: String, limit: Int = 5): List<GraphPassage> {
        val file = dbFile ?: return emptyList()
        if (!file.exists()) return emptyList()
        val safeTerms = AsagTextUtils.tokenize(query).filter { it.length >= 3 }.take(6)
        if (safeTerms.isEmpty()) return emptyList()
        val ftsQuery = safeTerms.joinToString(" OR ")
        return runCatching {
            val results = mutableListOf<GraphPassage>()
            SQLiteDatabase.openDatabase(file.absolutePath, null, SQLiteDatabase.OPEN_READONLY).use { db ->
                db.rawQuery(
                    "SELECT p.id, p.referencia, p.texto FROM passagens_fts f " +
                        "JOIN passagens p ON p.id = f.rowid " +
                        "WHERE passagens_fts MATCH ? ORDER BY bm25(passagens_fts) LIMIT ?",
                    arrayOf(ftsQuery, limit.toString())
                ).use { cursor ->
                    while (cursor.moveToNext()) {
                        results.add(GraphPassage(cursor.getInt(0), cursor.getString(1), cursor.getString(2)))
                    }
                }
            }
            results
        }.getOrElse { emptyList() }
    }

    companion object {
        private const val ASSET_DB_NAME = "conhecimento.db"

        fun fromContext(context: Context): KnowledgeGraphEngine {
            return runCatching {
                val dbDir = File(context.filesDir, "db").apply { if (!exists()) mkdirs() }
                val targetDb = File(dbDir, ASSET_DB_NAME)
                if (!targetDb.exists() || targetDb.length() == 0L) {
                    context.assets.open(ASSET_DB_NAME).use { input ->
                        FileOutputStream(targetDb).use { output -> input.copyTo(output) }
                    }
                }
                loadFromSqlite(targetDb)
            }.getOrElse {
                createBuiltInCoreGraph()
            }
        }

        private fun loadFromSqlite(dbFile: File): KnowledgeGraphEngine {
            val nodes = LinkedHashMap<Int, GraphNode>()
            val adjacency = HashMap<Int, MutableList<GraphEdge>>()
            val passages = LinkedHashMap<Int, GraphPassage>()

            SQLiteDatabase.openDatabase(dbFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY).use { db ->
                db.rawQuery("SELECT id, referencia, texto FROM passagens", null).use { c ->
                    while (c.moveToNext()) {
                        passages[c.getInt(0)] = GraphPassage(c.getInt(0), c.getString(1), c.getString(2))
                    }
                }
                db.rawQuery("SELECT id, nome, tipo, aliases FROM grafo_nos", null).use { c ->
                    while (c.moveToNext()) {
                        val id = c.getInt(0)
                        val aliases = (c.getString(3) ?: "")
                            .split("|")
                            .map { it.trim() }
                            .filter { it.isNotBlank() }
                        nodes[id] = GraphNode(id, c.getString(1), c.getString(2), aliases)
                    }
                }
                db.rawQuery("SELECT origem_id, destino_id, relacao, peso, passagem_id FROM grafo_arestas", null).use { c ->
                    while (c.moveToNext()) {
                        val from = c.getInt(0)
                        val edge = GraphEdge(
                            fromId = from,
                            toId = c.getInt(1),
                            relation = c.getString(2),
                            weight = c.getFloat(3),
                            passageId = if (c.isNull(4)) null else c.getInt(4)
                        )
                        adjacency.getOrPut(from) { mutableListOf() }.add(edge)
                    }
                }
            }
            return KnowledgeGraphEngine(nodes, adjacency, passages, dbFile)
        }

        /**
         * Grafo bíblico essencial em memória para testes unitários JVM e fallback sem Context.
         */
        fun createBuiltInCoreGraph(): KnowledgeGraphEngine {
            val nodeList = listOf(
                GraphNode(1, "Babilonia", "IMPERIO", listOf("babilônia", "babilonia", "nabucodonosor", "cabeca de ouro", "imperio babilonico")),
                GraphNode(2, "Medo_Persia", "IMPERIO", listOf("medo-persia", "medo persia", "media-persia", "media persia", "medio persa", "medo persa", "persas", "persia", "peito de prata")),
                GraphNode(3, "Grecia", "IMPERIO", listOf("grécia", "grecia", "gregos", "alexandre", "ventre de bronze")),
                GraphNode(4, "Roma", "IMPERIO", listOf("roma", "romanos", "imperio romano", "pernas de ferro")),
                GraphNode(5, "Europa_Dividida", "IMPERIO", listOf("europa dividida", "reinos divididos", "ferro e barro", "pes de ferro e barro")),
                GraphNode(6, "Pedra_Daniel_2", "SIMBOLO", listOf("pedra", "pedra sem maos", "pedra cortada sem maos", "rocha")),
                GraphNode(7, "Reino_Eterno_Deus", "CONCEITO", listOf("reino de deus", "reino eterno", "reino de cristo", "segunda vinda")),
                GraphNode(8, "Decreto_457aC", "MARCO", listOf("457", "457 ac", "artaxerxes", "decreto de 457")),
                GraphNode(9, "Cruz_31dC", "MARCO", listOf("31 dc", "cruz", "crucificacao", "morte de cristo", "70 semanas")),
                GraphNode(10, "Purificacao_Santuario_1844", "MARCO", listOf("1844", "juizo investigativo", "purificacao do santuario", "2300 tardes e manhas")),
                GraphNode(11, "Sabado", "MANDAMENTO", listOf("sabado", "sábado", "setimo dia", "quarto mandamento", "memorial da criacao")),
                GraphNode(12, "Diluvio", "EVENTO", listOf("diluvio", "dilúvio", "arca", "noe", "noé", "arco-iris", "arco iris"))
            )
            val edgeList = listOf(
                GraphEdge(1, 2, "SUCEDIDO_POR", 1.0f),
                GraphEdge(2, 3, "SUCEDIDO_POR", 1.0f),
                GraphEdge(3, 4, "SUCEDIDO_POR", 1.0f),
                GraphEdge(4, 5, "SUCEDIDO_POR", 1.0f),
                GraphEdge(5, 7, "SUCEDIDO_POR", 1.0f),
                GraphEdge(6, 7, "SIMBOLIZA", 1.0f),
                GraphEdge(8, 9, "SUCEDIDO_POR", 1.0f),
                GraphEdge(9, 10, "SUCEDIDO_POR", 1.0f)
            )
            return KnowledgeGraphEngine(
                nodes = nodeList.associateBy { it.id },
                adjacency = edgeList.groupBy { it.fromId }
            )
        }
    }
}
