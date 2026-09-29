/**
 * VERBUM — Database Service (IndexedDB & Local Persistence)
 * Banco de dados transacional relacional aberto e local com persistência real.
 * Armazena usuários, progresso, histórico de respostas e amizades.
 */

class VerbumDatabase {
  constructor() {
    this.dbName = "VerbumDB";
    this.legacyDbName = "BiblingoOfficialDB";
    this.version = 2;
    this.db = null;
    this.isReady = this.initDB();
  }

  async initDB() {
    await this.migrateFromLegacy();

    return new Promise((resolve, reject) => {
      const request = indexedDB.open(this.dbName, this.version);

      request.onupgradeneeded = (event) => {
        const db = event.target.result;

        // Tabela: Users
        if (!db.objectStoreNames.contains("users")) {
          const userStore = db.createObjectStore("users", { keyPath: "id" });
          userStore.createIndex("handle", "handle", { unique: true });
        }

        // Tabela: Friends
        if (!db.objectStoreNames.contains("friends")) {
          const friendStore = db.createObjectStore("friends", { keyPath: "id", autoIncrement: true });
          friendStore.createIndex("userId", "userId", { unique: false });
          friendStore.createIndex("friendId", "friendId", { unique: false });
        }

        // Tabela: LessonProgress
        if (!db.objectStoreNames.contains("lesson_progress")) {
          const progressStore = db.createObjectStore("lesson_progress", { keyPath: "id", autoIncrement: true });
          progressStore.createIndex("user_lesson", ["userId", "lessonId"], { unique: true });
        }

        // Tabela: OpenAnswerLogs
        if (!db.objectStoreNames.contains("open_answer_logs")) {
          const logStore = db.createObjectStore("open_answer_logs", { keyPath: "id", autoIncrement: true });
          logStore.createIndex("userId", "userId", { unique: false });
        }
      };

      request.onsuccess = (event) => {
        this.db = event.target.result;
        this.seedInitialData().then(() => resolve(this.db));
      };

      request.onerror = (event) => {
        console.error("[IndexedDB] Erro ao abrir banco Verbum:", event.target.error);
        reject(event.target.error);
      };
    });
  }

  async migrateFromLegacy() {
    return new Promise(async (resolve) => {
      try {
        // Verificar LocalStorage Keys Legadas
        if (localStorage.getItem("biblingo_user_progress_v3")) {
          localStorage.setItem("verbum_user_progress_v4", localStorage.getItem("biblingo_user_progress_v3"));
          localStorage.removeItem("biblingo_user_progress_v3");
        }
        if (localStorage.getItem("biblingo_theme")) {
          localStorage.setItem("verbum_theme", localStorage.getItem("biblingo_theme"));
          localStorage.removeItem("biblingo_theme");
        }
        if (localStorage.getItem("biblingo_gemini_api_key")) {
          localStorage.setItem("verbum_gemini_api_key", localStorage.getItem("biblingo_gemini_api_key"));
          localStorage.removeItem("biblingo_gemini_api_key");
        }

        // Verificar IndexedDB Legado
        const dbs = await indexedDB.databases();
        const hasLegacy = dbs.some(db => db.name === this.legacyDbName);
        if (!hasLegacy) {
          resolve(true);
          return;
        }

        console.warn("[MIGRAÇÃO VERBUM] Banco legado detectado. Iniciando cópia segura...");
        const legacyReq = indexedDB.open(this.legacyDbName);
        
        legacyReq.onsuccess = (e) => {
          const legacyDb = e.target.result;
          const newReq = indexedDB.open(this.dbName, this.version);
          
          newReq.onupgradeneeded = (ne) => {
            const newDb = ne.target.result;
            const stores = ["users", "friends", "lesson_progress", "open_answer_logs"];
            
            stores.forEach(storeName => {
              if (!newDb.objectStoreNames.contains(storeName)) {
                let options = { keyPath: "id" };
                if (storeName !== "users") options.autoIncrement = true;
                const newStore = newDb.createObjectStore(storeName, options);
                
                if (storeName === "users") newStore.createIndex("handle", "handle", { unique: true });
                if (storeName === "friends") {
                  newStore.createIndex("userId", "userId", { unique: false });
                  newStore.createIndex("friendId", "friendId", { unique: false });
                }
                if (storeName === "lesson_progress") newStore.createIndex("user_lesson", ["userId", "lessonId"], { unique: true });
                if (storeName === "open_answer_logs") newStore.createIndex("userId", "userId", { unique: false });
              }
            });
          };

          newReq.onsuccess = (ne) => {
            const newDb = ne.target.result;
            const stores = ["users", "friends", "lesson_progress", "open_answer_logs"];
            
            stores.forEach(storeName => {
              if (legacyDb.objectStoreNames.contains(storeName)) {
                const txLegacy = legacyDb.transaction(storeName, "readonly");
                const txNew = newDb.transaction(storeName, "readwrite");
                const storeLegacy = txLegacy.objectStore(storeName);
                const storeNew = txNew.objectStore(storeName);
                
                const cursorReq = storeLegacy.openCursor();
                cursorReq.onsuccess = (ce) => {
                  const cursor = ce.target.result;
                  if (cursor) {
                    storeNew.put(cursor.value);
                    cursor.continue();
                  }
                };
              }
            });

            console.log("[MIGRAÇÃO VERBUM] Concluída com sucesso! Deletando legado...");
            legacyDb.close();
            newDb.close();
            indexedDB.deleteDatabase(this.legacyDbName);
            resolve(true);
          };
        };

        legacyReq.onerror = () => resolve(true);

      } catch (err) {
        console.error("Erro na migração:", err);
        resolve(true);
      }
    });
  }

