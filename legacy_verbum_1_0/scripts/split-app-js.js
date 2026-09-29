#!/usr/bin/env node
/**
 * split-app-js.js
 * Splits js/src/legacy/app.js into focused sub-modules:
 *
 *  router.js        – navigation, modals ESC, keyboard shortcuts, visibilitychange, toast
 *  hubTriggers.js   – 5 game launchers + online lobby helpers
 *  studyFlow.js     – lesson state machine: startLesson, renderQ, checkAnswer, advanceQuestion
 *                     + word game, timeline game, clue/order helpers
 *  gameEngines.js   – TCG duel, clan-war, bible-chat, shop, tribes, leaderboard, profile,
 *                     achievements, notes, word game, timeline game UI
 *  app.js           – orchestrator: global state, DOMContentLoaded, imports
 *
 * Split boundaries (line numbers, 1-indexed):
 *   GLOBAL STATE / INIT       : 1   – 76   → stays in app.js
 *   registerServiceWorker     : 78  – 96
 *   triggerHaptic + db init   : 100 – 141
 *   keyboard + modals (router): 142 – 262  → router.js
 *   navigation setup           : 263 – 311  → router.js
 *   setupHubGameTriggers       : 312 – 391  → hubTriggers.js
 *   renderLearningPath+SVG     : 392 – 524  → studyFlow.js
 *   startLesson→advanceQuestion: 524 – 838  → studyFlow.js
 *   TCG Duel                   : 839 – 1085 → gameEngines.js
 *   Clan War                   : 1086–1219  → gameEngines.js
 *   Bible Chat                 : 1220–1290  → gameEngines.js
 *   Profile QR + Inventory     : 1291–1345  → gameEngines.js
 *   Word Game                  : 1346–1478  → gameEngines.js
 *   Timeline Game              : 1479–1638  → gameEngines.js
 *   Tribes + Shop              : 1639–1777  → gameEngines.js
 *   Leaderboard + Achievements : 1778–1963  → gameEngines.js
 *   setupEventListeners        : 1964–2019  → stays in app.js (orchestrator)
 *   setupModals                : 2020–2198  → router.js (modal handlers)
 *   triggerConfetti            : 2199–end   → router.js (utility)
 */

const fs = require('fs');
const path = require('path');

const SRC = path.join(__dirname, '..', 'js', 'src', 'legacy', 'app.js');
const DIR = path.dirname(SRC);
const raw = fs.readFileSync(SRC, 'utf8');
const lines = raw.split('\n');

function extract(ranges) {
  return ranges.map(([s, e]) => lines.slice(s - 1, e).join('\n')).join('\n');
}

// ─── router.js ────────────────────────────────────────────────────────────────
const routerContent = `/**
 * VERBUM — Router & UI Utilities
 * Navigation tabs, modal management, keyboard shortcuts, toast notifications.
 */
${extract([
  [142, 262],   // keyboard shortcuts, visibilitychange, toast, showRichDialog
  [263, 311],   // setupNavigationTabs, updateClanHeaderDisplay
  [2020, 2198], // setupModals (profile, friends, PWA, backup, avatars)
  [2199, lines.length], // triggerConfetti + updateAvatarSelection
])}
`;

// ─── hubTriggers.js ────────────────────────────────────────────────────────────
const hubContent = `/**
 * VERBUM — Hub Game Triggers
 * Entry points for the 5 mini-games from the games hub.
 */
${extract([
  [312, 391],  // setupHubGameTriggers
])}
`;

// ─── studyFlow.js ──────────────────────────────────────────────────────────────
const studyContent = `/**
 * VERBUM — Study Flow Controller
 * Learning path rendering, lesson state machine, question types, AI evaluation.
 */
${extract([
  [392, 838],  // renderLearningPath, drawTrailSvgCurve, startLesson → advanceQuestion
])}
`;

// ─── gameEngines.js ────────────────────────────────────────────────────────────
const gamesContent = `/**
 * VERBUM — Game Engines & Social UI
 * TCG Duel, Clan War, Bible Chat, Word Game, Timeline, Shop, Tribes, Profile, Leaderboard.
 */
${extract([
  [839, 1963],  // all game engines + social features
])}
`;

// ─── app.js orchestrator ──────────────────────────────────────────────────────
const appContent = `/**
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

${extract([[1, 77]])}

${extract([[78, 141]])}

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

${extract([[1964, 2019]])}
`;

// Write files
const files = {
  'router.js': routerContent,
  'hubTriggers.js': hubContent,
  'studyFlow.js': studyContent,
  'gameEngines.js': gamesContent,
  'app.js': appContent,
};

Object.entries(files).forEach(([name, content]) => {
  const outPath = path.join(DIR, name);
  fs.writeFileSync(outPath, content, 'utf8');
  const count = content.split('\n').length;
  const status = count > 600 ? '⚠️ OVER' : '✅';
  console.log(`  ${status} ${name}: ${count} lines`);
});

console.log('\nDone! app.js split complete.');
