function renderAchievements() {
  const container = document.getElementById("achievementsGridContainer");
  const badge = document.getElementById("achievementsCountBadge");
  if (!container) return;
  container.innerHTML = "";

  if (typeof ACHIEVEMENTS_DATA === "undefined") return;

  const unlockedCount = game.unlockedAchievements.size;
  if (badge) badge.textContent = `${unlockedCount}/${ACHIEVEMENTS_DATA.length} Desbloqueadas`;

  ACHIEVEMENTS_DATA.forEach(ach => {
    const isUnlocked = game.unlockedAchievements.has(ach.id);
    const isClaimed = game.claimedAchievements.has(ach.id);

    const card = document.createElement("div");
    card.className = `achievement-card ${isClaimed ? "claimed" : (isUnlocked ? "unlocked" : "")}`;

    let actionBtnHtml = "";
    if (isUnlocked && !isClaimed) {
      actionBtnHtml = `<button class="btn-claim-ach" onclick="claimAchievementReward('${ach.id}')">Resgatar 💎 +${ach.rewardXP} XP</button>`;
    } else if (isClaimed) {
      actionBtnHtml = `<span style="font-size: 0.75rem; color: var(--emerald); font-weight: 800;">✓ Resgatado</span>`;
    } else {
      actionBtnHtml = `<span style="font-size: 0.75rem; color: var(--text-muted);">🔒 Bloqueado</span>`;
    }

    card.innerHTML = `
      <div class="achievement-icon" style="${!isUnlocked ? "filter: grayscale(1); opacity: 0.5;" : ""}">${ach.icon}</div>
      <div style="flex: 1;">
        <strong style="font-size: 0.92rem; display: block;">${ach.title}</strong>
        <p style="font-size: 0.78rem; color: var(--text-secondary); margin: 2px 0 6px 0;">${ach.desc}</p>
        ${actionBtnHtml}
      </div>
    `;
    container.appendChild(card);
  });
}

function claimAchievementReward(achId) {
  const earned = game.claimAchievement(achId);
  if (earned) {
    game.playCorrectSound();
    triggerConfetti();
    showToast(`Conquista resgatada! +${earned} XP creditados!`, "success");
    renderAchievements();
  }
}

function handleFollowToggle(userId) {
  game.toggleFollow(userId);
  renderLeaderboard();
}

async function loadUserProfile() {
  try {
    let user = null;
    if (typeof dbService !== "undefined") user = await dbService.getCurrentUser();

    const savedClan = localStorage.getItem("verbum_user_clan") || "juda";
    const clanObj = ISRAEL_TRIBES.find(t => t.id === savedClan) || ISRAEL_TRIBES[0];
    const currentLevel = game.calculateLevel ? game.calculateLevel() : ((user && user.level) || 1);

    const nameEl = document.getElementById("profNameDisplay");
    if (nameEl) nameEl.textContent = (user && user.name) || "Felipe Junqueira";

    const avEl = document.getElementById("profAvatarDisplay");
    if (avEl) avEl.textContent = (user && user.avatar) || "⚔️";

    const titleEl = document.getElementById("profTitleDisplay");
    if (titleEl) titleEl.innerHTML = `<span>${clanObj.symbol || "🦁"}</span> <span>${clanObj.name} • Nível ${currentLevel}</span>`;

    const verseEl = document.getElementById("profVerseDisplay");
    if (verseEl) verseEl.textContent = (user && user.verse) || "Lâmpada para os meus pés é tua palavra e luz, para o meu caminho. — Salmos 119:105";
    
    const leagueTitle = document.getElementById("leagueTitleDisplay");
    if (leagueTitle) leagueTitle.textContent = `Liga da ${clanObj.name}`;

    const duelNameLabel = document.getElementById("duelPlayerNameLabel");
    if (duelNameLabel) duelNameLabel.textContent = `🛡️ Você: ${(user && user.name) || "Felipe Junqueira"}`;
  } catch (e) {}
}

async function openStudyNotesModal() {
  const container = document.getElementById("studyNotesListContainer");
  if (!container) return;
  container.innerHTML = "<p style='color: var(--text-muted);'>Carregando anotações teológicas...</p>";

  try {
    let logs = [];
    if (typeof dbService !== "undefined") {
      logs = await dbService.getUserOpenAnswerLogs("user_felipe");
    }

    if (!logs || logs.length === 0) {
      container.innerHTML = `
        <div style="text-align: center; padding: 32px 0;">
          <div style="font-size: 3rem; margin-bottom: 8px;">🕊️</div>
          <p style="color: var(--text-secondary); font-size: 0.95rem;">Nenhuma reflexão discursiva registrada ainda.<br>Complete lições na Trilha para preencher seu Caderno!</p>
        </div>
      `;
    } else {
      container.innerHTML = "";
      logs.reverse().forEach(log => {
        const item = document.createElement("div");
        item.className = "study-note-card";
        const evalData = log.evaluation || {};
        const qKey = log.questionKey || log.questionId || "Reflexão Teológica";
        const score = evalData.score !== undefined ? evalData.score : (log.score || 0);
        const maxScore = evalData.maxScore || log.maxScore || 10;
        const feedback = evalData.feedbackText || log.feedbackText || "Sem feedback disponível.";

        const safeStudentAnswer = (log.studentAnswer || "").replace(/</g, "&lt;").replace(/>/g, "&gt;"); // XSS Sanitization
        
        item.innerHTML = `
          <div class="study-note-header">
            <span>${qKey.toUpperCase()}</span>
            <span style="color: var(--gold-light);">Nota: ${score}/${maxScore}</span>
          </div>
          <p style="font-size: 0.92rem; color: var(--text-primary); margin-bottom: 8px; font-style: italic;">"${safeStudentAnswer}"</p>
          <div style="font-size: 0.85rem; color: var(--text-secondary); background: rgba(14,20,36,0.5); padding: 8px 12px; border-radius: var(--radius-md); border-left: 3px solid var(--gold-primary);">
            <strong>Feedback do Tutor IA:</strong> ${feedback}
          </div>
        `;
        container.appendChild(item);
      });
    }
  } catch(e) {
    container.innerHTML = "<p style='color: var(--crimson);'>Erro ao carregar anotações.</p>";
  }

  document.getElementById("studyNotesModal").style.display = "flex";
}

