export class JerichoRhythm {
    private canvas: HTMLCanvasElement;
    private ctx: CanvasRenderingContext2D;
    private isRunning = false;
    private animationId: number = 0;
    private startTime: number = 0;

    private readonly LANES = 3;
    private readonly HIT_ZONE_Y = 400;
    private orbs: { lane: number, y: number, active: boolean, type: string }[] = [];
    private score = 0;
    private faithLevel = 0;
    private round = 1; // 7 voltas = clímax

    constructor(canvasId: string) {
        this.canvas = document.getElementById(canvasId) as HTMLCanvasElement;
        if (!this.canvas) throw new Error(`Canvas ${canvasId} não encontrado.`);
        
        const dpr = window.devicePixelRatio || 1;
        this.canvas.width = 300 * dpr;
        this.canvas.height = 500 * dpr;
        
        this.ctx = this.canvas.getContext('2d')!;
        this.ctx.scale(dpr, dpr);
        
        this.canvas.style.width = `300px`;
        this.canvas.style.height = `500px`;

        this.setupEvents();
    }

    private setupEvents() {
        // Taps in columns
        this.canvas.addEventListener('pointerdown', (e) => {
            this.unlockAudio();
            const rect = this.canvas.getBoundingClientRect();
            const x = e.clientX - rect.left;
            const laneWidth = 300 / this.LANES;
            const lane = Math.floor(x / laneWidth);
            this.hitLane(lane);
        });

        const shoutBtn = document.getElementById('btnJerichoShout');
        if (shoutBtn) {
            shoutBtn.addEventListener('click', () => {
                this.unlockAudio();
                if (this.round >= 7 && this.faithLevel >= 100) {
                    this.collapseWall();
                } else {
                    alert("Ainda não é a 7ª volta, continue tocando o Shofar!");
                }
            });
        }

        document.addEventListener("visibilitychange", () => {
            if (document.hidden && this.isRunning) {
                this.pauseGame();
            }
        });
        
        window.addEventListener('blur', () => this.pauseGame());
    }

    private audioUnlocked = false;
    private unlockAudio() {
        if (!this.audioUnlocked) {
            // Simulando o destravamento do AudioContext real no primeiro toque
            console.log("[JerichoRhythm] AudioContext Silent Unlock triggered.");
            this.audioUnlocked = true;
        }
    }

    public pauseGame() {
        if (!this.isRunning) return;
        this.isRunning = false;
        cancelAnimationFrame(this.animationId);
        // Simulando a pausa de contexto de áudio se houvesse:
        // if (this.audioCtx) this.audioCtx.suspend();
        
        // Renderizar modal de pausa visual
        this.ctx.fillStyle = "rgba(0,0,0,0.7)";
        this.ctx.fillRect(0, 0, 300, 500);
        this.ctx.fillStyle = "#F59E0B";
        this.ctx.font = "24px 'Cinzel', serif";
        this.ctx.fillText("PAUSADO", 100, 250);
        console.log("Jericó Pausado (visibilitychange)");
    }

    public resumeGame() {
        if (this.isRunning) return;
        this.isRunning = true;
        // if (this.audioCtx) this.audioCtx.resume();
        this.lastTimestamp = performance.now();
        this.loop(performance.now());
    }

    private lastTimestamp: number = 0;

    public start() {
        if (this.isRunning) return;
        this.isRunning = true;
        this.score = 0;
        this.faithLevel = 0;
        this.round = 1;
        this.orbs = [];
        this.startTime = performance.now();
        this.lastTimestamp = this.startTime;
        this.loop(performance.now());
    }

    public stop() {
        this.isRunning = false;
        cancelAnimationFrame(this.animationId);
    }

    private loop(timestamp: number) {
        if (!this.isRunning) return;
        this.update(timestamp);
        this.draw();
        this.animationId = requestAnimationFrame(this.loop.bind(this));
    }

