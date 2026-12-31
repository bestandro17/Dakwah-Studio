/* TKS Studio v2.64.0 — Production Governance & Serial Engine (AI Draft + Video Studio Bridge, 100% Free, Zero Backend) */
(() => {
  "use strict";

  const getGovVersion = () => (typeof window !== "undefined" && window.TKS_GOV_BRIDGE?.appVersion) || "v2.64.0";
  const IS_BETA = /\/beta(\/|$)/i.test((typeof location !== "undefined" && location.pathname) || "");
  const DB_NAME = IS_BETA ? "tks_studio_beta_gov_db" : "tks_studio_stable_gov_db";
  const DB_VERSION = 1;
  const STATE_KEY = "gov_state_v1";
  const META_LS_KEY = IS_BETA ? "tks_gov_beta_active_meta" : "tks_gov_stable_active_meta";

  const STATUS_META = Object.freeze({
    DRAFT: { label: "DRAFT", color: "muted", desc: "Belum selesai / sedang disusun" },
    IN_PROGRESS: { label: "IN PROGRESS", color: "progress", desc: "Sebagian tahap terisi atau disetujui — lanjutkan sampai 4/5–5/5" },
    AWAITING_APPROVAL: { label: "AWAITING APPROVAL", color: "warn", desc: "Menunggu persetujuan Bos/Pengguna" },
    APPROVED: { label: "APPROVED", color: "ok", desc: "Tahap inti (1–4) telah disetujui pengguna" },
    LOCKED: { label: "LOCKED", color: "lock", desc: "Terkunci — butuh konfirmasi buka kunci" },
    REVISION_REQUIRED: { label: "REVISION REQUIRED", color: "bad", desc: "Perlu revisi bagian tertentu" },
    COMPLETED: { label: "COMPLETED", color: "done", desc: "Selesai & siap tayang" }
  });

  const STAGES = Object.freeze([
    { id: "concept", num: 1, label: "Konsep & Hook", hint: "Premis lucu singkat, situasi sehari-hari, hook 0–2 detik." },
    { id: "script", num: 2, label: "Naskah Dialog", hint: "Dialog Indonesia natural (ideal 14–26 kata untuk pas 10 detik!)." },
    { id: "storyboard", num: 3, label: "Storyboard 9:16", hint: "Pembagian visual 0–2s, 2–5s, 5–8s, 8–10s (framing vertikal)." },
    { id: "prompt", num: 4, label: "Prompt Video", hint: "Prompt visual EN (Google Flow Omni Flash) + arahan suara ID." },
    { id: "qc", num: 5, label: "QC & Final", hint: "Cek continuity, lip-sync 10 dtk, dalil/adab & 10 poin QC." }
  ]);

  const QC_ITEMS = Object.freeze([
    { id: "q1", label: "Hook 0–2 detik menarik perhatian" },
    { id: "q2", label: "Situasi mudah dipahami penonton umum" },
    { id: "q3", label: "Interaksi karakter sesuai Character Bible (Hasan lugu / Fikri deadpan)" },
    { id: "q4", label: "Kostum & properti konsisten (koko olive vs navy / World Bible)" },
    { id: "q5", label: "Humor natural, tidak dipaksakan & tidak merendahkan" },
    { id: "q6", label: "Pesan utama sesuai persis dengan Master List" },
    { id: "q7", label: "Tidak mengarang dalil/hadis (sudah dicek atau tanpa dalil)" },
    { id: "q8", label: "Durasi dialog & lip-sync pas ~10 detik (tidak terlalu panjang)" },
    { id: "q9", label: "Rasio 9:16 aman teks/subtitle bawah" },
    { id: "q10", label: "Penutup kuat & tidak terasa seperti ceramah kaku" }
  ]);

  const STARTER_ASSETS = Object.freeze([
    {
      id: "ast_orps_beat_10s",
      title: "Template Mikro-Beat 10 Detik (ORPS)",
      kind: "template",
      tags: ["ORPS", "10s", "9:16"],
      content: "0–2s (Hook): Hasan bertanya/berkomentar lugu soal situasi relatable.\n2–5s (Setup): Hasan membenarkan kebiasaan lucunya dengan ekspresi serius.\n5–8s (Twist/Punchline): Fikri menatap tenang (deadpan) lalu melempar 1 kalimat tajam.\n8–10s (Pesan/Closing): Hasan terdiam sadar; pesan utama menancap natural."
    },
    {
      id: "ast_orps_flow_en",
      title: "Base Prompt Visual Google Flow (EN • 9:16)",
      kind: "prompt",
      tags: ["ORPS", "Google Flow", "Omni Flash"],
      content: "Vertical 9:16, 1080x1920, 10-second single cohesive shot or two natural cuts, natural cinematic Indonesian comedy. Two Muslim male best friends in a warm sunlit Indonesian wooden terrace / coffee stall: ORPS-CH01 Hasan (28, expressive naive smile, wearing olive green koko shirt) speaking slightly faster, and ORPS-CH02 Fikri (30, calm deadpan face, wearing navy blue koko shirt) speaking steady medium-low. Natural lip-sync to Indonesian dialogue, warm soft daylight, shallow depth of field, clean lower-third space for subtitles. No exaggerated slapstick, no text watermarks, no outfit changes."
    },
    {
      id: "ast_orps_voice",
      title: "Arahan Suara Standar Hasan & Fikri",
      kind: "voice",
      tags: ["ORPS", "TTS", "Suara"],
      content: "HASAN (ORPS-CH01): Pitch medium, tempo sedikit cepat, spontan, ekspresif, intonasi akrab sehari-hari.\nFIKRI (ORPS-CH02): Pitch medium-low, tempo tenang & stabil, deadpan halus, beri jeda 0.3s sebelum punchline.\nHindari nada menggurui/ceramah kaku."
    }
  ]);

  let dbInstance = null;
  let saveTimer = null;
  let memFallback = null;
  let activeTab = "master";
  let masterFilterCat = "ALL";
  let masterFilterStatus = "ALL";
  let masterSearch = "";
  let selectedVersionCompare = null;
  let aiBusyStage = "";
  let aiBusyMsg = "";
  let autoGenOnLaunch = true;

  const state = {
    initialized: false,
    activeProjectId: "",
    activeEpisodeCode: "",
    activeStage: "concept",
    projects: [],
    assets: [],
    auditLog: [],
    usageLog: []
  };

  function uid(prefix = "id") {
    return `${prefix}_${Date.now().toString(36)}_${Math.random().toString(36).slice(2, 7)}`;
  }

  function nowIso() {
    return new Date().toISOString();
  }

  function fmtTime(iso) {
    try {
      const d = new Date(iso);
      return d.toLocaleString("id-ID", { day: "2-digit", month: "short", hour: "2-digit", minute: "2-digit" });
    } catch {
      return String(iso || "");
    }
  }

  function el(tag, attrs = {}, ...children) {
    const node = document.createElement(tag);
    if (attrs && typeof attrs === "object") {
      Object.entries(attrs).forEach(([k, v]) => {
        if (v === null || v === undefined || v === false) return;
        if (k === "className") node.className = String(v);
        else if (k === "text") node.textContent = String(v);
        else if (k === "style" && typeof v === "string") node.setAttribute("style", v);
        else if (k === "checked") node.checked = !!v;
        else if (k === "disabled") node.disabled = !!v;
        else if (k === "value") node.value = String(v);
        else if (k.startsWith("on") && typeof v === "function") {
          node.addEventListener(k.slice(2).toLowerCase(), v);
        } else {
          node.setAttribute(k, String(v));
        }
      });
    }
    children.flat().forEach((c) => {
      if (c === null || c === undefined || c === false) return;
      node.appendChild(typeof c === "string" || typeof c === "number" ? document.createTextNode(String(c)) : c);
    });
    return node;
  }

  function toast(msg) {
    const t = document.getElementById("toast");
    if (!t) return;
    t.textContent = msg;
    t.classList.add("show");
    clearTimeout(toast._t);
    toast._t = setTimeout(() => t.classList.remove("show"), 3000);
  }

  function clone(obj) {
    try {
      return JSON.parse(JSON.stringify(obj));
    } catch {
      return obj;
    }
  }

  // ===== IndexedDB Storage Adapter (Free, Fast, Zero QuotaExceededError) =====
  function openGovDb() {
    if (dbInstance) return Promise.resolve(dbInstance);
    if (typeof indexedDB === "undefined") return Promise.resolve(null);
    return new Promise((resolve) => {
      try {
        const req = indexedDB.open(DB_NAME, DB_VERSION);
        req.onupgradeneeded = () => {
          const db = req.result;
          if (!db.objectStoreNames.contains("kv")) db.createObjectStore("kv", { keyPath: "key" });
        };
        req.onsuccess = () => {
          dbInstance = req.result;
          resolve(dbInstance);
        };
        req.onerror = () => resolve(null);
      } catch {
        resolve(null);
      }
    });
  }

  async function idbGet(key) {
    const db = await openGovDb();
    if (!db) return memFallback ? memFallback[key] || null : null;
    return new Promise((resolve) => {
      try {
        const tx = db.transaction("kv", "readonly");
        const req = tx.objectStore("kv").get(key);
        req.onsuccess = () => resolve(req.result ? req.result.value : null);
        req.onerror = () => resolve(null);
      } catch {
        resolve(null);
      }
    });
  }

  async function idbPut(key, value) {
    const db = await openGovDb();
    if (!db) {
      if (!memFallback) memFallback = {};
      memFallback[key] = clone(value);
      return true;
    }
    return new Promise((resolve) => {
      try {
        const tx = db.transaction("kv", "readwrite");
        tx.objectStore("kv").put({ key, value, updatedAt: Date.now() });
        tx.oncomplete = () => resolve(true);
        tx.onerror = () => resolve(false);
      } catch {
        resolve(false);
      }
    });
  }

  function persistMetaLight() {
    try {
      if (window.TKS_STORAGE) {
        window.TKS_STORAGE.setJson(META_LS_KEY, {
          activeProjectId: state.activeProjectId,
          activeEpisodeCode: state.activeEpisodeCode,
          projectCount: state.projects.length,
          updatedAt: Date.now()
        });
      }
    } catch {}
  }

  function serializeState() {
    return {
      schema: 1,
      govVersion: getGovVersion(),
      activeProjectId: state.activeProjectId,
      activeEpisodeCode: state.activeEpisodeCode,
      projects: state.projects,
      assets: state.assets,
      auditLog: state.auditLog.slice(0, 300),
      usageLog: state.usageLog.slice(0, 500)
    };
  }

  function scheduleSave() {
    persistMetaLight();
    clearTimeout(saveTimer);
    saveTimer = setTimeout(() => {
      idbPut(STATE_KEY, serializeState());
    }, 180);
  }

  async function saveNow() {
    persistMetaLight();
    clearTimeout(saveTimer);
    return idbPut(STATE_KEY, serializeState());
  }

  function addAudit(action, target, note = "") {
    state.auditLog.unshift({
      id: uid("aud"),
      at: nowIso(),
      projectId: state.activeProjectId,
      action,
      target,
      note
    });
    if (state.auditLog.length > 300) state.auditLog.length = 300;
    scheduleSave();
  }

  function recordUsage(provider, model, ok = true, latencyMs = 0, note = "") {
    state.usageLog.unshift({
      id: uid("usg"),
      at: nowIso(),
      provider: String(provider || "unknown"),
      model: String(model || ""),
      ok: !!ok,
      latencyMs: Number(latencyMs) || 0,
      note: String(note || "").slice(0, 140)
    });
    if (state.usageLog.length > 500) state.usageLog.length = 500;
    scheduleSave();
  }

  function buildOrpsProjectFromSeed() {
    const seed = window.TKS_ORPS_SEED;
    if (!seed) return null;
    const epWork = {};
    const episodes = seed.episodes.map((e) => {
      epWork[e.code] = {
        code: e.code,
        overallStatus: "DRAFT",
        dalilStatus: "NONE",
        dalilCitation: "",
        voiceNotes: "",
        publishPack: { ytTitle: "", ytDesc: "", tags: "", pinnedComment: "", url: "" },
        qcChecks: {},
        stages: {
          concept: { status: "DRAFT", content: "", version: 0, revisionNote: "", updatedAt: "" },
          script: { status: "DRAFT", content: "", version: 0, revisionNote: "", updatedAt: "" },
          storyboard: { status: "DRAFT", content: "", version: 0, revisionNote: "", updatedAt: "" },
          prompt: { status: "DRAFT", content: "", version: 0, revisionNote: "", updatedAt: "" },
          qc: { status: "DRAFT", content: "", version: 0, revisionNote: "", updatedAt: "" }
        },
        versions: []
      };
      return {
        code: e.code,
        title: e.title,
        message: e.message,
        categoryCode: e.categoryCode
      };
    });

    return {
      id: seed.projectId,
      code: seed.code,
      name: seed.name,
      slogan: seed.slogan,
      createdAt: nowIso(),
      updatedAt: nowIso(),
      masterPromptVersion: seed.masterPromptVersion,
      masterPromptStatus: seed.masterPromptStatus,
      masterPromptRules: clone(seed.masterPromptRules),
      masterListVersion: seed.masterListVersion,
      masterListStatus: seed.masterListStatus,
      masterListLocked: false, // V1.1 awaits Bos approval first!
      productionSpec: clone(seed.productionSpec),
      categories: clone(seed.categories),
      characters: clone(seed.characters),
      worldBible: clone(seed.worldBible),
      episodes,
      epWork
    };
  }

  function getActiveProject() {
    return state.projects.find((p) => p.id === state.activeProjectId) || state.projects[0] || null;
  }

  function ensureEpWork(proj, code) {
    if (!proj.epWork) proj.epWork = {};
    if (!proj.epWork[code]) {
      proj.epWork[code] = {
        code,
        overallStatus: "DRAFT",
        dalilStatus: "NONE",
        dalilCitation: "",
        voiceNotes: "",
        publishPack: { ytTitle: "", ytDesc: "", tags: "", pinnedComment: "", url: "" },
        qcChecks: {},
        stages: {
          concept: { status: "DRAFT", content: "", version: 0, revisionNote: "", updatedAt: "" },
          script: { status: "DRAFT", content: "", version: 0, revisionNote: "", updatedAt: "" },
          storyboard: { status: "DRAFT", content: "", version: 0, revisionNote: "", updatedAt: "" },
          prompt: { status: "DRAFT", content: "", version: 0, revisionNote: "", updatedAt: "" },
          qc: { status: "DRAFT", content: "", version: 0, revisionNote: "", updatedAt: "" }
        },
        versions: []
      };
    }
    return proj.epWork[code];
  }

  function isStageFilled(st) {
    return !!(st && String(st.content || "").trim().length >= 5);
  }

  function countFilledApprovedStages(work) {
    const core = ["concept", "script", "storyboard", "prompt"];
    const approvedFilled = core.filter((id) => {
      const st = work.stages?.[id];
      return isStageFilled(st) && ["APPROVED", "LOCKED", "COMPLETED"].includes(st.status);
    }).length;
    const anyFilled = STAGES.filter((s) => isStageFilled(work.stages?.[s.id])).length;
    const approvedAll = STAGES.filter((s) => {
      const st = work.stages?.[s.id];
      return isStageFilled(st) && ["APPROVED", "LOCKED", "COMPLETED"].includes(st.status);
    }).length;
    return { approvedFilled, anyFilled, approvedAll };
  }

  function computeOverallStatus(work) {
    const stageIds = STAGES.map((s) => s.id);
    const statuses = stageIds.map((id) => work.stages[id]?.status || "DRAFT");
    const coreIds = ["concept", "script", "storyboard", "prompt"];
    if (work.stages.qc?.status === "COMPLETED" && coreIds.every((id) => isStageFilled(work.stages[id]))) {
      return "COMPLETED";
    }
    if (statuses.some((s) => s === "REVISION_REQUIRED")) return "REVISION_REQUIRED";
    if (stageIds.some((id) => work.stages[id]?.status === "AWAITING_APPROVAL" && isStageFilled(work.stages[id]))) {
      return "AWAITING_APPROVAL";
    }
    // Episode is APPROVED only when all 4 core stages have real content AND are approved/locked/completed
    const coreApproved = coreIds.every((id) => {
      const st = work.stages[id];
      return isStageFilled(st) && ["APPROVED", "LOCKED", "COMPLETED"].includes(st.status);
    });
    if (coreApproved) return "APPROVED";
    // Any stage filled or partially approved => IN_PROGRESS
    const anyProgress = stageIds.some((id) => isStageFilled(work.stages[id]));
    if (anyProgress) return "IN_PROGRESS";
    return "DRAFT";
  }

  // ===== Master List Verbatim Parser & Validator =====
  function parseMasterListText(rawText, expectedPrefix = "ORPS", expectedTotal = 100) {
    const lines = String(rawText || "").split(/\r?\n/);
    const items = [];
    const categories = {};
    const errors = [];
    let curCat = "";

    for (let i = 0; i < lines.length; i++) {
      const line = lines[i].trim();
      if (!line) continue;
      if (/^Kode\s+Judul/i.test(line) || /^MASTER LIST/i.test(line) || /^TKS STUDIO/i.test(line) || /^USULAN/i.test(line) || /^MENUNGGU/i.test(line)) {
        continue;
      }
      const catMatch = line.match(/^([A-Z])\.\s*(.+)$/);
      if (catMatch) {
        curCat = catMatch[1];
        categories[curCat] = line;
        continue;
      }
      let parts = null;
      if (line.includes("\t")) {
        parts = line.split(/\t+/).map((s) => s.trim()).filter(Boolean);
      } else if (line.includes("|")) {
        parts = line.split("|").map((s) => s.trim()).filter(Boolean);
      } else if (line.includes(",")) {
        // Basic CSV support handling quoted commas
        const mCsv = line.match(/^([^,]+),\s*(?:"([^"]*)"|([^,]*)),\s*(?:"([^"]*)"|(.*))$/);
        if (mCsv) parts = [mCsv[1].trim(), (mCsv[2] ?? mCsv[3] ?? "").trim(), (mCsv[4] ?? mCsv[5] ?? "").trim()];
      }
      if (parts && parts.length >= 3 && /^[A-Z]{2,8}\d{2,4}$/i.test(parts[0])) {
        items.push({
          code: parts[0].toUpperCase(),
          title: parts[1],
          message: parts.slice(2).join(" "),
          categoryCode: curCat || "A"
        });
      }
    }

    // Try JSON array fallback if no tabular lines matched
    if (!items.length && String(rawText || "").trim().startsWith("[")) {
      try {
        const parsed = JSON.parse(rawText);
        if (Array.isArray(parsed)) {
          parsed.forEach((row) => {
            if (row && row.code && row.title) {
              items.push({
                code: String(row.code).toUpperCase().trim(),
                title: String(row.title).trim(),
                message: String(row.message || "").trim(),
                categoryCode: String(row.categoryCode || "A").trim()
              });
            }
          });
        }
      } catch (err) {
        errors.push("Format JSON tidak valid: " + (err.message || err));
      }
    }

    const seen = new Set();
    const duplicates = [];
    const blankFields = [];
    items.forEach((it) => {
      if (seen.has(it.code)) duplicates.push(it.code);
      seen.add(it.code);
      if (!it.title || !it.message) blankFields.push(it.code);
    });

    const missing = [];
    if (expectedPrefix && expectedTotal > 0 && items.length > 0) {
      const pfx = expectedPrefix.toUpperCase();
      for (let n = 1; n <= expectedTotal; n++) {
        const c = pfx + String(n).padStart(3, "0");
        if (!seen.has(c)) missing.push(c);
      }
    }

    return {
      items,
      categories,
      count: items.length,
      duplicates,
      blankFields,
      missing,
      errors,
      valid: items.length > 0 && duplicates.length === 0 && blankFields.length === 0 && errors.length === 0
    };
  }

  // ===== 0-Token Continuity Engine & 10-Second Lip-Sync Estimator =====
  function countWords(text) {
    const cleaned = String(text || "")
      .replace(/\[[^\]]*\]/g, " ")
      .replace(/\([^)]*\)/g, " ")
      .replace(/^[A-Z]{2,12}\s*:/gm, " ")
      .replace(/[^\p{L}\p{N}'-]+/gu, " ")
      .trim();
    if (!cleaned) return 0;
    return cleaned.split(/\s+/).filter(Boolean).length;
  }

  function estimateDialogueTiming(scriptText, durationSec = 10) {
    const words = countWords(scriptText);
    const dur = Math.max(3, Number(durationSec) || 10);
    const minWords = Math.round(dur * 1.4);
    const idealMax = Math.round(dur * 2.6);
    const hardMax = Math.round(dur * 3.0);
    const estSec = words === 0 ? 0 : +(words / 2.35).toFixed(1);
    let level = "ok";
    let message = `Pas untuk ${dur} detik (${words} kata ≈ ${estSec} dtk bicara natural + jeda komedi).`;
    if (words === 0) {
      level = "muted";
      message = "Belum ada dialog untuk dihitung durasinya.";
    } else if (words < minWords) {
      level = "warn";
      message = `Agak pendek (${words} kata ≈ ${estSec} dtk). Pastikan jeda visual cukup untuk mengisi ${dur} detik.`;
    } else if (words > hardMax) {
      level = "bad";
      message = `Terlalu panjang! (${words} kata ≈ ${estSec} dtk). Risiko cepat/terpotong di video ${dur} dtk — pangkas ke ≤ ${idealMax} kata.`;
    } else if (words > idealMax) {
      level = "warn";
      message = `Cukup padat (${words} kata ≈ ${estSec} dtk). Hati-hati lip-sync & jeda punchline ${dur} detik.`;
    }
    return { words, estSec, durationSec: dur, minWords, idealMax, hardMax, level, message };
  }

  function runContinuityCheck(proj, ep, work) {
    const checks = [];
    const combinedText = [
      work.stages.concept?.content || "",
      work.stages.script?.content || "",
      work.stages.storyboard?.content || "",
      work.stages.prompt?.content || ""
    ].join("\n").toLowerCase();
    const promptText = (work.stages.prompt?.content || "").toLowerCase();
    const scriptText = work.stages.script?.content || "";

    // 1. Character presence & wardrobe lock
    (proj.characters || []).forEach((ch) => {
      const nameHit = combinedText.includes(String(ch.name || "").toLowerCase());
      const codeHit = promptText.includes(String(ch.code || "").toLowerCase());
      checks.push({
        level: nameHit ? "ok" : "warn",
        label: `Karakter ${ch.code} (${ch.name})`,
        detail: nameHit
          ? (codeHit ? "Muncul di episode & kode tercantum di prompt." : "Nama muncul; disarankan cantumkan kode " + ch.code + " di prompt visual.")
          : "Belum muncul di draf episode ini."
      });
      if (Array.isArray(ch.wardrobeKeywords) && ch.wardrobeKeywords.length && promptText.trim()) {
        const missingKw = ch.wardrobeKeywords.filter((kw) => !promptText.includes(String(kw).toLowerCase()));
        checks.push({
          level: missingKw.length === 0 ? "ok" : "warn",
          label: `Wardrobe Lock ${ch.name}`,
          detail: missingKw.length === 0
            ? `Kata kunci kostum lengkap (${ch.wardrobeKeywords.join(", ")}).`
            : `Prompt visual belum menyebut kostum: ${missingKw.join(", ")}.`
        });
      }
    });

    // 2. Duration / Lip-Sync
    const timing = estimateDialogueTiming(scriptText, proj.productionSpec?.durationSec || 10);
    if (scriptText.trim()) {
      checks.push({
        level: timing.level === "bad" ? "bad" : timing.level === "warn" ? "warn" : "ok",
        label: `Timing Lip-Sync (${timing.durationSec}s)`,
        detail: timing.message
      });
    }

    // 3. Dalil verification
    if (work.dalilStatus === "NEEDS_CHECK") {
      checks.push({
        level: "bad",
        label: "Verifikasi Dalil",
        detail: "Masih berstatus PERLU CEK SUMBER. Tidak boleh ditandai COMPLETED sebelum diverifikasi atau diubah ke Tanpa Dalil."
      });
    } else if (work.dalilStatus === "VERIFIED") {
      checks.push({
        level: String(work.dalilCitation || "").trim() ? "ok" : "warn",
        label: "Verifikasi Dalil",
        detail: String(work.dalilCitation || "").trim()
          ? `Terverifikasi: ${work.dalilCitation}`
          : "Status Terverifikasi tetapi kolom sumber (QS/Hadis) masih kosong."
      });
    } else {
      checks.push({
        level: "ok",
        label: "Verifikasi Dalil",
        detail: "Tanpa dalil eksplisit — pesan moral umum."
      });
    }

    // 4. Master List message alignment
    checks.push({
      level: ep && ep.message ? "ok" : "bad",
      label: "Pesan Utama Master List",
      detail: ep && ep.message ? `Terkait: "${ep.message}"` : "Pesan utama kosong!"
    });

    // 5. Forbidden keywords heuristic (simple safety net)
    const badWords = ["menghina agama", "olok-olok shalat", "hadis karangan"];
    const hitBad = badWords.find((w) => combinedText.includes(w));
    if (hitBad) {
      checks.push({
        level: "bad",
        label: "Aturan Larangan Konten",
        detail: `Terdeteksi frasa berisiko: "${hitBad}". Harap tinjau ulang.`
      });
    }

    // 6. Aspect ratio note in prompt
    if (promptText.trim()) {
      const hasRatio = /9:16|1080x1920|1080×1920|vertical/.test(promptText);
      checks.push({
        level: hasRatio ? "ok" : "warn",
        label: "Standar Rasio 9:16",
        detail: hasRatio ? "Format vertikal 9:16 tercantum di prompt." : "Tambahkan '9:16' / 'vertical' pada prompt visual."
      });
    }

    const errors = checks.filter((c) => c.level === "bad").length;
    const warns = checks.filter((c) => c.level === "warn").length;
    return { checks, errors, warns, timing };
  }

  // ===== Simple Line Diff (Zero Dependency, Fast) =====
  function diffLines(oldText, newText) {
    const a = String(oldText || "").split(/\r?\n/);
    const b = String(newText || "").split(/\r?\n/);
    const maxLen = Math.max(a.length, b.length);
    const out = [];
    for (let i = 0; i < maxLen; i++) {
      const la = a[i];
      const lb = b[i];
      if (la === lb) {
        if (la !== undefined) out.push({ kind: "same", text: la });
      } else {
        if (la !== undefined) out.push({ kind: "del", text: la });
        if (lb !== undefined) out.push({ kind: "add", text: lb });
      }
    }
    return out;
  }

  // ===== Gatekeeper Rules (AI Never Self-Approves, Never Skips Checkpoint, Never Approves Empty) =====
  function canEnterStage(work, stageId) {
    const idx = STAGES.findIndex((s) => s.id === stageId);
    if (idx <= 0) return { ok: true, reason: "" };
    const prev = STAGES[idx - 1];
    const prevStage = work.stages[prev.id];
    const prevStatus = prevStage?.status || "DRAFT";
    if (["APPROVED", "LOCKED", "COMPLETED"].includes(prevStatus) && isStageFilled(prevStage)) {
      return { ok: true, reason: "" };
    }
    if (["APPROVED", "LOCKED", "COMPLETED"].includes(prevStatus) && !isStageFilled(prevStage)) {
      return {
        ok: false,
        reason: `Tahap "${prev.label}" masih kosong (status lama tanpa isi). Isi dulu dengan '✨ Buat dengan AI' atau '📋 Template Starter'.`
      };
    }
    return {
      ok: false,
      reason: `Tahap "${prev.label}" masih ${STATUS_META[prevStatus]?.label || prevStatus}. Isi, simpan, lalu setujui dulu sebelum lanjut ke "${STAGES[idx].label}".`
    };
  }

  function saveStageVersion(proj, work, stageId, content, note = "") {
    const st = work.stages[stageId];
    if (!st) return false;
    if (st.status === "LOCKED") {
      toast("Tahap ini LOCKED. Klik 'Buka Kunci' dulu jika ingin merevisi.");
      return false;
    }
    const nextVer = (st.version || 0) + 1;
    st.content = String(content || "");
    st.version = nextVer;
    st.updatedAt = nowIso();
    if (st.status === "REVISION_REQUIRED" || st.status === "DRAFT") {
      st.status = "DRAFT";
    }
    work.versions.unshift({
      id: uid("ver"),
      stageId,
      version: nextVer,
      at: st.updatedAt,
      note: note || `Simpan versi v${nextVer}`,
      status: st.status,
      content: st.content
    });
    if (work.versions.length > 80) work.versions.length = 80;
    work.overallStatus = computeOverallStatus(work);
    proj.updatedAt = nowIso();
    addAudit("SAVE_VERSION", `${work.code} / ${stageId} v${nextVer}`, note || "");
    scheduleSave();
    return true;
  }

  function setStageStatus(proj, work, stageId, nextStatus, note = "") {
    const st = work.stages[stageId];
    if (!st) return false;
    // Guard anti-kosong: blokir Ajukan / Setujui / Kunci / Completed jika isi tahap masih kosong!
    if (["AWAITING_APPROVAL", "APPROVED", "LOCKED", "COMPLETED"].includes(nextStatus)) {
      const minLen = stageId === "qc" ? 0 : 5;
      if (minLen > 0 && String(st.content || "").trim().length < minLen) {
        toast("⚠ Isi tahap masih kosong! Klik '✨ Buat dengan AI' atau '📋 Template Starter' dulu sebelum menyetujui.");
        return false;
      }
    }
    if (nextStatus === "COMPLETED") {
      const coreIds = ["concept", "script", "storyboard", "prompt"];
      const missingCore = coreIds.filter((id) => !isStageFilled(work.stages[id]));
      if (missingCore.length) {
        toast(`Tidak bisa COMPLETED: tahap belum terisi (${missingCore.join(", ")}).`);
        return false;
      }
      if (work.dalilStatus === "NEEDS_CHECK") {
        toast("Tidak bisa COMPLETED: status Dalil masih 'Perlu Cek Sumber'!");
        return false;
      }
      const checkedCount = QC_ITEMS.filter((q) => !!work.qcChecks[q.id]).length;
      if (stageId === "qc" && checkedCount < QC_ITEMS.length) {
        toast(`Lengkapi checklist QC dulu (${checkedCount}/${QC_ITEMS.length}).`);
        return false;
      }
    }
    const prev = st.status;
    st.status = nextStatus;
    st.updatedAt = nowIso();
    if (nextStatus === "REVISION_REQUIRED") {
      st.revisionNote = note || "Revisi diminta pengguna";
    }
    work.overallStatus = computeOverallStatus(work);
    proj.updatedAt = nowIso();
    addAudit("STATUS_CHANGE", `${work.code} / ${stageId}`, `${prev} → ${nextStatus}${note ? " (" + note + ")" : ""}`);
    scheduleSave();
    return true;
  }

  // ===== 0-Token Starter Template & AI Drafting Helpers =====
  function buildStarterTemplate(proj, ep, work, stageId) {
    const ch1 = proj.characters?.[0];
    const ch2 = proj.characters?.[1];
    const n1 = ch1 ? ch1.name : "Hasan";
    const n2 = ch2 ? ch2.name : "Fikri";
    const c1 = ch1 ? `${ch1.code} ${ch1.name} (${ch1.wardrobeLock || "koko olive"})` : "Tokoh 1";
    const c2 = ch2 ? `${ch2.code} ${ch2.name} (${ch2.wardrobeLock || "koko navy"})` : "Tokoh 2";
    const loc = proj.worldBible?.locations?.[0] || "teras kayu sederhana / warung kopi pagi";
    const dur = proj.productionSpec?.durationSec || 10;
    const ratio = proj.productionSpec?.aspectRatio || "9:16";

    if (stageId === "concept") {
      return [
        `Premis (${ep.code} — ${ep.title}):`,
        `Di ${loc}, ${n1} dengan semangat polos membenarkan kebiasaan kecilnya terkait "${ep.title}". ${n2} menanggapi tenang (deadpan) dengan satu pengingat tajam yang langsung kena.`,
        `Hook 0–2 dtk: Close-up ${n1} melempar alasan lucu yang relate dengan penonton.`,
        `Payoff: Penonton tersenyum lalu tersadar pesan inti: "${ep.message}".`
      ].join("\n");
    }
    if (stageId === "script") {
      return [
        `${n1.toUpperCase()}: "Niatku sudah mantap berubah, cuma ya… mulai besok saja biar tenang."`,
        `${n2.toUpperCase()}: "Kalau niat tanpa mulai hari ini, itu bukan rencana—cuma wacana."`,
        `[Pesan inti: ${ep.message} • Edit kalimat agar pas 14–26 kata untuk ${dur} dtk]`
      ].join("\n");
    }
    if (stageId === "storyboard") {
      return [
        `Format: ${ratio} Vertikal • Durasi: ${dur} detik • Lokasi: ${loc}`,
        `0–2s (Hook): Medium close-up ${n1} tersenyum polos, gerak tangan spontan.`,
        `2–5s (Setup): Two-shot ${n1} & ${n2}, ${n1} antusias menjelaskan alasannya.`,
        `5–8s (Punchline): Cut ke ${n2} ekspresi tenang deadpan, jeda 0.3s lalu membalas.`,
        `8–10s (Closing): Reaksi ${n1} terdiam lalu nyengir sadar. Ruang bawah bersih untuk subtitle.`
      ].join("\n");
    }
    if (stageId === "prompt") {
      return [
        `Vertical ${ratio}, 1080x1920, ${dur}-second natural cinematic Indonesian comedy.`,
        `Setting: ${loc}, warm morning soft daylight, shallow depth of field.`,
        `Characters: ${c1} speaking spontaneously with naive smile; ${c2} calm deadpan face speaking steady medium-low.`,
        `Action (0–${dur}s): ${ep.title}. Natural lip-sync to Indonesian dialogue. Clean lower-third space for subtitles. No outfit changes, no watermarks, no slapstick.`,
        `Core Message: ${ep.message}`
      ].join("\n");
    }
    return `Catatan QC ${ep.code}: Cek konsistensi kostum, lip-sync ~${dur} dtk, dalil/adab aman, dan pesan "${ep.message}" tersampaikan natural.`;
  }

  function buildAiPromptForStage(proj, ep, work, stageId) {
    const canon = (proj.characters || []).map((c) => `- ${c.code} ${c.name} (${c.age}, ${c.role}): ${c.traits}. Kostum terkunci: ${c.wardrobeLock}. Suara: ${c.voiceProfile}. Larangan: ${c.doNotRules}`).join("\n");
    const wb = proj.worldBible || {};
    const dur = proj.productionSpec?.durationSec || 10;
    const ratio = proj.productionSpec?.aspectRatio || "9:16";
    const rules = (proj.masterPromptRules || []).map((r) => `- ${r}`).join("\n");
    const sysText = [
      `Anda adalah Showrunner & Penulis Skenario Senior TKS Studio untuk serial "${proj.name}" (${proj.code}).`,
      `Patuhi penuh Master List, Character Bible, dan World Bible berikut tanpa mengubah pesan utama atau mengarang dalil/ayat/hadis.`,
      `Tulis langsung hasil siap pakai dalam format rapi tanpa pembukaan basa-basi ("Berikut adalah..." dilarang).`,
      rules ? `Prinsip Master Prompt:\n${rules}` : ""
    ].filter(Boolean).join("\n\n");

    const ctx = [
      `EPISODE: ${ep.code} — ${ep.title}`,
      `PESAN UTAMA (WAJIB DIJAGA VERBATIM): ${ep.message}`,
      `SPESIFIKASI: Durasi ${dur} detik, Rasio ${ratio}`,
      canon ? `CHARACTER BIBLE TERKUNCI:\n${canon}` : "",
      wb.locations?.length ? `LOKASI TETAP: ${wb.locations.join("; ")}` : "",
      wb.comedyRules ? `ATURAN KOMEDI: ${wb.comedyRules}` : "",
      wb.forbiddenRules?.length ? `LARANGAN: ${wb.forbiddenRules.join("; ")}` : "",
      work.stages.concept?.content ? `KONSEP (v${work.stages.concept.version}):\n${work.stages.concept.content}` : "",
      work.stages.script?.content ? `NASKAH DIALOG (v${work.stages.script.version}):\n${work.stages.script.content}` : "",
      work.stages.storyboard?.content ? `STORYBOARD (v${work.stages.storyboard.version}):\n${work.stages.storyboard.content}` : ""
    ].filter(Boolean).join("\n\n");

    const tasks = {
      concept: `Susun TAHAP 1: KONSEP & HOOK untuk ${ep.code} (Bahasa Indonesia, singkat tajam): 1) Situasi sehari-hari yang sangat relatable, 2) Hook 0–2 detik, 3) Alur setup → twist/punchline → pesan inti "${ep.message}". Maks 120 kata.`,
      script: `Susun TAHAP 2: NASKAH DIALOG untuk ${ep.code} (Bahasa Indonesia natural seperti obrolan dua sahabat). WAJIB total 14–26 kata dialog saja agar pas lip-sync ${dur} detik! Format per baris: NAMA: "dialog". Akhiri dengan 1 baris singkat arahan jeda/ekspresi.`,
      storyboard: `Susun TAHAP 3: STORYBOARD ${ratio} (${dur} detik) untuk ${ep.code} dibagi 4 beat: 0–2s (Hook), 2–5s (Setup), 5–8s (Punchline), 8–${dur}s (Closing). Cantumkan framing vertikal, ekspresi, gestur, lokasi, dan ruang aman subtitle bawah.`,
      prompt: `Susun TAHAP 4: PROMPT VIDEO SIAP PAKAI (Bahasa Inggris untuk Google Flow Omni Flash, lalu 2 baris Arahan Suara Bahasa Indonesia di bawah). WAJIB sebut rasio ${ratio}/vertical, durasi ${dur}-second, kode karakter & kata kunci kostum persis dari Character Bible, lip-sync dialog Indonesia, tanpa teks watermark, tanpa ganti kostum.`,
      qc: `Susun catatan ringkas TAHAP 5: EVALUASI QC untuk ${ep.code}. Nilai kekuatan hook, naturalitas humor, kesesuaian pesan utama "${ep.message}", risiko lip-sync ${dur}s, dan saran final 1–2 kalimat. Jangan mengarang dalil.`
    };

    return { sysText, userPrompt: `${ctx}\n\nTUGAS ANDA:\n${tasks[stageId] || tasks.concept}` };
  }

  async function generateStageWithAI(proj, ep, work, stageId, opts = {}) {
    const bridge = window.TKS_GOV_BRIDGE;
    if (!bridge || typeof bridge.generateText !== "function") {
      toast("Bridge AI belum siap. Muat ulang halaman (Ctrl+Shift+R).");
      return false;
    }
    if (work.stages[stageId]?.status === "LOCKED") {
      toast("Tahap ini LOCKED. Buka kunci dulu untuk membuat draf AI baru.");
      return false;
    }
    const t0 = Date.now();
    aiBusyStage = stageId;
    aiBusyMsg = `Menyusun ${STAGES.find((s) => s.id === stageId)?.label || stageId} dengan AI...`;
    if (!opts.silentRender) renderModalContent();
    try {
      const { sysText, userPrompt } = buildAiPromptForStage(proj, ep, work, stageId);
      const res = await bridge.generateText({ sysText, userPrompt, taskTier: "AUTO" });
      const text = String(res?.text || "").trim();
      if (!text) throw new Error("Respons AI kosong.");
      const prov = res?.provider || "AI";
      recordUsage(prov, res?.usedModel || "", true, Date.now() - t0, `${ep.code}/${stageId}`);
      saveStageVersion(proj, work, stageId, text, `Draf AI (${prov})`);
      // Set to AWAITING_APPROVAL (AI NEVER self-approves!)
      work.stages[stageId].status = "AWAITING_APPROVAL";
      work.overallStatus = computeOverallStatus(work);
      saveNow();
      if (!opts.silentToast) toast(`✓ Draf AI (${prov}) siap di "${STAGES.find((s) => s.id === stageId)?.label}" — tinjau lalu klik Setujui!`);
      return true;
    } catch (err) {
      recordUsage("AI_ERROR", "", false, Date.now() - t0, String(err?.message || err));
      toast(`⚠ Gagal buat dengan AI: ${String(err?.message || err).slice(0, 90)}`);
      return false;
    } finally {
      if (!opts.keepBusy) {
        aiBusyStage = "";
        aiBusyMsg = "";
      }
      if (!opts.silentRender) renderModalContent();
    }
  }

  async function generateAllCoreStagesWithAI(proj, ep, work) {
    const core = ["concept", "script", "storyboard", "prompt"];
    let done = 0;
    for (const sid of core) {
      const st = work.stages[sid];
      if (st?.status === "LOCKED" || isStageFilled(st)) continue;
      aiBusyStage = "ALL";
      aiBusyMsg = `Paket AI: menyusun ${STAGES.find((s) => s.id === sid)?.num}/4 (${STAGES.find((s) => s.id === sid)?.label})...`;
      renderModalContent();
      const ok = await generateStageWithAI(proj, ep, work, sid, { silentRender: true, silentToast: true, keepBusy: true });
      if (!ok) break;
      done++;
    }
    aiBusyStage = "";
    aiBusyMsg = "";
    renderModalContent();
    if (done > 0) {
      toast(`🎉 ${done} tahap berhasil dibuat AI (status AWAITING APPROVAL). Silakan tinjau & Setujui!`);
    } else {
      toast("Semua tahap 1–4 sudah terisi (atau terkunci). Gunakan tombol AI per tahap untuk membuat versi baru.");
    }
  }

  // ===== 11-Part Production Report Generator =====
  function buildProductionReport(proj, ep, work) {
    const cont = runContinuityCheck(proj, ep, work);
    const qcDone = QC_ITEMS.filter((q) => !!work.qcChecks[q.id]).length;
    const catName = proj.categories?.[ep.categoryCode] || ep.categoryCode || "-";
    return [
      `# LAPORAN PRODUKSI — ${proj.code} (${proj.name})`,
      `Versi Engine: ${getGovVersion()} | Status Episode: ${work.overallStatus}`,
      ``,
      `## 1. Kode & Judul Episode`,
      `${ep.code} — ${ep.title}`,
      `Kategori: ${catName}`,
      ``,
      `## 2. Pesan Utama (Verbatim Master List)`,
      `${ep.message}`,
      ``,
      `## 3. Konsep Kreatif (${work.stages.concept.status} • v${work.stages.concept.version})`,
      work.stages.concept.content || "(Belum diisi)",
      ``,
      `## 4. Verifikasi Riset / Dalil`,
      `Status: ${work.dalilStatus}${work.dalilCitation ? " | Sumber: " + work.dalilCitation : ""}`,
      ``,
      `## 5. Storyboard 9:16 (${work.stages.storyboard.status} • v${work.stages.storyboard.version})`,
      work.stages.storyboard.content || "(Belum diisi)",
      ``,
      `## 6. Naskah Dialog (${work.stages.script.status} • v${work.stages.script.version})`,
      work.stages.script.content || "(Belum diisi)",
      `Estimasi Lip-Sync: ${cont.timing.message}`,
      ``,
      `## 7. Prompt Video Siap Pakai (${work.stages.prompt.status} • v${work.stages.prompt.version})`,
      work.stages.prompt.content || "(Belum diisi)",
      ``,
      `## 8. Arahan Suara`,
      work.voiceNotes || (proj.characters || []).map((c) => `${c.code} ${c.name}: ${c.voiceProfile}`).join("\n"),
      ``,
      `## 9. Catatan Continuity (Otomatis 0-Token)`,
      ...cont.checks.map((c) => `- [${c.level.toUpperCase()}] ${c.label}: ${c.detail}`),
      ``,
      `## 10. Quality Control (${qcDone}/${QC_ITEMS.length})`,
      ...QC_ITEMS.map((q) => `- [${work.qcChecks[q.id] ? "x" : " "}] ${q.label}`),
      work.stages.qc.content ? `\nCatatan QC:\n${work.stages.qc.content}` : "",
      ``,
      `## 11. Materi Publikasi (YouTube Shorts)`,
      `Judul: ${work.publishPack?.ytTitle || "-"}`,
      `Deskripsi: ${work.publishPack?.ytDesc || "-"}`,
      `Hashtag/Tag: ${work.publishPack?.tags || "-"}`,
      `Pinned Comment: ${work.publishPack?.pinnedComment || "-"}`,
      `URL Tayang: ${work.publishPack?.url || "-"}`
    ].join("\n");
  }

  function downloadText(filename, text, mime = "text/plain;charset=utf-8") {
    try {
      const blob = new Blob([text], { type: mime });
      const url = URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      a.download = filename;
      document.body.appendChild(a);
      a.click();
      setTimeout(() => { URL.revokeObjectURL(url); a.remove(); }, 250);
    } catch (e) {
      toast("Gagal mengunduh file: " + (e.message || e));
    }
  }

  function copyText(text, okMsg = "Disalin ke clipboard!") {
    if (navigator.clipboard && navigator.clipboard.writeText) {
      navigator.clipboard.writeText(text).then(() => toast(okMsg)).catch(() => toast("Gagal menyalin."));
    } else {
      toast("Clipboard tidak tersedia di browser ini.");
    }
  }

  function sendEpisodeToVideoStudio(proj, ep, work, mode = "SINGLE", autoGenerate = false) {
    const bridge = window.TKS_GOV_BRIDGE;
    if (bridge && typeof bridge.launchToVideoStudio === "function") {
      bridge.launchToVideoStudio({ project: proj, episode: ep, work, mode, autoGenerate, syncPreset: true });
      return;
    }
    toast("Bridge Video Studio belum siap. Tekan Ctrl+Shift+R lalu coba lagi.");
  }

  function sendEpisodeToMainStudio(proj, ep, work, targetTab = "script") {
    if (targetTab === "video") {
      sendEpisodeToVideoStudio(proj, ep, work, "SINGLE", autoGenOnLaunch);
      return;
    }
    const canon = (proj.characters || []).map((c) => `${c.code} ${c.name} (${c.age}, ${c.role}): ${c.wardrobeLock}; suara: ${c.voiceProfile}`).join("\n");
    const brief = [
      `[${proj.code} • ${ep.code}] ${ep.title}`,
      `Pesan utama (wajib dijaga verbatim): ${ep.message}`,
      `Standar: ${proj.productionSpec?.durationSec || 10} detik, ${proj.productionSpec?.aspectRatio || "9:16"}, ${proj.productionSpec?.visualStyle || ""}`,
      `Karakter Terkunci:\n${canon}`,
      work.stages.concept?.content ? `Konsep:\n${work.stages.concept.content}` : "",
      work.stages.script?.content ? `Naskah:\n${work.stages.script.content}` : ""
    ].filter(Boolean).join("\n\n");

    const bridge = window.TKS_GOV_BRIDGE;
    if (targetTab === "script" && bridge && typeof bridge.launchToNarasi === "function") {
      bridge.launchToNarasi(brief);
      return;
    }
    const scriptTopic = document.getElementById("scriptTopic") || document.getElementById("ideaTopic");
    if (targetTab === "idea") {
      const ideaTopic = document.getElementById("ideaTopic");
      if (ideaTopic) ideaTopic.value = `${ep.code} — ${ep.title}: ${ep.message}`;
    } else if (scriptTopic) {
      scriptTopic.value = brief;
    }

    const modal = document.getElementById("govStudioModal");
    if (modal) modal.classList.remove("open");
    const tabBtn = document.querySelector(`.tab-btn[data-tab="${targetTab}"]`);
    if (tabBtn) tabBtn.click();
    toast(`${ep.code} dikirim ke tab ${targetTab === "idea" ? "Ide" : "Narasi (Carousel)"}!`);
  }

  // ===== UI Helpers =====
  function statusBadge(status) {
    const m = STATUS_META[status] || STATUS_META.DRAFT;
    return el("span", { className: `gov-badge gov-st-${m.color}`, title: m.desc, text: m.label });
  }

  function stageDotsEl(work) {
    return el("span", { className: "gov-dots", title: "Progres 5 tahap: Konsep • Naskah • Storyboard • Prompt • QC" },
      ...STAGES.map((s) => {
        const st = work.stages?.[s.id];
        const filled = isStageFilled(st);
        let cls = "";
        if (filled) {
          cls = st.status === "COMPLETED" ? "done"
            : st.status === "LOCKED" ? "lock"
            : st.status === "APPROVED" ? "ok"
            : st.status === "AWAITING_APPROVAL" ? "warn"
            : st.status === "REVISION_REQUIRED" ? "bad"
            : "draft";
        } else if (st?.status === "APPROVED" || st?.status === "LOCKED") {
          cls = "warn";
        }
        return el("span", { className: `gov-dot ${cls}`, title: `${s.num}. ${s.label}: ${filled ? (st?.status || "DRAFT") : "KOSONG"}` });
      })
    );
  }

  function renderModalContent() {
    const body = document.getElementById("govModalBody");
    const projSel = document.getElementById("govProjectSelect");
    const lockPill = document.getElementById("govHeaderStats");
    const verBadge = document.getElementById("govVersionBadge");
    if (verBadge) verBadge.textContent = `TKS Governance • ${getGovVersion()}`;
    if (!body) return;

    const proj = getActiveProject();
    if (projSel) {
      projSel.replaceChildren(...state.projects.map((p) => {
        const opt = el("option", { value: p.id, text: `${p.code} — ${p.name} (${p.episodes?.length || 0} Ep)` });
        if (proj && p.id === proj.id) opt.selected = true;
        return opt;
      }));
    }

    if (lockPill && proj) {
      const doneCnt = (proj.episodes || []).filter((e) => computeOverallStatus(ensureEpWork(proj, e.code)) === "COMPLETED").length;
      const inProgCnt = (proj.episodes || []).filter((e) => ["IN_PROGRESS", "AWAITING_APPROVAL", "APPROVED"].includes(computeOverallStatus(ensureEpWork(proj, e.code)))).length;
      lockPill.textContent = `${proj.masterListLocked ? "🔒 Master Locked" : "⏳ Menunggu Acc"} • ${doneCnt}/${proj.episodes?.length || 0} Selesai${inProgCnt ? ` • ${inProgCnt} Aktif` : ""}`;
    }

    document.querySelectorAll(".gov-tab-btn").forEach((b) => {
      b.classList.toggle("active", b.getAttribute("data-gov-tab") === activeTab);
    });

    if (!proj) {
      body.replaceChildren(el("div", { className: "gov-card", text: "Belum ada proyek." }));
      return;
    }

    if (activeTab === "master") body.replaceChildren(renderMasterTab(proj));
    else if (activeTab === "bible") body.replaceChildren(renderBibleTab(proj));
    else if (activeTab === "episode") body.replaceChildren(renderEpisodeTab(proj));
    else if (activeTab === "library") body.replaceChildren(renderLibraryTab(proj));
    else if (activeTab === "audit") body.replaceChildren(renderAuditTab(proj));
    else body.replaceChildren(renderGuideTab());
  }

  // ---- TAB 1: MASTER LIST (100 Ep) ----
  function renderMasterTab(proj) {
    const wrap = el("div", { className: "gov-stack" });

    // Lock status banner
    const banner = el("div", { className: `gov-banner ${proj.masterListLocked ? "ok" : "warn"}` },
      el("div", { style: "min-width:0;flex:1" },
        el("strong", {
          text: proj.masterListLocked
            ? `🔒 Master List ${proj.code} TERKUNCI (${proj.episodes.length} Ep)`
            : `⏳ Master List ${proj.masterListVersion} — MENUNGGU PERSETUJUAN ANDA`
        }),
        el("div", {
          className: "gov-sub",
          text: proj.masterListLocked
            ? "Seluruh kode, judul, urutan & pesan utama dilindungi mode baca-saja. Ubah hanya dengan mengetik BUKA KUNCI."
            : "Seluruh 100 episode (ORPS001–ORPS100) sudah dimuat apa adanya (verbatim) dari file lampiran Anda. Silakan tinjau, lalu klik Setujui & Kunci."
        })
      ),
      proj.masterListLocked
        ? el("button", {
            className: "btn-outline gov-btn-sm",
            type: "button",
            text: "🔓 Buka Kunci",
            onClick: () => {
              const typed = prompt("Ketik persis: BUKA KUNCI untuk membuka proteksi Master List:");
              if (typed !== "BUKA KUNCI") { toast("Dibatalkan — Master List tetap terkunci."); return; }
              proj.masterListLocked = false;
              proj.masterListStatus = "DRAFT";
              addAudit("UNLOCK_MASTER", proj.code, "Dibuka manual oleh pengguna");
              scheduleSave();
              renderModalContent();
              toast("Master List dibuka sementara. Jangan lupa kunci kembali!");
            }
          })
        : el("button", {
            className: "btn-primary gov-btn-sm",
            style: "width:auto",
            type: "button",
            text: "🔒 Setujui & Kunci Master List",
            onClick: () => {
              proj.masterListLocked = true;
              proj.masterListStatus = "LOCKED";
              addAudit("LOCK_MASTER", `${proj.code} (${proj.episodes.length} Ep)`, "Disetujui & dikunci oleh pengguna");
              saveNow();
              renderModalContent();
              toast("✓ Master List disetujui & terkunci aman!");
            }
          })
    );
    wrap.appendChild(banner);

    // Search & filter bar
    const catSelect = el("select", {
      className: "gov-input",
      style: "max-width:250px",
      "aria-label": "Filter Kategori",
      onChange: (e) => { masterFilterCat = e.target.value; renderModalContent(); }
    },
      el("option", { value: "ALL", text: "Semua Kategori (A–J)" }),
      ...Object.entries(proj.categories || {}).map(([k, v]) => {
        const o = el("option", { value: k, text: v });
        if (masterFilterCat === k) o.selected = true;
        return o;
      })
    );

    const stSelect = el("select", {
      className: "gov-input",
      style: "max-width:190px",
      "aria-label": "Filter Status",
      onChange: (e) => { masterFilterStatus = e.target.value; renderModalContent(); }
    },
      el("option", { value: "ALL", text: "Semua Status" }),
      ...Object.entries(STATUS_META).map(([k, v]) => {
        const o = el("option", { value: k, text: v.label });
        if (masterFilterStatus === k) o.selected = true;
        return o;
      })
    );

    const searchInp = el("input", {
      type: "search",
      className: "gov-input",
      style: "flex:1;min-width:180px",
      placeholder: "Cari kode (ORPS042), judul, atau pesan utama...",
      value: masterSearch,
      onInput: (e) => {
        masterSearch = e.target.value;
        renderMasterRows(proj, tableWrap);
      }
    });

    wrap.appendChild(el("div", { className: "gov-row-wrap" }, searchInp, catSelect, stSelect));

    const tableWrap = el("div", { className: "gov-list-scroll" });
    renderMasterRows(proj, tableWrap);
    wrap.appendChild(tableWrap);

    // Collapsible Importer & Validator
    const importTA = el("textarea", {
      className: "gov-textarea",
      rows: 4,
      placeholder: "Tempel tabel TSV/CSV/pipe atau JSON Master List baru di sini...\nContoh: ORPS001\tJudul Episode\tPesan Utama"
    });
    const importResult = el("div", { className: "gov-sub" });
    const fileInp = el("input", {
      type: "file",
      accept: ".txt,.tsv,.csv,.json",
      className: "gov-input",
      style: "max-width:260px",
      onChange: async (e) => {
        const f = e.target.files?.[0];
        if (!f) return;
        importTA.value = await f.text();
      }
    });

    const importerDetails = el("details", { className: "quota-details" },
      el("summary", { text: "📥 Impor & Validasi Master List Verbatim (TXT / TSV / CSV / JSON)" }),
      el("div", { className: "gov-stack", style: "margin-top:8px" },
        el("div", { className: "gov-sub", text: "Otomatis memeriksa urutan kode lengkap (001–100), mendeteksi kode hilang/duplikat/kosong tanpa menebak isi." }),
        fileInp,
        importTA,
        el("div", { className: "gov-row-wrap" },
          el("button", {
            className: "btn-outline gov-btn-sm",
            type: "button",
            text: "🔍 Validasi Saja",
            onClick: () => {
              const r = parseMasterListText(importTA.value, proj.code || "ORPS", 100);
              importResult.textContent = r.valid
                ? `✓ Valid! Terdeteksi ${r.count} episode. Kode hilang: ${r.missing.length} (${r.missing.slice(0, 5).join(", ") || "tidak ada"}). Duplikat: ${r.duplicates.length}.`
                : `⚠ Ada masalah: ${r.count} episode terbaca, duplikat=${r.duplicates.join(",") || "0"}, kosong=${r.blankFields.join(",") || "0"}, error=${r.errors.join("; ") || "0"}.`;
            }
          }),
          el("button", {
            className: "btn-primary gov-btn-sm",
            style: "width:auto",
            type: "button",
            text: "Terapkan ke Proyek (Hanya Jika Tidak Locked)",
            onClick: () => {
              if (proj.masterListLocked) { toast("Master List sedang LOCKED! Buka kunci dulu di atas."); return; }
              const r = parseMasterListText(importTA.value, proj.code || "ORPS", 100);
              if (!r.valid) { toast("Validasi gagal — periksa kode duplikat/kolom kosong."); return; }
              proj.episodes = r.items;
              if (Object.keys(r.categories).length) proj.categories = r.categories;
              proj.episodes.forEach((ep) => ensureEpWork(proj, ep.code));
              proj.updatedAt = nowIso();
              addAudit("IMPORT_MASTER", proj.code, `${r.count} episode diimpor (hilang: ${r.missing.length})`);
              saveNow();
              renderModalContent();
              toast(`✓ ${r.count} episode berhasil diimpor!`);
            }
          })
        ),
        importResult
      )
    );
    wrap.appendChild(importerDetails);
    return wrap;
  }

  function renderMasterRows(proj, container) {
    const q = masterSearch.trim().toLowerCase();
    const rows = (proj.episodes || []).filter((ep) => {
      if (masterFilterCat !== "ALL" && ep.categoryCode !== masterFilterCat) return false;
      const st = proj.epWork?.[ep.code]?.overallStatus || "DRAFT";
      if (masterFilterStatus !== "ALL" && st !== masterFilterStatus) return false;
      if (!q) return true;
      return ep.code.toLowerCase().includes(q) || ep.title.toLowerCase().includes(q) || ep.message.toLowerCase().includes(q);
    });

    if (!rows.length) {
      container.replaceChildren(el("div", { className: "gov-empty", text: "Tidak ada episode yang cocok dengan pencarian/filter." }));
      return;
    }

    container.replaceChildren(...rows.map((ep) => {
      const work = ensureEpWork(proj, ep.code);
      const effStatus = computeOverallStatus(work);
      work.overallStatus = effStatus;
      const prog = countFilledApprovedStages(work);
      return el("div", { className: `gov-ep-row ${state.activeEpisodeCode === ep.code ? "selected" : ""}` },
        el("div", { className: "gov-ep-main" },
          el("div", { className: "gov-row-wrap", style: "gap:6px;align-items:center" },
            el("span", { className: "gov-code-pill", text: ep.code }),
            el("span", { className: "gov-cat-pill", text: ep.categoryCode || "-" }),
            statusBadge(effStatus),
            stageDotsEl(work),
            el("span", { className: "gov-sub", style: "font-size:11px", text: `${prog.anyFilled}/5 isi` })
          ),
          el("div", { className: "gov-ep-title", text: ep.title }),
          el("div", { className: "gov-ep-msg", text: ep.message })
        ),
        el("button", {
          className: "btn-outline gov-btn-sm",
          type: "button",
          text: "Kerjakan →",
          onClick: () => {
            state.activeEpisodeCode = ep.code;
            activeTab = "episode";
            scheduleSave();
            renderModalContent();
          }
        })
      );
    }));
  }

  // ---- TAB 2: CHARACTER BIBLE & WORLD BIBLE ----
  function renderBibleTab(proj) {
    const wrap = el("div", { className: "gov-stack" });

    wrap.appendChild(el("div", { className: "gov-section-head" },
      el("h3", { text: `👤 Character Bible (${proj.characters.length} Karakter)` }),
      el("button", {
        className: "btn-outline gov-btn-sm",
        type: "button",
        text: "📋 Salin Canon Karakter",
        onClick: () => {
          const txt = proj.characters.map((c) => `${c.code} — ${c.name} (${c.age} thn, ${c.role})\nSifat: ${c.traits}\nKostum: ${c.wardrobeLock}\nSuara: ${c.voiceProfile}\nLarangan: ${c.doNotRules}`).join("\n\n");
          copyText(txt, "Canon Karakter disalin!");
        }
      })
    ));

    proj.characters.forEach((ch) => {
      wrap.appendChild(el("div", { className: "gov-card" },
        el("div", { className: "gov-row-between" },
          el("div", { className: "gov-row-wrap", style: "gap:6px;align-items:center" },
            el("span", { className: "gov-code-pill", text: ch.code }),
            el("strong", { text: `${ch.name} (${ch.age} thn) — ${ch.role}` }),
            statusBadge(ch.locked ? "LOCKED" : "DRAFT")
          ),
          el("button", {
            className: "btn-outline gov-btn-sm",
            type: "button",
            text: ch.locked ? "🔓 Buka" : "🔒 Kunci",
            onClick: () => {
              if (ch.locked) {
                const typed = prompt(`Ketik BUKA KUNCI untuk membuka kunci karakter ${ch.code} (${ch.name}):`);
                if (typed !== "BUKA KUNCI") return;
              }
              ch.locked = !ch.locked;
              addAudit(ch.locked ? "LOCK_CHAR" : "UNLOCK_CHAR", `${ch.code} ${ch.name}`);
              scheduleSave();
              renderModalContent();
            }
          })
        ),
        el("div", { className: "gov-kv" }, el("b", { text: "Karakter: " }), el("span", { text: ch.traits })),
        el("div", { className: "gov-kv" }, el("b", { text: "Kostum Terkunci: " }), el("span", { text: ch.wardrobeLock })),
        el("div", { className: "gov-kv" }, el("b", { text: "Suara: " }), el("span", { text: ch.voiceProfile })),
        el("div", { className: "gov-kv gov-warn-txt" }, el("b", { text: "Larangan: " }), el("span", { text: ch.doNotRules }))
      ));
    });

    // World Bible editor
    const wb = proj.worldBible || { locations: [], recurringProps: [], visualRules: "", comedyRules: "", forbiddenRules: [] };
    const locTA = el("textarea", { className: "gov-textarea", rows: 3, disabled: !!wb.locked, value: (wb.locations || []).join("\n") });
    const propTA = el("textarea", { className: "gov-textarea", rows: 2, disabled: !!wb.locked, value: (wb.recurringProps || []).join("\n") });
    const visTA = el("textarea", { className: "gov-textarea", rows: 2, disabled: !!wb.locked, value: wb.visualRules || "" });
    const comTA = el("textarea", { className: "gov-textarea", rows: 2, disabled: !!wb.locked, value: wb.comedyRules || "" });
    const forbTA = el("textarea", { className: "gov-textarea", rows: 3, disabled: !!wb.locked, value: (wb.forbiddenRules || []).join("\n") });

    wrap.appendChild(el("div", { className: "gov-card" },
      el("div", { className: "gov-row-between" },
        el("div", { className: "gov-row-wrap", style: "gap:6px;align-items:center" },
          el("h3", { text: `🌍 World Bible (${wb.version || "V1.0"})` }),
          statusBadge(wb.locked ? "LOCKED" : "DRAFT")
        ),
        el("div", { className: "gov-row-wrap", style: "gap:6px" },
          el("button", {
            className: "btn-outline gov-btn-sm",
            type: "button",
            text: wb.locked ? "🔓 Buka" : "🔒 Kunci",
            onClick: () => {
              if (wb.locked && prompt("Ketik BUKA KUNCI untuk mengedit World Bible:") !== "BUKA KUNCI") return;
              wb.locked = !wb.locked;
              proj.worldBible = wb;
              addAudit(wb.locked ? "LOCK_WORLD" : "UNLOCK_WORLD", proj.code);
              scheduleSave();
              renderModalContent();
            }
          }),
          el("button", {
            className: "btn-primary gov-btn-sm",
            style: "width:auto",
            type: "button",
            disabled: !!wb.locked,
            text: "💾 Simpan World Bible",
            onClick: () => {
              proj.worldBible = {
                ...wb,
                locations: locTA.value.split(/\r?\n/).map((s) => s.trim()).filter(Boolean),
                recurringProps: propTA.value.split(/\r?\n/).map((s) => s.trim()).filter(Boolean),
                visualRules: visTA.value.trim(),
                comedyRules: comTA.value.trim(),
                forbiddenRules: forbTA.value.split(/\r?\n/).map((s) => s.trim()).filter(Boolean)
              };
              addAudit("SAVE_WORLD", proj.code);
              saveNow();
              toast("✓ World Bible disimpan!");
            }
          })
        )
      ),
      el("label", { className: "label", text: "Lokasi Tetap (1 baris = 1 lokasi)" }), locTA,
      el("label", { className: "label", text: "Properti Berulang (1 baris = 1 properti)" }), propTA,
      el("label", { className: "label", text: "Aturan Visual" }), visTA,
      el("label", { className: "label", text: "Aturan Gaya Komedi" }), comTA,
      el("label", { className: "label", text: "Daftar Larangan Konten (1 baris = 1 aturan)" }), forbTA
    ));

    // Master Prompt rules read-only card
    wrap.appendChild(el("div", { className: "gov-card" },
      el("div", { className: "gov-row-wrap", style: "gap:6px;align-items:center;margin-bottom:6px" },
        el("h3", { text: `📜 Prinsip Master Prompt ${proj.masterPromptVersion || "V1.0"}` }),
        statusBadge(proj.masterPromptStatus || "LOCKED")
      ),
      el("ul", { className: "gov-ul" }, ...(proj.masterPromptRules || []).map((r) => el("li", { text: r })))
    ));

    return wrap;
  }

  // ---- TAB 3: KERJA EPISODE (Approval Gate + Versions + Diff + Continuity + Lip-Sync + QC) ----
  function renderEpisodeTab(proj) {
    const wrap = el("div", { className: "gov-stack" });
    const ep = proj.episodes.find((e) => e.code === state.activeEpisodeCode) || proj.episodes[0];
    if (!ep) {
      return el("div", { className: "gov-empty", text: "Belum ada episode di proyek ini." });
    }
    state.activeEpisodeCode = ep.code;
    const work = ensureEpWork(proj, ep.code);
    const stageObj = STAGES.find((s) => s.id === state.activeStage) || STAGES[0];
    const stData = work.stages[stageObj.id];
    const cont = runContinuityCheck(proj, ep, work);

    // Episode selector + overall status + direct Video Studio launcher
    const epPicker = el("select", {
      className: "gov-input",
      style: "flex:1;min-width:210px",
      "aria-label": "Pilih Episode",
      onChange: (e) => { state.activeEpisodeCode = e.target.value; selectedVersionCompare = null; scheduleSave(); renderModalContent(); }
    }, ...proj.episodes.map((item) => {
      const o = el("option", { value: item.code, text: `${item.code} — ${item.title}` });
      if (item.code === ep.code) o.selected = true;
      return o;
    }));

    work.overallStatus = computeOverallStatus(work);
    const prog = countFilledApprovedStages(work);
    const autoGenChk = el("input", {
      type: "checkbox",
      checked: autoGenOnLaunch,
      onChange: (e) => { autoGenOnLaunch = !!e.target.checked; }
    });

    wrap.appendChild(el("div", { className: "gov-card" },
      el("div", { className: "gov-row-wrap", style: "align-items:center" },
        epPicker,
        statusBadge(work.overallStatus),
        stageDotsEl(work),
        el("span", { className: "gov-sub", text: `${prog.approvedFilled}/4 inti disetujui • ${prog.anyFilled}/5 terisi` })
      ),
      el("div", { className: "gov-ep-msg", style: "margin-top:6px" },
        el("b", { text: "Pesan Utama (Locked Verbatim): " }),
        el("span", { text: ep.message })
      )
    ));

    // Prominent Video Studio Production Bridge (replaces confusing Narasi dead-end!)
    wrap.appendChild(el("div", { className: "gov-launch-card" },
      el("div", { className: "gov-row-between" },
        el("div", null,
          el("strong", { style: "font-size:13px;color:var(--on-surface)", text: "🚀 Lanjut Produksi ke Video Studio" }),
          el("div", { className: "gov-sub", text: "Otomatis menyinkronkan Preset Drama/Berdialog (9:16 • 10 dtk), DNA karakter (Hasan & Fikri), serta brief & naskah episode ini." })
        ),
        el("label", { className: "gov-check-inline" }, autoGenChk, el("span", { text: "Langsung klik Generate" }))
      ),
      el("div", { className: "gov-row-wrap" },
        el("button", {
          className: "gov-btn-launch",
          type: "button",
          text: "🎬 Video Tunggal",
          title: "Kirim 1 episode ini ke Video Studio mode Tunggal",
          onClick: () => sendEpisodeToVideoStudio(proj, ep, work, "SINGLE", autoGenOnLaunch)
        }),
        el("button", {
          className: "btn-outline gov-btn-sm",
          type: "button",
          text: "📺 Video Berseri",
          title: "Kirim ke Video Studio mode Berseri",
          onClick: () => sendEpisodeToVideoStudio(proj, ep, work, "SERIES", autoGenOnLaunch)
        }),
        el("button", {
          className: "btn-outline gov-btn-sm",
          type: "button",
          text: "⚡ Auto-Dracin",
          title: "Kirim ke Video Studio mode Auto-Dracin",
          onClick: () => sendEpisodeToVideoStudio(proj, ep, work, "AUTO_DRACIN", autoGenOnLaunch)
        }),
        el("button", {
          className: "btn-outline gov-btn-sm",
          type: "button",
          text: "📝 Carousel (Narasi)",
          title: "Hanya jika ingin membuat naskah slide carousel Instagram/TikTok",
          onClick: () => sendEpisodeToMainStudio(proj, ep, work, "script")
        })
      )
    ));

    // 5-Stage Pipeline Stepper (Gatekeeper!)
    const stepper = el("div", { className: "gov-stepper" }, ...STAGES.map((s) => {
      const gate = canEnterStage(work, s.id);
      const stObj = work.stages[s.id];
      const st = stObj?.status || "DRAFT";
      const emptyApproved = !isStageFilled(stObj) && ["APPROVED", "LOCKED", "COMPLETED"].includes(st);
      return el("button", {
        type: "button",
        className: `gov-step-btn ${state.activeStage === s.id ? "active" : ""} ${!gate.ok ? "gated" : ""} st-${emptyApproved ? "warn" : (STATUS_META[st]?.color || "muted")}`,
        title: gate.ok ? `${s.label} (${st}${isStageFilled(stObj) ? "" : " • KOSONG"})` : gate.reason,
        onClick: () => {
          if (!gate.ok) { toast("🔒 " + gate.reason); return; }
          state.activeStage = s.id;
          selectedVersionCompare = null;
          renderModalContent();
        }
      },
        el("span", { className: "gov-step-num", text: gate.ok ? (emptyApproved ? "!" : String(s.num)) : "🔒" }),
        el("span", { text: s.label })
      );
    }));
    wrap.appendChild(stepper);

    // Stage Editor Card
    const isEmptyNow = !isStageFilled(stData);
    const isEmptyApprovedWarn = isEmptyNow && ["APPROVED", "LOCKED", "COMPLETED"].includes(stData.status);
    const editor = el("textarea", {
      className: "gov-textarea",
      rows: stageObj.id === "qc" ? 3 : 6,
      disabled: stData.status === "LOCKED" || !!aiBusyStage,
      placeholder: `${stageObj.hint}\n\nTip: Klik "✨ Buat dengan AI" di atas agar langsung terisi otomatis sesuai Master List & Character Bible!`,
      value: stData.content || ""
    });

    const timingBox = el("div", { className: "gov-sub" });
    if (stageObj.id === "script") {
      const upd = () => {
        const tm = estimateDialogueTiming(editor.value, proj.productionSpec?.durationSec || 10);
        timingBox.className = `gov-inline-alert gov-st-${tm.level}`;
        timingBox.textContent = `⏱ ${tm.message}`;
      };
      upd();
      editor.addEventListener("input", upd);
    }

    const noteInp = el("input", {
      type: "text",
      className: "gov-input",
      placeholder: "Catatan versi / alasan revisi (opsional)..."
    });

    const aiBar = el("div", { className: "gov-ai-bar" },
      el("button", {
        className: "gov-btn-ai",
        type: "button",
        disabled: stData.status === "LOCKED" || !!aiBusyStage,
        text: aiBusyStage === stageObj.id ? "⏳ AI menyusun..." : `✨ Buat dengan AI (${stageObj.label})`,
        onClick: async () => {
          await generateStageWithAI(proj, ep, work, stageObj.id);
        }
      }),
      el("button", {
        className: "btn-outline gov-btn-sm",
        type: "button",
        disabled: !!aiBusyStage,
        text: aiBusyStage === "ALL" ? "⏳ Paket AI berjalan..." : "⚡ Buat Paket AI (Tahap 1–4)",
        title: "Mengisi otomatis tahap 1–4 yang masih kosong (tetap wajib Anda tinjau & Setujui)",
        onClick: async () => {
          await generateAllCoreStagesWithAI(proj, ep, work);
        }
      }),
      el("button", {
        className: "btn-outline gov-btn-sm",
        type: "button",
        disabled: stData.status === "LOCKED" || !!aiBusyStage,
        text: "📋 Template Starter (0 Token)",
        title: "Isi cepat contoh draf lokal sesuai judul, pesan & karakter terkunci (offline/hemat kuota)",
        onClick: () => {
          const tpl = buildStarterTemplate(proj, ep, work, stageObj.id);
          if (editor.value.trim() && !confirm("Ganti isi editor dengan Template Starter? Versi lama tetap aman di Riwayat Versi.")) return;
          saveStageVersion(proj, work, stageObj.id, tpl, "Template Starter 0-Token");
          renderModalContent();
          toast("✓ Template Starter diisi — silakan edit atau langsung klik Setujui!");
        }
      }),
      aiBusyMsg ? el("span", { className: "gov-sub", style: "font-weight:600;color:var(--primary)", text: aiBusyMsg }) : null
    );

    const stageCard = el("div", { className: "gov-card" },
      el("div", { className: "gov-row-between" },
        el("div", { className: "gov-row-wrap", style: "gap:6px;align-items:center" },
          el("h3", { text: `${stageObj.num}. ${stageObj.label} (v${stData.version || 0})` }),
          statusBadge(stData.status)
        ),
        stData.revisionNote && stData.status === "REVISION_REQUIRED"
          ? el("span", { className: "gov-sub gov-warn-txt", text: "Revisi: " + stData.revisionNote })
          : null
      ),
      isEmptyApprovedWarn
        ? el("div", { className: "gov-empty-warn" },
            el("span", { text: "⚠ Tahap ini berstatus disetujui dari versi lama tetapi isinya masih KOSONG. Klik tombol " }),
            el("strong", { text: "✨ Buat dengan AI" }),
            el("span", { text: " atau " }),
            el("strong", { text: "📋 Template Starter" }),
            el("span", { text: " untuk mengisinya!" })
          )
        : null,
      el("div", { className: "gov-sub", text: stageObj.hint }),
      aiBar,
      editor,
      stageObj.id === "script" ? timingBox : null,
      noteInp,
      el("div", { className: "gov-row-wrap" },
        el("button", {
          className: "btn-primary gov-btn-sm",
          style: "width:auto",
          type: "button",
          disabled: stData.status === "LOCKED" || !!aiBusyStage,
          text: `💾 Simpan Versi Baru (v${(stData.version || 0) + 1})`,
          onClick: () => {
            if (!editor.value.trim()) { toast("⚠ Isi editor kosong — ketik dulu atau klik '✨ Buat dengan AI'."); return; }
            if (saveStageVersion(proj, work, stageObj.id, editor.value, noteInp.value.trim())) {
              renderModalContent();
              toast(`✓ Tersimpan sebagai v${work.stages[stageObj.id].version}!`);
            }
          }
        }),
        el("button", {
          className: "btn-outline gov-btn-sm",
          type: "button",
          disabled: stData.status === "LOCKED" || !!aiBusyStage,
          text: "📨 Ajukan Persetujuan",
          onClick: () => {
            if (editor.value.trim() && editor.value !== stData.content) saveStageVersion(proj, work, stageObj.id, editor.value, "Auto-save saat diajukan");
            if (setStageStatus(proj, work, stageObj.id, "AWAITING_APPROVAL", noteInp.value.trim())) renderModalContent();
          }
        }),
        el("button", {
          className: "btn-outline gov-btn-sm",
          type: "button",
          disabled: !!aiBusyStage,
          text: "✓ Setujui (APPROVED)",
          onClick: () => {
            if (editor.value.trim() && editor.value !== stData.content) saveStageVersion(proj, work, stageObj.id, editor.value, "Auto-save saat disetujui");
            if (setStageStatus(proj, work, stageObj.id, "APPROVED", noteInp.value.trim())) {
              const curIdx = STAGES.findIndex((s) => s.id === stageObj.id);
              if (curIdx >= 0 && curIdx < STAGES.length - 1) {
                state.activeStage = STAGES[curIdx + 1].id;
                toast(`✓ Disetujui! Otomatis lanjut ke ${STAGES[curIdx + 1].num}. ${STAGES[curIdx + 1].label}.`);
              } else {
                toast("✓ QC disetujui! Anda siap klik '🏁 Tandai COMPLETED' atau '🎬 Video Tunggal'.");
              }
              renderModalContent();
            }
          }
        }),
        el("button", {
          className: "btn-outline gov-btn-sm",
          type: "button",
          text: "✎ Minta Revisi",
          onClick: () => {
            const reason = noteInp.value.trim() || prompt("Bagian mana yang perlu direvisi?");
            if (reason === null) return;
            if (setStageStatus(proj, work, stageObj.id, "REVISION_REQUIRED", reason || "Revisi")) renderModalContent();
          }
        }),
        stData.status === "LOCKED"
          ? el("button", {
              className: "btn-outline gov-btn-sm",
              type: "button",
              text: "🔓 Buka Kunci",
              onClick: () => {
                if (prompt("Ketik BUKA KUNCI untuk mengedit tahap terkunci:") !== "BUKA KUNCI") return;
                setStageStatus(proj, work, stageObj.id, "DRAFT", "Dibuka manual");
                renderModalContent();
              }
            })
          : el("button", {
              className: "btn-outline gov-btn-sm",
              type: "button",
              text: "🔒 Kunci Tahap",
              onClick: () => {
                setStageStatus(proj, work, stageObj.id, "LOCKED", "Dikunci pengguna");
                renderModalContent();
              }
            }),
        stageObj.id === "qc"
          ? el("button", {
              className: "btn-primary gov-btn-sm",
              style: "width:auto",
              type: "button",
              text: "🏁 Tandai COMPLETED",
              onClick: () => {
                if (setStageStatus(proj, work, "qc", "COMPLETED", "Lolos QC & final")) {
                  renderModalContent();
                  toast(`🎉 ${ep.code} selesai & siap tayang!`);
                }
              }
            })
          : null
      )
    );
    wrap.appendChild(stageCard);

    // Dalil & Research Verification Card
    const dalilSel = el("select", {
      className: "gov-input",
      style: "max-width:210px",
      onChange: (e) => {
        work.dalilStatus = e.target.value;
        addAudit("DALIL_STATUS", ep.code, work.dalilStatus);
        scheduleSave();
        renderModalContent();
      }
    },
      el("option", { value: "NONE", text: "○ Tanpa Dalil Eksplisit", selected: work.dalilStatus === "NONE" }),
      el("option", { value: "NEEDS_CHECK", text: "⚠ Perlu Cek Sumber", selected: work.dalilStatus === "NEEDS_CHECK" }),
      el("option", { value: "VERIFIED", text: "✓ Dalil Terverifikasi", selected: work.dalilStatus === "VERIFIED" })
    );
    const dalilCit = el("input", {
      type: "text",
      className: "gov-input",
      style: "flex:1;min-width:200px",
      placeholder: "Sumber rujukan (mis. QS. Al-Baqarah: 286 / HR. Muslim No. ...) — jangan mengarang!",
      value: work.dalilCitation || "",
      onChange: (e) => { work.dalilCitation = e.target.value.trim(); scheduleSave(); }
    });
    wrap.appendChild(el("div", { className: "gov-card" },
      el("h3", { text: "🔎 Verifikasi Dalil & Riset" }),
      el("div", { className: "gov-row-wrap" }, dalilSel, dalilCit)
    ));

    // Automatic 0-Token Continuity Check
    wrap.appendChild(el("div", { className: "gov-card" },
      el("div", { className: "gov-row-between" },
        el("h3", { text: "🧭 Continuity Check Otomatis (0 Token • Gratis)" }),
        el("span", { className: "gov-sub", text: `${cont.errors} error • ${cont.warns} peringatan` })
      ),
      el("div", { className: "gov-stack", style: "gap:5px;margin-top:6px" },
        ...cont.checks.map((c) => el("div", { className: `gov-check-item gov-st-${c.level}` },
          el("strong", { text: `${c.level === "ok" ? "✓" : c.level === "warn" ? "⚠" : "✕"} ${c.label}: ` }),
          el("span", { text: c.detail })
        ))
      )
    ));

    // 10-Point QC Checklist (shown prominently on QC tab or collapsible elsewhere)
    const qcList = el("div", { className: "gov-stack", style: "gap:6px;margin-top:6px" },
      ...QC_ITEMS.map((q) => el("label", { className: "gov-qc-row" },
        el("input", {
          type: "checkbox",
          checked: !!work.qcChecks[q.id],
          onChange: (e) => {
            work.qcChecks[q.id] = !!e.target.checked;
            scheduleSave();
            renderModalContent();
          }
        }),
        el("span", { text: q.label })
      ))
    );
    const qcDone = QC_ITEMS.filter((q) => !!work.qcChecks[q.id]).length;
    wrap.appendChild(el("details", { className: "quota-details", open: stageObj.id === "qc" ? "open" : null },
      el("summary", { text: `✅ Checklist Quality Control (${qcDone}/${QC_ITEMS.length})` }),
      qcList
    ));

    // YouTube Shorts Publish Pack
    const pTitle = el("input", { type: "text", className: "gov-input", placeholder: "Judul YouTube Shorts (≤60 karakter)", value: work.publishPack?.ytTitle || "", onChange: (e) => { work.publishPack.ytTitle = e.target.value; scheduleSave(); } });
    const pDesc = el("textarea", { className: "gov-textarea", rows: 2, placeholder: "Deskripsi singkat + pesan utama", value: work.publishPack?.ytDesc || "", onChange: (e) => { work.publishPack.ytDesc = e.target.value; scheduleSave(); } });
    const pTags = el("input", { type: "text", className: "gov-input", placeholder: "#ORPS #ObrolanRecehPesanSerius #KomediIslami", value: work.publishPack?.tags || "", onChange: (e) => { work.publishPack.tags = e.target.value; scheduleSave(); } });
    const pUrl = el("input", { type: "url", className: "gov-input", placeholder: "URL Video Tayang (jika sudah upload)", value: work.publishPack?.url || "", onChange: (e) => { work.publishPack.url = e.target.value; scheduleSave(); } });

    wrap.appendChild(el("details", { className: "quota-details" },
      el("summary", { text: "📺 Paket Publikasi YouTube Shorts & Laporan 11-Bagian" }),
      el("div", { className: "gov-stack", style: "margin-top:8px" },
        pTitle, pDesc, pTags, pUrl,
        el("div", { className: "gov-row-wrap" },
          el("button", { className: "btn-outline gov-btn-sm", type: "button", text: "📋 Salin Laporan 11-Bagian", onClick: () => copyText(buildProductionReport(proj, ep, work), "Laporan 11-bagian disalin!") }),
          el("button", { className: "btn-outline gov-btn-sm", type: "button", text: "⬇ Unduh Markdown (.md)", onClick: () => downloadText(`${ep.code}_laporan_produksi.md`, buildProductionReport(proj, ep, work), "text/markdown;charset=utf-8") }),
          el("button", { className: "btn-outline gov-btn-sm", type: "button", text: "⬇ Unduh JSON Episode", onClick: () => downloadText(`${ep.code}_data.json`, JSON.stringify({ project: proj.code, episode: ep, work }, null, 2), "application/json") })
        )
      )
    ));

    // Version History & Diff Viewer
    const stageVersions = (work.versions || []).filter((v) => v.stageId === stageObj.id);
    const diffArea = el("div", { className: "gov-diff-box" });
    if (selectedVersionCompare) {
      const targetV = stageVersions.find((v) => v.id === selectedVersionCompare);
      if (targetV) {
        const diff = diffLines(targetV.content, stData.content);
        diffArea.replaceChildren(
          el("div", { className: "gov-sub", style: "margin-bottom:4px", text: `Perbandingan: v${targetV.version} (lama) → aktif (v${stData.version})` }),
          ...diff.map((d) => el("div", { className: `gov-diff-line gov-diff-${d.kind}`, text: `${d.kind === "add" ? "+ " : d.kind === "del" ? "− " : "  "}${d.text}` }))
        );
      }
    }

    wrap.appendChild(el("details", { className: "quota-details", open: stageVersions.length ? null : null },
      el("summary", { text: `🕒 Riwayat Versi Tahap "${stageObj.label}" (${stageVersions.length})` }),
      stageVersions.length
        ? el("div", { className: "gov-stack", style: "margin-top:8px" },
            ...stageVersions.map((v) => el("div", { className: "gov-ver-row" },
              el("div", { style: "flex:1;min-width:0" },
                el("strong", { text: `v${v.version}` }),
                el("span", { className: "gov-sub", text: ` • ${fmtTime(v.at)} • ${v.note}` })
              ),
              el("div", { className: "gov-row-wrap", style: "gap:5px" },
                el("button", { className: "btn-outline gov-btn-sm", type: "button", text: "Diff", onClick: () => { selectedVersionCompare = v.id; renderModalContent(); } }),
                el("button", {
                  className: "btn-outline gov-btn-sm",
                  type: "button",
                  disabled: stData.status === "LOCKED",
                  text: "Pulihkan",
                  onClick: () => {
                    saveStageVersion(proj, work, stageObj.id, v.content, `Pulihkan dari v${v.version}`);
                    renderModalContent();
                    toast(`✓ Dipulihkan sebagai versi baru dari v${v.version}!`);
                  }
                })
              )
            )),
            selectedVersionCompare ? diffArea : null
          )
        : el("div", { className: "gov-sub", style: "margin-top:6px", text: "Belum ada versi tersimpan untuk tahap ini." })
    ));

    return wrap;
  }

  // ---- TAB 4: REUSABLE PROMPT & ASSET LIBRARY ----
  function renderLibraryTab() {
    const wrap = el("div", { className: "gov-stack" });
    const titleInp = el("input", { type: "text", className: "gov-input", placeholder: "Judul aset/template prompt..." });
    const kindSel = el("select", { className: "gov-input", style: "max-width:160px" },
      el("option", { value: "prompt", text: "Prompt Visual" }),
      el("option", { value: "template", text: "Template Beat" }),
      el("option", { value: "voice", text: "Arahan Suara" }),
      el("option", { value: "hook", text: "Hook Komedi" })
    );
    const bodyTA = el("textarea", { className: "gov-textarea", rows: 3, placeholder: "Isi prompt / template siap pakai..." });

    wrap.appendChild(el("div", { className: "gov-card" },
      el("h3", { text: "➕ Tambah ke Library Prompt & Aset" }),
      el("div", { className: "gov-row-wrap" }, titleInp, kindSel),
      bodyTA,
      el("button", {
        className: "btn-primary gov-btn-sm",
        style: "width:auto",
        type: "button",
        text: "Simpan Aset",
        onClick: () => {
          if (!titleInp.value.trim() || !bodyTA.value.trim()) { toast("Judul dan isi aset wajib diisi."); return; }
          state.assets.unshift({ id: uid("ast"), title: titleInp.value.trim(), kind: kindSel.value, tags: ["custom"], content: bodyTA.value.trim() });
          addAudit("ADD_ASSET", titleInp.value.trim(), kindSel.value);
          saveNow();
          renderModalContent();
          toast("✓ Aset ditambahkan ke Library!");
        }
      })
    ));

    wrap.appendChild(el("div", { className: "gov-stack" }, ...state.assets.map((a) =>
      el("div", { className: "gov-card" },
        el("div", { className: "gov-row-between" },
          el("div", null,
            el("span", { className: "gov-code-pill", text: a.kind.toUpperCase() }),
            el("strong", { style: "margin-left:6px", text: a.title })
          ),
          el("div", { className: "gov-row-wrap", style: "gap:5px" },
            el("button", { className: "btn-outline gov-btn-sm", type: "button", text: "📋 Salin", onClick: () => copyText(a.content, "Aset disalin!") }),
            !a.id.startsWith("ast_orps_")
              ? el("button", {
                  className: "btn-outline gov-btn-sm",
                  type: "button",
                  text: "Hapus",
                  onClick: () => {
                    state.assets = state.assets.filter((x) => x.id !== a.id);
                    scheduleSave();
                    renderModalContent();
                  }
                })
              : null
          )
        ),
        el("pre", { className: "gov-pre", text: a.content })
      )
    )));
    return wrap;
  }

  // ---- TAB 5: AUDIT LOG, USAGE LEDGER & BACKUP ----
  function renderAuditTab() {
    const wrap = el("div", { className: "gov-stack" });
    const today = new Date().toISOString().slice(0, 10);
    const todayCalls = state.usageLog.filter((u) => String(u.at || "").startsWith(today));
    const okToday = todayCalls.filter((u) => u.ok).length;

    wrap.appendChild(el("div", { className: "gov-card" },
      el("h3", { text: "📊 Ringkasan Kuota & Backup Governance (Gratis)" }),
      el("div", { className: "gov-sub", text: `Penyimpanan lokal: IndexedDB '${DB_NAME}' (bebas limit 5 MB localStorage). Panggilan tercatat hari ini: ${todayCalls.length} (${okToday} sukses).` }),
      el("div", { className: "gov-row-wrap", style: "margin-top:8px" },
        el("button", {
          className: "btn-outline gov-btn-sm",
          type: "button",
          text: "⬇ Ekspor JSON Governance",
          onClick: () => downloadText(`tks_governance_${getGovVersion()}.json`, JSON.stringify(serializeState(), null, 2), "application/json")
        }),
        el("label", { className: "btn-outline gov-btn-sm", style: "display:inline-flex;align-items:center;cursor:pointer" },
          "⬆ Impor JSON Governance",
          el("input", {
            type: "file",
            accept: ".json",
            style: "display:none",
            onChange: async (e) => {
              const f = e.target.files?.[0];
              if (!f) return;
              try {
                const parsed = JSON.parse(await f.text());
                if (!Array.isArray(parsed.projects)) throw new Error("Struktur file tidak sesuai.");
                importSnapshot(parsed);
                renderModalContent();
                toast("✓ Data Governance berhasil dipulihkan!");
              } catch (err) {
                toast("Gagal impor: " + (err.message || err));
              }
            }
          })
        )
      )
    ));

    wrap.appendChild(el("div", { className: "gov-card" },
      el("h3", { text: `📜 Audit Log (${state.auditLog.length})` }),
      state.auditLog.length
        ? el("div", { className: "gov-list-scroll", style: "max-height:260px" },
            ...state.auditLog.slice(0, 80).map((a) => el("div", { className: "gov-audit-row" },
              el("span", { className: "gov-code-pill", text: a.action }),
              el("strong", { text: a.target }),
              el("span", { className: "gov-sub", text: `${fmtTime(a.at)}${a.note ? " • " + a.note : ""}` })
            ))
          )
        : el("div", { className: "gov-sub", text: "Belum ada aktivitas tercatat." })
    ));
    return wrap;
  }

  // ---- TAB 6: MANUAL LENGKAP MODUL SERIAL & QC (10 LANGKAH SESUAI URUTAN AI) ----
  function renderGuideTab() {
    const step = (title, desc) => el("div", { className: "gov-manual-step" },
      el("h4", { text: title }),
      el("p", { text: desc })
    );
    return el("div", { className: "gov-stack" },
      el("div", { className: "gov-card" },
        el("h3", { text: "📘 Manual Lengkap Modul Serial, Master List Lock & QC (v2.64.0)" }),
        el("div", { className: "gov-sub", style: "margin-top:4px", text: "Ikuti urutan 10 langkah ini agar hasil AI konsisten 100%, tidak pernah kosong, dan langsung masuk ke alur produksi Video Studio (Tunggal / Berseri / Auto-Dracin)." }),
        el("div", { style: "margin-top:10px" },
          step("Langkah 1 — Pastikan API AI Aktif (Gratis)", "Cek tombol atas '10/10 Key' (Gemini), OpenRouter, atau Groq (wajib isi Base URL Worker Proxy). Tanpa API aktif, Anda tetap bisa memakai tombol '📋 Template Starter (0 Token)' untuk belajar/uji alur."),
          step("Langkah 2 — Tinjau & Kunci Master List (Tab 1)", "Seluruh 100 episode ORPS (ORPS001–ORPS100) sudah dimuat verbatim. Pastikan judul & pesan inti cocok, lalu klik '🔒 Setujui & Kunci Master List'. Setelah terkunci, tidak bisa diubah tanpa mengetik 'BUKA KUNCI'."),
          step("Langkah 3 — Cek Character Bible & World Bible (Tab 2)", "Pastikan karakter utama (ORPS-CH01 Hasan koko olive & ORPS-CH02 Fikri koko navy), lokasi tetap, dan daftar larangan sudah LOCKED. Data ini otomatis dikirim ke AI setiap kali Anda klik Buat dengan AI atau Lanjut ke Video Studio."),
          step("Langkah 4 — Pilih Episode & Klik 'Kerjakan →'", "Masuk ke Tab 3 'Kerja Episode'. Perhatikan 5 titik progres (• • • • •): abu-abu = kosong/draft, kuning = menunggu acc, hijau = disetujui, biru = terkunci."),
          step("Langkah 5 — Isi Draf dengan AI (BUKAN Ketik Manual!)", "Di kotak kerja tahap, Anda punya 3 pilihan cepat: (a) '✨ Buat dengan AI' untuk mengisi tahap aktif saja, (b) '⚡ Buat Paket AI (Tahap 1–4)' untuk mengisi otomatis Konsep → Naskah → Storyboard → Prompt sekaligus, atau (c) '📋 Template Starter (0 Token)' untuk contoh offline."),
          step("Langkah 6 — Review, Edit & Save Versi (AI Tidak Pernah Self-Approve)", "Hasil AI selalu berstatus AWAITING APPROVAL. Anda boleh mengedit teks lalu klik '💾 Simpan Versi Baru' (versi lama aman & bisa dibandingkan dengan tombol 'Diff' atau dipulihkan)."),
          step("Langkah 7 — Cek Lip-Sync 10 Detik & Verifikasi Dalil", "Di Tahap 2 (Naskah Dialog), pastikan kotak estimator berwarna hijau (14–26 kata ≈ 10 detik). Jika memakai ayat/hadis, pilih 'Dalil Terverifikasi' dan isi sumbernya (QS./HR.). Jika pesan moral umum, pilih 'Tanpa Dalil Eksplisit'. Jangan pernah mengarang dalil."),
          step("Langkah 8 — Setujui Bertahap (Gatekeeper 1 → 5)", "Klik '✓ Setujui (APPROVED)' — sistem otomatis menolak jika kotak masih kosong! Setelah disetujui, aplikasi otomatis melompat ke tahap berikutnya. Pada Tahap 5 (QC & Final), centang seluruh 10 poin QC lalu klik '🏁 Tandai COMPLETED'."),
          step("Langkah 9 — Lanjut Produksi ke Video Studio (BUKAN Carousel)", "Di bagian atas 'Kerja Episode', gunakan kotak hijau '🚀 Lanjut Produksi ke Video Studio': pilih '🎬 Video Tunggal' (1 episode ini), '📺 Video Berseri', atau '⚡ Auto-Dracin'. Centang 'Langsung klik Generate' agar Preset Drama/Berdialog (9:16 • 10 dtk), DNA karakter, dan brief langsung dijalankan otomatis! (Gunakan '📝 Carousel (Narasi)' hanya untuk post slide IG/TikTok.)"),
          step("Langkah 10 — Ekspor Laporan, Render & Backup Drive", "Setelah jadi di Video Studio, lanjutkan generate gambar (CF FLUX / Gemini / Google Flow), Audio VO, & Render MP4. Kembali ke Tab 5 'Audit & Kuota' untuk ekspor JSON Governance atau tekan Backup Google Drive agar 100 episode ikut aman lintas perangkat.")
        )
      ),
      el("div", { className: "gov-card" },
        el("h3", { text: "🚦 Arti Status & Titik Progres" }),
        el("div", { className: "gov-manual-grid", style: "margin-top:8px" },
          el("div", { className: "gov-mini-card" }, el("strong", { text: "DRAFT (Abu-abu)" }), el("div", { className: "gov-sub", text: "Episode/tahap masih kosong atau belum selesai disusun." })),
          el("div", { className: "gov-mini-card" }, el("strong", { text: "IN PROGRESS (Biru Muda)" }), el("div", { className: "gov-sub", text: "Sebagian tahap (1–3 dari 4 inti) sudah terisi/disetujui — lanjutkan." })),
          el("div", { className: "gov-mini-card" }, el("strong", { text: "AWAITING APPROVAL (Kuning)" }), el("div", { className: "gov-sub", text: "Draf AI sudah siap & menunggu Anda review lalu klik Setujui." })),
          el("div", { className: "gov-mini-card" }, el("strong", { text: "APPROVED (Hijau)" }), el("div", { className: "gov-sub", text: "Tahap 1–4 inti sudah terisi lengkap & disetujui Anda." })),
          el("div", { className: "gov-mini-card" }, el("strong", { text: "LOCKED (Biru Tua)" }), el("div", { className: "gov-sub", text: "Terkunci aman dari salah edit. Butuh ketik 'BUKA KUNCI' untuk revisi." })),
          el("div", { className: "gov-mini-card" }, el("strong", { text: "COMPLETED (Warna Utama)" }), el("div", { className: "gov-sub", text: "Tahap 1–4 terisi, dalil aman, & 10/10 checklist QC tercentang." }))
        )
      ),
      el("div", { className: "gov-card" },
        el("h3", { text: "🛠 Troubleshooting Cepat" }),
        el("ul", { className: "gov-ul" },
          el("li", null, el("b", { text: "Kenapa kotak kosong padahal status APPROVED? " }), "Di versi lama (v2.63.0), tombol Setujui belum memblokir kotak kosong. Kini (v2.64.0) akan muncul peringatan kuning — cukup klik '✨ Buat dengan AI' atau '⚡ Buat Paket AI (Tahap 1–4)' untuk langsung mengisinya."),
          el("li", null, el("b", { text: "Kenapa tombol produksi dulu lari ke Narasi kosong? " }), "Tab 'Narasi' adalah Copywriter Carousel (slide IG), bukan Video Studio. Kini tersedia tombol hijau '🎬 Video Tunggal', '📺 Video Berseri', dan '⚡ Auto-Dracin' yang otomatis membawa DNA Hasan/Fikri & langsung membuka/menjalankan Video Studio."),
          el("li", null, el("b", { text: "Preset saya sedang 'Nature & Desa', apakah ORPS ikut jadi alam tanpa dialog? " }), "Tidak! Saat Anda klik '🎬 Video Tunggal/Berseri/Auto-Dracin' dari ORPS, sistem otomatis mengganti ke Preset Drama / Video Berdialog (9:16 • 10 dtk) & mengaktifkan DNA Hasan/Fikri tanpa merusak Kunci Modesty Anda."),
          el("li", null, el("b", { text: "Apakah modul ini tetap 100% gratis? " }), "Ya! Penyimpanan memakai IndexedDB lokal browser (gratis, bebas limit 5 MB), dan continuity check/lip-sync/template starter bekerja 0 token AI.")
        )
      )
    );
  }

  // ===== Snapshot Export/Import Hooks (for app.js Google Drive Backup) =====
  function exportSnapshot() {
    return serializeState();
  }

  function importSnapshot(snap) {
    if (!snap || typeof snap !== "object" || !Array.isArray(snap.projects) || !snap.projects.length) return false;
    state.projects = clone(snap.projects);
    state.activeProjectId = snap.activeProjectId || state.projects[0].id;
    state.activeEpisodeCode = snap.activeEpisodeCode || state.projects[0].episodes?.[0]?.code || "";
    if (Array.isArray(snap.assets) && snap.assets.length) state.assets = clone(snap.assets);
    if (Array.isArray(snap.auditLog)) state.auditLog = clone(snap.auditLog).slice(0, 300);
    if (Array.isArray(snap.usageLog)) state.usageLog = clone(snap.usageLog).slice(0, 500);
    saveNow();
    updateBadgeCount();
    return true;
  }

  function updateBadgeCount() {
    const btnBadge = document.getElementById("govBtnBadge");
    const proj = getActiveProject();
    if (btnBadge && proj) {
      btnBadge.textContent = `(${proj.episodes?.length || 0})`;
    }
  }

  function openModal(tab = "") {
    if (tab) activeTab = tab;
    const modal = document.getElementById("govStudioModal");
    if (!modal) return;
    renderModalContent();
    modal.classList.add("open");
  }

  function bindEvents() {
    const openBtn = document.getElementById("btnOpenGovernance");
    if (openBtn) openBtn.addEventListener("click", () => openModal());

    const libBtn = document.getElementById("btnLibOpenGovernance");
    if (libBtn) libBtn.addEventListener("click", () => openModal("master"));

    const projSel = document.getElementById("govProjectSelect");
    if (projSel) {
      projSel.addEventListener("change", (e) => {
        state.activeProjectId = e.target.value;
        const p = getActiveProject();
        state.activeEpisodeCode = p?.episodes?.[0]?.code || "";
        selectedVersionCompare = null;
        scheduleSave();
        renderModalContent();
        updateBadgeCount();
      });
    }

    const newProjBtn = document.getElementById("btnGovNewProject");
    if (newProjBtn) {
      newProjBtn.addEventListener("click", () => {
        const name = prompt("Nama proyek / serial baru:");
        if (!name || !name.trim()) return;
        const rawCode = (prompt("Kode singkat proyek (2–6 huruf, mis. DAKWAH / JAWA / EDU):", "SERI") || "SERI").toUpperCase().replace(/[^A-Z0-9]/g, "").slice(0, 6) || "SERI";
        const newProj = {
          id: uid("proj"),
          code: rawCode,
          name: name.trim(),
          slogan: "Kreativitas Tanpa Batas, Cerita Penuh Makna.",
          createdAt: nowIso(),
          updatedAt: nowIso(),
          masterPromptVersion: "V1.0",
          masterPromptStatus: "DRAFT",
          masterPromptRules: ["Jaga konsistensi karakter & pesan utama.", "Pengguna adalah otoritas persetujuan tertinggi."],
          masterListVersion: "V1.0",
          masterListStatus: "DRAFT",
          masterListLocked: false,
          productionSpec: { durationSec: 10, aspectRatio: "9:16", resolution: "1080x1920", visualStyle: "natural cinematic" },
          categories: { A: "A. Utama" },
          characters: [],
          worldBible: { version: "V1.0", locked: false, locations: [], recurringProps: [], visualRules: "", comedyRules: "", forbiddenRules: [] },
          episodes: [],
          epWork: {}
        };
        state.projects.push(newProj);
        state.activeProjectId = newProj.id;
        state.activeEpisodeCode = "";
        activeTab = "master";
        addAudit("NEW_PROJECT", `${rawCode} — ${name.trim()}`);
        saveNow();
        renderModalContent();
        updateBadgeCount();
        toast(`✓ Proyek "${name.trim()}" dibuat terpisah!`);
      });
    }

    document.querySelectorAll(".gov-tab-btn").forEach((b) => {
      b.addEventListener("click", () => {
        activeTab = b.getAttribute("data-gov-tab") || "master";
        selectedVersionCompare = null;
        renderModalContent();
      });
    });
  }

  async function init() {
    if (state.initialized) return;
    const saved = await idbGet(STATE_KEY);
    if (saved && Array.isArray(saved.projects) && saved.projects.length) {
      state.projects = saved.projects;
      state.activeProjectId = saved.activeProjectId || saved.projects[0].id;
      state.activeEpisodeCode = saved.activeEpisodeCode || saved.projects[0].episodes?.[0]?.code || "";
      state.assets = Array.isArray(saved.assets) && saved.assets.length ? saved.assets : clone(STARTER_ASSETS);
      state.auditLog = Array.isArray(saved.auditLog) ? saved.auditLog : [];
      state.usageLog = Array.isArray(saved.usageLog) ? saved.usageLog : [];
    } else {
      const orps = buildOrpsProjectFromSeed();
      if (orps) {
        state.projects = [orps];
        state.activeProjectId = orps.id;
        state.activeEpisodeCode = "ORPS001";
      }
      state.assets = clone(STARTER_ASSETS);
      state.auditLog = [{
        id: uid("aud"),
        at: nowIso(),
        projectId: orps ? orps.id : "",
        action: "SEED_ORPS",
        target: "ORPS001–ORPS100 (V1.1)",
        note: "Dimuat verbatim dari dokumen lampiran. Menunggu persetujuan pengguna untuk dikunci."
      }];
      await saveNow();
    }
    state.initialized = true;
    bindEvents();
    updateBadgeCount();
  }

  window.TKS_GOVERNANCE = Object.freeze({
    get version() { return getGovVersion(); },
    STATUS_META,
    STAGES,
    QC_ITEMS,
    openModal,
    exportSnapshot,
    importSnapshot,
    recordUsage,
    parseMasterListText,
    estimateDialogueTiming,
    runContinuityCheck,
    diffLines,
    buildProductionReport,
    buildStarterTemplate,
    buildAiPromptForStage,
    computeOverallStatus,
    isStageFilled,
    getState: () => serializeState(),
    init
  });

  if (typeof document !== "undefined") {
    if (document.readyState === "loading") {
      document.addEventListener("DOMContentLoaded", () => { init(); });
    } else {
      init();
    }
  }
})();
