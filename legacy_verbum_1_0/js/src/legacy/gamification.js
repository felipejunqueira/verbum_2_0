/**
 * VERBUM — Sistema de Gamificação, Conquistas e Economia Sagrada
 * Gerencia Ofensiva (Streak), Cristais de Experiência (XP), Sistema de Vidas/Corações (com Modo Administrador),
 * Cálculo Dinâmico de Nível, Passivas Ativas das 12 Tribos, Conquistas Desbloqueáveis,
 * Inventário de Consumíveis, Backup Unificado (Export/Import) e Áudio Cross-Platform (iOS/Android/Web).
 */

import { AudioSystem } from '../core/systems/AudioSystem.js';

class GamificationManager {
  constructor() {
    this.storageKey = "biblingo_user_progress_v3";
    this.audio = new AudioSystem();
    this.deferredPrompt = null;
    this.loadState();
    this.initTheme();
    this.initPwaInstall();
    this.setupAudioUnlock();
    this.checkAserHeartRegen();
  }

  setupAudioUnlock() {
    if (this._audioUnlockRegistered) return;
    this._audioUnlockRegistered = true;
    if (typeof document !== "undefined" && typeof document.addEventListener === "function") {
      const unlock = () => {
        this.audio.initAudio();
      };
      document.addEventListener("click", unlock, { once: true });
      document.addEventListener("touchstart", unlock, { once: true });
    }
  }

  loadState() {
    const saved = localStorage.getItem(this.storageKey);
    if (saved) {
      try {
        const data = JSON.parse(saved);
        this.streak = typeof data.streak === "number" ? data.streak : 1;
        this.lastActiveDate = data.lastActiveDate || this.getTodayDateString();
        this.xp = typeof data.xp === "number" ? Math.max(0, data.xp) : 380;
        this.isAdmin = data.isAdmin !== undefined ? Boolean(data.isAdmin) : true;
        this.hearts = typeof data.hearts === "number" ? data.hearts : 5;
        this.completedLessons = new Set(Array.isArray(data.completedLessons) ? data.completedLessons : []);
        this.followingUsers = new Set(Array.isArray(data.followingUsers) ? data.followingUsers : ["usr_1", "usr_2", "usr_6"]);
        this.ownedCards = new Set(Array.isArray(data.ownedCards) ? data.ownedCards : ["card_davi", "card_sansao", "card_moises", "card_elias", "card_arca", "card_gideao", "card_ester", "card_jerico", "card_daniel"]);
        this.totalQuestionsAnswered = typeof data.totalQuestionsAnswered === "number" ? data.totalQuestionsAnswered : 0;
        this.correctQuestionsAnswered = typeof data.correctQuestionsAnswered === "number" ? data.correctQuestionsAnswered : 0;
        this.unlockedAchievements = new Set(Array.isArray(data.unlockedAchievements) ? data.unlockedAchievements : ["ach_1"]);
        this.claimedAchievements = new Set(Array.isArray(data.claimedAchievements) ? data.claimedAchievements : []);
        this.inventory = data.inventory || { item_streak_freeze: 1, item_double_xp: 0, item_instant_refill: 0 };
        this.activeBuffs = data.activeBuffs || { double_xp_charges: 0, free_error_available: true };
        this.stats = data.stats || { tcg_wins: 0, words_solved: 0, timeline_stages_done: 0, perfect_ai_score: 0 };
        return;
      } catch (e) {
        console.warn("[Gamification] Erro ao carregar estado salvo, restaurando padrão:", e);
      }
    }

    // Estado Padrão Inicial
    this.streak = 1;
    this.lastActiveDate = this.getTodayDateString();
    this.xp = 380;
    this.isAdmin = true;
    this.hearts = 5;
    this.completedLessons = new Set([]);
    this.followingUsers = new Set(["usr_1", "usr_2", "usr_6"]);
    this.ownedCards = new Set(["card_davi", "card_sansao", "card_moises", "card_elias", "card_arca", "card_gideao", "card_ester", "card_jerico", "card_daniel"]);
    this.totalQuestionsAnswered = 0;
    this.correctQuestionsAnswered = 0;
    this.unlockedAchievements = new Set(["ach_1"]);
    this.claimedAchievements = new Set([]);
    this.inventory = { item_streak_freeze: 1, item_double_xp: 0, item_instant_refill: 0 };
    this.activeBuffs = { double_xp_charges: 0, free_error_available: true };
    this.stats = { tcg_wins: 0, words_solved: 0, timeline_stages_done: 0, perfect_ai_score: 0 };
  }

