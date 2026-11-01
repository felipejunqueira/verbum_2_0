package com.example.verbum.data

import com.example.verbum.model.LessonStatus
import com.example.verbum.model.ShopItem
import com.example.verbum.model.ShopItemType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
    fun `curriculum contains Daniel and Apocalipse units with real lessons`() {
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
