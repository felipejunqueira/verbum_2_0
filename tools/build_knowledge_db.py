#!/usr/bin/env python3
"""
Construtor do Grafo de Conhecimento Bíblico e Índice FTS5 do Verbum (`conhecimento.db`).

Gera `/home/felipe/Documents/verbum_2_0/verbum-native/app/src/main/assets/conhecimento.db`
alinhado às 9 rubricas oficiais (`TheologicalRubrics.kt`) e aos 12 pilares do catálogo
(`BiblicalKnowledgeCatalog.kt`), executando autotestes de FTS5 BM25, PPR e BFS.
"""

from __future__ import annotations

import os
import sqlite3
import sys
from collections import defaultdict, deque
from pathlib import Path

DB_PATH = Path(__file__).resolve().parent.parent / (
    "verbum-native/app/src/main/assets/conhecimento.db"
)

SCHEMA_SQL = """
PRAGMA foreign_keys = ON;
PRAGMA journal_mode = DELETE;

DROP TABLE IF EXISTS grafo_arestas;
DROP TABLE IF EXISTS grafo_nos;
DROP TABLE IF EXISTS passagens_fts;
DROP TABLE IF EXISTS passagens;

CREATE TABLE passagens (
    id INTEGER PRIMARY KEY,
    referencia TEXT NOT NULL,
    texto TEXT NOT NULL
);

CREATE VIRTUAL TABLE passagens_fts USING fts5(
    referencia,
    texto,
    content='passagens',
    content_rowid='id',
    tokenize='unicode61 remove_diacritics 2'
);

CREATE TABLE grafo_nos (
    id INTEGER PRIMARY KEY,
    nome TEXT UNIQUE NOT NULL,
    tipo TEXT NOT NULL,
    aliases TEXT
);

CREATE TABLE grafo_arestas (
    origem_id INTEGER NOT NULL,
    destino_id INTEGER NOT NULL,
    relacao TEXT NOT NULL,
    peso REAL DEFAULT 1.0,
    passagem_id INTEGER,
    FOREIGN KEY (origem_id) REFERENCES grafo_nos(id),
    FOREIGN KEY (destino_id) REFERENCES grafo_nos(id),
    FOREIGN KEY (passagem_id) REFERENCES passagens(id)
);

CREATE INDEX idx_arestas_origem ON grafo_arestas(origem_id);
CREATE INDEX idx_arestas_destino ON grafo_arestas(destino_id);
"""

