import { BIBLE_CURRICULUM } from './data/bibleData';
(window as any).BIBLE_CURRICULUM = BIBLE_CURRICULUM;
import './legacy/cardsData.js';
import './legacy/tribesData.js';
import './legacy/wordGameData.js';
import './legacy/timelineData.js';
import './legacy/clanWarData.js';
import './legacy/cardDuelEngine.js';
import './legacy/clanWarEngine.js';
import './legacy/networkService.js';
import './legacy/qrService.js';
import './legacy/bibleChatEngine.js';
import './legacy/dbService.js';
import './legacy/socialData.js';
import './legacy/submodularOptimizer.js';
import './legacy/gamification.js';
import './legacy/aiEvaluator.js';
import './features/games/word-game/WordGame.js';
import './features/games/timeline-game/TimelineGame.js';
import './features/games/tcg-duel/CardDuelGame.js';
import './features/games/ClanWar.js';
import './features/collection/shop/Shop.js';
import './features/collection/social/Leaderboard.js';
import './features/collection/social/Tribes.js';
import './features/profile/stats/ProfileInventory.js';
import './features/profile/stats/UserProfile.js';
import './features/study/BibleChat.js';
import './legacy/router.js';
import './legacy/hubTriggers.js';
import './legacy/studyFlow.js';
import './legacy/app.js';

import { BibleVoiceNarrator } from './core/ai/BibleVoiceNarrator';
import { FSRSEngine, Rating } from './core/ai/FSRSEngine';
import { HybridEvaluator } from './core/ai/HybridEvaluator';
import { CampaignEngine } from './core/systems/CampaignEngine';
import { LiveOpsCalendar } from './core/systems/LiveOpsCalendar';
import { PushNotificationService } from './core/systems/PushNotificationService';
import { UgcBuilder } from './core/systems/UgcBuilder';
import { AppController } from './presentation/AppController';

declare global {
    interface Window {
        Verbum: any;
    }
}

window.Verbum = {
    BibleVoiceNarrator,
    FSRSEngine,
    HybridEvaluator,
    Rating,
    CampaignEngine,
    LiveOpsCalendar,
    PushNotificationService,
    UgcBuilder,
    // Note: We use dynamic imports for heavy games to reduce initial bundle size!
    isLaunchingGame: false,
    launchNoahArk: async () => {
        if (window.Verbum.isLaunchingGame) return;
        window.Verbum.isLaunchingGame = true;
        try {
            const { NoahArkGame } = await import('./presentation/components/NoahArkGame');
            document.getElementById("noahArkModal")!.style.display = "flex";
            new NoahArkGame("noahArkCanvas");
        } finally {
            window.Verbum.isLaunchingGame = false;
        }
    },
    launchJericho: async () => {
        if (window.Verbum.isLaunchingGame) return;
        window.Verbum.isLaunchingGame = true;
        try {
            const { JerichoRhythm } = await import('./presentation/components/JerichoRhythm');
            document.getElementById("jerichoModal")!.style.display = "flex";
            const game = new JerichoRhythm("jerichoCanvas");
            game.start();
        } finally {
            window.Verbum.isLaunchingGame = false;
        }
    }
};

import { OnboardingFlow } from './presentation/components/OnboardingFlow';
import { TelemetryService } from './core/systems/TelemetryService';

// Wire up UI events when DOM is ready
document.addEventListener("DOMContentLoaded", () => {
    // 0. Error Boundaries Globais
    window.onerror = function (msg, url, lineNo, columnNo, error) {
        console.error("Global Error Caught: ", msg, error);
        showErrorBanner();
        return false;
    };
    window.addEventListener("unhandledrejection", (event) => {
        console.error("Unhandled Rejection: ", event.reason);
        showErrorBanner();
    });

    function showErrorBanner() {
        if (document.getElementById("global-error-banner")) return;
        const banner = document.createElement("div");
        banner.id = "global-error-banner";
        banner.style.cssText = "position:fixed;top:0;left:0;width:100%;background:#b45309;color:#fff;text-align:center;padding:12px;z-index:99999;cursor:pointer;font-family:sans-serif;font-weight:bold;";
        banner.innerText = "Algo se moveu fora do lugar. Clique para restabelecer a paz.";
        banner.onclick = () => window.location.reload();
        document.body.prepend(banner);
    }

    // 1. Inicializar Telemetria Ética
    const telemetry = TelemetryService.getInstance();
    const startTime = performance.now();

    // 2. Fluxo Principal da Aplicação
    const app = new AppController();
    app.init();

    // 3. Primeira Experiência (FTUE)
    new OnboardingFlow();

    // Logar Tempo de Renderização Inicial (TFMP)
    telemetry.trackPerformance("TFMP", performance.now() - startTime);

    // PWA Auto-Update Logic
    if ("serviceWorker" in navigator) {
        navigator.serviceWorker.register("/sw.js").then((reg) => {
            reg.update(); // Force check on load
        });

        let refreshing = false;
        navigator.serviceWorker.addEventListener("controllerchange", () => {
            if (!refreshing) {
                refreshing = true;
                window.location.reload();
            }
        });
    }

    // PWA Install Button Lifecycle
    const btnPwa = document.getElementById("btnPwaInstall");
    const isStandalone = window.matchMedia("(display-mode: standalone)").matches || 
                         (window.navigator as any).standalone === true;
    
    if (isStandalone && btnPwa) {
        btnPwa.style.display = 'none';
    }

    window.addEventListener('appinstalled', () => {
        if (btnPwa) {
            btnPwa.style.transition = "opacity 0.5s ease-out";
            btnPwa.style.opacity = "0";
            setTimeout(() => btnPwa.style.display = 'none', 500);
        }
    });
});

console.log("Verbum Web App (Fase 14) - Onboarding e Telemetria Ativados!");
