package com.example.verbum.engine

import com.example.verbum.domain.BomSamaritanoDomainPack
import com.example.verbum.model.NliProbabilities
import com.example.verbum.model.PropositionVerdict
import com.example.verbum.model.TheologicalConcept
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicInteger

/**
 * Testes estritos de conformidade com a arquitetura `Matriz.pdf` (Caps. 3–5 & Apêndice A):
 * 1. `BomSamaritanoDomainPack` (10 nós, 9 arestas, 8 passagens, 4 questões com soma=10, zero gambiarras).
 * 2. `HybridSearchEngine` RRF (`k=60`) + parsing binário `vetores_passagens_int8.bin` ("VEMB", 8x384).
 * 3. `KnowledgeGraphEngine` PPR (`α=0.85`, 20 iter), BFS (`maxHops=3`) e Prova Negativa Topológica.
 * 4. `NeuroSymbolicMemoryManager` exclusão mútua estrita + Fluxo 2 sem thrashing do Embedder.
 * 5. Fórmula pura do Apêndice A.4 no `NeuroSymbolicAsagEngine` (sem hacks de cosseno ou crédito parcial).
 */
class MatrizComplianceTest {

    private class FakeEmbeddingEncoder(
        private val queryMap: Map<String, FloatArray>,
        private val passageMap: Map<String, FloatArray> = emptyMap(),
        override val embeddingDim: Int = 4
    ) : DenseEmbeddingEncoder {
        override val engineName: String = "Fake E5 INT8"
        override val isAvailable: Boolean = true
        var encodeQueryCalls: Int = 0
        var encodePassageCalls: Int = 0
        var closeCalls: Int = 0

        override fun encodeQuery(text: String): FloatArray? {
            encodeQueryCalls++
            return queryMap[text]
        }

        override fun encodePassage(text: String): FloatArray? {
            encodePassageCalls++
            return passageMap[text]
        }

        override fun encodeRaw(prefixedText: String): FloatArray? = null
        override fun close() {
            closeCalls++
        }
    }

    private class FakeNliEncoder(
        override val engineName: String = "Cross-Encoder NLI (mDeBERTa-v3 INT8)",
        private val scorer: (premise: String, hypothesis: String) -> NliProbabilities
    ) : NliCrossEncoder {
        var scoreCalls: Int = 0
        var closeCalls: Int = 0
        override fun isReady(): Boolean = true
        override fun close() {
            closeCalls++
        }

        override fun scorePair(premise: String, hypothesis: String): NliProbabilities {
            scoreCalls++
            return scorer(premise, hypothesis)
        }
    }

    @Test
    fun `BomSamaritanoDomainPack enforces 10 nodes 9 edges 8 passages 4 questions and zero gambiarras`() {
        val graph = BomSamaritanoDomainPack.createFallbackGraph()
        assertEquals(10, graph.nodeCount)
        assertEquals(9, graph.edgeCount)
        assertEquals(8, graph.getAllPassages().size)

        val rubrics = BomSamaritanoDomainPack.allRubrics()
        assertEquals(4, rubrics.size)
        assertEquals(4, BomSamaritanoDomainPack.labQuestions.size)

        for (rubric in rubrics) {
            val weightSum = rubric.concepts.sumOf { it.weight.toDouble() }.toFloat()
            assertEquals("Peso total da rubrica ${rubric.id} deve somar 10.0", 10.0f, weightSum, 0.01f)
            for (concept in rubric.concepts) {
                assertTrue("Concept ${concept.id} deve ter alternativeStatements vazio", concept.alternativeStatements.isEmpty())
                assertTrue("Concept ${concept.id} deve ter negations vazio", concept.negations.isEmpty())
                val prop = concept.toAtomicProposition()
                assertTrue("AtomicProposition ${prop.id} deve ter alternativeStatements vazio", prop.alternativeStatements.isEmpty())
                assertTrue("AtomicProposition ${prop.id} deve ter negations vazio", prop.negations.isEmpty())
                assertTrue("AtomicProposition ${prop.id} deve ter statement não vazio", prop.statement.isNotBlank())
            }
        }
    }

