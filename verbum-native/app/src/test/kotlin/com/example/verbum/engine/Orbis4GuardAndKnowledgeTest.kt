package com.example.verbum.engine

import com.example.verbum.domain.SemeadorDomainPack
import com.example.verbum.model.TheologicalConcept
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Testes da camada Orbis-4: colisões léxicas ASAG, isolamento temático entre Domain Packs,
 * invariantes de saída [Orbis4OutputGuard] e RAG local [BiblicalKnowledgeEngine].
 */
class Orbis4GuardAndKnowledgeTest {

    private val engine = AsagScoringEngine()

    private val inlineBiologyRubric: List<TheologicalConcept> = listOf(
        TheologicalConcept(
            id = "bio_glicolise",
            label = "Glicólise no Citosol",
            description = "A glicólise quebra glicose em piruvato no citosol sem exigir oxigênio.",
            keywords = listOf("glicolise", "citosol", "glicose", "piruvato"),
            weight = 2.5f
        ),
        TheologicalConcept(
            id = "bio_krebs",
            label = "Ciclo de Krebs na Matriz Mitocondrial",
            description = "O ciclo de Krebs ocorre na matriz mitocondrial produzindo NADH e FADH2.",
            keywords = listOf("ciclo de krebs", "matriz mitocondrial", "nadh", "fadh2"),
            weight = 2.5f
        ),
        TheologicalConcept(
            id = "bio_cadeia",
            label = "Fosforilação Oxidativa e Oxigênio",
            description = "A cadeia respiratória usa oxigênio como aceptor final nas cristas para produzir energia.",
            keywords = listOf("fosforilacao oxidativa", "cristas", "oxigenio", "produzir atp"),
            weight = 2.5f
        ),
        TheologicalConcept(
            id = "bio_passivo",
            label = "Transporte Passivo a Favor do Gradiente",
            description = "O transporte passivo segue o gradiente de concentração sem gasto de ATP.",
            keywords = listOf("transporte passivo", "gradiente"),
            synonyms = listOf("sem gasto de atp"),
            weight = 2.5f
        )
    )

    @Test
    fun `trap collision words and subjunctive -sem verbs do not trigger false positives or false negations`() {
        val semeadorTrap = "O outro livro falava sobre uma porta morta numa historia num romance onde todos passem longe."
        val semeadorRes = engine.evaluate(TheologicalRubrics.MATEUS_13_SEMEADOR, semeadorTrap)
        assertEquals(0.0f, semeadorRes.score, 0.001f)
        assertTrue(semeadorRes.negatedConcepts.isEmpty())

        val bioTrap = "Outro romance antigo, uma porta morta, cortam a forma e foram sem rumo antes que passem."
        val bioRes = engine.evaluate(inlineBiologyRubric, bioTrap)
        assertEquals(0.0f, bioRes.score, 0.001f)
        assertTrue(bioRes.negatedConcepts.isEmpty())
    }

    @Test
    fun `cross-domain isolation scores zero across Semeador and inline BioBlocks rubrics while valid answers score ten`() {
        val semeadorAnswer = SemeadorDomainPack.SEMEADOR_LAB_QUESTION.sampleAnswer
        val bioAnswer = "A glicólise quebra glicose em piruvato no citosol. " +
            "O ciclo de Krebs na matriz mitocondrial gera NADH e FADH2. " +
            "A fosforilação oxidativa nas cristas usa oxigênio para produzir ATP. " +
            "O transporte passivo segue o gradiente sem gasto de ATP."

        val crossSemeadorOnBio = engine.evaluate(inlineBiologyRubric, semeadorAnswer)
        assertEquals(0.0f, crossSemeadorOnBio.score, 0.001f)
        assertFalse(crossSemeadorOnBio.isPassed)

        val crossBioOnSemeador = engine.evaluate(TheologicalRubrics.MATEUS_13_SEMEADOR, bioAnswer)
        assertEquals(0.0f, crossBioOnSemeador.score, 0.001f)
        assertFalse(crossBioOnSemeador.isPassed)

        val semeadorValid = engine.evaluate(TheologicalRubrics.MATEUS_13_SEMEADOR, semeadorAnswer)
        assertEquals(10.0f, semeadorValid.score, 0.001f)
        assertTrue(semeadorValid.isPassed)

        val bioValid = engine.evaluate(inlineBiologyRubric, bioAnswer)
        assertEquals(10.0f, bioValid.score, 0.001f)
        assertTrue(bioValid.isPassed)
    }

    @Test
    fun `non answer phrases immediately return score 0`() {
        val res = engine.evaluate(TheologicalRubrics.MATEUS_13_SEMEADOR, "Não sei explicar isso agora, esqueci tudo.")
        assertEquals(0.0f, res.score, 0.001f)
        assertFalse(res.isPassed)
    }

    @Test
    fun `Orbis4OutputGuard blocks score contradictions, role inversion and 270M hallucinations`() {
        val fallback = "Fallback determinístico seguro."
        val rubric = TheologicalRubrics.MATEUS_13_SEMEADOR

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
                rawOutput = "Agradecemos que você me ajude a entender melhor o significado da parábola do semeador.",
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
                rawOutput = "A semente é um problema de saúde pública grave atualmente.",
                score = 10.0f,
                matched = rubric,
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
