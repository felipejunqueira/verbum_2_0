package com.example.verbum

import android.content.Context
import android.os.Debug
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.verbum.domain.ActiveDomainPack
import com.example.verbum.domain.BomSamaritanoDomainPack
import com.example.verbum.engine.ActiveEngine
import com.example.verbum.engine.ModelFileManager
import com.example.verbum.engine.NeuroSymbolicMemoryManager
import com.example.verbum.engine.OnnxNliCrossEncoder
import com.example.verbum.engine.VerbumEvaluationPipeline
import com.example.verbum.model.DiscursiveQuestion
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.Locale

/**
 * Benchmark cego completo no silício real do Moto G30 (`ZF523H5482`):
 * 1. Todas as 40 respostas humanas do corpus `bom_samaritano_corpus_40.json` no pipeline ASAG real.
 * 2. Fluxo 1 completo: Busca Híbrida (`FTS5 BM25 + E5 INT8 + RRF k=60`) + Grafo 10 nós + PPR + BFS
 *    + Prova Negativa Topológica + Swap Sequencial (`Mutex`).
 * 3. Teste ao vivo de `Best-of-N (LFM2.5-350M + mDeBERTa-v3 NLI + Orbis4OutputGuard + Mutex)`.
 */
@RunWith(AndroidJUnit4::class)
class BomSamaritano40EvalOnDeviceTest {

    companion object {
        private const val TAG = "VerbumBomSamaritano40"
        private const val CORPUS_FILE = "bom_samaritano_corpus_40.json"
        private const val RESULTS_40_FILE = "bom_samaritano_40_results_motog30.jsonl"
        private const val RESULTS_FLUXO1_FILE = "bom_samaritano_fluxo1_hybrid_motog30.jsonl"
    }

    private data class CorpusCase(
        val caseId: String,
        val questionId: String,
        val persona: String,
        val expectedHumanBand: String,
        val answer: String
    )

    private data class Fluxo1Query(
        val id: String,
        val query: String,
        val description: String
    )

    private fun resolveExternalDir(context: Context): File =
        context.getExternalFilesDir(null) ?: context.filesDir

    private fun currentRamPssMb(): Double = runCatching {
        val mi = Debug.MemoryInfo()
        Debug.getMemoryInfo(mi)
        mi.totalPss / 1024.0
    }.getOrDefault(0.0)

    private fun currentNativeHeapMb(): Double = runCatching {
        Debug.getNativeHeapAllocatedSize() / (1024.0 * 1024.0)
    }.getOrDefault(0.0)

    private fun finiteDouble(v: Float): Double =
        v.toDouble().let { if (it.isFinite()) it else 0.0 }

    private fun finiteDouble(v: Double): Double =
        if (v.isFinite()) v else 0.0

    private fun loadCorpusCases(context: Context): List<CorpusCase> {
        val extDir = resolveExternalDir(context)
        val candidates = listOf(
            File(extDir, CORPUS_FILE),
            File("/sdcard/Android/data/org.verbum.app/files/$CORPUS_FILE")
        )
        val corpusFile = candidates.firstOrNull { it.exists() && it.isFile && it.length() > 0L }
            ?: error("Corpus JSON não encontrado em ${candidates.map { it.absolutePath }}")

        val root = JSONObject(corpusFile.readText(Charsets.UTF_8))
        val casesArray = root.getJSONArray("cases")
        return List(casesArray.length()) { idx ->
            val obj = casesArray.getJSONObject(idx)
            CorpusCase(
                caseId = obj.getString("case_id"),
                questionId = obj.getString("question_id"),
                persona = obj.getString("persona"),
                expectedHumanBand = obj.getString("expected_human_band"),
                answer = obj.getString("answer")
            )
        }
    }