    @Test
    fun `HybridSearchEngine computes exact RRF k=60 consensus and parses real vetores_passagens_int8 bin`() = runTest {
        val assetFile = listOf(
            File("src/main/assets/vetores_passagens_int8.bin"),
            File("app/src/main/assets/vetores_passagens_int8.bin")
        ).firstOrNull { it.exists() && it.isFile }
        assertTrue("assets/vetores_passagens_int8.bin deve existir", assetFile != null)

        val graph = BomSamaritanoDomainPack.createFallbackGraph()
        val passages = graph.getAllPassages()
        assertEquals(8, passages.size)

        val rawAsset = assetFile!!.readBytes()
        val parsedVectors = HybridSearchEngine.parseVectorsBinary(rawAsset, passages)
        assertEquals("vetores_passagens_int8.bin deve conter 8 vetores", 8, parsedVectors.size)
        parsedVectors.values.forEach { vec ->
            assertEquals("Cada vetor em vetores_passagens_int8.bin deve ter dimensão 384", 384, vec.size)
        }

        // Também testa rejeição segura de header inválido
        val badHeader = byteArrayOf('B'.code.toByte(), 'A'.code.toByte(), 'D'.code.toByte(), '0'.code.toByte(), 0, 0, 0, 0, 0, 0, 0, 0)
        assertTrue(HybridSearchEngine.parseVectorsBinary(badHeader, passages).isEmpty())

        // Verifica matemática exata do RRF (k=60):
        // Passagens sintéticas: p1 tem match léxico forte; p2 aparece no meio de ambas; p3 ganha o ranking vetorial puro
        val synthPassages = mapOf(
            1 to GraphPassage(1, "Ref 1", "termo alfa exclusivo apenas lexical"),
            2 to GraphPassage(2, "Ref 2", "termo alfa consenso semantico hospedaria"),
            3 to GraphPassage(3, "Ref 3", "sinonimo puro estalagem hospedaria"),
            4 to GraphPassage(4, "Ref 4", "outra passagem neutra diferente")
        )
        val synthGraph = KnowledgeGraphEngine(nodes = emptyMap(), adjacency = emptyMap(), passages = synthPassages)
        val precomputed = mapOf(
            1 to OnnxEmbeddingEncoder.quantizeInt8(floatArrayOf(0.0f, 1.0f, 0.0f, 0.0f)), // cos=0 -> rank 3/4
            2 to OnnxEmbeddingEncoder.quantizeInt8(floatArrayOf(0.8f, 0.6f, 0.0f, 0.0f)), // cos=0.8 -> rank 2
            3 to OnnxEmbeddingEncoder.quantizeInt8(floatArrayOf(1.0f, 0.0f, 0.0f, 0.0f)), // cos=1.0 -> rank 1
            4 to OnnxEmbeddingEncoder.quantizeInt8(floatArrayOf(0.0f, 0.0f, 1.0f, 0.0f))  // cos=0.0 -> rank 4
        )
        val fakeEmbedder = FakeEmbeddingEncoder(
            queryMap = mapOf("termo alfa" to floatArrayOf(1.0f, 0.0f, 0.0f, 0.0f))
        )
        val hybrid = HybridSearchEngine(
            knowledgeGraph = synthGraph,
            embeddingEncoder = fakeEmbedder,
            precomputedPassageVectors = precomputed
        )

        val res = hybrid.search("termo alfa", topK = 4)
        assertTrue(res.usedDenseEmbeddings)
        assertEquals(4, res.hits.size)

        // p1: FTS #1 + vec #3 -> 1/61 + 1/63
        // p2: FTS #2 + vec #2 -> 1/62 + 1/62 (maior soma RRF? wait: 1/61+1/63 = 0.032266 vs 2/62 = 0.032258 -> ambos somam!)
        val hit1 = res.hits.first { it.passageId == 1 }
        val hit2 = res.hits.first { it.passageId == 2 }
        val hit3 = res.hits.first { it.passageId == 3 }
        assertEquals(1, hit1.ftsRank)
        assertEquals(2, hit2.ftsRank)
        assertEquals(2, hit2.vectorRank)
        assertEquals(0, hit3.ftsRank)
        assertEquals(1, hit3.vectorRank)
        assertEquals(1f / 62f + 1f / 62f, hit2.rrfScore, 1e-5f)
        assertEquals(1f / 61f, hit3.rrfScore, 1e-5f)
        assertTrue("Consenso em ambas as listas (p2) deve vencer lista única #1 (p3)", hit2.rrfScore > hit3.rrfScore)
    }

