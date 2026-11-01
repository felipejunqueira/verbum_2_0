package com.example.verbum.engine

import com.example.verbum.model.TheologicalConcept

/**
 * Rubricas Teológicas oficiais fundamentadas no acervo histórico-profético
 * de Daniel e Apocalipse do Verbum.
 */
object TheologicalRubrics {

    val DANIEL_2_ESTATUA = listOf(
        TheologicalConcept(
            id = "ouro_babilonia",
            label = "Cabeça de Ouro = Império Babilônico",
            description = "Identifica a cabeça de ouro como Nabucodonosor e o Império de Babilônia (605-539 a.C.).",
            keywords = listOf("ouro", "babilonia", "babilônia", "nabucodonosor"),
            synonyms = listOf("imperio babilonico", "cabeça de ouro", "primeiro reino"),
            negations = listOf("nao era babilonia", "nunca foi ouro")
        ),
        TheologicalConcept(
            id = "metais_imperios_sucessivos",
            label = "Sucessão dos Impérios (Prata, Bronze e Ferro)",
            description = "Menciona os reinos subsequentes: Média-Pérsia (prata), Grécia (bronze) e Roma (ferro).",
            keywords = listOf("prata", "bronze", "ferro", "media persia", "grecia", "roma"),
            synonyms = listOf("persas", "medo-persia", "alexandre", "romanos", "imperio romano")
        ),
        TheologicalConcept(
            id = "pes_divisao_europa",
            label = "Pés de Ferro e Barro = Europa Dividida",
            description = "Explica que o ferro e o barro representam reinos divididos e frágeis que não se fundem.",
            keywords = listOf("barro", "ferro e barro", "divisao", "divisão", "europa"),
            synonyms = listOf("reinos divididos", "pes da estatua", "pes misturados")
        ),
        TheologicalConcept(
            id = "pedra_reino_deus",
            label = "Pedra Sem Mãos = Reino Eterno de Deus",
            description = "Compreende que a pedra simboliza a intervenção soberana de Cristo estabelecendo Seu Reino Eterno.",
            keywords = listOf("pedra", "reino de deus", "reino eterno", "cristo", "jesus"),
            synonyms = listOf("segunda vinda", "rocha", "destroi a estatua", "pedra cortada sem maos")
        )
    )

    val DANIEL_3_FORNALHA = listOf(
        TheologicalConcept(
            id = "lealdade_inabalavel",
            label = "Lealdade Incondicional a Deus",
            description = "Destaca a coragem de Sadraque, Mesaque e Abede-Nego em obedecer a Deus acima de decretos humanos.",
            keywords = listOf("fidelidade", "lealdade", "obedecer a deus", "coragem", "sadraque"),
            synonyms = listOf("mesaque", "abede nego", "tres jovens", "permaneceram fieis")
        ),
        TheologicalConcept(
            id = "recusa_idolatria",
            label = "Recusa à Adoração da Imagem de Ouro",
            description = "Reconhece a recusa de prostrar-se perante a estátua como obediência ao 2º Mandamento.",
            keywords = listOf("idolatria", "estatua de ouro", "prostrar", "imagem", "mandamento"),
            synonyms = listOf("nao se curvaram", "recusaram adorar", "nao adorar outros deuses")
        ),
        TheologicalConcept(
            id = "quarto_homem_presenca",
            label = "A Presença de Cristo (O Quarto Homem)",
            description = "Identifica o Quarto Homem na fornalha como o próprio Filho de Deus ao lado de Seus servos.",
            keywords = listOf("quarto homem", "filho de deus", "cristo", "jesus", "presenca de deus"),
            synonyms = listOf("anjo do senhor", "caminhava no fogo", "quarto ser")
        ),
        TheologicalConcept(
            id = "livramento_divino",
            label = "Livramento Soberano das Chamas",
            description = "Ressalta que o fogo apenas queimou as amarras e Deus os preservou intactos.",
            keywords = listOf("livramento", "salvou", "fogo nao queimou", "intactos", "libertos"),
            synonyms = listOf("livrou da fornalha", "sem cheiro de fumaca", "milagre")
        )
    )

