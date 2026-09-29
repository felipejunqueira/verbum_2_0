/**
 * VERBUM — Motor de Guerra das Tribos: Batalha dos Clãs (6 vs 6)
 * Gerencia combate tático por turnos entre esquadrões de 6 unidades bíblicas com suporte a Solo e Online.
 */

class ClanWarEngine {
  constructor() {
    this.playerClanId = "juda";
    this.opponentClanId = "benjamim";
    this.playerSquad = [];
    this.opponentSquad = [];
    this.currentTurn = 1;
    this.playerFaith = 3;
    this.isWarActive = false;
    this.battleLogs = [];
    this.isOnlineMatch = false;
  }

  startNewWar(playerClanId = "juda", opponentClanId = "benjamim", isOnline = false) {
    this.playerClanId = playerClanId || "juda";
    this.opponentClanId = opponentClanId || (playerClanId === "juda" ? "benjamim" : "juda");
    this.isOnlineMatch = Boolean(isOnline);

    const pData = (typeof CLAN_WAR_UNITS_DATABASE !== "undefined" && CLAN_WAR_UNITS_DATABASE[this.playerClanId]) 
      ? CLAN_WAR_UNITS_DATABASE[this.playerClanId] 
      : CLAN_WAR_UNITS_DATABASE.juda;

    const oData = (typeof CLAN_WAR_UNITS_DATABASE !== "undefined" && CLAN_WAR_UNITS_DATABASE[this.opponentClanId]) 
      ? CLAN_WAR_UNITS_DATABASE[this.opponentClanId] 
      : CLAN_WAR_UNITS_DATABASE.benjamim;

    this.playerSquad = JSON.parse(JSON.stringify(pData.squad));
    this.opponentSquad = JSON.parse(JSON.stringify(oData.squad));
    this.currentTurn = 1;
    this.playerFaith = 3;
    this.isWarActive = true;
    this.battleLogs = [];
  }

  getAliveUnits(squad) {
    return squad.filter(u => u.hp > 0);
  }

  getTotalSquadHP(squad) {
    return squad.reduce((acc, u) => acc + Math.max(0, u.hp), 0);
  }

  getMaxSquadHP(squad) {
    return squad.reduce((acc, u) => acc + u.maxHp, 0);
  }

