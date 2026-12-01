package com.example.verbum.engine

import com.example.verbum.model.TheologicalConcept

/**
 * Rubricas Teológicas oficiais fundamentadas no acervo histórico-profético e doutrinário do Verbum.
 */
object TheologicalRubrics {

    private fun c(
        id: String,
        label: String,
        desc: String,
        kw: List<String>,
        syn: List<String> = emptyList(),
        neg: List<String> = emptyList(),
        weight: Float = 1.0f,
        atomic: String = desc,
        order: List<String> = emptyList(),
        altAtomic: List<String> = emptyList()
    ) = TheologicalConcept(
        id = id,
        label = label,
        description = desc,
        keywords = kw,
        synonyms = syn,
        negations = neg,
        weight = weight,
        atomicStatement = atomic,
        chronologicalOrder = order,
        alternativeStatements = altAtomic
    )

    val DANIEL_2_ESTATUA = listOf(
        c(
            "ouro_babilonia", "Cabeça de Ouro = Império Babilônico",
            "Identifica a cabeça de ouro como Nabucodonosor e o Império de Babilônia (605-539 a.C.).",
            listOf("ouro", "babilonia", "babilônia", "nabucodonosor"),
            listOf("imperio babilonico", "cabeça de ouro", "primeiro reino", "metal dourado"),
            listOf("nao era babilonia", "nunca foi ouro", "cabeca de ouro era roma"),
            atomic = "A cabeça de ouro representa Babilônia.",
            altAtomic = listOf("O metal dourado representa o império babilônico.")
        ),
        c(
            "metais_imperios_sucessivos", "Sucessão dos Impérios (Prata, Bronze e Ferro)",
            "Menciona os reinos subsequentes na ordem correta: Medo-Pérsia (prata), Grécia (bronze) e Roma (ferro).",
            listOf("prata", "bronze", "ferro", "media persia", "grecia", "roma"),
            listOf("persas", "medo-persia", "medo persa", "medio persa", "alexandre", "romanos", "imperio romano"),
            listOf("grecia veio antes da medo persia", "roma veio antes da grecia"),
            atomic = "Os impérios são Medo-Pérsia, Grécia e Roma.",
            order = listOf("Babilonia", "Medo_Persia", "Grecia", "Roma"),
            altAtomic = listOf("Os persas, os gregos e o império romano sucederam Babilônia.")
        ),
        c(
            "pes_divisao_europa", "Pés de Ferro e Barro = Europa Dividida",
            "Explica que o ferro e o barro representam reinos divididos e frágeis que não se fundem.",
            listOf("barro", "ferro e barro", "divisao", "divisão", "europa"),
            listOf("reinos divididos", "pes da estatua", "pes misturados", "nacoes divididas"),
            listOf("reinos unidos para sempre", "sem divisao"),
            atomic = "Os pés de ferro e barro representam reinos divididos."
        ),
        c(
            "pedra_reino_deus", "Pedra Sem Mãos = Reino Eterno de Deus",
            "Compreende que a pedra simboliza a intervenção soberana de Cristo estabelecendo Seu Reino Eterno.",
            listOf("pedra", "reino de deus", "reino eterno", "cristo", "jesus"),
            listOf("segunda vinda", "rocha", "destroi a estatua", "pedra cortada sem maos", "governo eterno de deus"),
            listOf("pedra representa imperio humano", "reino passageiro", "imperio humano passageiro"),
            atomic = "A pedra representa o reino eterno de Deus.",
            altAtomic = listOf("A rocha traz o governo eterno de Deus.")
        )
    )

