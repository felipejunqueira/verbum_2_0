export class AudioSystem {
    private audioCtx: AudioContext | null = null;
    private isMuted: boolean = false;

    constructor() {
        this.isMuted = (typeof localStorage !== "undefined" && localStorage.getItem("verbum_audio_muted") === "true");
    }

    public initAudio(): void {
        if (!this.audioCtx && typeof window !== "undefined") {
            const AudioContextClass = window.AudioContext || (window as any).webkitAudioContext;
            if (AudioContextClass) {
                try {
                    this.audioCtx = new AudioContextClass();
                } catch (e) {
                    console.warn("Failed to initialize AudioContext", e);
                }
            }
        }
    }

    public toggleMute(): boolean {
        this.isMuted = !this.isMuted;
        if (typeof localStorage !== "undefined") {
            localStorage.setItem("verbum_audio_muted", this.isMuted ? "true" : "false");
        }
        return this.isMuted;
    }

    public getMutedState(): boolean {
        return this.isMuted;
    }

    public playChord(freqs: number[], type: OscillatorType = "sine", duration: number = 0.25): void {
        if (this.isMuted) return;
        try {
            this.initAudio();
            if (!this.audioCtx) return;
            if (this.audioCtx.state === "suspended") {
                this.audioCtx.resume();
            }
            freqs.forEach((f, idx) => {
                setTimeout(() => {
                    if (!this.audioCtx) return;
                    const osc = this.audioCtx.createOscillator();
                    const gain = this.audioCtx.createGain();
                    osc.type = type;
                    osc.frequency.setValueAtTime(f, this.audioCtx.currentTime);
                    gain.gain.setValueAtTime(0.1, this.audioCtx.currentTime);
                    gain.gain.exponentialRampToValueAtTime(0.001, this.audioCtx.currentTime + duration);
                    osc.connect(gain);
                    gain.connect(this.audioCtx.destination);
                    osc.start();
                    osc.stop(this.audioCtx.currentTime + duration);
                }, idx * 60);
            });
        } catch (e) {
            console.warn("Audio playback failed", e);
        }
    }

    public playCorrectSound(): void {
        this.playChord([523.25, 659.25, 783.99, 1046.50], "sine", 0.35);
    }

    public playWrongSound(): void {
        this.playChord([220.00, 207.65], "sawtooth", 0.25);
    }
}
