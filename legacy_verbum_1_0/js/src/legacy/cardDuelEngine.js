/**
 * VERBUM — Motor de Duelo de Cartas Sagradas (Card Duel Engine)
 * Batalhas táticas por turnos com Sistema de Fé/Mana Progressiva (1 a 10) para ambos os combatentes,
 * cálculo de habilidades passivas e ativas, bônus de Clã e emissão de eventos de combate com dano flutuante.
 */

class CardDuelEngine {
  constructor() {
    this.playerMaxHP = 30;
    this.playerHP = 30;
    this.opponent = null;
    this.opponentMaxHP = 30;
    this.opponentHP = 30;
    this.playerHand = [];
    this.opponentHand = [];
    this.battleLog = [];
    this.isDuelActive = false;
    this.currentTurn = 1;
    this.playerFaith = 3;
    this.playerMaxFaith = 3;
    this.opponentFaith = 3;
    this.opponentMaxFaith = 3;
    this.playerClan = "juda";
    this.pauloUsed = false;
    this.isResolvingTurn = false;
    this.drawPile = [];
    this.fatigueCount = 0;
  }

  startNewDuel(opponentId = null, playerClan = "juda") {
    this.playerClan = playerClan || "juda";
    this.pauloUsed = false;
    
    // Bônus de Clã Manassés: +5 de Vida Máxima
    this.playerMaxHP = this.playerClan === "manasses" ? 35 : 30;
    this.playerHP = this.playerMaxHP;

    if (opponentId && typeof OPPONENTS_DATABASE !== "undefined") {
      this.opponent = OPPONENTS_DATABASE.find(o => o.id === opponentId) || OPPONENTS_DATABASE[0];
    } else if (typeof OPPONENTS_DATABASE !== "undefined" && OPPONENTS_DATABASE.length > 0) {
      const rIdx = Math.floor(Math.random() * OPPONENTS_DATABASE.length);
      this.opponent = OPPONENTS_DATABASE[rIdx];
    } else {
      this.opponent = {
        id: "opp_golias",
        name: "Rei Golias de Gate",
        title: "Campeão dos Filisteus",
        icon: "👑",
        maxHP: 30,
        quote: "Hoje darei a tua carne às aves do céu!"
      };
    }

    this.opponentMaxHP = this.opponent.maxHP || 30;
    this.opponentHP = this.opponentMaxHP;
    this.battleLog = [];
    this.isDuelActive = true;
    this.currentTurn = 1;
    this.playerMaxFaith = 3;
    this.playerFaith = this.playerMaxFaith;
    this.opponentMaxFaith = 3;
    this.opponentFaith = this.opponentMaxFaith;

    this.drawPile = this.drawRandomCards(15); // Deck de 15 cartas
    this.fatigueCount = 0;
    this.isResolvingTurn = false;

    // Sorteia 4 cartas e garante que pelo menos a primeira seja jogável no Turno 1
    this.playerHand = this.drawPile.splice(0, 4);
    const playableIdx = this.playerHand.findIndex(c => (c && (c.cost || 1) <= this.playerFaith));
    if (playableIdx > 0) {
      const temp = this.playerHand[0];
      this.playerHand[0] = this.playerHand[playableIdx];
      this.playerHand[playableIdx] = temp;
    } else if (playableIdx === -1) {
      const affordable = (typeof BIBLE_CARDS_DATABASE !== "undefined" ? BIBLE_CARDS_DATABASE.filter(c => (c.cost || 1) <= 3) : []);
      this.playerHand[0] = affordable.length > 0 ? affordable[0] : { id: "card_davi", name: "Davi", cost: 2, power: 7, faith: 6, icon: "👑" };
    }

    this.opponentHand = this.drawRandomCards(4);
    const oppPlayableIdx = this.opponentHand.findIndex(c => (c && (c.cost || 1) <= this.opponentFaith));
    if (oppPlayableIdx > 0) {
      const temp = this.opponentHand[0];
      this.opponentHand[0] = this.opponentHand[oppPlayableIdx];
      this.opponentHand[oppPlayableIdx] = temp;
    } else if (oppPlayableIdx === -1) {
      const oppAffordable = (typeof BIBLE_CARDS_DATABASE !== "undefined" ? BIBLE_CARDS_DATABASE.filter(c => (c.cost || 1) <= 3) : []);
      this.opponentHand[0] = oppAffordable.length > 0 ? oppAffordable[0] : { id: "card_davi", name: "Davi", cost: 2, power: 7, faith: 6, icon: "👑" };
    }
  }