    val DANIEL_3_FORNALHA = listOf(
        c(
            "lealdade_inabalavel", "Lealdade Incondicional a Deus",
            "Destaca a coragem de Sadraque, Mesaque e Abede-Nego em obedecer a Deus acima de decretos humanos.",
            listOf("fidelidade", "lealdade", "obedecer a deus", "coragem", "sadraque"),
            listOf("mesaque", "abede nego", "tres jovens", "permaneceram fieis"),
            atomic = "Sadraque, Mesaque e Abede-Nego permaneceram fiéis e obedeceram a Deus acima do decreto do rei."
        ),
        c(
            "recusa_idolatria", "Recusa à Adoração da Imagem de Ouro",
            "Reconhece a recusa de prostrar-se perante a estátua como obediência ao 2º Mandamento.",
            listOf("idolatria", "estatua de ouro", "prostrar", "imagem", "mandamento"),
            listOf("nao se curvaram", "recusaram adorar", "nao adorar outros deuses"),
            atomic = "Os três jovens recusaram prostrar-se diante da estátua de ouro porque rejeitaram a idolatria."
        ),
        c(
            "quarto_homem_presenca", "A Presença de Cristo (O Quarto Homem)",
            "Identifica o Quarto Homem na fornalha como o próprio Filho de Deus ao lado de Seus servos.",
            listOf("quarto homem", "filho de deus", "cristo", "jesus", "presenca de deus"),
            listOf("anjo do senhor", "caminhava no fogo", "quarto ser"),
            atomic = "Um quarto homem semelhante ao Filho de Deus apareceu dentro da fornalha andando com os três jovens."
        ),
        c(
            "livramento_divino", "Livramento Soberano das Chamas",
            "Ressalta que o fogo apenas queimou as amarras e Deus os preservou intactos.",
            listOf("livramento", "salvou", "fogo nao queimou", "intactos", "libertos"),
            listOf("livrou da fornalha", "sem cheiro de fumaca", "milagre"),
            atomic = "Deus livrou os três jovens da fornalha ardente sem que o fogo os queimasse."
        )
    )

    val DANIEL_8_9_2300_DIAS = listOf(
        c(
            "decreto_457ac", "Ponto de Partida: Decreto de 457 a.C.",
            "Identifica o 7º ano do rei Artaxerxes Longímano com o decreto de restauração de Jerusalém.",
            listOf("457", "artaxerxes", "decreto", "restauracao", "jerusalem"),
            listOf("457 a.c", "inicio da profecia", "decreto para restaurar"),
            atomic = "A profecia das 2300 tardes e manhãs começou com o decreto de Artaxerxes em 457 a.C. para restaurar Jerusalém.",
            order = listOf("Decreto_457aC", "Cruz_31dC", "Purificacao_Santuario_1844")
        ),
        c(
            "principio_dia_ano", "Princípio Profético Dia-Ano (Ez 4:6, Nm 14:34)",
            "Compreende que 2300 tardes e manhãs proféticas equivalem a 2300 anos literais na história.",
            listOf("dia ano", "2300 anos", "dia por ano", "tardes e manhas"),
            listOf("anos literais", "tempo profetico", "principio biblico"),
            atomic = "Pelo princípio bíblico dia-ano, 2300 tardes e manhãs proféticas equivalem a 2300 anos literais."
        ),
        c(
            "setenta_semanas_messias", "As 70 Semanas Cortadas e a Cruz (27 e 31 d.C.)",
            "Explica que as primeiras 70 semanas (490 anos) apontavam para o Batismo e Crucificação de Cristo.",
            listOf("70 semanas", "batismo", "cruz", "messias", "31 dc", "27 dc"),
            listOf("morte de cristo", "sacrificio", "confirmou a alianca", "cortadas"),
            atomic = "As 70 semanas apontam para o batismo de Jesus em 27 d.C. e Sua morte na cruz em 31 d.C."
        ),
        c(
            "juizo_1844_santuario", "Purificação do Santuário e Juízo em 1844",
            "Indica que o término em 1844 d.C. marca o Juízo Investigativo no Santuário Celestial (Antítipo do Yom Kippur).",
            listOf("1844", "santuario", "purificacao", "juizo investigativo", "santo dos santos"),
            listOf("dia da expiacao celestial", "juizo pre-advento", "santuario celestial"),
            atomic = "Em 1844 iniciou-se a purificação do santuário celestial e o juízo investigativo."
        )
    )

    val APOCALIPSE_SETE_IGREJAS = listOf(
        c(
            "panorama_eras_igreja", "Sete Eras Históricas do Cristianismo",
            "Compreende que as 7 igrejas retratam a trajetória da igreja desde os apóstolos até o fim dos tempos.",
            listOf("sete igrejas", "eras", "historia da igreja", "periodos", "cristianismo"),
            listOf("trajetoria profetica", "epocas", "eras da fe")
        ),
        c(
            "efeso_esmirna_pergamo", "De Éfeso a Pérgamo (Amor, Martírio e Compromisso)",
            "Lembra o fervor inicial de Éfeso, os 10 dias de perseguição de Esmirna e a apostasia de Pérgamo.",
            listOf("efeso", "esmirna", "pergamo", "primeiro amor", "perseguicao"),
            listOf("martires", "compromisso", "idade antiga")
        ),
        c(
            "filadelfia_porta_aberta", "Filadélfia: O Amor Fraternal e a Missão",
            "Destaca a igreja do amor fraternal com a porta aberta do santuário e proclamação escatológica.",
            listOf("filadelfia", "porta aberta", "amor fraternal", "avivamento", "missao"),
            listOf("igreja missionaria", "fiel a palavra")
        ),
        c(
            "laodiceia_cura_espiritual", "Laodiceia e o Conselho de Cristo à Porta",
            "Aponta a mornidão da última era e o remédio de Cristo: ouro provado, vestes brancas e colírio.",
            listOf("laodiceia", "morno", "ouro", "vestes brancas", "colirio", "porta"),
            listOf("arrependimento", "testemunha fiel", "abrir o coracao")
        )
    )