    @Test
    fun `KnowledgeGraphEngine PPR conserves mass with alpha 0_85 BFS finds maxHops=3 paths and negative proof flags unbridged anchors`() {
        val graph = BomSamaritanoDomainPack.createFallbackGraph()

        // PPR a partir de Samaritano (id=6) com nós sem saída (Jumento=7, Hospedaria=8, Hospedeiro=9, Proximo=10)
        val ppr = graph.personalizedPageRank(anchorNodeIds = listOf(6), alpha = 0.85f, iterations = 20)
        val totalMass = ppr.values.sum()
        assertEquals("PPR deve conservar massa total = 1.0 mesmo com dangling nodes", 1.0f, totalMass, 0.01f)
        assertTrue((ppr[6] ?: 0f) > 0f)
        assertTrue((ppr[8] ?: 0f) > 0f) // Hospedaria alcançada a partir de Samaritano
        assertTrue((ppr[10] ?: 0f) > 0f) // Proximo alcançado a partir de Samaritano

        // BFS direcionado: Samaritano (6) -> Viajante (1) -> Estrada (2) (2 saltos <= maxHops=3)
        val directedPath = graph.findShortestPath(originId = 6, targetId = 2, maxHops = 3)
        assertEquals(listOf(6, 1, 2), directedPath)

        // Limite maxHops=1 não alcança Estrada (2) a partir de Samaritano (6)
        assertTrue(graph.findShortestPath(originId = 6, targetId = 2, maxHops = 1).isEmpty())

        // Prova Negativa Topológica:
        val samaritanoNode = GraphNode(6, "Samaritano", "PERSONAGEM", emptyList())
        val hospedeiroNode = GraphNode(9, "Hospedeiro", "PERSONAGEM", emptyList())
        assertFalse(
            "Âncoras conectadas (Samaritano -> Hospedeiro) não devem acionar prova negativa",
            graph.checkTopologicalNegativeProof(listOf(samaritanoNode, hospedeiroNode), maxHops = 3)
        )

        val disconnectedGraph = KnowledgeGraphEngine(
            nodes = mapOf(
                1 to GraphNode(1, "Ilha_A", "LUGAR", listOf("ilha a")),
                2 to GraphNode(2, "Ilha_B", "LUGAR", listOf("ilha b"))
            ),
            adjacency = emptyMap()
        )
        assertTrue(
            "Âncoras sem caminho dentro de maxHops=3 devem acionar prova negativa",
            disconnectedGraph.checkTopologicalNegativeProof(
                listOf(GraphNode(1, "Ilha_A", "LUGAR", emptyList()), GraphNode(2, "Ilha_B", "LUGAR", emptyList())),
                maxHops = 3
            )
        )
        assertTrue(
            "Nenhuma âncora identificada deve acionar prova negativa",
            disconnectedGraph.checkTopologicalNegativeProof(emptyList(), maxHops = 3)
        )
        assertFalse(
            "Âncora única sem par não aciona prova negativa inter-conceitual",
            disconnectedGraph.checkTopologicalNegativeProof(listOf(GraphNode(1, "Ilha_A", "LUGAR", emptyList())), maxHops = 3)
        )
    }

