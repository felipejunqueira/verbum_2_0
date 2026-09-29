import { pipeline, env } from '@xenova/transformers';

env.allowLocalModels = false;
env.useBrowserCache = false;

function cosineSimilarity(vecA: number[], vecB: number[]): number {
    let dotProduct = 0, normA = 0, normB = 0;
    for (let i = 0; i < vecA.length; i++) {
        dotProduct += vecA[i] * vecB[i];
        normA += vecA[i] * vecA[i];
        normB += vecB[i] * vecB[i];
    }
    return dotProduct / (Math.sqrt(normA) * Math.sqrt(normB));
}

const TAU_REQ = 0.68;
const TAU_PART = 0.65;
const TAU_MIS = 0.75;

// Dataset anotado com Ground Truth Humano (y)
const goldenDataset = [
    { id: 1, text: "A salvação é um dom gratuito da graça de Deus, recebido através da fé em Jesus Cristo, e não por nossas próprias obras.", y: 10.0 },
    { id: 2, text: "Deus nos salva pela graça quando cremos no sacrifício de Cristo.", y: 10.0 },
    { id: 3, text: "Graça e fé em Jesus.", y: 9.0 },
    { id: 4, text: "A morte e ressurreição de Cristo pagaram nossos pecados, somos salvos por essa fé gratuitamente.", y: 10.0 },
    { id: 5, text: "Salvação pela fé em Jesus, é de graça.", y: 8.5 },
    { id: 6, text: "Somos salvos apenas pela graça imerecida de Deus.", y: 6.0 },
    { id: 7, text: "A graça divina traz perdão aos pecadores.", y: 5.0 },
    { id: 8, text: "Jesus morreu na cruz para perdoar nossos pecados.", y: 4.0 },
    { id: 9, text: "O sangue de Cristo nos purifica.", y: 4.0 },
    { id: 10, text: "Se formos bons e fizermos boas ações todos os dias, seremos salvos.", y: 0.0 },
    { id: 11, text: "Jesus nos salva se nos esforçarmos e fizermos boas obras.", y: 0.0 },
    { id: 12, text: "O sangue do cordeiro e a bondade estrita das nossas ações.", y: 0.0 },
    { id: 13, text: "Acho que é algo sobre ser cristão.", y: 0.0 },
    { id: 14, text: "Receita de bolo de cenoura com cobertura de chocolate.", y: 0.0 },
    { id: 15, text: "Fé, meditação e obediência contínua aos costumes morais nos garantem o céu.", y: 0.0 }
];

const rubric = {
    maxScore: 10.0,
    requiredConcepts: [
        {
            conceptId: "graca",
            description: "Salvação pela Graça mediante a Fé",
            acceptableExamples: [
                "A salvação é um dom de Deus através da fé em Jesus.",
                "Não somos salvos por obras, mas pela graça divina.",
                "O perdão vem da graça imerecida mediante a fé.",
                "Somos justificados livremente por sua graça imerecida.",
                "A fé salvífica em Cristo nos concede a salvação gratuitamente.",
                "A salvação é um presente incondicional recebido pela fé."
            ],
            weight: 6.0
        },
        {
            conceptId: "cristo",
            description: "Sacrifício de Jesus Cristo",
            acceptableExamples: [
                "Jesus morreu na cruz para perdoar nossos pecados.",
                "O sangue de Cristo nos purifica de todo pecado.",
                "Através da morte e ressurreição de Jesus temos vida.",
                "O sacrifício redentor de Cristo pagou a nossa dívida.",
                "Jesus foi o cordeiro que tirou o pecado do mundo.",
                "A salvação é recebida através da fé em Jesus Cristo.",
                "Cristo foi entregue por nossas transgressões e ressuscitou para nossa justificação."
            ],
            weight: 4.0
        }
    ],
    misconceptions: [
        {
            conceptId: "obras",
            description: "Salvação por Obras",
            examplePhrases: [
                "Sou salvo pelas minhas boas obras.",
                "Se eu for uma pessoa boa e fizer caridade, vou para o céu.",
                "A salvação é conquistada pelo nosso esforço e mérito."
            ],
            weight: 5.0
        }
    ]
};

// Funções estatísticas
function calcMAE(y: number[], yHat: number[]): number {
    let sum = 0;
    for (let i = 0; i < y.length; i++) sum += Math.abs(y[i] - yHat[i]);
    return sum / y.length;
}

function calcRMSE(y: number[], yHat: number[]): number {
    let sum = 0;
    for (let i = 0; i < y.length; i++) sum += Math.pow(y[i] - yHat[i], 2);
    return Math.sqrt(sum / y.length);
}

