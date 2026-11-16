package com.example.verbum.engine

/**
 * Entrada verificada da base teológica determinística do Verbum,
 * extraída do Tratado Profético de Daniel e Apocalipse e das doutrinas adventistas.
 */
data class KnowledgeEntry(
    val id: String,
    val title: String,
    val primaryKeywords: List<String>,
    val secondaryKeywords: List<String>,
    val atomicFacts: List<String>,
    val conciseAnswer: String,
    val biblicalReferences: List<String>
)

/**
 * Catálogo local indexado com 12 pilares bíblico-proféticos verificados para RAG determinístico.
 */
object BiblicalKnowledgeCatalog {

    val ENTRIES: List<KnowledgeEntry> = listOf(
        KnowledgeEntry(
            id = "daniel_2_estatua",
            title = "Daniel 2: A Estátua de Nabucodonosor e a Pedra",
            primaryKeywords = listOf("daniel 2", "estatua", "nabucodonosor", "cabeca de ouro", "pedra", "ferro e barro"),
            secondaryKeywords = listOf("ouro", "prata", "bronze", "ferro", "babilonia", "media persia", "grecia", "roma", "europa dividida", "reino eterno"),
            atomicFacts = listOf(
                "Cabeça de ouro: Império Babilônico (605-539 a.C.) sob Nabucodonosor.",
                "Peito/braços de prata: Medo-Pérsia (539-331 a.C.); ventre/coxas de bronze: Grécia (331-168 a.C.).",
                "Pernas de ferro: Roma Imperial; pés de ferro e barro: Europa dividida desde 476 d.C.",
                "A pedra cortada sem mãos simboliza a Segunda Vinda de Cristo e o Reino Eterno de Deus."
            ),
            conciseAnswer = "Na estátua de Daniel 2, a cabeça de ouro representa Babilônia, a prata é a Medo-Pérsia, o bronze é a Grécia, as pernas de ferro são Roma e os pés de ferro e barro simbolizam a Europa dividida. A pedra cortada sem mãos representa a Segunda Vinda de Jesus Cristo destruindo os reinos humanos para estabelecer Seu Reino Eterno.",
            biblicalReferences = listOf("Dn 2:31-45", "1Co 10:4", "Lc 20:18")
        ),
        KnowledgeEntry(
            id = "daniel_3_fornalha",
            title = "Daniel 3: A Fornalha Ardente e os Três Jovens",
            primaryKeywords = listOf("daniel 3", "fornalha", "sadraque", "mesaque", "abede nego", "quarto homem"),
            secondaryKeywords = listOf("planicie de dura", "imagem de ouro", "idolatria", "fidelidade", "chamas", "hananias", "misael", "azarias"),
            atomicFacts = listOf(
                "Nabucodonosor ergueu uma estátua toda de ouro (60 por 6 côvados) na planície de Dura.",
                "Sadraque, Mesaque e Abede-Nego recusaram prostrar-se por lealdade ao 2º Mandamento.",
                "Na fornalha aquecida sete vezes, o Filho de Deus apareceu como o Quarto Homem protegendo-os.",
                "O episódio prefigura o teste final de adoração forçada em Apocalipse 13."
            ),
            conciseAnswer = "Em Daniel 3, Sadraque, Mesaque e Abede-Nego recusaram adorar a imagem de ouro na planície de Dura para obedecer a Deus acima de qualquer decreto humano. Lançados na fornalha ardente, foram acompanhados pelo Quarto Homem, o próprio Filho de Deus, que queimou apenas suas amarras e os livrou intactos.",
            biblicalReferences = listOf("Dn 3:16-28", "Êx 20:3-5", "Is 43:2")
        ),
        KnowledgeEntry(
            id = "daniel_7_animais_1260",
            title = "Daniel 7: Os Quatro Animais, o Chifre Pequeno e os 1260 Anos",
            primaryKeywords = listOf("daniel 7", "quatro animais", "chifre pequeno", "1260", "ponta pequena", "tempos e a lei"),
            secondaryKeywords = listOf("leao alado", "urso", "leopardo", "dez chifres", "538", "1798", "herulos", "vandalos", "ostrogodos", "um tempo tempos e metade"),
            atomicFacts = listOf(
                "Os 4 animais de Daniel 7 recapitulam os 4 impérios: leão alado (Babilônia), urso (Medo-Pérsia), leopardo (Grécia) e 4º animal (Roma).",
                "Após a divisão de Roma em 10 reinos (476 d.C.), o Chifre Pequeno derrubou 3 tribos arianas: hérulos (493), vândalos (534) e ostrogodos (538).",
                "Sua supremacia político-religiosa durou 1260 dias-anos (um tempo, dois tempos e metade de um tempo), de 538 d.C. a 1798 d.C.",
                "Tentou mudar os tempos e a Lei de Deus (Dn 7:25), mas o tribunal celestial do Ancião de Dias julga e dá o reino aos santos."
            ),
            conciseAnswer = "Em Daniel 7, o leão, o urso, o leopardo e o quarto animal recapitulam Babilônia, Medo-Pérsia, Grécia e Roma. Da fragmentação romana surgiu o Chifre Pequeno, poder político-religioso que derrubou três reinos (hérulos, vândalos e ostrogodos), governou por 1260 anos proféticos (538 a 1798 d.C.) e tentou mudar os tempos e a Lei antes do juízo do Ancião de Dias.",
            biblicalReferences = listOf("Dn 7:1-27", "Ap 13:5-7", "Nm 14:34")
        ),
        KnowledgeEntry(
            id = "daniel_8_9_2300_dias",
            title = "Daniel 8 e 9: As 2300 Tardes e Manhãs, 457 a.C. e 1844",
            primaryKeywords = listOf("2300", "tardes e manhas", "457", "1844", "70 semanas", "setenta semanas", "daniel 8", "daniel 9"),
            secondaryKeywords = listOf("artaxerxes", "dia ano", "principio dia ano", "batismo", "cruz", "31 dc", "27 dc", "34 dc", "messias", "purificacao"),
            atomicFacts = listOf(
                "Pelo princípio dia-ano (Ez 4:6; Nm 14:34), 2300 tardes e manhãs equivalem a 2300 anos literais.",
                "O ponto de partida comum das 70 semanas (490 anos) e dos 2300 anos é o decreto de Artaxerxes em 457 a.C. (Ed 7).",
                "As 69 semanas chegaram a 27 d.C. (batismo de Jesus); na metade da 70ª semana (31 d.C.) Cristo morreu na cruz; em 34 d.C. findaram os 490 anos.",
                "Os 1810 anos restantes encerraram-se em 22 de outubro de 1844, iniciando a purificação do Santuário Celestial."
            ),
            conciseAnswer = "As 2300 tardes e manhãs de Daniel 8:14 representam 2300 anos literais pelo princípio dia-ano (Ez 4:6), iniciados em 457 a.C. com o decreto de Artaxerxes. Desse período foram cortadas 70 semanas (490 anos) que marcaram o batismo de Cristo em 27 d.C., Sua cruz em 31 d.C. e o ano 34 d.C.; o ciclo completo terminou em 22 de outubro de 1844, quando começou a purificação do Santuário Celestial.",
            biblicalReferences = listOf("Dn 8:14", "Dn 9:24-27", "Ed 7:11-26", "Ez 4:6")
        ),
        KnowledgeEntry(
            id = "santuario_celestial",
            title = "O Santuário Celestial e o Juízo Investigativo",
            primaryKeywords = listOf("santuario", "santuario celestial", "juizo investigativo", "santo dos santos", "yom kippur", "dia da expiacao"),
            secondaryKeywords = listOf("lugar santo", "lugar santissimo", "tamid", "arca da alianca", "azazel", "sumo sacerdote", "hebreus 8", "hebreus 9", "levitico 16"),
            atomicFacts = listOf(
                "O tabernáculo terrestre era sombra e figura do verdadeiro Santuário Celestial onde Cristo ministra (Hb 8:1-5).",
                "O Serviço Diário (Tamid) representava a intercessão contínua de Cristo no Lugar Santo desde 31 d.C.",
                "Em 1844 Cristo passou ao Lugar Santíssimo para o antítipo do Yom Kippur: o Juízo Investigativo pré-advento.",
                "Nesse juízo, os registros dos professos crentes são examinados perante a Arca da Aliança (Ap 11:19) e os pecados confessados são apagados pelo sangue de Jesus."
            ),
            conciseAnswer = "O tabernáculo terrestre apontava para o verdadeiro Santuário no céu, onde Jesus é nosso Sumo Sacerdote (Hb 8:1-5). Desde 31 d.C. Ele ministrou no Lugar Santo pelo perdão diário e, a partir de 1844, entrou no Lugar Santíssimo para a purificação final (antítipo do Dia da Expiação), conduzindo o Juízo Investigativo antes de Sua vinda.",
            biblicalReferences = listOf("Hb 8:1-5", "Hb 9:23-24", "Lv 16:15-22", "Ap 11:19")
        ),
        KnowledgeEntry(
            id = "apocalipse_sete_igrejas",
            title = "Apocalipse 2 e 3: As Sete Igrejas e Laodiceia",
            primaryKeywords = listOf("sete igrejas", "laodiceia", "efeso", "esmirna", "pergamo", "filadelfia", "colirio", "vestes brancas"),
            secondaryKeywords = listOf("tiatira", "sardes", "morno", "mornidao", "ouro provado", "estou a porta e bato", "primeiro amor", "eras da igreja"),
            atomicFacts = listOf(
                "As 7 igrejas retratam sete períodos sucessivos da igreja cristã: Éfeso, Esmirna, Pérgamo, Tiatira, Sardes, Filadélfia e Laodiceia.",
                "Éfeso perdeu o primeiro amor; Esmirna sofreu martírio; Pérgamo e Tiatira enfrentaram concessões e trevas medievais; Sardes e Filadélfia marcaram a Reforma e o avivamento.",
                "Laodiceia retrata a igreja morna do tempo do fim, que se julga rica mas é espiritualmente cega e nua.",
                "O remédio de Cristo a Laodiceia: ouro provado (fé e amor), vestes brancas (justiça de Cristo) e colírio (Espírito Santo), enquanto Ele bate à porta (Ap 3:20)."
            ),
            conciseAnswer = "As sete igrejas de Apocalipse 2 e 3 traçam a história espiritual do cristianismo desde a era apostólica (Éfeso) até o tempo do fim (Laodiceia). Para curar a mornidão de Laodiceia, Jesus oferece ouro provado no fogo (fé operante pelo amor), vestes brancas (Sua justiça) e colírio (discernimento do Espírito), batendo com amor à porta do coração.",
            biblicalReferences = listOf("Ap 2:1-29", "Ap 3:14-21", "1Pe 1:7")
        ),
        KnowledgeEntry(
            id = "apocalipse_sete_selos",
            title = "Apocalipse 6 e 8:1: Os Sete Selos, Cavaleiros e Sinais Cósmicos",
            primaryKeywords = listOf("sete selos", "quatro cavaleiros", "cavalo branco", "sexto selo", "setimo selo", "1755", "1780", "1833", "lisboa"),
            secondaryKeywords = listOf("cavalo vermelho", "cavalo preto", "cavalo amarelo", "quinto selo", "almas debaixo do altar", "dia escuro", "queda das estrelas", "silencio no ceu", "meia hora"),
            atomicFacts = listOf(
                "Os quatro cavaleiros simbolizam: Cavalo Branco (evangelho puro), Vermelho (perseguição), Preto (escassez da Palavra) e Amarelo (morte espiritual medieval).",
                "No 5º selo, as almas sob o altar simbolizam o clamor por justiça dos mártires aguardando a ressurreição.",
                "O 6º selo cumpriu-se nos grandes sinais cósmicos: Terremoto de Lisboa (1755), Dia Escuro (19/05/1780) e Queda das Estrelas (13/11/1833).",
                "No 7º selo ocorre o silêncio no céu por quase meia hora (cerca de 7,5 dias literais), quando todos os anjos escoltam Cristo na Segunda Vinda."
            ),
            conciseAnswer = "Os Sete Selos recapitulam a trajetória do evangelho desde a pureza apostólica (Cavalo Branco) até as perseguições e trevas (cavalos Vermelho, Preto e Amarelo). No sexto selo cumpriram-se o Terremoto de Lisboa (1755), o Dia Escuro (1780) e a Queda das Estrelas (1833); no sétimo selo há silêncio no céu porque Cristo desce com todos os anjos na Segunda Vinda.",
            biblicalReferences = listOf("Ap 6:1-17", "Ap 8:1", "Mt 24:29-31")
        ),
        KnowledgeEntry(
            id = "tres_anjos_marca_besta",
            title = "Apocalipse 13 e 14: Três Mensagens Angélicas e Marca da Besta",
            primaryKeywords = listOf("tres anjos", "mensagens angelicas", "marca da besta", "besta da terra", "imagem da besta", "apocalipse 14", "apocalipse 13", "666"),
            secondaryKeywords = listOf("primeiro anjo", "segundo anjo", "terceiro anjo", "hora do juizo", "babilonia caiu", "remanescente", "estados unidos", "mandamentos de deus", "fe de jesus"),
            atomicFacts = listOf(
                "O 1º Anjo proclama o evangelho eterno, anuncia que chegou a hora do juízo (1844) e chama a adorar o Criador (Êx 20:8-11).",
                "O 2º Anjo anuncia a queda moral de Babilônia espiritual; o 3º Anjo adverte solenemente contra adorar a besta e sua imagem.",
                "A Besta da Terra (Ap 13:11) representa os EUA, que nascem com liberdade republicana e protestante (cordeiro) mas impõem decreto religioso (dragão).",
                "A Marca da Besta contrapõe-se ao Selo de Deus (Sábado), enquanto o remanescente guarda os Mandamentos de Deus e a fé de Jesus (Ap 14:12)."
            ),
            conciseAnswer = "As Três Mensagens Angélicas de Apocalipse 14:6-12 são o último convite de Deus: o 1º Anjo anuncia a hora do juízo e a adoração ao Criador; o 2º proclama a queda de Babilônia; o 3º adverte contra a marca da besta (contrafação que substitui o sábado). No fim, o remanescente fiel guarda os Mandamentos de Deus e tem a fé de Jesus.",
            biblicalReferences = listOf("Ap 14:6-12", "Ap 13:11-18", "Ap 7:2-3")
        ),
        KnowledgeEntry(
            id = "nova_jerusalem",
            title = "Apocalipse 21 e 22: A Nova Jerusalém e a Nova Terra",
            primaryKeywords = listOf("nova jerusalem", "nova terra", "novo ceu", "arvore da vida", "rio da vida", "apocalipse 21", "apocalipse 22"),
            secondaryKeywords = listOf("tabernaculo de deus", "lagrima", "lagrimas", "morte", "dor", "pranto", "kainos", "doze portas", "cordeiro", "paraiso"),
            atomicFacts = listOf(
                "Em Apocalipse 21:1, 'novo' (grego kainos) indica a mesma Terra purificada e restaurada em plenitude edênica.",
                "O tabernáculo de Deus estará com os homens face a face; Ele enxugará toda lágrima e não haverá mais morte, luto, pranto ou dor.",
                "A Nova Jerusalém tem formato de cubo perfeito (como o Santo dos Santos), e o Senhor e o Cordeiro são o seu templo e luz.",
                "Do trono flui o rio da água da vida ladeado pela árvore da vida, e os salvos adorarão a Deus de um sábado a outro (Is 66:23)."
            ),
            conciseAnswer = "Na Nova Terra (Apocalipse 21 e 22), Deus habitará pessoalmente com os salvos e enxugará toda lágrima: nunca mais haverá morte, dor ou pranto. A Nova Jerusalém, iluminada pela glória de Deus e do Cordeiro, possui o rio da água da vida e a árvore da vida com doze frutos mensais para alegria eterna dos redimidos.",
            biblicalReferences = listOf("Ap 21:1-5", "Ap 21:22-23", "Ap 22:1-5", "Is 66:22-23")
        ),
        KnowledgeEntry(
            id = "genesis_6_diluvio",
            title = "Gênesis 6 a 9: O Dilúvio, a Arca de Noé e o Arco-Íris",
            primaryKeywords = listOf("diluvio", "genesis 6", "arca de noe", "noe", "arco iris", "madeira de gofer"),
            secondaryKeywords = listOf("oito pessoas", "oito almas", "alianca", "corrupcao", "violencia", "animais", "quarenta dias"),
            atomicFacts = listOf(
                "Diante da violência e corrupção generalizada da terra, Noé achou graça diante de Deus e foi pregador da justiça.",
                "Em obediência e fé, Noé construiu a arca de madeira de gofer para preservar sua família e casais de animais.",
                "Apenas oito pessoas (Noé, sua esposa, três filhos e três noras) foram salvas pelas águas do dilúvio global (1Pe 3:20).",
                "Após o juízo, Deus estabeleceu o arco-íris nas nuvens como sinal da aliança de nunca mais destruir a terra com dilúvio."
            ),
            conciseAnswer = "Em Gênesis 6 a 9, quando a violência e o pecado dominaram a terra, Deus instruiu o fiel Noé a construir uma arca de madeira de gofer. Pelo dilúvio global pereceram os rebeldes, mas oito pessoas e os animais entraram na arca e foram salvos; depois Deus pôs o arco-íris nas nuvens como sinal eterno de Sua aliança.",
            biblicalReferences = listOf("Gn 6:8-22", "Gn 7:1-24", "Gn 9:12-17", "1Pe 3:20")
        ),
        KnowledgeEntry(
            id = "exodo_20_sabado",
            title = "Êxodo 20:8-11: O Sábado, Memorial da Criação e Selo de Deus",
            primaryKeywords = listOf("sabado", "exodo 20", "quarto mandamento", "setimo dia", "selo de deus", "memorial da criacao"),
            secondaryKeywords = listOf("decalogo", "dez mandamentos", "criador", "descansou", "santificou", "abencoou", "genesis 2", "isaias 66"),
            atomicFacts = listOf(
                "O sábado foi instituído no Éden antes do pecado (Gn 2:1-3), quando Deus descansou, abençoou e santificou o sétimo dia.",
                "No Quarto Mandamento (Êx 20:8-11) estão os três elementos do Selo de Deus: Nome (Senhor teu Deus), Título (Criador) e Jurisdição (céus, terra e mar).",
                "Jesus declarou que o sábado foi feito por causa do homem e guardou-o fielmente (Mc 2:27-28; Lc 4:16).",
                "Ezequiel 20:12 confirma o sábado como sinal de santificação, e Isaías 66:23 mostra que será guardado na Nova Terra."
            ),
            conciseAnswer = "O sábado do sétimo dia foi instituído por Deus na criação (Gn 2:1-3) e gravado no Quarto Mandamento (Êx 20:8-11). Ele traz o Selo do Deus Vivo — Nome, Título de Criador e Jurisdição sobre céus, terra e mar —, foi guardado por Jesus Cristo e continuará sendo o dia de adoração na Nova Terra.",
            biblicalReferences = listOf("Êx 20:8-11", "Gn 2:1-3", "Ez 20:12", "Mc 2:27-28", "Is 66:23")
        ),
        KnowledgeEntry(
            id = "estado_mortos_segunda_vinda",
            title = "Estado dos Mortos, Milênio e Segunda Vinda de Cristo",
            primaryKeywords = listOf("estado dos mortos", "morte", "ressurreicao", "segunda vinda", "volta de jesus", "milenio", "parusia"),
            secondaryKeywords = listOf("sono", "inconsciente", "eclesiastes 9", "almas", "todo olho o vera", "arrebatamento", "primeira ressurreicao", "segunda morte"),
            atomicFacts = listOf(
                "A Bíblia compara a morte a um sono inconsciente sem consciência ou comunicação com os vivos (Ec 9:5-6; Jo 11:11-14).",
                "A Segunda Vinda de Jesus será literal, pessoal, visível a todo olho (Ap 1:7) e audível com a trombeta de Deus (1Ts 4:16).",
                "Na volta de Cristo ocorre a 1ª ressurreição dos justos e a transformação dos vivos para encontrarem o Senhor nos ares e irem ao Céu por 1000 anos.",
                "Durante o milênio a Terra fica desolada (Satanás preso por circunstâncias) e após os 1000 anos o fogo destrói o mal para sempre na segunda morte."
            ),
            conciseAnswer = "Segundo as Escrituras, a morte é um sono inconsciente até a ressurreição (Ec 9:5; Jo 11:11). Jesus voltará de forma literal, pessoal, visível a todo olho e audível ao som da trombeta (Ap 1:7; 1Ts 4:16-17), ressuscitando os justos para reinarem com Ele no Céu durante o milênio, antes da erradicação final do mal.",
            biblicalReferences = listOf("Ec 9:5-6", "1Ts 4:13-17", "Ap 1:7", "Ap 20:1-15")
        )
    )
}
