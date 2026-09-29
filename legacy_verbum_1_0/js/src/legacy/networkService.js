/**
 * VERBUM — Network & Multiplayer Service
 * Gerencia salas de batalha em tempo real (P2P / BroadcastChannel / Cross-Tab Sync)
 * com timeout de 120s, auto-limpeza e reconexão segura para Duelos TCG e Guerra das Tribos 6v6.
 */

class NetworkService {
  constructor() {
    this.currentRoomCode = null;
    this.isHost = false;
    this.gameType = null; // "tcg_duel" ou "clan_war"
    this.channel = null;
    this.onMessageCallback = null;
    this.onPeerConnectedCallback = null;
    this.onPeerDisconnectedCallback = null;
    this.peerName = null;
    this.peerClan = null;
    this.isConnected = false;
    this.roomTimer = null;
  }

  generateRoomCode() {
    const chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    let code = "VERB-";
    for (let i = 0; i < 4; i++) {
      code += chars[Math.floor(Math.random() * chars.length)];
    }
    return code;
  }

  createRoom(gameType = "tcg_duel", playerName = "Discípulo", playerClan = "juda") {
    this.disconnect();
    this.gameType = gameType;
    this.currentRoomCode = this.generateRoomCode();
    this.isHost = true;
    this.isConnected = true;

    this.initChannel(this.currentRoomCode);

    // Salva sala no storage para descoberta local
    const roomData = {
      code: this.currentRoomCode,
      gameType: this.gameType,
      hostName: playerName,
      hostClan: playerClan,
      createdAt: Date.now()
    };
    localStorage.setItem(`verbum_room_${this.currentRoomCode}`, JSON.stringify(roomData));

    // Timer de expiração de 120 segundos para salas ociosas
    if (this.roomTimer) clearTimeout(this.roomTimer);
    this.roomTimer = setTimeout(() => {
      if (this.isConnected && !this.peerName) {
        this.disconnect();
        if (typeof showToast !== "undefined") {
          showToast("Tempo de espera da sala expirado (120s).", "error");
        }
      }
    }, 120000);

    return this.currentRoomCode;
  }

  joinRoom(roomCode, playerName = "Discípulo", playerClan = "juda") {
    this.disconnect();
    const cleanCode = roomCode.trim().toUpperCase();
    this.currentRoomCode = cleanCode;
    this.isHost = false;
    this.isConnected = true;

    this.initChannel(cleanCode);

    // Envia anúncio de entrada para o host
    setTimeout(() => {
      this.sendAction("peer_joined", {
        playerName: playerName,
        playerClan: playerClan,
        roomCode: cleanCode
      });
    }, 300);

    return cleanCode;
  }

  initChannel(roomCode) {
    if (typeof BroadcastChannel !== "undefined") {
      this.channel = new BroadcastChannel(`verbum_room_${roomCode}`);
      this.channel.onmessage = (event) => {
        this.handleIncomingMessage(event.data);
      };
    }

    // Fallback via Storage Events para máxima compatibilidade
    this.storageListener = (e) => {
      if (e.key === `verbum_msg_${roomCode}` && e.newValue) {
        try {
          const msg = JSON.parse(e.newValue);
          if (msg && msg.senderId !== this.clientId) {
            this.handleIncomingMessage(msg.data);
          }
        } catch (err) {}
      }
    };
    if (typeof window !== "undefined") {
      window.addEventListener("storage", this.storageListener);
    }
    this.clientId = "client_" + Math.random().toString(36).substr(2, 9);
  }

  handleIncomingMessage(data) {
    if (!data || !data.action) return;

    if (data.action === "peer_joined" && this.isHost) {
      if (this.roomTimer) clearTimeout(this.roomTimer);
      this.peerName = data.payload.playerName;
      this.peerClan = data.payload.playerClan;
      
      // Responde com confirmação de boas-vindas do Host
      const currentUser = (typeof game !== "undefined" && game.getClan) ? game.getClan() : { id: "juda", name: "Judá" };
      this.sendAction("host_ack", {
        hostName: "Você",
        hostClan: currentUser.id,
        roomCode: this.currentRoomCode
      });

      if (this.onPeerConnectedCallback) {
        this.onPeerConnectedCallback({
          peerName: this.peerName,
          peerClan: this.peerClan,
          isHost: false
        });
      }
    } else if (data.action === "host_ack" && !this.isHost) {
      this.peerName = data.payload.hostName;
      this.peerClan = data.payload.hostClan;
      if (this.onPeerConnectedCallback) {
        this.onPeerConnectedCallback({
          peerName: this.peerName,
          peerClan: this.peerClan,
          isHost: true
        });
      }
    }

    if (this.onMessageCallback) {
      this.onMessageCallback(data.action, data.payload);
    }
  }

  sendAction(action, payload = {}) {
    if (!this.currentRoomCode) return;

    const message = {
      action: action,
      payload: payload,
      timestamp: Date.now()
    };

    if (this.channel) {
      this.channel.postMessage(message);
    }

    // Dispara também via localStorage para cross-tab sync
    localStorage.setItem(`verbum_msg_${this.currentRoomCode}`, JSON.stringify({
      senderId: this.clientId,
      data: message
    }));
  }

  onMessage(callback) {
    this.onMessageCallback = callback;
  }

  onPeerConnected(callback) {
    this.onPeerConnectedCallback = callback;
  }

  cancelRoom() {
    this.disconnect();
  }

  disconnect() {
    if (this.roomTimer) {
      clearTimeout(this.roomTimer);
      this.roomTimer = null;
    }
    if (this.channel) {
      try { this.channel.close(); } catch(e) {}
      this.channel = null;
    }
    if (this.storageListener && typeof window !== "undefined") {
      window.removeEventListener("storage", this.storageListener);
      this.storageListener = null;
    }
    if (this.currentRoomCode) {
      localStorage.removeItem(`verbum_room_${this.currentRoomCode}`);
      localStorage.removeItem(`verbum_msg_${this.currentRoomCode}`);
    }
    this.currentRoomCode = null;
    this.isConnected = false;
    this.peerName = null;
    this.peerClan = null;
  }
}

if (typeof module !== "undefined" && module.exports) {
  module.exports = { NetworkService };
}
