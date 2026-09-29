export class BibleVoiceNarrator {
    private synth: SpeechSynthesis;
    private currentUtterance: SpeechSynthesisUtterance | null = null;
    private isMuted: boolean = false;

    constructor() {
        this.synth = window.speechSynthesis;
    }

    public toggleMute(muted: boolean): void {
        this.isMuted = muted;
        if (muted) {
            this.stop();
        }
    }

    public async speak(text: string, rate: number = 1.0, pitch: number = 0.9): Promise<void> {
        if (this.isMuted) return;

        return new Promise((resolve) => {
            this.stop();

            const utterance = new SpeechSynthesisUtterance(text);
            utterance.lang = 'pt-BR';
            utterance.rate = rate;
            utterance.pitch = pitch;

            // Busca por vozes de melhor qualidade em português
            const voices = this.synth.getVoices();
            const ptVoice = voices.find(v => v.lang.includes('pt-BR') && (v.name.includes('Google') || v.name.includes('Premium')));
            
            if (ptVoice) {
                utterance.voice = ptVoice;
            }

            utterance.onend = () => {
                this.currentUtterance = null;
                resolve();
            };

            this.currentUtterance = utterance;
            this.synth.speak(utterance);
        });
    }

    public stop(): void {
        if (this.synth.speaking) {
            this.synth.cancel();
            this.currentUtterance = null;
        }
    }
}
