/**
 * VERBUM — O REINO DA PALAVRA
 * Master Orchestrator: initializes all sub-modules and wires up DOMContentLoaded.
 * 
 * Sub-modules (loaded via index.html <script> tags in order):
 *   gamification.js  → GamificationManager (game)
 *   cardDuelEngine.js → CardDuelEngine (duelEngine)
 *   networkService.js → NetworkService (netService)
 *   clanWarEngine.js  → ClanWarEngine (clanWarEngine)
 *   bibleChatEngine.js → BibleChatEngine (bibleChat)
 *   router.js        → nav, modals, toast
 *   hubTriggers.js   → game launchers
 *   studyFlow.js     → lesson state machine
 *   gameEngines.js   → all game UIs
 */

/**
 * VERBUM — O REINO DA PALAVRA
 * Master Controller: Hub de Jogos, Trilha S-Curve 3D, Duelo TCG (Local & Online),
 * Guerra das Tribos 6v6 (Local & Online), Linha do Tempo, Palavra Sagrada,
 * QR Code de Amizade, Chat Bíblico com IA (Llama) & Gamificação.
 */

const game = new GamificationManager();
// Prevent duplicate event listener registration
let listenersInitialized = false;
const duelEngine = new CardDuelEngine();
const netService = new NetworkService();
const clanWarEngine = new ClanWarEngine();
const bibleChat = new BibleChatEngine();

// Estado Global da Aplicação
let currentLesson = null;
let currentQuestions = [];
let currentQIndex = 0;
let selectedOption = null;
let isAnswerChecked = false;
let selectedEditAvatar = "⚔️";
let selectedFriendAvatar = "🛡️";
let onNoticeDismissCallback = null;
let currentActiveOnlineGameType = null; // "tcg_duel" ou "clan_war"

// Estado do Jogo da Palavra Sagrada
let currentWordIndex = 0;
let currentWordTyped = [];
let usedKeyButtons = [];

// Estado da Questão de Ordenação
let currentOrderedTokens = [];

// Estado da Questão de Lacunas (Cloze)
let currentClozeAnswers = {};

// Estado da Linha do Tempo Sagrada
let currentTimelineStageIdx = 0;
let currentTimelineSelectedSlots = [null, null, null, null];
let currentTimelinePlacedEvents = [];

// ==========================================================================
// INICIALIZAÇÃO IMEDIATA E SÍNCRONA
// ==========================================================================
document.addEventListener("DOMContentLoaded", () => {
  setupNavigationTabs();
  setupEventListeners();
  setupModals();
  setupHubGameTriggers();
  setupKeyboardShortcuts();

  renderLearningPath();
  renderTribesGrid();
  renderShop();
  renderLeaderboard();
  renderAchievements();
  renderProfileQRCode();
  renderProfileInventory();
  renderChatHistory();
  updateClanHeaderDisplay();

  game.updateUI();
  initDatabaseData();
  checkUrlForFriendInvite();
  registerServiceWorker();
  
  let _resizeTimer = null;
  window.addEventListener("resize", () => {
    if (_resizeTimer) clearTimeout(_resizeTimer);
    _resizeTimer = setTimeout(drawTrailSvgCurve, 200);
  });
});

// ==========================================================================
// REGISTRO DO SERVICE WORKER (PWA OFFLINE & INSTALAÇÃO)
// ==========================================================================

function registerServiceWorker() {
  if ("serviceWorker" in navigator) {
    navigator.serviceWorker.register("./sw.js")
      .then((reg) => {
        console.log("[VERBUM] Service Worker registrado com sucesso!", reg.scope);
        reg.addEventListener("updatefound", () => {
          const newWorker = reg.installing;
          if (newWorker) {
            newWorker.addEventListener("statechange", () => {
              if (newWorker.state === "activated") {
                console.log("[VERBUM] Novo cache disponível. Recarregue para atualizar.");
              }
            });
          }
        });
      })
      .catch((err) => {
        console.warn("[VERBUM] Falha no registro do Service Worker:", err);
      });
  }
}

// ==========================================================================
// FEEDBACK HÁPTICO (VIBRAÇÃO MOBILE)
// ==========================================================================
function triggerHaptic(pattern) {
  try {
    if (navigator.vibrate) {
      navigator.vibrate(pattern || 20);
    }
  } catch (e) {}
}