    val APOCALIPSE_SETE_SELOS = listOf(
        c(
            "quatro_cavaleiros", "Os Quatro Cavaleiros e o Evangelho",
            "Identifica a pureza apostólica (Branco), perseguição (Vermelho), trevas doutrinárias (Preto) e morte (Amarelo).",
            listOf("cavalo branco", "vermelho", "preto", "amarelo", "quatro cavaleiros"),
            listOf("pureza da fe", "apostasia", "fome da palavra", "morte espiritual")
        ),
        c(
            "clamor_martires", "O Clamor por Justiça no Quinto Selo",
            "Reconhece o clamor das almas debaixo do altar pela vindicação da justiça divina.",
            listOf("quinto selo", "almas debaixo do altar", "ate quando", "martires", "justica"),
            listOf("sangue dos santos", "vindicacao", "vestes brancas")
        ),
        c(
            "sinais_cosmicos_sexto_selo", "Os Grandes Sinais Cósmicos (1755, 1780, 1833)",
            "Associa o 6º selo aos marcos escatológicos: Terremoto de Lisboa, Dia Escuro e Queda das Estrelas.",
            listOf("sexto selo", "terremoto de lisboa", "sol escuro", "estrelas", "1755", "1780", "1833"),
            listOf("lua de sangue", "meteoros", "abalos na natureza")
        ),
        c(
            "setimo_selo_segunda_vinda", "Sétimo Selo: Silêncio no Céu e a Segunda Vinda",
            "Compreende que o silêncio de cerca de meia hora no céu acompanha o retorno visível e triunfal de Cristo.",
            listOf("setimo selo", "silencio no ceu", "segunda vinda", "meia hora", "volta de jesus"),
            listOf("retorno de cristo", "anjos descem", "gloria celeste")
        )
    )

    val APOCALIPSE_SANTUARIO_JUIZO = listOf(
        c(
            "primeiro_anjo_juizo_criador", "1º Anjo: Evangelho Eterno, Juízo e Adoração ao Criador",
            "Convoca a temer a Deus, proclamar o juízo chegado e adorar o Criador (Êx 20:8-11 - Sábado).",
            listOf("primeiro anjo", "evangelho eterno", "hora do juizo", "adorai o criador", "sabado"),
            listOf("temei a deus", "memorial da criacao", "juizo de deus")
        ),
        c(
            "segundo_anjo_babilonia", "2º Anjo: Queda Moral de Babilônia",
            "Alerta para o colapso e corrupção das organizações religiosas apóstatas e falsas doutrinas.",
            listOf("segundo anjo", "babilonia caiu", "confusao", "vinho da ira", "prostituicao"),
            listOf("queda de babilonia", "falsos ensinos", "embriagou as nacoes")
        ),
        c(
            "terceiro_anjo_marca_besta", "3º Anjo: Advertência Solene Contra a Marca da Besta",
            "Adverte contra a lealdade a poderes humanos em oposição à Lei de Deus nos últimos dias.",
            listOf("terceiro anjo", "marca da besta", "imagem da besta", "ira de deus", "sem mistura"),
            listOf("falsificacao do selo", "adverte contra o engano", "decreto final")
        ),
        c(
            "remanescente_mandamentos_jesus", "O Remanescente Fiel (Ap 14:12)",
            "Define o povo de Deus no fim: aqueles que guardam os Mandamentos de Deus e têm a Fé de Jesus.",
            listOf("mandamentos de deus", "fe de jesus", "paciencia dos santos", "remanescente"),
            listOf("guardam a lei", "fe salvadora", "leais a cristo")
        )
    )

