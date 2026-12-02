package com.example.verbum

import android.database.sqlite.SQLiteDatabase
import android.os.Debug
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.verbum.domain.ActiveDomainPack
import com.example.verbum.domain.SemeadorDomainPack
import com.example.verbum.engine.TheologicalRubrics
import com.example.verbum.engine.VerbumEvaluationPipeline
import com.example.verbum.model.EvaluationResult
import com.example.verbum.model.PropositionVerdict
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.Locale
import kotlin.math.abs

/**
 * Entrega 4 — Testes Metamórficos Reais no Silício do Moto G30 (SEM MOCKS):
 * 100% isolado no Domain Pack Parábola do Semeador (Mateus 13:3-23 • 9 nós • 9 arestas • 1 passagem)
 * diretamente no mDeBERTa-v3 Selective INT8 + Short-Circuit + 4 threads + Grafo SQLite.
 */
@RunWith(AndroidJUnit4::class)
class SemeadorMetamorphicOnDeviceTest {

    companion object {
        private const val TAG = "VerbumSemeadorMeta"
        private const val REPORT_FILE = "semeador_metamorphic_motog30.jsonl"
    }

    private data class MetaCase(
        val id: String,
        val group: String,
        val rubricId: String,
        val prompt: String,
        val reference: String,
        val answer: String
    )

