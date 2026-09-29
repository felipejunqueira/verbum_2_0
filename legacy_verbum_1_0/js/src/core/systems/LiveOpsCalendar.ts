export interface LiveOpsEvent {
    name: string;
    rule: string;
    description: string;
}

export class LiveOpsCalendar {
    private currentEvent: LiveOpsEvent | null = null;
    private apiEndpoint: string = "http://localhost:5000/api/liveops/current-event";

    public async fetchCurrentEvent(): Promise<LiveOpsEvent | null> {
        try {
            const response = await fetch(this.apiEndpoint);
            if (response.ok) {
                const data = await response.json();
                this.currentEvent = data.activeEvent;
                return this.currentEvent;
            }
        } catch (error) {
            console.error("Falha ao buscar evento LiveOps (usando fallback offline)", error);
            // Fallback determinístico offline baseado na semana
            this.currentEvent = this.getOfflineEventFallback();
        }
        return this.currentEvent;
    }

    private getOfflineEventFallback(): LiveOpsEvent {
        // Cálculo da semana do ano usando o timestamp local
        const start = new Date(new Date().getFullYear(), 0, 0);
        const diff = (new Date().getTime() - start.getTime()) + ((start.getTimezoneOffset() - new Date().getTimezoneOffset()) * 60 * 1000);
        const oneDay = 1000 * 60 * 60 * 24;
        const day = Math.floor(diff / oneDay);
        const week = Math.floor(day / 7);

        switch (week % 3) {
            case 0: return { name: "Semana da Criação", rule: "DoubleXpGenesis", description: "Dobro de XP nas lições de Gênesis" };
            case 1: return { name: "Semana dos Salmos", rule: "CheapPraiseCards", description: "Cartas de louvor custam -1 de Fé" };
            default: return { name: "Semana dos Profetas", rule: "FireDamageBoost", description: "Guerra de Clãs: +30% de dano de fogo" };
        }
    }
}
