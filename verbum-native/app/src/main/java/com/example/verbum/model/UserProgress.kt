package com.example.verbum.model

/**
 * Estado global do progresso do usuário no Verbum 2.0.
 */
data class UserProgress(
    val hearts: Int = 5,
    val maxHearts: Int = 5,
    val streakDays: Int = 7,
    val gems: Int = 450,
    val totalXp: Int = 1250,
    val league: String = "Liga dos Profetas",
    val completedLessonIds: Set<String> = setOf("daniel_1"),
    val unlockedBadgeIds: Set<String> = setOf("badge_interpreter"),
    val activeFreeze: Boolean = false,
    val hasInfiniteHearts: Boolean = false
) {
    val canPlay: Boolean
        get() = hasInfiniteHearts || hearts > 0
}

/**
 * Conquista desbloqueável ao completar desafios proféticos.
 */
data class Badge(
    val id: String,
    val title: String,
    val description: String,
    val iconEmoji: String,
    val isUnlocked: Boolean = false,
    val unlockedAt: String? = null
)

/**
 * Tipos de itens disponíveis na Loja do Verbum.
 */
enum class ShopItemType {
    HEARTS_REFILL,
    INFINITE_HEARTS,
    STREAK_FREEZE,
    AVATAR_OUTFIT,
    DOUBLE_OR_NOTHING
}

/**
 * Item comprável com gemas obtidas nas lições.
 */
data class ShopItem(
    val id: String,
    val title: String,
    val description: String,
    val priceInGems: Int,
    val iconEmoji: String,
    val type: ShopItemType
)

/**
 * Mensagem na tela de bate-papo com o Mentor Bíblico.
 */
data class ChatMessage(
    val id: String,
    val isFromUser: Boolean,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val biblicalReferences: List<String> = emptyList()
)
