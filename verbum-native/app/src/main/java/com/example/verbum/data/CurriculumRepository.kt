package com.example.verbum.data

import com.example.verbum.domain.ActiveDomainPack
import com.example.verbum.model.Lesson
import com.example.verbum.model.LessonStatus
import com.example.verbum.model.MultipleChoiceQuestion
import com.example.verbum.model.PropheticUnit

/**
 * Repositório Oficial do Currículo Profético do Verbum 2.0.
 * Conteúdo compilado com rigor teológico das profecias de Daniel, Apocalipse e Escrituras Sagradas.
 */
class CurriculumRepository {

    companion object {
        const val DISCURSIVE_LAB_LESSON_ID = "discursive_lab"
    }

    fun getUnits(completedLessonIds: Set<String>): List<PropheticUnit> {
        val rawUnits = buildRawCurriculum()

        return rawUnits.mapIndexed { unitIndex, unit ->
            val updatedLessons = unit.lessons.mapIndexed { lessonIndex, lesson ->
                val isCompleted = completedLessonIds.contains(lesson.id)
                val status = when {
                    isCompleted -> LessonStatus.COMPLETED
                    unitIndex == 0 && lessonIndex == 0 -> LessonStatus.AVAILABLE
                    else -> {
                        val previousLesson = getPreviousLesson(rawUnits, unitIndex, lessonIndex)
                        if (previousLesson != null && completedLessonIds.contains(previousLesson.id)) {
                            LessonStatus.AVAILABLE
                        } else {
                            LessonStatus.LOCKED
                        }
                    }
                }
                lesson.copy(status = status, stars = if (isCompleted) 3 else 0)
            }
            unit.copy(lessons = updatedLessons)
        }
    }

    fun getLessonById(lessonId: String, completedLessonIds: Set<String>): Lesson? {
        if (lessonId == DISCURSIVE_LAB_LESSON_ID) {
            return buildDiscursiveLabLesson(completedLessonIds)
        }
        val allLessons = getUnits(completedLessonIds).flatMap { it.lessons }
        return allLessons.find { it.id == lessonId }
    }

    fun getActiveDomainPack() = ActiveDomainPack.current

    fun buildDiscursiveLabLesson(completedLessonIds: Set<String>): Lesson =
        ActiveDomainPack.current.buildLabLesson(
            isCompleted = completedLessonIds.contains(DISCURSIVE_LAB_LESSON_ID)
        )

    private fun getPreviousLesson(units: List<PropheticUnit>, unitIdx: Int, lessonIdx: Int): Lesson? {
        if (lessonIdx > 0) return units[unitIdx].lessons[lessonIdx - 1]
        if (unitIdx > 0) return units[unitIdx - 1].lessons.lastOrNull()
        return null
    }

    private fun buildRawCurriculum(): List<PropheticUnit> = listOf(
        buildDanielUnit(),
        ApocalipseCurriculumCatalog.buildUnit()
    )

    private fun buildDanielUnit(): PropheticUnit = PropheticUnit(
        id = "unidade_1_daniel",
        number = 1,
        title = "Unidade 1: Daniel",
        themeSubtitle = "Os Reinos da Terra e o Reino de Deus",
        colorHex = 0xFF58CC02,
        accentColorHex = 0xFF46A302,
        description = "Descubra a revelação dos impérios mundiais, a coragem na provação e o cronômetro cósmico de 2300 tardes e manhãs.",
        lessons = listOf(
            buildDaniel1Lesson(),
            buildDaniel2Lesson(),
            buildDaniel3Lesson()
        )
    )

    private fun buildDaniel1Lesson() = Lesson(
        id = "daniel_1",
        unitId = "unidade_1_daniel",
        order = 1,
        title = "A Estátua de Nabucodonosor",
        subtitle = "Daniel 2 - O Panorama dos Impérios",
        biblicalReference = "Daniel 2:31-45",
        iconEmoji = "🗿",
        xpReward = 60,
        gemsReward = 20,
        questions = listOf(
            MultipleChoiceQuestion(
                id = "d2_q1",
                prompt = "No sonho do rei Nabucodonosor interpretado por Daniel, qual metal da estátua representava o Império Babilônico?",
                biblicalReference = "Daniel 2:37-38",
                options = listOf("A cabeça de ouro puro", "O peito e braços de prata", "O ventre e coxas de bronze", "As pernas de ferro"),
                correctOptionIndex = 0,
                explanation = "Daniel declarou ao rei: 'Tu és a cabeça de ouro!' Babilônia governou com esplendor entre 605 e 539 a.C.",
                scriptureSnippet = "Tu, ó rei, és rei de reis... tu és a cabeça de ouro."
            ),
            MultipleChoiceQuestion(
                id = "d2_q3",
                prompt = "O que aconteceu com a grande estátua quando a pedra a atingiu nos pés de ferro e barro?",
                biblicalReference = "Daniel 2:34-35",
                options = listOf(
                    "Toda a estátua foi esmiuçada e o vento a levou como palha, enquanto a pedra encheu toda a terra",
                    "Apenas a cabeça permaneceu de pé para sempre",
                    "A estátua foi restaurada e reconstruída",
                    "A pedra virou pó perante os impérios"
                ),
                correctOptionIndex = 0,
                explanation = "Os reinos humanos foram totalmente pulverizados, e o Reino de Deus cresceu como uma grande montanha sobre toda a terra.",
                scriptureSnippet = "A pedra que feriu a estátua se tornou um grande monte e encheu toda a terra."
            )
        )
    )

