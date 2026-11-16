package com.example.verbum.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Testes da camada Orbis-4: colisões léxicas ASAG, isolamento temático,
 * invariantes de saída [Orbis4OutputGuard] e RAG local [BiblicalKnowledgeEngine].
 */
class Orbis4GuardAndKnowledgeTest {

    private val engine = AsagScoringEngine()

    @Test
    fun `trap collision words and subjunctive -sem verbs do not trigger false positives or false negations`() {
        val danielTrap = "O outro livro falava sobre uma porta morta numa historia num romance onde todos passem longe."
        val danielRes = engine.evaluate(TheologicalRubrics.DANIEL_2_ESTATUA, danielTrap)
        assertEquals(0.0f, danielRes.score, 0.001f)
        assertTrue(danielRes.negatedConcepts.isEmpty())

        val floodTrap = "Outro romance antigo, uma porta morta, cortam a forma e foram sem rumo antes que passem."
        val floodRes = engine.evaluate(TheologicalRubrics.GENESIS_6_DILUVIO, floodTrap)
        assertEquals(0.0f, floodRes.score, 0.001f)
        assertTrue(floodRes.negatedConcepts.isEmpty())
    }

    @Test
    fun `flood answer on sabbath rubric scores zero while sabbath answer scores ten`() {
        val floodAnswer = "A terra se encheu de violência e corrupção, por isso Deus enviou o dilúvio. " +
            "Noé pregou a justiça e construiu a arca de madeira de gofer com obediência. " +
            "Foram salvas oito pessoas e os animais na arca, e Deus deu o arco-íris como sinal da aliança."

        val crossTopic = engine.evaluate(TheologicalRubrics.EXODO_20_SABADO, floodAnswer)
        assertEquals(0.0f, crossTopic.score, 0.001f)
        assertFalse(crossTopic.isPassed)

        val floodValid = engine.evaluate(TheologicalRubrics.GENESIS_6_DILUVIO, floodAnswer)
        assertEquals(10.0f, floodValid.score, 0.001f)
        assertTrue(floodValid.isPassed)

        val sabbathAnswer = "O sábado é o sétimo dia do quarto mandamento do Decálogo em Êxodo 20. " +
            "Na criação Deus descansou, abençoou e santificou esse dia como memorial do Criador. " +
            "Ele é o selo de Deus com autoridade, jurisdição e santificação. " +
            "É um mandamento perpétuo seguido por Jesus e celebrado na Nova Terra."
        val sabbathValid = engine.evaluate(TheologicalRubrics.EXODO_20_SABADO, sabbathAnswer)
        assertEquals(10.0f, sabbathValid.score, 0.001f)
        assertTrue(sabbathValid.isPassed)
    }

    @Test
    fun `non answer phrases immediately return score 0`() {
        val res = engine.evaluate(TheologicalRubrics.DANIEL_2_ESTATUA, "Não sei explicar isso agora, esqueci tudo.")
        assertEquals(0.0f, res.score, 0.001f)
        assertFalse(res.isPassed)
    }

    @Test
    fun `Orbis4OutputGuard blocks score contradictions, role inversion and 270M hallucinations`() {
        val fallback = "Fallback determinístico seguro."
        val rubric = TheologicalRubrics.EXODO_20_SABADO

        assertEquals(
            fallback,
            Orbis4OutputGuard.guardFeedback(
                rawOutput = "Parabéns, você acertou todos os detalhes da questão!",
                score = 0.0f,
                matched = emptyList(),
                missing = rubric,
                negated = emptyList(),
                fallback = fallback
            )
        )
        assertEquals(
            fallback,
            Orbis4OutputGuard.guardFeedback(
                rawOutput = "Agradecemos que você me ajude a entender melhor o significado do sábado.",
                score = 0.0f,
                matched = emptyList(),
                missing = rubric,
                negated = emptyList(),
                fallback = fallback
            )
        )
        assertEquals(
            fallback,
            Orbis4OutputGuard.guardFeedback(
                rawOutput = "O dilúvio é um problema de saúde pública grave atualmente.",
                score = 10.0f,
                matched = TheologicalRubrics.GENESIS_6_DILUVIO,
                missing = emptyList(),
                negated = emptyList(),
                fallback = fallback
            )
        )
    }

    @Test
    fun `Orbis4OutputGuard blocks hallucinated chapters in chat replies`() {
        val danielEntry = BiblicalKnowledgeEngine.searchBestEntry("O que significa a pedra de Daniel 2?")
        assertTrue(danielEntry != null)
        val safeFallback = danielEntry!!.conciseAnswer

        assertEquals(
            safeFallback,
            Orbis4OutputGuard.guardChatReply(
                rawOutput = "Conforme Daniel 13, o profeta John Bradwell explicou a pedra de ouro.",
                retrievedEntry = danielEntry,
                fallback = safeFallback
            )
        )
    }

    @Test
    fun `BiblicalKnowledgeEngine resolves core prophetic and doctrinal queries deterministically`() {
        val daniel2 = BiblicalKnowledgeEngine.query("Quem é a pedra que atinge a estátua em Daniel 2?")
        assertTrue(daniel2.found)
        assertTrue(daniel2.conciseAnswer.contains("Segunda Vinda", ignoreCase = true) || daniel2.atomicFacts.any { it.contains("Segunda Vinda") })

        val prof2300 = BiblicalKnowledgeEngine.query("O que significam as 2300 tardes e manhãs em 1844?")
        assertTrue(prof2300.found)
        assertTrue(prof2300.atomicFacts.any { it.contains("457 a.C.") })
        assertTrue(prof2300.atomicFacts.any { it.contains("1844") })

        val flood = BiblicalKnowledgeEngine.query("Por que Deus enviou o Dilúvio nos dias de Noé?")
        assertTrue(flood.found)
        assertTrue(flood.biblicalReferences.any { it.contains("Gn") })

        val sabbath = BiblicalKnowledgeEngine.query("Qual é o sentido do Sábado em Êxodo 20?")
        assertTrue(sabbath.found)
        assertTrue(sabbath.biblicalReferences.any { it.contains("Êx") })
    }
}
