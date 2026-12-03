package com.example.verbum.domain

import com.example.verbum.engine.GraphEdge
import com.example.verbum.engine.GraphNode
import com.example.verbum.engine.GraphPassage
import com.example.verbum.engine.KnowledgeGraphEngine
import com.example.verbum.model.DiscursiveQuestion
import com.example.verbum.model.Question
import com.example.verbum.model.TheologicalConcept

/**
 * Pacote de Domínio padrão do Verbum 2.0: Parábola do Bom Samaritano (Lucas 10:25-37).
 *
 * Contém 4 questões discursivas progressivas, suas rubricas de proposições atômicas,
 * 4 chips metamórficos no modo Raio-X para cada questão (Canônica, Paráfrase Humana,
 * Troca de Papéis e Negação Mínima) e o grafo fallback de 10 nós, 9 arestas e 8 passagens.
 */
object BomSamaritanoDomainPack : MicroWorldDomainPack {

    const val PACK_ID = "lucas_10_bom_samaritano"

    const val Q1_ID = "lc10_visao_geral"
    const val Q2_ID = "lc10_contraste_reacoes"
    const val Q3_ID = "lc10_cuidado_hospedaria"
    const val Q4_ID = "lc10_licao_proximo"

    override val packId: String = PACK_ID
    override val displayName: String = "Parábola do Bom Samaritano (Lucas 10:25-37)"
    override val subtitle: String = "Correção Neuro-Simbólica • Bom Samaritano"
    override val databaseAssetName: String = "conhecimento.db"

    val CONCEPTS_Q1_VISAO_GERAL: List<TheologicalConcept> = listOf(
        TheologicalConcept(
            id = "lc10_q1_p1_assalto",
            label = "Viajante ferido por assaltantes na estrada",
            description = "Um viajante foi atacado e ferido por assaltantes na estrada de Jerusalém para Jericó.",
            keywords = listOf("assaltantes", "atacado", "ferido", "estrada", "jerusalem", "jerico"),
            synonyms = listOf("ladroes", "salteadores", "bandidos", "roubado", "espancado", "caminho"),
            weight = 2.5f,
            atomicStatement = "O viajante foi atacado e ferido por assaltantes na estrada."
        ),
        TheologicalConcept(
            id = "lc10_q1_p2_omissao_religiosos",
            label = "Sacerdote e levita ignoram o ferido",
            description = "O sacerdote e o levita viram o viajante ferido, mas o ignoraram e passaram direto.",
            keywords = listOf("sacerdote", "levita", "ignoraram", "passaram direto"),
            synonyms = listOf("nao ajudaram", "nao pararam", "outro lado", "passaram de largo", "omitiram"),
            weight = 2.5f,
            atomicStatement = "O sacerdote e o levita viram o viajante ferido, mas o ignoraram e passaram direto."
        ),
        TheologicalConcept(
            id = "lc10_q1_p3_compaixao_samaritano",
            label = "Samaritano cuida, leva à hospedaria e paga o hospedeiro",
            description = "O samaritano sentiu compaixão, cuidou do viajante, levou-o no jumento até a hospedaria e pagou o hospedeiro.",
            keywords = listOf("samaritano", "compaixao", "cuidou", "jumento", "hospedaria", "hospedeiro"),
            synonyms = listOf("oleo", "vinho", "estalagem", "pousada", "pagou", "denarios", "animal"),
            weight = 2.5f,
            atomicStatement = "O samaritano ajudou o viajante ferido e pagou a hospedaria."
        ),
        TheologicalConcept(
            id = "lc10_q1_p4_licao_proximo",
            label = "Lição moral: o próximo é quem age com misericórdia",
            description = "O samaritano exemplifica quem é o verdadeiro próximo ao agir com misericórdia.",
            keywords = listOf("proximo", "misericordia", "exemplo", "amor ao proximo"),
            synonyms = listOf("licao", "compaixao pratica", "verdadeiro proximo", "fazer o mesmo"),
            weight = 2.5f,
            atomicStatement = "O samaritano exemplifica quem é o verdadeiro próximo ao agir com misericórdia."
        )
    )

