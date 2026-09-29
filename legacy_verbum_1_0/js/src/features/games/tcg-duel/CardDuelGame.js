/**
 * VERBUM — Game Engines & Social UI
 * TCG Duel, Clan War, Bible Chat, Word Game, Timeline, Shop, Tribes, Profile, Leaderboard.
 */
// ==========================================================================
// JOGO 2: DUELO DE CARTAS SAGRADAS (LOCAL VS ONLINE MULTIPLAYER)
// ==========================================================================
function openOnlineLobbyModal(gameType = "tcg_duel") {
  currentActiveOnlineGameType = gameType;
  document.getElementById("tcgModeSelectModal").style.display = "none";
  document.getElementById("createdRoomDisplay").style.display = "none";
  document.getElementById("inputJoinRoomCode").value = "";
  document.getElementById("onlineLobbyModal").style.display = "flex";
}

function handleCreateOnlineRoom() {
  const clan = game.getClan();
  const roomCode = netService.createRoom(currentActiveOnlineGameType || "tcg_duel", "Discípulo", clan.id);

  document.getElementById("roomCodeDisplayVal").textContent = roomCode;
  document.getElementById("createdRoomDisplay").style.display = "block";

  netService.onPeerConnected((peerInfo) => {
    showToast(`Oponente ${peerInfo.peerName} conectado! Iniciando batalha online...`, "success");
    setTimeout(() => {
      document.getElementById("onlineLobbyModal").style.display = "none";
      if (currentActiveOnlineGameType === "clan_war") {
        startClanWarSession(true, peerInfo.peerClan);
      } else {
        startCardDuelSession(true, peerInfo.peerName);
      }
    }, 600);
  });
}

function handleCancelOnlineRoom() {
  netService.cancelRoom();
  document.getElementById("createdRoomDisplay").style.display = "none";
  showToast("Espera de sala online cancelada.", "info");
}

function handleJoinOnlineRoom() {
  const code = document.getElementById("inputJoinRoomCode").value.trim();
  if (!code || code.length < 4) {
    showToast("Digite o código da sala de batalha!", "error");
    return;
  }

  const clan = game.getClan();
  netService.joinRoom(code, "Adversário Online", clan.id);

  netService.onPeerConnected((hostInfo) => {
    showToast(`Conectado à sala ${code}! Iniciando batalha online...`, "success");
    setTimeout(() => {
      document.getElementById("onlineLobbyModal").style.display = "none";
      if (currentActiveOnlineGameType === "clan_war") {
        startClanWarSession(true, hostInfo.peerClan);
      } else {
        startCardDuelSession(true, hostInfo.peerName);
      }
    }, 600);
  });

  showToast("Conectando à sala online...", "success");
}

function startCardDuelSession(isOnline = false, peerName = null) {
  document.getElementById("tcgModeSelectModal").style.display = "none";
  const clan = game.getClan();
  duelEngine.startNewDuel(null, clan ? clan.id : "juda");

  const headerTitle = document.getElementById("duelArenaHeaderTitle");
  if (headerTitle) {
    headerTitle.textContent = isOnline ? "⚔️ DUELO SAGRADO ONLINE (P2P)" : "⚔️ ARENA DO TABERNÁCULO (SOLO)";
  }

  if (isOnline && peerName) {
    document.getElementById("duelOpponentNameLabel").textContent = `🌐 Oponente: ${peerName}`;
    document.getElementById("duelOpponentQuote").textContent = `"Pronto para o duelo sagrado em tempo real!"`;
    
    netService.onMessage((action, payload) => {
      if (action === "card_played") {
        showToast("Oponente jogou uma carta!", "success");
      }
    });
  } else {
    const opp = duelEngine.opponent;
    if (opp) {
      document.getElementById("duelOpponentNameLabel").textContent = `${opp.icon} Oponente: ${opp.name}`;
      document.getElementById("duelOpponentQuote").textContent = `"${opp.quote}"`;
    }
  }

  document.getElementById("playerPlayedSlot").innerHTML = "Sua Carta";
  document.getElementById("oppPlayedSlot").innerHTML = "Carta Inimiga";

  document.getElementById("cardDuelModal").style.display = "flex";
  updateDuelUI("Sua vez! Escolha uma carta do seu baralho para duelar.");
}

function showFloatingCombatText(targetSlotId, text, type = "damage") {
  const overlay = document.getElementById("combatTextOverlay");
  const target = document.getElementById(targetSlotId);
  if (!overlay || !target) return;

  const rect = target.getBoundingClientRect();
  const arenaRect = overlay.getBoundingClientRect();

  const floatEl = document.createElement("div");
  floatEl.className = type === "heal" ? "floating-heal-text" : "floating-damage-text";
  floatEl.textContent = text;
  floatEl.style.left = `${rect.left - arenaRect.left + rect.width / 2 - 30}px`;
  floatEl.style.top = `${rect.top - arenaRect.top + 20}px`;

  overlay.appendChild(floatEl);
  setTimeout(() => floatEl.remove(), 1200);
}

