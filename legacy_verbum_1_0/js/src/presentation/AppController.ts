import { HybridEvaluator } from '../core/ai/HybridEvaluator';

export class AppController {
    private hybridAi: HybridEvaluator;

    constructor() {
        this.hybridAi = HybridEvaluator.getInstance();
    }

    public async init(): Promise<void> {
        this.setupNavigationListeners();
        this.setupModalTriggers();
        this.setupGameLaunchers();
        this.setupGlobalImageFallbacks();
        
        // Ativar aba de estudo por padrão
        this.switchView('view-study');

        // Sync initial active state on navigation buttons
        document.querySelectorAll('.mobile-nav-item, .nav-item').forEach(nav => nav.classList.remove('active'));
        document.querySelectorAll('.mobile-nav-item[data-tab="view-study"], .nav-item[data-tab="view-study"]').forEach(nav => nav.classList.add('active'));
        
        // Initialize AI Subsystem
        try {
            await this.hybridAi.initialize();
            console.log("[AppController] Hybrid AI Initialized.");
        } catch (e) {
            console.warn("[AppController] Fallback UI - AI module failed to load.");
        }

        // Mock UI Binding for Journey
        this.throttleAction(document.getElementById("btnCheckAnswer") as HTMLButtonElement, async () => {
            const answerText = (document.getElementById("openAnswerInput") as HTMLTextAreaElement)?.value || "";
            const questionMock = { id: 'q1', type: 'open' };
            const rubricMock = { maxScore: 10, requiredConcepts: [{ weight: 10, conceptId: 'c1', description: 'Faith', acceptableExamples: ['fé', 'acreditar'] }] };
            await this.handleOpenAnswerSubmit(questionMock, rubricMock, answerText);
        });
    }

    private setupNavigationListeners() {
        // Delegação Global de Navegação para imortalidade contra re-render
        document.addEventListener('click', (event: MouseEvent) => {
            const targetBtn = (event.target as HTMLElement).closest<HTMLElement>('[data-tab]');
            if (!targetBtn) return;

            const targetId = targetBtn.getAttribute('data-tab');
            if (targetId) {
                this.switchView(targetId);
                
                // Sincronizar classes ativas visualmente
                document.querySelectorAll('[data-tab]').forEach(btn => btn.classList.remove('active'));
                document.querySelectorAll(`[data-tab="${targetId}"]`).forEach(btn => btn.classList.add('active'));
            }
        });

        // Delegação para botões de submissão da IA
        document.addEventListener('click', (event: MouseEvent) => {
            const submitBtn = (event.target as HTMLElement).closest<HTMLElement>('#btn-submit-ai');
            if (!submitBtn) return;
            
            // Reutiliza a mecânica de throttle
            if (submitBtn.classList.contains('is-loading')) return;
            this.throttleAction(submitBtn as HTMLButtonElement, async () => {
                const answerText = (document.getElementById("ai-user-answer") as HTMLTextAreaElement)?.value || "";
                if (!answerText.trim() || answerText.trim().length < 5) return; // Ignora submissões vazias ou muito curtas
                
                // Puxa a questão real do escopo global (app.js legacy compatibility)
                const currentQuestion = window.currentQuestions ? window.currentQuestions[window.currentQIndex] : null;
                if (!currentQuestion || currentQuestion.type !== 'open') return;
                
                const questionData = { id: `q_${window.currentQIndex}`, type: 'open', question: currentQuestion.question };
                const rubricData = currentQuestion.rubric || { maxScore: 10, requiredConcepts: [], misconceptions: [] };
                
                // Revela container de feedback e oculta botão de avançar provisoriamente
                const feedbackContainer = document.getElementById('ai-feedback-container');
                const btnNext = document.getElementById('btnNextQuestion');
                if (feedbackContainer) feedbackContainer.style.display = 'block';
                if (btnNext) btnNext.style.display = 'none';
                
                await this.handleOpenAnswerSubmit(questionData, rubricData, answerText);
                
                // Habilita o avanço
                if (btnNext) btnNext.style.display = 'block';
            });
        });
        // Delegação para o botão "Avançar na Trilha" após feedback da IA
        document.addEventListener('click', (event: MouseEvent) => {
            const nextBtn = (event.target as HTMLElement).closest<HTMLElement>('#btnNextQuestion');
            if (!nextBtn) return;
            
            // Oculta a área de IA e aciona o avanço da lição (app.js)
            const feedbackContainer = document.getElementById('ai-feedback-container');
            const aiInteractionArea = document.getElementById("aiInteractionArea");
            if (feedbackContainer) feedbackContainer.style.display = 'none';
            if (aiInteractionArea) aiInteractionArea.style.display = 'none';
            
            if (typeof window.advanceQuestion === 'function') {
                window.advanceQuestion();
            }
        });
    }