    @Test
    fun `NeuroSymbolicMemoryManager enforces mutual exclusion across all 3 engines and Fluxo 2 keeps NLI resident without loading embedder`() = runTest {
        val concurrentCount = AtomicInteger(0)
        val maxConcurrent = AtomicInteger(0)
        val lifecycle = mutableListOf<String>()

        val manager = NeuroSymbolicMemoryManager(
            onUnload = { engine -> lifecycle.add("UNLOAD:$engine") },
            onLoad = { engine -> lifecycle.add("LOAD:$engine") }
        )

        suspend fun trackedRun(engine: ActiveEngine) = manager.runWith(engine) {
            val cur = concurrentCount.incrementAndGet()
            maxConcurrent.updateAndGet { prev -> maxOf(prev, cur) }
            delay(15)
            concurrentCount.decrementAndGet()
        }

        val j1 = async { trackedRun(ActiveEngine.EMBEDDING_ENCODER) }
        val j2 = async { trackedRun(ActiveEngine.NLI_ENCODER) }
        val j3 = async { trackedRun(ActiveEngine.MINI_LLM) }
        j1.await(); j2.await(); j3.await()
        assertEquals("Mutex deve garantir no máximo 1 motor neural ativo por vez", 1, maxConcurrent.get())
        assertTrue(lifecycle.contains("LOAD:EMBEDDING_ENCODER"))
        assertTrue(lifecycle.contains("LOAD:NLI_ENCODER"))
        assertTrue(lifecycle.contains("LOAD:MINI_LLM"))

        // Agora valida Fluxo 2 (ASAG) vs Fluxo 1 (Chat) no VerbumEvaluationPipeline
        val fluxoEvents = mutableListOf<String>()
        val fakeEmbedder = FakeEmbeddingEncoder(
            queryMap = mapOf("Quem ajudou o viajante na estrada?" to floatArrayOf(1f, 0f, 0f, 0f))
        )
        val fakeNli = FakeNliEncoder { _, _ ->
            NliProbabilities(entailment = 0.90f, neutral = 0.06f, contradiction = 0.04f)
        }
        val fluxoMgr = NeuroSymbolicMemoryManager(
            onUnload = { fluxoEvents.add("UNLOAD:$it") },
            onLoad = { fluxoEvents.add("LOAD:$it") }
        )
        val pipeline = VerbumEvaluationPipeline(
            gemmaProvider = null,
            nliEncoder = fakeNli,
            knowledgeGraph = BomSamaritanoDomainPack.createFallbackGraph(),
            embeddingEncoder = fakeEmbedder,
            memoryManager = fluxoMgr,
            executionPolicy = TierExecutionPolicy.forTier(HardwareTier.TIER_1_ENTRY)
        )
        val q1 = BomSamaritanoDomainPack.QUESTION_1

        // Duas avaliações seguidas no Fluxo 2 (ASAG): NLI carrega 1x e permanece residente; EMBEDDING_ENCODER NUNCA é carregado!
        val r1 = pipeline.evaluate(q1.prompt, q1.sampleAnswer, q1.rubricConcepts, q1.biblicalReference)
        val r2 = pipeline.evaluate(q1.prompt, q1.sampleAnswer, q1.rubricConcepts, q1.biblicalReference)

        assertEquals(0, fakeEmbedder.encodeQueryCalls)
        assertEquals(0, fakeEmbedder.encodePassageCalls)
        assertFalse(r1.hybridSearchUsedEmbeddings)
        assertFalse(r2.hybridSearchUsedEmbeddings)
        assertTrue("Fluxo 2 deve ainda retornar hits FTS5 BM25", r1.hybridSearchHits.isNotEmpty())
        assertEquals(
            "NLI_ENCODER deve carregar apenas 1x e permanecer quente entre avaliações ASAG",
            listOf("LOAD:NLI_ENCODER"),
            fluxoEvents
        )

        // Fluxo 1 (Chat de Domínio Fechado) via HybridAiEngine aciona EMBEDDING_ENCODER via Mutex e descarrega NLI
        val hybridAi = HybridAiEngine(pipeline = pipeline)
        val chatReply = hybridAi.answerBibleQuestion("Quem ajudou o viajante na estrada?")
        assertTrue(chatReply.found)
        assertEquals(1, fakeEmbedder.encodeQueryCalls)
        assertEquals(
            listOf("LOAD:NLI_ENCODER", "UNLOAD:NLI_ENCODER", "LOAD:EMBEDDING_ENCODER"),
            fluxoEvents
        )
    }

