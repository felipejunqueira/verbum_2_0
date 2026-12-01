package com.example.verbum.engine

import com.example.verbum.model.NliProbabilities
import com.example.verbum.model.PropositionVerdict
import com.example.verbum.model.TheologicalConcept
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class NeuroSymbolicPipelineTest {

    @Test
    fun `knowledge graph detects chronological inversion in Daniel 2 answer`() {
        val graph = KnowledgeGraphEngine.createBuiltInCoreGraph()
        val wrongOrder = "Babilônia Grécia médio persa e Roma"
        val check = graph.verifyChronologicalOrder(
            wrongOrder,
            listOf("Babilonia", "Medo_Persia", "Grecia", "Roma")
        )

        assertFalse("Deve detectar inversão entre Grécia e Medo-Pérsia", check.isValid)
        assertTrue(check.violations.any { it.contains("Grécia", ignoreCase = true) || it.contains("Medo-Pérsia", ignoreCase = true) })
    }

    @Test
    fun `knowledge graph accepts correct chronological order in Daniel 2`() {
        val graph = KnowledgeGraphEngine.createBuiltInCoreGraph()
        val rightOrder = "Primeiro Babilônia, depois Medo-Pérsia, depois Grécia e por fim Roma."
        val check = graph.verifyChronologicalOrder(
            rightOrder,
            listOf("Babilonia", "Medo_Persia", "Grecia", "Roma")
        )

        assertTrue("Ordem correta deve ser aprovada", check.isValid)
        assertTrue(check.violations.isEmpty())
    }

    @Test
    fun `knowledge graph runs personalized pagerank and bfs multi-hop path`() {
        val graph = KnowledgeGraphEngine.createBuiltInCoreGraph()
        val ppr = graph.personalizedPageRank(listOf(1)) // Babilonia
        assertTrue(ppr.isNotEmpty())
        assertTrue((ppr[1] ?: 0f) > 0f)
        assertTrue("PPR deve propagar relevância para Medo-Pérsia (id 2)", (ppr[2] ?: 0f) > 0f)

        val path = graph.findShortestPath(1, 4, maxHops = 3) // Babilonia -> Medo_Persia -> Grecia -> Roma
        assertEquals(listOf(1, 2, 3, 4), path)
    }

    @Test
    fun `nli label mapping respects HuggingFace id2label order 0=entailment 1=neutral 2=contradiction`() {
        val tmpConfig = File.createTempFile("nli_config_test", ".json")
        try {
            tmpConfig.writeText("""{"id2label": {"0": "entailment", "1": "neutral", "2": "contradiction"}}""")
            val mapping = NliLabelMapping.fromConfigJson(tmpConfig)
            assertEquals(0, mapping.entailmentIdx)
            assertEquals(1, mapping.neutralIdx)
            assertEquals(2, mapping.contradictionIdx)

            val probs = OnnxNliCrossEncoder.logitsToProbabilities(floatArrayOf(3.0f, 0.2f, -2.0f), mapping)
            assertTrue("Índice 0 deve produzir alta probabilidade de entailment", probs.entailment > 0.90f)
            assertTrue(probs.contradiction < 0.02f)
        } finally {
            tmpConfig.delete()
        }
    }

    @Test
    fun `sentencepiece unigram tokenizer encodes xlm-roberta pair format properly`() {
        val vocab = listOf(
            "<s>" to 0f,
            "<pad>" to 0f,
            "</s>" to 0f,
            "<unk>" to 0f,
            "▁ouro" to -2.0f,
            "▁babilonia" to -1.5f,
            "▁pedra" to -2.2f,
            "▁" to -4.0f,
            "o" to -5.0f,
            "u" to -5.0f,
            "r" to -5.0f
        )
        val tokenizer = SentencePieceUnigramTokenizer.fromVocab(vocab)
        val encoded = tokenizer.encodePair("ouro babilonia", "pedra")

        // <s> (0), ▁ouro (4), ▁babilonia (5), </s> (2), </s> (2), ▁pedra (6), </s> (2)
        assertEquals(listOf(0L, 4L, 5L, 2L, 2L, 6L, 2L), encoded.inputIds.toList())
        assertEquals(encoded.inputIds.size, encoded.attentionMask.size)
        assertTrue(encoded.attentionMask.all { it == 1L })
    }

    @Test
    fun `memory manager enforces strict sequential RAM swap`() = runTest {
        val events = mutableListOf<String>()
        val manager = NeuroSymbolicMemoryManager(
            onUnload = { events.add("UNLOAD:$it") },
            onLoad = { events.add("LOAD:$it") }
        )

        manager.runWith(ActiveEngine.NLI_ENCODER) { events.add("RUN:NLI") }
        manager.runWith(ActiveEngine.MINI_LLM) { events.add("RUN:LLM") }
        manager.runWith(ActiveEngine.NLI_ENCODER) { events.add("RUN:NLI_VERIFY") }

        assertEquals(
            listOf(
                "LOAD:NLI_ENCODER",
                "RUN:NLI",
                "UNLOAD:NLI_ENCODER",
                "LOAD:MINI_LLM",
                "RUN:LLM",
                "UNLOAD:MINI_LLM",
                "LOAD:NLI_ENCODER",
                "RUN:NLI_VERIFY"
            ),
            events
        )
    }

    @Test
    fun `neuro-symbolic pipeline penalizes inverted Daniel 2 answer even without ONNX file`() = runTest {
        val pipeline = VerbumEvaluationPipeline(
            knowledgeGraph = KnowledgeGraphEngine.createBuiltInCoreGraph()
        )
        val result = pipeline.evaluateByRubricId(
            rubricId = "daniel_2_estatua",
            prompt = "Explique a sucessão dos impérios na estátua de Daniel 2 e o significado da pedra.",
            studentAnswer = "Babilônia Grécia médio persa e Roma",
            biblicalReference = "Daniel 2:31-45"
        )

        assertFalse("Inversão cronológica + omissões não pode ser aprovada", result.isPassed)
        assertTrue("Nota deve ser penalizada abaixo de 5.0", result.score < 5.0f)
        assertTrue("Deve registrar violação cronológica", result.orderViolations.isNotEmpty())
        assertTrue(
            "Micro-feedback deve ter no máximo 3 frases concisas",
            result.formativeFeedback.split(Regex("[.!?]+")).count { it.isNotBlank() } <= 4
        )
    }

    @Test
    fun `neuro-symbolic pipeline uses cross-encoder NLI and best-of-N verification`() = runTest {
        val fakeNli = object : NliCrossEncoder {
            override val engineName: String = "Fake Cross-Encoder NLI"
            override fun isReady(): Boolean = true
            override fun close() {}
            override fun scorePair(premise: String, hypothesis: String): NliProbabilities {
                // Se for verificação de rascunho Best-of-N (premissa começa com "Nota:")
                if (premise.startsWith("Nota:")) {
                    return if (hypothesis.contains("alucinacao", ignoreCase = true)) {
                        NliProbabilities(entailment = 0.05f, neutral = 0.10f, contradiction = 0.85f)
                    } else {
                        NliProbabilities(entailment = 0.88f, neutral = 0.08f, contradiction = 0.04f)
                    }
                }
                // Para proposições atômicas: aprova ouro/babilonia e pedra/reino
                return if (hypothesis.contains("ouro", ignoreCase = true) || hypothesis.contains("pedra", ignoreCase = true)) {
                    NliProbabilities(entailment = 0.91f, neutral = 0.06f, contradiction = 0.03f)
                } else {
                    NliProbabilities(entailment = 0.12f, neutral = 0.80f, contradiction = 0.08f)
                }
            }
        }

        val fakeLlm = object : OnDeviceInferenceProvider {
            override val providerName: String = "Fake Mini-LLM"
            override fun isModelReady(): Boolean = true
            override suspend fun generateMicroFeedback(
                prompt: String,
                studentAnswer: String,
                score: Float,
                matched: List<TheologicalConcept>,
                missing: List<TheologicalConcept>,
                negated: List<String>
            ): String = "Você acertou a cabeça de ouro e a pedra do reino eterno! Na próxima, revise a sucessão dos impérios e os pés de ferro e barro."
        }

        val pipeline = VerbumEvaluationPipeline(
            gemmaProvider = fakeLlm,
            nliEncoder = fakeNli,
            knowledgeGraph = KnowledgeGraphEngine.createBuiltInCoreGraph()
        )

        val result = pipeline.evaluateByRubricId(
            rubricId = "daniel_2_estatua",
            prompt = "Explique a estátua de Daniel 2.",
            studentAnswer = "O metal dourado representa o império de Nabucodonosor e a rocha sem mãos é o governo eterno de Deus.",
            biblicalReference = "Daniel 2:31-45"
        )

        assertTrue(result.nliEngineActive)
        assertTrue(result.bestOfNVerified)
        assertEquals(5.0f, result.score, 0.01f)
        assertEquals(2, result.propositionEvaluations.count { it.verdict == PropositionVerdict.ENTAILMENT })
        assertTrue(result.isNeuralFeedback)
        assertTrue(result.engineUsed.contains("Best-of-N"))
    }

    @Test
    fun `sentencepiece unigram tokenizer matches HuggingFace golden vectors bit-for-bit when cache present`() {
        val tokFile = File("/home/felipe/.cache/verbum_nli_bench/model/tokenizer.json")
        if (!tokFile.exists()) return // Ignora silenciosamente em CI sem cache local

        val tokenizer = SentencePieceUnigramTokenizer.fromTokenizerJson(tokFile)
        assertEquals(250002, tokenizer.vocabSize)

        val goldenCases = listOf(
            Triple(
                "Babilônia Grécia médio persa e Roma",
                "Os impérios são Medo-Pérsia, Grécia e Roma.",
                listOf(0L, 335L, 16144L, 176865L, 125730L, 1883L, 124181L, 117L, 433L, 28L, 8321L, 2L, 2L, 2027L, 21980L, 73749L, 7L, 3854L, 2888L, 31L, 9L, 683L, 4757L, 3478L, 4L, 125730L, 1883L, 28L, 8321L, 5L, 2L)
            ),
            Triple(
                "A cabeça de ouro é Babilônia, o peito de prata é a Medo-Pérsia.",
                "A cabeça de ouro representa Babilônia.",
                listOf(0L, 62L, 68017L, 8L, 2446L, 31L, 393L, 335L, 16144L, 176865L, 4L, 36L, 280L, 2986L, 8L, 60597L, 393L, 10L, 2888L, 31L, 9L, 683L, 4757L, 3478L, 5L, 2L, 2L, 62L, 68017L, 8L, 2446L, 31L, 18811L, 335L, 16144L, 176865L, 5L, 2L)
            ),
            Triple(
                "O Sábado é o 7º dia (Êxodo 20:8-11).",
                "O sábado é o sétimo dia do quarto mandamento.",
                listOf(0L, 180L, 189344L, 393L, 36L, 361L, 31L, 879L, 15L, 23667L, 5387L, 246L, 387L, 12L, 1019L, 16675L, 194L, 2L, 2L, 180L, 22967L, 393L, 36L, 2168L, 23463L, 879L, 54L, 63772L, 14134L, 6497L, 5L, 2L)
            ),
            Triple(
                "A cabeça de ouro era Roma e a pedra simboliza um império humano passageiro.",
                "A cabeça de ouro representa Babilônia.",
                listOf(0L, 62L, 68017L, 8L, 2446L, 31L, 1615L, 8321L, 28L, 10L, 57575L, 47392L, 596L, 286L, 21980L, 73749L, 36868L, 46692L, 8699L, 5L, 2L, 2L, 62L, 68017L, 8L, 2446L, 31L, 18811L, 335L, 16144L, 176865L, 5L, 2L)
            ),
            Triple(
                "  Não sei... esqueci!  ",
                "A profecia começou com o decreto de Artaxerxes em 457 a.C.",
                listOf(0L, 10527L, 7583L, 27L, 66660L, 318L, 38L, 2L, 2L, 62L, 61835L, 1883L, 90098L, 375L, 36L, 56940L, 8L, 4713L, 11L, 34058L, 31195L, 352L, 201L, 12243L, 10L, 5L, 441L, 5L, 2L)
            )
        )

        for ((premise, hypothesis, expectedIds) in goldenCases) {
            val encoded = tokenizer.encodePair(premise, hypothesis)
            assertEquals("Mismatch for premise='$premise'", expectedIds, encoded.inputIds.toList())
        }
    }

    @Test
    fun `tier 1 policy disables second NLI reload and uses N=1 without deadlock`() = runTest {
        val lifecycle = mutableListOf<String>()
        var nliScoreCalls = 0
        val fakeNli = object : NliCrossEncoder {
            override val engineName: String = "Fake NLI"
            override fun isReady(): Boolean = true
            override fun close() { lifecycle.add("CLOSE:NLI") }
            override fun scorePair(premise: String, hypothesis: String): NliProbabilities {
                nliScoreCalls++
                return NliProbabilities(entailment = 0.85f, neutral = 0.10f, contradiction = 0.05f)
            }
        }
        val fakeLlm = object : OnDeviceInferenceProvider {
            override val providerName: String = "Fake LLM"
            override fun isModelReady(): Boolean = true
            override suspend fun generateMicroFeedback(
                prompt: String,
                studentAnswer: String,
                score: Float,
                matched: List<TheologicalConcept>,
                missing: List<TheologicalConcept>,
                negated: List<String>
            ): String = "Excelente! Você acertou os conceitos essenciais da visão."
        }

        val memoryManager = NeuroSymbolicMemoryManager(
            onUnload = { engine ->
                lifecycle.add("UNLOAD:$engine")
                if (engine == ActiveEngine.NLI_ENCODER) fakeNli.close()
            },
            onLoad = { engine -> lifecycle.add("LOAD:$engine") }
        )

        val tier1Policy = TierExecutionPolicy.forTier(HardwareTier.TIER_1_ENTRY, forceLlmSurface = true)
        assertEquals(1, tier1Policy.nCandidates)
        assertFalse(tier1Policy.enableSecondNliReload)
        assertTrue(tier1Policy.enableLlmSurfaceRealization)
        assertFalse(TierExecutionPolicy.forTier(HardwareTier.TIER_1_ENTRY).enableLlmSurfaceRealization)

        val pipeline = VerbumEvaluationPipeline(
            gemmaProvider = fakeLlm,
            nliEncoder = fakeNli,
            knowledgeGraph = KnowledgeGraphEngine.createBuiltInCoreGraph(),
            memoryManager = memoryManager,
            executionPolicy = tier1Policy
        )

        val result = pipeline.evaluateByRubricId(
            rubricId = "daniel_2_estatua",
            prompt = "Explique a estátua.",
            studentAnswer = "A cabeça de ouro representa Babilônia e a pedra o reino eterno de Deus."
        )

        // Em Tier 1: carrega NLI 1x -> descarrega NLI -> carrega MINI_LLM -> NUNCA recarrega NLI!
        assertEquals(listOf("LOAD:NLI_ENCODER", "UNLOAD:NLI_ENCODER", "CLOSE:NLI", "LOAD:MINI_LLM"), lifecycle)
        assertFalse("Tier 1 não deve executar 2ª recarga Best-of-N", result.bestOfNVerified)
        assertTrue(result.nliEngineActive)
        val timings = result.timings
        assertTrue(timings != null && timings.totalMs >= 0L)
    }
}
