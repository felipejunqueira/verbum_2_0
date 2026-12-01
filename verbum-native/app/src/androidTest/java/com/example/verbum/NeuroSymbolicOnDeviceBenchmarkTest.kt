package com.example.verbum

import android.os.Debug
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.verbum.engine.VerbumEvaluationPipeline
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Bateria real de validação em silício Android (Moto G30 / arm64-v8a / 4 GB RAM).
 * Executa o pipeline Neuro-Simbólico completo (Cross-Encoder NLI FP16 + Grafo SQLite + LiteRT-LM LFM2.5-350M)
 * sobre 5 casos discursivos reais em português com acentuação integral, registrando telemetria honesta.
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

        assertTrue("Cross-Encoder NLI FP16 deve estar detectado no aparelho", pipeline.isNliReady)
        assertTrue("LiteRT-LM (.litertlm) deve estar detectado no aparelho", pipeline.isModelReady)
        assertTrue("Grafo SQLite conhecimento.db deve estar carregado", pipeline.knowledgeGraph.nodeCount >= 70)

        val cases = listOf(
            BenchCase(
                id = "CASE1_APK_BUG_INVERTED_ORDER",
                rubricId = "daniel_2_estatua",
                prompt = "Explique a sucessão dos impérios na estátua de Daniel 2 e o significado da pedra.",
                reference = "Daniel 2:31-45",
                studentAnswer = "Babilônia Grécia médio persa e Roma"
            ),
            BenchCase(
                id = "CASE2_COMPLETE_CANONICAL",
                rubricId = "daniel_2_estatua",
                prompt = "Explique a sucessão dos impérios na estátua de Daniel 2 e o significado da pedra.",
                reference = "Daniel 2:31-45",
                studentAnswer = "A cabeça de ouro representa Babilônia, o peito de prata é a Medo-Pérsia, " +
                    "o ventre de bronze é a Grécia, as pernas de ferro são Roma, os pés de ferro e barro " +
                    "representam reinos divididos e a pedra representa o reino eterno de Deus."
            ),
            BenchCase(
                id = "CASE3_NATURAL_PARAPHRASE",
                rubricId = "daniel_2_estatua",
                prompt = "Explique a sucessão dos impérios na estátua de Daniel 2 e o significado da pedra.",
                reference = "Daniel 2:31-45",
                studentAnswer = "O metal dourado no topo era o império babilônico; depois vieram os persas, " +
                    "os gregos e o império romano, e por fim a rocha enviada sem mãos humanas traz o governo eterno de Deus."
            ),
            BenchCase(
                id = "CASE4_EXPLICIT_CONTRADICTION",
                rubricId = "daniel_2_estatua",
                prompt = "Explique a sucessão dos impérios na estátua de Daniel 2 e o significado da pedra.",
                reference = "Daniel 2:31-45",
                studentAnswer = "A cabeça de ouro era Roma e a pedra representa um império humano passageiro."
            ),
            BenchCase(
                id = "CASE5_NON_ANSWER",
                rubricId = "daniel_2_estatua",
                prompt = "Explique a sucessão dos impérios na estátua de Daniel 2 e o significado da pedra.",
                reference = "Daniel 2:31-45",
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
        val r1 = results["CASE1_APK_BUG_INVERTED_ORDER"]!!
        assertFalse("Inversão cronológica não pode aprovar", r1.isPassed)
        assertTrue("Deve detectar violação cronológica", r1.orderViolations.isNotEmpty())
        assertTrue("Não deve marcar Pedra (omitida) como contradição", r1.detectedNegations.none { it.contains("Pedra") })

        val r2 = results["CASE2_COMPLETE_CANONICAL"]!!
        assertTrue("Resposta completa canônica deve aprovar com >= 7.5 (atual=${r2.score})", r2.score >= 7.5f && r2.isPassed)

        val r3 = results["CASE3_NATURAL_PARAPHRASE"]!!
        assertTrue("Paráfrase natural deve atingir >= 5.0 (atual=${r3.score})", r3.score >= 5.0f)

        val r4 = results["CASE4_EXPLICIT_CONTRADICTION"]!!
        assertFalse("Contradição explícita deve reprovar", r4.isPassed)
        assertEquals(0.0f, r4.score, 0.01f)

        val r5 = results["CASE5_NON_ANSWER"]!!
        assertFalse("Não-resposta deve reprovar", r5.isPassed)
        assertEquals(0.0f, r5.score, 0.01f)
    }
}