# 42 Passagens Bíblicas reais cobrindo Daniel 2, 3, 7, 8-9, Apocalipse 1, 2-3, 6, 8, 11, 13-14, 20, 21-22,
# Gênesis 2, 6-9, Êxodo 20, Levítico 16, Hebreus 8-9, Esdras 7, Ezequiel 4 e 20, Números 14, Isaías 66,
# Eclesiastes 9, Mateus 24, Marcos 2, 1 Tessalonicenses 4, 1 Pedro 3.
PASSAGENS: list[tuple[str, str]] = [
    # Daniel 2 (1-4)
    (
        "Daniel 2:31-35",
        "Tu, ó rei, estavas vendo, e eis aqui uma grande estátua; a cabeça da estátua era de ouro fino; o seu peito e os seus braços, de prata; o seu ventre e as suas coxas, de bronze; as suas pernas, de ferro; os seus pés, em parte de ferro e em parte de barro. Estavas olhando, quando uma pedra foi cortada sem auxílio de mãos, feriu a estátua nos pés de ferro e de barro e os esmiuçou.",
    ),
    (
        "Daniel 2:37-40",
        "Tu, ó rei Nabucodonosor, és rei de reis; tu és a cabeça de ouro. Depois de ti se levantará outro reino, inferior ao teu, de prata; e um terceiro reino, de bronze, o qual dominará sobre toda a terra. E o quarto reino será forte como ferro.",
    ),
    (
        "Daniel 2:41-43",
        "Quanto ao que viste dos pés e dos dedos, em parte de barro de oleiro e em parte de ferro, isso será um reino dividido; contudo haverá nele alguma coisa da firmeza do ferro, pois misturar-se-ão com semente humana, mas não se ligarão um ao outro, assim como o ferro se não mistura com o barro.",
    ),
    (
        "Daniel 2:44-45",
        "Mas, nos dias desses reis, o Deus do céu suscitará um reino que não será jamais destruído; e este reino não passará a outro povo; esmiuçará e consumirá todos estes reinos, e será estabelecido para sempre. Da maneira como viste que do monte foi cortada uma pedra sem auxílio de mãos, e que ela esmiuçou o ferro, o bronze, o barro, a prata e o ouro.",
    ),
    # Daniel 3 (5-7)
    (
        "Daniel 3:1-6",
        "O rei Nabucodonosor fez uma estátua de ouro, cuja altura era de sessenta côvados e a largura de seis côvados; levantou-a no campo de Dura, na província de Babilônia. E quem não se prostrasse e adorasse a imagem de ouro seria lançado na mesma hora dentro da fornalha de fogo ardente.",
    ),
    (
        "Daniel 3:16-18",
        "Responderam Sadraque, Mesaque e Abede-Nego ao rei Nabucodonosor: Eis que o nosso Deus, a quem nós servimos, é que nos pode livrar; ele nos livrará da fornalha de fogo ardente e da tua mão, ó rei. E, se não, fica sabendo, ó rei, que não serviremos a teus deuses nem adoraremos a estátua de ouro que levantaste.",
    ),
    (
        "Daniel 3:24-27",
        "Então o rei Nabucodonosor se espantou e disse: Eu vejo quatro homens soltos, que andam passeando dentro do fogo, e nada há de lesão neles; e o aspecto do quarto é semelhante ao Filho de Deus. O fogo não tinha tido poder algum sobre os corpos destes homens, nem lhes chamuscara os cabelos, nem sequer o cheiro de fogo tinha passado por eles.",
    ),
    # Daniel 7 (8-10)
    (
        "Daniel 7:3-7",
        "E quatro grandes animais subiam do mar, diferentes uns dos outros. O primeiro era como leão e tinha asas de águia. O segundo animal era semelhante a um urso. Depois disto, outro semelhante a um leopardo, e tinha nas costas quatro asas de ave e quatro cabeças. Depois disto, um quarto animal, terrível e espantoso, com grandes dentes de ferro e dez chifres.",
    ),
    (
        "Daniel 7:8-10",
        "Estando eu a considerar os chifres, eis que entre eles subiu outro chifre pequeno, diante do qual três dos primeiros chifres foram arrancados; e neste chifre havia olhos como os de homem e uma boca que falava grandiosamente. O Ancião de Dias se assentou; assentou-se o juízo e abriram-se os livros.",
    ),
    (
        "Daniel 7:24-27",
        "Quanto aos dez chifres, daquele mesmo reino se levantarão dez reis; e depois deles se levantará outro, o qual abaterá a três reis. E proferirá palavras contra o Altíssimo, destruirá os santos do Altíssimo e cuidará em mudar os tempos e a lei; e eles serão entregues na sua mão por um tempo, e tempos, e metade de um tempo. Mas o juízo estabelecer-se-á, e o reino será dado ao povo dos santos do Altíssimo.",
    ),
    # Daniel 8 e 9 + Apoio histórico-profético (11-16)
    (
        "Daniel 8:14",
        "E ele me disse: Até duas mil e trezentas tardes e manhãs; e o santuário será purificado.",
    ),
    (
        "Daniel 9:24-25",
        "Setenta semanas estão determinadas sobre o teu povo e sobre a tua santa cidade, para extinguir a transgressão e ungir o Santo dos Santos. Sabe e entende: desde a saída da ordem para restaurar e para edificar Jerusalém até ao Messias, o Príncipe, haverá sete semanas e sessenta e duas semanas.",
    ),
    (
        "Daniel 9:26-27",
        "E depois das sessenta e duas semanas será tirado o Messias e não será mais. E ele firmará um concerto com muitos por uma semana; e na metade da semana fará cessar o sacrifício e a oferta de manjares.",
    ),
    (
        "Esdras 7:7-13",
        "Subiram também para Jerusalém alguns dos filhos de Israel no sétimo ano do rei Artaxerxes. Por mim, o rei Artaxerxes, se decreta que todo aquele que no meu reino quiser ir contigo para Jerusalém vá, para restaurar a lei do Deus do céu e o serviço da casa de Deus.",
    ),
    (
        "Ezequiel 4:6",
        "E cumpridos estes, deitar-te-ás segunda vez sobre o teu lado direito e levarás a iniquidade da casa de Judá quarenta dias; um dia te dei para cada ano.",
    ),
    (
        "Números 14:34",
        "Segundo o número dos dias em que espiastes esta terra, quarenta dias, cada dia representando um ano, levareis sobre vós as vossas iniquidades quarenta anos.",
    ),
    # Levítico 16 e Hebreus 8-9 (17-20)
    (
        "Levítico 16:15-16",
        "Depois degolará o bode da expiação, que será pelo povo, e trará o seu sangue para dentro do véu; assim fará expiação pelo santuário, por causa das imundícias dos filhos de Israel e das suas transgressões, segundo todos os seus pecados.",
    ),
    (
        "Levítico 16:29-30",
        "No mês sétimo, aos dez do mês, afligireis a vossa alma; porque naquele dia se fará expiação por vós, para purificar-vos; de todos os vossos pecados sereis purificados perante o Senhor.",
    ),
    (
        "Hebreus 8:1-5",
        "Temos tal sumo sacerdote, que está assentado nos céus à destra do trono da majestade, ministro do santuário e do verdadeiro tabernáculo, o qual o Senhor fundou e não o homem. Os sacerdotes servem de exemplo e sombra das coisas celestiais.",
    ),
    (
        "Hebreus 9:23-24",
        "De sorte que era bem necessário que as figuras das coisas que estão no céu assim se purificassem; mas as próprias coisas celestiais, com sacrifícios melhores do que estes. Porque Cristo não entrou num santuário feito por mãos, figura do verdadeiro, porém no mesmo céu, para agora comparecer por nós perante a face de Deus.",
    ),
    # Apocalipse 2-3 (21-25)
    (
        "Apocalipse 2:1-5",
        "Ao anjo da igreja que está em Éfeso escreve: Conheço as tuas obras e o teu trabalho; tenho, porém, contra ti que deixaste o teu primeiro amor. Lembra-te pois de onde caíste, e arrepende-te, e pratica as primeiras obras.",
    ),
    (
        "Apocalipse 2:8-10",
        "Ao anjo da igreja em Esmirna escreve: Eis que o diabo lançará alguns de vós na prisão para que sejais tentados; e tereis uma tribulação de dez dias. Sê fiel até à morte, e dar-te-ei a coroa da vida.",
    ),
    (
        "Apocalipse 2:12-20",
        "Ao anjo da igreja que está em Pérgamo escreve: Habitas onde está o trono de Satanás e tens aí os que seguem a doutrina de Balaão. E ao anjo da igreja de Tiatira escreve: Toleras que Jezabel ensine e engane os meus servos.",
    ),
    (
        "Apocalipse 3:1-8",
        "Ao anjo da igreja que está em Sardes escreve: Tens nome de que vives e estás morto. E ao anjo da igreja que está em Filadélfia escreve: Eis que diante de ti pus uma porta aberta, e ninguém a pode fechar; guardaste a minha palavra e não negaste o meu nome.",
    ),
    (
        "Apocalipse 3:14-20",
        "Ao anjo da igreja que está em Laodiceia escreve: Conheço as tuas obras, que nem és frio nem quente; porque és morno, vomitar-te-ei da minha boca. Aconselho-te que de mim compres ouro provado no fogo, vestidos brancos e colírio para ungires os teus olhos. Eis que estou à porta e bato.",
    ),
    # Apocalipse 6 e 8 (26-29)
    (
        "Apocalipse 6:1-8",
        "Olhei, e eis um cavalo branco; e o que estava assentado sobre ele tinha um arco e saiu vencendo. Saiu outro cavalo, vermelho, para tirar a paz da terra. Eis um cavalo preto, com uma balança na mão. E olhei, e eis um cavalo amarelo, e o que estava assentado sobre ele tinha por nome Morte.",
    ),
    (
        "Apocalipse 6:9-11",
        "E, havendo aberto o quinto selo, vi debaixo do altar as almas dos que foram mortos por amor da palavra de Deus. E clamavam com grande voz, dizendo: Até quando, ó verdadeiro e santo Dominador, não julgas e vingas o nosso sangue? E foram dadas a cada um deles compridas vestes brancas.",
    ),
    (
        "Apocalipse 6:12-14",
        "E, havendo aberto o sexto selo, houve um grande tremor de terra; e o sol tornou-se negro como saco de cilício, e a lua tornou-se como sangue; e as estrelas do céu caíram sobre a terra, como quando a figueira lança de si os seus figos verdes abalada por um vento forte.",
    ),
    (
        "Apocalipse 8:1",
        "E, havendo aberto o sétimo selo, fez-se silêncio no céu quase por meia hora.",
    ),
    # Apocalipse 11, 13 e 14 (30-33)
    (
        "Apocalipse 11:19",
        "E abriu-se no céu o templo de Deus, e a arca do seu concerto foi vista no seu templo; e houve relâmpagos, e vozes, e trovões, e terremotos e grande saraiva.",
    ),
    (
        "Apocalipse 13:11-17",
        "E vi subir da terra outra besta, e tinha dois chifres semelhantes aos de um cordeiro; e falava como o dragão. E faz que a todos os que não adorarem a imagem da besta sejam mortos, e que ninguém possa comprar ou vender, senão aquele que tiver o sinal ou marca da besta.",
    ),
    (
        "Apocalipse 14:6-8",
        "Vi outro anjo voar pelo meio do céu, e tinha o evangelho eterno, dizendo: Temei a Deus e dai-lhe glória, porque vinda é a hora do seu juízo; e adorai aquele que fez o céu, e a terra, e o mar, e as fontes das águas. E outro anjo seguiu, dizendo: Caiu, caiu Babilônia.",
    ),
    (
        "Apocalipse 14:9-12",
        "E seguiu-os o terceiro anjo, dizendo com grande voz: Se alguém adorar a besta e a sua imagem e receber o sinal na sua testa ou na sua mão, também tal beberá do vinho da ira de Deus. Aqui está a paciência dos santos; aqui estão os que guardam os mandamentos de Deus e a fé de Jesus.",
    ),
    # Apocalipse 20, 21 e 22 (34-37)
    (
        "Apocalipse 20:1-6",
        "Prendeu o dragão, a antiga serpente, e amarrou-o por mil anos. Bem-aventurado e santo aquele que tem parte na primeira ressurreição; sobre estes não tem poder a segunda morte; mas serão sacerdotes de Deus e de Cristo e reinarão com ele mil anos.",
    ),
    (
        "Apocalipse 21:1-5",
        "E vi um novo céu e uma nova terra. Vi a santa cidade, a nova Jerusalém, que de Deus descia do céu. Eis aqui o tabernáculo de Deus com os homens, pois com eles habitará. E Deus limpará de seus olhos toda lágrima; e não haverá mais morte, nem pranto, nem clamor, nem dor; porque já as primeiras coisas são passadas.",
    ),
    (
        "Apocalipse 22:1-5",
        "E mostrou-me o rio puro da água da vida, claro como cristal, que procedia do trono de Deus e do Cordeiro. No meio da sua praça e de uma e da outra banda do rio estava a árvore da vida, que produz doze frutos, dando seu fruto de mês em mês; e as folhas da árvore são para a saúde das nações.",
    ),
    (
        "Isaías 66:22-23",
        "Porque, como os céus novos e a terra nova que hei de fazer estarão diante da minha face, diz o Senhor, assim há de estar a vossa posteridade e o vosso nome. E será que desde uma lua nova até à outra, e desde um sábado até ao outro, virá toda a carne a adorar perante mim, diz o Senhor.",
    ),
    # Gênesis 6-9 e 1 Pedro 3 (38-40)
    (
        "Gênesis 6:8-14",
        "Noé, porém, achou graça aos olhos do Senhor. A terra, porém, estava corrompida diante da face de Deus; e encheu-se a terra de violência. Então disse Deus a Noé: Faze para ti uma arca da madeira de gofer; farás compartimentos na arca e a betumarás por dentro e por fora com betume.",
    ),
    (
        "Gênesis 7:17-23",
        "E esteve o dilúvio quarenta dias sobre a terra, e as águas cresceram e levantaram a arca sobre a terra. Assim foi destruído todo o ser vivente que havia sobre a face da terra; e ficou somente Noé e os que com ele estavam na arca.",
    ),
    (
        "Gênesis 9:12-16",
        "E disse Deus: Este é o sinal do concerto que ponho entre mim e vós e entre toda a alma vivente para gerações perpétuas: O meu arco tenho posto na nuvem; este será por sinal do concerto entre mim e a terra, e as águas não se tornarão mais em dilúvio para destruir toda a carne.",
    ),
    # Gênesis 2, Êxodo 20, Ezequiel 20, Marcos 2 (41-44)
    (
        "Gênesis 2:1-3",
        "Assim os céus, a terra e todo o seu exército foram acabados. E havendo Deus acabado no dia sétimo a sua obra, descansou no sétimo dia de toda a sua obra, que tinha feito. E abençoou Deus o dia sétimo e o santificou; porque nele descansou de toda a sua obra que Deus criara e fizera.",
    ),
    (
        "Êxodo 20:8-11",
        "Lembra-te do dia do sábado, para o santificar. Seis dias trabalharás e farás toda a tua obra, mas o sétimo dia é o sábado do Senhor teu Deus. Porque em seis dias fez o Senhor os céus e a terra, o mar e tudo que neles há, e ao sétimo dia descansou; portanto abençoou o Senhor o dia do sábado e o santificou.",
    ),
    (
        "Ezequiel 20:12",
        "E também lhes dei os meus sábados, para que servissem de sinal entre mim e eles, para que soubessem que eu sou o Senhor que os santifica.",
    ),
    (
        "Marcos 2:27-28",
        "E disse-lhes: O sábado foi feito por causa do homem, e não o homem por causa do sábado. Assim o Filho do Homem até do sábado é Senhor.",
    ),
    # Estado dos mortos e Segunda Vinda (45-47)
    (
        "Eclesiastes 9:5-6",
        "Porque os vivos sabem que hão de morrer, mas os mortos não sabem coisa nenhuma, nem tampouco terão eles jamais recompensa, mas a sua memória fica entregue ao esquecimento; e o seu amor, o seu ódio e a sua inveja já pereceram.",
    ),
    (
        "1 Tessalonicenses 4:16-17",
        "Porque o mesmo Senhor descerá do céu com alarido, e com voz de arcanjo, e com a trombeta de Deus; e os que morreram em Cristo ressuscitarão primeiro. Depois nós, os que ficarmos vivos, seremos arrebatados juntamente com eles nas nuvens, a encontrar o Senhor nos ares.",
    ),
    (
        "Apocalipse 1:7",
        "Eis que vem com as nuvens, e todo o olho o verá, até os mesmos que o traspassaram; e todas as tribos da terra se lamentarão sobre ele.",
    ),
    # Mateus 13:3-23 - Parábola do Semeador (48)
    (
        "Mateus 13:3-23",
        "Eis que o semeador saiu a semear. Uma parte da semente caiu à beira do caminho, e vieram as aves e a comeram; ouve a palavra e não a entende, e vem o maligno e arrebata o que foi semeado. Outra caiu em solo pedregoso, onde não havia muita terra; e, não tendo raiz, secou quando veio o sol, representando quem desiste na tribulação ou perseguição. Outra caiu entre espinhos, e os espinhos cresceram e a sufocaram; são os cuidados do mundo e o engano das riquezas que sufocam a palavra, tornando-a infrutífera. Mas a que caiu em boa terra é o que ouve e compreende a palavra, e dá fruto, produzindo a cem, a sessenta e a trinta por um.",
    ),
]

