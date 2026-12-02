package com.example.verbum

import android.os.Debug
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.verbum.domain.SemeadorDomainPack
import com.example.verbum.engine.VerbumEvaluationPipeline
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Bateria real de validação em silício Android (Moto G30 / arm64-v8a / 4 GB RAM).
 * Executa o pipeline Neuro-Simbólico completo (Cross-Encoder NLI + Grafo SQLite 9 nós/9 arestas + LiteRT-LM)
 * sobre 5 casos discursivos reais do Domain Pack Parábola do Semeador em português.
 */
@RunWith(AndroidJUnit4::class)
class NeuroSymbolicOnDeviceBenchmarkTest {

    companion object {
        private const val TAG = "VerbumDeviceBench"
    }

    private data class BenchCase(
        val id: String,
        val rubricId: String,
        val prompt: String,
        val reference: String,
        val studentAnswer: String
    )

    @Test
    fun runFiveRealPortugueseDiscursiveCasesOnDevice() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val pipeline = VerbumEvaluationPipeline(context)

        Log.i(
            TAG,
            "DEVICE_INIT nliReady=${pipeline.isNliReady} llmReady=${pipeline.isModelReady} " +
                "nodes=${pipeline.knowledgeGraph.nodeCount} edges=${pipeline.knowledgeGraph.edgeCount} " +
                "policyN=${pipeline.executionPolicy.nCandidates} reloadNli=${pipeline.executionPolicy.enableSecondNliReload}"
        )

        assertTrue("Cross-Encoder NLI FP16/INT8 deve estar detectado no aparelho", pipeline.isNliReady)
        assertTrue("LiteRT-LM (.litertlm) deve estar detectado no aparelho", pipeline.isModelReady)
        assertEquals("Grafo SQLite conhecimento.db do Semeador deve ter exatamente 9 nós", 9, pipeline.knowledgeGraph.nodeCount)
        assertEquals("Grafo SQLite conhecimento.db do Semeador deve ter exatamente 9 arestas", 9, pipeline.knowledgeGraph.edgeCount)

        val semeadorPrompt = SemeadorDomainPack.SEMEADOR_LAB_QUESTION.prompt
        val cases = listOf(
            BenchCase(
                id = "CASE1_COMPLETE_CANONICAL",
                rubricId = SemeadorDomainPack.RUBRIC_ID,
                prompt = semeadorPrompt,
                reference = "Mateus 13:3-23",
                studentAnswer = SemeadorDomainPack.SEMEADOR_LAB_QUESTION.sampleAnswer
            ),
            BenchCase(
                id = "CASE2_NATURAL_PARAPHRASE",
                rubricId = SemeadorDomainPack.RUBRIC_ID,
                prompt = semeadorPrompt,
                reference = "Mateus 13:3-23",
                studentAnswer = "Alguns escutam a mensagem sem assimilar, e o inimigo logo arranca o ensinamento de seus corações. " +
                    "Outros acolhem o recado com entusiasmo raso, sem firmeza interior, e abandonam tudo quando surgem perseguições e crises. " +
                    "Há quem deixe a ansiedade cotidiana e a ambição material abafarem o crescimento espiritual até ficar estéril. " +
                    "Por fim, os receptivos que entendem de verdade permanecem firmes e geram uma colheita abundante."
            ),
            BenchCase(
                id = "CASE3_WHATSAPP_MOBILE",
                rubricId = SemeadorDomainPack.RUBRIC_ID,
                prompt = semeadorPrompt,
                reference = "Mateus 13:3-23",
                studentAnswer = "na beira do caminho os passaros leva a palavra pq a pessoa n entendeu nada " +
                    "nas pedra seca no sol pq n tem raiz qdo vem tribulacao " +
                    "nos espinho as preocupacao e o dinheiro sufoca tudo e na terra boa quem ouve e entende da mt fruto"
            ),
            BenchCase(
                id = "CASE4_EXPLICIT_CONTRADICTION",
                rubricId = SemeadorDomainPack.RUBRIC_ID,
                prompt = semeadorPrompt,
                reference = "Mateus 13:3-23",
                studentAnswer = "Na beira do caminho, a semente cria raiz profunda e produz muito fruto. " +
                    "No solo pedregoso, as aves protegem a planta do sol para ela nunca secar. " +
                    "Nos espinhos, as riquezas alimentam a Palavra. Na boa terra, o maligno sufoca a semente."
            ),
            BenchCase(
                id = "CASE5_NON_ANSWER",
                rubricId = SemeadorDomainPack.RUBRIC_ID,
                prompt = semeadorPrompt,
                reference = "Mateus 13:3-23",
                studentAnswer = "Não sei"
            )
        )