function updateDuelUI(roundNotes = "") {
  document.getElementById("oppHpVal").textContent = `${duelEngine.opponentHP}/${duelEngine.opponentMaxHP}`;
  document.getElementById("oppHpFill").style.width = ((duelEngine.opponentHP / duelEngine.opponentMaxHP) * 100) + "%";

  document.getElementById("playerHpVal").textContent = `${duelEngine.playerHP}/${duelEngine.playerMaxHP}`;
  document.getElementById("playerHpFill").style.width = ((duelEngine.playerHP / duelEngine.playerMaxHP) * 100) + "%";

  const faithRow = document.getElementById("playerFaithRow");
  if (faithRow) {
    let fHtml = "";
    for (let i = 0; i < duelEngine.playerMaxFaith; i++) {
      fHtml += `<span class="faith-gem ${i < duelEngine.playerFaith ? "active" : "empty"}">💎</span>`;
    }
    faithRow.innerHTML = fHtml;
  }

  if (roundNotes) {
    document.getElementById("duelCombatLog").textContent = roundNotes;
  }

  const handContainer = document.getElementById("playerHandContainer");
  handContainer.innerHTML = "";

  duelEngine.playerHand.forEach((card, idx) => {
    const isAffordable = (card.cost || 1) <= duelEngine.playerFaith;
    const cardEl = document.createElement("div");
    cardEl.className = "tcg-card " + card.rarity + (!isAffordable ? " disabled-faith" : "");
    cardEl.style.opacity = isAffordable ? "1" : "0.5";
    cardEl.innerHTML = `
      <div class='card-top'><span>⚡ ${card.cost}</span><span style='text-transform: uppercase;'>${card.rarity}</span></div>
      <div class='card-icon-big'>${card.icon}</div>
      <div class='card-name-txt'>${card.name}</div>
      <div class='card-stats-bottom'><span class='stat-atk'>⚔️ ${card.power}</span><span class='stat-def'>🛡️ ${card.faith}</span></div>
    `;
    cardEl.onclick = () => playDuelCard(idx, cardEl);
    handContainer.appendChild(cardEl);
  });
}

function playDuelCard(cardIndex, cardElement) {
  const result = duelEngine.playTurn(cardIndex);
  if (!result) return;

  if (result.error === "insufficient_faith") {
    game.playWrongSound();
    if (cardElement) {
      cardElement.classList.remove("shake-error");
      void cardElement.offsetWidth; // Trigger reflow
      cardElement.classList.add("shake-error");
    }
    showToast(result.message, "error");
    return;
  }

  // Notifica oponente online se conectado
  if (netService.isConnected) {
    netService.sendAction("card_played", { cardIndex: cardIndex, cardName: result.playerCard.name });
  }

  document.getElementById("playerPlayedSlot").innerHTML = `
    <div style='font-size: 2.2rem;'>${result.playerCard.icon}</div>
    <div style='font-weight: 800; font-size: 0.85rem; margin-top: 4px;'>${result.playerCard.name}</div>
    <div style='font-size: 0.8rem; color: var(--crimson); font-weight: 900;'>Ataque: ${result.damageToOpponent}</div>
  `;

  document.getElementById("oppPlayedSlot").innerHTML = `
    <div style='font-size: 2.2rem;'>${result.opponentCard.icon}</div>
    <div style='font-weight: 800; font-size: 0.85rem; margin-top: 4px;'>${result.opponentCard.name}</div>
    <div style='font-size: 0.8rem; color: var(--crimson); font-weight: 900;'>Ataque: ${result.damageToPlayer}</div>
  `;

  showFloatingCombatText("oppPlayedSlot", `-${result.damageToOpponent} HP`, "damage");
  showFloatingCombatText("playerPlayedSlot", `-${result.damageToPlayer} HP`, "damage");

  if (result.playerHeal > 0) {
    setTimeout(() => {
      showFloatingCombatText("playerPlayedSlot", `+${result.playerHeal} Cura`, "heal");
    }, 400);
  }

  game.playCorrectSound();
  triggerHaptic(20);

  let logMsg = `Você jogou ${result.playerCard.name} (-${result.damageToOpponent} HP). Oponente jogou ${result.opponentCard.name} (-${result.damageToPlayer} HP).`;
  if (result.turnNotes.length > 0) logMsg += " " + result.turnNotes.join(" ");

  updateDuelUI(logMsg);

  if (result.winner === "player") {
    game.addXP(60);
    game.recordTcgWin();
    triggerConfetti();
    renderAchievements();
    setTimeout(() => {
      showRichDialog(
        "🏆",
        "Vitória Sagrada na Arena!",
        `Glória a Deus! Você triunfou no Duelo de Cartas e conquistou <strong>+60 XP</strong> para o seu clã!`,
        () => {
          document.getElementById("cardDuelModal").style.display = "none";
          netService.disconnect();
        }
      );
    }, 500);
  } else if (result.winner === "opponent") {
    game.playWrongSound();
    setTimeout(() => {
      showRichDialog(
        "💡",
        "Duelo Encerrado",
        "Seu baralho sucumbiu nesta rodada. Reúna novas cartas no Mercado e tente novamente!",
        () => {
          document.getElementById("cardDuelModal").style.display = "none";
          netService.disconnect();
        }
      );
    }, 500);
  } else if (result.winner === "draw") {
    game.playChord([440, 554], "sine", 0.3);
    setTimeout(() => {
      showRichDialog(
        "⚔️",
        "Empate Sagrado na Arena!",
        "Ambos os guerreiros esgotaram suas forças no mesmo instante com honra e bravura!",
        () => {
          document.getElementById("cardDuelModal").style.display = "none";
          netService.disconnect();
        }
      );
    }, 500);
  }
}
