// ==========================================================================
// JOGO 4: LINHA DO TEMPO SAGRADA
// ==========================================================================
function startTimelineGameSession() {
  currentTimelineStageIdx = 0;
  document.getElementById("timelineGameModal").style.display = "flex";
  renderTimelineStage();
}

function renderTimelineStage() {
  const stage = TIMELINE_STAGES_DATABASE[currentTimelineStageIdx];
  currentTimelineSelectedSlots = [null, null, null, null];
  currentTimelinePlacedEvents = [];

  document.getElementById("timelineStageEra").textContent = stage.era.toUpperCase();
  document.getElementById("timelineStageTitle").textContent = stage.title;
  document.getElementById("timelineStageDesc").textContent = stage.desc;

  const slotsContainer = document.getElementById("timelineSlotsContainer");
  slotsContainer.innerHTML = "";
  for (let i = 0; i < 4; i++) {
    const slotEl = document.createElement("div");
    slotEl.className = "timeline-slot-row";
    slotEl.id = `tslot_${i}`;
    slotEl.title = "Clique para remover este evento se estiver preenchido";
    slotEl.innerHTML = `
      <div class="timeline-order-badge">${i + 1}º</div>
      <div style="flex: 1; color: var(--text-muted); font-size: 0.9rem;" id="tslot_text_${i}">Toque em um evento abaixo para posicionar aqui...</div>
    `;
    slotEl.onclick = () => unplaceTimelineEvent(i);
    slotsContainer.appendChild(slotEl);
  }

  const poolContainer = document.getElementById("timelinePoolContainer");
  poolContainer.innerHTML = "";

  const shuffledEvents = [...stage.events].sort(() => Math.random() - 0.5);
  shuffledEvents.forEach((ev) => {
    const evCard = document.createElement("div");
    evCard.className = "timeline-event-card";
    evCard.id = `tev_card_${ev.id}`;
    evCard.innerHTML = `
      <div style="font-size: 1.8rem; margin-bottom: 4px;">${ev.icon}</div>
      <strong style="font-size: 0.95rem; display: block; margin-bottom: 4px;">${ev.title}</strong>
      <div style="font-size: 0.78rem; color: var(--gold-primary); font-weight: 800;">${ev.ref}</div>
      <p style="font-size: 0.8rem; color: var(--text-secondary); margin-top: 4px;">${ev.desc}</p>
    `;
    evCard.onclick = () => placeTimelineEvent(ev, evCard);
    poolContainer.appendChild(evCard);
  });
}

function placeTimelineEvent(ev, cardEl) {
  const emptyIndex = currentTimelineSelectedSlots.findIndex(s => s === null);
  if (emptyIndex === -1) {
    showToast("Todos os 4 espaços já foram preenchidos! Clique em um slot para retirá-lo se desejar.", "error");
    return;
  }

  currentTimelineSelectedSlots[emptyIndex] = ev;
  cardEl.classList.add("used");

  const slotRow = document.getElementById(`tslot_${emptyIndex}`);
  if (slotRow) {
    slotRow.classList.add("filled");
    slotRow.innerHTML = `
      <div class="timeline-order-badge">${emptyIndex + 1}º</div>
      <div style="font-size: 1.5rem;">${ev.icon}</div>
      <div style="flex: 1;">
        <strong style="font-size: 0.95rem; color: var(--text-primary);">${ev.title}</strong>
        <div style="font-size: 0.78rem; color: var(--gold-primary);">${ev.ref}</div>
      </div>
      <span style="font-size: 0.8rem; color: var(--text-muted); cursor: pointer;">✕</span>
    `;
  }
  game.playChord([523.25], "sine", 0.1);
  triggerHaptic(15);
}

function unplaceTimelineEvent(slotIndex) {
  const ev = currentTimelineSelectedSlots[slotIndex];
  if (!ev) return;

  currentTimelineSelectedSlots[slotIndex] = null;
  const cardEl = document.getElementById(`tev_card_${ev.id}`);
  if (cardEl) {
    cardEl.classList.remove("used");
  }

  const slotRow = document.getElementById(`tslot_${slotIndex}`);
  if (slotRow) {
    slotRow.classList.remove("filled");
    slotRow.innerHTML = `
      <div class="timeline-order-badge">${slotIndex + 1}º</div>
      <div style="flex: 1; color: var(--text-muted); font-size: 0.9rem;">Toque em um evento abaixo para posicionar aqui...</div>
    `;
  }
  game.playChord([392.00], "sine", 0.1);
}

function resetTimelineSlots() {
  for (let i = 0; i < 4; i++) {
    unplaceTimelineEvent(i);
  }
}

function verifyTimelineOrder() {
  if (currentTimelineSelectedSlots.includes(null)) {
    showToast("Preencha todos os 4 acontecimentos antes de confirmar!", "error");
    return;
  }

  let isCorrect = true;
  for (let i = 0; i < 4; i++) {
    if (currentTimelineSelectedSlots[i].order !== i + 1) {
      isCorrect = false;
      break;
    }
  }

  const stage = TIMELINE_STAGES_DATABASE[currentTimelineStageIdx];

  if (isCorrect) {
    game.playCorrectSound();
    game.addXP(stage.xp);
    game.recordTimelineSolved();
    triggerHaptic(20);
    triggerConfetti();
    renderAchievements();

    const isLast = currentTimelineStageIdx === TIMELINE_STAGES_DATABASE.length - 1;
    if (isLast) {
      game.addXP(60);
      showRichDialog(
        "🏆",
        "Grande Mestre da Cronologia!",
        `Glória a Deus! Você ordenou perfeitamente todos os períodos e conquistou <strong>+60 XP de Bônus</strong>!<br><br>Eras concluídas:<br>1. Princípios e Patriarcas<br>2. O Êxodo e os Juízes<br>3. A Monarquia Unida`,
        () => {
          currentTimelineStageIdx = 0;
          document.getElementById("timelineGameModal").style.display = "none";
        }
      );
    } else {
      showRichDialog(
        "✨",
        "Era Bíblica Conquistada!",
        `Excelente! Você organizou a sequência de <strong>${stage.title}</strong> e ganhou <strong>+${stage.xp} XP</strong>!`,
        () => {
          currentTimelineStageIdx++;
          renderTimelineStage();
        }
      );
    }
  } else {
    game.playWrongSound();
    showToast("A ordem cronológica não está correta! Lembre-se do curso dos acontecimentos bíblicos.", "error");
  }
}