  executeTacticalTurn(playerOrderId, opponentOrderId = null) {
    if (!this.isWarActive) return null;

    const pAlive = this.getAliveUnits(this.playerSquad);
    const oAlive = this.getAliveUnits(this.opponentSquad);

    if (pAlive.length === 0 || oAlive.length === 0) {
      this.isWarActive = false;
      return null;
    }

    const pOrder = (typeof TACTICAL_ORDERS_DATABASE !== "undefined")
      ? TACTICAL_ORDERS_DATABASE.find(o => o.id === playerOrderId) || TACTICAL_ORDERS_DATABASE[0]
      : { id: "order_charge", name: "Investida", powerMod: 1.2 };

    const oppOrders = typeof TACTICAL_ORDERS_DATABASE !== "undefined" ? TACTICAL_ORDERS_DATABASE : [];
    const oOrder = opponentOrderId 
      ? (oppOrders.find(o => o.id === opponentOrderId) || oppOrders[0])
      : oppOrders[Math.floor(Math.random() * oppOrders.length)];

    let turnLogs = [];
    let damageToOpponent = 0;
    let damageToPlayer = 0;
    let playerHeal = 0;

    // Cálculo proporcional baseado no número de combatentes vivos
    const pPowerSum = pAlive.reduce((acc, u) => acc + u.atk, 0);
    const pRatio = Math.max(0.2, pAlive.length / 6);

    // 1. Ação do Jogador
    if (pOrder.id === "order_charge") {
      damageToOpponent = Math.max(3, Math.round(pPowerSum * (pOrder.powerMod || 1.3) * 0.42 * pRatio));
      turnLogs.push(`⚔️ Seu esquadrão executou ${pOrder.name} causando ${damageToOpponent} de dano na vanguarda inimiga!`);
    } else if (pOrder.id === "order_volley") {
      const rangedUnits = pAlive.filter(u => u.type === "ranged" || u.type === "commander");
      const rPower = rangedUnits.reduce((acc, u) => acc + u.atk, 0);
      damageToOpponent = Math.max(3, Math.round((rPower + 6) * (pOrder.powerMod || 1.1) * 0.55 * pRatio));
      turnLogs.push(`🏹 Seus arqueiros lançaram ${pOrder.name} infligindo ${damageToOpponent} de dano!`);
    } else if (pOrder.id === "order_shofar") {
      damageToOpponent = Math.max(2, Math.round(10 * pRatio));
      playerHeal = Math.max(2, Math.round(7 * pRatio));
      turnLogs.push(`🎺 O Shofar ressoou: +${playerHeal} HP e ${damageToOpponent} de impacto sagrado!`);
    } else if (pOrder.id === "order_shield") {
      damageToOpponent = Math.max(2, Math.round(5 * pRatio));
      playerHeal = Math.max(3, Math.round(9 * pRatio));
      turnLogs.push(`🛡️ Muralha de Fé erguida: Reduziu impacto inimigo e restaurou +${playerHeal} HP!`);
    }

    // 2. Ação do Oponente
    const oPowerSum = oAlive.reduce((acc, u) => acc + u.atk, 0);
    const oRatio = Math.max(0.2, oAlive.length / 6);
    damageToPlayer = Math.max(2, Math.round(oPowerSum * (oOrder.powerMod || 1.0) * 0.38 * oRatio));
    if (pOrder.id === "order_shield") {
      damageToPlayer = Math.max(1, Math.floor(damageToPlayer * 0.5));
    }
    turnLogs.push(`⚠️ Oponente respondeu com ${oOrder.name} causando ${damageToPlayer} de dano às suas tropas!`);

    // Aplicação de Dano nos Membros do Esquadrão Inimigo
    let remDmgToOpp = damageToOpponent;
    for (let u of this.opponentSquad) {
      if (u.hp > 0 && remDmgToOpp > 0) {
        const take = Math.min(u.hp, Math.ceil(remDmgToOpp / 2));
        u.hp -= take;
        remDmgToOpp -= take;
      }
    }

    // Aplicação de Dano e Cura no Esquadrão do Jogador
    let remDmgToPlayer = damageToPlayer;
    for (let u of this.playerSquad) {
      if (u.hp > 0 && remDmgToPlayer > 0) {
        const take = Math.min(u.hp, Math.ceil(remDmgToPlayer / 2));
        u.hp -= take;
        remDmgToPlayer -= take;
      }
    }
    if (playerHeal > 0) {
      for (let u of this.playerSquad) {
        if (u.hp > 0) {
          u.hp = Math.min(u.maxHp, u.hp + Math.ceil(playerHeal / 3));
        }
      }
    }

    // Verificação de Vitória
    const pRemaining = this.getTotalSquadHP(this.playerSquad);
    const oRemaining = this.getTotalSquadHP(this.opponentSquad);

    let winner = null;
    if (pRemaining <= 0 && oRemaining <= 0) {
      winner = "draw";
      this.isWarActive = false;
    } else if (oRemaining <= 0) {
      winner = "player";
      this.isWarActive = false;
    } else if (pRemaining <= 0) {
      winner = "opponent";
      this.isWarActive = false;
    }

    this.currentTurn++;
    this.playerFaith = Math.min(6, this.playerFaith + 1);

    return {
      playerOrder: pOrder,
      opponentOrder: oOrder,
      damageToOpponent: damageToOpponent,
      damageToPlayer: damageToPlayer,
      playerHeal: playerHeal,
      playerRemainingHP: pRemaining,
      opponentRemainingHP: oRemaining,
      playerSquad: this.playerSquad,
      opponentSquad: this.opponentSquad,
      turnLogs: turnLogs,
      winner: winner,
      currentTurn: this.currentTurn
    };
  }
}

if (typeof module !== "undefined" && module.exports) {
  module.exports = { ClanWarEngine };
}
