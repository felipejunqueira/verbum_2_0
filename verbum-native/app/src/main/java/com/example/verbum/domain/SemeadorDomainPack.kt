package com.example.verbum.domain

import com.example.verbum.engine.GraphEdge
import com.example.verbum.engine.GraphNode
import com.example.verbum.engine.GraphPassage
import com.example.verbum.engine.KnowledgeGraphEngine
import com.example.verbum.model.DiscursiveQuestion
import com.example.verbum.model.Question
import com.example.verbum.model.TheologicalConcept

/**
 * Pacote de Domínio isolado para a Parábola do Semeador (Mateus 13:3-23).
 *
 * Contém exclusivamente as 4 proposições atômicas puras do Semeador (peso 2.5 cada),
 * a questão discursiva única do Laboratório, os 5 chips metamórficos do modo Raio-X
 * e o grafo de conhecimento fallback de 9 nós e 9 arestas.
 */
object SemeadorDomainPack : MicroWorldDomainPack {

    const val PACK_ID = "mateus_13_semeador"
    const val RUBRIC_ID = "mateus_13_semeador"
    const val QUESTION_ID = "mt13_semeador"

    override val packId: String = PACK_ID
    override val displayName: String = "Parábola do Semeador (Mateus 13:3-23)"
    override val subtitle: String = "Correção Neuro-Simbólica • Parábola do Semeador"
    override val databaseAssetName: String = "conhecimento.db"

    val MATEUS_13_SEMEADOR: List<TheologicalConcept> = listOf(
        TheologicalConcept(
            id = "semeador_beira_caminho",
            label = "Beira do Caminho: Aves Roubam a Semente",
            description = "Na beira do caminho, as aves (o maligno) roubam a semente (a Palavra) de quem não entende.",
            keywords = listOf("beira do caminho", "aves", "roubam", "semente"),
            synonyms = listOf("maligno", "palavra", "nao entende"),
            weight = 2.5f,
            atomicStatement = "Na beira do caminho, as aves (o maligno) roubam a semente (a Palavra) de quem não entende."
        ),
        TheologicalConcept(
            id = "semeador_solo_pedregoso",
            label = "Solo Pedregoso: Sem Raiz na Tribulação",
            description = "No solo pedregoso, a planta não tem raiz e seca com o sol, representando quem desiste na tribulação.",
            keywords = listOf("solo pedregoso", "raiz", "sol", "tribulacao"),
            synonyms = listOf("planta", "seca", "desiste"),
            weight = 2.5f,
            atomicStatement = "No solo pedregoso, a planta não tem raiz e seca com o sol, representando quem desiste na tribulação."
        ),
        TheologicalConcept(
            id = "semeador_espinhos",
            label = "Espinhos: Preocupações e Riquezas Sufocam",
            description = "Nos espinhos, as preocupações da vida e o engano das riquezas sufocam a Palavra e impedem o fruto.",
            keywords = listOf("espinhos", "preocupacoes", "riquezas", "sufocam"),
            synonyms = listOf("engano das riquezas", "palavra", "fruto"),
            weight = 2.5f,
            atomicStatement = "Nos espinhos, as preocupações da vida e o engano das riquezas sufocam a Palavra e impedem o fruto."
        ),
        TheologicalConcept(
            id = "semeador_boa_terra",
            label = "Boa Terra: Ouve, Compreende e Produz Fruto",
            description = "Na boa terra, quem ouve e compreende a Palavra persevera e produz muito fruto.",
            keywords = listOf("boa terra", "ouve", "compreende", "fruto"),
            synonyms = listOf("palavra", "persevera", "produz"),
            weight = 2.5f,
            atomicStatement = "Na boa terra, quem ouve e compreende a Palavra persevera e produz muito fruto."
        )
    )

    val SEMEADOR_RUBRIC: TheologicalRubric = TheologicalRubric(
        id = RUBRIC_ID,
        questionId = QUESTION_ID,
        title = "Parábola do Semeador",
        reference = "Mateus 13:3-23",
        graphTheme = "Mateus 13",
        concepts = MATEUS_13_SEMEADOR
    )