    val CONCEPTS_Q2_CONTRASTE_REACOES: List<TheologicalConcept> = listOf(
        TheologicalConcept(
            id = "lc10_q2_p1_sacerdote",
            label = "Sacerdote vê e passa pelo outro lado",
            description = "O sacerdote viu o viajante ferido na estrada, mas o ignorou e passou pelo outro lado.",
            keywords = listOf("sacerdote", "padre", "religioso", "ignorou", "outro lado"),
            synonyms = listOf("passou longe", "passou direto", "nao ajudou", "nao socorreu"),
            weight = 3.34f,
            atomicStatement = "O sacerdote ignorou o viajante ferido e não ajudou."
        ),
        TheologicalConcept(
            id = "lc10_q2_p2_levita",
            label = "Levita também passa direto sem ajudar",
            description = "O levita também viu o viajante ferido e passou direto sem ajudar.",
            keywords = listOf("levita", "passou direto", "sem ajudar"),
            synonyms = listOf("ignorou", "outro lado", "nao socorreu", "seguiu caminho"),
            weight = 3.33f,
            atomicStatement = "O levita também viu o viajante ferido e passou direto sem ajudar."
        ),
        TheologicalConcept(
            id = "lc10_q2_p3_samaritano",
            label = "Samaritano sente compaixão e para para cuidar",
            description = "O samaritano sentiu compaixão pelo viajante ferido e parou para cuidar dele.",
            keywords = listOf("samaritano", "compaixao", "parou", "cuidar"),
            synonyms = listOf("pena", "misericordia", "socorreu", "ajudou", "tratou", "aproximou"),
            weight = 3.33f,
            atomicStatement = "O samaritano sentiu compaixão pelo viajante ferido e cuidou dele."
        )
    )

    val CONCEPTS_Q3_CUIDADO_HOSPEDARIA: List<TheologicalConcept> = listOf(
        TheologicalConcept(
            id = "lc10_q3_p1_feridas_oleo_vinho",
            label = "Cuidou das feridas com óleo e vinho",
            description = "O samaritano cuidou das feridas do viajante com óleo e vinho.",
            keywords = listOf("feridas", "oleo", "vinho", "cuidou"),
            synonyms = listOf("azeite", "machucados", "tratou", "limpou", "atou", "enfaixou"),
            weight = 3.34f,
            atomicStatement = "O samaritano cuidou das feridas do viajante com óleo e vinho."
        ),
        TheologicalConcept(
            id = "lc10_q3_p2_jumento_hospedaria",
            label = "Colocou no jumento e levou à hospedaria",
            description = "O samaritano colocou o viajante em seu jumento e o levou até uma hospedaria.",
            keywords = listOf("jumento", "hospedaria", "levou", "colocou"),
            synonyms = listOf("animal", "montaria", "burro", "estalagem", "pousada", "transportou"),
            weight = 3.33f,
            atomicStatement = "O samaritano colocou o viajante em seu jumento e o levou até uma hospedaria."
        ),
        TheologicalConcept(
            id = "lc10_q3_p3_pagou_hospedeiro",
            label = "Pagou o hospedeiro e confiou os cuidados",
            description = "O samaritano pagou o hospedeiro e confiou a ele os cuidados do viajante.",
            keywords = listOf("pagou", "hospedeiro", "cuidados"),
            synonyms = listOf("dinheiro", "denarios", "dono da hospedaria", "dono da pousada", "estalajadeiro", "despesas"),
            weight = 3.33f,
            atomicStatement = "O samaritano pagou o hospedeiro e confiou a ele os cuidados do viajante."
        )
    )

    val CONCEPTS_Q4_LICAO_PROXIMO: List<TheologicalConcept> = listOf(
        TheologicalConcept(
            id = "lc10_q4_p1_pergunta_origem",
            label = "Pergunta inicial: quem é o nosso próximo?",
            description = "A parábola responde à pergunta sobre quem é o nosso próximo.",
            keywords = listOf("pergunta", "proximo"),
            synonyms = listOf("doutor da lei", "interprete da lei", "mestre da lei", "quem e o meu proximo", "vida eterna"),
            weight = 3.34f,
            atomicStatement = "A parábola responde à pergunta sobre quem é o nosso próximo."
        ),
        TheologicalConcept(
            id = "lc10_q4_p2_misericordia_pratica",
            label = "O próximo é quem demonstra misericórdia prática",
            description = "O próximo é quem demonstra misericórdia e compaixão prática pelo necessitado.",
            keywords = listOf("misericordia", "compaixao", "necessitado"),
            synonyms = listOf("ajuda pratica", "pratica o bem", "quem sofre"),
            weight = 3.33f,
            atomicStatement = "O próximo é quem demonstra misericórdia e compaixão prática pelo necessitado."
        ),
        TheologicalConcept(
            id = "lc10_q4_p3_exemplo_faze_o_mesmo",
            label = "Samaritano como exemplo e ordem: faze o mesmo",
            description = "O samaritano serve de exemplo de próximo e Jesus ordena fazer o mesmo.",
            keywords = listOf("samaritano", "exemplo", "fazer o mesmo", "jesus"),
            synonyms = listOf("modelo", "imitar", "vai e faze", "ordena", "manda"),
            weight = 3.33f,
            atomicStatement = "O samaritano serve de exemplo de próximo e Jesus ordena fazer o mesmo."
        )
    )

