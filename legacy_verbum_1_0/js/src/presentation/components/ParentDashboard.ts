export interface PedagogicalReport {
    weekOfYear: number;
    minutesSpent: number;
    versesMemorized: string[];
    topicsMastered: string[];
}

export class ParentDashboard {
    private isKidsMode: boolean = false;
    private pinCode: string = "0000";

    public setupKidsMode(pin: string) {
        this.pinCode = pin;
        this.isKidsMode = true;
        this.applyKidsModeUI();
    }

    public unlockAdvancedSettings(pinInput: string): boolean {
        if (pinInput === this.pinCode) {
            this.isKidsMode = false;
            this.restoreDefaultUI();
            return true;
        }
        return false;
    }

    public generateWeeklyReport(): PedagogicalReport {
        // Obteria dados reiais do IndexedDB BiblingoSchemaV2
        return {
            weekOfYear: Math.floor(new Date().getTime() / (1000 * 60 * 60 * 24 * 7)),
            minutesSpent: 120, // 2 horas
            versesMemorized: ["João 3:16", "Salmos 23:1", "Gênesis 1:1"],
            topicsMastered: ["A Criação", "Os Patriarcas"]
        };
    }

    private applyKidsModeUI() {
        // Bloqueia ícones de configurações avançadas e oculta notificações de perda de corações
        console.log("Kids Mode Ativado: Sem perda de corações, UI simplificada.");
        document.body.classList.add("kids-mode-active");
    }

    private restoreDefaultUI() {
        console.log("Modo Padrão Restaurado.");
        document.body.classList.remove("kids-mode-active");
    }
}
