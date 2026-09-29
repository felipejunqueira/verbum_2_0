// storage.js – safe wrapper around localStorage/IndexedDB with async mutex
// Simple in‑memory lock to guarantee atomic writes per key.

let locks = {};

function acquireLock(key) {
  return new Promise((resolve) => {
    const tryAcquire = () => {
      if (!locks[key]) {
        locks[key] = true;
        resolve();
      } else {
        setTimeout(tryAcquire, 5);
      }
    };
    tryAcquire();
  });
}

function releaseLock(key) {
  delete locks[key];
}

export const storage = {
  async setItem(key, value) {
    await acquireLock(key);
    try {
      const serialized = JSON.stringify(value);
      localStorage.setItem(key, serialized);
    } catch (e) {
      console.warn('[storage] setItem error', e);
    } finally {
      releaseLock(key);
    }
  },
  async getItem(key, fallback = null) {
    await acquireLock(key);
    try {
      const raw = localStorage.getItem(key);
      if (raw === null) return fallback;
      try {
        return JSON.parse(raw);
      } catch (_) {
        return fallback;
      }
    } finally {
      releaseLock(key);
    }
  },
  async removeItem(key) {
    await acquireLock(key);
    try {
      localStorage.removeItem(key);
    } finally {
      releaseLock(key);
    }
  }
};