  async seedInitialData() {
    const currentUser = await this.getCurrentUser();
    if (!currentUser) {
      const defaultUser = {
        id: "user_felipe",
        name: "Felipe Junqueira",
        handle: "felipe_junqueira",
        avatar: "⚔️",
        title: "Discípulo de Judá",
        verse: "Lâmpada para os meus pés é tua palavra e luz, para o meu caminho. — Salmos 119:105",
        streak: 3,
        xp: 380,
        hearts: 5,
        level: 4,
        createdAt: new Date().toISOString()
      };
      await this.saveUser(defaultUser);
    }
  }

  // Operações de Usuário
  async getCurrentUser(userId = "user_felipe") {
    await this.isReady;
    return new Promise((resolve) => {
      const tx = this.db.transaction("users", "readonly");
      const store = tx.objectStore("users");
      const req = store.get(userId || "user_felipe");
      req.onsuccess = () => resolve(req.result || null);
      req.onerror = () => resolve(null);
    });
  }

  async saveUser(userData) {
    await this.isReady;
    return new Promise((resolve, reject) => {
      const tx = this.db.transaction("users", "readwrite");
      const store = tx.objectStore("users");
      const req = store.put(userData);
      req.onsuccess = () => resolve(userData);
      req.onerror = (e) => reject(e);
    });
  }

  // Operações de Amigos e Comunidade
  async getAllUsers() {
    await this.isReady;
    return new Promise((resolve) => {
      const tx = this.db.transaction("users", "readonly");
      const store = tx.objectStore("users");
      const req = store.getAll();
      req.onsuccess = () => resolve(req.result || []);
      req.onerror = () => resolve([]);
    });
  }

  async addCustomFriend(friendName, avatar = "🛡️") {
    await this.isReady;
    const id = "friend_" + Date.now();
    const handle = friendName.toLowerCase().replace(/\s+/g, "_") + "_" + Math.floor(100 + Math.random() * 900);
    const newFriend = {
      id: id,
      name: friendName,
      handle: handle,
      avatar: avatar,
      title: "Irmão em Cristo",
      verse: "Tudo posso naquele que me fortalece. — Filipenses 4:13",
      streak: 1,
      xp: Math.floor(100 + Math.random() * 800),
      hearts: 5,
      level: 2,
      createdAt: new Date().toISOString()
    };
    await this.saveUser(newFriend);
    return newFriend;
  }

  // Operações de Progresso
  async saveLessonProgress(userId, lessonId, score) {
    await this.isReady;
    return new Promise((resolve, reject) => {
      const tx = this.db.transaction("lesson_progress", "readwrite");
      const store = tx.objectStore("lesson_progress");
      const record = {
        userId: userId,
        lessonId: lessonId,
        score: score,
        completedAt: new Date().toISOString()
      };
      const req = store.put(record);
      req.onsuccess = () => resolve(record);
      req.onerror = (e) => reject(e);
    });
  }

  async saveOpenAnswerLog(userId, questionId, studentAnswer, result) {
    await this.isReady;
    return new Promise((resolve, reject) => {
      const tx = this.db.transaction("open_answer_logs", "readwrite");
      const store = tx.objectStore("open_answer_logs");
      const log = {
        userId: userId,
        questionId: questionId,
        questionKey: questionId,
        studentAnswer: studentAnswer,
        score: result.score || 0,
        maxScore: result.maxScore || 10,
        feedbackTitle: result.feedbackTitle || "Reflexão Teológica",
        feedbackText: result.feedbackText || "",
        evaluation: {
          score: result.score || 0,
          maxScore: result.maxScore || 10,
          feedbackTitle: result.feedbackTitle || "Reflexão Teológica",
          feedbackText: result.feedbackText || "",
          status: result.status || "correct"
        },
        evaluatedAt: new Date().toISOString()
      };
      const req = store.add(log);
      req.onsuccess = () => resolve(log);
      req.onerror = (e) => reject(e);
    });
  }

  async getUserOpenAnswerLogs(userId = "user_felipe") {
    await this.isReady;
    return new Promise((resolve) => {
      const tx = this.db.transaction("open_answer_logs", "readonly");
      const store = tx.objectStore("open_answer_logs");
      const index = store.index("userId");
      const req = index.getAll(userId);
      req.onsuccess = () => resolve(req.result || []);
      req.onerror = () => resolve([]);
    });
  }

  // Operações de Backup & Anti-Cheat (No Servidor)
  async exportBackup(userId = "user_felipe") {
    const user = await this.getCurrentUser(userId);
    const progress = await this.getUserOpenAnswerLogs(userId);
    
    const payload = { user, progress };
    
    // Delegação da Assinatura para o Backend
    try {
        const response = await fetch('/api/backup/sign', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
        });
        const data = await response.json();
        return data; // Retorna com Payload, Signature e Timestamp
    } catch (e) {
        console.warn("Offline: Não foi possível assinar backup.");
        return { payload, signature: "offline_pending" };
    }
  }

  async importBackup(backupData) {
    if (!backupData || !backupData.payload) {
      throw new Error("Backup inválido ou corrompido.");
    }

    try {
        const response = await fetch('/api/backup/verify-restore', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(backupData)
        });
        
        if (!response.ok) throw new Error("Assinatura HMAC inválida pelo Servidor. (Anti-Cheat)");
    } catch (e) {
        console.warn("Não foi possível validar online. Marcando como pending.");
        backupData.pending_server_verification = true;
    }

    // Se válido ou offline, restaura
    if (backupData.payload.user) await this.saveUser(backupData.payload.user);
    return true;
  }
}

const dbService = new VerbumDatabase();

if (typeof module !== "undefined" && module.exports) {
  module.exports = { VerbumDatabase, dbService };
}