    @Test
    fun `NeuroSymbolicAsagEngine uses strict Appendix A4 NLI formula without partial or cosine hacks`() = runTest {
        val concepts = listOf(
            TheologicalConcept(
                id = "c1",
                label = "P1",
                description = "Primeira proposição",
                keywords = listOf("alfa", "entail"),
                weight = 4.0f,
                atomicStatement = "Alfa implica verdade."
            ),
            TheologicalConcept(
                id = "c2",
                label = "P2",
                description = "Segunda proposição",
                keywords = listOf("beta", "contra"),
                weight = 4.0f,
                atomicStatement = "Beta implica verdade."
            ),
            TheologicalConcept(
                id = "c3",
                label = "P3",
                description = "Terceira proposição",
                keywords = listOf("gama", "neutro"),
                weight = 2.0f,
                atomicStatement = "Gama implica verdade."
            )
        )

        // mDeBERTa INT8 (tau_E = 0.65):
        // P1: E=0.80 >= 0.65 -> +4.0
        // P2: C=0.60 >= 0.50 (com topic overlap "beta") -> -0.5 * 4.0 = -2.0
        // P3: E=0.58 < 0.65 -> NEUTRAL/OMISSION (0.0! Nunca PARTIAL 0.60!)
        // Total = 4.0 - 2.0 + 0.0 = 2.0
        val nli = FakeNliEncoder("Cross-Encoder NLI (mDeBERTa-v3 INT8)") { premise, hypothesis ->
            when {
                hypothesis.contains("Alfa") && premise.contains("alfa", ignoreCase = true) ->
                    NliProbabilities(entailment = 0.80f, neutral = 0.15f, contradiction = 0.05f)
                hypothesis.contains("Beta") && premise.contains("beta", ignoreCase = true) ->
                    NliProbabilities(entailment = 0.05f, neutral = 0.35f, contradiction = 0.60f)
                hypothesis.contains("Gama") ->
                    NliProbabilities(entailment = 0.58f, neutral = 0.35f, contradiction = 0.07f)
                else ->
                    NliProbabilities(entailment = 0.10f, neutral = 0.85f, contradiction = 0.05f)
            }
        }

        val engine = NeuroSymbolicAsagEngine(nliEncoder = nli)
        val out = engine.evaluate(
            concepts = concepts,
            studentAnswer = "Alfa está certo. Beta está errado. Gama aparece levemente."
        )

        assertEquals(2.0f, out.factualPlan.score, 0.001f)
        val evals = out.factualPlan.propositionEvaluations.associateBy { it.proposition.id }
        assertEquals(PropositionVerdict.ENTAILMENT, evals["c1"]?.verdict)
        assertEquals(4.0f, evals["c1"]!!.scoreDelta, 0.001f)

        assertEquals(PropositionVerdict.CONTRADICTION, evals["c2"]?.verdict)
        assertEquals(-2.0f, evals["c2"]!!.scoreDelta, 0.001f)

        assertEquals(PropositionVerdict.OMISSION, evals["c3"]?.verdict)
        assertEquals(0.0f, evals["c3"]!!.scoreDelta, 0.001f)
        assertTrue(
            "Nunca deve emitir veredito PARTIAL nem embeddingCosine",
            out.factualPlan.propositionEvaluations.none { it.verdict == PropositionVerdict.PARTIAL || it.embeddingCosine != null }
        )

        // Verifica clamp inferior em 0.0 quando todas as proposições contradizem
        val allContraNli = FakeNliEncoder("Cross-Encoder NLI (mDeBERTa-v3 INT8)") { _, _ ->
            NliProbabilities(entailment = 0.02f, neutral = 0.08f, contradiction = 0.90f)
        }
        val clamped = NeuroSymbolicAsagEngine(nliEncoder = allContraNli).evaluate(
            concepts = concepts,
            studentAnswer = "Alfa, beta e gama estão todos falsos."
        )
        assertEquals(0.0f, clamped.factualPlan.score, 0.001f)
    }

    @Test
    fun `splitIntoClauses does not split mid-sentence contrast clauses on comma mas`() {
        val sentence = "O sacerdote e o levita viram o viajante ferido, mas o ignoraram e passaram direto."
        val units = NeuroSymbolicAsagEngine.splitIntoClauses(sentence)
        assertTrue(
            "Sentença única com ', mas' não pode ser quebrada ao meio gerando falsa contradição: $units",
            units.all { it.contains("viram o viajante ferido") && it.contains("mas o ignoraram e passaram direto") }
        )
        assertTrue(
            "Cláusula órfã começando com 'mas ' não deve existir: $units",
            units.none { it.startsWith("mas ", ignoreCase = true) }
        )
    }

