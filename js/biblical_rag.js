// Base de Conhecimento Bíblico Determinística ([QUERY] RAG - Orbis-4)
// Perspectiva Teológica Adventista do Sétimo Dia — Zero alucinação de referências.

import { normalizeText } from "./ai_evaluator.js";

export const BIBLICAL_KNOWLEDGE_BASE = [
    {
        id: "daniel_2",
        title: "Daniel 2 — Estátua Profética",
        keywords: ["daniel 2", "estatua", "cabeca de ouro", "nabucodonosor", "pedra", "barro", "ferro e barro", "babilonia", "media persia", "grecia", "roma"],
        refs: ["Dn 2:31-45", "Lc 20:18"],
        facts: [
            "Fato 1: Em Daniel 2, a cabeça de ouro é Babilônia, prata é Média-Pérsia, bronze é Grécia, ferro é Roma e os pés de ferro e barro representam os reinos divididos da Europa.",
            "Fato 2: A pedra cortada sem mãos humanas destrói a estátua e simboliza a Segunda Vinda de Cristo estabelecendo o Reino Eterno de Deus (Dn 2:34-35, 44-45)."
        ],
        mustIncludeAny: ["babilonia", "pedra", "reino", "dn 2", "daniel 2"],
        forbiddenSubstrings: ["se fundirao", "vao se fundir", "se unirao"],
        verifiedAnswer: "Em Daniel 2, a cabeça de ouro representa Babilônia, seguida por Média-Pérsia (prata), Grécia (bronze), Roma (ferro) e a Europa dividida (ferro e barro, que não se fundem). A pedra cortada sem mãos é Cristo estabelecendo Seu Reino Eterno. Refs: Dn 2:31-45."
    },
    {
        id: "daniel_3",
        title: "Daniel 3 — Fornalha Ardente",
        keywords: ["daniel 3", "fornalha", "sadraque", "mesaque", "abede nego", "quarto homem", "planicie de dura", "imagem de ouro"],
        refs: ["Dn 3:16-25", "Is 43:2"],
        facts: [
            "Fato 1: Sadraque, Mesaque e Abede-Nego recusaram adorar a estátua de ouro na planície de Dura, preferindo ser lançados na fornalha a quebrar o 2º mandamento.",
            "Fato 2: O Quarto Homem semelhante ao Filho de Deus caminhou com eles no fogo, queimando apenas as cordas e livrando-os intactos (Dn 3:25)."
        ],
        mustIncludeAny: ["sadraque", "fornalha", "quarto homem", "filho de deus", "dn 3", "daniel 3"],
        verifiedAnswer: "Em Daniel 3, Sadraque, Mesaque e Abede-Nego recusaram adorar a estátua de ouro por fidelidade a Deus. Na fornalha, o Quarto Homem (Filho de Deus) esteve com eles e os livrou intactos. Refs: Dn 3:16-25."
    },
    {
        id: "daniel_7",
        title: "Daniel 7 — Quatro Animais e o Juízo",
        keywords: ["daniel 7", "quatro animais", "leao", "urso", "leopardo", "chifre pequeno", "anciao de dias", "filho do homem", "juizo"],
        refs: ["Dn 7:1-27"],
        facts: [
            "Fato 1: Os quatro animais que sobem do mar em Daniel 7 correspondem aos impérios de Daniel 2: leão (Babilônia), urso (Média-Pérsia), leopardo (Grécia) e animal terrível (Roma), seguido do chifre pequeno.",
            "Fato 2: O Ancião de Dias abre o tribunal celestial (Dn 7:9-10) e entrega o reino eterno ao Filho do Homem e aos santos do Altíssimo (Dn 7:13-14, 27)."
        ],
        mustIncludeAny: ["quatro animais", "anciao", "chifre", "juizo", "dn 7", "daniel 7", "babilonia"],
        verifiedAnswer: "Em Daniel 7, os quatro animais (leão, urso, leopardo e animal terrível) simbolizam Babilônia, Média-Pérsia, Grécia e Roma, seguidos pelo chifre pequeno. No tribunal celestial, o Ancião de Dias julga e entrega o reino eterno aos santos. Refs: Dn 7:1-27."
    },
    {
        id: "daniel_8_9",
        title: "Daniel 8–9 — 2300 Dias, 457 a.C. e 1844",
        keywords: ["daniel 8", "daniel 9", "2300", "tardes e manhas", "457", "1844", "artaxerxes", "santuario", "70 semanas", "setenta semanas", "juizo investigativo"],
        refs: ["Dn 8:14", "Dn 9:24-27", "Ez 4:6", "Hb 9:23-24"],
        facts: [
            "Fato 1: Pelo princípio dia-ano (Ez 4:6), as 2300 tardes e manhãs de Daniel 8:14 são 2300 anos literais, iniciados em 457 a.C. (decreto de Artaxerxes) e encerrados em 1844 d.C.",
            "Fato 2: As 70 semanas (490 anos) apontaram para o batismo (27 d.C.) e a cruz de Cristo (31 d.C.); em 1844 começou a purificação do Santuário Celestial (Juízo Investigativo)."
        ],
        mustIncludeAny: ["1844", "457", "2300", "santuario", "dn 8", "dn 9", "daniel 8", "daniel 9"],
        verifiedAnswer: "Pelo princípio dia-ano (Ez 4:6), as 2300 tardes e manhãs de Daniel 8:14 equivalem a 2300 anos literais: começaram em 457 a.C. (decreto de Artaxerxes, Dn 9:25) e terminaram em 1844 d.C., marcando o início do Juízo Investigativo no Santuário Celestial. Refs: Dn 8:14; Dn 9:24-27."
    },
    {
        id: "apocalipse_2_3",
        title: "Apocalipse 2–3 — As Sete Igrejas",
        keywords: ["apocalipse 2", "apocalipse 3", "sete igrejas", "7 igrejas", "laodiceia", "efeso", "esmirna", "pergamo", "tiatira", "sardes", "filadelfia", "colirio"],
        refs: ["Ap 2:1-29", "Ap 3:14-20"],
        facts: [
            "Fato 1: As sete igrejas (Éfeso, Esmirna, Pérgamo, Tiatira, Sardes, Filadélfia e Laodiceia) representam igrejas reais da Ásia e as sete eras históricas da igreja cristã.",
            "Fato 2: Para Laodiceia (era final, morna), Cristo oferece ouro provado (fé e amor), vestes brancas (justiça de Cristo) e colírio (Espírito Santo), batendo à porta (Ap 3:18-20)."
        ],
        mustIncludeAny: ["igrejas", "laodiceia", "filadelfia", "efeso", "colirio", "ap 2", "ap 3"],
        verifiedAnswer: "As sete igrejas de Apocalipse 2–3 (Éfeso, Esmirna, Pérgamo, Tiatira, Sardes, Filadélfia e Laodiceia) retratam eras da história cristã. Para Laodiceia, Jesus oferece ouro provado no fogo, vestes brancas e colírio espiritual. Refs: Ap 2:1-29; Ap 3:14-20."
    },
    {
        id: "apocalipse_6",
        title: "Apocalipse 6 — Os Sete Selos",
        keywords: ["apocalipse 6", "sete selos", "7 selos", "cavaleiros", "cavalo branco", "sexto selo", "lisboa", "1755", "1780", "1833", "dia escuro"],
        refs: ["Ap 6:1-17", "Ap 8:1", "Mt 24:29"],
        facts: [
            "Fato 1: Os quatro cavaleiros de Apocalipse 6 retratam a pureza do evangelho (Branco), perseguição (Vermelho), erro doutrinário (Preto) e morte espiritual (Amarelo).",
            "Fato 2: O 5º selo mostra o clamor dos mártires e o 6º selo anuncia sinais cósmicos históricos: Terremoto de Lisboa (1755), Dia Escuro (1780) e Queda das Estrelas (1833)."
        ],
        mustIncludeAny: ["selos", "cavalo", "cavaleiros", "1755", "lisboa", "ap 6"],
        verifiedAnswer: "Os sete selos de Apocalipse 6 acompanham o evangelho na história: dos quatro cavaleiros (Branco, Vermelho, Preto e Amarelo) ao clamor dos mártires (5º selo) e aos sinais cósmicos do 6º selo (Terremoto de Lisboa 1755, Dia Escuro 1780 e estrelas em 1833). Refs: Ap 6:1-17."
    },
    {
        id: "apocalipse_14",
        title: "Apocalipse 14 — Três Mensagens Angélicas e o Sábado",
        keywords: ["apocalipse 14", "tres anjos", "3 anjos", "mensagens angelicas", "hora do juizo", "marca da besta", "mandamentos", "fe de jesus", "adorai o criador"],
        refs: ["Ap 14:6-12", "Êx 20:8-11"],
        facts: [
            "Fato 1: O 1º anjo prega o evangelho eterno, anuncia a hora do juízo e chama a adorar o Criador (ecoando Êxodo 20:8-11, o Sábado); o 2º anuncia a queda de Babilônia; o 3º adverte contra a marca da besta.",
            "Fato 2: Apocalipse 14:12 identifica o povo remanescente: os que guardam os mandamentos de Deus e têm a fé de Jesus."
        ],
        mustIncludeAny: ["anjos", "juizo", "criador", "mandamentos", "besta", "ap 14"],
        verifiedAnswer: "As três mensagens angélicas de Apocalipse 14 chamam o mundo a adorar o Criador (ecoando o Sábado de Êx 20:8-11) na hora do juízo, anunciam a queda de Babilônia e advertem contra a marca da besta. O povo fiel guarda os mandamentos de Deus e a fé de Jesus (Ap 14:12). Refs: Ap 14:6-12; Êx 20:8-11."
    },
    {
        id: "apocalipse_21_22",
        title: "Apocalipse 21–22 — Nova Jerusalém",
        keywords: ["apocalipse 21", "apocalipse 22", "nova jerusalem", "novo ceu", "nova terra", "lagrimas", "arvore da vida", "rio da vida", "eternidade"],
        refs: ["Ap 21:1-5", "Ap 22:1-5"],
        facts: [
            "Fato 1: Em Apocalipse 21, Deus habita com os salvos na Nova Jerusalém, enxuga toda lágrima e elimina para sempre a morte, o luto, o pranto e a dor.",
            "Fato 2: Em Apocalipse 22, do trono de Deus e do Cordeiro flui o rio da água da vida junto à árvore da vida, cujos frutos renovam os redimidos."
        ],
        mustIncludeAny: ["nova jerusalem", "lagrima", "morte", "arvore da vida", "ap 21", "ap 22"],
        verifiedAnswer: "Em Apocalipse 21–22, Deus cria novo céu e nova terra e habita com os salvos na Nova Jerusalém. Não haverá mais morte, dor ou lágrimas, e o rio e a árvore da vida estarão junto ao trono de Deus. Refs: Ap 21:1-5; Ap 22:1-5."
    },
    {
        id: "genesis_6",
        title: "Gênesis 6 — O Dilúvio",
        keywords: ["genesis 6", "diluvio", "noe", "arca", "maldade", "violencia", "corrupcao"],
        refs: ["Gn 6:5-14", "Gn 6:11-13"],
        facts: [
            "Fato 1: Em Gênesis 6:5, Deus viu que a maldade do homem havia se multiplicado e os desígnios do coração eram continuamente maus.",
            "Fato 2: Em Gênesis 6:11-13, a terra estava corrompida diante de Deus e cheia de violência; por isso Deus enviou o dilúvio, preservando Noé e sua família na arca."
        ],
        mustIncludeAny: ["maldade", "violencia", "corromp", "noe", "arca", "gn 6", "genesis 6"],
        verifiedAnswer: "Segundo Gênesis 6:5-13, Deus enviou o dilúvio porque a maldade humana se multiplicou, seus pensamentos eram continuamente maus e a terra estava corrompida e cheia de violência. Noé achou graça e foi salvo na arca. Refs: Gn 6:5-14."
    },
    {
        id: "exodo_20_sabado",
        title: "Êxodo 20:8–11 — O Sábado Bíblico",
        keywords: ["exodo 20", "sabado", "setimo dia", "memorial", "criacao", "descanso", "mandamento", "lealdade", "alianca"],
        refs: ["Êx 20:8-11", "Gn 2:1-3", "Ez 20:12"],
        facts: [
            "Fato 1: O Sábado é o 4º mandamento (Êxodo 20:8-11), memorial semanal da Criação em que Deus descansou, abençoou e santificou o sétimo dia (Gênesis 2:1-3).",
            "Fato 2: Para os adventistas, o Sábado é dia sagrado de descanso, adoração ao Criador e sinal de aliança e lealdade a Deus (Ez 20:12, 20)."
        ],
        mustIncludeAny: ["sabado", "setimo dia", "criacao", "memorial", "descanso", "ex 20", "exodo 20"],
        verifiedAnswer: "Em Êxodo 20:8-11 e Gênesis 2:1-3, o Sábado é o memorial da Criação estabelecido no sétimo dia. Ele é um dia sagrado de descanso, adoração e sinal de lealdade entre Deus e Seu povo. Refs: Êx 20:8-11; Gn 2:1-3; Ez 20:12."
    }
];

