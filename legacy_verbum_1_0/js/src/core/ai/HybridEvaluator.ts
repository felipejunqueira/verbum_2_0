export interface ConceptMatchResult {
    conceptId: string;
    description: string;
    similarityScore: number;
    isHit: boolean;
    weight: number;
}
  
export interface EvaluationDiagnostic {
    rawScore: number;
    finalScore: number;
    maxScore: number;
    status: "correct" | "partial" | "incorrect";
    matchedConcepts: ConceptMatchResult[];
    missingConcepts: ConceptMatchResult[];
    triggeredMisconceptions: ConceptMatchResult[];
}

export class HybridEvaluator {
    private static instance: HybridEvaluator;
    private worker: Worker;
    private msgId = 0;
    private callbacks = new Map<number, { resolve: Function, reject: Function }>();

    private constructor() {
        // Inicializa o Web Worker
        this.worker = new Worker(new URL('./workers/ai.worker.js', import.meta.url), { type: 'module' });
        
        this.worker.onmessage = (e) => {
            const { id, status, payload, error } = e.data;
            if (id !== undefined && this.callbacks.has(id)) {
                if (status === 'success') {
                    this.callbacks.get(id)!.resolve(payload);
                    this.callbacks.delete(id);
                } else if (status === 'error') {
                    this.callbacks.get(id)!.reject(new Error(error));
                    this.callbacks.delete(id);
                }
            } else {
                // Mensagens de progresso / inicialização
                console.log(`[HybridEvaluator] Status: ${status}`, payload || '');
            }
        };
    }

    public static getInstance(): HybridEvaluator {
        if (!HybridEvaluator.instance) {
            HybridEvaluator.instance = new HybridEvaluator();
        }
        return HybridEvaluator.instance;
    }

    public dispose(): void {
        if (this.worker) {
            this.worker.terminate();
            console.log("[HybridEvaluator] Web Worker Terminated. VRAM released.");
        }
    }

    public async initialize(): Promise<void> {
        return this.sendMessage('init', {});
    }

    public async evaluateOpenAnswer(answer: string, rubric: any): Promise<{ diagnostic: EvaluationDiagnostic, feedback: string }> {
        // Clamping de Context Window (Prevenção de OOM e limite do MiniLM)
        const sanitizedText = (answer || "").trim().slice(0, 2000);
        
        // Fase 1: Motor Determinístico Matemático (MiniLM)
        console.log("Fase 1: Extraindo Semântica (MiniLM)");
        const diagnostic = await this.sendMessage('evaluate_minilm', { answer: sanitizedText, rubric }) as EvaluationDiagnostic;

        // Fase 2: Síntese Pedagógica Socrática (Llama 3.2)
        console.log("Fase 2: Gerando Feedback Socrático (Llama 3.2)");
        const rawLlamaOutput = await this.sendMessage('generate_feedback_llama', { diagnostic }) as string;
        
        // Proteção contra Prompt Injection: Força a extração apenas do JSON
        let feedback = rawLlamaOutput;
        const jsonMatch = rawLlamaOutput.match(/\{[\s\S]*\}/);
        if (jsonMatch) {
            try {
                const parsed = JSON.parse(jsonMatch[0]);
                feedback = parsed.feedbackText || parsed.text || feedback;
            } catch (e) {
                console.warn("[HybridEvaluator] Fallback para extração de texto bruto devido a injeção falha.");
            }
        }

        return { diagnostic, feedback };
    }

    private sendMessage(action: string, payload: any): Promise<any> {
        return new Promise((resolve, reject) => {
            const id = ++this.msgId;
            this.callbacks.set(id, { resolve, reject });
            this.worker.postMessage({ action, id, payload });
        });
    }
}
