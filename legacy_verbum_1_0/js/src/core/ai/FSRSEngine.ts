/**
 * Implementação do algoritmo Free Spaced Repetition Scheduler (FSRS)
 * para maximização da retenção da memória bíblica a longo prazo.
 */

export enum Rating {
    Again = 1, // Errou / Esqueceu completamente
    Hard = 2,  // Lembrou com muito esforço
    Good = 3,  // Lembrou perfeitamente
    Easy = 4   // Achou trivial
}

export interface CardMemoryState {
    id: string;
    stability: number;   // S: Estabilidade da memória (em dias)
    difficulty: number;  // D: Dificuldade inerente do conceito (1 a 10)
    retrievability: number; // R: Probabilidade atual de lembrar (0.0 a 1.0)
    lastReviewTime: number; // Timestamp da última revisão
}

export class FSRSEngine {
    private readonly DECAY_CONSTANT = -0.5;
    private readonly REQUESTED_RETENTION = 0.9; // 90% de taxa de acerto alvo

    public createInitialState(cardId: string): CardMemoryState {
        return {
            id: cardId,
            stability: 1.0, // Estabilidade inicial de 1 dia
            difficulty: 5.0, // Dificuldade mediana padrão
            retrievability: 1.0,
            lastReviewTime: Date.now()
        };
    }

    public evaluateReview(currentState: CardMemoryState, rating: Rating): CardMemoryState {
        const now = Date.now();
        const daysSinceReview = (now - currentState.lastReviewTime) / (1000 * 60 * 60 * 24);

        // Recalcular Retrievability (R) baseada no tempo passado
        const currentR = Math.exp(this.DECAY_CONSTANT * (daysSinceReview / currentState.stability));

        // Atualizar Dificuldade (D)
        let newD = currentState.difficulty;
        if (rating === Rating.Again) newD = Math.min(10, newD + 2.0);
        else if (rating === Rating.Easy) newD = Math.max(1, newD - 1.0);
        
        // Atualizar Estabilidade (S) baseada no resultado
        let newS = currentState.stability;
        if (rating === Rating.Again) {
            newS = Math.max(1, newS * 0.2); // Penalidade extrema para o esquecimento
        } else {
            // Fórmula do multiplicador de estabilidade
            const stabilityFactor = Math.exp(0.1 * (10 - newD)) * (1.1 - currentR);
            const ratingMultiplier = rating === Rating.Easy ? 1.5 : (rating === Rating.Good ? 1.0 : 0.8);
            newS = newS * (1 + stabilityFactor * ratingMultiplier);
        }

        return {
            id: currentState.id,
            stability: newS,
            difficulty: newD,
            retrievability: 1.0, // Volta para 100% no momento da revisão
            lastReviewTime: now
        };
    }

    public calculateNextReviewInterval(state: CardMemoryState): number {
        // I = S * (ln(R_alvo) / ln(0.9)) -> Se R_alvo = 0.9, então I = S
        // O intervalo em dias é diretamente derivado da estabilidade calibrada para 90% de retenção
        return Math.max(1, Math.round(state.stability));
    }
}
