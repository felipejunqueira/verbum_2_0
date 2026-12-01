package com.example.verbum.data

import com.example.verbum.engine.TheologicalRubrics
import com.example.verbum.model.DiscursiveQuestion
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

    fun buildDiscursiveLabLesson(completedLessonIds: Set<String>): Lesson {
        val semeadorQuestion = DiscursiveQuestion(
            id = "mt13_semeador",
            prompt = "Explique a Parábola do Semeador e o significado de cada um dos quatro solos segundo Jesus (beira do caminho, solo pedregoso, espinhos e boa terra).",
            biblicalReference = "Mateus 13:3-23",
            theologicalContext = "Jesus compara a Palavra do Reino à semente lançada em quatro tipos de solo: beira do caminho (aves/maligno roubam de quem não entende), solo pedregoso (sem raiz, seca com o sol na tribulação), espinhos (preocupações da vida e engano das riquezas sufocam a Palavra) e boa terra (quem ouve, compreende, persevera e produz muito fruto).",
            referenceRubricId = "mateus_13_semeador",
            rubricConcepts = TheologicalRubrics.MATEUS_13_SEMEADOR,
            sampleAnswer = "Na beira do caminho, as aves (o maligno) roubam a semente (a Palavra) de quem não entende. No solo pedregoso, a planta não tem raiz e seca com o sol, representando quem desiste na tribulação. Nos espinhos, as preocupações da vida e o engano das riquezas sufocam a Palavra e impedem o fruto. Na boa terra, quem ouve e compreende a Palavra persevera e produz muito fruto."
        )
        val allDiscursive = listOf(semeadorQuestion) + buildRawCurriculum()
            .flatMap { it.lessons }
            .flatMap { it.questions }
            .filterIsInstance<DiscursiveQuestion>()
        return Lesson(
            id = DISCURSIVE_LAB_LESSON_ID,
            unitId = "laboratorio_discursivo",
            order = 0,
            title = "Laboratório Discursivo",
            subtitle = "Correção Neuro-Simbólica (Cross-Encoder NLI + Grafo)",
            biblicalReference = "Mateus 13, Daniel, Gênesis, Êxodo e Apocalipse",
            iconEmoji = "🧠",
            status = if (completedLessonIds.contains(DISCURSIVE_LAB_LESSON_ID)) LessonStatus.COMPLETED else LessonStatus.AVAILABLE,
            stars = if (completedLessonIds.contains(DISCURSIVE_LAB_LESSON_ID)) 3 else 0,
            xpReward = 100,
            gemsReward = 35,
            questions = allDiscursive
        )
    }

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
            DiscursiveQuestion(
                id = "d2_q2",
                prompt = "Explique a sucessão dos impérios representados pelos metais na estátua e o que simboliza a pedra cortada sem auxílio de mãos.",
                biblicalReference = "Daniel 2:39-44",
                theologicalContext = "A estátua prediz a história mundial: Babilônia (ouro), Média-Pérsia (prata), Grécia (bronze), Roma (ferro), a divisão da Europa (ferro e barro) e o Reino Eterno de Deus (a pedra).",
                referenceRubricId = "daniel_2_estatua",
                rubricConcepts = TheologicalRubrics.DANIEL_2_ESTATUA,
                sampleAnswer = "A cabeça de ouro representa Babilônia; o peito de prata é a Média-Pérsia; o ventre de bronze simboliza a Grécia; as pernas de ferro indicam Roma; os pés de ferro e barro revelam as nações divididas da Europa. A pedra cortada sem mãos simboliza o Reino Eterno de Cristo."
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
            ),
            DiscursiveQuestion(
                id = "d2_diluvio_q4",
                prompt = "Assim como Deus julga os impérios em Daniel, por que Ele enviou o Dilúvio nos dias de Noé em Gênesis 6–9 e qual sinal selou Sua aliança?",
                biblicalReference = "Gênesis 6:5-14; 9:13-15",
                theologicalContext = "A corrupção e violência generalizadas trouxeram o juízo do dilúvio; Noé obedeceu construindo a arca, oito pessoas e animais foram salvos e o arco-íris selou a aliança divina.",
                referenceRubricId = "genesis_6_diluvio",
                rubricConcepts = TheologicalRubrics.GENESIS_6_DILUVIO,
                sampleAnswer = "A maldade e a violência corromperam a humanidade, trazendo o juízo das águas do dilúvio. Noé foi obediente e construiu a arca de madeira de gofer, onde oito pessoas e os animais foram salvos; depois Deus pôs o arco-íris nas nuvens como sinal da aliança."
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
            DiscursiveQuestion(
                id = "d3_q2",
                prompt = "Descreva a resposta de fé inabalável dos três jovens ao rei Nabucodonosor e como Deus Se manifestou dentro da fornalha.",
                biblicalReference = "Daniel 3:17-25",
                theologicalContext = "Eles declararam que Deus podia livrá-los, mas mesmo se não livrasse, não adorariam a estátua. Na fornalha, um Quarto Homem, semelhante ao Filho de Deus, caminhava com eles.",
                referenceRubricId = "daniel_3_fornalha",
                rubricConcepts = TheologicalRubrics.DANIEL_3_FORNALHA,
                sampleAnswer = "Os jovens afirmaram que o Deus deles podia livrá-los, mas mesmo se Ele não o fizesse, não adorariam a imagem de ouro. Na fornalha, o Filho de Deus Se manifestou como o Quarto Homem, soltando suas cordas e preservando suas vidas sem dano."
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
            DiscursiveQuestion(
                id = "d8_q2",
                prompt = "Explique a aplicação do princípio dia-ano às 2300 tardes e manhãs e o que ocorreu no santuário celestial no término da profecia em 1844.",
                biblicalReference = "Daniel 8:14; Ezequiel 4:6; Hebreus 9",
                theologicalContext = "Pelo princípio profético dia-ano (1 dia profético = 1 ano literal), os 2300 dias estendem-se de 457 a.C. até 1844 d.C., quando Cristo entrou no Santo dos Santos para purificar o santuário e iniciar o Juízo Investigativo.",
                referenceRubricId = "daniel_8_2300_dias",
                rubricConcepts = TheologicalRubrics.DANIEL_8_9_2300_DIAS,
                sampleAnswer = "Aplicando o princípio bíblico de um dia por um ano (Ezequiel 4:6), as 2300 tardes e manhãs equivalem a 2300 anos literais de 457 a.C. a 1844 d.C., quando Cristo iniciou a purificação do Santuário Celestial e o Juízo Investigativo no Lugar Santíssimo."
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