    val APOCALIPSE_NOVA_JERUSALEM = listOf(
        c(
            "deus_com_homens", "O Tabernáculo de Deus com os Homens",
            "O ponto culminante da redenção: comunhão direta e face a face com Deus para sempre.",
            listOf("tabernaculo de deus", "deus com os homens", "habitara com eles", "face a face"),
            listOf("comunhao eterna", "presenca real de deus", "estarao com cristo")
        ),
        c(
            "fim_dor_lagrimas", "O Fim do Sofrimento, Morte e Choro",
            "Promessa consoladora de que as primeiras coisas passaram e Deus enxugará toda lágrima.",
            listOf("nao havera mais morte", "dor", "choro", "pranto", "lagrimas"),
            listOf("sem morte", "sem sofrimento", "primeiras coisas passaram")
        ),
        c(
            "rio_arvore_vida", "O Rio da Água da Vida e a Árvore da Vida",
            "A fonte de vitalidade infinita procedente do trono de Deus e do Cordeiro.",
            listOf("rio da agua da vida", "arvore da vida", "trono de deus", "cordeiro", "doze frutos"),
            listOf("aguas cristalinas", "folhas para a cura", "fruto todo mes")
        ),
        c(
            "nova_terra_restauracao", "A Restauração Total do Paraíso Perdido",
            "Novo céu e nova terra onde habita a justiça perfeita e a paz sem fim.",
            listOf("novo ceu e nova terra", "nova jerusalem", "restauracao", "paraíso", "eterna paz"),
            listOf("terra renovada", "heranca dos salvos", "ouro puro e jaspe")
        )
    )

    val GENESIS_6_DILUVIO = listOf(
        c(
            "corrupcao_juizo_diluvio", "Corrupção da Terra e Juízo do Dilúvio",
            "Explica que a violência e corrupção generalizada trouxeram o juízo universal das águas.",
            listOf("diluvio", "corrupcao", "violencia", "maldade"),
            listOf("juizo de deus", "aguas do diluvio", "choveu quarenta dias"),
            listOf("nao houve diluvio", "diluvio foi mito", "nunca choveu"),
            atomic = "Deus enviou o dilúvio por causa da grande corrupção, maldade e violência da humanidade."
        ),
        c(
            "arca_fe_noe", "Fé e Obediência de Noé na Construção da Arca",
            "Destaca Noé como pregador da justiça que construiu a arca de madeira de gofer em obediência.",
            listOf("obediencia", "pregador", "justica", "madeira de gofer", "construiu a arca"),
            listOf("noe foi fiel", "achou graca", "entrou na arca"),
            listOf("nao construiu arca", "noe desobedeceu"),
            atomic = "Noé agiu com fé e obediência a Deus ao construir a arca."
        ),
        c(
            "salvacao_oito_pessoas", "Preservação da Família e dos Animais",
            "Identifica o livramento de oito pessoas e dos animais trazidos à arca.",
            listOf("oito pessoas", "familia", "animais", "salvacao"),
            listOf("oito almas", "casais de animais", "preservados na arca"),
            listOf("ninguem se salvou", "todos morreram na arca"),
            atomic = "Oito pessoas da família de Noé e os animais foram salvos dentro da arca."
        ),
        c(
            "alianca_arco_iris", "Aliança Divina e o Sinal do Arco-Íris",
            "Reconhece o arco-íris nas nuvens como sinal da promessa de Deus de não destruir outra vez com dilúvio.",
            listOf("arco iris", "alianca", "promessa", "misericordia"),
            listOf("arco nas nuvens", "nunca mais diluvio", "sinal da alianca"),
            listOf("sem alianca", "havera outro diluvio"),
            atomic = "O arco-íris nas nuvens é o sinal da aliança de Deus prometendo não destruir novamente a terra com um dilúvio."
        )
    )