    val DANIEL_8_9_2300_DIAS = listOf(
        TheologicalConcept(
            id = "decreto_457ac",
            label = "Ponto de Partida: Decreto de 457 a.C.",
            description = "Identifica o 7º ano do rei Artaxerxes Longímano com o decreto de restauração de Jerusalém.",
            keywords = listOf("457", "artaxerxes", "decreto", "restauracao", "jerusalem"),
            synonyms = listOf("457 a.c", "inicio da profecia", "decreto para restaurar")
        ),
        TheologicalConcept(
            id = "principio_dia_ano",
            label = "Princípio Profético Dia-Ano (Ez 4:6, Nm 14:34)",
            description = "Compreende que 2300 tardes e manhãs proféticas equivalem a 2300 anos literais na história.",
            keywords = listOf("dia ano", "2300 anos", "dia por ano", "tardes e manhas"),
            synonyms = listOf("anos literais", "tempo profetico", "principio biblico")
        ),
        TheologicalConcept(
            id = "setenta_semanas_messias",
            label = "As 70 Semanas Cortadas e a Cruz (27 e 31 d.C.)",
            description = "Explica que as primeiras 70 semanas (490 anos) apontavam para o Batismo e Crucificação de Cristo.",
            keywords = listOf("70 semanas", "batismo", "cruz", "messias", "31 dc", "27 dc"),
            synonyms = listOf("morte de cristo", "sacrificio", "confirmou a alianca", "cortadas")
        ),
        TheologicalConcept(
            id = "juizo_1844_santuario",
            label = "Purificação do Santuário e Juízo em 1844",
            description = "Indica que o término em 1844 d.C. marca o Juízo Investigativo no Santuário Celestial (Antítipo do Yom Kippur).",
            keywords = listOf("1844", "santuario", "purificacao", "juizo investigativo", "santo dos santos"),
            synonyms = listOf("dia da expiacao celestial", "juizo pre-advento", "santuario celestial")
        )
    )

    val APOCALIPSE_SETE_IGREJAS = listOf(
        TheologicalConcept(
            id = "panorama_eras_igreja",
            label = "Sete Eras Históricas do Cristianismo",
            description = "Compreende que as 7 igrejas retratam a trajetória da igreja desde os apóstolos até o fim dos tempos.",
            keywords = listOf("sete igrejas", "eras", "historia da igreja", "periodos", "cristianismo"),
            synonyms = listOf("trajetoria profetica", "epocas", "eras da fe")
        ),
        TheologicalConcept(
            id = "efeso_esmirna_pergamo",
            label = "De Éfeso a Pérgamo (Amor, Martírio e Compromisso)",
            description = "Lembra o fervor inicial de Éfeso, os 10 dias de perseguição de Esmirna e a apostasia de Pérgamo.",
            keywords = listOf("efeso", "esmirna", "pergamo", "primeiro amor", "perseguicao"),
            synonyms = listOf("martires", "compromisso", "idade antiga")
        ),
        TheologicalConcept(
            id = "filadelfia_porta_aberta",
            label = "Filadélfia: O Amor Fraternal e a Missão",
            description = "Destaca a igreja do amor fraternal com a porta aberta do santuário e proclamação escatológica.",
            keywords = listOf("filadelfia", "porta aberta", "amor fraternal", "avivamento", "missao"),
            synonyms = listOf("igreja missionaria", "fiel a palavra")
        ),
        TheologicalConcept(
            id = "laodiceia_cura_espiritual",
            label = "Laodiceia e o Conselho de Cristo à Porta",
            description = "Aponta a mornidão da última era e o remédio de Cristo: ouro provado, vestes brancas e colírio.",
            keywords = listOf("laodiceia", "morno", "ouro", "vestes brancas", "colirio", "porta"),
            synonyms = listOf("arrependimento", "testemunha fiel", "abrir o coracao")
        )
    )

    val APOCALIPSE_SETE_SELOS = listOf(
        TheologicalConcept(
            id = "quatro_cavaleiros",
            label = "Os Quatro Cavaleiros e o Evangelho",
            description = "Identifica a pureza da vitória apostólica (Branco), perseguição (Vermelho), trevas doutrinárias (Preto) e morte (Amarelo).",
            keywords = listOf("cavalo branco", "vermelho", "preto", "amarelo", "quatro cavaleiros"),
            synonyms = listOf("pureza da fe", "apostasia", "fome da palavra", "morte espiritual")
        ),
        TheologicalConcept(
            id = "clamor_martires",
            label = "O Clamor por Justiça no Quinto Selo",
            description = "Reconhece o clamor das almas debaixo do altar pela vindicação da justiça divina.",
            keywords = listOf("quinto selo", "almas debaixo do altar", "ate quando", "martires", "justica"),
            synonyms = listOf("sangue dos santos", "vindicacao", "vestes brancas")
        ),
        TheologicalConcept(
            id = "sinais_cosmicos_sexto_selo",
            label = "Os Grandes Sinais Cósmicos (1755, 1780, 1833)",
            description = "Associa o 6º selo aos marcos escatológicos: Terremoto de Lisboa, Dia Escuro e Queda das Estrelas.",
            keywords = listOf("sexto selo", "terremoto de lisboa", "sol escuro", "estrelas", "1755", "1780", "1833"),
            synonyms = listOf("lua de sangue", "meteoros", "abalos na natureza")
        ),
        TheologicalConcept(
            id = "setimo_selo_segunda_vinda",
            label = "Sétimo Selo: Silêncio no Céu e a Segunda Vinda",
            description = "Compreende que o silêncio de cerca de meia hora no céu acompanha o retorno visível e triunfal de Cristo.",
            keywords = listOf("setimo selo", "silencio no ceu", "segunda vinda", "meia hora", "volta de jesus"),
            synonyms = listOf("retorno de cristo", "anjos descem", "gloria celeste")
        )
    )