# Mapeamento auxiliar de referência -> 1-based id
PASSAGEM_ID = {ref: idx + 1 for idx, (ref, _) in enumerate(PASSAGENS)}


# Nós do Grafo (nome, tipo, aliases separados por | em minúsculas)
# >= 60 nós cobrindo todas as 9 rubricas + Daniel 7 + Estado dos Mortos
NOS: list[tuple[str, str, str]] = [
    # Daniel 2 e 7 - Símbolos e Impérios (1-17)
    ("Estatua_Daniel_2", "SIMBOLO", "estatua|estatua de nabucodonosor|estatua de daniel 2|grande estatua|sonho de nabucodonosor"),
    ("Cabeca_Ouro", "SIMBOLO", "cabeca de ouro|ouro|ouro fino|metal dourado"),
    ("Peito_Prata", "SIMBOLO", "peito de prata|bracos de prata|prata|peito e bracos de prata"),
    ("Ventre_Bronze", "SIMBOLO", "ventre de bronze|coxas de bronze|bronze|cobre"),
    ("Pernas_Ferro", "SIMBOLO", "pernas de ferro|ferro"),
    ("Pes_Ferro_Barro", "SIMBOLO", "pes de ferro e barro|ferro e barro|barro|pes da estatua|dedos dos pes"),
    ("Pedra_Sem_Maos", "SIMBOLO", "pedra|pedra sem maos|pedra cortada sem maos|rocha"),
    ("Babilonia", "IMPERIO", "babilonia|imperio babilonico|reino de babilonia|nabucodonosor|caldeus|babilonios"),
    ("Medo_Persia", "IMPERIO", "medo-persia|medo persa|medio persa|media persia|media-persia|persia|persas|medos|imperio medo persa|ciro"),
    ("Grecia", "IMPERIO", "grecia|imperio grego|gregos|macedonia|alexandre|alexandre o grande"),
    ("Roma", "IMPERIO", "roma|imperio romano|romanos|roma imperial|roma paga"),
    ("Reinos_Divididos", "IMPERIO", "reinos divididos|europa dividida|dez reinos|nacoes da europa|reino dividido|europa"),
    ("Reino_Eterno_Deus", "DOUTRINA", "reino eterno de deus|reino de deus|reino eterno|governo eterno|reino de cristo"),
    ("Leao_Alado", "SIMBOLO", "leao|leao alado|leao com asas|primeiro animal"),
    ("Urso", "SIMBOLO", "urso|segundo animal|urso com tres costelas"),
    ("Leopardo", "SIMBOLO", "leopardo|terceiro animal|leopardo com quatro asas"),
    ("Quarto_Animal", "SIMBOLO", "quarto animal|animal terrivel|dez chifres"),
    ("Chifre_Pequeno", "ENTIDADE_PROFETICA", "chifre pequeno|ponta pequena|poder perseguidor|1260 anos|538 a 1798"),
    ("Anciao_de_Dias", "ENTIDADE_DIVINA", "anciao de dias|pai eterno|juiz supremo"),
    # Daniel 3 (20-26)
    ("Planicie_Dura", "LUGAR", "planicie de dura|campo de dura|dura"),
    ("Imagem_Ouro_Dura", "SIMBOLO", "imagem de ouro|estatua de ouro|idolatria|adoracao forcada"),
    ("Tres_Jovens_Hebraicos", "PERSONAGEM", "sadraque|mesaque|abede nego|abede-nego|tres jovens|hananias|misael|azarias"),
    ("Fornalha_Ardente", "EVENTO", "fornalha|fornalha ardente|fornalha de fogo|chamas"),
    ("Quarto_Homem", "ENTIDADE_DIVINA", "quarto homem|filho de deus|quarto ser"),
    ("Fidelidade_a_Deus", "PRINCIPIO", "fidelidade|lealdade|obediencia a deus|obedecer a deus|coragem"),
    ("Segundo_Mandamento", "LEI", "segundo mandamento|2 mandamento|nao adorar imagens|recusa a idolatria"),
    # Daniel 8-9 e Santuário (27-41)
    ("Profecia_2300_Dias", "PROFECIA", "2300 dias|2300 tardes e manhas|duas mil e trezentas tardes e manhas|2300 anos|daniel 8 14"),
    ("Principio_Dia_Ano", "PRINCIPIO", "principio dia-ano|dia ano|dia por ano|um dia por um ano|ezequiel 4 6|numeros 14 34"),
    ("Decreto_457aC", "MARCO_HISTORICO", "457|457 ac|457 a.c|decreto de 457|decreto de artaxerxes|artaxerxes|esdras 7|restauracao de jerusalem"),
    ("Setenta_Semanas", "PROFECIA", "70 semanas|setenta semanas|490 anos|daniel 9|daniel 9 24"),
    ("Batismo_27dC", "MARCO_HISTORICO", "27 dc|27 d.c|batismo de jesus|batismo de cristo|ungido|messias principe"),
    ("Cruz_31dC", "MARCO_HISTORICO", "31 dc|31 d.c|cruz|crucificacao|morte de cristo|sacrificio de cristo|metade da semana"),
    ("Fim_70_Semanas_34dC", "MARCO_HISTORICO", "34 dc|34 d.c|fim das 70 semanas|apedrejamento de estevao|evangelho aos gentios"),
    ("Purificacao_Santuario_1844", "MARCO_HISTORICO", "1844|22 de outubro de 1844|purificacao do santuario|juizo investigativo|juizo pre-advento"),
    ("Santuario_Celestial", "DOUTRINA", "santuario celestial|santuario no ceu|verdadeiro tabernaculo|hebreus 8|hebreus 9"),
    ("Tabernaculo_Terrestre", "SIMBOLO", "tabernaculo terrestre|santuario terrestre|sombra das coisas celestiais|levitico 16"),
    ("Lugar_Santo", "LUGAR", "lugar santo|servico diario|tamid|intercessao diaria"),
    ("Lugar_Santissimo", "LUGAR", "lugar santissimo|santo dos santos|arca da alianca|propiciatorio"),
    ("Dia_da_Expiacao", "EVENTO", "dia da expiacao|yom kippur|expiacao|bode emissario|azazel"),
    ("Jesus_Cristo", "ENTIDADE_DIVINA", "jesus|cristo|jesus cristo|cordeiro|messias|sumo sacerdote|senhor do sabado"),
    ("Segunda_Vinda", "EVENTO", "segunda vinda|volta de jesus|retorno de cristo|parusia|vinda nas nuvens|todo olho o vera"),
    # Apocalipse 2-3 - Sete Igrejas (42-49)
    ("Sete_Igrejas", "PROFECIA", "sete igrejas|7 igrejas|eras da igreja|apocalipse 2|apocalipse 3"),
    ("Efeso", "IGREJA_ERA", "efeso|igreja de efeso|primeiro amor|era apostolica"),
    ("Esmirna", "IGREJA_ERA", "esmirna|igreja de esmirna|dez dias|tribulacao|martirio"),
    ("Pergamo", "IGREJA_ERA", "pergamo|igreja de pergamo|compromisso|doutrina de balaao|trono de satanas"),
    ("Tiatira", "IGREJA_ERA", "tiatira|igreja de tiatira|idade media|jezabel|trevas medievais"),
    ("Sardes", "IGREJA_ERA", "sardes|igreja de sardes|reforma protestante|tens nome de que vives"),
    ("Filadelfia", "IGREJA_ERA", "filadelfia|igreja de filadelfia|amor fraternal|porta aberta|avivamento"),
    ("Laodiceia", "IGREJA_ERA", "laodiceia|igreja de laodiceia|morno|mornidao|estou a porta e bato|ouro provado|vestes brancas|colirio"),
    # Apocalipse 6 e 8 - Sete Selos (50-58)
    ("Sete_Selos", "PROFECIA", "sete selos|7 selos|apocalipse 6"),
    ("Cavalo_Branco", "SIMBOLO", "cavalo branco|pureza apostolica|evangelho vitorioso"),
    ("Cavalo_Vermelho", "SIMBOLO", "cavalo vermelho|perseguicao|derramamento de sangue"),
    ("Cavalo_Preto", "SIMBOLO", "cavalo preto|trevas doutrinarias|fome da palavra|balanca"),
    ("Cavalo_Amarelo", "SIMBOLO", "cavalo amarelo|morte espiritual|inquisicao"),
    ("Quinto_Selo", "EVENTO", "quinto selo|5 selo|almas debaixo do altar|clamor dos martires|ate quando"),
    ("Sexto_Selo", "EVENTO", "sexto selo|6 selo|sinais cosmicos|terremoto de lisboa|1755|dia escuro|1780|queda das estrelas|1833"),
    ("Setimo_Selo", "EVENTO", "setimo selo|7 selo|silencio no ceu|meia hora|apocalipse 8 1"),
    # Apocalipse 13 e 14 - Três Mensagens Angélicas (59-64)
    ("Primeiro_Anjo", "MENSAGEM", "primeiro anjo|1 anjo|evangelho eterno|hora do juizo|adorai o criador"),
    ("Segundo_Anjo", "MENSAGEM", "segundo anjo|2 anjo|babilonia caiu|queda de babilonia|babilonia espiritual"),
    ("Terceiro_Anjo", "MENSAGEM", "terceiro anjo|3 anjo|advertencia contra a besta|ira de deus"),
    ("Marca_da_Besta", "SIMBOLO", "marca da besta|sinal da besta|666|imagem da besta|adoracao falsa"),
    ("Besta_da_Terra", "ENTIDADE_PROFETICA", "besta da terra|dois chifres de cordeiro|estados unidos|apocalipse 13 11"),
    ("Remanescente_Fiel", "POVO", "remanescente|remanescente fiel|povo de deus|mandamentos de deus|fe de jesus|apocalipse 14 12"),
    # Apocalipse 20-22 - Milênio e Nova Jerusalém (65-69)
    ("Milenio", "PROFECIA", "milenio|mil anos|1000 anos|apocalipse 20|primeira ressurreicao|segunda morte"),
    ("Nova_Jerusalem", "LUGAR", "nova jerusalem|santa cidade|cidade santa|apocalipse 21"),
    ("Nova_Terra", "LUGAR", "nova terra|novo ceu e nova terra|paraiso restaurado|sem morte|sem lagrimas|sem dor"),
    ("Tabernaculo_Deus_Homens", "DOUTRINA", "tabernaculo de deus com os homens|deus com os homens|habitara com eles|face a face"),
    ("Rio_Arvore_da_Vida", "SIMBOLO", "rio da agua da vida|arvore da vida|doze frutos|apocalipse 22"),
    # Gênesis 6-9 - Dilúvio (70-74)
    ("Corrupcao_Pre_Diluviana", "EVENTO", "corrupcao da terra|violencia|maldade humana|genesis 6"),
    ("Noe", "PERSONAGEM", "noe|pregador da justica|fe de noe|obediencia de noe"),
    ("Arca_de_Noe", "SIMBOLO", "arca|arca de noe|madeira de gofer|oito pessoas|oito almas"),
    ("Diluvio", "EVENTO", "diluvio|aguas do diluvio|juizo universal|quarenta dias de chuva"),
    ("Alianca_Arco_Iris", "SIMBOLO", "arco-iris|arco iris|arco nas nuvens|alianca|promessa de deus|genesis 9"),
    # Êxodo 20 - Sábado e Lei (75-79)
    ("Sabado", "DOUTRINA", "sabado|setimo dia|dia do senhor|descanso sabatico|exodo 20"),
    ("Quarto_Mandamento", "LEI", "quarto mandamento|4 mandamento|lembra-te do dia do sabado|decalogo|dez mandamentos|lei de deus"),
    ("Criacao", "EVENTO", "criacao|semana da criacao|memorial da criacao|seis dias|genesis 2|criador"),
    ("Selo_de_Deus", "SIMBOLO", "selo de deus|selo do deus vivo|sinal de santificacao|ezequiel 20 12|nome titulo jurisdicao"),
    # Estado dos Mortos (80)
    ("Estado_dos_Mortos", "DOUTRINA", "estado dos mortos|sono da morte|sono inconsciente|eclesiastes 9 5|ressurreicao"),
    # Mateus 13:3-23 - Parábola do Semeador (81-89)
    ("Semente", "SIMBOLO", "semente|palavra|palavra de deus|mensagem do reino|evangelho"),
    ("Beira_do_Caminho", "SOLO", "beira do caminho|caminho|coração sem entendimento|coracao sem entendimento|não entende|nao entende"),
    ("Aves", "AGENTE", "aves|pássaros|passaros|maligno|inimigo|diabo"),
    ("Solo_Pedregoso", "SOLO", "solo pedregoso|pedregoso|pedregais|pedras|fé superficial|fe superficial"),
    ("Raiz", "CONCEITO", "raiz|raízes|raizes|profundidade|firmeza"),
    ("Sol", "AGENTE", "sol|calor|tribulação|tribulacao|perseguição|perseguicao|provação|provacao"),
    ("Espinhos", "SOLO", "espinhos|espinheiros|preocupações|preocupacoes|cuidados do mundo|riquezas|engano das riquezas"),
    ("Boa_Terra", "SOLO", "boa terra|terra boa|solo fértil|solo fertil|terra fértil|terra fertil|ouve e compreende"),
    ("Fruto", "CONCEITO", "fruto|frutos|colheita|perseverança|perseveranca|produz fruto|cem por um"),
]

