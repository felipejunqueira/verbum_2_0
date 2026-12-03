package com.example.verbum.engine

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.example.verbum.domain.ActiveDomainPack
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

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
 * Candidato a inversão cronológica detectado por posição lexical (`indexOf`),
 * pendente de desambiguação pelo Cross-Encoder NLI quando há conectivos temporais/contrastivos.
 */
data class ChronologicalInversionCandidate(
    val expectedFirstNode: String,
    val expectedSecondNode: String,
    val expectedFirstLabel: String,
    val expectedSecondLabel: String,
    val defaultMessage: String
)

/**
 * Resultado da checagem de ordem cronológica/sequencial no grafo (arestas SUCEDIDO_POR).
 */
data class OrderCheckResult(
    val isValid: Boolean,
    val violations: List<String> = emptyList(),
    val matchedEntitiesInOrder: List<String> = emptyList(),
    val ambiguousInversions: List<ChronologicalInversionCandidate> = emptyList(),
    val hasTemporalConnectives: Boolean = false
)

typealias ChronologicalCheckResult = OrderCheckResult

/**
 * Resultado de navegação relacional (HippoRAG-lite: Âncoras + Personalized PageRank + BFS).
 */
data class GraphQueryResult(
    val anchorNodes: List<GraphNode>,
    val topRankedNodes: List<Pair<GraphNode, Float>>,
    val bridges: List<String>,
    val references: List<String>,
    val subgraphEdges: List<String> = emptyList(),
    val topologicalNegativeProof: Boolean = false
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

    fun getAllPassages(): List<GraphPassage> = passages.values.sortedBy { it.id }

    private val normalizedAliasesByNodeId: Map<Int, List<String>> by lazy {
        nodes.mapValues { (_, node) ->
            (listOf(node.name.replace("_", " ")) + node.aliases)
                .map { AsagTextUtils.normalizeText(it) }
                .filter { isMatchableAlias(it) }
                .distinct()
                .sortedByDescending { it.length }
        }
    }

    private val aliasToCanonicalEntries: List<Pair<String, String>> by lazy {
        val pairs = ArrayList<Pair<String, String>>()
        for (node in nodes.values) {
            val canonical = AsagTextUtils.normalizeText(node.name.replace("_", " "))
            if (canonical.isBlank()) continue
            for (rawAlias in node.aliases) {
                val normAlias = AsagTextUtils.normalizeText(rawAlias)
                if (isMatchableAlias(normAlias) && normAlias != canonical) {
                    pairs.add(normAlias to canonical)
                }
            }
        }
        pairs.distinctBy { it.first }.sortedByDescending { it.first.length }
    }

    private fun isMatchableAlias(normAlias: String): Boolean =
        normAlias.length >= 3 || (normAlias.length == 2 && normAlias !in SHORT_PORTUGUESE_STOPWORDS)

    /**
     * Canoniza siglas técnicas e aliases registrados em `grafo_nos.aliases` para a forma canônica
     * do nó (ex.: `PFK-1` -> `fosfofrutoquinase 1` no BioBlocks; `estalagem` -> `hospedaria`),
     * mantendo a camada de normalização 100% agnóstica de domínio.
     */
    fun canonicalizeText(text: String): String {
        val norm = AsagTextUtils.normalizeText(text)
        if (norm.isBlank() || aliasToCanonicalEntries.isEmpty()) return norm
        var padded = " $norm "
        for ((alias, canonical) in aliasToCanonicalEntries) {
            val needle = " $alias "
            if (padded.contains(needle) && !padded.contains(" $canonical ")) {
                padded = padded.replace(needle, " $canonical ")
            }
        }
        return padded.trim()
    }

    /**
     * Identifica nós âncora no texto do usuário via normalização de acentos e aliases pré-indexados.
     */
    fun findAnchorNodes(text: String): List<GraphNode> {
        val norm = AsagTextUtils.normalizeText(text)
        if (norm.isBlank()) return emptyList()
        val padded = " $norm "
        return nodes.values.filter { node ->
            val candidates = normalizedAliasesByNodeId[node.id].orEmpty()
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
     * BFS bidirecional (grafo não-direcionado) de caminho mínimo até [maxHops] saltos.
     */
    fun findUndirectedShortestPath(originId: Int, targetId: Int, maxHops: Int = 3): List<Int> {
        if (originId == targetId) return listOf(originId)
        val undirected = HashMap<Int, MutableSet<Int>>()
        for (edges in adjacency.values) {
            for (edge in edges) {
                undirected.getOrPut(edge.fromId) { LinkedHashSet() }.add(edge.toId)
                undirected.getOrPut(edge.toId) { LinkedHashSet() }.add(edge.fromId)
            }
        }
        val queue = ArrayDeque<List<Int>>()
        val visited = HashSet<Int>()
        queue.addLast(listOf(originId))
        visited.add(originId)

        while (queue.isNotEmpty()) {
            val path = queue.removeFirst()
            val current = path.last()
            if (path.size - 1 >= maxHops) continue
            for (neighborId in undirected[current].orEmpty()) {
                if (neighborId == targetId) return path + neighborId
                if (visited.add(neighborId)) {
                    queue.addLast(path + neighborId)
                }
            }
        }
        return emptyList()
    }

    /**
     * Prova Negativa Topológica (Matriz.pdf Cap. 3): retorna `true` se não há âncoras no domínio
     * (`anchorNodes.isEmpty()`) OU se há `>= 2` âncoras sem nenhum caminho direcionado/não-direcionado
     * dentro de `maxHops = 3` conectando pares de âncoras.
     */
    fun checkTopologicalNegativeProof(anchorNodes: List<GraphNode>, maxHops: Int = 3): Boolean {
        if (anchorNodes.isEmpty()) return true
        if (anchorNodes.size < 2) return false
        for (i in anchorNodes.indices) {
            for (j in i + 1 until anchorNodes.size) {
                val a = anchorNodes[i].id
                val b = anchorNodes[j].id
                if (findShortestPath(a, b, maxHops).isNotEmpty() ||
                    findUndirectedShortestPath(a, b, maxHops).isNotEmpty()
                ) {
                    return false
                }
            }
        }
        return true
    }

    fun hasTemporalOrContrastiveConnectives(normalizedText: String): Boolean =
        Companion.hasTemporalOrContrastiveConnectives(normalizedText)

    private data class EntityOccurrence(
        val expectedIdx: Int,
        val nodeName: String,
        val firstPos: Int
    )

    /**
     * Verifica ordem cronológica/sequencial (arestas SUCEDIDO_POR) na resposta do aluno.
     * Detecta inversões em enumerações secas (ex.: "Babilônia Grécia médio persa e Roma")
     * e delega inversões em frases com conectivos temporais/contrastivos para o NLI.
     */
    fun verifyChronologicalOrder(
        studentAnswer: String,
        orderedNodeNames: List<String>
    ): OrderCheckResult {
        if (orderedNodeNames.size < 2) return OrderCheckResult(isValid = true)
        val norm = AsagTextUtils.normalizeText(studentAnswer)
        if (norm.isBlank()) return OrderCheckResult(isValid = true)

        val hasConnectives = hasTemporalOrContrastiveConnectives(norm)
        val paddedNorm = " $norm "
        val positions = mutableListOf<EntityOccurrence>()
        for ((idx, nodeName) in orderedNodeNames.withIndex()) {
            val node = nodes.values.firstOrNull { it.name.equals(nodeName, ignoreCase = true) }
            val normalizedAliases = if (node != null) {
                normalizedAliasesByNodeId[node.id].orEmpty()
            } else {
                listOf(AsagTextUtils.normalizeText(nodeName.replace("_", " ")))
                    .filter { isMatchableAlias(it) }
            }
            val firstPos = normalizedAliases
                .mapNotNull { alias ->
                    val hit = paddedNorm.indexOf(" $alias ")
                    if (hit >= 0) hit else null
                }
                .minOrNull()
            if (firstPos != null) {
                positions.add(EntityOccurrence(idx, nodeName, firstPos))
            }
        }

        if (positions.size < 2) {
            return OrderCheckResult(
                isValid = true,
                matchedEntitiesInOrder = positions.map { prettifyEntityName(it.nodeName) },
                hasTemporalConnectives = hasConnectives
            )
        }

        val forceDirectViolation = hasConnectives && isExplicitForwardWrongOrder(norm, positions)
        if (hasConnectives && !forceDirectViolation && isExplicitValidReverseNarration(norm, positions)) {
            return OrderCheckResult(
                isValid = true,
                violations = emptyList(),
                matchedEntitiesInOrder = positions.sortedBy { it.firstPos }.map { prettifyEntityName(it.nodeName) },
                ambiguousInversions = emptyList(),
                hasTemporalConnectives = true
            )
        }

        val violations = mutableListOf<String>()
        val ambiguousInversions = mutableListOf<ChronologicalInversionCandidate>()
        for (i in 0 until positions.size) {
            for (j in i + 1 until positions.size) {
                val earlierExpected = positions[i]
                val laterExpected = positions[j]
                if (earlierExpected.firstPos > laterExpected.firstPos) {
                    val earlierPretty = prettifyEntityName(earlierExpected.nodeName)
                    val laterPretty = prettifyEntityName(laterExpected.nodeName)
                    val defaultMessage =
                        "Ordem invertida: '$laterPretty' foi citado antes de '$earlierPretty' " +
                            "(na profecia, '$earlierPretty' precede '$laterPretty')."
                    if (hasConnectives && !forceDirectViolation) {
                        ambiguousInversions.add(
                            ChronologicalInversionCandidate(
                                expectedFirstNode = earlierExpected.nodeName,
                                expectedSecondNode = laterExpected.nodeName,
                                expectedFirstLabel = earlierPretty,
                                expectedSecondLabel = laterPretty,
                                defaultMessage = defaultMessage
                            )
                        )
                    } else {
                        violations.add(defaultMessage)
                    }
                }
            }
        }

        return OrderCheckResult(
            isValid = violations.isEmpty(),
            violations = violations,
            matchedEntitiesInOrder = positions.sortedBy { it.firstPos }.map { prettifyEntityName(it.nodeName) },
            ambiguousInversions = ambiguousInversions,
            hasTemporalConnectives = hasConnectives
        )
    }

    private fun isExplicitForwardWrongOrder(
        norm: String,
        positions: List<EntityOccurrence>
    ): Boolean {
        val byPos = positions.sortedBy { it.firstPos }
        if (byPos.size < 2) return false
        val firstMentioned = byPos.first()
        val lastMentioned = byPos.last()
        val hasAnyInversion = positions.indices.any { i ->
            (i + 1 until positions.size).any { j -> positions[i].firstPos > positions[j].firstPos }
        }
        if (!hasAnyInversion) return false

        // Ex.: "Primeiro veio Roma, depois Grécia, depois Medo-Pérsia e por fim Babilônia"
        val startCue = Regex("\\b(primeiro|primeira|comecou|comecando|inicio)\\b").find(norm)
        if (startCue != null && firstMentioned.expectedIdx > lastMentioned.expectedIdx) {
            val distToFirst = kotlin.math.abs(startCue.range.first - firstMentioned.firstPos)
            val distToLast = kotlin.math.abs(startCue.range.first - lastMentioned.firstPos)
            if (distToFirst < distToLast) return true
        }
        val endCue = Regex("\\b(por fim|por ultimo|ultimo|ultima|termina|terminando|final)\\b").find(norm)
        if (endCue != null && firstMentioned.expectedIdx > lastMentioned.expectedIdx) {
            val distToFirst = kotlin.math.abs(endCue.range.first - firstMentioned.firstPos)
            val distToLast = kotlin.math.abs(endCue.range.first - lastMentioned.firstPos)
            if (distToLast < distToFirst) return true
        }
        return false
    }

    private fun isExplicitValidReverseNarration(
        norm: String,
        positions: List<EntityOccurrence>
    ): Boolean {
        val byPos = positions.sortedBy { it.firstPos }
        val strictlyDescending = byPos.zipWithNext().all { (a, b) -> a.expectedIdx > b.expectedIdx }
        if (!strictlyDescending) return false
        if (Regex("\\bantes\\b").containsMatchIn(norm)) return false

        val latestPos = byPos.first().firstPos
        val earliestPos = byPos.last().firstPos

        // Rejeita se "primeiro/começou" estiver ancorado na entidade mais recente ou "por fim/termina" na mais antiga
        val startCue = Regex("\\b(primeiro|primeira|comecando|comecou|inicio)\\b").find(norm)
        val startAnchoredAtEarliest = startCue != null &&
            kotlin.math.abs(startCue.range.first - earliestPos) < kotlin.math.abs(startCue.range.first - latestPos)
        if (startCue != null && !startAnchoredAtEarliest) return false

        val endCue = Regex("\\b(termina|terminando|no final|por ultimo|por fim)\\b").find(norm)
        val endAnchoredAtLatest = endCue != null &&
            kotlin.math.abs(endCue.range.first - latestPos) < kotlin.math.abs(endCue.range.first - earliestPos)
        if (endCue != null && !endAnchoredAtLatest) return false

        // Não aceita "depois"/"apos" isolados: exige âncora estrutural reversa explícita
        val explicitBackwardPhrase = Regex("\\b(vindo depois|de tras para frente|em ordem inversa)\\b")
            .containsMatchIn(norm)
        return startAnchoredAtEarliest || endAnchoredAtLatest || explicitBackwardPhrase
    }

    private fun prettifyEntityName(raw: String): String = when (raw.lowercase()) {
        "babilonia" -> "Babilônia"
        "medo persia", "medo_persia" -> "Medo-Pérsia"
        "grecia" -> "Grécia"
        "roma" -> "Roma"
        "decreto_457ac", "decreto 457ac" -> "Decreto de 457 a.C."
        "cruz_31dc", "cruz 31dc" -> "Cruz (31 d.C.)"
        "purificacao_santuario_1844", "purificacao santuario 1844" -> "Purificação do Santuário (1844)"
        else -> raw.replace("_", " ")
    }

    /**
     * Resolve o conjunto de IDs de nós pertencentes ao domínio da questão atual (por referência
     * bíblica das passagens, cadeia cronológica ou componente conexo das âncoras da rubrica),
     * impedindo vazamento de arestas de outros livros/temas no subgrafo do Raio-X.
     */
    fun resolveScopeNodeIds(
        biblicalReference: String = "",
        chronologicalNodeNames: Collection<String> = emptyList(),
        rubricTexts: Collection<String> = emptyList()
    ): Set<Int> {
        val scoped = LinkedHashSet<Int>()

        // 1) Escopo exato por referência bíblica (ex.: "Mateus 13:3-23" -> apenas nós ligados a Mateus 13)
        if (biblicalReference.isNotBlank() && passages.isNotEmpty()) {
            val bookChapters = extractBookChapterKeys(biblicalReference)
            if (bookChapters.isNotEmpty()) {
                val matchedPassageIds = passages.values
                    .filter { p ->
                        val pKeys = extractBookChapterKeys(p.reference)
                        pKeys.any { it in bookChapters }
                    }
                    .map { it.id }
                    .toSet()
                if (matchedPassageIds.isNotEmpty()) {
                    for (edges in adjacency.values) {
                        for (edge in edges) {
                            if (edge.passageId != null && edge.passageId in matchedPassageIds) {
                                scoped.add(edge.fromId)
                                scoped.add(edge.toId)
                            }
                        }
                    }
                }
            }
        }

        // 2) Nós explícitos de ordem cronológica da rubrica
        for (nodeName in chronologicalNodeNames) {
            val node = nodes.values.firstOrNull { it.name.equals(nodeName, ignoreCase = true) }
            if (node != null) scoped.add(node.id)
        }

        // 3) Fallback (grafo em memória sem passagens): componente conexo dos nós da rubrica
        if (scoped.isEmpty() && rubricTexts.isNotEmpty()) {
            val seeds = findAnchorNodes(rubricTexts.joinToString(" ")).map { it.id }.toSet()
            if (seeds.isNotEmpty()) {
                val undirected = HashMap<Int, MutableSet<Int>>()
                for (edges in adjacency.values) {
                    for (e in edges) {
                        undirected.getOrPut(e.fromId) { LinkedHashSet() }.add(e.toId)
                        undirected.getOrPut(e.toId) { LinkedHashSet() }.add(e.fromId)
                    }
                }
                // Prioriza componentes menores/isolados (ex.: Semeador) sem puxar o grafo global inteiro
                val queue = ArrayDeque<Int>(seeds)
                scoped.addAll(seeds)
                while (queue.isNotEmpty() && scoped.size < 25) {
                    val cur = queue.removeFirst()
                    for (nbr in undirected[cur].orEmpty()) {
                        if (scoped.add(nbr)) queue.addLast(nbr)
                    }
                }
            }
        }
        return scoped
    }

    private fun extractBookChapterKeys(reference: String): Set<String> {
        val norm = AsagTextUtils.normalizeText(reference)
        // Captura padrões como "mateus 13", "daniel 2", "apocalipse 21", "1 corintios 15", "genesis 6"
        return Regex("\\b((?:[1-3]\\s+)?[a-z]{3,})\\s+(\\d{1,3})\\b")
            .findAll(norm)
            .map { "${it.groupValues[1].trim()} ${it.groupValues[2]}" }
            .toSet()
    }

    /**
     * Consulta relacional completa (Âncoras -> PPR -> Pontes BFS -> Referências Bíblicas -> Subgrafo).
     * Quando [allowedNodeIds] é informado, restringe âncoras, pontes e arestas ao domínio da questão.
     */
    fun queryRelationalContext(
        text: String,
        topK: Int = 5,
        allowedNodeIds: Set<Int>? = null
    ): GraphQueryResult {
        val rawAnchors = findAnchorNodes(text)
        val anchors = if (!allowedNodeIds.isNullOrEmpty()) {
            rawAnchors.filter { it.id in allowedNodeIds }
        } else {
            rawAnchors
        }
        if (anchors.isEmpty()) {
            return GraphQueryResult(
                anchorNodes = emptyList(),
                topRankedNodes = emptyList(),
                bridges = emptyList(),
                references = emptyList(),
                subgraphEdges = emptyList(),
                topologicalNegativeProof = true
            )
        }
        val scores = personalizedPageRank(anchors.map { it.id })
        val topRanked = scores.entries
            .filter { (id, _) -> allowedNodeIds.isNullOrEmpty() || id in allowedNodeIds }
            .take(topK)
            .mapNotNull { (id, score) -> nodes[id]?.let { it to score } }

        val bridges = mutableListOf<String>()
        val refSet = LinkedHashSet<String>()
        for (anchor in anchors.take(3)) {
            val edges = adjacency[anchor.id].orEmpty()
                .filter { allowedNodeIds.isNullOrEmpty() || it.toId in allowedNodeIds }
                .take(3)
            for (edge in edges) {
                val target = nodes[edge.toId] ?: continue
                val rel = edge.relation.lowercase().replace("_", " ")
                bridges.add("${anchor.name.replace("_", " ")} → $rel → ${target.name.replace("_", " ")}")
                edge.passageId?.let { passages[it]?.reference }?.let { refSet.add(it) }
            }
        }

        if (anchors.size >= 2) {
            val directedPath = findShortestPath(anchors[0].id, anchors[1].id, maxHops = 3)
            val path = if (directedPath.size >= 2) {
                directedPath
            } else {
                findUndirectedShortestPath(anchors[0].id, anchors[1].id, maxHops = 3)
            }
            val pathInScope = allowedNodeIds.isNullOrEmpty() || path.all { it in allowedNodeIds }
            if (path.size >= 2 && pathInScope) {
                val formatted = path.mapNotNull { nodes[it]?.name?.replace("_", " ") }.joinToString(" → ")
                if (formatted.isNotBlank()) bridges.add(0, "Ponte no grafo: $formatted")
            }
        }

        val anchorIdSet = anchors.map { it.id }.toSet()
        data class ScoredSubgraphEdge(val label: String, val priority: Int, val weight: Float)
        val candidateEdges = mutableListOf<ScoredSubgraphEdge>()
        for (edges in adjacency.values) {
            for (edge in edges) {
                if (!allowedNodeIds.isNullOrEmpty() && (edge.fromId !in allowedNodeIds || edge.toId !in allowedNodeIds)) {
                    continue
                }
                val fromMatched = edge.fromId in anchorIdSet
                val toMatched = edge.toId in anchorIdSet
                if (!fromMatched && !toMatched) continue
                val fromNode = nodes[edge.fromId] ?: continue
                val toNode = nodes[edge.toId] ?: continue
                val priority = if (fromMatched && toMatched) 2 else 1
                candidateEdges.add(
                    ScoredSubgraphEdge(
                        label = "${fromNode.name} -[${edge.relation}]-> ${toNode.name}",
                        priority = priority,
                        weight = edge.weight
                    )
                )
            }
        }
        val subgraphEdges = candidateEdges
            .sortedWith(compareByDescending<ScoredSubgraphEdge> { it.priority }.thenByDescending { it.weight })
            .map { it.label }
            .distinct()
            .take(10)

        val negativeProof = checkTopologicalNegativeProof(anchors, maxHops = 3)

        return GraphQueryResult(
            anchorNodes = anchors,
            topRankedNodes = topRanked,
            bridges = bridges.distinct().take(4),
            references = refSet.toList(),
            subgraphEdges = subgraphEdges,
            topologicalNegativeProof = negativeProof
        )
    }

    /**
     * Busca lexical BM25 sobre `passagens_fts` (SQLite FTS5 quando suportado pelo aparelho)
     * com fallback transparente para busca lexical BM25 em memória sobre `passages`
     * quando o SQLite do Android não compila FTS5 (ex.: Android 11) ou em grafos em memória.
     */
    fun searchPassagesFts(query: String, limit: Int = 5): List<GraphPassage> {
        if (limit <= 0) return emptyList()
        val safeTerms = AsagTextUtils.tokenize(query)
            .filter { it.length >= 3 }
            .distinct()
            .take(6)
        if (safeTerms.isEmpty()) return emptyList()

        val file = dbFile
        if (file != null && file.exists()) {
            val ftsQuery = safeTerms.joinToString(" OR ")
            val sqliteResults = runCatching {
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
            }.getOrNull()
            if (!sqliteResults.isNullOrEmpty()) {
                return sqliteResults
            }
        }

        return searchPassagesInMemory(safeTerms, limit)
    }

    private fun searchPassagesInMemory(safeTerms: List<String>, limit: Int): List<GraphPassage> {
        if (passages.isEmpty() || safeTerms.isEmpty() || limit <= 0) return emptyList()

        val corpus = passages.values.map { passage ->
            val refTokens = AsagTextUtils.tokenize(passage.reference)
            val textTokens = AsagTextUtils.tokenize(passage.text)
            val tf = HashMap<String, Int>()
            for (t in refTokens) tf[t] = (tf[t] ?: 0) + 2 // leve bônus para correspondência na referência
            for (t in textTokens) tf[t] = (tf[t] ?: 0) + 1
            Triple(passage, tf, (refTokens.size * 2 + textTokens.size).coerceAtLeast(1))
        }

        val totalDocs = corpus.size.toDouble()
        val avgDocLen = corpus.sumOf { it.third }.toDouble() / totalDocs
        val k1 = 1.2
        val b = 0.75

        val docFreq = safeTerms.associateWith { term ->
            corpus.count { (_, tf, _) -> (tf[term] ?: 0) > 0 }
        }

        data class ScoredPassage(val passage: GraphPassage, val matchedTerms: Int, val score: Double)

        val scored = ArrayList<ScoredPassage>()
        for ((passage, tf, docLen) in corpus) {
            var matchedTerms = 0
            var bm25 = 0.0
            for (term in safeTerms) {
                val freq = tf[term] ?: 0
                if (freq <= 0) continue
                matchedTerms++
                val df = docFreq[term] ?: 0
                val idf = kotlin.math.ln(1.0 + (totalDocs - df + 0.5) / (df + 0.5))
                val denom = freq + k1 * (1.0 - b + b * (docLen / avgDocLen))
                bm25 += idf * ((freq * (k1 + 1.0)) / denom)
            }
            if (matchedTerms > 0) {
                scored.add(ScoredPassage(passage, matchedTerms, bm25))
            }
        }

        return scored
            .sortedWith(
                compareByDescending<ScoredPassage> { it.matchedTerms }
                    .thenByDescending { it.score }
                    .thenBy { it.passage.id }
            )
            .take(limit)
            .map { it.passage }
    }

    companion object {
        private val SHORT_PORTUGUESE_STOPWORDS = setOf(
            "ao", "as", "ca", "da", "de", "do", "em", "eu", "ja", "la",
            "me", "na", "no", "os", "ou", "se", "so", "te", "tu", "um", "va"
        )

        private const val DEFAULT_ASSET_DB_NAME = "conhecimento.db"
        private const val HEX_CHARS = "0123456789abcdef"

        private val TEMPORAL_OR_CONTRASTIVE_CONNECTIVES_REGEX = Regex(
            "\\b(?:depois|apos|sucedeu|antes|precede|diferente|nao|comecando|termina|terminando|vindo|seguido|seguida|a\\s+partir|por\\s+fim)\\b"
        )

        fun hasTemporalOrContrastiveConnectives(normalizedText: String): Boolean {
            if (normalizedText.isBlank()) return false
            val norm = AsagTextUtils.normalizeText(normalizedText)
            return TEMPORAL_OR_CONTRASTIVE_CONNECTIVES_REGEX.containsMatchIn(norm)
        }

        /**
         * Carrega o banco SQLite do pacote ativo (`ActiveDomainPack.current.databaseAssetName`).
         * Compara tamanho e SHA-256 contra sidecar `.sha256` para sobrescrever automaticamente
         * qualquer cópia em cache em `filesDir/db/` quando o APK atualizar o domínio ou o grafo.
         */
        @JvmOverloads
        fun fromContext(
            context: Context,
            assetName: String = ActiveDomainPack.current.databaseAssetName.ifBlank { DEFAULT_ASSET_DB_NAME }
        ): KnowledgeGraphEngine {
            return runCatching {
                val dbDir = File(context.filesDir, "db").apply { if (!exists()) mkdirs() }
                val targetDb = File(dbDir, assetName).also { parent -> parent.parentFile?.mkdirs() }
                val assetBytes = context.assets.open(assetName).use { it.readBytes() }
                ensureSyncedDatabaseFile(targetDb, assetBytes)
                loadFromSqlite(targetDb)
            }.getOrElse {
                ActiveDomainPack.current.createFallbackGraph()
            }
        }

        private fun ensureSyncedDatabaseFile(targetDb: File, assetBytes: ByteArray) {
            val parentDir = targetDb.parentFile ?: return
            val shaFile = File(parentDir, "${targetDb.name}.sha256")
            val assetSha256 = sha256Hex(assetBytes)
            val cachedSha256 = if (shaFile.exists()) {
                runCatching { shaFile.readText().trim() }.getOrNull()
            } else {
                null
            }

            val needsRefresh = !targetDb.exists() ||
                targetDb.length() != assetBytes.size.toLong() ||
                cachedSha256 != assetSha256

            if (!needsRefresh) return

            listOf("-wal", "-shm", "-journal").forEach { suffix ->
                File(parentDir, "${targetDb.name}$suffix").takeIf { it.exists() }?.delete()
            }

            val tempDb = File(parentDir, "${targetDb.name}.tmp")
            FileOutputStream(tempDb, false).use { output ->
                output.write(assetBytes)
                output.flush()
                runCatching { output.fd.sync() }
            }
            if (targetDb.exists()) {
                targetDb.delete()
            }
            if (!tempDb.renameTo(targetDb)) {
                FileOutputStream(targetDb, false).use { output ->
                    output.write(assetBytes)
                    output.flush()
                    runCatching { output.fd.sync() }
                }
                tempDb.delete()
            }
            shaFile.writeText(assetSha256)
        }

        private fun sha256Hex(bytes: ByteArray): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
            return buildString(digest.size * 2) {
                for (b in digest) {
                    val v = b.toInt() and 0xFF
                    append(HEX_CHARS[v ushr 4])
                    append(HEX_CHARS[v and 0x0F])
                }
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
                GraphNode(12, "Diluvio", "EVENTO", listOf("diluvio", "dilúvio", "arca", "noe", "noé", "arco-iris", "arco iris")),
                // Parábola do Semeador (9 nós)
                GraphNode(13, "Semente", "SIMBOLO", listOf("semente", "palavra de deus", "palavra do reino", "semeador", "parabola do semeador")),
                GraphNode(14, "Beira_do_Caminho", "TERRENO", listOf("beira do caminho", "caminho", "coracao endurecido")),
                GraphNode(15, "Aves", "AGENTE", listOf("aves", "passaros", "maligno", "diabo", "satanas")),
                GraphNode(16, "Solo_Pedregoso", "TERRENO", listOf("solo pedregoso", "pedregais", "pedras", "terreno pedregoso", "superficial")),
                GraphNode(17, "Raiz", "ATRIBUTO", listOf("raiz", "raizes", "profundidade", "firmeza")),
                GraphNode(18, "Sol", "AGENTE", listOf("sol", "calor", "tribulacao", "perseguicao", "angustia")),
                GraphNode(19, "Espinhos", "TERRENO", listOf("espinhos", "espinheiro", "cuidados do mundo", "riquezas", "preocupacoes")),
                GraphNode(20, "Boa_Terra", "TERRENO", listOf("boa terra", "solo fertil", "terra boa", "bom solo")),
                GraphNode(21, "Fruto", "RESULTADO", listOf("fruto", "frutos", "frutifica", "frutificar", "colheita", "cem por um", "perseveranca"))
            )
            val edgeList = listOf(
                GraphEdge(1, 2, "SUCEDIDO_POR", 1.0f),
                GraphEdge(2, 3, "SUCEDIDO_POR", 1.0f),
                GraphEdge(3, 4, "SUCEDIDO_POR", 1.0f),
                GraphEdge(4, 5, "SUCEDIDO_POR", 1.0f),
                GraphEdge(5, 7, "SUCEDIDO_POR", 1.0f),
                GraphEdge(6, 7, "SIMBOLIZA", 1.0f),
                GraphEdge(8, 9, "SUCEDIDO_POR", 1.0f),
                GraphEdge(9, 10, "SUCEDIDO_POR", 1.0f),
                // Parábola do Semeador (9 arestas direcionadas)
                GraphEdge(13, 14, "CAI_EM", 1.0f),
                GraphEdge(13, 16, "CAI_EM", 1.0f),
                GraphEdge(13, 19, "CAI_EM", 1.0f),
                GraphEdge(13, 20, "CAI_EM", 1.0f),
                GraphEdge(15, 14, "ROUBA_EM", 1.0f),
                GraphEdge(16, 17, "CARECE_DE", 1.0f),
                GraphEdge(18, 16, "QUEIMA_EM", 1.0f),
                GraphEdge(19, 13, "SUFOCA_EM", 1.0f),
                GraphEdge(20, 21, "PRODUZ", 1.0f)
            )
            return KnowledgeGraphEngine(
                nodes = nodeList.associateBy { it.id },
                adjacency = edgeList.groupBy { it.fromId }
            )
        }
    }
}