    private switchView(targetViewId: string): void {
        const screens = document.querySelectorAll<HTMLElement>('.screen-view, .app-view, .tab-view, section[data-view]');
        screens.forEach(el => {
            el.style.display = 'none';
            el.classList.remove('active', 'view-visible');
            el.setAttribute('aria-hidden', 'true');
        });

        const target = document.getElementById(targetViewId);
        if (target) {
            target.style.display = '';
            target.classList.add('active', 'view-visible');
            target.setAttribute('aria-hidden', 'false');
            window.scrollTo({ top: 0, behavior: 'instant' });
        }
    }

    private setupModalTriggers() {
        // Bind generic close buttons
        document.querySelectorAll('.btn-modal-close').forEach(btn => {
            btn.addEventListener('click', (e) => {
                const modal = (e.target as HTMLElement).closest('.app-modal-overlay') as HTMLElement;
                if (modal) modal.style.display = 'none';
            });
        });
    }

    private setupGlobalImageFallbacks() {
        document.addEventListener('error', (e: any) => {
            if (e.target && e.target.tagName && e.target.tagName.toLowerCase() === 'img') {
                e.target.src = 'data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHdpZHRoPSIxMDAiIGhlaWdodD0iMTAwIj48cmVjdCB3aWR0aD0iMTAwIiBoZWlnaHQ9IjEwMCIgZmlsbD0iIzMzMyIvPjx0ZXh0IHg9IjUwJSIgeT0iNTAlIiBmaWxsPSIjOTk5IiBmb250LWZhbWlseT0ic2Fucy1zZXJpZiIgZm9udC1zaXplPSIxMiIgZG9taW5hbnQtYmFzZWxpbmU9Im1pZGRsZSIgdGV4dC1hbmNob3I9Im1pZGRsZSI+SW1hZ2U8L3RleHQ+PC9zdmc+';
            }
        }, true);
    }

    public throttleAction(btn: HTMLButtonElement | null, action: () => Promise<void>) {
        if (!btn) return;
        btn.addEventListener('click', async () => {
            if (btn.classList.contains('is-loading')) return;
            btn.classList.add('is-loading');
            btn.style.opacity = '0.6';
            btn.style.pointerEvents = 'none';
            try {
                await action();
            } finally {
                btn.classList.remove('is-loading');
                btn.style.opacity = '1';
                btn.style.pointerEvents = 'auto';
            }
        });
    }

    private setupGameLaunchers() {
        const btnNoah = document.getElementById('btnLaunchNoahArk');
        if (btnNoah) {
            btnNoah.addEventListener('click', async () => {
                document.getElementById('noahArkModal')!.style.display = 'flex';
                const { NoahArkGame } = await import('./components/NoahArkGame');
                new NoahArkGame('noahArkCanvas');
            });
        }

        const btnJericho = document.getElementById('btnLaunchJericho');
        if (btnJericho) {
            btnJericho.addEventListener('click', async () => {
                document.getElementById('jerichoModal')!.style.display = 'flex';
                const { JerichoRhythm } = await import('./components/JerichoRhythm');
                const game = new JerichoRhythm('jerichoCanvas');
                game.start();
            });
        }

        // Generic Launchers
        const launchers: Record<string, string> = {
            'btnLaunchCampaign': 'campaignModal',
            'btnLaunchTournament': 'tournamentModal'
        };

        for (const [btnId, modalId] of Object.entries(launchers)) {
            const btn = document.getElementById(btnId);
            const modal = document.getElementById(modalId);
            if (btn && modal) {
                btn.addEventListener('click', () => {
                    modal.style.display = 'flex';
                });
            }
        }

        const btnArmor = document.getElementById('mobNavProfile');
        if (btnArmor) {
            btnArmor.addEventListener('click', () => {
                document.getElementById('armorModal')!.style.display = 'flex';
            });
        }
    }

    private async handleOpenAnswerSubmit(question: any, rubric: any, answerText: string): Promise<void> {
        const banner = document.getElementById("feedbackBanner")!;
        const title = document.getElementById("feedbackTitle")!;
        const text = document.getElementById("feedbackText")!;
        const btn = document.getElementById("btnCheckAnswer") as HTMLButtonElement;

        btn.disabled = true;
        btn.textContent = "⏳ ANALISANDO CONCEITOS (MiniLM)...";

        const result = await this.hybridAi.evaluateOpenAnswer(answerText, rubric);

        btn.textContent = "🕊️ SINTETIZANDO ORIENTAÇÃO (Llama 3.2)...";
        
        title.textContent = `Avaliador Socrático (Nota: ${result.diagnostic.finalScore}/${result.diagnostic.maxScore})`;
        text.textContent = result.feedback;
        
        banner.className = `socratic-card ${result.diagnostic.status}`;
        banner.style.display = "flex";

        btn.disabled = false;
        btn.textContent = "CONTINUAR ➔";
    }
}