# Arestas dirigidas: (origem_nome, destino_nome, relacao, peso, referencia_passagem_ou_None)
# Inclui explicitamente as 3 cadeias cronológicas SUCEDIDO_POR exigidas + relações semânticas ricas (> 120 arestas)
ARESTAS: list[tuple[str, str, str, float, str | None]] = [
    # --- Cadeia cronológica Daniel 2 & 7 (SUCEDIDO_POR) ---
    ("Babilonia", "Medo_Persia", "SUCEDIDO_POR", 1.0, "Daniel 2:37-40"),
    ("Medo_Persia", "Grecia", "SUCEDIDO_POR", 1.0, "Daniel 2:37-40"),
    ("Grecia", "Roma", "SUCEDIDO_POR", 1.0, "Daniel 2:37-40"),
    ("Roma", "Reinos_Divididos", "SUCEDIDO_POR", 1.0, "Daniel 2:41-43"),
    ("Reinos_Divididos", "Reino_Eterno_Deus", "SUCEDIDO_POR", 1.0, "Daniel 2:44-45"),

    # --- Cadeia cronológica Apocalipse 2-3 (SUCEDIDO_POR) ---
    ("Efeso", "Esmirna", "SUCEDIDO_POR", 1.0, "Apocalipse 2:8-10"),
    ("Esmirna", "Pergamo", "SUCEDIDO_POR", 1.0, "Apocalipse 2:12-20"),
    ("Pergamo", "Tiatira", "SUCEDIDO_POR", 1.0, "Apocalipse 2:12-20"),
    ("Tiatira", "Sardes", "SUCEDIDO_POR", 1.0, "Apocalipse 3:1-8"),
    ("Sardes", "Filadelfia", "SUCEDIDO_POR", 1.0, "Apocalipse 3:1-8"),
    ("Filadelfia", "Laodiceia", "SUCEDIDO_POR", 1.0, "Apocalipse 3:14-20"),

    # --- Cadeia cronológica Daniel 8-9 / 2300 Dias (SUCEDIDO_POR) ---
    ("Decreto_457aC", "Batismo_27dC", "SUCEDIDO_POR", 1.0, "Daniel 9:24-25"),
    ("Batismo_27dC", "Cruz_31dC", "SUCEDIDO_POR", 1.0, "Daniel 9:26-27"),
    ("Cruz_31dC", "Fim_70_Semanas_34dC", "SUCEDIDO_POR", 1.0, "Daniel 9:26-27"),
    ("Fim_70_Semanas_34dC", "Purificacao_Santuario_1844", "SUCEDIDO_POR", 1.0, "Daniel 8:14"),

    # --- Daniel 2: símbolos -> impérios ---
    ("Cabeca_Ouro", "Babilonia", "SIMBOLIZA", 1.0, "Daniel 2:37-40"),
    ("Peito_Prata", "Medo_Persia", "SIMBOLIZA", 1.0, "Daniel 2:37-40"),
    ("Ventre_Bronze", "Grecia", "SIMBOLIZA", 1.0, "Daniel 2:37-40"),
    ("Pernas_Ferro", "Roma", "SIMBOLIZA", 1.0, "Daniel 2:37-40"),
    ("Pes_Ferro_Barro", "Reinos_Divididos", "SIMBOLIZA", 1.0, "Daniel 2:41-43"),
    ("Pedra_Sem_Maos", "Reino_Eterno_Deus", "SIMBOLIZA", 1.0, "Daniel 2:44-45"),
    ("Pedra_Sem_Maos", "Jesus_Cristo", "REPRESENTA", 0.95, "Daniel 2:44-45"),
    ("Pedra_Sem_Maos", "Segunda_Vinda", "CUMPRE_EM", 0.95, "Daniel 2:44-45"),
    ("Estatua_Daniel_2", "Cabeca_Ouro", "CONECTADO_A", 0.85, "Daniel 2:31-35"),
    ("Estatua_Daniel_2", "Peito_Prata", "CONECTADO_A", 0.85, "Daniel 2:31-35"),
    ("Estatua_Daniel_2", "Ventre_Bronze", "CONECTADO_A", 0.85, "Daniel 2:31-35"),
    ("Estatua_Daniel_2", "Pernas_Ferro", "CONECTADO_A", 0.85, "Daniel 2:31-35"),
    ("Estatua_Daniel_2", "Pes_Ferro_Barro", "CONECTADO_A", 0.85, "Daniel 2:31-35"),
    ("Segunda_Vinda", "Reino_Eterno_Deus", "RESULTA_EM", 1.0, "Daniel 2:44-45"),

    # --- Daniel 7: paralelos com Daniel 2 + Chifre Pequeno ---
    ("Leao_Alado", "Babilonia", "SIMBOLIZA", 1.0, "Daniel 7:3-7"),
    ("Urso", "Medo_Persia", "SIMBOLIZA", 1.0, "Daniel 7:3-7"),
    ("Leopardo", "Grecia", "SIMBOLIZA", 1.0, "Daniel 7:3-7"),
    ("Quarto_Animal", "Roma", "SIMBOLIZA", 1.0, "Daniel 7:3-7"),
    ("Leao_Alado", "Cabeca_Ouro", "CORRESPONDE_A", 0.9, "Daniel 7:3-7"),
    ("Urso", "Peito_Prata", "CORRESPONDE_A", 0.9, "Daniel 7:3-7"),
    ("Leopardo", "Ventre_Bronze", "CORRESPONDE_A", 0.9, "Daniel 7:3-7"),
    ("Quarto_Animal", "Pernas_Ferro", "CORRESPONDE_A", 0.9, "Daniel 7:3-7"),
    ("Quarto_Animal", "Reinos_Divididos", "SUCEDIDO_POR", 0.9, "Daniel 7:24-27"),
    ("Reinos_Divididos", "Chifre_Pequeno", "SUCEDIDO_POR", 0.9, "Daniel 7:8-10"),
    ("Chifre_Pequeno", "Quarto_Mandamento", "OPOE_SE_A", 0.95, "Daniel 7:24-27"),
    ("Chifre_Pequeno", "Sabado", "OPOE_SE_A", 0.9, "Daniel 7:24-27"),
    ("Anciao_de_Dias", "Purificacao_Santuario_1844", "CONECTADO_A", 0.9, "Daniel 7:8-10"),
    ("Anciao_de_Dias", "Reino_Eterno_Deus", "RESULTA_EM", 0.9, "Daniel 7:24-27"),

    # --- Daniel 3: Fornalha Ardente ---
    ("Planicie_Dura", "Imagem_Ouro_Dura", "CONECTADO_A", 0.9, "Daniel 3:1-6"),
    ("Imagem_Ouro_Dura", "Babilonia", "CONECTADO_A", 0.85, "Daniel 3:1-6"),
    ("Tres_Jovens_Hebraicos", "Imagem_Ouro_Dura", "OPOE_SE_A", 1.0, "Daniel 3:16-18"),
    ("Tres_Jovens_Hebraicos", "Fidelidade_a_Deus", "REPRESENTA", 1.0, "Daniel 3:16-18"),
    ("Segundo_Mandamento", "Fidelidade_a_Deus", "FUNDAMENTA", 0.95, "Daniel 3:16-18"),
    ("Tres_Jovens_Hebraicos", "Fornalha_Ardente", "CONECTADO_A", 0.95, "Daniel 3:24-27"),
    ("Quarto_Homem", "Jesus_Cristo", "REPRESENTA", 1.0, "Daniel 3:24-27"),
    ("Quarto_Homem", "Fornalha_Ardente", "CONECTADO_A", 0.95, "Daniel 3:24-27"),
    ("Imagem_Ouro_Dura", "Marca_da_Besta", "CORRESPONDE_A", 0.85, "Apocalipse 13:11-17"),

    # --- Daniel 8-9 e Santuário Celestial ---
    ("Principio_Dia_Ano", "Profecia_2300_Dias", "FUNDAMENTA", 1.0, "Ezequiel 4:6"),
    ("Principio_Dia_Ano", "Setenta_Semanas", "FUNDAMENTA", 1.0, "Números 14:34"),
    ("Decreto_457aC", "Profecia_2300_Dias", "FUNDAMENTA", 1.0, "Esdras 7:7-13"),
    ("Decreto_457aC", "Setenta_Semanas", "FUNDAMENTA", 1.0, "Daniel 9:24-25"),
    ("Setenta_Semanas", "Profecia_2300_Dias", "CONECTADO_A", 0.95, "Daniel 9:24-25"),
    ("Batismo_27dC", "Jesus_Cristo", "CUMPRE_EM", 1.0, "Daniel 9:24-25"),
    ("Cruz_31dC", "Jesus_Cristo", "CUMPRE_EM", 1.0, "Daniel 9:26-27"),
    ("Profecia_2300_Dias", "Purificacao_Santuario_1844", "RESULTA_EM", 1.0, "Daniel 8:14"),
    ("Tabernaculo_Terrestre", "Santuario_Celestial", "SIMBOLIZA", 1.0, "Hebreus 8:1-5"),
    ("Jesus_Cristo", "Santuario_Celestial", "CONECTADO_A", 1.0, "Hebreus 9:23-24"),
    ("Cruz_31dC", "Lugar_Santo", "RESULTA_EM", 0.9, "Hebreus 9:23-24"),
    ("Lugar_Santo", "Lugar_Santissimo", "SUCEDIDO_POR", 0.95, "Hebreus 9:23-24"),
    ("Dia_da_Expiacao", "Purificacao_Santuario_1844", "SIMBOLIZA", 1.0, "Levítico 16:15-16"),
    ("Purificacao_Santuario_1844", "Lugar_Santissimo", "CUMPRE_EM", 1.0, "Levítico 16:29-30"),
    ("Purificacao_Santuario_1844", "Dia_da_Expiacao", "CORRESPONDE_A", 0.95, "Levítico 16:29-30"),
    ("Lugar_Santissimo", "Quarto_Mandamento", "CONECTADO_A", 0.9, "Apocalipse 11:19"),

    # --- Apocalipse 2-3: Sete Igrejas ---
    ("Sete_Igrejas", "Efeso", "CONECTADO_A", 0.9, "Apocalipse 2:1-5"),
    ("Sete_Igrejas", "Esmirna", "CONECTADO_A", 0.9, "Apocalipse 2:8-10"),
    ("Sete_Igrejas", "Pergamo", "CONECTADO_A", 0.9, "Apocalipse 2:12-20"),
    ("Sete_Igrejas", "Tiatira", "CONECTADO_A", 0.9, "Apocalipse 2:12-20"),
    ("Sete_Igrejas", "Sardes", "CONECTADO_A", 0.9, "Apocalipse 3:1-8"),
    ("Sete_Igrejas", "Filadelfia", "CONECTADO_A", 0.9, "Apocalipse 3:1-8"),
    ("Sete_Igrejas", "Laodiceia", "CONECTADO_A", 0.9, "Apocalipse 3:14-20"),
    ("Filadelfia", "Santuario_Celestial", "CONECTADO_A", 0.85, "Apocalipse 3:1-8"),
    ("Laodiceia", "Jesus_Cristo", "CONECTADO_A", 0.9, "Apocalipse 3:14-20"),
    ("Laodiceia", "Purificacao_Santuario_1844", "CORRESPONDE_A", 0.85, "Apocalipse 3:14-20"),

    # --- Apocalipse 6 e 8: Sete Selos ---
    ("Sete_Selos", "Cavalo_Branco", "CONECTADO_A", 0.9, "Apocalipse 6:1-8"),
    ("Sete_Selos", "Cavalo_Vermelho", "CONECTADO_A", 0.9, "Apocalipse 6:1-8"),
    ("Sete_Selos", "Cavalo_Preto", "CONECTADO_A", 0.9, "Apocalipse 6:1-8"),
    ("Sete_Selos", "Cavalo_Amarelo", "CONECTADO_A", 0.9, "Apocalipse 6:1-8"),
    ("Cavalo_Branco", "Cavalo_Vermelho", "SUCEDIDO_POR", 0.95, "Apocalipse 6:1-8"),
    ("Cavalo_Vermelho", "Cavalo_Preto", "SUCEDIDO_POR", 0.95, "Apocalipse 6:1-8"),
    ("Cavalo_Preto", "Cavalo_Amarelo", "SUCEDIDO_POR", 0.95, "Apocalipse 6:1-8"),
    ("Cavalo_Amarelo", "Quinto_Selo", "SUCEDIDO_POR", 0.95, "Apocalipse 6:9-11"),
    ("Quinto_Selo", "Sexto_Selo", "SUCEDIDO_POR", 0.95, "Apocalipse 6:12-14"),
    ("Sexto_Selo", "Setimo_Selo", "SUCEDIDO_POR", 0.95, "Apocalipse 8:1"),
    ("Cavalo_Branco", "Efeso", "CORRESPONDE_A", 0.85, "Apocalipse 6:1-8"),
    ("Cavalo_Vermelho", "Esmirna", "CORRESPONDE_A", 0.85, "Apocalipse 6:1-8"),
    ("Cavalo_Preto", "Pergamo", "CORRESPONDE_A", 0.85, "Apocalipse 6:1-8"),
    ("Cavalo_Amarelo", "Tiatira", "CORRESPONDE_A", 0.85, "Apocalipse 6:1-8"),
    ("Setimo_Selo", "Segunda_Vinda", "CUMPRE_EM", 0.95, "Apocalipse 8:1"),

    # --- Apocalipse 13 e 14: Três Mensagens Angélicas ---
    ("Primeiro_Anjo", "Segundo_Anjo", "SUCEDIDO_POR", 0.95, "Apocalipse 14:6-8"),
    ("Segundo_Anjo", "Terceiro_Anjo", "SUCEDIDO_POR", 0.95, "Apocalipse 14:9-12"),
    ("Primeiro_Anjo", "Purificacao_Santuario_1844", "CONECTADO_A", 0.95, "Apocalipse 14:6-8"),
    ("Primeiro_Anjo", "Criacao", "FUNDAMENTA", 0.95, "Apocalipse 14:6-8"),
    ("Primeiro_Anjo", "Sabado", "CONECTADO_A", 0.9, "Apocalipse 14:6-8"),
    ("Terceiro_Anjo", "Marca_da_Besta", "OPOE_SE_A", 1.0, "Apocalipse 14:9-12"),
    ("Besta_da_Terra", "Marca_da_Besta", "RESULTA_EM", 0.95, "Apocalipse 13:11-17"),
    ("Marca_da_Besta", "Selo_de_Deus", "OPOE_SE_A", 1.0, "Apocalipse 14:9-12"),
    ("Terceiro_Anjo", "Remanescente_Fiel", "RESULTA_EM", 0.95, "Apocalipse 14:9-12"),
    ("Remanescente_Fiel", "Quarto_Mandamento", "CONECTADO_A", 0.95, "Apocalipse 14:9-12"),
    ("Remanescente_Fiel", "Jesus_Cristo", "CONECTADO_A", 0.95, "Apocalipse 14:9-12"),

    # --- Apocalipse 20-22: Milênio e Nova Jerusalém ---
    ("Segunda_Vinda", "Milenio", "RESULTA_EM", 1.0, "Apocalipse 20:1-6"),
    ("Milenio", "Nova_Jerusalem", "SUCEDIDO_POR", 0.95, "Apocalipse 21:1-5"),
    ("Nova_Jerusalem", "Nova_Terra", "CONECTADO_A", 1.0, "Apocalipse 21:1-5"),
    ("Nova_Terra", "Tabernaculo_Deus_Homens", "CONECTADO_A", 1.0, "Apocalipse 21:1-5"),
    ("Nova_Jerusalem", "Rio_Arvore_da_Vida", "CONECTADO_A", 1.0, "Apocalipse 22:1-5"),
    ("Reino_Eterno_Deus", "Nova_Terra", "CUMPRE_EM", 1.0, "Apocalipse 21:1-5"),
    ("Sabado", "Nova_Terra", "CUMPRE_EM", 0.9, "Isaías 66:22-23"),

    # --- Gênesis 6-9: Dilúvio ---
    ("Corrupcao_Pre_Diluviana", "Diluvio", "RESULTA_EM", 1.0, "Gênesis 6:8-14"),
    ("Noe", "Fidelidade_a_Deus", "REPRESENTA", 0.95, "Gênesis 6:8-14"),
    ("Noe", "Arca_de_Noe", "CONECTADO_A", 1.0, "Gênesis 6:8-14"),
    ("Arca_de_Noe", "Diluvio", "CONECTADO_A", 1.0, "Gênesis 7:17-23"),
    ("Diluvio", "Alianca_Arco_Iris", "RESULTA_EM", 1.0, "Gênesis 9:12-16"),
    ("Diluvio", "Segunda_Vinda", "CORRESPONDE_A", 0.8, "Gênesis 7:17-23"),

    # --- Êxodo 20: Sábado e Selo de Deus ---
    ("Criacao", "Sabado", "FUNDAMENTA", 1.0, "Gênesis 2:1-3"),
    ("Quarto_Mandamento", "Sabado", "FUNDAMENTA", 1.0, "Êxodo 20:8-11"),
    ("Sabado", "Selo_de_Deus", "REPRESENTA", 1.0, "Ezequiel 20:12"),
    ("Quarto_Mandamento", "Selo_de_Deus", "CONECTADO_A", 0.95, "Êxodo 20:8-11"),
    ("Jesus_Cristo", "Sabado", "FUNDAMENTA", 0.95, "Marcos 2:27-28"),

    # --- Estado dos Mortos e Segunda Vinda ---
    ("Estado_dos_Mortos", "Segunda_Vinda", "CONECTADO_A", 0.95, "1 Tessalonicenses 4:16-17"),
    ("Segunda_Vinda", "Estado_dos_Mortos", "RESULTA_EM", 0.9, "1 Tessalonicenses 4:16-17"),
    ("Jesus_Cristo", "Segunda_Vinda", "CONECTADO_A", 1.0, "Apocalipse 1:7"),
    ("Estado_dos_Mortos", "Milenio", "CONECTADO_A", 0.9, "Apocalipse 20:1-6"),

    # --- Mateus 13:3-23: Parábola do Semeador (9 arestas) ---
    ("Semente", "Beira_do_Caminho", "CAI_EM", 1.0, "Mateus 13:3-23"),
    ("Aves", "Beira_do_Caminho", "ROUBA_EM", 1.0, "Mateus 13:3-23"),
    ("Semente", "Solo_Pedregoso", "CAI_EM", 1.0, "Mateus 13:3-23"),
    ("Solo_Pedregoso", "Raiz", "CARECE_DE", 1.0, "Mateus 13:3-23"),
    ("Sol", "Solo_Pedregoso", "QUEIMA_EM", 1.0, "Mateus 13:3-23"),
    ("Semente", "Espinhos", "CAI_EM", 1.0, "Mateus 13:3-23"),
    ("Espinhos", "Semente", "SUFOCA_EM", 1.0, "Mateus 13:3-23"),
    ("Semente", "Boa_Terra", "CAI_EM", 1.0, "Mateus 13:3-23"),
    ("Boa_Terra", "Fruto", "PRODUZ", 1.0, "Mateus 13:3-23"),
]