  saveState() {
    const data = {
      streak: this.streak,
      lastActiveDate: this.lastActiveDate,
      xp: this.xp,
      isAdmin: this.isAdmin,
      hearts: this.hearts,
      completedLessons: Array.from(this.completedLessons),
      followingUsers: Array.from(this.followingUsers),
      ownedCards: Array.from(this.ownedCards),
      totalQuestionsAnswered: this.totalQuestionsAnswered,
      correctQuestionsAnswered: this.correctQuestionsAnswered,
      unlockedAchievements: Array.from(this.unlockedAchievements),
      claimedAchievements: Array.from(this.claimedAchievements),
      inventory: this.inventory,
      activeBuffs: this.activeBuffs,
      stats: this.stats
    };
    try {
      localStorage.setItem(this.storageKey, JSON.stringify(data));
    } catch (e) {
      console.warn("[Gamification] Quota Excedida no localStorage! Limpando histórico local e tentando novamente...");
      // Estratégia de fallback simples
      try {
          localStorage.removeItem("verbum_user_progress_v4");
          localStorage.setItem(this.storageKey, JSON.stringify(data));
      } catch(innerE) {
          console.error("Falha crítica ao salvar estado.", innerE);
      }
    }
  }

  calculateLevel() {
    return Math.max(1, Math.floor(Math.sqrt(this.xp / 50)) + 1);
  }

  getClan() {
    const clanId = localStorage.getItem("verbum_user_clan") || "juda";
    return (typeof ISRAEL_TRIBES !== "undefined" ? ISRAEL_TRIBES.find(t => t.id === clanId) : null) || { id: "juda", name: "Tribo de Judá" };
  }