        val results = LinkedHashMap<String, com.example.verbum.model.EvaluationResult>()

        for (c in cases) {
            val result = pipeline.evaluateByRubricId(
                rubricId = c.rubricId,
                prompt = c.prompt,
                studentAnswer = c.studentAnswer,
                biblicalReference = c.reference
            )
            results[c.id] = result
            val nativeMb = Debug.getNativeHeapAllocatedSize() / (1024L * 1024L)
            val javaMb = (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / (1024L * 1024L)
            val t = result.timings
            val probsSummary = result.propositionEvaluations.joinToString(" | ") { pe ->
                val p = pe.probabilities
                if (p != null) {
                    "${pe.proposition.id}=${pe.verdict.name}(E=%.2f,N=%.2f,C=%.2f)".format(p.entailment, p.neutral, p.contradiction)
                } else {
                    "${pe.proposition.id}=${pe.verdict.name}"
                }
            }
            Log.i(
                TAG,
                "RESULT ${c.id} | score=${result.score}/10 passed=${result.isPassed} " +
                    "nli=${result.nliEngineActive} llm=${result.isNeuralFeedback} engine='${result.engineUsed}' " +
                    "tokMs=${t?.tokenizerLoadMs} sessMs=${t?.nliSessionLoadMs} s1Ms=${t?.stage1Ms} s2Ms=${t?.stage2SurfaceMs} totMs=${t?.totalMs} " +
                    "nativeHeapMB=$nativeMb javaHeapMB=$javaMb | orderErrs=${result.orderViolations.size} | $probsSummary"
            )
            Log.i(TAG, "FEEDBACK ${c.id} => ${result.formativeFeedback}")
        }

        // Invariantes pedagógicas reais
        val r1 = results["CASE1_COMPLETE_CANONICAL"]!!
        assertTrue("Resposta completa canônica deve aprovar com >= 7.5 (atual=${r1.score})", r1.score >= 7.5f && r1.isPassed)
        assertTrue("Resposta canônica deve acionar arestas do Semeador", r1.subgraphEdges.isNotEmpty())

        val r5 = results["CASE5_NON_ANSWER"]!!
        assertFalse("Não-resposta deve reprovar", r5.isPassed)
        assertEquals(0.0f, r5.score, 0.01f)

        // Baseline empírico documentado (asag_stress_report_motog30.md §9.2) sem overfitting de rubrica:
        // paráfrase zero-overlap sem termos da metáfora atinge >= 2.5 e supera a não-resposta (0.0).
        val r2 = results["CASE2_NATURAL_PARAPHRASE"]!!
        assertTrue(
            "Paráfrase natural zero-overlap deve atingir >= 2.5 e superar não-resposta (atual=${r2.score})",
            r2.score >= 2.5f && r2.score > r5.score
        )

        val r3 = results["CASE3_WHATSAPP_MOBILE"]!!
        assertTrue("Português de WhatsApp deve atingir >= 5.0 (atual=${r3.score})", r3.score >= 5.0f)

        val r4 = results["CASE4_EXPLICIT_CONTRADICTION"]!!
        assertFalse("Contradição explícita deve reprovar", r4.isPassed)
        assertTrue("Contradição explícita deve cair abaixo de 4.0 (atual=${r4.score})", r4.score <= 4.0f)
    }
}