    @Test
    fun `distinctiveTokens gate blocks cross-clause false contradiction across sibling propositions`() = runTest {
        val concepts = BomSamaritanoDomainPack.CONCEPTS_Q2_CONTRASTE_REACOES
        // Mesmo com NLI emitindo C=0.99 na cláusula do samaritano ("Por outro lado, o samaritano...")
        // contra sacerdote e levita, o gate D_i impede falsa contradição em proposições de outros personagens.
        val nli = FakeNliEncoder("Cross-Encoder NLI (mDeBERTa-v3 INT8)") { premise, hypothesis ->
            when {
                hypothesis.contains("sacerdote", ignoreCase = true) && premise.contains("sacerdote", ignoreCase = true) ->
                    NliProbabilities(entailment = 0.91f, neutral = 0.06f, contradiction = 0.03f)
                hypothesis.contains("samaritano", ignoreCase = true) && premise.contains("samaritano", ignoreCase = true) ->
                    NliProbabilities(entailment = 0.97f, neutral = 0.02f, contradiction = 0.01f)
                hypothesis.contains("levita", ignoreCase = true) ->
                    NliProbabilities(entailment = 0.01f, neutral = 0.01f, contradiction = 0.98f)
                hypothesis.contains("sacerdote", ignoreCase = true) ->
                    NliProbabilities(entailment = 0.00f, neutral = 0.01f, contradiction = 0.99f)
                else ->
                    NliProbabilities(entailment = 0.05f, neutral = 0.90f, contradiction = 0.05f)
            }
        }

        val engine = NeuroSymbolicAsagEngine(nliEncoder = nli)
        val out = engine.evaluate(
            concepts = concepts,
            studentAnswer = "O sacerdote viu o viajante ferido na estrada, mas preferiu ignorar e passou pelo outro lado. " +
                "Por outro lado, o samaritano sentiu compaixão assim que o viu e parou para cuidar dele."
        )

        val evals = out.factualPlan.propositionEvaluations.associateBy { it.proposition.id }
        assertEquals(PropositionVerdict.ENTAILMENT, evals["lc10_q2_p1_sacerdote"]?.verdict)
        assertEquals(PropositionVerdict.OMISSION, evals["lc10_q2_p2_levita"]?.verdict)
        assertEquals(0.0f, evals["lc10_q2_p2_levita"]!!.scoreDelta, 0.001f)
        assertEquals(PropositionVerdict.ENTAILMENT, evals["lc10_q2_p3_samaritano"]?.verdict)
        assertEquals(6.7f, out.factualPlan.score, 0.05f)
    }

    @Test
    fun `holistic full-answer entailment guard protects valid answer from isolated sub-clause contradiction`() = runTest {
        val concepts = BomSamaritanoDomainPack.CONCEPTS_Q3_CUIDADO_HOSPEDARIA
        val answer = "O samaritano tratou suas feridas usando óleo e vinho; " +
            "em seguida, colocou-o sobre o seu próprio jumento e conduziu-o até uma hospedaria; " +
            "por fim, pagou ao hospedeiro."

        val nli = FakeNliEncoder("Cross-Encoder NLI (mDeBERTa-v3 INT8)") { premise, hypothesis ->
            val isFull = premise.contains("óleo e vinho") && premise.contains("jumento") && premise.contains("hospedeiro")
            when {
                hypothesis.contains("jumento", ignoreCase = true) && isFull ->
                    NliProbabilities(entailment = 0.92f, neutral = 0.05f, contradiction = 0.03f)
                hypothesis.contains("jumento", ignoreCase = true) && !isFull ->
                    NliProbabilities(entailment = 0.02f, neutral = 0.08f, contradiction = 0.90f)
                hypothesis.contains("óleo e vinho", ignoreCase = true) && premise.contains("óleo e vinho") ->
                    NliProbabilities(entailment = 0.96f, neutral = 0.03f, contradiction = 0.01f)
                hypothesis.contains("hospedeiro", ignoreCase = true) && premise.contains("hospedeiro") ->
                    NliProbabilities(entailment = 0.95f, neutral = 0.04f, contradiction = 0.01f)
                else ->
                    NliProbabilities(entailment = 0.05f, neutral = 0.90f, contradiction = 0.05f)
            }
        }

        val engine = NeuroSymbolicAsagEngine(nliEncoder = nli)
        val out = engine.evaluate(concepts = concepts, studentAnswer = answer)

        val evals = out.factualPlan.propositionEvaluations.associateBy { it.proposition.id }
        assertEquals(PropositionVerdict.ENTAILMENT, evals["lc10_q3_p1_feridas_oleo_vinho"]?.verdict)
        assertEquals(PropositionVerdict.ENTAILMENT, evals["lc10_q3_p2_jumento_hospedaria"]?.verdict)
        assertEquals(PropositionVerdict.ENTAILMENT, evals["lc10_q3_p3_pagou_hospedeiro"]?.verdict)
        assertEquals(10.0f, out.factualPlan.score, 0.01f)
    }

