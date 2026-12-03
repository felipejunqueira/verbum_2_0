package com.example.verbum.data

import com.example.verbum.domain.ActiveDomainPack
import com.example.verbum.domain.BomSamaritanoDomainPack
import com.example.verbum.domain.MicroWorldDomainPack
import com.example.verbum.domain.QuickTestChip
import com.example.verbum.domain.SemeadorDomainPack
import com.example.verbum.domain.TheologicalRubric
import com.example.verbum.engine.GraphEdge
import com.example.verbum.engine.GraphNode
import com.example.verbum.engine.GraphPassage
import com.example.verbum.engine.KnowledgeGraphEngine
import com.example.verbum.engine.TheologicalRubrics
import com.example.verbum.engine.VerbumEvaluationPipeline
import com.example.verbum.model.DiscursiveQuestion
import com.example.verbum.model.LessonStatus
import com.example.verbum.model.Question
import com.example.verbum.model.ShopItem
import com.example.verbum.model.ShopItemType
import com.example.verbum.model.TheologicalConcept
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class CurriculumAndProgressTest {

    private lateinit var curriculumRepository: CurriculumRepository
    private lateinit var progressRepository: UserProgressRepository

    @Before
    fun setup() {
        curriculumRepository = CurriculumRepository()
        progressRepository = UserProgressRepository()
    }

    @Test
    fun `curriculum contains Daniel and Apocalipse units with multiple choice lessons only`() {
        val units = curriculumRepository.getUnits(setOf("daniel_1"))

        assertEquals(2, units.size)
        assertEquals("Unidade 1: Daniel", units[0].title)
        assertEquals("Unidade 2: Apocalipse", units[1].title)

        val danielLessons = units[0].lessons
        assertEquals(3, danielLessons.size)
        assertEquals("A Estátua de Nabucodonosor", danielLessons[0].title)
        assertEquals(LessonStatus.COMPLETED, danielLessons[0].status)
        assertEquals("A Fornalha Ardente", danielLessons[1].title)
        assertEquals(LessonStatus.AVAILABLE, danielLessons[1].status)
        assertEquals("As 2300 Tardes e Manhãs", danielLessons[2].title)
        assertEquals(LessonStatus.LOCKED, danielLessons[2].status)

        val apocalipseLessons = units[1].lessons
        assertEquals(4, apocalipseLessons.size)
        assertEquals("As Sete Igrejas", apocalipseLessons[0].title)
        assertEquals("Os Sete Selos", apocalipseLessons[1].title)
        assertEquals("O Santuário e o Juízo", apocalipseLessons[2].title)
        assertEquals("A Nova Jerusalém", apocalipseLessons[3].title)

        val unitQuestions = units.flatMap { it.lessons }.flatMap { it.questions }
        assertTrue("Lições da trilha devem conter apenas questões objetivas isoladas do Lab", unitQuestions.none { it is DiscursiveQuestion })
    }

    @Test
    fun `discursive lab defaults to BomSamaritano with 4 questions 4 rubrics 4 X-Ray chips each and 10-node fallback graph`() {
        assertSame(BomSamaritanoDomainPack, ActiveDomainPack.current)

        val allRubrics = TheologicalRubrics.allRubrics()
        assertEquals(4, allRubrics.size)
        assertEquals(
            listOf(
                BomSamaritanoDomainPack.Q1_ID,
                BomSamaritanoDomainPack.Q2_ID,
                BomSamaritanoDomainPack.Q3_ID,
                BomSamaritanoDomainPack.Q4_ID
            ),
            allRubrics.map { it.id }
        )
        allRubrics.forEach { rubric ->
            assertEquals(10.0f, rubric.concepts.sumOf { it.weight.toDouble() }.toFloat(), 0.01f)
        }

        val labLesson = curriculumRepository.getLessonById(CurriculumRepository.DISCURSIVE_LAB_LESSON_ID, emptySet())
        assertNotNull(labLesson)
        assertEquals(CurriculumRepository.DISCURSIVE_LAB_LESSON_ID, labLesson!!.id)
        assertEquals(4, labLesson.questions.size)

        val discursiveQuestions = labLesson.questions.map { it as DiscursiveQuestion }
        assertEquals(
            listOf(
                BomSamaritanoDomainPack.Q1_ID,
                BomSamaritanoDomainPack.Q2_ID,
                BomSamaritanoDomainPack.Q3_ID,
                BomSamaritanoDomainPack.Q4_ID
            ),
            discursiveQuestions.map { it.id }
        )
        discursiveQuestions.forEach { q ->
            val xrayChips = ActiveDomainPack.current.getQuickTestChips(q.id, q.referenceRubricId)
            assertEquals("Cada questão do Bom Samaritano deve ter 4 chips Raio-X", 4, xrayChips.size)
        }

        val fallbackGraph = ActiveDomainPack.current.createFallbackGraph()
        assertEquals(10, fallbackGraph.nodeCount)
        assertEquals(9, fallbackGraph.edgeCount)
        assertEquals(8, fallbackGraph.getAllPassages().size)
    }

    @Test
    fun `Semeador regression pack preserves single question rubric 5 X-Ray chips and 9-node fallback graph`() {
        val originalPack = ActiveDomainPack.current
        try {
            ActiveDomainPack.current = SemeadorDomainPack
            val allRubrics = TheologicalRubrics.allRubrics()
            assertEquals(1, allRubrics.size)
            assertEquals(SemeadorDomainPack.RUBRIC_ID, allRubrics.single().id)
            assertEquals(4, TheologicalRubrics.MATEUS_13_SEMEADOR.size)

            val labLesson = curriculumRepository.getLessonById(CurriculumRepository.DISCURSIVE_LAB_LESSON_ID, emptySet())
            assertNotNull(labLesson)
            assertEquals(1, labLesson!!.questions.size)

            val discursive = labLesson.questions.single() as DiscursiveQuestion
            assertEquals("mt13_semeador", discursive.id)
            assertEquals("Mateus 13:3-23", discursive.biblicalReference)
            assertEquals(5, ActiveDomainPack.current.getQuickTestChips(discursive.id, discursive.referenceRubricId).size)

            val fallbackGraph = ActiveDomainPack.current.createFallbackGraph()
            assertEquals(9, fallbackGraph.nodeCount)
            assertEquals(9, fallbackGraph.edgeCount)
            assertEquals(1, fallbackGraph.getAllPassages().size)
        } finally {
            ActiveDomainPack.current = originalPack
        }
    }

    @Test
    fun `ActiveDomainPack plug-and-play swap replaces rubrics lab question chips and graph and restores cleanly`() {
        val originalPack = ActiveDomainPack.current
        val bioConcepts = listOf(
            TheologicalConcept(
                id = "bio_glicolise",
                label = "Glicólise no Citosol",
                description = "A glicólise converte glicose em piruvato no citosol.",
                keywords = listOf("glicolise", "glicose", "piruvato", "citosol"),
                weight = 5.0f
            ),
            TheologicalConcept(
                id = "bio_atp",
                label = "Saldo de ATP",
                description = "A via gera saldo líquido de 2 ATP.",
                keywords = listOf("atp", "saldo"),
                weight = 5.0f
            )
        )
        val bioRubric = TheologicalRubric(
            id = "bioblocks_glicolise",
            questionId = "bio_q1",
            title = "Via Glicolítica",
            reference = "Lehninger Cap. 14",
            concepts = bioConcepts
        )
        val bioPack = object : MicroWorldDomainPack {
            override val packId = "bioblocks_glicolise"
            override val displayName = "Via Glicolítica (BioBlocks)"
            override val subtitle = "Teste Plug-and-Play"
            override val rubrics = mapOf(bioRubric.id to bioRubric)
            override val labQuestions: List<Question> = listOf(
                DiscursiveQuestion(
                    id = "bio_q1",
                    prompt = "Explique a glicólise.",
                    biblicalReference = "Lehninger Cap. 14",
                    theologicalContext = "Metabolismo de carboidratos.",
                    referenceRubricId = bioRubric.id,
                    rubricConcepts = bioConcepts,
                    sampleAnswer = "A glicólise converte glicose em piruvato no citosol com saldo líquido de ATP."
                )
            )
            override val quickTestChipsByQuestionId = mapOf(
                "bio_q1" to listOf(
                    QuickTestChip("Canônica", "A glicólise gera piruvato e ATP no citosol."),
                    QuickTestChip("Omissão", "Não lembro.")
                )
            )

            override fun createFallbackGraph(): KnowledgeGraphEngine {
                val passage = GraphPassage(1, "Lehninger Cap. 14", "Glicose convertida em piruvato.")
                val nodes = mapOf(
                    1 to GraphNode(1, "Glicose", "METABOLITO", listOf("glicose")),
                    2 to GraphNode(2, "Piruvato", "METABOLITO", listOf("piruvato"))
                )
                val edges = mapOf(
                    1 to listOf(GraphEdge(1, 2, "ORIGINA", 1.0f, passageId = 1))
                )
                return KnowledgeGraphEngine(nodes = nodes, adjacency = edges, passages = mapOf(1 to passage))
            }
        }

        try {
            ActiveDomainPack.current = bioPack

            assertEquals(1, TheologicalRubrics.allRubrics().size)
            assertEquals("bioblocks_glicolise", TheologicalRubrics.allRubrics().single().id)
            assertEquals(bioConcepts, TheologicalRubrics.getRubricForQuestion("bio_q1"))

            val swappedLab = curriculumRepository.buildDiscursiveLabLesson(emptySet())
            assertEquals(1, swappedLab.questions.size)
            assertEquals("bio_q1", swappedLab.questions.single().id)
            assertEquals("Via Glicolítica (BioBlocks)", swappedLab.biblicalReference)
            assertEquals(2, ActiveDomainPack.current.getQuickTestChips("bio_q1").size)

            val swappedPipeline = VerbumEvaluationPipeline()
            assertEquals(2, swappedPipeline.knowledgeGraph.nodeCount)
            assertEquals(1, swappedPipeline.knowledgeGraph.edgeCount)
        } finally {
            ActiveDomainPack.current = originalPack
        }

        assertSame(BomSamaritanoDomainPack, ActiveDomainPack.current)
        assertEquals(4, TheologicalRubrics.allRubrics().size)
        assertEquals(BomSamaritanoDomainPack.Q1_ID, curriculumRepository.buildDiscursiveLabLesson(emptySet()).questions.first().id)
        assertEquals(4, ActiveDomainPack.current.getQuickTestChips(BomSamaritanoDomainPack.Q1_ID).size)
    }

    @Test
    fun `user progress manages hearts deduction correctly`() {
        assertEquals(5, progressRepository.progress.value.hearts)

        val isAlive1 = progressRepository.deductHeart()
        assertTrue(isAlive1)
        assertEquals(4, progressRepository.progress.value.hearts)

        progressRepository.deductHeart()
        progressRepository.deductHeart()
        progressRepository.deductHeart()
        val isAliveLast = progressRepository.deductHeart()
        assertFalse(isAliveLast)
        assertEquals(0, progressRepository.progress.value.hearts)
    }

    @Test
    fun `completing Daniel 2 unlocks corresponding badge and rewards XP and gems`() {
        val initialXp = progressRepository.progress.value.totalXp
        val initialGems = progressRepository.progress.value.gems

        progressRepository.completeLesson("daniel_2", xpEarned = 60, gemsEarned = 20)

        val current = progressRepository.progress.value
        assertEquals(initialXp + 60, current.totalXp)
        assertEquals(initialGems + 20, current.gems)
        assertTrue(current.completedLessonIds.contains("daniel_2"))
        assertTrue(current.unlockedBadgeIds.contains("badge_furnace"))

        val badges = progressRepository.getBadges()
        val furnaceBadge = badges.find { it.id == "badge_furnace" }
        assertNotNull(furnaceBadge)
        assertTrue(furnaceBadge!!.isUnlocked)
    }

    @Test
    fun `purchasing hearts refill restores 5 hearts`() {
        progressRepository.deductHeart()
        progressRepository.deductHeart()
        assertEquals(3, progressRepository.progress.value.hearts)

        val item = ShopItem(
            id = "item_refill_hearts",
            title = "Recarga Completa de Vidas",
            description = "Restaure imediatamente todos os seus 5 corações.",
            priceInGems = 100,
            iconEmoji = "❤️",
            type = ShopItemType.HEARTS_REFILL
        )

        val bought = progressRepository.buyShopItem(item)
        assertTrue(bought)
        assertEquals(5, progressRepository.progress.value.hearts)
    }
}