    private fun upsertJsonlByTypes(outFile: File, typesToReplace: Set<String>, newLines: List<String>) {
        val kept = if (outFile.exists()) {
            outFile.readLines(Charsets.UTF_8)
                .filter { it.isNotBlank() }
                .filter { line ->
                    val lineType = runCatching { JSONObject(line).optString("type", "") }.getOrDefault("")
                    lineType !in typesToReplace
                }
        } else {
            emptyList()
        }
        val merged = kept + newLines
        outFile.writeText(merged.joinToString("\n") + "\n", Charsets.UTF_8)
    }

    @Test
    fun runAll40BomSamaritanoHumanCasesOnMotoG30(): Unit = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        assertSame("ActiveDomainPack deve apontar para BomSamaritanoDomainPack", BomSamaritanoDomainPack, ActiveDomainPack.current)

        val cases = loadCorpusCases(context)
        assertEquals("Corpus deve conter exatamente 40 casos", 40, cases.size)

        val questionsById = BomSamaritanoDomainPack.labQuestions
            .filterIsInstance<DiscursiveQuestion>()
            .associateBy { it.id }

        val initialRamPssMb = currentRamPssMb()
        val pipeline = VerbumEvaluationPipeline(context)
        val outFile = File(resolveExternalDir(context), RESULTS_40_FILE)
        outFile.writeText("", Charsets.UTF_8)

