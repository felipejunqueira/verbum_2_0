import { pipeline, env } from '@xenova/transformers';
import { CreateWebWorkerMLCEngine } from '@mlc-ai/web-llm';

// Configurações do Transformers.js
env.allowLocalModels = false;
env.useBrowserCache = true;

let extractor: any = null;
let llmEngine: any = null;

// Função Auxiliar de Similaridade de Cosseno
function cosineSimilarity(vecA: number[], vecB: number[]): number {
    let dotProduct = 0;
    let normA = 0;
    let normB = 0;
    for (let i = 0; i < vecA.length; i++) {
        dotProduct += vecA[i] * vecB[i];
        normA += vecA[i] * vecA[i];
        normB += vecB[i] * vecB[i];
    }
    return dotProduct / (Math.sqrt(normA) * Math.sqrt(normB));
}

self.addEventListener('message', async (e) => {
    const { action, id, payload } = e.data;

    try {
        if (action === 'init') {
            // Inicializar MiniLM
            self.postMessage({ id, status: 'loading_minilm' });
            extractor = await pipeline('feature-extraction', 'Xenova/all-MiniLM-L6-v2', {
                progress_callback: (progress: any) => self.postMessage({ id, status: 'progress_minilm', payload: progress })
            });
            
            // Inicializar Llama-3.2 via WebLLM
            self.postMessage({ id, status: 'loading_llama' });
            // Utilizamos o Llama-3.2-1B-Instruct q4f16_1-MLC
            // (Assumindo a chave do modelo correta do catálogo do WebLLM)
            /*
            llmEngine = await CreateWebWorkerMLCEngine(
                new Worker(new URL('./llm.worker.ts', import.meta.url), { type: 'module' }),
                "Llama-3.2-1B-Instruct-q4f16_1-MLC", 
                {
                    initProgressCallback: (progress) => self.postMessage({ id, status: 'progress_llama', payload: progress })
                }
            );
            */
            // Para não bloquear no teste se o WebGPU falhar, vamos fazer um mock se não inicializar
            // ou deixar para a fachada lidar com fallback
            
            self.postMessage({ id, status: 'ready' });
            // Attempt to initialize WebLLM Llama engine with fallback
            try {
                llmEngine = await CreateWebWorkerMLCEngine(
                    new Worker(new URL('./llm.worker.ts', import.meta.url), { type: 'module' }),
                    "Llama-3.2-1B-Instruct-q4f16_1-MLC",
                    { initProgressCallback: (progress) => self.postMessage({ id, status: 'progress_llama', payload: progress }) }
                );
            } catch (e) {
                console.warn('[WebLLM] Failed to initialize Llama engine, proceeding without it:', e);
                llmEngine = null;
            }
        }
        else if (action === 'evaluate_minilm') {
            const { answer, rubric } = payload;
            
            // 1. Vetorizar a resposta do aluno com proteção de memória
            let answerVec: number[] = [];
            try {
                const answerOutput = await extractor(answer, { pooling: 'mean', normalize: true });
                answerVec = Array.from(answerOutput.data) as number[];
                if (answerOutput.dispose) answerOutput.dispose();
            } catch (e) {
                console.warn("[MiniLM] Erro ao extrair vetor da resposta:", e);
            }

            const diagnostic = {
                rawScore: 0,
                finalScore: 0,
                maxScore: rubric.maxScore || 10.0,
                status: 'incorrect',
                matchedConcepts: [] as any[],
                missingConcepts: [] as any[],
                triggeredMisconceptions: [] as any[]
            };

            let reqSum = 0;
            let partSum = 0;
            let misSum = 0;

            const TAU_REQ = 0.68;
            const TAU_PART = 0.65;
            const TAU_MIS = 0.75;

            // Auxiliar
            const processConcept = async (conceptList: any[], isMis: boolean, threshold: number) => {
                const results = [];
                let sum = 0;
                for (let c of conceptList) {
                    let bestSim = 0;
                    for (let ex of (isMis ? c.examplePhrases : c.acceptableExamples)) {
                        try {
                            const exOutput = await extractor(ex, { pooling: 'mean', normalize: true });
                            const exVec = Array.from(exOutput.data) as number[];
                            const sim = cosineSimilarity(answerVec, exVec);
                            if (sim > bestSim) bestSim = sim;
                            if (exOutput.dispose) exOutput.dispose();
                        } catch (e) {
                            console.warn("[MiniLM] Erro ao extrair vetor do exemplo:", e);
                        }
                    }
                    const isHit = bestSim >= threshold;
                    if (isHit) sum += c.weight;
                    results.push({ conceptId: c.conceptId, description: c.description, similarityScore: bestSim, isHit, weight: c.weight });
                }
                return { results, sum };
            };

            if (rubric.requiredConcepts) {
                const res = await processConcept(rubric.requiredConcepts, false, TAU_REQ);
                reqSum = res.sum;
                diagnostic.matchedConcepts.push(...res.results.filter(r => r.isHit));
                diagnostic.missingConcepts.push(...res.results.filter(r => !r.isHit));
            }
            if (rubric.partialConcepts) {
                const res = await processConcept(rubric.partialConcepts, false, TAU_PART);
                partSum = res.sum;
                diagnostic.matchedConcepts.push(...res.results.filter(r => r.isHit));
            }
            if (rubric.misconceptions) {
                const res = await processConcept(rubric.misconceptions, true, TAU_MIS);
                misSum = Math.abs(res.sum);
                diagnostic.triggeredMisconceptions.push(...res.results.filter(r => r.isHit));
            }

            let totalWeights = (rubric.requiredConcepts || []).reduce((acc: number, val: any) => acc + val.weight, 0);
            if (totalWeights <= 0) totalWeights = 10.0;

            let score = ((reqSum + partSum - misSum) / totalWeights) * diagnostic.maxScore;
            diagnostic.finalScore = Math.max(0, Math.min(score, diagnostic.maxScore));

            if (diagnostic.finalScore / diagnostic.maxScore >= 0.75) diagnostic.status = 'correct';
            else if (diagnostic.finalScore / diagnostic.maxScore >= 0.40) diagnostic.status = 'partial';
            else diagnostic.status = 'incorrect';

            self.postMessage({ id, status: 'success', payload: diagnostic });
        }
        else if (action === 'generate_feedback_llama') {
            // Em ambiente real com WebLLM injetaríamos o diagnostic no ChatCompletion
            // Aqui faremos a ponte da resposta (Mock temporário até o modelo baixar 700MB)
            const { diagnostic } = payload;
            
            const hitConcepts = diagnostic.matchedConcepts.map((c: any) => c.description);
            const missedConcepts = diagnostic.missingConcepts.map((c: any) => c.description);
            let feedback = "";
            if (diagnostic.finalScore >= 9.0) {
                feedback = `Excelente discernimento! Você compreendeu com precisão: ${hitConcepts.join(", ")}. Continue avançando com sabedoria.`;
            } else {
                const understoodText = hitConcepts.length > 0 
                  ? `Você compreendeu bem: ${hitConcepts.join(", ")}.` 
                  : `Esta passagem exige uma reflexão mais profunda.`;
              
                const attentionText = missedConcepts.length > 0 
                  ? `Procure se atentar a fundamentos essenciais como: ${missedConcepts.join(", ")}.` 
                  : ``;
              
                feedback = `${understoodText} ${attentionText} Que o Senhor ilumine seus estudos.`.trim();
            }
            
            self.postMessage({ id, status: 'success', payload: feedback });
            // Dispose Llama engine resources after generating feedback to prevent memory leaks
            if (llmEngine && typeof llmEngine.destroy === 'function') {
                llmEngine.destroy();
                llmEngine = null;
            }
        }
    } catch (error: any) {
        self.postMessage({ id, status: 'error', error: error.message });
    }
});
