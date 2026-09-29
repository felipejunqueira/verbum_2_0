// ==========================================================================
// JOGO 5: GUERRA DAS TRIBOS (6 VS 6 BÍBLICO)
// ==========================================================================
function startClanWarSession(isOnline = false, opponentClanId = "benjamim") {
  const clan = game.getClan();
  clanWarEngine.startNewWar(clan ? clan.id : "juda", opponentClanId, isOnline);

  document.getElementById("clanWarTitle").textContent = isOnline 
    ? "🛡️ GUERRA DAS TRIBOS 6v6 (ONLINE)" 
    : "🛡️ GUERRA DAS TRIBOS (6 VS 6 BÍBLICO)";

  document.getElementById("clanWarModal").style.display = "flex";
  renderClanWarBattlefield();
}

function renderClanWarBattlefield() {
  const pData = CLAN_WAR_UNITS_DATABASE[clanWarEngine.playerClanId] || CLAN_WAR_UNITS_DATABASE.juda;
  const oData = CLAN_WAR_UNITS_DATABASE[clanWarEngine.opponentClanId] || CLAN_WAR_UNITS_DATABASE.benjamim;

  const pHp = clanWarEngine.getTotalSquadHP(clanWarEngine.playerSquad);
  const pMaxHp = clanWarEngine.getMaxSquadHP(clanWarEngine.playerSquad);

  const oHp = clanWarEngine.getTotalSquadHP(clanWarEngine.opponentSquad);
  const oMaxHp = clanWarEngine.getMaxSquadHP(clanWarEngine.opponentSquad);

  document.getElementById("playerSquadNameLabel").textContent = `${pData.symbol} ${pData.squadName} (${pData.clanName})`;
  document.getElementById("playerSquadHpVal").textContent = `HP: ${pHp}/${pMaxHp}`;

  document.getElementById("oppSquadNameLabel").textContent = `${oData.symbol} ${oData.squadName} (${oData.clanName})`;
  document.getElementById("oppSquadHpVal").textContent = `HP: ${oHp}/${oMaxHp}`;

  // Renderiza 6 Unidades do Jogador
  const pRow = document.getElementById("playerUnitsRow");
  pRow.innerHTML = "";
  clanWarEngine.playerSquad.forEach(u => {
    const isDef = u.hp <= 0;
    const card = document.createElement("div");
    card.className = `unit-6v6-card ${isDef ? "defeated" : ""}`;
    card.innerHTML = `
      <div class="unit-6v6-icon">${u.icon}</div>
      <div class="unit-6v6-name" title="${u.name}">${u.name}</div>
      <div class="unit-6v6-hp">${isDef ? "💀" : u.hp + "/" + u.maxHp}</div>
    `;
    pRow.appendChild(card);
  });

  // Renderiza 6 Unidades Inimigas
  const oRow = document.getElementById("oppUnitsRow");
  oRow.innerHTML = "";
  clanWarEngine.opponentSquad.forEach(u => {
    const isDef = u.hp <= 0;
    const card = document.createElement("div");
    card.className = `unit-6v6-card ${isDef ? "defeated" : ""}`;
    card.innerHTML = `
      <div class="unit-6v6-icon">${u.icon}</div>
      <div class="unit-6v6-name" title="${u.name}">${u.name}</div>
      <div class="unit-6v6-hp" style="color: var(--crimson);">${isDef ? "💀" : u.hp + "/" + u.maxHp}</div>
    `;
    oRow.appendChild(card);
  });

  // Renderiza Ordens Táticas
  const ordersGrid = document.getElementById("tacticalOrdersGrid");
  ordersGrid.innerHTML = "";
  TACTICAL_ORDERS_DATABASE.forEach(ord => {
    const btn = document.createElement("div");
    btn.className = "tactical-order-btn";
    btn.innerHTML = `
      <div style="font-size: 1.8rem;">${ord.icon}</div>
      <div style="flex: 1;">
        <strong>${ord.name}</strong>
        <span>${ord.desc}</span>
      </div>
    `;
    btn.onclick = () => executeClanWarOrder(ord.id);
    ordersGrid.appendChild(btn);
  });
}

function executeClanWarOrder(orderId) {
  const result = clanWarEngine.executeTacticalTurn(orderId);
  if (!result) return;

  game.playCorrectSound();
  renderClanWarBattlefield();

  const logEl = document.getElementById("clanWarTurnLog");
  if (logEl) {
    logEl.innerHTML = result.turnLogs.join("<br>");
  }

  if (result.winner === "player") {
    game.addXP(70);
    triggerConfetti();
    setTimeout(() => {
      showRichDialog(
        "🏆",
        "Vitória na Guerra das Tribos!",
        `Seu clã prevaleceu com glória no combate 6v6! Você conquistou <strong>+70 XP</strong> para a sua tribo!`,
        () => {
          document.getElementById("clanWarModal").style.display = "none";
          netService.disconnect();
        }
      );
    }, 500);
  } else if (result.winner === "opponent") {
    game.playWrongSound();
    setTimeout(() => {
      showRichDialog(
        "💡",
        "Retirada Estratégica",
        "Suas tropas recuaram nesta batalha. Fortaleça seu esquadrão e tente novamente!",
        () => {
          document.getElementById("clanWarModal").style.display = "none";
          netService.disconnect();
        }
      );
    }, 500);
  } else if (result.winner === "draw") {
    game.playChord([440, 554], "sine", 0.3);
    setTimeout(() => {
      showRichDialog(
        "🛡️",
        "Empate Tático 6v6!",
        "Ambos os esquadrões lutaram bravamente até o último instante!",
        () => {
          document.getElementById("clanWarModal").style.display = "none";
          netService.disconnect();
        }
      );
    }, 500);
  }
}