const GENERAL_FALLBACK_ENTRY = {
    id: "daniel_apocalipse_geral",
    title: "Harmonia Bíblica de Daniel e Apocalipse",
    refs: ["Dn 12:4", "Ap 1:1-3", "2Pe 1:19-21"],
    facts: [
        "Fato 1: Daniel e Apocalipse se completam: o que foi selado até ao tempo do fim em Daniel (Dn 12:4) foi revelado por Jesus em Apocalipse (Ap 1:1-3).",
        "Fato 2: A profecia bíblica revela que Deus conduz a história humana com soberania até a volta de Jesus."
    ],
    mustIncludeAny: ["daniel", "apocalipse", "biblia", "cristo", "jesus", "deus", "dn 12", "ap 1"],
    verifiedAnswer: "As profecias de Daniel e Apocalipse formam um estudo complementar (Dn 12:4; Ap 1:1-3): mostram que Deus governa a história com fidelidade e apontam para a volta de Jesus Cristo. Pergunte sobre Daniel 2, 3, 7, 8–9, Apocalipse 2–3, 6, 14, 21–22, Dilúvio ou Sábado!"
};

export function retrieveBiblicalContext(query) {
    const normQuery = normalizeText(query);
    if (!normQuery) return GENERAL_FALLBACK_ENTRY;

    let bestEntry = null;
    let bestScore = 0;

    for (const entry of BIBLICAL_KNOWLEDGE_BASE) {
        let score = 0;
        for (const kw of entry.keywords) {
            const normKw = normalizeText(kw);
            if (!normKw) continue;
            if (normQuery.includes(normKw)) {
                const isPhrase = normKw.includes(" ");
                score += isPhrase ? 4 : 2;
            }
        }
        if (score > bestScore) {
            bestScore = score;
            bestEntry = entry;
        }
    }
    return bestScore > 0 ? bestEntry : GENERAL_FALLBACK_ENTRY;
}

