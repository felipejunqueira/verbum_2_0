package com.example.verbum.data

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
 * Gerencia vidas (❤️), streak (🔥), gemas (💎), XP (⭐) e conquistas.
 */
class UserProgressRepository {

    private val _progress = MutableStateFlow(
        UserProgress(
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
    )
    val progress: StateFlow<UserProgress> = _progress.asStateFlow()

    private val allBadges = listOf(
        Badge(
            id = "badge_interpreter",
            title = "Intérprete de Sonhos",
            description = "Completou a profecia da grande estátua de Nabucodonosor em Daniel 2.",
            iconEmoji = "🗿",
            isUnlocked = true,
            unlockedAt = "Hoje"
        ),
        Badge(
            id = "badge_furnace",
            title = "Inabalável na Fornalha",
            description = "Manteve a fidelidade incondicional com os três hebreus em Daniel 3.",
            iconEmoji = "🔥",
            isUnlocked = false
        ),
        Badge(
            id = "badge_chronologist",
            title = "Cronologista das Eras",
            description = "Decifrou o enigma das 2300 tardes e manhãs e o início do Juízo em 1844.",
            iconEmoji = "⏳",
            isUnlocked = false
        ),
        Badge(
            id = "badge_vigilant",
            title = "Vigilante das Sete Igrejas",
            description = "Percorreu a jornada profética desde Éfeso até o conselho de Laodiceia.",
            iconEmoji = "⛪",
            isUnlocked = false
        ),
        Badge(
            id = "badge_seal",
            title = "Desvendador dos Selos",
            description = "Testemunhou o galopar dos quatro cavaleiros e os grandes sinais nos céus.",
            iconEmoji = "📜",
            isUnlocked = false
        ),
        Badge(
            id = "badge_remnant",
            title = "Guardião da Aliança",
            description = "Compreendeu o Santuário Celestial e a proclamação das Três Mensagens Angélicas.",
            iconEmoji = "⚖️",
            isUnlocked = false
        ),
        Badge(
            id = "badge_celestial_citizen",
            title = "Cidadão da Nova Jerusalém",
            description = "Completou a jornada profética rumo às glórias eternas do lar dos salvos.",
            iconEmoji = "💎",
            isUnlocked = false
        )
    )

    private val shopItems = listOf(
        ShopItem(
            id = "item_refill_hearts",
            title = "Recarga Completa de Vidas",
            description = "Restaure imediatamente todos os seus 5 corações para continuar aprendendo.",
            priceInGems = 100,
            iconEmoji = "❤️",
            type = ShopItemType.HEARTS_REFILL
        ),
        ShopItem(
            id = "item_infinite_hearts",
            title = "Escudo da Fé (Vidas Infinitas)",
            description = "Estude sem medo de errar com corações ilimitados ativados.",
            priceInGems = 250,
            iconEmoji = "🛡️",
            type = ShopItemType.INFINITE_HEARTS
        ),
        ShopItem(
            id = "item_streak_freeze",
            title = "Congelador de Ofensiva",
            description = "Proteja sua sequência de fogo se ficar um dia sem praticar profecias.",
            priceInGems = 150,
            iconEmoji = "❄️",
            type = ShopItemType.STREAK_FREEZE
        ),
        ShopItem(
            id = "item_prophetic_robe",
            title = "Manto do Profeta Daniel",
            description = "Equipe seu avatar com as vestes nobres dos sábios da corte babilônica.",
            priceInGems = 300,
            iconEmoji = "👑",
            type = ShopItemType.AVATAR_OUTFIT
        ),
        ShopItem(
            id = "item_double_or_nothing",
            title = "Dobro ou Nada da Fé",
            description = "Mantenha uma ofensiva de 7 dias consecutivos e dobre 50 gemas investidas!",
            priceInGems = 50,
            iconEmoji = "💎",
            type = ShopItemType.DOUBLE_OR_NOTHING
        )
    )

    fun getBadges(): List<Badge> {
        val current = _progress.value
        return allBadges.map { badge ->
            val unlocked = current.unlockedBadgeIds.contains(badge.id)
            badge.copy(isUnlocked = unlocked)
        }
    }

    fun getShopItems(): List<ShopItem> = shopItems

    fun deductHeart(): Boolean {
        var isAlive = true
        _progress.update { current ->
            if (current.hasInfiniteHearts) {
                current
            } else {
                val newHearts = (current.hearts - 1).coerceAtLeast(0)
                isAlive = newHearts > 0
                current.copy(hearts = newHearts)
            }
        }
        return isAlive
    }

    fun completeLesson(lessonId: String, xpEarned: Int, gemsEarned: Int) {
        _progress.update { current ->
            val updatedCompleted = current.completedLessonIds + lessonId
            val updatedBadges = current.unlockedBadgeIds.toMutableSet()

            // Desbloqueio contextual de medalhas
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
            )
        }
    }

    fun buyShopItem(item: ShopItem): Boolean {
        val current = _progress.value
        if (current.gems < item.priceInGems) return false

        _progress.update { prev ->
            val remainingGems = prev.gems - item.priceInGems
            when (item.type) {
                ShopItemType.HEARTS_REFILL -> prev.copy(
                    gems = remainingGems,
                    hearts = prev.maxHearts
                )
                ShopItemType.INFINITE_HEARTS -> prev.copy(
                    gems = remainingGems,
                    hasInfiniteHearts = true
                )
                ShopItemType.STREAK_FREEZE -> prev.copy(
                    gems = remainingGems,
                    activeFreeze = true
                )
                ShopItemType.AVATAR_OUTFIT -> prev.copy(
                    gems = remainingGems
                )
                ShopItemType.DOUBLE_OR_NOTHING -> prev.copy(
                    gems = remainingGems
                )
            }
        }
        return true
    }
}
