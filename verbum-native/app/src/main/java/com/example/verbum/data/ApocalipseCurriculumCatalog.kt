package com.example.verbum.data

import com.example.verbum.model.Lesson
import com.example.verbum.model.MultipleChoiceQuestion
import com.example.verbum.model.PropheticUnit

/**
 * Catálogo da Unidade 2 (Apocalipse) do Currículo Profético do Verbum 2.0.
 * Extraído para manter cada arquivo abaixo de 300 linhas conforme MANUAL.md.
 */
internal object ApocalipseCurriculumCatalog {

    fun buildUnit(): PropheticUnit = PropheticUnit(
        id = "unidade_2_apocalipse",
        number = 2,
        title = "Unidade 2: Apocalipse",
        themeSubtitle = "A Vitória do Cordeiro e o Triunfo Final",
        colorHex = 0xFF1CB0F6,
        accentColorHex = 0xFF1899D6,
        description = "Mergulhe nas revelações que desvendam as sete igrejas, os selos cósmicos, o juízo no santuário e as glórias eternas da Nova Jerusalém.",
        lessons = listOf(
            buildSeteIgrejasLesson(),
            buildSeteSelosLesson(),
            buildSantuarioJuizoLesson(),
            buildNovaJerusalemLesson()
        )
    )

    private fun buildSeteIgrejasLesson() = Lesson(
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
                options = listOf("Éfeso", "Laodiceia", "Sardes", "Pérgamo"),
                correctOptionIndex = 0,
                explanation = "Éfeso (o período dos apóstolos no 1º século) destacava-se pelo zelo doutrinário, mas precisava resgatar o fervor do primeiro amor por Jesus.",
                scriptureSnippet = "Tenho, porém, contra ti que abandonaste o teu primeiro amor."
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
    )

    private fun buildSeteSelosLesson() = Lesson(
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
    )

    private fun buildSantuarioJuizoLesson() = Lesson(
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
    )

    private fun buildNovaJerusalemLesson() = Lesson(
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
}