    val EXODO_20_SABADO = listOf(
        c(
            "quarto_mandamento_setimo_dia", "Quarto Mandamento e o Sétimo Dia",
            "Identifica o sábado como o sétimo dia santificado no Quarto Mandamento do Decálogo.",
            listOf("sabado", "setimo dia", "quarto mandamento", "decalogo"),
            listOf("lei de deus", "dez mandamentos", "exodo 20"),
            listOf("sabado foi abolido", "nao e o setimo dia", "mudou para domingo"),
            atomic = "O sábado é o sétimo dia santificado por Deus no Quarto Mandamento."
        ),
        c(
            "memorial_criacao_descanso", "Memorial da Criação (Gênesis 2:1-3)",
            "Explica que Deus descansou, abençoou e santificou o sétimo dia na semana da criação.",
            listOf("criacao", "criador", "descansou", "abencoou", "santificou"),
            listOf("memorial da criacao", "fez os ceus e a terra", "seis dias"),
            listOf("apenas para judeus", "criado no sinai"),
            atomic = "O sábado é o memorial da criação porque Deus descansou, abençoou e santificou o sétimo dia."
        ),
        c(
            "selo_sinal_deus_vivo", "Selo do Deus Vivo e Sinal de Aliança",
            "Reconhece o sábado com nome, título de Criador e jurisdição universal como sinal entre Deus e Seu povo.",
            listOf("selo de deus", "santificacao", "autoridade", "jurisdicao"),
            listOf("sinal entre mim e vos", "ezequiel 20", "adorai o criador"),
            listOf("nao e sinal", "sem autoridade"),
            atomic = "O sábado funciona como selo do Deus Criador e sinal de aliança com Seu povo."
        ),
        c(
            "perpetuidade_cristo_eternidade", "Perpetuidade e Exemplo de Jesus Cristo",
            "Compreende que Cristo guardou o sábado e que os salvos adorarão de sábado a sábado na Nova Terra.",
            listOf("perpetuo", "eterno", "senhor do sabado", "nova terra", "fidelidade"),
            listOf("costume de jesus", "isaias 66", "de um sabado ao outro"),
            listOf("cravado na cruz", "terminou na cruz", "nao precisa guardar"),
            atomic = "Jesus guardou o sábado como exemplo perpétuo e ele continuará sendo observado na Nova Terra."
        )
    )

    val MATEUS_13_SEMEADOR = listOf(
        c(
            id = "semeador_beira_caminho",
            label = "Beira do Caminho: Aves Roubam a Semente",
            desc = "Na beira do caminho, as aves (o maligno) roubam a semente (a Palavra) de quem não entende.",
            kw = listOf("beira do caminho", "aves", "roubam", "semente"),
            syn = listOf("maligno", "palavra", "nao entende"),
            weight = 2.5f,
            atomic = "Na beira do caminho, as aves (o maligno) roubam a semente (a Palavra) de quem não entende."
        ),
        c(
            id = "semeador_solo_pedregoso",
            label = "Solo Pedregoso: Sem Raiz na Tribulação",
            desc = "No solo pedregoso, a planta não tem raiz e seca com o sol, representando quem desiste na tribulação.",
            kw = listOf("solo pedregoso", "raiz", "sol", "tribulacao"),
            syn = listOf("planta", "seca", "desiste"),
            weight = 2.5f,
            atomic = "No solo pedregoso, a planta não tem raiz e seca com o sol, representando quem desiste na tribulação."
        ),
        c(
            id = "semeador_espinhos",
            label = "Espinhos: Preocupações e Riquezas Sufocam",
            desc = "Nos espinhos, as preocupações da vida e o engano das riquezas sufocam a Palavra e impedem o fruto.",
            kw = listOf("espinhos", "preocupacoes", "riquezas", "sufocam"),
            syn = listOf("engano das riquezas", "palavra", "fruto"),
            weight = 2.5f,
            atomic = "Nos espinhos, as preocupações da vida e o engano das riquezas sufocam a Palavra e impedem o fruto."
        ),
        c(
            id = "semeador_boa_terra",
            label = "Boa Terra: Ouve, Compreende e Produz Fruto",
            desc = "Na boa terra, quem ouve e compreende a Palavra persevera e produz muito fruto.",
            kw = listOf("boa terra", "ouve", "compreende", "fruto"),
            syn = listOf("palavra", "persevera", "produz"),
            weight = 2.5f,
            atomic = "Na boa terra, quem ouve e compreende a Palavra persevera e produz muito fruto."
        )
    )

    fun getRubric(id: String): List<TheologicalConcept> = when (id) {
        "mateus_13_semeador" -> MATEUS_13_SEMEADOR
        "daniel_2_estatua" -> DANIEL_2_ESTATUA
        "daniel_3_fornalha" -> DANIEL_3_FORNALHA
        "daniel_8_2300_dias" -> DANIEL_8_9_2300_DIAS
        "apocalipse_sete_igrejas" -> APOCALIPSE_SETE_IGREJAS
        "apocalipse_sete_selos" -> APOCALIPSE_SETE_SELOS
        "apocalipse_santuario_juizo" -> APOCALIPSE_SANTUARIO_JUIZO
        "apocalipse_nova_jerusalem" -> APOCALIPSE_NOVA_JERUSALEM
        "genesis_6_diluvio" -> GENESIS_6_DILUVIO
        "exodo_20_sabado" -> EXODO_20_SABADO
        else -> DANIEL_2_ESTATUA
    }
}
