package com.example.verbum.domain

import com.example.verbum.engine.KnowledgeGraphEngine
import com.example.verbum.model.Lesson
import com.example.verbum.model.LessonStatus
import com.example.verbum.model.Question
import com.example.verbum.model.TheologicalConcept

/**
 * Chip de teste rápido exibido no modo Raio-X para preencher cenários metamórficos na tela.
 */
data class QuickTestChip(
    val label: String,
    val text: String
)

/**
 * Rubrica estruturada de uma questão discursiva com suas proposições atômicas verificáveis.
 */
data class TheologicalRubric(
    val id: String,
    val questionId: String,
    val title: String,
    val reference: String,
    val graphTheme: String = "",
    val concepts: List<TheologicalConcept>
)

/**
 * Contrato plug-and-play ("peça encaixável") de um Micro-Mundo / Pacote de Domínio.
 *
 * Isola rubricas, questões do Laboratório Discursivo, chips de teste Raio-X, nome do banco
 * SQLite em `assets/` e grafo fallback em memória do núcleo neuro-simbólico agnóstico.
 */
interface MicroWorldDomainPack {
    val packId: String
    val displayName: String
    val subtitle: String
    val databaseAssetName: String
        get() = "conhecimento.db"

    val rubrics: Map<String, TheologicalRubric>
    val labQuestions: List<Question>
    val labLesson: Lesson
        get() = buildLabLesson(isCompleted = false)
    val quickTestChipsByQuestionId: Map<String, List<QuickTestChip>>

    fun allRubrics(): List<TheologicalRubric> = rubrics.values.toList()

    fun getRubric(idOrQuestionId: String): List<TheologicalConcept>? =
        rubrics[idOrQuestionId]?.concepts
            ?: rubrics.values.firstOrNull {
                it.id == idOrQuestionId || it.questionId == idOrQuestionId
            }?.concepts

    fun getRubricForQuestion(questionId: String): TheologicalRubric? =
        rubrics.values.firstOrNull { it.questionId == questionId || it.id == questionId }

    fun getQuickTestChips(questionId: String, rubricId: String = ""): List<QuickTestChip> =
        quickTestChipsByQuestionId[questionId]
            ?: quickTestChipsByQuestionId[rubricId]
            ?: getRubricForQuestion(questionId)?.let { quickTestChipsByQuestionId[it.id] }
            ?: emptyList()

    fun buildLabLesson(isCompleted: Boolean = false): Lesson = Lesson(
        id = "discursive_lab",
        unitId = "laboratorio_discursivo",
        order = 0,
        title = "Laboratório Discursivo",
        subtitle = subtitle,
        biblicalReference = displayName,
        iconEmoji = "🧠",
        status = if (isCompleted) LessonStatus.COMPLETED else LessonStatus.AVAILABLE,
        stars = if (isCompleted) 3 else 0,
        xpReward = 100,
        gemsReward = 35,
        questions = labQuestions
    )

    fun createFallbackGraph(): KnowledgeGraphEngine
}

/**
 * Ponto único de troca do pacote de domínio ativo ("peça encaixável").
 * Para trocar para um novo domínio (ex.: `BioBlocksGlicoliseDomainPack`), basta substituir `current`.
 */
object ActiveDomainPack {
    @Volatile
    var current: MicroWorldDomainPack = BomSamaritanoDomainPack
}