    @Test
    fun `genuine role-swap and minimal negation still trigger CONTRADICTION with minus 0_5 weight penalty`() = runTest {
        val concepts = listOf(
            TheologicalConcept(
                id = "prop_sacerdote",
                label = "Sacerdote omitiu-se",
                description = "O sacerdote ignorou o viajante.",
                keywords = listOf("sacerdote"),
                weight = 4.0f,
                atomicStatement = "O sacerdote ignorou o viajante ferido."
            ),
            TheologicalConcept(
                id = "prop_samaritano",
                label = "Samaritano ajudou",
                description = "O samaritano ajudou o viajante.",
                keywords = listOf("samaritano", "compaixao"),
                weight = 6.0f,
                atomicStatement = "O samaritano sentiu compaixão e ajudou o viajante."
            )
        )

        // Caso 1: Troca de papéis (fullAnswer E=0.01, C=0.95 + cláusula distintiva C=0.98)
        val roleSwapNli = FakeNliEncoder("Cross-Encoder NLI (mDeBERTa-v3 INT8)") { premise, hypothesis ->
            when {
                premise.contains("sacerdote", ignoreCase = true) && premise.contains("samaritano", ignoreCase = true) ->
                    NliProbabilities(entailment = 0.01f, neutral = 0.04f, contradiction = 0.95f)
                hypothesis.contains("sacerdote", ignoreCase = true) && premise.contains("sacerdote", ignoreCase = true) ->
                    NliProbabilities(entailment = 0.01f, neutral = 0.01f, contradiction = 0.98f)
                hypothesis.contains("samaritano", ignoreCase = true) && premise.contains("samaritano", ignoreCase = true) ->
                    NliProbabilities(entailment = 0.01f, neutral = 0.01f, contradiction = 0.98f)
                else ->
                    NliProbabilities(entailment = 0.05f, neutral = 0.90f, contradiction = 0.05f)
            }
        }
        val roleSwapOut = NeuroSymbolicAsagEngine(nliEncoder = roleSwapNli).evaluate(
            concepts = concepts,
            studentAnswer = "O sacerdote sentiu compaixão e ajudou. O samaritano ignorou o viajante."
        )
        val roleEvals = roleSwapOut.factualPlan.propositionEvaluations.associateBy { it.proposition.id }
        assertEquals(PropositionVerdict.CONTRADICTION, roleEvals["prop_sacerdote"]?.verdict)
        assertEquals(-2.0f, roleEvals["prop_sacerdote"]!!.scoreDelta, 0.001f)
        assertEquals(PropositionVerdict.CONTRADICTION, roleEvals["prop_samaritano"]?.verdict)
        assertEquals(-3.0f, roleEvals["prop_samaritano"]!!.scoreDelta, 0.001f)
        assertEquals(0.0f, roleSwapOut.factualPlan.score, 0.001f)

        // Caso 2: Negação mínima (prop_sacerdote E=0.92; prop_samaritano fullAnswer E=0.10, C=0.85 + cláusula C=0.95)
        val minNegNli = FakeNliEncoder("Cross-Encoder NLI (mDeBERTa-v3 INT8)") { premise, hypothesis ->
            val isFull = premise.contains("sacerdote", ignoreCase = true) && premise.contains("samaritano", ignoreCase = true)
            when {
                hypothesis.contains("sacerdote", ignoreCase = true) && premise.contains("sacerdote", ignoreCase = true) ->
                    NliProbabilities(entailment = 0.92f, neutral = 0.05f, contradiction = 0.03f)
                hypothesis.contains("samaritano", ignoreCase = true) && isFull ->
                    NliProbabilities(entailment = 0.10f, neutral = 0.05f, contradiction = 0.85f)
                hypothesis.contains("samaritano", ignoreCase = true) && premise.contains("samaritano", ignoreCase = true) ->
                    NliProbabilities(entailment = 0.02f, neutral = 0.03f, contradiction = 0.95f)
                else ->
                    NliProbabilities(entailment = 0.05f, neutral = 0.90f, contradiction = 0.05f)
            }
        }
        val minNegOut = NeuroSymbolicAsagEngine(nliEncoder = minNegNli).evaluate(
            concepts = concepts,
            studentAnswer = "O sacerdote ignorou o viajante. Porém o samaritano não sentiu compaixão e não ajudou."
        )
        val minEvals = minNegOut.factualPlan.propositionEvaluations.associateBy { it.proposition.id }
        assertEquals(PropositionVerdict.ENTAILMENT, minEvals["prop_sacerdote"]?.verdict)
        assertEquals(4.0f, minEvals["prop_sacerdote"]!!.scoreDelta, 0.001f)
        assertEquals(PropositionVerdict.CONTRADICTION, minEvals["prop_samaritano"]?.verdict)
        assertEquals(-3.0f, minEvals["prop_samaritano"]!!.scoreDelta, 0.001f)
        assertEquals(1.0f, minNegOut.factualPlan.score, 0.001f)
    }

