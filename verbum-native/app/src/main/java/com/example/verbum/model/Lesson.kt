package com.example.verbum.model

enum class LessonStatus {
    LOCKED,
    AVAILABLE,
    COMPLETED
}

/**
 * Representa um nó de lição no mapa profético serpentina.
 */
data class Lesson(
    val id: String,
    val unitId: String,
    val order: Int,
    val title: String,
    val subtitle: String,
    val biblicalReference: String,
    val iconEmoji: String,
    val status: LessonStatus = LessonStatus.LOCKED,
    val stars: Int = 0,
    val xpReward: Int = 50,
    val gemsReward: Int = 15,
    val questions: List<Question> = emptyList()
)

/**
 * Representa uma Unidade Theológica com seu banner guia.
 */
data class PropheticUnit(
    val id: String,
    val number: Int,
    val title: String,
    val themeSubtitle: String,
    val colorHex: Long,
    val accentColorHex: Long,
    val description: String,
    val lessons: List<Lesson> = emptyList()
)