        try {
            assertTrue("NLI precisa estar pronto no dispositivo", pipeline.isNliReady)
            assertEquals("Grafo SQLite do Bom Samaritano deve ter 10 nós", 10, pipeline.knowledgeGraph.nodeCount)
            assertEquals("Grafo SQLite do Bom Samaritano deve ter 9 arestas", 9, pipeline.knowledgeGraph.edgeCount)
            assertEquals("Grafo SQLite do Bom Samaritano deve ter 8 passagens", 8, pipeline.knowledgeGraph.getAllPassages().size)

            val memProfile = NeuroSymbolicMemoryManager.detectMemoryProfile(context)
            val nliDisplay = ModelFileManager.getNliDisplayName(context) ?: "unknown"
            val onnxEnc = pipeline.nliEncoder as? OnnxNliCrossEncoder

            val warmStart = System.nanoTime()
            val warmed = pipeline.warmUpNli()
            val warmupMs = (System.nanoTime() - warmStart) / 1_000_000L
            val warmupRamPssMb = currentRamPssMb()
            assertTrue("warmUpNli() deve concluir com sucesso", warmed)

            val threshold = onnxEnc?.recommendedEntailmentThreshold ?: 0.65f
            Log.i(
                TAG,
                "INIT40 tier=${memProfile.tier.name} totalRamMb=${memProfile.totalRamMb} availRamMb=${memProfile.availableRamMb} " +
                    "nliDisplay='$nliDisplay' engine='${pipeline.nliEncoder?.engineName}' threshold=$threshold " +
                    "initialRamPssMb=${String.format(Locale.US, "%.1f", initialRamPssMb)} " +
                    "warmupMs=$warmupMs warmupRamPssMb=${String.format(Locale.US, "%.1f", warmupRamPssMb)} " +
                    "llmReady=${pipeline.isModelReady}"
            )

            val nliFlags = mutableListOf<Boolean>()
            val scores = mutableListOf<Float>()

            for ((idx, c) in cases.withIndex()) {
                val question = questionsById[c.questionId]
                    ?: error("Questão ${c.questionId} ausente em BomSamaritanoDomainPack")
                val rubric = BomSamaritanoDomainPack.getRubricForQuestion(c.questionId)
                    ?: error("Rubrica ${c.questionId} ausente em BomSamaritanoDomainPack")

                val res = pipeline.evaluate(
                    prompt = question.prompt,
                    studentAnswer = c.answer,
                    concepts = rubric.concepts,
                    biblicalReference = rubric.reference,
                    enableBestOfNSurface = false
                )
                nliFlags.add(res.nliEngineActive)
                scores.add(res.score)

                val propsArr = JSONArray()
                for (pe in res.propositionEvaluations) {
                    val p = pe.probabilities
                    val propObj = JSONObject().apply {
                        put("id", pe.proposition.id)
                        put("label", pe.proposition.label)
                        put("weight", finiteDouble(pe.proposition.weight))
                        put("verdict", pe.verdict.name)
                        if (p != null) {
                            put("entailment", finiteDouble(p.entailment))
                            put("neutral", finiteDouble(p.neutral))
                            put("contradiction", finiteDouble(p.contradiction))
                        } else {
                            put("entailment", JSONObject.NULL)
                            put("neutral", JSONObject.NULL)
                            put("contradiction", JSONObject.NULL)
                        }
                        put("score_delta", finiteDouble(pe.scoreDelta))
                        put("reason", pe.reason)
                    }
                    propsArr.put(propObj)
                }

                val ftsArr = JSONArray()
                for (hit in res.hybridSearchHits) {
                    ftsArr.put(
                        JSONObject().apply {
                            put("ref", hit.reference)
                            put("fts_rank", hit.ftsRank)
                        }
                    )
                }

                val pprArr = JSONArray()
                for ((nodeName, nodeScore) in res.pprTopNodes.take(5)) {
                    pprArr.put(
                        JSONObject().apply {
                            put("node", nodeName)
                            put("score", finiteDouble(nodeScore))
                        }
                    )
                }

                val t = res.timings
                val timingsObj = JSONObject().apply {
                    put("hybrid_search_ms", t?.hybridSearchMs ?: res.hybridSearchMs)
                    put("stage1_ms", t?.stage1Ms ?: 0L)
                    put("stage2_ms", t?.stage2SurfaceMs ?: 0L)
                    put("total_ms", t?.totalMs ?: 0L)
                    put("onnx_calls", t?.onnxCallCount ?: 0)
                    put("ram_pss_mb", finiteDouble(t?.ramPssMb ?: currentRamPssMb().toFloat()))
                    put("native_heap_mb", finiteDouble(t?.nativeHeapMb ?: currentNativeHeapMb().toFloat()))
                }

                val row = JSONObject().apply {
                    put("case_id", c.caseId)
                    put("question_id", c.questionId)
                    put("persona", c.persona)
                    put("expected_human_band", c.expectedHumanBand)
                    put("answer", c.answer)
                    put("score", finiteDouble(res.score))
                    put("is_passed", res.isPassed)
                    put("engine_used", res.engineUsed)
                    put("nli_active", res.nliEngineActive)
                    put("matched_concepts", JSONArray(res.matchedConcepts.map { it.label }))
                    put("missing_concepts", JSONArray(res.missingConcepts.map { it.label }))
                    put("detected_negations", JSONArray(res.detectedNegations))
                    put("propositions", propsArr)
                    put("fts_hits", ftsArr)
                    put("ppr_top_nodes", pprArr)
                    put("subgraph_edges", JSONArray(res.subgraphEdges))
                    put("topological_negative_proof", res.topologicalNegativeProof)
                    put("timings", timingsObj)
                    put("formative_feedback", res.formativeFeedback)
                    put("surface_realizer_mode", res.surfaceRealizerMode)
                    put("order_violations", JSONArray(res.orderViolations))
                    put("warmup_ms", warmupMs)
                    put("initial_ram_pss_mb", finiteDouble(initialRamPssMb))
                    put("warmup_ram_pss_mb", finiteDouble(warmupRamPssMb))
                    put("entailment_threshold", finiteDouble(threshold))
                }

                outFile.appendText(row.toString() + "\n", Charsets.UTF_8)

                val propSummary = res.propositionEvaluations.joinToString(" | ") { pe ->
                    val e = pe.probabilities?.entailment ?: -1f
                    val cc = pe.probabilities?.contradiction ?: -1f
                    "${pe.proposition.id}=${pe.verdict.name.take(3)}(E=${String.format(Locale.US, "%.2f", e)},C=${String.format(Locale.US, "%.2f", cc)})"
                }
                Log.i(
                    TAG,
                    "CASE40 [${idx + 1}/40] ${c.caseId} (${c.persona}) | score=${res.score} passed=${res.isPassed} " +
                        "ms=${t?.totalMs ?: 0} s1=${t?.stage1Ms ?: 0} s2=${t?.stage2SurfaceMs ?: 0} calls=${t?.onnxCallCount ?: 0} " +
                        "pss=${String.format(Locale.US, "%.1f", t?.ramPssMb ?: 0f)}MB | $propSummary"
                )
            }

            assertEquals("Devem ter sido avaliados todos os 40 casos", 40, scores.size)
            assertTrue("NLI deve estar ativo em todos os 40 casos", nliFlags.all { it })
            assertEquals("Arquivo JSONL deve ter 40 linhas", 40, outFile.readLines(Charsets.UTF_8).count { it.isNotBlank() })
            Log.i(TAG, "COMPLETE_40 path=${outFile.absolutePath}")
        } finally {
            pipeline.memoryManager.releaseAll()
        }
    }

    @Test
    fun runFluxo1HybridSearchAndNegativeProofOnMotoG30(): Unit = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        assertSame("ActiveDomainPack deve apontar para BomSamaritanoDomainPack", BomSamaritanoDomainPack, ActiveDomainPack.current)

        val pipeline = VerbumEvaluationPipeline(context)
        val outFile = File(resolveExternalDir(context), RESULTS_FLUXO1_FILE)

        try {
            assertTrue("Bi-Encoder E5 INT8 deve estar disponível no dispositivo", pipeline.hybridSearchEngine.isDenseSearchAvailable)
            assertEquals("Grafo SQLite do Bom Samaritano deve ter 10 nós", 10, pipeline.knowledgeGraph.nodeCount)

            val queries = listOf(
                Fluxo1Query("F1_01", "quem ajudou o homem assaltado e pagou a pousada?", "In-domain paraphrase: E5 semantic + FTS5 fusion"),
                Fluxo1Query("F1_02", "com o que o samaritano tratou os machucados do ferido?", "In-domain: P5 retrieval (oleo e vinho)"),
                Fluxo1Query("F1_03", "quem ignorou o viajante na estrada de jerusalem para jerico?", "In-domain: P3/P4 + Sacerdote/Levita PPR"),
                Fluxo1Query("F1_04", "qual a licao moral de Jesus sobre quem e o meu proximo?", "In-domain: P8/P1 + Proximo node"),
                Fluxo1Query("F1_05", "qual a relacao entre a hospedaria e o sacerdote no texto?", "Multi-hop / disconnected check on 10-node graph"),
                Fluxo1Query("F1_06", "como funciona a glicolise e o ciclo de krebs na celula?", "Strictly out-of-domain: must trigger topologicalNegativeProof=true")
            )

            val newLines = mutableListOf<String>()
            val denseFlags = mutableListOf<Boolean>()
            var f106NegativeProof = false

            for (q in queries) {
                val activeBefore = pipeline.memoryManager.currentActiveEngine
                val searchRes = pipeline.hybridSearchEngine.search(q.query, topK = 5)
                val activeAfter = pipeline.memoryManager.currentActiveEngine
                denseFlags.add(searchRes.usedDenseEmbeddings)

                val graphStart = System.nanoTime()
                val graphRes = pipeline.knowledgeGraph.queryRelationalContext(q.query, topK = 5)
                val graphMs = (System.nanoTime() - graphStart) / 1_000_000L

                if (q.id == "F1_06") {
                    f106NegativeProof = graphRes.topologicalNegativeProof
                }

                val pairwisePaths = JSONArray()
                val anchors = graphRes.anchorNodes
                if (anchors.size >= 2) {
                    for (i in anchors.indices) {
                        for (j in i + 1 until anchors.size) {
                            val a = anchors[i]
                            val b = anchors[j]
                            val dirAB = pipeline.knowledgeGraph.findShortestPath(a.id, b.id, maxHops = 3)
                            val dirBA = pipeline.knowledgeGraph.findShortestPath(b.id, a.id, maxHops = 3)
                            val undir = pipeline.knowledgeGraph.findUndirectedShortestPath(a.id, b.id, maxHops = 3)
                            pairwisePaths.put(
                                JSONObject().apply {
                                    put("from", a.name)
                                    put("to", b.name)
                                    put("directed_ab", JSONArray(dirAB.mapNotNull { id -> graphRes.topRankedNodes.find { it.first.id == id }?.first?.name ?: id.toString() }))
                                    put("directed_ba", JSONArray(dirBA.mapNotNull { id -> graphRes.topRankedNodes.find { it.first.id == id }?.first?.name ?: id.toString() }))
                                    put("directed_found", dirAB.isNotEmpty() || dirBA.isNotEmpty())
                                    put("undirected_hops", if (undir.size >= 2) undir.size - 1 else -1)
                                    put("undirected_path", JSONArray(undir.map { id ->
                                        when (id) {
                                            1 -> "Viajante"
                                            2 -> "Estrada"
                                            3 -> "Assaltantes"
                                            4 -> "Sacerdote"
                                            5 -> "Levita"
                                            6 -> "Samaritano"
                                            7 -> "Jumento"
                                            8 -> "Hospedaria"
                                            9 -> "Hospedeiro"
                                            10 -> "Proximo"
                                            else -> id.toString()
                                        }
                                    }))
                                }
                            )
                        }
                    }
                }

                val hitsArr = JSONArray()
                for (h in searchRes.hits) {
                    hitsArr.put(
                        JSONObject().apply {
                            put("passage_id", h.passageId)
                            put("ref", h.reference)
                            put("snippet", h.snippet)
                            put("fts_rank", h.ftsRank)
                            put("vector_rank", h.vectorRank)
                            put("cosine", finiteDouble(h.cosineSimilarity))
                            put("rrf_score", finiteDouble(h.rrfScore))
                        }
                    )
                }

                val pprArr = JSONArray()
                for ((node, score) in graphRes.topRankedNodes.take(5)) {
                    pprArr.put(
                        JSONObject().apply {
                            put("node", node.name)
                            put("score", finiteDouble(score))
                        }
                    )
                }

                val ramPssMb = currentRamPssMb()
                val nativeHeapMb = currentNativeHeapMb()

                val obj = JSONObject().apply {
                    put("type", "fluxo1_query")
                    put("query_id", q.id)
                    put("description", q.description)
                    put("query", q.query)
                    put("used_dense_embeddings", searchRes.usedDenseEmbeddings)
                    put("latency_ms", searchRes.latencyMs)
                    put("graph_latency_ms", graphMs)
                    put("ram_pss_mb", finiteDouble(ramPssMb))
                    put("native_heap_mb", finiteDouble(nativeHeapMb))
                    put("active_engine_before", activeBefore.name)
                    put("active_engine_after", activeAfter.name)
                    put("top_hits", hitsArr)
                    put("anchor_nodes", JSONArray(graphRes.anchorNodes.map { it.name }))
                    put("ppr_top_nodes", pprArr)
                    put("graph_bridges", JSONArray(graphRes.bridges))
                    put("subgraph_edges", JSONArray(graphRes.subgraphEdges))
                    put("topological_negative_proof", graphRes.topologicalNegativeProof)
                    put("pairwise_paths", pairwisePaths)
                }
                newLines.add(obj.toString())

                Log.i(
                    TAG,
                    "FLUXO1 ${q.id} | dense=${searchRes.usedDenseEmbeddings} latMs=${searchRes.latencyMs} graphMs=$graphMs " +
                        "pss=${String.format(Locale.US, "%.1f", ramPssMb)}MB negProof=${graphRes.topologicalNegativeProof} " +
                        "mutex=${activeBefore.name}->${activeAfter.name} " +
                        "topHit=${searchRes.hits.firstOrNull()?.reference ?: "NONE"}"
                )
            }

            // Explicit Mutex swap verification: EMBEDDING_ENCODER -> NLI_ENCODER -> EMBEDDING_ENCODER
            val beforeSwapEngine = pipeline.memoryManager.currentActiveEngine
            val beforeSwapRam = currentRamPssMb()

            val nliSwapStart = System.nanoTime()
            val nliWarmed = pipeline.warmUpNli()
            val nliSwapMs = (System.nanoTime() - nliSwapStart) / 1_000_000L
            val afterNliEngine = pipeline.memoryManager.currentActiveEngine
            val afterNliRam = currentRamPssMb()

            val embBackStart = System.nanoTime()
            // Usa consulta inédita fora do LRU queryFloatCache para forçar encodeQuery() e troca real no Mutex
            val reSearch = pipeline.hybridSearchEngine.search("quem pagou os dois denarios ao hospedeiro?", topK = 3)
            val embBackMs = (System.nanoTime() - embBackStart) / 1_000_000L
            val afterEmbBackEngine = pipeline.memoryManager.currentActiveEngine
            val afterEmbBackRam = currentRamPssMb()

            val swapObj = JSONObject().apply {
                put("type", "fluxo1_mutex_swap_check")
                put("step1_from", beforeSwapEngine.name)
                put("step1_to", afterNliEngine.name)
                put("step1_nli_warmed", nliWarmed)
                put("step1_ms", nliSwapMs)
                put("step1_ram_before_mb", finiteDouble(beforeSwapRam))
                put("step1_ram_after_mb", finiteDouble(afterNliRam))
                put("step2_from", afterNliEngine.name)
                put("step2_to", afterEmbBackEngine.name)
                put("step2_used_dense", reSearch.usedDenseEmbeddings)
                put("step2_ms", embBackMs)
                put("step2_ram_after_mb", finiteDouble(afterEmbBackRam))
            }
            newLines.add(swapObj.toString())

            upsertJsonlByTypes(outFile, setOf("fluxo1_query", "fluxo1_mutex_swap_check"), newLines)

            assertEquals("Devem ter sido executadas 6 consultas no Fluxo 1", 6, queries.size)
            assertTrue("Todas as 6 consultas devem usar E5 INT8 real (usedDenseEmbeddings=true)", denseFlags.all { it })
            assertTrue("F1_06 fora de domínio deve acionar topologicalNegativeProof == true", f106NegativeProof)
            assertTrue("Swap Mutex para NLI deve funcionar", nliWarmed && afterNliEngine == ActiveEngine.NLI_ENCODER)
            assertTrue("Swap Mutex de volta para EMBEDDING_ENCODER deve funcionar", reSearch.usedDenseEmbeddings && afterEmbBackEngine == ActiveEngine.EMBEDDING_ENCODER)
            Log.i(TAG, "COMPLETE_FLUXO1 path=${outFile.absolutePath}")
        } finally {
            pipeline.memoryManager.releaseAll()
        }
    }

    @Test
    fun runBestOfNSurfaceRealizerCheckOnMotoG30(): Unit = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        assertSame("ActiveDomainPack deve apontar para BomSamaritanoDomainPack", BomSamaritanoDomainPack, ActiveDomainPack.current)

        val cases = loadCorpusCases(context)
        val q105 = cases.first { it.caseId == "Q1_05" }
        val question = BomSamaritanoDomainPack.labQuestions
            .filterIsInstance<DiscursiveQuestion>()
            .first { it.id == q105.questionId }
        val rubric = BomSamaritanoDomainPack.getRubricForQuestion(q105.questionId)!!

        val pipeline = VerbumEvaluationPipeline(context)
        val outFile = File(resolveExternalDir(context), RESULTS_FLUXO1_FILE)

        try {
            assertTrue("NLI precisa estar pronto", pipeline.isNliReady)
            assertTrue("LFM2.5-350M .litertlm precisa estar pronto", pipeline.isModelReady)

            val warmStart = System.nanoTime()
            val warmed = pipeline.warmUpNli()
            val warmupMs = (System.nanoTime() - warmStart) / 1_000_000L
            val warmupRamPssMb = currentRamPssMb()
            assertTrue("warmUpNli() deve concluir com sucesso", warmed)

            val activeBefore = pipeline.memoryManager.currentActiveEngine
            val res = pipeline.evaluate(
                prompt = question.prompt,
                studentAnswer = q105.answer,
                concepts = rubric.concepts,
                biblicalReference = rubric.reference,
                enableBestOfNSurface = true
            )
            val activeAfter = pipeline.memoryManager.currentActiveEngine
            val t = res.timings

            val obj = JSONObject().apply {
                put("type", "best_of_n_check")
                put("case_id", q105.caseId)
                put("question_id", q105.questionId)
                put("persona", q105.persona)
                put("answer", q105.answer)
                put("llm_provider", pipeline.gemmaProvider?.providerName ?: "none")
                put("warmup_ms", warmupMs)
                put("warmup_ram_pss_mb", finiteDouble(warmupRamPssMb))
                put("score", finiteDouble(res.score))
                put("is_passed", res.isPassed)
                put("nli_active", res.nliEngineActive)
                put("engine_used", res.engineUsed)
                put("surface_realizer_mode", res.surfaceRealizerMode)
                put("drafts_evaluated", res.bestOfNDraftsCount)
                val risk = res.bestOfNLowestContradiction
                put("lowest_contradiction_risk", if (risk != null) finiteDouble(risk) else JSONObject.NULL)
                put("best_of_n_verified", res.bestOfNVerified)
                put("is_neural_feedback", res.isNeuralFeedback)
                put("stage1_ms", t?.stage1Ms ?: 0L)
                put("stage2_ms", t?.stage2SurfaceMs ?: 0L)
                put("total_ms", t?.totalMs ?: 0L)
                put("onnx_calls", t?.onnxCallCount ?: 0)
                put("ram_pss_mb", finiteDouble(t?.ramPssMb ?: currentRamPssMb().toFloat()))
                put("native_heap_mb", finiteDouble(t?.nativeHeapMb ?: currentNativeHeapMb().toFloat()))
                put("active_engine_before", activeBefore.name)
                put("active_engine_after", activeAfter.name)
                put("formative_feedback", res.formativeFeedback)
            }

            upsertJsonlByTypes(outFile, setOf("best_of_n_check"), listOf(obj.toString()))

            Log.i(
                TAG,
                "BEST_OF_N Q1_05 | score=${res.score} drafts=${res.bestOfNDraftsCount} " +
                    "risk=${res.bestOfNLowestContradiction} verified=${res.bestOfNVerified} " +
                    "neural=${res.isNeuralFeedback} mode='${res.surfaceRealizerMode}' " +
                    "s1=${t?.stage1Ms}ms s2=${t?.stage2SurfaceMs}ms tot=${t?.totalMs}ms " +
                    "pss=${t?.ramPssMb}MB | fb=${res.formativeFeedback}"
            )

            assertTrue("NLI precisa estar ativo na avaliação Best-of-N", res.nliEngineActive)
            assertTrue("Feedback formativo não pode ficar vazio", res.formativeFeedback.isNotBlank())
            assertTrue(
                "OutputGuard/Fallback não pode vazar prompt",
                !res.formativeFeedback.contains("Nota calculada", ignoreCase = true)
            )
            Log.i(TAG, "COMPLETE_BESTOFN path=${outFile.absolutePath}")
        } finally {
            pipeline.memoryManager.releaseAll()
        }
    }
}