  drawRandomCards(count) {
    const hand = [];
    const pool = typeof BIBLE_CARDS_DATABASE !== "undefined" ? [...BIBLE_CARDS_DATABASE] : [];
    if (pool.length === 0) return hand;

    for (let i = 0; i < count; i++) {
      const randIdx = Math.floor(Math.random() * pool.length);
      hand.push(pool[randIdx]);
    }
    return hand;
  }

  playTurn(playerCardIndex = 0) {
    if (!this.isDuelActive || this.playerHand.length === 0 || this.isResolvingTurn) {
      return null;
    }

    this.isResolvingTurn = true;

    let chosenIdx = playerCardIndex;
    if (chosenIdx === null || chosenIdx < 0 || chosenIdx >= this.playerHand.length) {
      chosenIdx = 0;
    }

    let playerCard = this.playerHand[chosenIdx];
    if (!playerCard) {
      playerCard = { id: "card_davi", name: "Davi", cost: 2, power: 7, faith: 6, icon: "👑" };
    }
    const cardCost = playerCard.cost || 1;

    // Validação de Fé / Mana do Jogador
    if (cardCost > this.playerFaith) {
      this.isResolvingTurn = false;
      return {
        error: "insufficient_faith",
        required: cardCost,
        current: this.playerFaith,
        message: `Fé insuficiente! Esta carta requer ⚡ ${cardCost} de Fé, mas você possui apenas ⚡ ${this.playerFaith}.`
      };
    }

    // Debita o custo de Fé do Jogador
    this.playerFaith -= cardCost;

    // IA Oponente: escolhe uma carta acessível de acordo com a Fé disponível
    const affordableOppIndices = this.opponentHand
      .map((c, i) => (c && (c.cost || 1) <= this.opponentFaith ? i : -1))
      .filter(i => i !== -1);

    const opponentCardIdx = affordableOppIndices.length > 0
      ? affordableOppIndices[Math.floor(Math.random() * affordableOppIndices.length)]
      : 0;

    let opponentCard = this.opponentHand[opponentCardIdx];
    if (!opponentCard) {
      opponentCard = { id: "card_davi", name: "Davi", cost: 2, power: 7, faith: 6, icon: "👑" };
    }
    this.opponentFaith = Math.max(0, this.opponentFaith - (opponentCard.cost || 1));

    // Remove as cartas jogadas e repõe (ou toma fadiga)
    this.playerHand.splice(chosenIdx, 1);
    if (this.drawPile.length > 0) {
      this.playerHand.push(this.drawPile.shift());
    }

    this.opponentHand.splice(opponentCardIdx, 1);
    this.opponentHand.push(this.drawRandomCards(1)[0] || { id: "card_davi", name: "Davi", cost: 2, power: 7, faith: 6, icon: "👑" });

    // Cálculo de Dano e Habilidades Especiais
    let pPower = playerCard.power;
    let oPower = opponentCard.power;
    let turnNotes = [];
    let playerHeal = 0;
    let opponentHeal = 0;

    // Dano de Fadiga se baralho vazio
    if (this.drawPile.length === 0) {
      this.fatigueCount++;
      this.playerHP = Math.max(0, this.playerHP - this.fatigueCount);
      turnNotes.push(`⚠️ Baralho Esgotado! Dano de Fadiga: -${this.fatigueCount} HP!`);
      // O DOM será atualizado pelo app.js baseado nesse log, ou podemos despachar um evento.
    }

    // Bônus de Clã Judá: +2 Poder em todas as cartas
    if (this.playerClan === "juda") {
      pPower += 2;
      turnNotes.push("🦁 Bênção do Leão de Judá: +2 Ataque!");
    }

    // Bônus de Clã Gade: +3 de Dano Crítico se vida estiver baixa (< 10)
    if (this.playerClan === "gade" && this.playerHP < 10) {
      pPower += 3;
      turnNotes.push("⛺ Fúria da Tribo de Gade: +3 Dano de Sobrevivência!");
    }

    // Bônus de Clã Dã: +1 de Fé ao jogar cartas proféticas
    if (this.playerClan === "dã" && playerCard.type === "profeta") {
      this.playerFaith = Math.min(this.playerMaxFaith, this.playerFaith + 1);
      turnNotes.push("⚖️ Julgamento Crítico de Dã: +1 Fé por carta profética!");
    }

    // Habilidade de Davi (Derruba Gigantes)
    if (playerCard.id === "card_davi" && opponentCard.power >= 7) {
      pPower += 5;
      turnNotes.push("⚔️ Davi usou a Funda Sagrada (+5 dano contra gigantes)!");
    }
    if (opponentCard.id === "card_davi" && playerCard.power >= 7) {
      oPower += 5;
      turnNotes.push("⚠️ Oponente com Davi ativou Derruba Gigantes (+5)!");
    }

    // Habilidade de Moisés (Abertura do Mar - Cura)
    if (playerCard.id === "card_moises") {
      playerHeal += 4;
      turnNotes.push("🕊️ Moisés abriu o Mar: +4 de Vida restaurada!");
    }
    if (opponentCard.id === "card_moises") {
      opponentHeal += 4;
      turnNotes.push("🛡️ Oponente com Moisés restaurou +4 de Vida!");
    }

    // Habilidade de Ester (Intercessão)
    if (playerCard.id === "card_ester") {
      playerHeal += 3;
      oPower = Math.max(1, oPower - 2);
      turnNotes.push("👑 Banquete de Ester: Reduziu o ataque inimigo em 2 e curou +3!");
    }

    // Habilidade de Daniel (Boca dos Leões Fechada)
    if (playerCard.id === "card_daniel") {
      oPower = Math.max(1, Math.floor(oPower / 2));
      turnNotes.push("🛡️ Daniel na Cova: Anulou 50% do ataque inimigo!");
    }

    // Habilidade de Salomão (Absorção e Conversão)
    if (playerCard.id === "card_salomao") {
      const absorbed = Math.floor(oPower / 2);
      playerHeal += absorbed;
      turnNotes.push(`💎 Julgamento Salomônico: Converteu ${absorbed} do golpe em cura!`);
    }

    // Habilidade de Sansão (Força Devastadora — dano puro massivo)
    if (playerCard.id === "card_sansao") {
      pPower += 3;
      turnNotes.push("🦁 Sansão: Força Sobrenatural (+3 Ataque Devastador)!");
    }
    if (opponentCard.id === "card_sansao") {
      oPower += 3;
      turnNotes.push("⚠️ Oponente com Sansão: Força Devastadora (+3)!");
    }

    // Habilidade de Elias (Fogo dos Céus — dano direto fulminante)
    if (playerCard.id === "card_elias") {
      pPower += 4;
      turnNotes.push("🔥 Elias: Fogo do Monte Carmelo (+4 Dano Fulminante)!");
    }
    if (opponentCard.id === "card_elias") {
      oPower += 4;
      turnNotes.push("⚠️ Oponente com Elias: Fogo dos Céus (+4)!");
    }

    // Habilidade da Arca da Aliança (Shekinah — fortalece impacto)
    if (playerCard.id === "card_arca") {
      pPower += 3;
      turnNotes.push("✨ Arca da Aliança: Glória Shekinah (+3 Impacto Total)!");
    }
    if (opponentCard.id === "card_arca") {
      oPower += 3;
      turnNotes.push("⚠️ Oponente com Arca da Aliança: Shekinah (+3)!");
    }

    // Habilidade de Gideão (Trombetas da Confusão)
    if (playerCard.id === "card_gideao") {
      pPower += 2;
      turnNotes.push("🎺 Gideão: Trombetas da Confusão (+2 Poder)!");
    }
    if (opponentCard.id === "card_gideao") {
      oPower += 2;
      turnNotes.push("⚠️ Oponente com Gideão: Trombetas (+2)!");
    }

    // Habilidade de Josué (Sol de Gibeom — golpe inesquivável)
    if (playerCard.id === "card_josue") {
      pPower += 3;
      turnNotes.push("☀️ Josué: Sol de Gibeom (+3 Dano Inesquivável)!");
    }
    if (opponentCard.id === "card_josue") {
      oPower += 3;
      turnNotes.push("⚠️ Oponente com Josué: Sol de Gibeom (+3)!");
    }

    // Habilidade de Pedro (Pescador de Homens — +1 Fé bônus próximo turno)
    if (playerCard.id === "card_pedro") {
      this.playerFaith = Math.min(this.playerMaxFaith, this.playerFaith + 1);
      turnNotes.push("⚓ Pedro: Pescador de Homens (+1 Fé Recuperada)!");
    }
    if (opponentCard.id === "card_pedro") {
      this.opponentFaith = Math.min(this.opponentMaxFaith, this.opponentFaith + 1);
      turnNotes.push("⚠️ Oponente com Pedro: +1 Fé Recuperada!");
    }

    // Habilidade de Débora (Cântico de Triunfo — buff de ataque)
    if (playerCard.id === "card_debora") {
      pPower += 3;
      turnNotes.push("🌿 Débora: Cântico de Triunfo (+3 Ataque)!");
    }
    if (opponentCard.id === "card_debora") {
      oPower += 3;
      turnNotes.push("⚠️ Oponente com Débora: Cântico (+3)!");
    }

    // Habilidade de Jericó (Muralhas Caídas — impacto direto)
    if (playerCard.id === "card_jerico") {
      pPower += 2;
      turnNotes.push("🧱 Jericó: Muralhas Caídas (+2 Impacto Direto)!");
    }
    if (opponentCard.id === "card_jerico") {
      oPower += 2;
      turnNotes.push("⚠️ Oponente com Jericó: Muralhas Caídas (+2)!");
    }

    // Aplicação de Cura
    if (playerHeal > 0) {
      this.playerHP = Math.min(this.playerMaxHP, this.playerHP + playerHeal);
    }
    if (opponentHeal > 0) {
      this.opponentHP = Math.min(this.opponentMaxHP, this.opponentHP + opponentHeal);
    }

    // Aplicação do Dano
    const damageToOpponent = Math.max(1, pPower);
    const damageToPlayer = Math.max(1, oPower);

    this.opponentHP = Math.max(0, this.opponentHP - damageToOpponent);
    this.playerHP = Math.max(0, this.playerHP - damageToPlayer);

    // Habilidade de Paulo (Sobrevive com 1 HP na primeira queda fatal)
    if (this.playerHP <= 0 && playerCard.id === "card_paulo" && !this.pauloUsed) {
      this.playerHP = 1;
      this.pauloUsed = true;
      turnNotes.push("📖 Paulo: 'Combati o bom combate!' — Sobreviveu com 1 HP!");
    }

    // Avanço de Turno e Fé
    this.currentTurn++;
    this.playerMaxFaith = Math.min(10, this.playerMaxFaith + 1);
    this.playerFaith = this.playerMaxFaith; // Restaura a Fé para o novo turno
    this.opponentMaxFaith = Math.min(10, this.opponentMaxFaith + 1);
    this.opponentFaith = this.opponentMaxFaith;

    let winner = null;
    if (this.opponentHP <= 0 && this.playerHP <= 0) {
      winner = "draw";
      this.isDuelActive = false;
    } else if (this.opponentHP <= 0) {
      winner = "player";
      this.isDuelActive = false;
    } else if (this.playerHP <= 0) {
      winner = "opponent";
      this.isDuelActive = false;
    }

    return {
      playerCard: playerCard,
      opponentCard: opponentCard,
      damageToOpponent: damageToOpponent,
      damageToPlayer: damageToPlayer,
      playerHeal: playerHeal,
      opponentHeal: opponentHeal,
      turnNotes: turnNotes,
      playerHP: this.playerHP,
      opponentHP: this.opponentHP,
      playerFaith: this.playerFaith,
      playerMaxFaith: this.playerMaxFaith,
      winner: winner,
      currentTurn: this.currentTurn
    };

    this.isResolvingTurn = false;
    return result;
  }
}

if (typeof module !== "undefined" && module.exports) {
  module.exports = { CardDuelEngine };
}