    override val rubrics: Map<String, TheologicalRubric> = mapOf(
        RUBRIC_ID to SEMEADOR_RUBRIC
    )

    val SEMEADOR_LAB_QUESTION: DiscursiveQuestion = DiscursiveQuestion(
        id = QUESTION_ID,
        prompt = "Explique a Parábola do Semeador e o significado de cada um dos quatro solos segundo Jesus (beira do caminho, solo pedregoso, espinhos e boa terra).",
        biblicalReference = "Mateus 13:3-23",
        theologicalContext = "Jesus compara a Palavra do Reino à semente lançada em quatro tipos de solo: beira do caminho (aves/maligno roubam de quem não entende), solo pedregoso (sem raiz, seca com o sol na tribulação), espinhos (preocupações da vida e engano das riquezas sufocam a Palavra) e boa terra (quem ouve, compreende, persevera e produz muito fruto).",
        referenceRubricId = RUBRIC_ID,
        rubricConcepts = MATEUS_13_SEMEADOR,
        sampleAnswer = "Na beira do caminho, as aves (o maligno) roubam a semente (a Palavra) de quem não entende. No solo pedregoso, a planta não tem raiz e seca com o sol, representando quem desiste na tribulação. Nos espinhos, as preocupações da vida e o engano das riquezas sufocam a Palavra e impedem o fruto. Na boa terra, quem ouve e compreende a Palavra persevera e produz muito fruto."
    )

    override val labQuestions: List<Question> = listOf(SEMEADOR_LAB_QUESTION)

    override val quickTestChipsByQuestionId: Map<String, List<QuickTestChip>> = mapOf(
        QUESTION_ID to listOf(
            QuickTestChip(
                label = "✅ Canônica",
                text = "Na beira do caminho, as aves (o maligno) roubam a semente (a Palavra) de quem não entende. No solo pedregoso, a planta não tem raiz e seca com o sol, representando quem desiste na tribulação. Nos espinhos, as preocupações da vida e o engano das riquezas sufocam a Palavra e impedem o fruto. Na boa terra, quem ouve e compreende a Palavra persevera e produz muito fruto."
            ),
            QuickTestChip(
                label = "🔀 Ordem Invertida",
                text = "Na boa terra, quem ouve e compreende a Palavra persevera e produz muito fruto. Nos espinhos, as preocupações da vida e o engano das riquezas sufocam a Palavra e impedem o fruto. No solo pedregoso, a planta não tem raiz e seca com o sol, representando quem desiste na tribulação. Na beira do caminho, as aves (o maligno) roubam a semente (a Palavra) de quem não entende."
            ),
            QuickTestChip(
                label = "🎭 Troca de Papéis",
                text = "Na beira do caminho, a semente persevera com raiz profunda e produz muito fruto. No solo pedregoso, as aves protegem a planta do sol para ela nunca secar. Nos espinhos, as preocupações e as riquezas alimentam a Palavra e aumentam a colheita. Na boa terra, o maligno rouba e sufoca a semente antes de brotar."
            ),
            QuickTestChip(
                label = "🚫 Negação Mínima",
                text = "Na beira do caminho, as aves (o maligno) roubam a semente (a Palavra) de quem não entende. No solo pedregoso, a planta não tem raiz e seca com o sol, representando quem desiste na tribulação. Nos espinhos, as preocupações da vida e o engano das riquezas sufocam a Palavra e impedem o fruto. Porém, na boa terra quem ouve a Palavra não persevera e não produz fruto nenhum."
            ),
            QuickTestChip(
                label = "💬 Paráfrase",
                text = "Alguns escutam a mensagem sem assimilar, e o inimigo logo arranca o ensinamento de seus corações. Outros acolhem o recado com entusiasmo raso, sem firmeza interior, e abandonam tudo quando surgem perseguições e crises. Há quem deixe a ansiedade cotidiana e a ambição material abafarem o crescimento espiritual até ficar estéril. Por fim, os receptivos que entendem de verdade permanecem firmes e geram uma colheita abundante."
            )
        )
    )

