// ==========================================================================
// ABA: MERCADO DO REINO
// ==========================================================================
function renderShop() {
  const packsContainer = document.getElementById("shopPacksContainer");
  if (packsContainer) {
    packsContainer.innerHTML = "";
    CARD_PACKS_STORE.forEach(pack => {
      const clan = game.getClan();
      let cost = pack.costXP;
      if (clan && clan.id === "zebulom") {
        cost = Math.round(cost * 0.85);
      }

      const card = document.createElement("div");
      card.className = "shop-card";
      card.innerHTML = `
        <div class='shop-icon'>${pack.icon}</div>
        <div class='shop-name'>${pack.name}</div>
        <div class='shop-desc'>${pack.desc}</div>
        <button class='btn-buy-pack' onclick='buyCardPack("${pack.id}", ${cost})'>
          ABRIR PACOTE (💎 ${cost} XP)
        </button>
      `;
      packsContainer.appendChild(card);
    });
  }

  const consumablesContainer = document.getElementById("shopConsumablesContainer");
  if (consumablesContainer) {
    consumablesContainer.innerHTML = "";
    CONSUMABLES_STORE.forEach(item => {
      const card = document.createElement("div");
      card.className = "consumable-card";
      card.innerHTML = `
        <div>
          <div style="font-size: 2.6rem; margin-bottom: 8px;">${item.icon}</div>
          <h4 style="font-size: 1.15rem; font-weight: 900; margin-bottom: 4px;">${item.name}</h4>
          <div style="font-size: 0.8rem; color: #60A5FA; font-weight: 800; margin-bottom: 8px;">${item.subtitle}</div>
          <p style="font-size: 0.85rem; color: var(--text-secondary); line-height: 1.45; margin-bottom: 16px;">${item.desc}</p>
        </div>
        <button class="btn-buy-pack" style="background: linear-gradient(135deg, #2563EB, #1D4ED8);" onclick="buyConsumable('${item.id}', ${item.costXP})">
          ADQUIRIR (💎 ${item.costXP} XP)
        </button>
      `;
      consumablesContainer.appendChild(card);
    });
  }
}

function buyCardPack(packId, costXP) {
  if (game.xp < costXP) {
    game.playWrongSound();
    showToast("💎 Cristais de XP insuficientes! Complete lições para ganhar mais.", "error");
    return;
  }

  game.addXP(-costXP);
  game.playCorrectSound();
  triggerConfetti();

  let pool = [...BIBLE_CARDS_DATABASE];
  if (packId === "pack_legendary") {
    const legendaryPool = pool.filter(c => c.rarity === "legendary");
    if (legendaryPool.length > 0) pool = legendaryPool;
  } else if (packId === "pack_epic") {
    const epicPool = pool.filter(c => c.rarity === "epic" || c.rarity === "legendary");
    if (epicPool.length > 0) pool = epicPool;
  } else if (packId === "pack_basic") {
    const rarePool = pool.filter(c => c.rarity === "rare" || c.rarity === "epic");
    if (rarePool.length > 0) pool = rarePool;
  }

  const randCard = pool[Math.floor(Math.random() * pool.length)];
  game.addCardToCollection(randCard.id);

  showRichDialog(
    "🔮",
    "Pacote Sagrado Aberto!",
    `Você invocou com fé a carta:<br><br><strong style="font-size: 1.25rem; color: var(--gold-primary);">${randCard.icon} ${randCard.name}</strong> (${randCard.rarity.toUpperCase()})<br><em>"${randCard.desc}"</em><br><br>Adicionado à sua Coleção do Tabernáculo!`
  );
  loadUserProfile();
}

function buyConsumable(itemId, costXP) {
  if (game.xp < costXP) {
    game.playWrongSound();
    showToast("💎 Cristais de XP insuficientes!", "error");
    return;
  }

  game.addXP(-costXP);
  game.inventory[itemId] = (game.inventory[itemId] || 0) + 1;
  game.saveState();
  game.playCorrectSound();

  const item = CONSUMABLES_STORE.find(i => i.id === itemId);
  showToast(`Item '${item ? item.name : itemId}' adquirido e guardado na mochila!`, "success");
  renderProfileInventory();
}

