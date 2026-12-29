(() => {
  "use strict";

  const hooks = {
    onWarn: null,
    onQuota: null
  };

  function setHooks(next) {
    if (!next || typeof next !== "object") return;
    if (typeof next.onWarn === "function") hooks.onWarn = next.onWarn;
    if (typeof next.onQuota === "function") hooks.onQuota = next.onQuota;
  }

  function isQuotaError(err) {
    return !!(err && (err.name === "QuotaExceededError" || err.name === "NS_ERROR_DOM_QUOTA_REACHED" || err.code === 22 || err.code === 1014));
  }

  function reportError(op, key, err) {
    try {
      if (typeof hooks.onWarn === "function") {
        hooks.onWarn(`Penyimpanan lokal gagal (${op} ${key}): ${err?.name || err?.message || err}`);
      }
    } catch (_) {
      // Avoid cascading failure inside logger hook.
    }
    if (isQuotaError(err)) {
      try {
        if (typeof hooks.onQuota === "function") hooks.onQuota(key, err);
      } catch (_) {
        // Avoid cascading failure inside toast hook.
      }
    }
  }

  function set(key, value) {
    try {
      window.localStorage.setItem(key, String(value));
      return true;
    } catch (err) {
      reportError("set", key, err);
      return false;
    }
  }

  function get(key, fallback = null) {
    try {
      const val = window.localStorage.getItem(key);
      return val === null ? fallback : val;
    } catch (err) {
      reportError("get", key, err);
      return fallback;
    }
  }

  function remove(key) {
    try {
      window.localStorage.removeItem(key);
      return true;
    } catch (err) {
      reportError("remove", key, err);
      return false;
    }
  }

  function setJson(key, value) {
    try {
      window.localStorage.setItem(key, JSON.stringify(value));
      return true;
    } catch (err) {
      reportError("setJson", key, err);
      return false;
    }
  }

  function getJson(key, fallback) {
    try {
      const raw = window.localStorage.getItem(key);
      return raw ? JSON.parse(raw) : fallback;
    } catch (err) {
      reportError("getJson", key, err);
      return fallback;
    }
  }

  window.TKS_STORAGE = {
    set,
    get,
    remove,
    setJson,
    getJson,
    setHooks,
    isQuotaError
  };
})();