    private update(timestamp: number) {
        // Spawn Orbs occasionally
        if (Math.random() < 0.03) {
            this.orbs.push({ lane: Math.floor(Math.random() * this.LANES), y: -20, active: true, type: "normal" });
        }

        // Move Orbs (Rhythm Descent)
        const speed = 4;
        this.orbs.forEach(orb => {
            if (orb.active) {
                orb.y += speed;
                if (orb.y > 550) {
                    // Missed
                    orb.active = false;
                    this.faithLevel = Math.max(0, this.faithLevel - 5);
                    this.showFeedback("MISS", "#EF4444");
                }
            }
        });

        // Increase rounds over time just for simulation
        const elapsed = (timestamp - this.startTime) / 1000;
        if (elapsed > this.round * 15 && this.round < 7) {
            this.round++;
            console.log(`[Jericho] Entrando na volta ${this.round}!`);
        }

        if (this.round === 7 && this.faithLevel >= 100) {
            const btn = document.getElementById('btnJerichoShout');
            if (btn) btn.style.boxShadow = "0 0 30px #F59E0B";
        }
    }

    private hitLane(lane: number) {
        // Find lowest active orb in this lane
        let targetOrb = null;
        for (const orb of this.orbs) {
            if (orb.active && orb.lane === lane) {
                if (!targetOrb || orb.y > targetOrb.y) {
                    targetOrb = orb;
                }
            }
        }

        if (targetOrb) {
            const dist = Math.abs(targetOrb.y - this.HIT_ZONE_Y);
            if (dist < 20) {
                // PERFECT
                targetOrb.active = false;
                this.score += 100;
                this.faithLevel = Math.min(100, this.faithLevel + 10);
                this.showFeedback("PERFECT!", "#F59E0B");
                this.triggerVibration();
            } else if (dist < 50) {
                // GREAT
                targetOrb.active = false;
                this.score += 60;
                this.faithLevel = Math.min(100, this.faithLevel + 5);
                this.showFeedback("GREAT!", "#10B981");
            } else if (dist < 100) {
                // OK
                targetOrb.active = false;
                this.score += 20;
                this.showFeedback("OK", "#60A5FA");
            } else {
                // MISS (too early)
                this.faithLevel = Math.max(0, this.faithLevel - 5);
                this.showFeedback("MISS", "#EF4444");
            }
        }
    }

    private draw() {
        this.ctx.clearRect(0, 0, this.canvas.width, this.canvas.height);

        // Draw Lanes
        const laneWidth = 300 / this.LANES;
        this.ctx.strokeStyle = "rgba(255, 255, 255, 0.1)";
        for (let i = 1; i < this.LANES; i++) {
            this.ctx.beginPath();
            this.ctx.moveTo(i * laneWidth, 0);
            this.ctx.lineTo(i * laneWidth, 500);
            this.ctx.stroke();
        }

        // Draw Hit Zone
        this.ctx.fillStyle = "rgba(245, 158, 11, 0.2)";
        this.ctx.fillRect(0, this.HIT_ZONE_Y - 20, 300, 40);
        this.ctx.strokeStyle = "#F59E0B";
        this.ctx.lineWidth = 2;
        this.ctx.strokeRect(0, this.HIT_ZONE_Y - 20, 300, 40);

        // Draw Orbs
        this.orbs.forEach(orb => {
            if (orb.active) {
                this.ctx.fillStyle = "#F59E0B";
                this.ctx.beginPath();
                this.ctx.arc(orb.lane * laneWidth + laneWidth / 2, orb.y, 15, 0, Math.PI * 2);
                this.ctx.fill();
                this.ctx.shadowColor = "#F59E0B";
                this.ctx.shadowBlur = 10;
            }
        });
        this.ctx.shadowBlur = 0; // Reset

        // Draw HUD
        this.ctx.fillStyle = "#FFF";
        this.ctx.font = "16px sans-serif";
        this.ctx.textAlign = "left";
        this.ctx.fillText(`Score: ${this.score}`, 10, 20);
        this.ctx.fillText(`Volta: ${this.round}/7`, 10, 40);
        this.ctx.fillText(`Fé: ${this.faithLevel}%`, 10, 60);
    }

    private showFeedback(text: string, color: string) {
        // Simple canvas overlay feedback could be drawn here in draw() phase by pushing to a feedback array
        console.log(`[Rhythm] ${text}`);
    }

    private triggerVibration() {
        if (navigator.vibrate) {
            navigator.vibrate(20);
        }
    }

    private collapseWall() {
        this.stop();
        alert("BUUUUUUM! As muralhas caíram com o toque do Shofar! Vitória Régia!");
        document.getElementById("jerichoModal")!.style.display = "none";
    }
}