async function initDatabaseData() {
  try {
    if (typeof dbService !== "undefined") {
      await dbService.isReady;
      await loadUserProfile();
      await renderLeaderboard();
    }
  } catch (e) {
    console.warn("[VERBUM] DB Sync warning:", e);
  }
}

async function checkUrlForFriendInvite() {
  const friendData = QRCodeService.parseFriendFromUrl();
  if (friendData && typeof dbService !== "undefined") {
    try {
      await dbService.isReady;
      await dbService.addCustomFriend(friendData.name, friendData.avatar);
      game.followingUsers.add(friendData.id);
      game.saveState();
      game.playCorrectSound();
      await renderLeaderboard();
      showRichDialog(
        "🤝",
        "Novo Irmão Conectado!",
        `Você adicionou <strong>${friendData.name}</strong> (${friendData.avatar}) à sua comunhão via QR Code/Link de Amizade!`
      );
    } catch (e) {}
  }
}


// ==========================================================================
// INICIALIZAÇÃO IMEDIATA E SÍNCRONA
// ==========================================================================
document.addEventListener("DOMContentLoaded", () => {
  setupNavigationTabs();
  setupEventListeners();
  setupModals();
  setupHubGameTriggers();
  setupKeyboardShortcuts();

  renderLearningPath();
  renderTribesGrid();
  renderShop();
  renderLeaderboard();
  renderAchievements();
  renderProfileQRCode();
  renderProfileInventory();
  renderChatHistory();
  updateClanHeaderDisplay();

  game.updateUI();
  initDatabaseData();
  checkUrlForFriendInvite();
  registerServiceWorker();

  let _resizeTimer = null;
  window.addEventListener("resize", () => {
    if (_resizeTimer) clearTimeout(_resizeTimer);
    _resizeTimer = setTimeout(drawTrailSvgCurve, 200);
  });
});

function setupEventListeners() {
  if (listenersInitialized) return;
  listenersInitialized = true;

  document.getElementById("btnCheckAnswer")?.addEventListener("click", handleActionClick);
  document.getElementById("btnWordBackspace")?.addEventListener("click", backspaceWordLetter);
  document.getElementById("btnWordVerify")?.addEventListener("click", verifyWordAnswer);

  document.getElementById("btnWordHint")?.addEventListener("click", () => {
    const clan = game.getClan();
    const challenge = WORD_CHALLENGES_DATABASE[currentWordIndex];
    if (clan && clan.id === "issacar") {
      showToast(`💡 Tribo de Issacar (Dica Livre): A palavra começa com '${challenge.targetWord[0]}'`, "success");
    } else {
      if (game.xp < 15) {
        showToast("💎 Cristais de XP insuficientes para dica!", "error");
        return;
      }
      game.addXP(-15);
      showToast(`💡 Dica Divina: A palavra começa com a letra '${challenge.targetWord[0]}'`, "success");
    }
  });

  document.getElementById("btnResetTimeline")?.addEventListener("click", resetTimelineSlots);
  document.getElementById("btnVerifyTimeline")?.addEventListener("click", verifyTimelineOrder);

  document.getElementById("btnOpenStudyNotesModal")?.addEventListener("click", openStudyNotesModal);
  document.getElementById("btnCloseStudyNotes")?.addEventListener("click", () => {
    document.getElementById("studyNotesModal").style.display = "none";
  });
  document.getElementById("btnDismissStudyNotes")?.addEventListener("click", () => {
    document.getElementById("studyNotesModal").style.display = "none";
  });

  document.getElementById("btnSmartDaily")?.addEventListener("click", () => {
    let allPool = [];
    BIBLE_CURRICULUM.forEach(u => u.lessons.forEach(l => allPool.push(...l.questions)));
    const optimal = SubmodularQuestionOptimizer.selectOptimalSession(allPool, 3);
    startLesson({ id: "smart_daily", title: "Treino Diário Inteligente", icon: "⚡", questions: optimal });
  });

  document.getElementById("btnQuickRefillHearts")?.addEventListener("click", () => {
    game.refillHearts();
    game.playCorrectSound();
    showToast("Suas vidas foram restauradas para 5/5! ❤️", "success");
  });

  document.getElementById("btnPwaInstall")?.addEventListener("click", () => {
    if (game.deferredPrompt) {
      game.deferredPrompt.prompt();
    } else {
      document.getElementById("pwaHelpModal").style.display = "flex";
    }
  });
}

