package com.example.verbum.data

import com.example.verbum.engine.TheologicalRubrics
import com.example.verbum.model.DiscursiveQuestion
import com.example.verbum.model.Lesson
import com.example.verbum.model.LessonStatus
import com.example.verbum.model.MultipleChoiceQuestion
import com.example.verbum.model.PropheticUnit

/**
 * Repositório Oficial do Currículo Profético do Verbum 2.0.
 * Conteúdo compilado e extraído com rigor teológico das profecias de Daniel e Apocalipse.
 */
class CurriculumRepository {

    fun getUnits(completedLessonIds: Set<String>): List<PropheticUnit> {
        val rawUnits = buildRawCurriculum()

        return rawUnits.mapIndexed { unitIndex, unit ->
            val updatedLessons = unit.lessons.mapIndexed { lessonIndex, lesson ->
                val isCompleted = completedLessonIds.contains(lesson.id)
                val status = when {
                    isCompleted -> LessonStatus.COMPLETED
                    // A primeira lição está sempre disponível ou se a lição anterior foi concluída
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
        val allLessons = getUnits(completedLessonIds).flatMap { it.lessons }
        return allLessons.find { it.id == lessonId }
    }

    private fun getPreviousLesson(units: List<PropheticUnit>, unitIdx: Int, lessonIdx: Int): Lesson? {
        if (lessonIdx > 0) {
            return units[unitIdx].lessons[lessonIdx - 1]
        }
        if (unitIdx > 0) {
            return units[unitIdx - 1].lessons.lastOrNull()
        }
        return null
    }

    private fun buildRawCurriculum(): List<PropheticUnit> {
        return listOf(
            // ==========================================
            // UNIDADE 1: PROFECIAS DE DANIEL
            // ==========================================
            PropheticUnit(
                id = "unidade_1_daniel",
                number = 1,
                title = "Unidade 1: Daniel",
                themeSubtitle = "Os Reinos da Terra e o Reino de Deus",
                colorHex = 0xFF58CC02, // Verde Duolingo
                accentColorHex = 0xFF46A302,
                description = "Descubra a revelação dos impérios mundiais, a coragem na provação e o cronômetro cósmico de 2300 tardes e manhãs.",
                lessons = listOf(
                    Lesson(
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
                                options = listOf(
                                    "A cabeça de ouro puro",
                                    "O peito e braços de prata",
                                    "O ventre e coxas de bronze",
                                    "As pernas de ferro"
                                ),
                                correctOptionIndex = 0,
                                explanation = "Daniel declarou ao rei: 'Tu és a cabeça de ouro!' Babilônia governou com esplendor incomparável entre 605 e 539 a.C.",
                                scriptureSnippet = "Tu, ó rei, és rei de reis... tu és a cabeça de ouro."
                            ),
                            DiscursiveQuestion(
                                id = "d2_q2",
                                prompt = "Explique a sucessão dos impérios representados pelos metais na estátua e o que simboliza a pedra cortada sem auxílio de mãos.",
                                biblicalReference = "Daniel 2:39-44",
                                theologicalContext = "A estátua prediz a história mundial: Babilônia (ouro), Média-Pérsia (prata), Grécia (bronze), Roma (ferro), a divisão da Europa (ferro e barro) e o Reino Eterno de Deus (a pedra).",
                                referenceRubricId = "daniel_2_estatua",
                                rubricConcepts = TheologicalRubrics.DANIEL_2_ESTATUA,
                                sampleAnswer = "A cabeça de ouro representa Babilônia; o peito de prata é a Média-Pérsia; o ventre de bronze simboliza a Grécia; as pernas de ferro indicam Roma; os pés de ferro e barro revelam as nações divididas da Europa. Por fim, a pedra cortada sem mãos simboliza o Reino Eterno de Cristo, que esmiúça todos os reinos humanos e subsistirá para sempre."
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
                    ),
                    Lesson(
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
                                sampleAnswer = "Os jovens afirmaram que o Deus deles podia livrá-los, mas mesmo se Ele não o fizesse, não se curvariam perante a imagem de ouro. Quando foram atirados nas chamas sete vezes mais aquecidas, o próprio Filho de Deus Se manifestou como o Quarto Homem na fornalha, desatando suas cordas e preservando suas vidas sem cheiro de fumaça."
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
                    ),
                    Lesson(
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
                                sampleAnswer = "Aplicando o princípio bíblico de um dia por um ano (Ezequiel 4:6), as 2300 tardes e manhãs representam 2300 anos literais. Iniciando em 457 a.C. com o decreto de Artaxerxes, a profecia atinge 1844 d.C. Nesse ano, iniciou-se a purificação do Santuário Celestial e o Juízo Investigativo pré-advento, quando Jesus Cristo entrou no Lugar Santíssimo como nosso Sumo Sacerdote."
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
                                explanation = "Com a morte vicária de Cristo na cruz na primavera de 31 d.C., o véu do templo se rasgou de alto a baixo, findando a necessidade de sacrifícios de animais.",
                                scriptureSnippet = "Na metade da semana, fará cessar o sacrifício e a oferta de manjares."
                            )
                        )
                    )
                )
            ),

            // ==========================================
            // UNIDADE 2: APOCALIPSE REVELADO
            // ==========================================
            PropheticUnit(
                id = "unidade_2_apocalipse",
                number = 2,
                title = "Unidade 2: Apocalipse",
                themeSubtitle = "A Vitória do Cordeiro e o Triunfo Final",
                colorHex = 0xFF1CB0F6, // Azul vibrante
                accentColorHex = 0xFF1899D6,
                description = "Mergulhe nas revelações que desvendam as sete igrejas, os selos cósmicos, o juízo no santuário e as glórias eternas da Nova Jerusalém.",
                lessons = listOf(
                    Lesson(
                        id = "apocalipse_1",
                        unitId = "unidade_2_apocalipse",
                        order = 4,
                        title = "As Sete Igrejas",
                        subtitle = "Apocalipse 2 e 3 - As Eras da Fé",
                        biblicalReference = "Apocalipse 2 e 3",
                        iconEmoji = "⛪",
                        xpReward = 70,
                        gemsReward = 20,
                        questions = listOf(
                            MultipleChoiceQuestion(
                                id = "ap_igrejas_q1",
                                prompt = "Qual das sete igrejas representava a pureza e fervor missionário da era apostólica primitiva, mas foi advertida por abandonar o primeiro amor?",
                                biblicalReference = "Apocalipse 2:1-4",
                                options = listOf(
                                    "Éfeso",
                                    "Laodiceia",
                                    "Sardes",
                                    "Pérgamo"
                                ),
                                correctOptionIndex = 0,
                                explanation = "Éfeso (o período dos apóstolos no 1º século) destacava-se pelo zelo doutrinário, mas precisava resgatar o fervor do primeiro amor por Jesus.",
                                scriptureSnippet = "Tenho, porém, contra ti que abandonaste o teu primeiro amor."
                            ),
                            DiscursiveQuestion(
                                id = "ap_igrejas_q2",
                                prompt = "Explique o panorama profético das sete igrejas na história e analise o conselho de Cristo à igreja de Laodiceia.",
                                biblicalReference = "Apocalipse 2 e 3; Apocalipse 3:14-20",
                                theologicalContext = "As cartas retratam 7 eras: Éfeso (apostólica), Esmirna (martírio romano), Pérgamo (compromisso), Tiatira (idade média), Sardes (reforma), Filadélfia (avivamento) e Laodiceia (mornidão final e o conselho de comprar ouro provado, vestes e colírio).",
                                referenceRubricId = "apocalipse_sete_igrejas",
                                rubricConcepts = TheologicalRubrics.APOCALIPSE_SETE_IGREJAS,
                                sampleAnswer = "As sete igrejas retratam eras sucessivas da igreja cristã: Éfeso representa o fervor apostólico; Esmirna, os mártires sob perseguição imperial; Pérgamo, a infiltração de concessões pagãs; Tiatira, a escuridão medieval; Sardes, a Reforma necessitada de vida; Filadélfia, o avivamento missionário de amor fraternal; e Laodiceia representa a igreja do tempo do fim. Para curar a mornidão e auto-suficiência de Laodiceia, Cristo aconselha comprar ouro provado no fogo (fé e amor), vestiduras brancas (justiça de Cristo) e colírio (discernimento espiritual do Espírito Santo)."
                            ),
                            MultipleChoiceQuestion(
                                id = "ap_igrejas_q3",
                                prompt = "O que Jesus declara estar fazendo à porta do coração em Sua mensagem à igreja de Laodiceia?",
                                biblicalReference = "Apocalipse 3:20",
                                options = listOf(
                                    "Eis que estou à porta e bato; se alguém ouvir a Minha voz e abrir, entrarei e cearei com ele",
                                    "Eis que trancarei a porta para que ninguém mais entre",
                                    "Eis que derrubarei a porta com tempestade de fogo",
                                    "Eis que envio guardas com espadas à porta"
                                ),
                                correctOptionIndex = 0,
                                explanation = "Cristo pacientemente aguarda a abertura voluntária do coração humano para uma comunhão íntima e transformadora.",
                                scriptureSnippet = "Eis que estou à porta e bato; se alguém ouvir a minha voz e abrir a porta, entrarei..."
                            )
                        )
                    ),
                    Lesson(
                        id = "apocalipse_2",
                        unitId = "unidade_2_apocalipse",
                        order = 5,
                        title = "Os Sete Selos",
                        subtitle = "Apocalipse 6 - Os Cavaleiros e os Abalos",
                        biblicalReference = "Apocalipse 6:1-17; 8:1",
                        iconEmoji = "📜",
                        xpReward = 75,
                        gemsReward = 20,
                        questions = listOf(
                            MultipleChoiceQuestion(
                                id = "ap_selos_q1",
                                prompt = "O que o Cavaleiro do Cavalo Branco montado com um arco e recebendo uma coroa retrata no primeiro selo?",
                                biblicalReference = "Apocalipse 6:2",
                                options = listOf(
                                    "A pregação pura e vitoriosa do evangelho pelos primeiros apóstolos",
                                    "A peste destruidora e calamidades agrícolas",
                                    "A apostasia papal da Idade Média",
                                    "A destruição final das nações gentílicas"
                                ),
                                correctOptionIndex = 0,
                                explanation = "O cavalo branco e o cavaleiro coroado representam o evangelho saindo imaculado, vencendo e para vencer na era do Novo Testamento.",
                                scriptureSnippet = "E vi, e eis um cavalo branco; e o que estava montado nele tinha um arco; e foi-lhe dada uma coroa, e saiu vencendo e para vencer."
                            ),
                            DiscursiveQuestion(
                                id = "ap_selos_q2",
                                prompt = "Descreva a progressão dos quatro cavaleiros do Apocalipse e os sinais cósmicos marcantes profetizados no sexto selo.",
                                biblicalReference = "Apocalipse 6:1-14",
                                theologicalContext = "Branco (pureza da fé), Vermelho (perseguição romana), Preto (fome da Palavra e comércio de doutrinas), Amarelo (morte espiritual e inquisição). O 6º selo anuncia o Terremoto de Lisboa (1755), o Dia Escuro (1780) e a Chuva de Meteoros (1833).",
                                referenceRubricId = "apocalipse_sete_selos",
                                rubricConcepts = TheologicalRubrics.APOCALIPSE_SETE_SELOS,
                                sampleAnswer = "Os cavaleiros mostram o evangelho em marcha: o Cavalo Branco representa a pureza apostólica vitoriosa; o Vermelho, a perseguição e sangue dos mártires; o Preto, a escuridão doutrinária e fome da Palavra de Deus; o Amarelo/Pálido, a supremacia da morte espiritual e perseguições. No sexto selo, sinais cósmicos extraordinários abalaram a terra: o grande Terremoto de Lisboa em 1755, o Dia Escuro e a Lua de Sangue em 1780, e a monumental Queda das Estrelas cadentes em 1833."
                            ),
                            MultipleChoiceQuestion(
                                id = "ap_selos_q3",
                                prompt = "Qual evento culminante e solene acompanha a abertura do Sétimo Selo em Apocalipse 8:1?",
                                biblicalReference = "Apocalipse 8:1; Mateus 25:31",
                                options = listOf(
                                    "Fez-se silêncio no céu por cerca de meia hora enquanto todos os anjos acompanham Cristo em Sua Segunda Vinda",
                                    "Caiu granizo misturado com ferro sobre o mar",
                                    "O sol brilhou sete vezes mais forte",
                                    "A terra girou ao contrário"
                                ),
                                correctOptionIndex = 0,
                                explanation = "O silêncio celestial ocorre porque as hostes angelicais descem com Jesus Cristo em glória para resgatar os santos salvos.",
                                scriptureSnippet = "Quando o Cordeiro abriu o sétimo selo, houve silêncio no céu cerca de meia hora."
                            )
                        )
                    ),
                    Lesson(
                        id = "apocalipse_3",
                        unitId = "unidade_2_apocalipse",
                        order = 6,
                        title = "O Santuário e o Juízo",
                        subtitle = "Apocalipse 11 e 14 - O Clamor dos Três Anjos",
                        biblicalReference = "Apocalipse 11:19; 14:6-12",
                        iconEmoji = "⚖️",
                        xpReward = 85,
                        gemsReward = 25,
                        questions = listOf(
                            MultipleChoiceQuestion(
                                id = "ap_juizo_q1",
                                prompt = "Quando o templo de Deus no céu se abriu em Apocalipse 11:19, o que foi visto com reverência em seu interior?",
                                biblicalReference = "Apocalipse 11:19",
                                options = listOf(
                                    "A Arca da Sua Aliança, revelando a perpetuidade dos Dez Mandamentos",
                                    "Uma mesa com pães celestiais",
                                    "Sete taças de prata cheias de mirra",
                                    "Um pergaminho queimado pelo fogo"
                                ),
                                correctOptionIndex = 0,
                                explanation = "A Arca do Concerto no Lugar Santíssimo contém as tábuas dos Dez Mandamentos, o padrão imutável do Juízo de Deus.",
                                scriptureSnippet = "Abriu-se, então, o santuário de Deus, que se acha no céu, e foi vista a arca da sua aliança no seu santuário..."
                            ),
                            DiscursiveQuestion(
                                id = "ap_juizo_q2",
                                prompt = "Explique a mensagem dos Três Anjos de Apocalipse 14:6-12 e o perfil do povo remanescente de Deus no fim dos tempos.",
                                biblicalReference = "Apocalipse 14:6-12",
                                theologicalContext = "1º Anjo: Evangelho eterno, hora do juízo e adoração ao Criador (Sábado). 2º Anjo: Queda da Babilônia mística. 3º Anjo: Advertência contra a marca da besta. O remanescente guarda os mandamentos de Deus e tem a fé de Jesus.",
                                referenceRubricId = "apocalipse_santuario_juizo",
                                rubricConcepts = TheologicalRubrics.APOCALIPSE_SANTUARIO_JUIZO,
                                sampleAnswer = "A Primeira Mensagem Angélica proclama o evangelho eterno, convoca à reverência a Deus pois é chegada a hora do Seu juízo, e convida a adorar Aquele que fez o céu, a terra e o mar (memorial do Sábado). A Segunda Mensagem anuncia a queda moral de Babilônia por embriagar as nações com suas falsas doutrinas. A Terceira Mensagem adverte severamente contra adorar a besta e receber sua marca de imposição humana. Por fim, Apocalipse 14:12 define o remanescente fiel: aqueles que guardam os Mandamentos de Deus e a Fé de Jesus."
                            ),
                            MultipleChoiceQuestion(
                                id = "ap_juizo_q3",
                                prompt = "Em Apocalipse 14:7, a ordem 'Adorai Aquele que fez o céu, a terra, o mar e as fontes das águas' faz referência direta a qual texto do Decálogo?",
                                biblicalReference = "Êxodo 20:8-11; Apocalipse 14:7",
                                options = listOf(
                                    "Ao Quarto Mandamento da Lei de Deus sobre a observância do Sábado como Memorial da Criação",
                                    "Ao mandamento contra o roubo",
                                    "À bênção de Arão sobre os sacerdotes",
                                    "Ao cântico triunfal de Moisés no Mar Vermelho"
                                ),
                                correctOptionIndex = 0,
                                explanation = "As próprias palavras do primeiro anjo ecoam com exatidão o mandamento do Sábado de Êxodo 20:11, restaurando o memorial da criação.",
                                scriptureSnippet = "Adorai aquele que fez o céu, e a terra, e o mar, e as fontes das águas."
                            )
                        )
                    ),
                    Lesson(
                        id = "apocalipse_4",
                        unitId = "unidade_2_apocalipse",
                        order = 7,
                        title = "A Nova Jerusalém",
                        subtitle = "Apocalipse 21 e 22 - O Lar Eterno dos Salvos",
                        biblicalReference = "Apocalipse 21 e 22",
                        iconEmoji = "💎",
                        xpReward = 100,
                        gemsReward = 30,
                        questions = listOf(
                            MultipleChoiceQuestion(
                                id = "ap_nj_q1",
                                prompt = "Conforme Apocalipse 22:1-2, o que flui majestosamente do trono de Deus e do Cordeiro pela praça da Nova Jerusalém?",
                                biblicalReference = "Apocalipse 22:1-2",
                                options = listOf(
                                    "O rio da água da vida, brilhante como cristal, e a árvore da vida com seus doze frutos",
                                    "Um grande oceano tempestuoso",
                                    "Muralhas intransponíveis de ferro escuro",
                                    "Um rio de prata derretida sem árvores ao redor"
                                ),
                                correctOptionIndex = 0,
                                explanation = "O rio cristalino da água da vida e a árvore da vida nutrem e deleitam os salvos pela eternidade afora.",
                                scriptureSnippet = "E mostrou-me o rio puro da água da vida, claro como cristal, que procedia do trono de Deus e do Cordeiro."
                            ),
                            DiscursiveQuestion(
                                id = "ap_nj_q2",
                                prompt = "Descreva a maravilhosa promessa de Apocalipse 21 sobre a habitação de Deus com o Seu povo e a completa erradicação do sofrimento.",
                                biblicalReference = "Apocalipse 21:1-5",
                                theologicalContext = "O tabernáculo de Deus estará com os homens; Ele habitará com eles; Deus enxugará toda lágrima; não haverá mais morte, luto, pranto nem dor, pois as primeiras coisas passaram.",
                                referenceRubricId = "apocalipse_nova_jerusalem",
                                rubricConcepts = TheologicalRubrics.APOCALIPSE_NOVA_JERUSALEM,
                                sampleAnswer = "A revelação assegura que o próprio tabernáculo de Deus estará com a humanidade redimida, e Ele habitará pessoalmente com Seu povo face a face. Deus enxugará dos olhos toda lágrima, e nunca mais haverá morte, luto, pranto ou dor, porque todas as antigas aflições do pecado passaram, restando apenas a plena comunhão e o perfeito paraíso renovado."
                            ),
                            MultipleChoiceQuestion(
                                id = "ap_nj_q3",
                                prompt = "Por que não há templo nem necessidade da luz do sol ou da lua na Nova Jerusalém, conforme Apocalipse 21:22-23?",
                                biblicalReference = "Apocalipse 21:22-23",
                                options = listOf(
                                    "Porque o Senhor Deus Todo-Poderoso e o Cordeiro são o seu templo, e a glória de Deus a ilumina",
                                    "Porque os habitantes preferem a escuridão total",
                                    "Porque a cidade foi construída no fundo do mar",
                                    "Porque tochas de fogo humano substituem o sol"
                                ),
                                correctOptionIndex = 0,
                                explanation = "A presença radiante e pessoal do Criador preenche toda a cidade santa com uma glória resplandecente inextinguível.",
                                scriptureSnippet = "Nela, não vi santuário, porque o seu santuário é o Senhor, o Deus Todo-Poderoso, e o Cordeiro."
                            )
                        )
                    )
                )
            )
        )
    }
}