    private fun buildDaniel2Lesson() = Lesson(
        id = "daniel_2",
        unitId = "unidade_1_daniel",
        order = 2,
        title = "A Fornalha Ardente",
        subtitle = "Daniel 3 - Lealdade em Chamas",
        biblicalReference = "Daniel 3:1-30",
        iconEmoji = "🔥",
        xpReward = 60,
        gemsReward = 20,
        questions = listOf(
            MultipleChoiceQuestion(
                id = "d3_q1",
                prompt = "Por que os jovens hebreus Sadraque, Mesaque e Abede-Nego recusaram prostrar-se perante a imagem de ouro na planície de Dura?",
                biblicalReference = "Daniel 3:16-18; Êxodo 20:3-5",
                options = listOf(
                    "Porque obedeciam ao 2º Mandamento contra a idolatria e sua lealdade pertencia unicamente a Deus",
                    "Porque achavam a música dos instrumentos desafinada",
                    "Porque tinham medo do calor do deserto",
                    "Porque o ouro da estátua era de baixa qualidade"
                ),
                correctOptionIndex = 0,
                explanation = "Os três hebreus preferiram a morte na fornalha a transgredir a Lei do Deus Todo-Poderoso adorando imagens.",
                scriptureSnippet = "Não serviremos a teus deuses nem adoraremos a imagem de ouro que levantaste."
            ),
            MultipleChoiceQuestion(
                id = "d3_q3",
                prompt = "Qual detalhe chamou a atenção de Nabucodonosor ao olhar estarrecido para dentro da fornalha ardente?",
                biblicalReference = "Daniel 3:24-25",
                options = listOf(
                    "Ele viu quatro homens soltos passeando no meio do fogo sem sofrer dano, e o quarto era semelhante ao Filho de Deus",
                    "Os três jovens haviam fugido por um túnel secreto",
                    "O fogo havia se apagado com água do céu",
                    "A fornalha se transformara em prata"
                ),
                correctOptionIndex = 0,
                explanation = "Cristo esteve presente fisicamente na provação de Seus servos leais, protegendo-os de todo o poder destruidor do fogo.",
                scriptureSnippet = "E o aspecto do quarto é semelhante ao Filho de Deus."
            )
        )
    )

    private fun buildDaniel3Lesson() = Lesson(
        id = "daniel_3",
        unitId = "unidade_1_daniel",
        order = 3,
        title = "As 2300 Tardes e Manhãs",
        subtitle = "Daniel 8 e 9 - O Cronômetro de Deus",
        biblicalReference = "Daniel 8:14; 9:24-27",
        iconEmoji = "⏳",
        xpReward = 80,
        gemsReward = 25,
        questions = listOf(
            MultipleChoiceQuestion(
                id = "d8_q1",
                prompt = "Qual é o ponto de partida cronológico das 2300 tardes e manhãs e das 70 semanas proféticas?",
                biblicalReference = "Daniel 9:25; Esdras 7",
                options = listOf(
                    "O decreto de Artaxerxes Longímano para restaurar e edificar Jerusalém em 457 a.C.",
                    "A queda de Babilônia diante de Ciro em 539 a.C.",
                    "O nascimento de Jesus em Belém",
                    "A destruição do templo por Tito em 70 d.C."
                ),
                correctOptionIndex = 0,
                explanation = "O 7º ano do reinado de Artaxerxes (outono de 457 a.C.) concedeu autonomia jurídica e política para a reconstrução de Jerusalém.",
                scriptureSnippet = "Sabe e entende: desde a saída da ordem para restaurar e para edificar Jerusalém, até ao Ungido, ao Príncipe..."
            ),
            MultipleChoiceQuestion(
                id = "d8_q3",
                prompt = "Conforme Daniel 9:26-27, o que aconteceria na metade da última semana profética das 70 semanas (em 31 d.C.)?",
                biblicalReference = "Daniel 9:27; Mateus 27:51",
                options = listOf(
                    "O Messias faria cessar o sacrifício e a oferta por meio de Sua morte na cruz",
                    "O templo seria transportado para os céus",
                    "O rei da Pérsia conquistaria o mundo",
                    "O dilúvio retornaria sobre a terra"
                ),
                correctOptionIndex = 0,
                explanation = "Com a morte vicária de Cristo na cruz na primavera de 31 d.C., o véu do templo se rasgou de alto a baixo.",
                scriptureSnippet = "Na metade da semana, fará cessar o sacrifício e a oferta de manjares."
            )
        )
    )
}
