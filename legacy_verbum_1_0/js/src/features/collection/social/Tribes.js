// ==========================================================================
// ABA: AS 12 TRIBOS DE ISRAEL (PASSIVAS DE CLÃ)
// ==========================================================================
function renderTribesGrid() {
  const container = document.getElementById("tribesGridContainer");
  if (!container) return;
  container.innerHTML = "";

  const savedClan = localStorage.getItem("verbum_user_clan") || "juda";

  ISRAEL_TRIBES.forEach(tribe => {
    const isSelected = tribe.id === savedClan;
    const card = document.createElement("div");
    card.className = "tribe-card " + (isSelected ? "active-clan" : "");
    card.innerHTML = `
      <div class='tribe-symbol'>${tribe.symbol}</div>
      <div class='tribe-name'>${tribe.name}${isSelected ? " 👑 (Seu Clã)" : ""}</div>
      <div class='tribe-title'>${tribe.title}</div>
      <div style='background: rgba(245, 158, 11, 0.12); border: 1px solid var(--border-gold); padding: 8px 12px; border-radius: var(--radius-md); margin-bottom: 12px;'>
        <strong style='font-size: 0.8rem; color: var(--gold-primary); display: block;'>✨ Habilidade Passiva: ${tribe.perkName}</strong>
        <span style='font-size: 0.78rem; color: var(--text-primary);'>${tribe.perkDesc}</span>
      </div>
      <div class='tribe-desc'>${tribe.desc}</div>
    `;
    card.onclick = () => selectUserClan(tribe);
    container.appendChild(card);
  });
}

function selectUserClan(tribe) {
  localStorage.setItem("verbum_user_clan", tribe.id);
  game.playCorrectSound();
  showToast(`Você agora pertence à ${tribe.name}! Habilidade Ativa: ${tribe.perkName}`, "success");
  renderTribesGrid();
  loadUserProfile();
  updateClanHeaderDisplay();
}