export function buildRagPrompt(query, ragEntry) {
    const factsBlock = ragEntry.facts.join("\n");
    const refsLine = ragEntry.refs.join(", ");
    return (
        "[SISTEMA: Você é Elias, mentor bíblico adventista. Explique em português em 2 ou 3 frases diretas (máximo 55 palavras) usando ESTRITAMENTE os fatos verificados abaixo. Nunca repita a pergunta nem invente capítulos.]\n" +
        `Tema: ${ragEntry.title}\n` +
        `${factsBlock}\n` +
        `Referências: ${refsLine}.\n` +
        `Pergunta do jovem: ${query}\n` +
        "Explique a resposta bíblica ao jovem:"
    );
}

export const DISCURSIVE_CHALLENGES = [
    {
        id: "chal_daniel_2",
        topic: "Daniel 2 — Estátua de Nabucodonosor",
        question: "Na visão de Daniel 2, o que representam a cabeça de ouro e a pedra cortada sem auxílio de mãos?",
        rubric: {
            maxScore: 10.0,
            requiredConcepts: [
                {
                    id: "REQ-001",
                    label: "Cabeça de ouro = Babilônia",
                    description: "Identifica a cabeça de ouro como o Império da Babilônia (Nabucodonosor).",
                    weight: 5.0,
                    examples: ["babilonia", "nabucodonosor", "imperio babilonico", "cabeca de ouro"],
                    negations: ["nao era babilonia", "nunca foi babilonia"]
                },
                {
                    id: "REQ-002",
                    label: "Pedra = Reino Eterno de Cristo",
                    description: "Explica que a pedra simboliza a volta de Jesus e o Reino Eterno de Deus.",
                    weight: 5.0,
                    examples: ["reino de deus", "reino eterno", "segunda vinda", "volta de jesus", "cristo", "jesus"],
                    negations: ["nao e reino de deus", "nao representa cristo"]
                }
            ]
        }
    },
    {
        id: "chal_daniel_8_9",
        topic: "Daniel 8–9 — 2300 Tardes e Manhãs",
        question: "Quando começou e quando terminou a profecia das 2300 tardes e manhãs, e o que iniciou em seu término?",
        rubric: {
            maxScore: 10.0,
            requiredConcepts: [
                {
                    id: "REQ-001",
                    label: "Início em 457 a.C. (decreto de Artaxerxes)",
                    description: "Indica o início em 457 a.C. com o decreto de Artaxerxes pelo princípio dia-ano.",
                    weight: 5.0,
                    examples: ["457", "artaxerxes", "decreto", "dia ano"],
                    negations: ["nao comecou em 457"]
                },
                {
                    id: "REQ-002",
                    label: "Término em 1844 — Juízo no Santuário Celestial",
                    description: "Explica que terminou em 1844 com a purificação do Santuário Celestial (Juízo Investigativo).",
                    weight: 5.0,
                    examples: ["1844", "santuario", "juizo investigativo", "purificacao"],
                    negations: ["nao terminou em 1844", "sem juizo"]
                }
            ]
        }
    },
    {
        id: "chal_genesis_6",
        topic: "Gênesis 6 — O Dilúvio",
        question: "Por que Deus decidiu enviar o dilúvio à terra no relato de Gênesis 6?",
        rubric: {
            maxScore: 10.0,
            requiredConcepts: [
                {
                    id: "REQ-001",
                    label: "Maldade, pecado e corrupção moral",
                    description: "Menciona a grande maldade, pecado contínuo ou corrupção moral da humanidade.",
                    weight: 5.0,
                    examples: ["maldade do homem", "pensamentos continuamente maus", "corrupcao", "corrompida", "pecado", "maldade"],
                    negations: ["nao havia maldade", "sem pecado"]
                },
                {
                    id: "REQ-002",
                    label: "Terra cheia de violência",
                    description: "Menciona que a terra se encheu de violência.",
                    weight: 5.0,
                    examples: ["violencia", "terra cheia de violencia", "violenta"],
                    negations: ["nao havia violencia", "sem violencia"]
                }
            ]
        }
    },
    {
        id: "chal_sabado",
        topic: "Êxodo 20:8–11 — O Sábado Bíblico",
        question: "O que significa o Sábado bíblico de Êxodo 20:8-11 para os adventistas?",
        rubric: {
            maxScore: 10.0,
            requiredConcepts: [
                {
                    id: "REQ-001",
                    label: "Memorial da criação no sétimo dia",
                    description: "Identifica o sábado como memorial da criação estabelecido no sétimo dia.",
                    weight: 5.0,
                    examples: ["memorial da criacao", "setimo dia", "criacao", "memorial", "criador"],
                    negations: ["nao e memorial", "nao e o setimo dia"]
                },
                {
                    id: "REQ-002",
                    label: "Descanso sagrado, adoração e lealdade",
                    description: "Explica que o sábado é dia sagrado de descanso, adoração e sinal de lealdade a Deus.",
                    weight: 5.0,
                    examples: ["dia de descanso", "descanso sagrado", "adoracao", "lealdade a deus", "sinal de alianca", "descanso"],
                    negations: ["nao e dia de descanso", "sem descanso"]
                }
            ]
        }
    }
];