    @Test
    fun `KnowledgeGraphEngine canonicalizeText resolves technical aliases and 2-char acronyms agnostically`() {
        val bioGraph = KnowledgeGraphEngine(
            nodes = mapOf(
                1 to GraphNode(1, "Fosfofrutoquinase_1", "ENZIMA", listOf("PFK-1", "PFK1", "fosfofrutoquinase")),
                2 to GraphNode(2, "Hexoquinase", "ENZIMA", listOf("HK", "hexocinase")),
                3 to GraphNode(3, "Frutose_1_6_Bisfosfato", "METABOLITO", listOf("F1,6BP", "FBP"))
            ),
            adjacency = mapOf(
                2 to listOf(GraphEdge(2, 1, "PRECEDE_ETAPA", 1.0f)),
                1 to listOf(GraphEdge(1, 3, "CATALISA_FORMACAO_DE", 1.0f))
            )
        )

        val canonical = bioGraph.canonicalizeText("Na glicólise, a HK inicia a via e a PFK-1 produz F1,6BP.")
        assertTrue("Alias 'HK' deve canonizar para 'hexoquinase': $canonical", canonical.contains("hexoquinase"))
        assertTrue("Alias 'PFK-1' deve canonizar para 'fosfofrutoquinase 1': $canonical", canonical.contains("fosfofrutoquinase 1"))

        val anchors = bioGraph.findAnchorNodes("A HK e a PFK-1 regulam a glicólise.")
        val names = anchors.map { it.name }.toSet()
        assertTrue("Sigla técnica de 2 caracteres 'HK' deve ancorar Hexoquinase: $names", "Hexoquinase" in names)
        assertTrue("Sigla 'PFK-1' deve ancorar Fosfofrutoquinase_1: $names", "Fosfofrutoquinase_1" in names)
    }

    @Test
    fun `Orbis4OutputGuard blocks citrato in Verbum but permits citrato in BioBlocks rubrics`() {
        val fallback = "Fallback seguro."
        val verbumRubric = listOf(
            TheologicalConcept(
                id = "v1",
                label = "Compaixão do Samaritano",
                description = "O samaritano cuidou do viajante.",
                keywords = listOf("samaritano", "compaixao", "viajante"),
                weight = 10.0f
            )
        )
        val bioRubric = listOf(
            TheologicalConcept(
                id = "b1",
                label = "Formação de Citrato",
                description = "Acetil-CoA condensa com oxaloacetato formando citrato.",
                keywords = listOf("citrato", "oxaloacetato", "acetil"),
                weight = 10.0f
            )
        )

        val verbumOut = Orbis4OutputGuard.guardFeedback(
            rawOutput = "O samaritano produziu citrato no caminho.",
            score = 10.0f,
            matched = verbumRubric,
            missing = emptyList(),
            negated = emptyList(),
            fallback = fallback
        )
        assertEquals("Em domínio bíblico, 'citrato' continua bloqueado como alucinação 270M", fallback, verbumOut)

        val bioReply = "Excelente! Você explicou corretamente a condensação que forma citrato a partir de oxaloacetato."
        val bioOut = Orbis4OutputGuard.guardFeedback(
            rawOutput = bioReply,
            score = 10.0f,
            matched = bioRubric,
            missing = emptyList(),
            negated = emptyList(),
            fallback = fallback
        )
        assertEquals("Em domínio BioBlocks onde 'citrato' está na rubrica, o guard deve permitir", bioReply, bioOut)
    }

    @Test
    fun `HardwareTier TIER_1_ENTRY enforces Matriz dynamic templates with zero mini-LLM RAM`() {
        assertTrue(
            "Tier 1 (<=4 GB) deve usar Templates Dinâmicos Estruturados conforme Matriz.pdf",
            HardwareTier.TIER_1_ENTRY.recommendedLlmName.contains("Templates Dinâmicos", ignoreCase = true)
        )
        assertTrue(
            "NLI recomendado deve refletir mDeBERTa-v3 Selective INT8 calibrado",
            HardwareTier.TIER_1_ENTRY.recommendedNliName.contains("mDeBERTa-v3", ignoreCase = true)
        )
    }
}