def build_db(db_path: Path = DB_PATH) -> None:
    db_path.parent.mkdir(parents=True, exist_ok=True)
    if db_path.exists():
        db_path.unlink()

    conn = sqlite3.connect(str(db_path))
    try:
        conn.executescript(SCHEMA_SQL)

        # 1. Inserir passagens
        conn.executemany(
            "INSERT INTO passagens (id, referencia, texto) VALUES (?, ?, ?)",
            [(idx + 1, ref, txt) for idx, (ref, txt) in enumerate(PASSAGENS)],
        )
        # Popular FTS5 a partir da tabela externa
        conn.execute("INSERT INTO passagens_fts(passagens_fts) VALUES('rebuild')")

        # 2. Inserir nós
        conn.executemany(
            "INSERT INTO grafo_nos (id, nome, tipo, aliases) VALUES (?, ?, ?, ?)",
            [(idx + 1, nome, tipo, aliases) for idx, (nome, tipo, aliases) in enumerate(NOS)],
        )
        node_id_by_name = {nome: idx + 1 for idx, (nome, _, _) in enumerate(NOS)}

        # 3. Validar e inserir arestas
        aresta_rows = []
        for origem, destino, relacao, peso, ref in ARESTAS:
            if origem not in node_id_by_name:
                raise KeyError(f"Nó de origem desconhecido: {origem}")
            if destino not in node_id_by_name:
                raise KeyError(f"Nó de destino desconhecido: {destino}")
            pid = PASSAGEM_ID[ref] if ref is not None else None
            aresta_rows.append((node_id_by_name[origem], node_id_by_name[destino], relacao, peso, pid))

        conn.executemany(
            "INSERT INTO grafo_arestas (origem_id, destino_id, relacao, peso, passagem_id) VALUES (?, ?, ?, ?, ?)",
            aresta_rows,
        )

        conn.commit()
        conn.execute("VACUUM")
        conn.commit()
    finally:
        conn.close()