    val APOCALIPSE_SANTUARIO_JUIZO = listOf(
        TheologicalConcept(
            id = "primeiro_anjo_juizo_criador",
            label = "1º Anjo: Evangelho Eterno, Juízo e Adoração ao Criador",
            description = "Convoca a temer a Deus, proclamar o juízo chegado e adorar o Criador (Êx 20:8-11 - Sábado).",
            keywords = listOf("primeiro anjo", "evangelho eterno", "hora do juizo", "adorai o criador", "sabado"),
            synonyms = listOf("temei a deus", "memorial da criacao", "juizo de deus")
        ),
        TheologicalConcept(
            id = "segundo_anjo_babilonia",
            label = "2º Anjo: Queda Moral de Babilônia",
            description = "Alerta para o colapso e corrupção das organizações religiosas apóstatas e falsas doutrinas.",
            keywords = listOf("segundo anjo", "babilonia caiu", "confusao", "vinho da ira", "prostituicao"),
            synonyms = listOf("queda de babilonia", "falsos ensinos", "embriagou as nacoes")
        ),
        TheologicalConcept(
            id = "terceiro_anjo_marca_besta",
            label = "3º Anjo: Advertência Solene Contra a Marca da Besta",
            description = "Adverte contra a lealdade a poderes humanos em oposição à Lei de Deus nos últimos dias.",
            keywords = listOf("terceiro anjo", "marca da besta", "imagem da besta", "ira de deus", "sem mistura"),
            synonyms = listOf("falsificacao do selo", "adverte contra o engano", "decreto final")
        ),
        TheologicalConcept(
            id = "remanescente_mandamentos_jesus",
            label = "O Remanescente Fiel (Ap 14:12)",
            description = "Define o povo de Deus no fim: aqueles que guardam os Mandamentos de Deus e têm a Fé de Jesus.",
            keywords = listOf("mandamentos de deus", "fe de jesus", "paciencia dos santos", "remanescente"),
            synonyms = listOf("guardam a lei", "fe salvadora", "leais a cristo")
        )
    )

    val APOCALIPSE_NOVA_JERUSALEM = listOf(
        TheologicalConcept(
            id = "deus_com_homens",
            label = "O Tabernáculo de Deus com os Homens",
            description = "O ponto culminante da redenção: comunhão direta e face a face com Deus para sempre.",
            keywords = listOf("tabernaculo de deus", "deus com os homens", "habitara com eles", "face a face"),
            synonyms = listOf("comunhao eterna", "presenca real de deus", "estarao com cristo")
        ),
        TheologicalConcept(
            id = "fim_dor_lagrimas",
            label = "O Fim do Sofrimento, Morte e Choro",
            description = "Promessa consoladora de que as primeiras coisas passaram e Deus enxugará toda lágrima.",
            keywords = listOf("nao havera mais morte", "dor", "choro", "pranto", "lagrimas"),
            synonyms = listOf("sem morte", "sem sofrimento", "primeiras coisas passaram")
        ),
        TheologicalConcept(
            id = "rio_arvore_vida",
            label = "O Rio da Água da Vida e a Árvore da Vida",
            description = "A fonte de vitalidade infinita procedente do trono de Deus e do Cordeiro.",
            keywords = listOf("rio da agua da vida", "arvore da vida", "trono de deus", "cordeiro", "doze frutos"),
            synonyms = listOf("aguas cristalinas", "folhas para a cura", "fruto todo mes")
        ),
        TheologicalConcept(
            id = "nova_terra_restauracao",
            label = "A Restauração Total do Paraíso Perdido",
            description = "Novo céu e nova terra onde habita a justiça perfeita e a paz sem fim.",
            keywords = listOf("novo ceu e nova terra", "nova jerusalem", "restauracao", "paraíso", "eterna paz"),
            synonyms = listOf("terra renovada", "heranca dos salvos", "ouro puro e jaspe")
        )
    )

    /**
     * Retorna a lista de conceitos da rubrica pelo id de referência.
     */
    fun getRubric(id: String): List<TheologicalConcept> = when (id) {
        "daniel_2_estatua" -> DANIEL_2_ESTATUA
        "daniel_3_fornalha" -> DANIEL_3_FORNALHA
        "daniel_8_2300_dias" -> DANIEL_8_9_2300_DIAS
        "apocalipse_sete_igrejas" -> APOCALIPSE_SETE_IGREJAS
        "apocalipse_sete_selos" -> APOCALIPSE_SETE_SELOS
        "apocalipse_santuario_juizo" -> APOCALIPSE_SANTUARIO_JUIZO
        "apocalipse_nova_jerusalem" -> APOCALIPSE_NOVA_JERUSALEM
        else -> DANIEL_2_ESTATUA
    }
}