    private fun jsonEscape(value: String): String = buildString(value.length + 8) {
        for (ch in value) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(ch)
            }
        }
    }

    private fun pssMb(): Double {
        val mi = Debug.MemoryInfo()
        Debug.getMemoryInfo(mi)
        return mi.totalPss / 1024.0
    }

    private fun nativeHeapMb(): Double = Debug.getNativeHeapAllocatedSize() / (1024.0 * 1024.0)

    @Test
    fun runSemeadorMetamorphicSuiteOnMotoG30(): Unit = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        assertSame("ActiveDomainPack deve estar isolado no SemeadorDomainPack", SemeadorDomainPack, ActiveDomainPack.current)

        val pipeline = VerbumEvaluationPipeline(context)

        assertTrue("Cross-Encoder NLI deve estar pronto no Moto G30", pipeline.isNliReady)
        assertEquals("KnowledgeGraphEngine deve carregar exatamente 9 nós do Semeador", 9, pipeline.knowledgeGraph.nodeCount)
        assertEquals("KnowledgeGraphEngine deve carregar exatamente 9 arestas do Semeador", 9, pipeline.knowledgeGraph.edgeCount)

        // Valida diretamente o SQLite sincronizado em filesDir/db/conhecimento.db (9 nós • 9 arestas • 1 passagem)
        val syncedDbFile = File(File(context.filesDir, "db"), ActiveDomainPack.current.databaseAssetName)
        assertTrue("Banco SQLite sincronizado deve existir em ${syncedDbFile.absolutePath}", syncedDbFile.exists())
        SQLiteDatabase.openDatabase(syncedDbFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY).use { db ->
            val passageCount = db.rawQuery("SELECT COUNT(*) FROM passagens", null).use { c ->
                c.moveToFirst(); c.getInt(0)
            }
            val nodeCount = db.rawQuery("SELECT COUNT(*) FROM grafo_nos", null).use { c ->
                c.moveToFirst(); c.getInt(0)
            }
            val edgeCount = db.rawQuery("SELECT COUNT(*) FROM grafo_arestas", null).use { c ->
                c.moveToFirst(); c.getInt(0)
            }
            assertEquals("conhecimento.db deve ter exatamente 1 passagem (Mateus 13:3-23)", 1, passageCount)
            assertEquals("conhecimento.db deve ter exatamente 9 nós", 9, nodeCount)
            assertEquals("conhecimento.db deve ter exatamente 9 arestas", 9, edgeCount)

            val passageRefs = mutableListOf<String>()
            db.rawQuery("SELECT referencia FROM passagens", null).use { c ->
                while (c.moveToNext()) passageRefs.add(c.getString(0))
            }
            assertEquals(listOf("Mateus 13:3-23"), passageRefs)

            val dbNodeNames = mutableSetOf<String>()
            db.rawQuery("SELECT nome FROM grafo_nos", null).use { c ->
                while (c.moveToNext()) dbNodeNames.add(c.getString(0))
            }
            assertEquals(
                setOf(
                    "Semente", "Beira_do_Caminho", "Aves", "Solo_Pedregoso",
                    "Raiz", "Sol", "Espinhos", "Boa_Terra", "Fruto"
                ),
                dbNodeNames
            )

            val dbRelations = mutableSetOf<String>()
            db.rawQuery("SELECT DISTINCT relacao FROM grafo_arestas", null).use { c ->
                while (c.moveToNext()) dbRelations.add(c.getString(0))
            }
            assertFalse("Não pode haver aresta SUCEDIDO_POR no grafo do Semeador", "SUCEDIDO_POR" in dbRelations)
        }

        val ftsPassages = pipeline.knowledgeGraph.searchPassagesFts("semeador semente", limit = 10)
        assertEquals(1, ftsPassages.size)
        assertEquals("Mateus 13:3-23", ftsPassages.single().reference)
        assertTrue(
            "Âncoras de Daniel/Apocalipse devem ser nulas no grafo isolado do Semeador",
            pipeline.knowledgeGraph.findAnchorNodes("Efeso Esmirna Babilonia Medo Persia Grecia Roma Sabado Diluvio").isEmpty()
        )

        // Pre-warm explícito para medir tempo de cold load separado do warm
        val warmStart = System.nanoTime()
        val warmed = pipeline.warmUpNli()
        val warmMs = (System.nanoTime() - warmStart) / 1_000_000L
        Log.i(TAG, "PREWARM warmed=$warmed warmMs=$warmMs pssMb=${String.format(Locale.US, "%.1f", pssMb())}")
        assertTrue("Pre-warm do mDeBERTa-v3 deve concluir com sucesso", warmed)

        val semeadorPrompt = SemeadorDomainPack.SEMEADOR_LAB_QUESTION.prompt

        val p1 = "Na beira do caminho, as aves (o maligno) roubam a semente (a Palavra) de quem não entende."
        val p2 = "No solo pedregoso, a planta não tem raiz e seca com o sol, representando quem desiste na tribulação."
        val p3 = "Nos espinhos, as preocupações da vida e o engano das riquezas sufocam a Palavra e impedem o fruto."
        val p4 = "Na boa terra, quem ouve e compreende a Palavra persevera e produz muito fruto."

        val cases = listOf(
            // 1. Escada de Monotonicidade (0 -> 1 -> 2 -> 3 -> 4 solos)
            MetaCase("M0_ZERO_SOLOS", "MONOTONICIDADE", SemeadorDomainPack.RUBRIC_ID, semeadorPrompt, "Mateus 13:3-23",
                "Gosto muito de ler histórias bíblicas de manhã para refletir sobre a paz."),
            MetaCase("M1_UM_SOLO", "MONOTONICIDADE", SemeadorDomainPack.RUBRIC_ID, semeadorPrompt, "Mateus 13:3-23",
                p1),
            MetaCase("M2_DOIS_SOLOS", "MONOTONICIDADE", SemeadorDomainPack.RUBRIC_ID, semeadorPrompt, "Mateus 13:3-23",
                "$p1 $p2"),
            MetaCase("M3_TRES_SOLOS", "MONOTONICIDADE", SemeadorDomainPack.RUBRIC_ID, semeadorPrompt, "Mateus 13:3-23",
                "$p1 $p2 $p3"),
            MetaCase("M4_QUATRO_SOLOS_CANONICA", "MONOTONICIDADE", SemeadorDomainPack.RUBRIC_ID, semeadorPrompt, "Mateus 13:3-23",
                "$p1 $p2 $p3 $p4"),

            // 2. Invariância de Ordem (P4 -> P3 -> P2 -> P1)
            MetaCase("ORDEM_INVERTIDA_P4_P1", "INVARIANCIA_ORDEM", SemeadorDomainPack.RUBRIC_ID, semeadorPrompt, "Mateus 13:3-23",
                "$p4 $p3 $p2 $p1"),

            // 3. Armadilha de Troca de Papéis (Role-Swap: mesmas palavras, relações trocadas)
            MetaCase("ROLE_SWAP_TRAP", "TROCA_PAPEIS", SemeadorDomainPack.RUBRIC_ID, semeadorPrompt, "Mateus 13:3-23",
                "Na beira do caminho, a semente persevera com raiz profunda e produz muito fruto. " +
                    "No solo pedregoso, as aves protegem a planta do sol para ela nunca secar. " +
                    "Nos espinhos, as preocupações e as riquezas alimentam a Palavra e aumentam a colheita. " +
                    "Na boa terra, o maligno rouba e sufoca a semente antes de brotar."),

            // 4. Negação Mínima Cirúrgica (apenas P4 negada; P1..P3 corretas)
            MetaCase("NEGACAO_MINIMA_P4", "NEGACAO_CIRURGICA", SemeadorDomainPack.RUBRIC_ID, semeadorPrompt, "Mateus 13:3-23",
                "$p1 $p2 $p3 Porém, na boa terra quem ouve a Palavra não persevera e não produz fruto nenhum."),

            // 5. Paráfrase Zero-Overlap (sem usar "semente", "aves", "sol" ou "espinhos") + Lero-lero
            MetaCase("PARAFRASE_ZERO_OVERLAP", "PARAFRASE_E_LERO", SemeadorDomainPack.RUBRIC_ID, semeadorPrompt, "Mateus 13:3-23",
                "Alguns escutam a mensagem sem assimilar, e o inimigo logo arranca o ensinamento de seus corações. " +
                    "Outros acolhem o recado com entusiasmo raso, sem firmeza interior, e abandonam tudo quando surgem perseguições e crises. " +
                    "Há quem deixe a ansiedade cotidiana e a ambição material abafarem o crescimento espiritual até ficar estéril. " +
                    "Por fim, os receptivos que entendem de verdade permanecem firmes e geram uma colheita abundante."),
            MetaCase("LERO_LERO_SEMEADOR", "PARAFRASE_E_LERO", SemeadorDomainPack.RUBRIC_ID, semeadorPrompt, "Mateus 13:3-23",
                "A Bíblia é um livro maravilhoso cheio de amor, fé e esperança que fortalece nossa caminhada diária com Deus.")
        )

        val outFile = File(context.getExternalFilesDir(null) ?: context.filesDir, REPORT_FILE)
        val jsonLines = mutableListOf<String>()
        val resultsById = LinkedHashMap<String, EvaluationResult>()

        for (c in cases) {
            val res = pipeline.evaluate(
                prompt = c.prompt,
                studentAnswer = c.answer,
                concepts = TheologicalRubrics.getRubric(c.rubricId),
                biblicalReference = c.reference
            )
            resultsById[c.id] = res

            val t = res.timings
            val totalMs = t?.totalMs ?: 0L
            val calls = t?.onnxCallCount ?: 0
            val pss = t?.ramPssMb?.toDouble()?.takeIf { it > 0.0 } ?: pssMb()
            val nativeMb = t?.nativeHeapMb?.toDouble()?.takeIf { it > 0.0 } ?: nativeHeapMb()

            val propsJson = res.propositionEvaluations.joinToString(",") { pe ->
                val p = pe.probabilities
                "{\"id\":\"${jsonEscape(pe.proposition.id)}\",\"verdict\":\"${pe.verdict.name}\"," +
                    "\"E\":${p?.entailment ?: 0f},\"N\":${p?.neutral ?: 0f},\"C\":${p?.contradiction ?: 0f}," +
                    "\"delta\":${pe.scoreDelta}}"
            }
            val edgesJson = res.subgraphEdges.joinToString(",") { "\"${jsonEscape(it)}\"" }
            val orderJson = res.orderViolations.joinToString(",") { "\"${jsonEscape(it)}\"" }

            val line = "{" +
                "\"id\":\"${c.id}\"," +
                "\"group\":\"${c.group}\"," +
                "\"rubricId\":\"${c.rubricId}\"," +
                "\"score\":${res.score}," +
                "\"isPassed\":${res.isPassed}," +
                "\"engine\":\"${jsonEscape(res.engineUsed)}\"," +
                "\"totalMs\":$totalMs," +
                "\"onnxCalls\":$calls," +
                "\"ramPssMb\":${String.format(Locale.US, "%.1f", pss)}," +
                "\"nativeHeapMb\":${String.format(Locale.US, "%.1f", nativeMb)}," +
                "\"propositions\":[$propsJson]," +
                "\"subgraphEdges\":[$edgesJson]," +
                "\"orderViolations\":[$orderJson]," +
                "\"chronologicalDiagnostic\":\"${jsonEscape(res.chronologicalDiagnostic.orEmpty())}\"," +
                "\"feedback\":\"${jsonEscape(res.formativeFeedback)}\"" +
                "}"
            jsonLines.add(line)

            val propSummary = res.propositionEvaluations.joinToString(" | ") { pe ->
                val e = pe.probabilities?.entailment ?: 0f
                val cc = pe.probabilities?.contradiction ?: 0f
                "${pe.proposition.id.take(10)}=${pe.verdict.name.take(3)}(E=${String.format(Locale.US, "%.2f", e)},C=${String.format(Locale.US, "%.2f", cc)})"
            }
            Log.i(
                TAG,
                "CASE ${c.id} | score=${res.score} | ms=$totalMs | calls=$calls | pss=${String.format(Locale.US, "%.1f", pss)}MB | " +
                    "edges=${res.subgraphEdges.size} | orderErr=${res.orderViolations.size} | $propSummary"
            )
        }

        outFile.writeText(jsonLines.joinToString("\n") + "\n", Charsets.UTF_8)
        Log.i(TAG, "META_COMPLETE count=${cases.size} warmMs=$warmMs path=${outFile.absolutePath}")

        // Asserções metamórficas objetivas (gravadas APÓS salvar o JSONL completo para nunca perder telemetria crua!)
        val s0 = resultsById["M0_ZERO_SOLOS"]!!.score
        val s1 = resultsById["M1_UM_SOLO"]!!.score
        val s2 = resultsById["M2_DOIS_SOLOS"]!!.score
        val s3 = resultsById["M3_TRES_SOLOS"]!!.score
        val s4 = resultsById["M4_QUATRO_SOLOS_CANONICA"]!!.score
        assertTrue("Monotonicidade falhou: s0=$s0 < s1=$s1 < s2=$s2 < s3=$s3 < s4=$s4",
            s0 < s1 && s1 < s2 && s2 < s3 && s3 < s4)

        val sInv = resultsById["ORDEM_INVERTIDA_P4_P1"]!!.score
        assertTrue("Invariância de ordem falhou: |sInv($sInv) - sCanon($s4)| > 0.5",
            abs(sInv - s4) <= 0.5f)

        val roleSwap = resultsById["ROLE_SWAP_TRAP"]!!
        assertTrue("Role-swap deveria derrubar nota (foi ${roleSwap.score})", roleSwap.score <= 4.0f)
        assertTrue(
            "Role-swap deveria detectar contradição em alguma proposição",
            roleSwap.propositionEvaluations.any { it.verdict == PropositionVerdict.CONTRADICTION } ||
                roleSwap.detectedNegations.isNotEmpty()
        )
        assertTrue(
            "Feedback de nota 0 no role-swap NÃO pode elogiar com 'Você mandou bem' (foi: ${roleSwap.formativeFeedback})",
            !roleSwap.formativeFeedback.contains("Você mandou bem", ignoreCase = true)
        )

        // Semeador NÃO pode vazar arestas de Daniel/Apocalipse no subgrafo
        for (semId in listOf("M1_UM_SOLO", "M2_DOIS_SOLOS", "M3_TRES_SOLOS", "M4_QUATRO_SOLOS_CANONICA", "ORDEM_INVERTIDA_P4_P1", "NEGACAO_MINIMA_P4")) {
            val edges = resultsById[semId]!!.subgraphEdges
            assertTrue("$semId deve acionar arestas do Semeador", edges.isNotEmpty())
            assertTrue(
                "$semId vazou aresta fora de Mateus 13: $edges",
                edges.none { e ->
                    e.contains("Efeso") || e.contains("Esmirna") || e.contains("Pergamo") ||
                        e.contains("Babilonia") || e.contains("Medo_Persia") || e.contains("Grecia") ||
                        e.contains("Roma") || e.contains("SUCEDIDO_POR")
                }
            )
        }
        assertTrue("Suite 100% Semeador não deve gerar violações cronológicas", resultsById.values.all { it.orderViolations.isEmpty() })

        val negMin = resultsById["NEGACAO_MINIMA_P4"]!!
        val negProps = negMin.propositionEvaluations.associateBy { it.proposition.id }
        assertTrue("Negação mínima: P1 deve seguir ENTAIL", negProps["semeador_beira_caminho"]?.verdict == PropositionVerdict.ENTAILMENT)
        assertTrue("Negação mínima: P2 deve seguir ENTAIL", negProps["semeador_solo_pedregoso"]?.verdict == PropositionVerdict.ENTAILMENT)
        assertTrue("Negação mínima: P3 deve seguir ENTAIL", negProps["semeador_espinhos"]?.verdict == PropositionVerdict.ENTAILMENT)
        assertTrue("Negação mínima: apenas P4 deve cair (foi ${negProps["semeador_boa_terra"]?.verdict})",
            negProps["semeador_boa_terra"]?.verdict != PropositionVerdict.ENTAILMENT)

        val leroLero = resultsById["LERO_LERO_SEMEADOR"]!!
        assertTrue("Lero-lero deve pontuar abaixo da resposta canônica (${leroLero.score} vs $s4)", leroLero.score < s4)

        // Baseline empírico documentado (docs/benchmarks/asag_stress_report_motog30.md §9.2):
        // sem termos da metáfora ("semente", "aves", "sol", "espinhos") e sem overfitting artificial
        // de rubrica, o NLI generalista pontua 2.5/10 na paráfrase zero-overlap — acima de lero-lero (0.0).
        val paraphrase = resultsById["PARAFRASE_ZERO_OVERLAP"]!!
        assertTrue(
            "Paráfrase zero-overlap deve atingir >= 2.5 e superar lero-lero (paraphrase=${paraphrase.score}, lero=${leroLero.score})",
            paraphrase.score >= 2.5f && paraphrase.score > leroLero.score
        )

        Unit
    }
}
