export interface UgcQuestion {
    type: 'choice' | 'order' | 'cloze' | 'open';
    prompt: string;
    options?: string[];
    correctAnswer: string | string[];
}

export interface UgcLesson {
    id: string;
    title: string;
    authorName: string;
    questions: UgcQuestion[];
}

export class UgcBuilder {
    private currentLesson: UgcLesson | null = null;

    public startNewLesson(title: string, author: string) {
        this.currentLesson = {
            id: `ugc_${Date.now()}`,
            title,
            authorName: author,
            questions: []
        };
    }

    public addQuestion(q: UgcQuestion) {
        if (this.currentLesson) {
            this.currentLesson.questions.push(q);
        }
    }

    public exportToJSON(): string {
        if (!this.currentLesson) throw new Error("Nenhuma lição ativa.");
        return JSON.stringify(this.currentLesson);
    }

    public async publishToServer(apiEndpoint: string): Promise<boolean> {
        if (!this.currentLesson) return false;
        
        try {
            const response = await fetch(apiEndpoint, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: this.exportToJSON()
            });
            return response.ok;
        } catch (e) {
            console.error("Erro ao publicar UGC", e);
            return false;
        }
    }
}