    val RUBRIC_Q1 = TheologicalRubric(
        id = Q1_ID,
        questionId = Q1_ID,
        title = "Visão Geral do Bom Samaritano",
        reference = "Lucas 10:25-37",
        graphTheme = "Lucas 10",
        concepts = CONCEPTS_Q1_VISAO_GERAL
    )

    val RUBRIC_Q2 = TheologicalRubric(
        id = Q2_ID,
        questionId = Q2_ID,
        title = "Contraste de Reações",
        reference = "Lucas 10:31-34",
        graphTheme = "Lucas 10",
        concepts = CONCEPTS_Q2_CONTRASTE_REACOES
    )

    val RUBRIC_Q3 = TheologicalRubric(
        id = Q3_ID,
        questionId = Q3_ID,
        title = "Cuidado Prático e Hospedaria",
        reference = "Lucas 10:34-35",
        graphTheme = "Lucas 10",
        concepts = CONCEPTS_Q3_CUIDADO_HOSPEDARIA
    )

    val RUBRIC_Q4 = TheologicalRubric(
        id = Q4_ID,
        questionId = Q4_ID,
        title = "Pergunta Inicial e Lição Moral",
        reference = "Lucas 10:25-29, 36-37",
        graphTheme = "Lucas 10",
        concepts = CONCEPTS_Q4_LICAO_PROXIMO
    )

    override val rubrics: Map<String, TheologicalRubric> = linkedMapOf(
        Q1_ID to RUBRIC_Q1,
        Q2_ID to RUBRIC_Q2,
        Q3_ID to RUBRIC_Q3,
        Q4_ID to RUBRIC_Q4
    )

    val QUESTION_1 = DiscursiveQuestion(
        id = Q1_ID,
        prompt = "Explique a Parábola do Bom Samaritano (Lucas 10:25-37): o que aconteceu com o viajante na estrada, como reagiram o sacerdote, o levita e o samaritano, e qual é a lição sobre quem é o próximo?",
        biblicalReference = "Lucas 10:25-37",
        theologicalContext = "Um viajante foi assaltado e ferido na estrada de Jerusalém para Jericó. Sacerdote e levita passaram direto sem ajudar. O samaritano sentiu compaixão, tratou suas feridas, levou-o no jumento à hospedaria e pagou o hospedeiro, exemplificando quem é o verdadeiro próximo.",
        referenceRubricId = Q1_ID,
        rubricConcepts = CONCEPTS_Q1_VISAO_GERAL,
        sampleAnswer = "Um viajante foi atacado e ferido por assaltantes na estrada de Jerusalém para Jericó. O sacerdote e o levita viram o viajante ferido, mas o ignoraram e passaram direto. O samaritano sentiu compaixão, cuidou do viajante, levou-o no jumento até a hospedaria e pagou o hospedeiro. O samaritano exemplifica quem é o verdadeiro próximo ao agir com misericórdia."
    )

    val QUESTION_2 = DiscursiveQuestion(
        id = Q2_ID,
        prompt = "Compare a reação do sacerdote e do levita com a reação do samaritano ao verem o viajante ferido.",
        biblicalReference = "Lucas 10:31-34",
        theologicalContext = "Contrastando religiosidade formal e compaixão prática: sacerdote e levita desviaram pelo outro lado, enquanto o samaritano aproximou-se com misericórdia.",
        referenceRubricId = Q2_ID,
        rubricConcepts = CONCEPTS_Q2_CONTRASTE_REACOES,
        sampleAnswer = "O sacerdote viu o viajante ferido na estrada, mas o ignorou e passou pelo outro lado. O levita também viu o viajante ferido e passou direto sem ajudar. Já o samaritano sentiu compaixão pelo viajante ferido e parou para cuidar dele."
    )

