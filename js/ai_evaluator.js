import { pipeline, cos_sim } from 'https://cdn.jsdelivr.net/npm/@xenova/transformers@2.14.0';

let extractor = null;

export async function initEvaluator(progressCallback) {
    if (extractor !== null) return;
    
    // Carrega o modelo de similaridade vetorial (MiniLM) direto no navegador
    extractor = await pipeline('feature-extraction', 'Xenova/all-MiniLM-L6-v2', {
        progress_callback: progressCallback
    });
}

export async function evaluateTextSimilarity(studentAnswer, expectedAnswer) {
    if (!extractor) throw new Error("MiniLM não inicializado. Carregue o modelo primeiro.");
    
    // Transforma o texto do aluno e o gabarito em vetores matemáticos
    const outputStudent = await extractor(studentAnswer, { pooling: 'mean', normalize: true });
    const outputExpected = await extractor(expectedAnswer, { pooling: 'mean', normalize: true });
    
    // Calcula a similaridade do cosseno entre os dois vetores
    const similarity = cos_sim(outputStudent.data, outputExpected.data);
    
    // Regra importada do BioBlocks: Limiar de 0.70 (70%) para acerto
    return {
        score: similarity,
        isCorrect: similarity >= 0.70
    };
}

// Expõe globalmente para uso rápido nos outros scripts
window.initMiniLM = initEvaluator;
window.evaluateTextSimilarity = evaluateTextSimilarity;
