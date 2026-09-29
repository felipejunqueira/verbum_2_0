export class NoahArkGame {
    private canvas: HTMLCanvasElement;
    private ctx: CanvasRenderingContext2D;
    private readonly GRID_SIZE = 6;
    private readonly TILE_SIZE = 60;
    private grid: number[][] = [];
    
    // Animais: 1: Leão, 2: Pomba, 3: Cordeiro, 4: Cervo, 5: Águia
    private readonly ANIMALS = ["", "🦁", "🕊️", "🐑", "🦌", "🦅"];
    private readonly COLORS = ["", "#FCD34D", "#F3F4F6", "#E5E7EB", "#D97706", "#9CA3AF"];

    // Swipe state
    private startX = 0;
    private startY = 0;
    private selectedRow = -1;
    private selectedCol = -1;
    private isSwiping = false;

    // Game state
    private score = 0;
    private pairsRescued = 0;
    private maxPairs = 12;
    private floodLevel = 0;
    private floodInterval: any;
    private isBoardLocked = false;

    constructor(canvasId: string) {
        this.canvas = document.getElementById(canvasId) as HTMLCanvasElement;
        if (!this.canvas) throw new Error(`Canvas ${canvasId} não encontrado.`);
        
        const dpr = window.devicePixelRatio || 1;
        this.canvas.width = this.GRID_SIZE * this.TILE_SIZE * dpr;
        this.canvas.height = this.GRID_SIZE * this.TILE_SIZE * dpr;
        
        this.ctx = this.canvas.getContext('2d')!;
        this.ctx.scale(dpr, dpr);
        
        this.canvas.style.width = `${this.GRID_SIZE * this.TILE_SIZE}px`;
        this.canvas.style.height = `${this.GRID_SIZE * this.TILE_SIZE}px`;
        this.canvas.style.touchAction = 'none'; // Prevenir scroll no mobile

        this.initGrid();
        this.draw();
        this.setupEvents();
        this.startFlood();
    }

    private initGrid() {
        for (let r = 0; r < this.GRID_SIZE; r++) {
            this.grid[r] = [];
            for (let c = 0; c < this.GRID_SIZE; c++) {
                this.grid[r][c] = Math.floor(Math.random() * 5) + 1;
            }
        }
        // Limpar matches iniciais
        while (this.checkMatches().length > 0) {
            for (let r = 0; r < this.GRID_SIZE; r++) {
                for (let c = 0; c < this.GRID_SIZE; c++) {
                    this.grid[r][c] = Math.floor(Math.random() * 5) + 1;
                }
            }
        }
    }

    private setupEvents() {
        this.canvas.addEventListener('pointerdown', this.onPointerDown.bind(this));
        this.canvas.addEventListener('pointermove', this.onPointerMove.bind(this));
        this.canvas.addEventListener('pointerup', this.onPointerUp.bind(this));
        
        window.addEventListener('blur', () => this.isPaused = true);
        window.addEventListener('focus', () => {
            this.isPaused = false;
            this.lastFrameTime = performance.now();
        });
    }

    private getCoords(e: PointerEvent): { r: number, c: number } {
        const rect = this.canvas.getBoundingClientRect();
        const scaleX = this.canvas.width / rect.width / (window.devicePixelRatio || 1);
        const scaleY = this.canvas.height / rect.height / (window.devicePixelRatio || 1);
        const x = (e.clientX - rect.left) * scaleX;
        const y = (e.clientY - rect.top) * scaleY;
        return { r: Math.floor(y / this.TILE_SIZE), c: Math.floor(x / this.TILE_SIZE) };
    }

    private onPointerDown(e: PointerEvent) {
        if (this.isBoardLocked || this.isPaused) return;
        this.isSwiping = true;
        this.startX = e.clientX;
        this.startY = e.clientY;
        const { r, c } = this.getCoords(e);
        if (r < 0 || r >= this.GRID_SIZE || c < 0 || c >= this.GRID_SIZE) return;
        this.selectedRow = r;
        this.selectedCol = c;
    }

    private onPointerMove(e: PointerEvent) {
        if (!this.isSwiping) return;
        // Desenhar indicador visual de seleção poderia ir aqui
    }

    private onPointerUp(e: PointerEvent) {
        if (!this.isSwiping || this.isBoardLocked || this.isPaused) return;
        this.isSwiping = false;

        if (this.selectedRow === -1 || this.selectedCol === -1) return;

        const dx = e.clientX - this.startX;
        const dy = e.clientY - this.startY;
        const threshold = 20;

        if (Math.abs(dx) < threshold && Math.abs(dy) < threshold) return;

        let targetRow = this.selectedRow;
        let targetCol = this.selectedCol;

        if (Math.abs(dx) > Math.abs(dy)) {
            if (Math.abs(dx) > threshold) targetCol += dx > 0 ? 1 : -1;
        } else {
            if (Math.abs(dy) > threshold) targetRow += dy > 0 ? 1 : -1;
        }

        if (targetRow >= 0 && targetRow < this.GRID_SIZE && targetCol >= 0 && targetCol < this.GRID_SIZE && (targetRow !== this.selectedRow || targetCol !== this.selectedCol)) {
            this.swap(this.selectedRow, this.selectedCol, targetRow, targetCol);
        }

        this.selectedRow = -1;
        this.selectedCol = -1;
    }

    private swap(r1: number, c1: number, r2: number, c2: number) {
        this.isBoardLocked = true;
        const temp = this.grid[r1][c1];
        this.grid[r1][c1] = this.grid[r2][c2];
        this.grid[r2][c2] = temp;
        
        this.draw();
        
        setTimeout(() => {
            const matches = this.checkMatches();
            if (matches.length > 0) {
                this.processMatches(matches);
            } else {
                // Revert
                const t = this.grid[r1][c1];
                this.grid[r1][c1] = this.grid[r2][c2];
                this.grid[r2][c2] = t;
                this.draw();
                this.isBoardLocked = false;
            }
        }, 300);
    }

    private checkMatches(): { r: number, c: number }[] {
        let matched = new Set<string>();

        // Horizontal
        for (let r = 0; r < this.GRID_SIZE; r++) {
            for (let c = 0; c < this.GRID_SIZE - 2; c++) {
                const type = this.grid[r][c];
                if (type === 0) continue;
                if (this.grid[r][c+1] === type && this.grid[r][c+2] === type) {
                    matched.add(`${r},${c}`);
                    matched.add(`${r},${c+1}`);
                    matched.add(`${r},${c+2}`);
                }
            }
        }

        // Vertical
        for (let c = 0; c < this.GRID_SIZE; c++) {
            for (let r = 0; r < this.GRID_SIZE - 2; r++) {
                const type = this.grid[r][c];
                if (type === 0) continue;
                if (this.grid[r+1][c] === type && this.grid[r+2][c] === type) {
                    matched.add(`${r},${c}`);
                    matched.add(`${r+1},${c}`);
                    matched.add(`${r+2},${c}`);
                }
            }
        }

        return Array.from(matched).map(s => {
            const [r, c] = s.split(',');
            return { r: parseInt(r), c: parseInt(c) };
        });
    }

    private processMatches(matches: { r: number, c: number }[]) {
        matches.forEach(m => {
            if (this.grid[m.r][m.c] !== 0) {
                this.grid[m.r][m.c] = 0;
                this.pairsRescued++;
                this.score += 10;
            }
        });
        
        this.draw();
        
        setTimeout(() => {
            this.applyGravity();
            this.fillEmpty();
            this.draw();
            
            const newMatches = this.checkMatches();
            if (newMatches.length > 0) {
                setTimeout(() => this.processMatches(newMatches), 300);
            } else {
                this.isBoardLocked = false;
                this.checkWin();
            }
        }, 300);
    }

    private applyGravity() {
        for (let c = 0; c < this.GRID_SIZE; c++) {
            let emptySpaces = 0;
            for (let r = this.GRID_SIZE - 1; r >= 0; r--) {
                if (this.grid[r][c] === 0) {
                    emptySpaces++;
                } else if (emptySpaces > 0) {
                    this.grid[r + emptySpaces][c] = this.grid[r][c];
                    this.grid[r][c] = 0;
                }
            }
        }
    }

    private fillEmpty() {
        for (let c = 0; c < this.GRID_SIZE; c++) {
            for (let r = 0; r < this.GRID_SIZE; r++) {
                if (this.grid[r][c] === 0) {
                    this.grid[r][c] = Math.floor(Math.random() * 5) + 1;
                }
            }
        }
    }

    private checkWin() {
        if (this.pairsRescued >= this.maxPairs) {
            this.winGame();
        }
    }

    private draw() {
        this.ctx.clearRect(0, 0, this.canvas.width, this.canvas.height);

        for (let r = 0; r < this.GRID_SIZE; r++) {
            for (let c = 0; c < this.GRID_SIZE; c++) {
                const type = this.grid[r][c];
                if (type === 0) continue;

                const x = c * this.TILE_SIZE;
                const y = r * this.TILE_SIZE;

                this.ctx.fillStyle = this.COLORS[type];
                this.ctx.beginPath();
                this.ctx.roundRect(x + 4, y + 4, this.TILE_SIZE - 8, this.TILE_SIZE - 8, 8);
                this.ctx.fill();

                this.ctx.font = "30px sans-serif";
                this.ctx.textAlign = "center";
                this.ctx.textBaseline = "middle";
                this.ctx.fillText(this.ANIMALS[type], x + this.TILE_SIZE / 2, y + this.TILE_SIZE / 2 + 2);
            }
        }
    }

    private lastFrameTime: number = 0;
    private isPaused: boolean = false;
    private floodSpeedPerSec: number = 5 / 3; // 5% a cada 3 segundos

    private startFlood() {
        const floodEl = document.getElementById('floodWaterFill');
        if (!floodEl) return;
        
        this.lastFrameTime = performance.now();
        this.isPaused = false;
        
        const loop = () => {
            if (this.floodLevel >= 100) {
                this.loseGame();
                return;
            }
            if (this.pairsRescued >= this.maxPairs) {
                return; // Win
            }
            
            const now = performance.now();
            const rawDelta = (now - this.lastFrameTime) / 1000;
            const delta = Math.min(rawDelta, 0.1); // Trava o delta a no máximo 100ms
            this.lastFrameTime = now;
            
            if (!this.isPaused) {
                this.floodLevel += this.floodSpeedPerSec * delta;
                floodEl.style.height = `${this.floodLevel}%`;
            }
            
            this.floodInterval = requestAnimationFrame(loop) as unknown as NodeJS.Timeout;
        };
        
        this.floodInterval = requestAnimationFrame(loop) as unknown as NodeJS.Timeout;
    }

    private winGame() {
        cancelAnimationFrame(this.floodInterval as unknown as number);
        alert(`Vitória Sagrada! Você resgatou os animais antes do dilúvio. Pontos: ${this.score}`);
        document.getElementById("noahArkModal")!.style.display = "none";
    }

    private loseGame() {
        cancelAnimationFrame(this.floodInterval as unknown as number);
        alert(`A chuva prevaleceu. A Arca partiu sem os últimos animais. Tente novamente!`);
        document.getElementById("noahArkModal")!.style.display = "none";
    }
}