    val QUESTION_3 = DiscursiveQuestion(
        id = Q3_ID,
        prompt = "Quais ações práticas o samaritano realizou para socorrer o viajante depois de sentir compaixão?",
        biblicalReference = "Lucas 10:34-35",
        theologicalContext = "O samaritano atou as feridas com óleo e vinho, colocou o homem no próprio jumento, levou-o a uma hospedaria e pagou o hospedeiro para continuar cuidando dele.",
        referenceRubricId = Q3_ID,
        rubricConcepts = CONCEPTS_Q3_CUIDADO_HOSPEDARIA,
        sampleAnswer = "O samaritano cuidou das feridas do viajante com óleo e vinho. Depois colocou o viajante em seu jumento e o levou até uma hospedaria. Lá, pagou o hospedeiro e confiou a ele os cuidados do viajante."
    )

    val QUESTION_4 = DiscursiveQuestion(
        id = Q4_ID,
        prompt = "Qual foi a pergunta que originou a parábola e qual é a lição moral final de Jesus sobre quem é o próximo?",
        biblicalReference = "Lucas 10:25-29, 36-37",
        theologicalContext = "Um intérprete da lei perguntou 'Quem é o meu próximo?'. Jesus conclui que o verdadeiro próximo é quem usa de misericórdia prática como o samaritano e ordena 'Vai e faze tu o mesmo'.",
        referenceRubricId = Q4_ID,
        rubricConcepts = CONCEPTS_Q4_LICAO_PROXIMO,
        sampleAnswer = "A parábola responde à pergunta sobre quem é o nosso próximo. A lição é que o próximo é quem demonstra misericórdia e compaixão prática pelo necessitado. Assim, o samaritano serve de exemplo de próximo e Jesus ordena fazer o mesmo."
    )

    override val labQuestions: List<Question> = listOf(
        QUESTION_1,
        QUESTION_2,
        QUESTION_3,
        QUESTION_4
    )

