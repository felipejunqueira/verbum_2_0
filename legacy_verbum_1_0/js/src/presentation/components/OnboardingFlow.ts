export class OnboardingFlow {
    private isCompleted: boolean = false;

    constructor() {
        this.checkOnboardingStatus();
    }

    private checkOnboardingStatus() {
        try {
            const completed = localStorage.getItem("onboarding_completed");
            if (!completed) {
                this.renderOnboardingModal();
            } else {
                this.isCompleted = true;
            }
        } catch (e) {
            console.error("Erro ao verificar onboarding:", e);
        }
    }

    private renderOnboardingModal() {
        const overlay = document.createElement('div');
        overlay.id = "onboardingOverlay";
        overlay.style.position = "fixed";
        overlay.style.inset = "0";
        overlay.style.backgroundColor = "var(--bg-default)";
        overlay.style.zIndex = "99999";
        overlay.style.display = "flex";
        overlay.style.flexDirection = "column";
        overlay.style.alignItems = "center";
        overlay.style.justifyContent = "center";
        overlay.style.padding = "24px";
        overlay.style.color = "var(--text-primary)";
        overlay.style.textAlign = "center";
        
        const content = `
            <div style="max-width: 600px; animation: fadeIn 0.5s ease-in;">
                <div style="font-size: 4rem; margin-bottom: 20px;">👑</div>
                <h1 style="font-family: var(--font-display); color: var(--gold-primary); margin-bottom: 16px;">Bem-vindo ao VERBUM</h1>
                <p style="font-size: 1.1rem; color: var(--text-secondary); margin-bottom: 32px; line-height: 1.6;">
                    Você foi chamado para uma jornada épica de conhecimento e batalhas de fé. Escolha a sua Tribo inicial e ganhe o seu Deck de Cartas dos Patriarcas.
                </p>
                <div style="display: flex; gap: 16px; justify-content: center; flex-wrap: wrap; margin-bottom: 40px;">
                    <div class="tribe-selector" style="background: var(--bg-surface); border: 2px solid var(--border-gold); padding: 16px; border-radius: 12px; cursor: pointer; transition: 0.3s;" onclick="this.style.background='rgba(245, 158, 11, 0.2)'">
                        <div style="font-size: 2rem;">🦁</div>
                        <div style="font-weight: bold; margin-top: 8px;">Tribo de Judá</div>
                    </div>
                    <div class="tribe-selector" style="background: var(--bg-surface); border: 2px solid #60A5FA; padding: 16px; border-radius: 12px; cursor: pointer; transition: 0.3s;" onclick="this.style.background='rgba(96, 165, 250, 0.2)'">
                        <div style="font-size: 2rem;">🐺</div>
                        <div style="font-weight: bold; margin-top: 8px;">Tribo de Benjamim</div>
                    </div>
                </div>
                <button class="btn-primary-action" id="btnFinishOnboarding" style="padding: 16px 32px; font-size: 1.1rem; border-radius: var(--radius-full);">ACEITAR O CHAMADO ➔</button>
            </div>
        `;
        
        overlay.innerHTML = content;
        document.body.appendChild(overlay);

        document.getElementById("btnFinishOnboarding")?.addEventListener('click', () => {
            this.finishOnboarding(overlay);
        });
    }

    private finishOnboarding(overlay: HTMLElement) {
        overlay.style.opacity = "0";
        overlay.style.transition = "opacity 0.5s ease";
        
        setTimeout(() => {
            overlay.remove();
            localStorage.setItem("onboarding_completed", "true");
            this.isCompleted = true;
            this.showToast("Deck dos Patriarcas Adquirido! 🎴");
        }, 500);
    }

    private showToast(message: string) {
        const toastContainer = document.getElementById("toastContainer");
        if (!toastContainer) return;

        const toast = document.createElement("div");
        toast.className = "app-toast success";
        toast.innerHTML = `<span class="toast-icon">✨</span><span class="toast-msg">${message}</span>`;
        toastContainer.appendChild(toast);

        setTimeout(() => {
            toast.style.animation = "slideOutRight 0.3s forwards";
            setTimeout(() => toast.remove(), 300);
        }, 4000);
    }
}