    /**
     * Grafo em memória exclusivo da Parábola do Semeador (9 nós • 9 arestas direcionadas).
     */
    override fun createFallbackGraph(): KnowledgeGraphEngine {
        val passage = GraphPassage(
            id = 1,
            reference = "Mateus 13:3-23",
            text = "Eis que o semeador saiu a semear. Uma parte da semente caiu à beira do caminho, e vieram as aves e a comeram; ouve a palavra e não a entende, e vem o maligno e arrebata o que foi semeado. Outra caiu em solo pedregoso, onde não havia muita terra; e, não tendo raiz, secou quando veio o sol, representando quem desiste na tribulação ou perseguição. Outra caiu entre espinhos, e os espinhos cresceram e a sufocaram; são os cuidados do mundo e o engano das riquezas que sufocam a palavra, tornando-a infrutífera. Mas a que caiu em boa terra é o que ouve e compreende a palavra, e dá fruto, produzindo a cem, a sessenta e a trinta por um."
        )
        val nodeList = listOf(
            GraphNode(1, "Semente", "SIMBOLO", listOf("semente", "palavra", "palavra de deus", "palavra do reino", "mensagem do reino", "evangelho", "semeador", "parabola do semeador")),
            GraphNode(2, "Beira_do_Caminho", "SOLO", listOf("beira do caminho", "caminho", "coração sem entendimento", "coracao sem entendimento", "coracao endurecido", "não entende", "nao entende")),
            GraphNode(3, "Aves", "AGENTE", listOf("aves", "pássaros", "passaros", "maligno", "inimigo", "diabo", "satanas")),
            GraphNode(4, "Solo_Pedregoso", "SOLO", listOf("solo pedregoso", "pedregoso", "pedregais", "pedras", "terreno pedregoso", "fé superficial", "fe superficial")),
            GraphNode(5, "Raiz", "CONCEITO", listOf("raiz", "raízes", "raizes", "profundidade", "firmeza")),
            GraphNode(6, "Sol", "AGENTE", listOf("sol", "calor", "tribulação", "tribulacao", "perseguição", "perseguicao", "provação", "provacao", "angustia")),
            GraphNode(7, "Espinhos", "SOLO", listOf("espinhos", "espinheiro", "preocupações", "preocupacoes", "cuidados do mundo", "riquezas", "engano das riquezas")),
            GraphNode(8, "Boa_Terra", "SOLO", listOf("boa terra", "terra boa", "solo fértil", "solo fertil", "terra fértil", "terra fertil", "bom solo", "ouve e compreende")),
            GraphNode(9, "Fruto", "CONCEITO", listOf("fruto", "frutos", "frutifica", "frutificar", "colheita", "perseverança", "perseveranca", "produz fruto", "cem por um"))
        )
        val edgeList = listOf(
            GraphEdge(1, 2, "CAI_EM", 1.0f, passageId = passage.id),
            GraphEdge(3, 2, "ROUBA_EM", 1.0f, passageId = passage.id),
            GraphEdge(1, 4, "CAI_EM", 1.0f, passageId = passage.id),
            GraphEdge(4, 5, "CARECE_DE", 1.0f, passageId = passage.id),
            GraphEdge(6, 4, "QUEIMA_EM", 1.0f, passageId = passage.id),
            GraphEdge(1, 7, "CAI_EM", 1.0f, passageId = passage.id),
            GraphEdge(7, 1, "SUFOCA_EM", 1.0f, passageId = passage.id),
            GraphEdge(1, 8, "CAI_EM", 1.0f, passageId = passage.id),
            GraphEdge(8, 9, "PRODUZ", 1.0f, passageId = passage.id)
        )
        return KnowledgeGraphEngine(
            nodes = nodeList.associateBy { it.id },
            adjacency = edgeList.groupBy { it.fromId },
            passages = mapOf(passage.id to passage)
        )
    }
}