    override val quickTestChipsByQuestionId: Map<String, List<QuickTestChip>> = mapOf(
        Q1_ID to listOf(
            QuickTestChip(
                label = "✅ Canônica",
                text = QUESTION_1.sampleAnswer
            ),
            QuickTestChip(
                label = "💬 Paráfrase Humana",
                text = "Um homem que descia de Jerusalém para Jericó foi assaltado e deixado machucado no caminho. Um sacerdote e um levita passaram, olharam para ele e não fizeram nada para ajudar. Já um samaritano sentiu compaixão, tratou suas feridas, colocou o homem em seu animal, levou até uma pousada e pagou a conta ao dono. Jesus ensinou que o verdadeiro próximo é quem demonstra amor e misericórdia na prática."
            ),
            QuickTestChip(
                label = "🎭 Troca de Papéis",
                text = "Na estrada de Jerusalém para Jericó, os assaltantes protegeram e ajudaram o viajante. O sacerdote e o levita sentiram compaixão, cuidaram das feridas e pagaram o hospedeiro da hospedaria. Já o samaritano ignorou o viajante e não demonstrou misericórdia alguma."
            ),
            QuickTestChip(
                label = "🚫 Negação Mínima",
                text = "Um viajante foi atacado e ferido por assaltantes na estrada de Jerusalém para Jericó. O sacerdote e o levita viram o viajante ferido, mas o ignoraram e passaram direto. O samaritano sentiu compaixão, cuidou do viajante, levou-o no jumento até a hospedaria e pagou o hospedeiro. Porém o samaritano não é exemplo de próximo e não devemos agir com misericórdia."
            )
        ),
        Q2_ID to listOf(
            QuickTestChip(
                label = "✅ Canônica",
                text = QUESTION_2.sampleAnswer
            ),
            QuickTestChip(
                label = "💬 Paráfrase Humana",
                text = "O sacerdote passou longe sem socorrer o homem caído, e o levita fez a mesma coisa seguindo seu caminho sem ajudar. Em contraste, o samaritano ficou com pena do ferido, aproximou-se e cuidou dele."
            ),
            QuickTestChip(
                label = "🎭 Troca de Papéis",
                text = "O sacerdote sentiu compaixão e parou para cuidar do viajante ferido. O levita também ajudou e socorreu o homem na estrada. Já o samaritano ignorou o viajante ferido e passou pelo outro lado sem ajudar."
            ),
            QuickTestChip(
                label = "🚫 Negação Mínima",
                text = "O sacerdote viu o viajante ferido na estrada, mas o ignorou e passou pelo outro lado. O levita também viu o viajante ferido e passou direto sem ajudar. Porém o samaritano não sentiu compaixão e não parou para cuidar dele."
            )
        ),
        Q3_ID to listOf(
            QuickTestChip(
                label = "✅ Canônica",
                text = QUESTION_3.sampleAnswer
            ),
            QuickTestChip(
                label = "💬 Paráfrase Humana",
                text = "Ele limpou e tratou os machucados do homem usando azeite e vinho. Em seguida, botou o ferido no próprio animal e o transportou para uma pousada. Por fim, entregou dinheiro ao dono da estalagem pedindo que cuidasse dele."
            ),
            QuickTestChip(
                label = "🎭 Troca de Papéis",
                text = "O samaritano não tratou as feridas com óleo nem vinho, deixou o viajante jogado na estrada sem colocá-lo no jumento e recusou-se a pagar o hospedeiro da estalagem."
            ),
            QuickTestChip(
                label = "🚫 Negação Mínima",
                text = "O samaritano cuidou das feridas do viajante com óleo e vinho. Depois colocou o viajante em seu jumento e o levou até uma hospedaria. Porém ele não pagou o hospedeiro nem confiou os cuidados a ele."
            )
        ),
        Q4_ID to listOf(
            QuickTestChip(
                label = "✅ Canônica",
                text = QUESTION_4.sampleAnswer
            ),
            QuickTestChip(
                label = "💬 Paráfrase Humana",
                text = "Tudo começou quando um mestre da lei perguntou quem era o seu próximo. Jesus mostrou que próximo é qualquer pessoa que pratica o bem e tem misericórdia de quem sofre. Por isso, o samaritano é o modelo que devemos imitar agindo da mesma forma."
            ),
            QuickTestChip(
                label = "🎭 Troca de Papéis",
                text = "A parábola não responde sobre quem é o próximo, mas sobre riquezas. Jesus ensinou que o próximo é apenas quem pertence à mesma religião sem precisar ter misericórdia, apontando o sacerdote como exemplo que devemos imitar."
            ),
            QuickTestChip(
                label = "🚫 Negação Mínima",
                text = "A parábola responde à pergunta sobre quem é o nosso próximo. O próximo é quem demonstra misericórdia e compaixão prática pelo necessitado. Porém o samaritano não serve de exemplo de próximo e Jesus não manda fazer o mesmo."
            )
        )
    )