def run_self_tests(db_path: Path = DB_PATH) -> dict:
    assert db_path.exists(), f"DB não encontrado: {db_path}"
    size_bytes = db_path.stat().st_size
    assert size_bytes < 500 * 1024, f"DB muito grande: {size_bytes} bytes"

    conn = sqlite3.connect(str(db_path))
    try:
        n_passagens = conn.execute("SELECT COUNT(*) FROM passagens").fetchone()[0]
        n_nos = conn.execute("SELECT COUNT(*) FROM grafo_nos").fetchone()[0]
        n_arestas = conn.execute("SELECT COUNT(*) FROM grafo_arestas").fetchone()[0]

        assert n_passagens >= 35, f"Esperado >= 35 passagens, obtido {n_passagens}"
        assert n_nos >= 60, f"Esperado >= 60 nós, obtido {n_nos}"
        assert n_arestas >= 100, f"Esperado >= 100 arestas, obtido {n_arestas}"

        # Self-test 1: FTS5 BM25 (sem acentos, testando remove_diacritics 2, prefixo e OR)
        fts_queries = [
            "ouro prata bronze ferro",
            "babilonia OR ouro OR prata OR bronze OR ferro",
            "purific* santuario",
            "sabado setimo dia",
            "laodiceia morno colirio",
            "noe arca diluvio",
            "semeador semente espinhos boa terra fruto",
        ]
        fts_results = {}
        for q in fts_queries:
            rows = conn.execute(
                """
                SELECT p.referencia, bm25(passagens_fts) AS rank
                FROM passagens_fts
                JOIN passagens p ON p.id = passagens_fts.rowid
                WHERE passagens_fts MATCH ?
                ORDER BY rank ASC
                LIMIT 3
                """,
                (q,),
            ).fetchall()
            assert len(rows) > 0, f"FTS5 falhou para query: {q}"
            fts_results[q] = rows

        # Carregar grafo em memória para PPR e BFS
        nodes = {r[0]: r[1] for r in conn.execute("SELECT id, nome FROM grafo_nos").fetchall()}
        id_by_name = {v: k for k, v in nodes.items()}
        adj_out: dict[int, list[tuple[int, float, str]]] = defaultdict(list)
        adj_undirected: dict[int, list[int]] = defaultdict(list)
        for u, v, rel, w in conn.execute(
            "SELECT origem_id, destino_id, relacao, peso FROM grafo_arestas"
        ).fetchall():
            adj_out[u].append((v, float(w), rel))
            adj_undirected[u].append(v)
            adj_undirected[v].append(u)

        # Self-test 2: Personalized PageRank (PPR) a partir de sementes (ex: Cabeca_Ouro + Babilonia)
        seeds = [id_by_name["Cabeca_Ouro"], id_by_name["Babilonia"]]
        alpha = 0.85
        n_total = len(nodes)
        ppr = {nid: 0.0 for nid in nodes}
        seed_vec = {nid: (1.0 / len(seeds) if nid in seeds else 0.0) for nid in nodes}
        ppr = dict(seed_vec)
        for _ in range(25):
            new_ppr = {nid: (1.0 - alpha) * seed_vec[nid] for nid in nodes}
            for u in nodes:
                nbrs = adj_out.get(u, [])
                if not nbrs:
                    # dangling node redistribui para seeds
                    for s in seeds:
                        new_ppr[s] += alpha * ppr[u] / len(seeds)
                else:
                    total_w = sum(w for _, w, _ in nbrs)
                    for v, w, _ in nbrs:
                        new_ppr[v] += alpha * ppr[u] * (w / total_w)
            ppr = new_ppr

        top_ppr = sorted(
            [(nodes[nid], score) for nid, score in ppr.items()],
            key=lambda x: x[1],
            reverse=True,
        )[:8]
        top_names = {name for name, _ in top_ppr}
        assert "Medo_Persia" in top_names and "Grecia" in top_names, (
            f"PPR não propagou cadeia sucessória esperada: {top_ppr}"
        )

        # Self-test 3: BFS menor caminho (2-3 saltos semânticos + cadeias SUCEDIDO_POR)
        def bfs_path(start_name: str, goal_name: str, rel_filter: str | None = None) -> list[str]:
            s = id_by_name[start_name]
            g = id_by_name[goal_name]
            q = deque([(s, [s])])
            visited = {s}
            while q:
                cur, path = q.popleft()
                if cur == g:
                    return [nodes[x] for x in path]
                for nxt, _, rel in adj_out.get(cur, []):
                    if rel_filter is not None and rel != rel_filter:
                        continue
                    if nxt not in visited:
                        visited.add(nxt)
                        q.append((nxt, path + [nxt]))
            return []

        path_dn2 = bfs_path("Cabeca_Ouro", "Grecia")
        assert len(path_dn2) == 4, f"BFS Cabeca_Ouro -> Grecia inesperado: {path_dn2}"

        path_dn2_cron = bfs_path("Babilonia", "Reino_Eterno_Deus", rel_filter="SUCEDIDO_POR")
        assert len(path_dn2_cron) == 6, f"BFS cadeia Dn 2 inesperado: {path_dn2_cron}"

        path_2300_sem = bfs_path("Decreto_457aC", "Purificacao_Santuario_1844")
        assert len(path_2300_sem) == 3, f"BFS 2300 dias semântico inesperado: {path_2300_sem}"

        path_2300_cron = bfs_path("Decreto_457aC", "Purificacao_Santuario_1844", rel_filter="SUCEDIDO_POR")
        assert len(path_2300_cron) == 5, f"BFS 2300 dias cronológico inesperado: {path_2300_cron}"

        path_igrejas = bfs_path("Efeso", "Laodiceia", rel_filter="SUCEDIDO_POR")
        assert len(path_igrejas) == 7, f"BFS 7 Igrejas inesperado: {path_igrejas}"

        path_sabado = bfs_path("Quarto_Mandamento", "Selo_de_Deus")
        assert len(path_sabado) >= 2, f"BFS Sábado -> Selo falhou: {path_sabado}"

        path_semeador = bfs_path("Semente", "Fruto")
        assert path_semeador == ["Semente", "Boa_Terra", "Fruto"], f"BFS Semeador falhou: {path_semeador}"

        return {
            "db_path": str(db_path),
            "size_bytes": size_bytes,
            "size_kb": round(size_bytes / 1024, 2),
            "passagens": n_passagens,
            "nos": n_nos,
            "arestas": n_arestas,
            "fts_samples": {k: [(r[0], round(r[1], 3)) for r in v] for k, v in fts_results.items()},
            "ppr_top8": [(n, round(s, 4)) for n, s in top_ppr],
            "bfs_paths": {
                "dn2_ouro_to_grecia (3 saltos)": path_dn2,
                "dn2_cadeia_sucessao (5 saltos)": path_dn2_cron,
                "dn8_9_457_to_1844_semantico (2 saltos)": path_2300_sem,
                "dn8_9_cadeia_2300 (4 saltos)": path_2300_cron,
                "ap_efeso_to_laodiceia (6 saltos)": path_igrejas,
                "ex20_mandamento_to_selo (1 salto)": path_sabado,
                "mt13_semente_to_fruto (2 saltos)": path_semeador,
            },
        }
    finally:
        conn.close()


if __name__ == "__main__":
    build_db(DB_PATH)
    report = run_self_tests(DB_PATH)
    print("=== conhecimento.db GERADO E VERIFICADO COM SUCESSO ===")
    print(f"Arquivo : {report['db_path']}")
    print(f"Tamanho : {report['size_kb']} KB ({report['size_bytes']} bytes)")
    print(f"Passagens: {report['passagens']}")
    print(f"Nós      : {report['nos']}")
    print(f"Arestas  : {report['arestas']}")
    print("\n--- FTS5 BM25 Top Hits ---")
    for q, hits in report["fts_samples"].items():
        print(f"  Query '{q}': {hits}")
    print("\n--- PPR Top 8 (Seeds: Cabeca_Ouro + Babilonia) ---")
    for name, score in report["ppr_top8"]:
        print(f"  {name}: {score}")
    print("\n--- BFS Shortest Paths ---")
    for k, p in report["bfs_paths"].items():
        print(f"  {k} ({len(p)-1} saltos): {' -> '.join(p)}")
    sys.exit(0)
