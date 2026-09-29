// ==========================================================================
// ABA: PERFIL, QR CODE & MOCHILA DE INVENTÁRIO
// ==========================================================================
function renderProfileQRCode() {
  const container = document.getElementById("profileQrContainer");
  if (!container) return;

  const currentUser = {
    id: "user_felipe",
    name: document.getElementById("profNameDisplay")?.textContent || "Felipe Junqueira",
    avatar: "⚔️"
  };

  const inviteLink = QRCodeService.getFriendInviteLink(currentUser);
  container.innerHTML = QRCodeService.generateSVG(inviteLink, 180);

  document.getElementById("btnCopyInviteLink")?.addEventListener("click", () => {
    navigator.clipboard.writeText(inviteLink);
    showToast("Link de amizade copiado para a área de transferência! 📋", "success");
  });
}

function renderProfileInventory() {
  const container = document.getElementById("profileInventoryContainer");
  if (!container) return;
  container.innerHTML = "";

  if (typeof CONSUMABLES_STORE === "undefined") return;

  CONSUMABLES_STORE.forEach(item => {
    const count = game.inventory[item.id] || 0;
    const card = document.createElement("div");
    card.className = "inventory-item-card";
    card.innerHTML = `
      <div class="inventory-item-icon">${item.icon}</div>
      <div class="inventory-item-name">${item.name}</div>
      <div class="inventory-item-count">Possui: ${count}</div>
      <button class="btn-use-item" ${count <= 0 ? "disabled" : ""} onclick="handleUseInventoryItem('${item.id}')">
        ${count > 0 ? "USAR AGORA" : "ESGOTADO"}
      </button>
    `;
    container.appendChild(card);
  });
}

function handleUseInventoryItem(itemId) {
  const success = game.useConsumable(itemId);
  if (success) {
    game.playCorrectSound();
    const item = CONSUMABLES_STORE.find(i => i.id === itemId);
    showToast(`Você utilizou '${item ? item.name : itemId}' com sucesso! ✨`, "success");
    renderProfileInventory();
  }
}