    /**
     * Grafo em memória fallback da Parábola do Bom Samaritano:
     * exatos 10 nós, 9 arestas direcionadas e 8 passagens granulares (Lucas 10:25-37).
     */
    override fun createFallbackGraph(): KnowledgeGraphEngine {
        val passageList = listOf(
            GraphPassage(
                id = 1,
                reference = "Lucas 10:25-29",
                text = "Um intérprete da lei perguntou a Jesus o que fazer para herdar a vida eterna e, querendo justificar-se, perguntou: Quem é o meu próximo? Um viajante descia pelo caminho de Jerusalém para Jericó."
            ),
            GraphPassage(
                id = 2,
                reference = "Lucas 10:30",
                text = "Descendo de Jerusalém para Jericó, o viajante caiu nas mãos de assaltantes, que o despojaram, espancaram e feriram, deixando-o quase morto à beira da estrada."
            ),
            GraphPassage(
                id = 3,
                reference = "Lucas 10:31",
                text = "Por acaso descia pela mesma estrada um sacerdote; ao ver o viajante ferido, passou pelo outro lado e o ignorou."
            ),
            GraphPassage(
                id = 4,
                reference = "Lucas 10:32",
                text = "Semelhantemente, um levita chegou ao lugar, viu o viajante ferido, mas também passou direto pelo outro lado sem ajudar."
            ),
            GraphPassage(
                id = 5,
                reference = "Lucas 10:33-34a",
                text = "Mas um samaritano, que seguia viagem, aproximou-se ao vê-lo, sentiu profunda compaixão, atou-lhe as feridas derramando óleo e vinho e cuidou dele."
            ),
            GraphPassage(
                id = 6,
                reference = "Lucas 10:34b",
                text = "Em seguida, o samaritano colocou o viajante ferido em seu próprio jumento e o levou até uma hospedaria para cuidar dele."
            ),
            GraphPassage(
                id = 7,
                reference = "Lucas 10:35",
                text = "No dia seguinte, o samaritano entregou dois denários ao hospedeiro, pagando as despesas e confiando a ele os cuidados do viajante até o seu retorno."
            ),
            GraphPassage(
                id = 8,
                reference = "Lucas 10:36-37",
                text = "Jesus perguntou qual dos três foi o próximo do homem assaltado; responderam que foi o que usou de misericórdia, e Jesus ordenou: Vai e faze tu o mesmo."
            )
        )

        val nodeList = listOf(
            GraphNode(
                id = 1,
                name = "Viajante",
                type = "PERSONAGEM",
                aliases = listOf("viajante", "homem", "ferido", "vitima", "vítima", "homem ferido", "semimorto", "homem assaltado", "necessitado")
            ),
            GraphNode(
                id = 2,
                name = "Estrada",
                type = "LUGAR",
                aliases = listOf("estrada", "estrada jerusalem a jerico", "jerusalem a jerico", "jerusalém a jericó", "jerusalem para jerico", "jerusalém para jericó", "caminho", "caminho de jerico", "jerusalem", "jerico", "jericó")
            ),
            GraphNode(
                id = 3,
                name = "Assaltantes",
                type = "AGENTE",
                aliases = listOf("assaltantes", "assaltante", "ladroes", "ladrões", "ladrao", "salteadores", "salteador", "bandidos", "bandido", "criminosos", "assalto", "roubaram")
            ),
            GraphNode(
                id = 4,
                name = "Sacerdote",
                type = "PERSONAGEM",
                aliases = listOf("sacerdote", "padre", "lider religioso", "líder religioso", "religioso")
            ),
            GraphNode(
                id = 5,
                name = "Levita",
                type = "PERSONAGEM",
                aliases = listOf("levita", "auxiliar do templo", "servo do templo")
            ),
            GraphNode(
                id = 6,
                name = "Samaritano",
                type = "PERSONAGEM",
                aliases = listOf("samaritano", "bom samaritano", "estrangeiro", "viajante de samaria")
            ),
            GraphNode(
                id = 7,
                name = "Jumento",
                type = "MEIO",
                aliases = listOf("jumento", "animal", "cavalgadura", "montaria", "burro")
            ),
            GraphNode(
                id = 8,
                name = "Hospedaria",
                type = "LUGAR",
                aliases = listOf("hospedaria", "estalagem", "pousada", "abrigo", "albergue")
            ),
            GraphNode(
                id = 9,
                name = "Hospedeiro",
                type = "PERSONAGEM",
                aliases = listOf("hospedeiro", "dono da hospedaria", "estalajadeiro", "dono da pousada", "dono da estalagem")
            ),
            GraphNode(
                id = 10,
                name = "Proximo",
                type = "CONCEITO",
                aliases = listOf("proximo", "próximo", "licao moral", "lição moral", "misericordia", "misericórdia", "amor ao proximo", "amor ao próximo", "compaixao pratica", "compaixão prática", "compaixao", "compaixão", "quem e o meu proximo")
            )
        )

        val edgeList = listOf(
            GraphEdge(1, 2, "PERCORRE", 1.0f, passageId = 2),
            GraphEdge(3, 1, "ATACA_E_FERE", 1.0f, passageId = 2),
            GraphEdge(4, 1, "VE_E_IGNORA", 1.0f, passageId = 3),
            GraphEdge(5, 1, "VE_E_IGNORA", 1.0f, passageId = 4),
            GraphEdge(6, 1, "SENTE_COMPAIXAO_E_CUIDA_DE", 1.0f, passageId = 5),
            GraphEdge(6, 7, "COLOCA_VIAJANTE_NO", 1.0f, passageId = 6),
            GraphEdge(6, 8, "LEVA_VIAJANTE_ATE", 1.0f, passageId = 6),
            GraphEdge(6, 9, "PAGA_E_CONFIA_CUIDADOS_AO", 1.0f, passageId = 7),
            GraphEdge(6, 10, "EXEMPLIFICA_CONCEITO_DE", 1.0f, passageId = 8)
        )

        return KnowledgeGraphEngine(
            nodes = nodeList.associateBy { it.id },
            adjacency = edgeList.groupBy { it.fromId },
            passages = passageList.associateBy { it.id }
        )
    }
}