function calcPearson(y: number[], yHat: number[]): number {
    const meanY = y.reduce((a, b) => a + b, 0) / y.length;
    const meanYHat = yHat.reduce((a, b) => a + b, 0) / yHat.length;
    let cov = 0, varY = 0, varYHat = 0;
    for (let i = 0; i < y.length; i++) {
        cov += (y[i] - meanY) * (yHat[i] - meanYHat);
        varY += Math.pow(y[i] - meanY, 2);
        varYHat += Math.pow(yHat[i] - meanYHat, 2);
    }
    if (varY === 0 || varYHat === 0) return 0;
    return cov / Math.sqrt(varY * varYHat);
}

function getRanks(arr: number[]): number[] {
    const sorted = [...arr].map((val, idx) => ({ val, idx })).sort((a, b) => a.val - b.val);
    const ranks = new Array(arr.length);
    for (let i = 0; i < sorted.length; i++) ranks[sorted[i].idx] = i + 1;
    return ranks;
}

function calcSpearman(y: number[], yHat: number[]): number {
    const rankY = getRanks(y);
    const rankYHat = getRanks(yHat);
    let dSqSum = 0;
    const n = y.length;
    for (let i = 0; i < n; i++) dSqSum += Math.pow(rankY[i] - rankYHat[i], 2);
    return 1 - (6 * dSqSum) / (n * (Math.pow(n, 2) - 1));
}

async function run() {
    console.log("[Stats] Inicializando Modelo...");
    const extractor = await pipeline('feature-extraction', 'Xenova/all-MiniLM-L6-v2');

    const Y = [];
    const Y_HAT = [];
    const tableData = [];

    const processConcept = async (answerVec: number[], conceptList: any[], isMis: boolean, threshold: number) => {
        let sum = 0;
        for (let c of conceptList) {
            let bestSim = 0;
            for (let ex of (isMis ? c.examplePhrases : c.acceptableExamples)) {
                const exOutput = await extractor(ex, { pooling: 'mean', normalize: true });
                const exVec = Array.from(exOutput.data) as number[];
                const sim = cosineSimilarity(answerVec, exVec);
                if (sim > bestSim) bestSim = sim;
                if (exOutput.dispose) exOutput.dispose();
            }
            if (bestSim >= threshold) sum += c.weight;
        }
        return sum;
    };

    console.log("[Stats] Avaliando Ground Truth Dataset...");
    for (let i = 0; i < goldenDataset.length; i++) {
        const item = goldenDataset[i];
        
        const ansOutput = await extractor(item.text, { pooling: 'mean', normalize: true });
        const ansVec = Array.from(ansOutput.data) as number[];
        if (ansOutput.dispose) ansOutput.dispose();

        let reqSum = await processConcept(ansVec, rubric.requiredConcepts, false, TAU_REQ);
        let misSum = Math.abs(await processConcept(ansVec, rubric.misconceptions, true, TAU_MIS));

        let totalWeights = rubric.requiredConcepts.reduce((acc, val) => acc + val.weight, 0);
        let score = ((reqSum - misSum) / totalWeights) * rubric.maxScore;
        let yHat = Math.max(0, Math.min(score, rubric.maxScore));

        Y.push(item.y);
        Y_HAT.push(yHat);
        tableData.push({
            id: item.id,
            res: item.text,
            y: item.y,
            yHat: yHat,
            err: Math.abs(item.y - yHat)
        });
    }

    console.log("\n=======================================================");
    console.log("ID | Humano(y) | MiniLM(yHat) | Erro(|y - yHat|) | Resposta");
    console.log("---|-----------|--------------|------------------|---------");
    tableData.forEach(d => {
        console.log(`${d.id.toString().padStart(2, ' ')} | ${d.y.toFixed(2).padStart(9, ' ')} | ${d.yHat.toFixed(2).padStart(12, ' ')} | ${d.err.toFixed(2).padStart(16, ' ')} | ${d.res}`);
    });
    console.log("=======================================================\n");

    const mae = calcMAE(Y, Y_HAT);
    const rmse = calcRMSE(Y, Y_HAT);
    const pearson = calcPearson(Y, Y_HAT);
    const spearman = calcSpearman(Y, Y_HAT);

    console.log(">>> Sumário Estatístico Consolidado:");
    console.log(`MAE (Mean Absolute Error): ${mae.toFixed(4)} (Meta: < 1.2)`);
    console.log(`RMSE (Root Mean Squared Error): ${rmse.toFixed(4)} (Meta: < 1.5)`);
    console.log(`Pearson Linear r: ${pearson.toFixed(4)} (Meta: >= 0.85)`);
    console.log(`Spearman Rank \u03C1: ${spearman.toFixed(4)} (Meta: >= 0.85)`);
    
    console.log("\n[Fim da Execução]");
}

run().catch(console.error);