  getTodayDateString() {
    const d = new Date();
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`;
  }

  initTheme() {
    const savedTheme = localStorage.getItem("biblingo_theme") || "dark";
    if (typeof document !== "undefined" && document.documentElement) {
      document.documentElement.setAttribute("data-theme", savedTheme);
    }
  }

  toggleTheme() {
    const current = (typeof document !== "undefined" && document.documentElement ? document.documentElement.getAttribute("data-theme") : "dark") || "dark";
    const next = current === "dark" ? "light" : "dark";
    if (typeof document !== "undefined" && document.documentElement) {
      document.documentElement.setAttribute("data-theme", next);
    }
    localStorage.setItem("biblingo_theme", next);
    this.audio.playChord([523.25, 659.25], "sine", 0.15);
  }

  initPwaInstall() {
    if (typeof window !== "undefined") {
      window.addEventListener("beforeinstallprompt", (e) => {
        e.preventDefault();
        this.deferredPrompt = e;
        const btn = document.getElementById("btnPwaInstall");
        if (btn) btn.style.display = "inline-flex";
      });
    }
  }

  setAdminMode(enabled) {
    this.isAdmin = Boolean(enabled);
    this.saveState();
    this.updateUI();
  }

  refillHearts() {
    this.hearts = 5;
    this.saveState();
    this.updateUI();
  }

  addXP(baseAmount) {
    let multiplier = 1.0;
    const clan = this.getClan();

    // Bônus de Clã Levi: +25% de XP
    if (clan && clan.id === "levi") {
      multiplier += 0.25;
    }

    // Buff de Bênção Dupla de XP
    if (this.activeBuffs.double_xp_charges > 0 && baseAmount > 0) {
      multiplier *= 2.0;
      this.activeBuffs.double_xp_charges--;
    }

    const earned = Math.round(baseAmount * multiplier);
    this.xp = Math.max(0, this.xp + earned);
    this.checkAchievements();
    this.saveState();
    this.updateUI();
    return earned;
  }

  loseHeart() {
    if (this.isAdmin) return false;

    // Bônus de Clã Benjamim: 1 erro livre por dia
    const clan = this.getClan();
    if (clan && clan.id === "benjamim" && this.activeBuffs.free_error_available) {
      this.activeBuffs.free_error_available = false;
      this.saveState();
      return "shielded_by_clan";
    }

    this.hearts = Math.max(0, this.hearts - 1);
    this.saveState();
    this.updateUI();
    return true;
  }

  recordAnswer(isCorrect) {
    this.totalQuestionsAnswered++;
    if (isCorrect) {
      this.correctQuestionsAnswered++;
    }
    this.saveState();
    this.updateUI();
  }

  getAccuracyPercentage() {
    if (this.totalQuestionsAnswered === 0) return 100;
    return Math.round((this.correctQuestionsAnswered / this.totalQuestionsAnswered) * 100);
  }

  markLessonComplete(lessonId) {
    this.completedLessons.add(lessonId);

    // Perk Rúben: +50 XP no primeiro estudo do dia
    const today = this.getTodayDateString();
    const clan = this.getClan();
    if (clan && clan.id === "ruben" && this.lastActiveDate !== today) {
      this.xp += 50;
    }

    this.updateStreak();
    this.addXP(50);
    this.checkAchievements();
    this.saveState();
    this.updateUI();
  }

  updateStreak() {
    const today = this.getTodayDateString();
    if (this.lastActiveDate === today) return;

    const yesterday = new Date();
    yesterday.setDate(yesterday.getDate() - 1);
    const yesterdayStr = `${yesterday.getFullYear()}-${String(yesterday.getMonth() + 1).padStart(2, "0")}-${String(yesterday.getDate()).padStart(2, "0")}`;

    if (this.lastActiveDate === yesterdayStr) {
      this.streak++;
    } else {
      if ((this.inventory.item_streak_freeze || 0) > 0) {
        this.inventory.item_streak_freeze--;
      } else {
        this.streak = 1;
      }
    }

    this.lastActiveDate = today;
    this.activeBuffs.free_error_available = true;

    // Perk Efraim: +10 XP bônus ao manter ofensiva diária
    const clan = this.getClan();
    if (clan && clan.id === "efraim" && this.streak > 1) {
      this.xp += 10;
    }

    this.saveState();
    this.updateUI();
  }

  recordTcgWin() {
    this.stats.tcg_wins = (this.stats.tcg_wins || 0) + 1;
    this.checkAchievements();
    this.saveState();
  }

  recordWordSolved() {
    this.stats.words_solved = (this.stats.words_solved || 0) + 1;
    this.checkAchievements();
    this.saveState();
  }

  recordTimelineSolved() {
    this.stats.timeline_stages_done = (this.stats.timeline_stages_done || 0) + 1;
    this.checkAchievements();
    this.saveState();
  }

  recordPerfectAi() {
    this.stats.perfect_ai_score = (this.stats.perfect_ai_score || 0) + 1;
    this.checkAchievements();
    this.saveState();
  }

  checkAchievements() {
    if (typeof ACHIEVEMENTS_DATA === "undefined") return [];
    const newlyUnlocked = [];

    ACHIEVEMENTS_DATA.forEach(ach => {
      if (this.unlockedAchievements.has(ach.id)) return;

      let isConditionMet = false;
      if (ach.progressKey === "streak" && this.streak >= ach.requiredCount) isConditionMet = true;
      if (ach.progressKey === "unit_1_done" && this.completedLessons.has("les_1_1") && this.completedLessons.has("les_1_2")) isConditionMet = true;
      if (ach.progressKey === "unit_2_done" && this.completedLessons.has("les_2_1") && this.completedLessons.has("les_2_2")) isConditionMet = true;
      if (ach.progressKey === "unit_3_done" && this.completedLessons.has("les_3_1") && this.completedLessons.has("les_3_2")) isConditionMet = true;
      if (ach.progressKey === "perfect_ai_score" && (this.stats.perfect_ai_score || 0) >= ach.requiredCount) isConditionMet = true;
      if (ach.progressKey === "tcg_wins" && (this.stats.tcg_wins || 0) >= ach.requiredCount) isConditionMet = true;
      if (ach.progressKey === "words_solved" && (this.stats.words_solved || 0) >= ach.requiredCount) isConditionMet = true;
      if (ach.progressKey === "cards_collected" && this.ownedCards.size >= ach.requiredCount) isConditionMet = true;
      if (ach.progressKey === "timeline_solved" && (this.stats.timeline_stages_done || 0) >= ach.requiredCount) isConditionMet = true;

      if (isConditionMet) {
        this.unlockedAchievements.add(ach.id);
        newlyUnlocked.push(ach);
      }
    });

    if (newlyUnlocked.length > 0) {
      this.saveState();
    }
    return newlyUnlocked;
  }

  claimAchievement(achId) {
    if (!this.unlockedAchievements.has(achId) || this.claimedAchievements.has(achId)) return false;
    const ach = (typeof ACHIEVEMENTS_DATA !== "undefined" ? ACHIEVEMENTS_DATA.find(a => a.id === achId) : null);
    if (ach) {
      this.claimedAchievements.add(achId);
      this.addXP(ach.rewardXP);
      this.saveState();
      this.updateUI();
      return ach.rewardXP;
    }
    return false;
  }

  useConsumable(itemId) {
    if ((this.inventory[itemId] || 0) <= 0) return false;
    this.inventory[itemId]--;

    if (itemId === "item_instant_refill") {
      this.refillHearts();
    } else if (itemId === "item_double_xp") {
      this.activeBuffs.double_xp_charges = (this.activeBuffs.double_xp_charges || 0) + 3;
    }

    this.saveState();
    this.updateUI();
    return true;
  }

  toggleFollow(userId) {
    if (this.followingUsers.has(userId)) {
      this.followingUsers.delete(userId);
    } else {
      this.followingUsers.add(userId);
      this.audio.playCorrectSound();
    }
    this.saveState();
  }

  addCardToCollection(cardId) {
    this.ownedCards.add(cardId);
    this.checkAchievements();
    this.saveState();
    this.updateUI();
  }

  exportFullBackup() {
    const backupObj = {
      app: "VERBUM",
      version: "4.0",
      timestamp: new Date().toISOString(),
      gamification: {
        streak: this.streak,
        lastActiveDate: this.lastActiveDate,
        xp: this.xp,
        isAdmin: this.isAdmin,
        hearts: this.hearts,
        completedLessons: Array.from(this.completedLessons),
        followingUsers: Array.from(this.followingUsers),
        ownedCards: Array.from(this.ownedCards),
        totalQuestionsAnswered: this.totalQuestionsAnswered,
        correctQuestionsAnswered: this.correctQuestionsAnswered,
        unlockedAchievements: Array.from(this.unlockedAchievements),
        claimedAchievements: Array.from(this.claimedAchievements),
        inventory: this.inventory,
        activeBuffs: this.activeBuffs,
        stats: this.stats
      },
      userClan: localStorage.getItem("verbum_user_clan") || "juda",
      theme: localStorage.getItem("biblingo_theme") || "dark"
    };
    return JSON.stringify(backupObj, null, 2);
  }

  importFullBackup(jsonString) {
    try {
      const data = JSON.parse(jsonString);
      if (!data || data.app !== "VERBUM" || !data.gamification) {
        throw new Error("Arquivo de backup inválido.");
      }
      const g = data.gamification;
      this.streak = g.streak || 1;
      this.lastActiveDate = g.lastActiveDate || this.getTodayDateString();
      this.xp = typeof g.xp === "number" ? g.xp : 380;
      this.isAdmin = Boolean(g.isAdmin);
      this.hearts = typeof g.hearts === "number" ? g.hearts : 5;
      this.completedLessons = new Set(g.completedLessons || []);
      this.followingUsers = new Set(g.followingUsers || []);
      this.ownedCards = new Set(g.ownedCards || []);
      this.totalQuestionsAnswered = g.totalQuestionsAnswered || 0;
      this.correctQuestionsAnswered = g.correctQuestionsAnswered || 0;
      this.unlockedAchievements = new Set(g.unlockedAchievements || ["ach_1"]);
      this.claimedAchievements = new Set(g.claimedAchievements || []);
      this.inventory = g.inventory || { item_streak_freeze: 1, item_double_xp: 0, item_instant_refill: 0 };
      this.activeBuffs = g.activeBuffs || { double_xp_charges: 0, free_error_available: true };
      this.stats = g.stats || { tcg_wins: 0, words_solved: 0, timeline_stages_done: 0, perfect_ai_score: 0 };

      if (data.userClan) localStorage.setItem("verbum_user_clan", data.userClan);
      if (data.theme) {
        localStorage.setItem("biblingo_theme", data.theme);
        if (typeof document !== "undefined" && document.documentElement) {
          document.documentElement.setAttribute("data-theme", data.theme);
        }
      }

      this.saveState();
      this.updateUI();
      return true;
    } catch (e) {
      console.error("[Gamification] Falha na importação de backup:", e);
      return false;
    }
  }

  resetAllProgress() {
    localStorage.removeItem(this.storageKey);
    localStorage.removeItem("verbum_user_clan");
    localStorage.removeItem("biblingo_user_progress_v2");
    this.loadState();
    this.updateUI();
  }

  checkAserHeartRegen() {
    try {
      const clan = this.getClan();
      if (!clan || clan.id !== "aser") return;
      const lastRegenStr = localStorage.getItem("verbum_aser_last_regen");
      const now = Date.now();
      const twoHoursMs = 2 * 60 * 60 * 1000;
      if (lastRegenStr) {
        const elapsed = now - parseInt(lastRegenStr, 10);
        const heartsToRegen = Math.min(Math.floor(elapsed / twoHoursMs), 5 - this.hearts);
        if (heartsToRegen > 0) {
          this.hearts = Math.min(5, this.hearts + heartsToRegen);
          this.saveState();
          this.updateUI();
        }
      }
      localStorage.setItem("verbum_aser_last_regen", String(now));
    } catch (e) {}
  }

  updateUI() {
    if (typeof document === "undefined") return;
    const sEl = document.getElementById("streakVal");
    const xEl = document.getElementById("xpVal");
    const hEl = document.getElementById("heartsVal");
    const qhEl = document.getElementById("quizHeartsVal");
    const pStreak = document.getElementById("profStreakVal");
    const pXp = document.getElementById("profXpVal");
    const pAcc = document.getElementById("profAccuracyVal");
    const pCards = document.getElementById("profCardsCount");

    const heartsDisplay = this.isAdmin ? "∞" : this.hearts;

    if (sEl) sEl.textContent = this.streak;
    if (xEl) xEl.textContent = this.xp;
    if (hEl) {
      hEl.textContent = heartsDisplay;
      hEl.title = this.isAdmin ? "Modo Administrador: Vidas Infinitas" : `Vidas: ${this.hearts}/5`;
    }
    if (qhEl) {
      qhEl.textContent = heartsDisplay;
    }
    if (pStreak) pStreak.textContent = this.streak + (this.streak === 1 ? " Dia" : " Dias");
    if (pXp) pXp.textContent = this.xp + " XP";
    if (pAcc) pAcc.textContent = this.getAccuracyPercentage() + "%";
    if (pCards) pCards.textContent = this.ownedCards.size + " Cartas";

    // Atualiza nível dinâmico se elemento do perfil estiver presente
    const titleEl = document.getElementById("profTitleDisplay");
    if (titleEl) {
      const clan = this.getClan();
      const currentLevel = this.calculateLevel();
      titleEl.innerHTML = `<span>${clan.symbol || "🦁"}</span> <span>${clan.name} • Nível ${currentLevel}</span>`;
    }
  }
}

const game = new GamificationManager();
if (typeof window !== 'undefined') window.game = game;
