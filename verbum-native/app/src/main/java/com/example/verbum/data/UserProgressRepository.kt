package com.example.verbum.data

import android.content.SharedPreferences
import com.example.verbum.model.Badge
import com.example.verbum.model.ShopItem
import com.example.verbum.model.ShopItemType
import com.example.verbum.model.UserProgress
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Repositório central de progresso do usuário no Verbum.
 * Gerencia vidas (❤️), streak (🔥), gemas (💎), XP (⭐), conquistas e persistência local opcional.
 */
class UserProgressRepository(
    private val prefs: SharedPreferences? = null
) {

    private companion object {
        const val KEY_HEARTS = "hearts"
        const val KEY_STREAK_DAYS = "streak_days"
        const val KEY_GEMS = "gems"
        const val KEY_TOTAL_XP = "total_xp"
        const val KEY_LEAGUE = "league"
        const val KEY_COMPLETED_LESSONS = "completed_lessons"
        const val KEY_UNLOCKED_BADGES = "unlocked_badges"
        const val KEY_ACTIVE_FREEZE = "active_freeze"
        const val KEY_INFINITE_HEARTS = "infinite_hearts"
    }

    private val _progress = MutableStateFlow(loadInitialProgress())
    val progress: StateFlow<UserProgress> = _progress.asStateFlow()

    private val allBadges = listOf(
        Badge("badge_interpreter", "Intérprete de Sonhos", "Completou a profecia da grande estátua de Nabucodonosor em Daniel 2.", "🗿", true, "Hoje"),
        Badge("badge_furnace", "Inabalável na Fornalha", "Manteve a fidelidade incondicional com os três hebreus em Daniel 3.", "🔥", false),
        Badge("badge_chronologist", "Cronologista das Eras", "Decifrou o enigma das 2300 tardes e manhãs e o início do Juízo em 1844.", "⏳", false),
        Badge("badge_vigilant", "Vigilante das Sete Igrejas", "Percorreu a jornada profética desde Éfeso até o conselho de Laodiceia.", "⛪", false),
        Badge("badge_seal", "Desvendador dos Selos", "Testemunhou o galopar dos quatro cavaleiros e os grandes sinais nos céus.", "📜", false),
        Badge("badge_remnant", "Guardião da Aliança", "Compreendeu o Santuário Celestial e a proclamação das Três Mensagens Angélicas.", "⚖️", false),
        Badge("badge_celestial_citizen", "Cidadão da Nova Jerusalém", "Completou a jornada profética rumo às glórias eternas do lar dos salvos.", "💎", false)
    )

    private val shopItems = listOf(
        ShopItem("item_refill_hearts", "Recarga Completa de Vidas", "Restaure imediatamente todos os seus 5 corações para continuar aprendendo.", 100, "❤️", ShopItemType.HEARTS_REFILL),
        ShopItem("item_infinite_hearts", "Escudo da Fé (Vidas Infinitas)", "Estude sem medo de errar com corações ilimitados ativados.", 250, "🛡️", ShopItemType.INFINITE_HEARTS),
        ShopItem("item_streak_freeze", "Congelador de Ofensiva", "Proteja sua sequência de fogo se ficar um dia sem praticar profecias.", 150, "❄️", ShopItemType.STREAK_FREEZE),
        ShopItem("item_prophetic_robe", "Manto do Profeta Daniel", "Equipe seu avatar com as vestes nobres dos sábios da corte babilônica.", 300, "👑", ShopItemType.AVATAR_OUTFIT),
        ShopItem("item_double_or_nothing", "Dobro ou Nada da Fé", "Mantenha uma ofensiva de 7 dias consecutivos e dobre 50 gemas investidas!", 50, "💎", ShopItemType.DOUBLE_OR_NOTHING)
    )

    private fun loadInitialProgress(): UserProgress {
        val defaultState = UserProgress(
            hearts = 5,
            maxHearts = 5,
            streakDays = 7,
            gems = 450,
            totalXp = 1250,
            league = "Liga dos Profetas",
            completedLessonIds = setOf("daniel_1"),
            unlockedBadgeIds = setOf("badge_interpreter"),
            activeFreeze = false,
            hasInfiniteHearts = false
        )
        val p = prefs ?: return defaultState
        return UserProgress(
            hearts = p.getInt(KEY_HEARTS, defaultState.hearts).coerceIn(0, defaultState.maxHearts),
            maxHearts = defaultState.maxHearts,
            streakDays = p.getInt(KEY_STREAK_DAYS, defaultState.streakDays),
            gems = p.getInt(KEY_GEMS, defaultState.gems).coerceAtLeast(0),
            totalXp = p.getInt(KEY_TOTAL_XP, defaultState.totalXp).coerceAtLeast(0),
            league = p.getString(KEY_LEAGUE, defaultState.league) ?: defaultState.league,
            completedLessonIds = p.getStringSet(KEY_COMPLETED_LESSONS, defaultState.completedLessonIds)?.toSet()
                ?: defaultState.completedLessonIds,
            unlockedBadgeIds = p.getStringSet(KEY_UNLOCKED_BADGES, defaultState.unlockedBadgeIds)?.toSet()
                ?: defaultState.unlockedBadgeIds,
            activeFreeze = p.getBoolean(KEY_ACTIVE_FREEZE, defaultState.activeFreeze),
            hasInfiniteHearts = p.getBoolean(KEY_INFINITE_HEARTS, defaultState.hasInfiniteHearts)
        )
    }

    private fun persistProgress(state: UserProgress) {
        prefs?.edit()?.apply {
            putInt(KEY_HEARTS, state.hearts)
            putInt(KEY_STREAK_DAYS, state.streakDays)
            putInt(KEY_GEMS, state.gems)
            putInt(KEY_TOTAL_XP, state.totalXp)
            putString(KEY_LEAGUE, state.league)
            putStringSet(KEY_COMPLETED_LESSONS, state.completedLessonIds.toSet())
            putStringSet(KEY_UNLOCKED_BADGES, state.unlockedBadgeIds.toSet())
            putBoolean(KEY_ACTIVE_FREEZE, state.activeFreeze)
            putBoolean(KEY_INFINITE_HEARTS, state.hasInfiniteHearts)
            apply()
        }
    }

    fun getBadges(): List<Badge> {
        val current = _progress.value
        return allBadges.map { badge ->
            badge.copy(isUnlocked = current.unlockedBadgeIds.contains(badge.id))
        }
    }

    fun getShopItems(): List<ShopItem> = shopItems

    fun deductHeart(): Boolean {
        var isAlive = true
        var updatedState: UserProgress? = null
        _progress.update { current ->
            if (current.hasInfiniteHearts) {
                current
            } else {
                val newHearts = (current.hearts - 1).coerceAtLeast(0)
                isAlive = newHearts > 0
                current.copy(hearts = newHearts).also { updatedState = it }
            }
        }
        updatedState?.let(::persistProgress)
        return isAlive
    }

    fun completeLesson(lessonId: String, xpEarned: Int, gemsEarned: Int) {
        var updatedState: UserProgress? = null
        _progress.update { current ->
            val updatedCompleted = current.completedLessonIds + lessonId
            val updatedBadges = current.unlockedBadgeIds.toMutableSet()
            when (lessonId) {
                "daniel_1" -> updatedBadges.add("badge_interpreter")
                "daniel_2" -> updatedBadges.add("badge_furnace")
                "daniel_3" -> updatedBadges.add("badge_chronologist")
                "apocalipse_1" -> updatedBadges.add("badge_vigilant")
                "apocalipse_2" -> updatedBadges.add("badge_seal")
                "apocalipse_3" -> updatedBadges.add("badge_remnant")
                "apocalipse_4" -> updatedBadges.add("badge_celestial_citizen")
            }
            current.copy(
                totalXp = current.totalXp + xpEarned,
                gems = current.gems + gemsEarned,
                completedLessonIds = updatedCompleted,
                unlockedBadgeIds = updatedBadges
            ).also { updatedState = it }
        }
        updatedState?.let(::persistProgress)
    }

    fun buyShopItem(item: ShopItem): Boolean {
        val current = _progress.value
        if (current.gems < item.priceInGems) return false

        var updatedState: UserProgress? = null
        _progress.update { prev ->
            val remainingGems = prev.gems - item.priceInGems
            when (item.type) {
                ShopItemType.HEARTS_REFILL -> prev.copy(gems = remainingGems, hearts = prev.maxHearts)
                ShopItemType.INFINITE_HEARTS -> prev.copy(gems = remainingGems, hasInfiniteHearts = true)
                ShopItemType.STREAK_FREEZE -> prev.copy(gems = remainingGems, activeFreeze = true)
                ShopItemType.AVATAR_OUTFIT -> prev.copy(gems = remainingGems)
                ShopItemType.DOUBLE_OR_NOTHING -> prev.copy(gems = remainingGems)
            }.also { updatedState = it }
        }
        updatedState?.let(::persistProgress)
        return true
    }
}
