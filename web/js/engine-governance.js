/* TKS Studio v2.65.0 — Production Governance, Viral Comedy Presets & Script Critic Engine (100% Free, Zero Backend) */
(() => {
  "use strict";

  const getGovVersion = () => (typeof window !== "undefined" && window.TKS_GOV_BRIDGE?.appVersion) || "v2.65.0";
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
    { id: "concept", num: 1, label: "Konsep & Hook", hint: "Premis lucu relatable, konflik 0–2 dtk, eskalasi → twist → pesan inti." },
    { id: "script", num: 2, label: "Naskah Dialog", hint: "Tektokan cepat 4–6 giliran (10s) / 6–9 giliran (15–20s), ada punchline + pesan!" },
    { id: "storyboard", num: 3, label: "Storyboard", hint: "Pembagian shot vertikal/custom + blocking terang + gestur reaksi akhir." },
    { id: "prompt", num: 4, label: "Prompt Video", hint: "Google Flow TIMED DIALOGUE bersih (Default: Tanpa Subtitle/Overlay/Kinetic)." },
    { id: "qc", num: 5, label: "QC & Final", hint: "Cek Skor Naskah, continuity, suara DNA, lip-sync & 10 poin QC." }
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

  const VIRAL_SERIES_PRESETS = Object.freeze([
    {
      id: "CN",
      code: "CN",
      name: "Obrolan Kocak Cucu & Nenek",
      slogan: "Beda Generasi, Satu Tawa & Nasihat Hangat.",
      badge: "🔥 Jutaan Views",
      desc: "Humor lintas generasi Gen-Z vs Nenek bijak-nyeletuk — relate di semua umur!",
      durationSec: 15,
      sceneCount: 1,
      aspectRatio: "9:16",
      format: "DIALOGUE",
      categories: { A: "A. Tekno & Gadget", B: "B. Kebiasaan & Rezeki", C: "C. Jodoh & Keluarga" },
      characters: [
        { code: "CN-CH01", name: "Raka", role: "Cucu (Gen-Z)", age: 20, voiceId: "Puck", locked: true, traits: "Ekspresif, sok modern, spontan, polos saat kena skakmat Nenek.", wardrobeLock: "Kaos polo hijau sage santai, rambut pendek rapi", wardrobeKeywords: ["sage", "polo"], voiceProfile: "Medium, cepat, ekspresif, akrab", doNotRules: "Jangan kurang ajar; tetap sayang & hormat kepada Nenek." },
        { code: "CN-CH02", name: "Nenek Sari", role: "Nenek (Bijak Nyeletuk)", age: 68, voiceId: "Vindemiatrix", locked: true, traits: "Tenang, polos tapi celetukannya menohok & kocak (deadpan hangat).", wardrobeLock: "Daster batik cokelat rapi & jilbab instan krem longgar", wardrobeKeywords: ["batik", "krem"], voiceProfile: "Hangat, santai, jeda tegas sebelum punchline", doNotRules: "Jangan digambarkan pikun yang direndahkan; Nenek selalu menang akal." }
      ],
      worldBible: {
        version: "V1.0",
        locked: false,
        locations: ["Teras rumah kayu pagi hari dengan kursi rotan & teh hangat", "Meja makan sederhana dengan toples kerupuk", "Ruang tamu rumah Indonesia hangat"],
        recurringProps: ["Gelas teh hangat", "HP pintar", "Toples kerupuk", "Kacamata baca Nenek"],
        visualRules: "Warm sunlit Indonesian home terrace, natural cinematic comedy, clean shot-reverse-shot MCU, NO baked-in subtitles/overlay/kinetic text by default.",
        comedyRules: "Cucu pamer alasan modern / keluhan sepele → Nenek tanya polos → Cucu keceplosan → Nenek balas 1 kalimat menohok tapi hangat.",
        forbiddenRules: ["Tidak boleh merendahkan orang tua", "Tanpa ejekan fisik", "Jangan mengarang dalil"]
      },
      episodes: [
        { code: "CN001", title: "WiFi Lemot, Iman Kuat", message: "Sabar diuji hal kecil lebih dulu.", categoryCode: "A" },
        { code: "CN002", title: "Healing Mahal vs Teras Belakang", message: "Tenang itu soal hati, bukan harga tiket.", categoryCode: "A" },
        { code: "CN003", title: "Diet Mulai Besok", message: "Disiplin kalah kalau terus ditunda besok.", categoryCode: "B" },
        { code: "CN004", title: "Gaji Numpang Lewat", message: "Yang bikin cukup bukan besar gaji, tapi cara ngatur.", categoryCode: "B" },
        { code: "CN005", title: "Nanya Kapan Nikah", message: "Persiapan lebih penting daripada terburu-buru.", categoryCode: "C" },
        { code: "CN006", title: "Beli Kopi 50 Ribu", message: "Bedakan kebutuhan dan gaya hidup.", categoryCode: "B" },
        { code: "CN007", title: "Tidur Pagi, Ngeluh Capek", message: "Rezeki pagi tak menunggu yang betah rebahan.", categoryCode: "B" },
        { code: "CN008", title: "Foto Makanan Sebelum Doa", message: "Bersyukur dulu sebelum pamer.", categoryCode: "A" }
      ]
    },
    {
      id: "SI",
      code: "SI",
      name: "Rumah Tangga Kocak Suami & Istri",
      slogan: "Receh di Rumah, Hangat di Hati.",
      badge: "🔥 Paling Relate",
      desc: "Tektokan suami-istri sehari-hari: belanja, lupa pesan, salah paham lucu yang berakhir manis.",
      durationSec: 15,
      sceneCount: 1,
      aspectRatio: "9:16",
      format: "DIALOGUE",
      categories: { A: "A. Belanja & Dompet", B: "B. Tugas Rumah", C: "C. Komunikasi Lucu" },
      characters: [
        { code: "SI-CH01", name: "Bima", role: "Suami", age: 32, voiceId: "Puck", locked: true, traits: "Suka panik kecil, sok tenang padahal kepepet, penyayang & kocak.", wardrobeLock: "Kaos kerah biru abu-abu rapi", wardrobeKeywords: ["biru", "kerah"], voiceProfile: "Medium, agak cepat saat panik, ekspresif", doNotRules: "Tetap hormat & sayang istri; tanpa kasar/teriak merendahkan." },
        { code: "SI-CH02", name: "Rani", role: "Istri", age: 29, voiceId: "Callirrhoe", locked: true, traits: "Cerdas, tenang, ingatan tajam, respon deadpan & jitu.", wardrobeLock: "Gamis rumahan olive longgar & jilbab syar'i krem", wardrobeKeywords: ["olive", "gamis"], voiceProfile: "Medium-calm, jelas, timing punchline tajam", doNotRules: "Bukan istri galak kasar; humornya cerdas & penuh kasih." }
      ],
      worldBible: {
        version: "V1.0",
        locked: false,
        locations: ["Dapur/meja makan rumah minimalis terang", "Ruang tamu sofa santai sore hari", "Teras depan rumah saat paket datang"],
        recurringProps: ["Dompet tipis", "Kardus paket kurir", "Daftar belanja kertas", "Cangkir kopi/teh"],
        visualRules: "Bright cozy Indonesian home lighting, natural cinematic comedy, clean MCU shot-reverse-shot, NO baked-in subtitles/overlay/kinetic text by default.",
        comedyRules: "Logika kocak suami/istri → tanya balik tenang → fakta tak terbantahkan → punchline manis yang relate.",
        forbiddenRules: ["Tanpa KDRT verbal", "Tanpa menghina pasangan", "Tidak mengarang dalil rumah tangga"]
      },
      episodes: [
        { code: "SI001", title: "Paket Kurir Misterius", message: "Jujur kecil menyelamatkan ketenangan rumah.", categoryCode: "A" },
        { code: "SI002", title: "Terserah Mau Makan Apa", message: "Komunikasi jelas lebih hemat energi daripada nebak.", categoryCode: "C" },
        { code: "SI003", title: "Beli Bawang, Pulang Bawa Panci", message: "Fokus pada tujuan awal biar tak boros.", categoryCode: "A" },
        { code: "SI004", title: "Cuma Lima Menit Main Game", message: "Waktu berharga tak terganti untuk keluarga.", categoryCode: "B" },
        { code: "SI005", title: "Flash Sale Tengah Malam", message: "Diskon bukan untung kalau barangnya tak butuh.", categoryCode: "A" },
        { code: "SI006", title: "Nyari Barang Pakai Mata vs Tangan", message: "Jangan menyalahkan sebelum benar-benar mencari.", categoryCode: "B" },
        { code: "SI007", title: "Suami Bantu Cuci Piring", message: "Rumah tangga itu kerja tim, bukan beban satu pihak.", categoryCode: "B" },
        { code: "SI008", title: "Siapa yang Lupa Matikan Kompor", message: "Saling mengingatkan lebih baik daripada saling tunjuk.", categoryCode: "C" }
      ]
    },
    {
      id: "WR",
      code: "WR",
      name: "Obrolan Warung Salah Pesan",
      slogan: "Salah Dengar Dikit, Ngakak Banyak.",
      badge: "🔥 FYP Cepat",
      desc: "Komedi cepat di warung kopi/makan lokal — salah pesan, harga receh, & filosofi bapak warung.",
      durationSec: 12,
      sceneCount: 1,
      aspectRatio: "9:16",
      format: "DIALOGUE",
      categories: { A: "A. Salah Pesan", B: "B. Bon & Harga", C: "C. Obrolan Kopi" },
      characters: [
        { code: "WR-CH01", name: "Dodi", role: "Pembeli", age: 26, voiceId: "Puck", locked: true, traits: "Pede, buru-buru, ngomong setengah-setengah lalu bingung sendiri.", wardrobeLock: "Kemeja flanel kotak merah gelap lengan gulung", wardrobeKeywords: ["flanel", "merah"], voiceProfile: "Medium, cepat, ekspresif bingung", doNotRules: "Jangan menghina penjual kecil." },
        { code: "WR-CH02", name: "Pak Tono", role: "Penjaga Warung", age: 48, voiceId: "Charon", locked: true, traits: "Super santai, polos-cerdas, logika lurus yang bikin pembeli melongo.", wardrobeLock: "Kaos hitam polos & celemek cokelat warung", wardrobeKeywords: ["hitam", "celemek"], voiceProfile: "Medium-low, tenang santai, deadpan alami", doNotRules: "Tetap ramah khas warung Indonesia." }
      ],
      worldBible: {
        version: "V1.0",
        locked: false,
        locations: ["Warung kopi/sembako pinggir jalan Indonesia pagi cerah", "Etalase kaca sederhana dengan toples gorengan & kopi saset"],
        recurringProps: ["Gelas kopi panas", "Buku catatan bon", "Sendok aluminium", "Gorengan di piring"],
        visualRules: "Authentic sunlit Indonesian roadside warung, vibrant realistic textures, MCU shot-reverse-shot, NO baked-in subtitles/overlay/kinetic text by default.",
        comedyRules: "Pembeli pesan ribet/salah fokus → penjual jawab harfiah/super logis → eskalasi 2–3s → skakmat deadpan Pak Tono.",
        forbiddenRules: ["Tanpa merendahkan pedagang kecil", "Tanpa kata kasar", "Tanpa mengarang dalil"]
      },
      episodes: [
        { code: "WR001", title: "Kopi Tanpa Gula, Manis Senyumnya", message: "Kurangi gengsi, perjelas kebutuhan.", categoryCode: "A" },
        { code: "WR002", title: "Nasi Goreng Tanpa Nasi", message: "Yang penting jelas tujuan sebelum bertindak.", categoryCode: "A" },
        { code: "WR003", title: "Bon Bulan Lalu Masih Utuh", message: "Utang kecil tetap wajib diingat dan dibayar.", categoryCode: "B" },
        { code: "WR004", title: "Es Teh Hangat", message: "Jangan kebanyakan keinginan yang saling bertabrakan.", categoryCode: "A" },
        { code: "WR005", title: "Kembalian Permen Tiga", message: "Jujur soal receh membangun kepercayaan besar.", categoryCode: "B" },
        { code: "WR006", title: "Minta Diskon Harga Teman", message: "Hargai usaha teman dengan bayar yang pantas.", categoryCode: "B" },
        { code: "WR007", title: "WiFi Gratis, Pesan Air Putih", message: "Punya malu itu tanda akhlak baik.", categoryCode: "C" },
        { code: "WR008", title: "Gorengan Lima, Ngambil Tujuh", message: "Kejujuran terlihat saat tak ada yang melihat.", categoryCode: "C" }
      ]
    },
    {
      id: "TK",
      code: "TK",
      name: "Basa-Basi Tetangga Komplek",
      slogan: "Ketemu di Pagar, Pesannya Kena.",
      badge: "✨ Bonus Viral",
      desc: "Obrolan singkat di pagar rumah soal pamer halus, gosip halus, & jawaban adem cerdas.",
      durationSec: 15,
      sceneCount: 1,
      aspectRatio: "9:16",
      format: "DIALOGUE",
      categories: { A: "A. Pamer Halus", B: "B. Gosip & Empati" },
      characters: [
        { code: "TK-CH01", name: "Bu Susi", role: "Tetangga Antusias", age: 38, voiceId: "Sadachbia", locked: true, traits: "Ramah, heboh, suka penasaran/merendah untuk pamer halus.", wardrobeLock: "Gamis motif biru muda & jilbab navy longgar", wardrobeKeywords: ["biru", "navy"], voiceProfile: "Medium-lively, cepat, ekspresif", doNotRules: "Bukan antagonis jahat; tetap lucu & manusiawi." },
        { code: "TK-CH02", name: "Bu Rina", role: "Tetangga Adem", age: 35, voiceId: "Callirrhoe", locked: true, traits: "Tenang, sopan, senyum tipis, jawaban cerdas penyejuk suasana.", wardrobeLock: "Gamis dusty pink longgar & jilbab krem syar'i", wardrobeKeywords: ["pink", "krem"], voiceProfile: "Calm, hangat, jelas, deadpan halus", doNotRules: "Jangan membalas nyinyir dengan menghina balik." }
      ],
      worldBible: {
        version: "V1.0",
        locked: false,
        locations: ["Depan pagar rumah komplek Indonesia pagi hari", "Teras kecil dengan pot tanaman hijau"],
        recurringProps: ["Tas belanja pasar", "Sapu lidi", "Botol minum"],
        visualRules: "Bright morning Indonesian neighborhood, warm natural skin tones, MCU shot-reverse-shot, NO baked-in subtitles/overlay/kinetic text by default.",
        comedyRules: "Basa-basi nyindir/pamer halus → tanggapan polos logis → tamparan lembut yang bikin mikir & senyum.",
        forbiddenRules: ["Tanpa ghibah kejam/fitnah", "Tanpa body shaming", "Jangan mengarang dalil"]
      },
      episodes: [
        { code: "TK001", title: "Cuma Beli Mobil Biasa", message: "Bersyukur tanpa membuat orang lain merasa kecil.", categoryCode: "A" },
        { code: "TK002", title: "Dengar-Dengar Si Anu...", message: "Hentikan gosip sebelum jadi dosa.", categoryCode: "B" },
        { code: "TK003", title: "Anakku Rangking Satu", message: "Setiap anak punya jalan tumbuh yang berbeda.", categoryCode: "A" },
        { code: "TK004", title: "Pinjam Sebentar, Lupa Balikin", message: "Amanah kecil menjaga rukun tetangga.", categoryCode: "B" },
        { code: "TK005", title: "Nanya Harga Baju Terus", message: "Sopan santun lebih mahal dari merek barang.", categoryCode: "A" }
      ]
    }
  ]);

  const DURATION_PRESETS = Object.freeze([10, 12, 15, 20, 30, 60]);
  const SCENE_COUNT_PRESETS = Object.freeze([1, 2, 3, 4, 6]);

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

  function estimateDialogueTiming(scriptText, durationSec = 10, isComedy = true) {
    const words = countWords(scriptText);
    const dur = Math.max(3, Number(durationSec) || 10);
    const minWords = Math.round(dur * 1.4);
    const idealMax = Math.round(dur * (isComedy ? 3.2 : 2.6));
    const hardMax = Math.round(dur * (isComedy ? 3.6 : 3.0));
    const wps = isComedy ? 2.85 : 2.35;
    const estSec = words === 0 ? 0 : +(words / wps).toFixed(1);
    let level = "ok";
    let message = `Pas untuk ${dur} detik (${words} kata ≈ ${estSec} dtk bicara ${isComedy ? "tektokan cepat" : "natural"} + jeda reaksi).`;
    if (words === 0) {
      level = "muted";
      message = "Belum ada dialog untuk dihitung durasinya.";
    } else if (words < minWords) {
      level = "warn";
      message = `Agak pendek (${words} kata ≈ ${estSec} dtk). Tambahkan tektokan singkat agar ${dur} detik terasa hidup.`;
    } else if (words > hardMax) {
      level = "bad";
      message = `Terlalu panjang! (${words} kata ≈ ${estSec} dtk). Risiko cepat/terpotong di video ${dur} dtk — pangkas ke ≤ ${idealMax} kata.`;
    } else if (words > idealMax) {
      level = "warn";
      message = `Cukup padat (${words} kata ≈ ${estSec} dtk). Pastikan jeda punchline ${dur} detik tetap lega.`;
    }
    return { words, estSec, durationSec: dur, minWords, idealMax, hardMax, level, message };
  }

  function scoreScriptQuality(proj, ep, scriptText) {
    const raw = String(scriptText || "").trim();
    const dur = Math.max(5, Number(proj?.productionSpec?.durationSec) || 10);
    const sceneCount = Math.max(1, Number(proj?.productionSpec?.sceneCount) || 1);
    const totalDur = dur * sceneCount;
    const isComedy = (proj?.productionSpec?.format || "DIALOGUE") === "DIALOGUE";
    if (!raw) {
      return { score: 0, grade: "-", level: "muted", turns: 0, issues: ["Naskah masih kosong."], tips: ["Klik ✨ Buat dengan AI atau 📋 Template Starter."] };
    }
    const lineRows = raw.split(/\r?\n/).map((l) => l.trim()).filter((l) => {
      if (!l || /^\[.*\]$/.test(l) || /^\([^)]*\)$/.test(l)) return false;
      if (/^(catatan|arahan|pesan\s*inti|durasi|total|scene\s*\d+\s*$)/i.test(l)) return false;
      const cleaned = l
        .replace(/^[-•*]\s+/, "")
        .replace(/^[\[(]?\d+(?:\.\d+)?\s*[–\-]\s*\d+(?:\.\d+)?\s*(?:s|dtk|detik|seconds?)?[\])]?\s*:?\s*/i, "");
      return /^[A-Za-zÀ-ÖØ-öø-ÿ][^:]{0,36}:\s*.+/.test(cleaned);
    });
    const turns = lineRows.length;
    const timing = estimateDialogueTiming(raw, totalDur, isComedy);
    let score = 0;
    const issues = [];
    const tips = [];

    // 1. Turn count / ping-pong energy (30 pts)
    const minGoodTurns = isComedy ? (totalDur <= 12 ? 4 : (totalDur <= 22 ? 5 : Math.max(4, sceneCount * 3))) : 2;
    if (turns >= minGoodTurns) score += 30;
    else if (turns >= 3) { score += 18; issues.push(`Giliran dialog kurang rapat (${turns} baris, ideal ≥${minGoodTurns}).`); tips.push("Pecah kalimat panjang menjadi tektokan pendek 2–7 kata."); }
    else { score += 6; issues.push(`Dialog terlalu datar (hanya ${turns} baris).`); tips.push("Klik '🔥 Poles Dialog (Punch-Up Pass)' untuk mengubah jadi setup–twist–punchline!"); }

    // 2. Hook / escalation / twist punctuation (20 pts)
    const hasQ = /\?/.test(raw);
    const hasBangOrPause = /!|\.\.\.|…/.test(raw);
    if (hasQ && hasBangOrPause) score += 20;
    else if (hasQ || hasBangOrPause) { score += 12; issues.push("Kurang variasi intonasi tanya (?) & punchline (! / ...)."); }
    else { score += 4; issues.push("Intonasi datar (tanpa ?, !, atau jeda ...)."); }

    // 3. Word timing fit (20 pts)
    if (timing.level === "ok") score += 20;
    else if (timing.level === "warn") { score += 12; issues.push(timing.message); }
    else { score += 4; issues.push(timing.message); }

    // 4. Core message connection (20 pts)
    const stopWords = new Set(["yang", "dan", "dari", "tidak", "bukan", "bisa", "harus", "dengan", "untuk", "akan", "pada", "dalam", "kita", "kamu", "mereka", "lebih", "hanya", "juga", "atau", "kalau", "tapi", "cuma", "bikin", "jadi", "agar", "saat", "bila", "tanpa", "selalu", "sudah", "belum", "masih"]);
    const msgWords = String(ep?.message || "").toLowerCase().replace(/[^\p{L}\p{N}\s]+/gu, " ").split(/\s+/).filter((w) => w.length >= 4 && !stopWords.has(w));
    const lowScript = raw.toLowerCase();
    const hitMsg = msgWords.filter((w) => lowScript.includes(w.slice(0, Math.max(4, w.length - 1))));
    if (!msgWords.length || hitMsg.length >= Math.min(2, msgWords.length)) score += 20;
    else if (hitMsg.length === 1) { score += 13; tips.push(`Perkuat hubungan punchline dengan pesan inti: "${ep.message}".`); }
    else { score += 5; issues.push(`Pesan inti belum terasa di dialog ("${ep?.message || ""}").`); tips.push("Pastikan kalimat punchline penutup menyentuh inti pesan utama."); }

    // 5. Character bible presence (10 pts)
    const chars = proj?.characters || [];
    if (!chars.length) score += 10;
    else {
      const present = chars.filter((c) => lowScript.includes(String(c.name || "").toLowerCase())).length;
      if (present >= chars.length) score += 10;
      else if (present >= 1) { score += 6; issues.push(`Belum semua karakter utama tampil (${present}/${chars.length}).`); }
      else { score += 0; issues.push("Nama karakter dari Character Bible belum muncul."); }
    }

    // 6. YouTube Outlier Retention Penalties (v2.70.0 — 0 token)
    let dupCount = 0;
    let maxDupPct = 0;
    const stopDup = new Set(["yang", "dan", "ini", "itu", "aja", "kok", "sih", "lah", "kan", "ya", "deh", "dong", "loh", "nih", "tuh", "apa", "sudah", "belum", "tidak", "bukan", "jadi", "kalau", "tapi", "sama", "untuk", "dari", "pada"]);
    const normLines = lineRows.map((rawLine) => {
      const spoken = rawLine
        .replace(/^[-•*]\s+/, "")
        .replace(/^[\[(]?\d+(?:\.\d+)?\s*[–\-]\s*\d+(?:\.\d+)?\s*(?:s|dtk|detik|seconds?)?[\])]?\s*:?\s*/i, "")
        .replace(/^[^:]{1,36}:\s*/, "")
        .replace(/^\([^)]*\)\s*/, "")
        .trim();
      const norm = spoken.toLowerCase().replace(/[^\p{L}\p{N}]+/gu, " ").trim();
      const tokens = norm.split(/\s+/).filter((w) => w.length >= 2 && !stopDup.has(w));
      return { spoken, norm, tokens: new Set(tokens) };
    }).filter((x) => x.norm.length >= 12);
    for (let i = 0; i < normLines.length; i++) {
      for (let j = i + 1; j < normLines.length; j++) {
        const a = normLines[i], b = normLines[j];
        let sim = 0;
        if (a.norm === b.norm) sim = 1;
        else if (a.tokens.size >= 4 && b.tokens.size >= 4) {
          let inter = 0;
          a.tokens.forEach((t) => { if (b.tokens.has(t)) inter++; });
          sim = inter / (a.tokens.size + b.tokens.size - inter);
        }
        if (sim >= 0.72) {
          dupCount++;
          maxDupPct = Math.max(maxDupPct, Math.round(sim * 100));
        }
      }
    }
    if (dupCount > 0) {
      score -= 15;
      issues.push(`Ada ${dupCount} dialog berulang/duplikat (${maxDupPct}% mirip) — rawan drop retensi tengah video!`);
      tips.push("Hapus atau ganti kalimat yang berulang menjadi eskalasi konflik/twist baru.");
    }

    let weakIntro = false;
    const firstSpoken = normLines[0]?.spoken || "";
    if (totalDur <= 65 && firstSpoken && /^(halo|hai|hello|hi|assalamu|selamat\s+(?:pagi|siang|sore|malam)|jadi\s+gini|suatu\s+hari|oke\s+guys|teman[\s-]?teman)\b/i.test(firstSpoken)) {
      weakIntro = true;
      score -= 8;
      issues.push("Pembuka lambat/salam datar di detik 0–4 — penonton baru rawan swipe!");
      tips.push("Mulai detik 0.0 langsung dengan suara SFX, konflik, atau kalimat hook tajam.");
    }

    score = Math.min(100, Math.max(0, score));
    const grade = score >= 88 ? "A" : score >= 75 ? "B" : score >= 60 ? "C" : "D";
    const level = score >= 78 ? "ok" : score >= 58 ? "warn" : "bad";
    return { score, grade, level, turns, timing, dupCount, weakIntro, issues, tips };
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

    // 2. Duration / Lip-Sync + Script Critic Score (0-Token)
    const totalDur = (Number(proj.productionSpec?.durationSec) || 10) * Math.max(1, Number(proj.productionSpec?.sceneCount) || 1);
    const timing = estimateDialogueTiming(scriptText, totalDur, (proj.productionSpec?.format || "DIALOGUE") === "DIALOGUE");
    const critic = scoreScriptQuality(proj, ep, scriptText);
    if (scriptText.trim()) {
      checks.push({
        level: timing.level === "bad" ? "bad" : timing.level === "warn" ? "warn" : "ok",
        label: `Timing Lip-Sync (${totalDur}s)`,
        detail: timing.message
      });
      checks.push({
        level: critic.level,
        label: `Skor Mutu Naskah (${critic.score}/100 • Grade ${critic.grade})`,
        detail: critic.issues.length ? critic.issues.join(" ") : `Tektokan kuat (${critic.turns} baris), ritme hidup & pesan inti nyambung!`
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

  // ===== 0-Token Starter Template & Viral AI Drafting Helpers =====
  function getGoldFewShotForProject(proj) {
    const code = String(proj?.code || "").toUpperCase();
    const dur = Number(proj?.productionSpec?.durationSec) || 10;
    const sc = Math.max(1, Number(proj?.productionSpec?.sceneCount) || 1);
    if (code === "CN") {
      return `CONTOH EMAS CUCU & NENEK (${dur}s, tektokan lintas generasi):
0.0–2.4s | RAKA (mengeluh manja): "Nek, WiFi rumah kok lemot banget sih!?"
2.4–4.8s | NENEK SARI (tenang menyeruput teh): "Oh, itu memang disuruh sabar."
4.8–7.2s | RAKA (bingung polos): "Hah? WiFi ada hubungannya sama sabar?"
7.2–9.4s | NENEK SARI (polos tajam): "Tuh, baru muter dua detik aja kamu udah ngomel."
9.4–12.0s | RAKA (nyengir malu): "Ya ampun... kalah telak lagi."
12.0–14.5s | NENEK SARI (deadpan hangat): "Sabar itu diuji hal kecil dulu, baru hal besar."
14.5–15.0s | Hold reaksi Raka garuk kepala.`;
    }
    if (code === "SI") {
      return `CONTOH EMAS SUAMI & ISTRI (${dur}s, tektokan rumah tangga):
0.0–2.5s | BIMA (kaget pelan lihat kardus): "Yang, ini paket siapa lagi? Kok ada tiga?"
2.5–5.0s | RANI (tenang melipat baju): "Itu kebutuhan darurat, Mas."
5.0–7.5s | BIMA (mengintip resi): "Isinya panci... padahal di dapur udah ada lima!"
7.5–9.8s | RANI (senyum polos): "Yang lima warna hitam. Ini warna sage!"
9.8–12.5s | BIMA (pasrah kocak): "Oalah... panci aja punya mood warna."
12.5–14.6s | RANI (deadpan manis): "Iya, biar jujur sama kebutuhan dulu sebelum checkout lagi."
14.6–15.0s | Hold reaksi Bima melongo tipis.`;
    }
    if (code === "WR") {
      return `CONTOH EMAS WARUNG SALAH PESAN (${dur}s, tektokan cepat):
0.0–2.0s | DODI (buru-buru): "Pak, kopi hitam tanpa gula, tapi manis ya!"
2.0–4.0s | PAK TONO (datar): "Manis dari mana, Mas?"
4.0–6.0s | DODI (percaya diri): "Ya dari senyum Bapak!"
6.0–8.0s | PAK TONO (serius deadpan): "Wah, itu nambah biaya lima ribu."
8.0–9.8s | DODI (kaget): "Lho, kok mahal banget?!"
9.8–11.7s | PAK TONO (santai): "Biar jelas kebutuhannya dulu, jangan ngomong gengsi."
11.7–12.0s | Hold reaksi Dodi salah tingkah.`;
    }
    return `CONTOH EMAS TEKTOKAN VIRAL (${dur}s${sc > 1 ? ` × ${sc} scene` : ""}, 6 giliran cepat):
0.0–2.0s | HASAN (percaya diri polos): "Fik, mulai besok aku mau bangun subuh!"
2.0–4.0s | FIKRI (tenang): "Alhamdulillah. Alarm sudah dipasang?"
4.0–5.7s | HASAN (angkat 5 jari): "Sudah! Lima alarm!"
5.7–6.8s | FIKRI (datar): "Terus berhasil bangun?"
6.8–7.8s | HASAN (polos): "Berhasil... bangunin tetangga!"
7.8–9.7s | FIKRI (deadpan): "Wah, kamu belum disiplin. Tapi sudah bermanfaat buat lingkungan."
9.7–10.0s | Hold reaksi Hasan malu-polos.`;
  }

  function buildStarterTemplate(proj, ep, work, stageId) {
    const ch1 = proj.characters?.[0];
    const ch2 = proj.characters?.[1];
    const n1 = ch1 ? ch1.name : "Hasan";
    const n2 = ch2 ? ch2.name : "Fikri";
    const c1 = ch1 ? `${ch1.code} ${ch1.name} (${ch1.wardrobeLock || "koko olive"})` : "Tokoh 1";
    const c2 = ch2 ? `${ch2.code} ${ch2.name} (${ch2.wardrobeLock || "koko navy"})` : "Tokoh 2";
    const loc = proj.worldBible?.locations?.[0] || "teras rumah sederhana dengan cahaya pagi hangat";
    const dur = Number(proj.productionSpec?.durationSec) || 10;
    const scCount = Math.max(1, Number(proj.productionSpec?.sceneCount) || 1);
    const ratio = proj.productionSpec?.aspectRatio || "9:16";
    const t1 = +(dur * 0.2).toFixed(1);
    const t2 = +(dur * 0.4).toFixed(1);
    const t3 = +(dur * 0.58).toFixed(1);
    const t4 = +(dur * 0.72).toFixed(1);
    const t5 = +(dur * 0.96).toFixed(1);

    if (stageId === "concept") {
      return [
        `Premis (${ep.code} — ${ep.title} • ${scCount} scene × ${dur}s):`,
        `Di ${loc}, ${n1} percaya diri soal "${ep.title}". ${n2} memancing dengan pertanyaan tenang lalu membalikkan ekspektasi lewat twist lucu.`,
        `Hook 0–2s: Klaim/keluhan spontan ${n1} yang langsung relate.`,
        `Twist & Payoff: Penonton tertawa dulu, lalu tersadar pesan inti: "${ep.message}".`
      ].join("\n");
    }
    if (stageId === "script") {
      return [
        `0.0–${t1}s | ${n1.toUpperCase()} (percaya diri polos): "Serius nih, soal ${ep.title.toLowerCase()}, aku sudah siap!"`,
        `${t1}–${t2}s | ${n2.toUpperCase()} (tenang): "Bagus. Sudah mulai dari langkah pertama?"`,
        `${t2}–${t3}s | ${n1.toUpperCase()} (bangga lucu): "Sudah! Aku sudah bikin rencananya di kepala!"`,
        `${t3}–${t4}s | ${n2.toUpperCase()} (datar): "Terus hasilnya mana?"`,
        `${t4}–${t5}s | ${n1.toUpperCase()} (polos): "Masih... nunggu mood bagus."`,
        `${t5}–${dur}.0s | ${n2.toUpperCase()} (deadpan hangat): "${ep.message}"`
      ].join("\n");
    }
    if (stageId === "storyboard") {
      return [
        `Format: ${ratio} • ${scCount} Scene × ${dur} detik • Lokasi: ${loc}`,
        `0.0–${t1}s (Hook): MCU ${n1} antusias bicara sambil gestur tangan spontan.`,
        `${t1}–${t2}s (Setup): Reverse-shot MCU ${n2} tenang menanggapi.`,
        `${t2}–${t3}s (Eskalasi): Cut ke ${n1} makin bangga dengan alasan lucunya.`,
        `${t3}–${t4}s (Twist): Shot cepat ${n2} menatap datar lalu ${n1} keceplosan polos.`,
        `${t4}–${dur}.0s (Punchline & Hold): ${n2} melempar pesan "${ep.message}", tahan reaksi malu ${n1} 0.3s. Video bersih tanpa teks/subtitle.`
      ].join("\n");
    }
    if (stageId === "prompt") {
      return [
        `Create a ${dur}-second vertical ${ratio} (${ratio === "9:16" ? "1080x1920" : "1920x1080"}) cinematic realistic Indonesian comedy video.`,
        `PROJECT: ${ep.code} — ${ep.title}.`,
        `CHARACTER CONTINUITY: ${c1}; ${c2}. Preserve exact facial identities, ages, hairstyles and wardrobe throughout.`,
        `LOCATION: ${loc}. Natural warm morning light, clean shot-reverse-shot MCUs.`,
        `TIMED DIALOGUE — KEEP EXACTLY AS WRITTEN:`,
        (work.stages.script?.content || `${n1}: "..."\n${n2}: "..."`),
        `TEXT / SUBTITLES: OFF (clean video — NO subtitles, NO overlay text, NO kinetic typography).`,
        `NEGATIVE CONSTRAINTS: No character identity changes, no wardrobe changes, no extra speaking characters, no random dialogue, no subtitles generated with incorrect spelling, no artificial laughter, no background music overpowering dialogue, no abrupt ending.`
      ].join("\n");
    }
    return `Catatan QC ${ep.code}: Cek Skor Naskah ≥78, konsistensi kostum, lip-sync ${scCount}×${dur}s, tanpa subtitle/overlay default, dalil aman, & pesan "${ep.message}" kena di punchline.`;
  }

  function buildAiPromptForStage(proj, ep, work, stageId) {
    const canon = (proj.characters || []).map((c) => `- ${c.code} ${c.name} (${c.age}, ${c.role}, voiceId:${c.voiceId || "auto"}): ${c.traits}. Kostum terkunci: ${c.wardrobeLock}. Suara: ${c.voiceProfile}. Larangan: ${c.doNotRules}`).join("\n");
    const wb = proj.worldBible || {};
    const dur = Number(proj.productionSpec?.durationSec) || 10;
    const scCount = Math.max(1, Number(proj.productionSpec?.sceneCount) || 1);
    const totalDur = dur * scCount;
    const ratio = proj.productionSpec?.aspectRatio || "9:16";
    const turnsGuide = totalDur <= 12 ? "5–6 giliran cepat" : (totalDur <= 22 ? "6–9 giliran cepat" : `4–6 giliran per scene (${scCount} scene)`);
    const rules = (proj.masterPromptRules || []).map((r) => `- ${r}`).join("\n");
    const sysText = [
      `Anda adalah Showrunner & Penulis Komedi Mikro Viral Indonesia untuk serial "${proj.name}" (${proj.code}).`,
      `Gaya wajib: Hook 0–2s → Setup → Eskalasi/Gestur → Pivot → Twist → Punchline + Pesan Inti → Hold Reaksi 0.3s.`,
      `Patuhi penuh Character Bible, World Bible, dan jangan pernah mengarang ayat/hadis/dalil.`,
      `Tulis langsung hasil siap pakai tanpa basa-basi pembuka ("Berikut adalah..." dilarang).`,
      getGoldFewShotForProject(proj),
      rules ? `Prinsip Master Prompt:\n${rules}` : ""
    ].filter(Boolean).join("\n\n");

    const ctx = [
      `EPISODE: ${ep.code} — ${ep.title}`,
      `PESAN UTAMA (WAJIB MENDARAT ALAMI DI PUNCHLINE PENUTUP): ${ep.message}`,
      `SPESIFIKASI: ${scCount} scene × ${dur} detik (Total ${totalDur} detik), Rasio ${ratio}, Default Video = TANPA Subtitle/Overlay/Kinetic Typography`,
      canon ? `CHARACTER BIBLE TERKUNCI:\n${canon}` : "",
      wb.locations?.length ? `LOKASI TETAP (pilih yang terang & aktif untuk obrolan tatap muka!): ${wb.locations.join("; ")}` : "",
      wb.comedyRules ? `ATURAN KOMEDI: ${wb.comedyRules}` : "",
      wb.forbiddenRules?.length ? `LARANGAN: ${wb.forbiddenRules.join("; ")}` : "",
      work.stages.concept?.content ? `KONSEP (v${work.stages.concept.version}):\n${work.stages.concept.content}` : "",
      work.stages.script?.content ? `NASKAH DIALOG (v${work.stages.script.version}):\n${work.stages.script.content}` : "",
      work.stages.storyboard?.content ? `STORYBOARD (v${work.stages.storyboard.version}):\n${work.stages.storyboard.content}` : ""
    ].filter(Boolean).join("\n\n");

    const tasks = {
      concept: `Susun TAHAP 1: KONSEP & HOOK untuk ${ep.code} (singkat tajam, maks 120 kata): 1) Lokasi terang yang mendukung tatap muka, 2) Hook 0–2 dtk, 3) Eskalasi → Twist → Punchline yang langsung melahirkan pesan inti "${ep.message}".`,
      script: `Susun TAHAP 2: NASKAH DIALOG TEKTOKAN untuk ${ep.code} (${turnsGuide}, total ±${Math.round(totalDur * 2.1)}–${Math.round(totalDur * 3.1)} kata spoken!). DILARANG menulis hanya 2 baris panjang datar! WAJIB format timestamp tiap baris seperti Contoh Emas:\n0.0–2.0s | NAMA (emosi/gestur mikro): "dialog"\nAkhiri dengan Hold Reaksi 0.3s. Pesan "${ep.message}" wajib terasa jelas di punchline penutup (bukan ceramah kaku!).`,
      storyboard: `Susun TAHAP 3: STORYBOARD ${ratio} (${scCount} scene × ${dur} dtk) selaras persis dengan timestamp Naskah Dialog. Cantumkan clean shot-reverse-shot MCU, gestur mikro, lokasi terang konsisten, dan penutup reaksi 0.3s. Catat: Video bersih tanpa subtitle/overlay/kinetic default.`,
      prompt: `Susun TAHAP 4: PROMPT VIDEO GOOGLE FLOW SIAP PAKAI (Bahasa Inggris, ringkas fokus seperti benchmark profesional): PROJECT, CHARACTER CONTINUITY (sebut kode karakter & kata kunci kostum persis), LOCATION, VISUAL & PERFORMANCE, blok "TIMED DIALOGUE — KEEP EXACTLY AS WRITTEN" (salin verbatim dari Tahap 2 dengan timestamp persis!), AUDIO (karakter suara asli tiap tokoh sesuai Character Bible — JANGAN ditukar!), CAMERA, NEGATIVE CONSTRAINTS (no character identity changes, no wardrobe changes, no extra speaking characters, no random dialogue, no subtitles generated with incorrect spelling, no artificial laughter, no background music overpowering dialogue, no abrupt ending), dan IMPORTANT: Preserve the approved dialogue verbatim.`,
      qc: `Susun evaluasi TAHAP 5 (ringkas): nilai kekuatan hook 0–2s, kelucuan twist, hubungan awal-akhir ke pesan "${ep.message}", akurasi suara Character Bible, timing lip-sync ${totalDur}s, dan saran final 1–2 kalimat.`
    };

    return { sysText, userPrompt: `${ctx}\n\nTUGAS ANDA:\n${tasks[stageId] || tasks.concept}` };
  }

  async function polishScriptWithAI(proj, ep, work, currentText = "") {
    const bridge = window.TKS_GOV_BRIDGE;
    if (!bridge || typeof bridge.generateText !== "function") {
      toast("Bridge AI belum siap. Muat ulang halaman (Ctrl+Shift+R).");
      return false;
    }
    const baseScript = String(currentText || work.stages.script?.content || "").trim();
    if (!baseScript) {
      toast("Isi atau buat draf Naskah Dialog dulu sebelum dipoles.");
      return false;
    }
    if (work.stages.script?.status === "LOCKED") {
      toast("Tahap Naskah sedang LOCKED. Buka kunci dulu untuk memoles.");
      return false;
    }
    const dur = Number(proj.productionSpec?.durationSec) || 10;
    const scCount = Math.max(1, Number(proj.productionSpec?.sceneCount) || 1);
    const totalDur = dur * scCount;
    const canon = (proj.characters || []).map((c) => `${c.name} (${c.role}): ${c.traits}; suara: ${c.voiceProfile}`).join("\n");
    const t0 = Date.now();
    aiBusyStage = "script";
    aiBusyMsg = "🔥 Script Doctor sedang memoles punchline & ritme dialog...";
    renderModalContent();
    try {
      const sysText = [
        `Anda adalah Script Doctor Komedi Mikro Indonesia kelas atas. Tugas Anda: poles dialog datar menjadi tektokan viral (${totalDur <= 12 ? "5–6 giliran" : "6–9 giliran"}) yang tajam, lucu, dan langsung menyentuh pesan inti tanpa terdengar menggurui.`,
        `Jangan ganti watak/suara tokoh! Balas HANYA naskah hasil polesan dalam format: "0.0–2.0s | NAMA (emosi/gestur): \"dialog\"" + baris akhir Hold Reaksi 0.3s.`,
        getGoldFewShotForProject(proj)
      ].join("\n\n");
      const userPrompt = [
        `EPISODE: ${ep.code} — ${ep.title}`,
        `PESAN UTAMA (WAJIB TERASA DI PUNCHLINE PENUTUP): ${ep.message}`,
        `DURASI TOTAL: ${totalDur} detik (${scCount} scene × ${dur} dtk, ideal ${Math.round(totalDur * 2.1)}–${Math.round(totalDur * 3.1)} kata spoken)`,
        canon ? `KARAKTER:\n${canon}` : "",
        `NASKAH LAMA YANG HARUS DIPOLES:\n${baseScript}`,
        `Perbaiki kelemahan: ubah kalimat panjang datar jadi celetukan cepat 2–8 kata, bangun Setup → Eskalasi → Pivot → Twist → Punchline + Pesan Inti → Hold Reaksi!`
      ].filter(Boolean).join("\n\n");
      const res = await bridge.generateText({ sysText, userPrompt, taskTier: "AUTO" });
      const polished = String(res?.text || "").trim();
      if (!polished) throw new Error("Respons AI kosong.");
      const prov = res?.provider || "AI";
      recordUsage(prov, res?.usedModel || "", true, Date.now() - t0, `${ep.code}/punchup`);
      saveStageVersion(proj, work, "script", polished, `🔥 Poles Dialog Punch-Up (${prov})`);
      work.stages.script.status = "AWAITING_APPROVAL";
      work.overallStatus = computeOverallStatus(work);
      saveNow();
      toast(`🔥 Dialog dipoles (${prov})! Bandingkan di 'Diff' & tinjau sebelum Setujui.`);
      return true;
    } catch (err) {
      recordUsage("AI_ERROR", "", false, Date.now() - t0, String(err?.message || err));
      toast(`⚠ Gagal memoles dialog: ${String(err?.message || err).slice(0, 90)}`);
      return false;
    } finally {
      aiBusyStage = "";
      aiBusyMsg = "";
      renderModalContent();
    }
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

    // Inline Flexible Duration & Multi-Scene Spec Editor (10s/12s/15s/20s/30s/60s + 1–12 scenes!)
    const spec = proj.productionSpec || (proj.productionSpec = { durationSec: 10, sceneCount: 1, aspectRatio: "9:16", format: "DIALOGUE" });
    const curDur = Number(spec.durationSec) || 10;
    const curScenes = Math.max(1, Number(spec.sceneCount) || 1);
    const specCard = el("div", { className: "gov-card" },
      el("div", { className: "gov-row-between" },
        el("strong", { style: "font-size:12.5px", text: `⚙ Spesifikasi Durasi & Multi-Scene (${proj.code})` }),
        el("span", { className: "gov-sub", text: `Total per Ep: ${curScenes} × ${curDur}s = ${curScenes * curDur} dtk • ${spec.aspectRatio || "9:16"} • Video Bersih (No Subtitle/Overlay Default)` })
      ),
      el("div", { className: "gov-row-wrap", style: "margin-top:6px;align-items:center;gap:6px" },
        el("span", { className: "gov-sub", style: "font-weight:700", text: "Durasi/Scene:" }),
        ...DURATION_PRESETS.map((s) => el("button", {
          type: "button",
          className: `chip ${curDur === s ? "active" : ""}`,
          style: "min-height:30px;padding:3px 9px;font-size:11.5px",
          text: `${s}s`,
          onClick: () => { spec.durationSec = s; proj.updatedAt = nowIso(); scheduleSave(); renderModalContent(); }
        })),
        el("input", {
          type: "number", min: 5, max: 120, value: String(curDur), className: "gov-input",
          style: "width:70px;min-height:30px;padding:3px 6px;font-size:12px",
          title: "Durasi kustom per scene (5–120 detik)",
          onChange: (e) => {
            const v = Math.min(120, Math.max(5, parseInt(e.target.value, 10) || 10));
            spec.durationSec = v; proj.updatedAt = nowIso(); scheduleSave(); renderModalContent();
          }
        }),
        el("span", { className: "gov-sub", style: "font-weight:700;margin-left:6px", text: "Scene:" }),
        ...SCENE_COUNT_PRESETS.map((sc) => el("button", {
          type: "button",
          className: `chip ${curScenes === sc ? "active" : ""}`,
          style: "min-height:30px;padding:3px 9px;font-size:11.5px",
          text: `${sc}`,
          onClick: () => { spec.sceneCount = sc; proj.updatedAt = nowIso(); scheduleSave(); renderModalContent(); }
        })),
        el("input", {
          type: "number", min: 1, max: 12, value: String(curScenes), className: "gov-input",
          style: "width:60px;min-height:30px;padding:3px 6px;font-size:12px",
          title: "Jumlah scene per episode (1–12)",
          onChange: (e) => {
            const v = Math.min(12, Math.max(1, parseInt(e.target.value, 10) || 1));
            spec.sceneCount = v; proj.updatedAt = nowIso(); scheduleSave(); renderModalContent();
          }
        })
      )
    );
    wrap.appendChild(specCard);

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
          el("div", { className: "gov-sub", text: `Kirim ${proj.productionSpec?.sceneCount || 1} scene × ${proj.productionSpec?.durationSec || 10}s (${proj.productionSpec?.aspectRatio || "9:16"}) + DNA karakter terkunci + Naskah Verbatim (tidak ditulis ulang AI!). Default: Tanpa Subtitle/Overlay/Kinetic.` })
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
    const scoreBox = el("div", { className: "gov-sub" });
    if (stageObj.id === "script") {
      const totalDur = (Number(proj.productionSpec?.durationSec) || 10) * Math.max(1, Number(proj.productionSpec?.sceneCount) || 1);
      const upd = () => {
        const tm = estimateDialogueTiming(editor.value, totalDur, (proj.productionSpec?.format || "DIALOGUE") === "DIALOGUE");
        timingBox.className = `gov-inline-alert gov-st-${tm.level}`;
        timingBox.textContent = `⏱ ${tm.message}`;
        const cr = scoreScriptQuality(proj, ep, editor.value);
        scoreBox.className = `gov-inline-alert gov-st-${cr.level}`;
        scoreBox.textContent = `🎯 Skor Mutu Naskah: ${cr.score}/100 (Grade ${cr.grade} • ${cr.turns} baris)${cr.issues.length ? " — " + cr.issues[0] : " — Tektokan tajam & pesan inti kena!"}`;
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
      stageObj.id === "script"
        ? el("button", {
            className: "gov-btn-punch",
            type: "button",
            disabled: stData.status === "LOCKED" || !!aiBusyStage,
            title: "Poles dialog datar menjadi tektokan viral (Setup → Eskalasi → Twist → Punchline + Pesan Inti)",
            text: "🔥 Poles Dialog (Punch-Up)",
            onClick: async () => {
              await polishScriptWithAI(proj, ep, work, editor.value);
            }
          })
        : null,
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
        title: "Isi cepat contoh tektokan lokal sesuai judul, pesan & karakter terkunci (offline/hemat kuota)",
        onClick: () => {
          const tpl = buildStarterTemplate(proj, ep, work, stageObj.id);
          if (editor.value.trim() && !confirm("Ganti isi editor dengan Template Starter? Versi lama tetap aman di Riwayat Versi.")) return;
          saveStageVersion(proj, work, stageObj.id, tpl, "Template Starter 0-Token");
          renderModalContent();
          toast("✓ Template Starter diisi — silakan edit, poles, atau klik Setujui!");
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
      stageObj.id === "script" ? scoreBox : null,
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

    // YouTube Shorts Publish Pack (v2.70.0 — Outlier Packaging & Pinned Comment)
    const epPrefixWarn = el("div", { className: "gov-inline-alert gov-st-warn", style: "display:none;font-size:11.5px" });
    const updateTitleWarn = (val) => {
      const hasEp = /^(?:ep(?:isode)?\.?|eps\.?|part|orps)\s*#?\d+/i.test(String(val || "").trim());
      epPrefixWarn.style.display = hasEp ? "" : "none";
      if (hasEp) epPrefixWarn.textContent = "⚠ Hindari kode EPxxx di awal judul Shorts! Penonton baru cenderung menganggap harus nonton episode sebelumnya. Gunakan format 'POV: ...' atau konflik langsung.";
    };
    const pTitle = el("input", { type: "text", className: "gov-input", placeholder: "Judul Viral Shorts (tanpa EPxxx di depan, mis. POV: ... • ≤60 karakter)", value: work.publishPack?.ytTitle || "", onInput: (e) => { updateTitleWarn(e.target.value); }, onChange: (e) => { work.publishPack.ytTitle = e.target.value; updateTitleWarn(e.target.value); scheduleSave(); } });
    updateTitleWarn(pTitle.value);
    const pDesc = el("textarea", { className: "gov-textarea", rows: 2, placeholder: "Deskripsi singkat + pesan utama (kode episode cukup taruh di akhir)", value: work.publishPack?.ytDesc || "", onChange: (e) => { work.publishPack.ytDesc = e.target.value; scheduleSave(); } });
    const pTags = el("input", { type: "text", className: "gov-input", placeholder: "#ORPS #ObrolanRecehPesanSerius #KomediIslami", value: work.publishPack?.tags || "", onChange: (e) => { work.publishPack.tags = e.target.value; scheduleSave(); } });
    const pPinned = el("textarea", { className: "gov-textarea", rows: 2, placeholder: "💬 Komentar Sematan (Pinned Comment) pemicu komentar/tag teman (wajib dipasang saat rilis!)", value: work.publishPack?.pinnedComment || "", onChange: (e) => { work.publishPack.pinnedComment = e.target.value; scheduleSave(); } });
    const pUrl = el("input", { type: "url", className: "gov-input", placeholder: "URL Video Tayang (jika sudah upload)", value: work.publishPack?.url || "", onChange: (e) => { work.publishPack.url = e.target.value; scheduleSave(); } });

    wrap.appendChild(el("details", { className: "quota-details" },
      el("summary", { text: "📺 Paket Publikasi YouTube Shorts, Pinned Comment & Laporan 11-Bagian" }),
      el("div", { className: "gov-stack", style: "margin-top:8px" },
        pTitle, epPrefixWarn, pDesc, pTags, pPinned,
        el("div", { className: "gov-row-wrap" },
          el("button", { className: "btn-outline gov-btn-sm", type: "button", text: "💡 Saran Pinned Comment", onClick: () => {
            const cNames = (proj?.characters || []).map((c) => c.name).filter(Boolean);
            const sug = cNames.length >= 2
              ? `Kalau kejadian "${ep.title || "ini"}" di rumahmu, kamu Tim ${cNames[0]} atau Tim ${cNames[1]}? Tag orangnya di komentar! 😂👇`
              : `Pernah mengalami situasi "${ep.title || "seperti ini"}"? Tulis ceritamu di komentar atau tag teman yang cocok! 👇`;
            work.publishPack.pinnedComment = sug;
            pPinned.value = sug;
            scheduleSave();
            toast("✓ Saran komentar sematan siap!");
          } }),
          el("button", { className: "btn-outline gov-btn-sm", type: "button", text: "📋 Salin Pinned Comment", onClick: () => copyText(pPinned.value || work.publishPack?.pinnedComment || "", "Komentar sematan disalin!") })
        ),
        pUrl,
        el("div", { className: "gov-sub", text: "📅 Ritme upload channel baru: beri jeda 6–12 jam (1–2 Shorts/hari) agar tiap video mendapat dorongan algoritma sendiri." }),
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
        el("h3", { text: "📘 Manual Lengkap Modul Serial, Master List Lock & QC (v2.65.0)" }),
        el("div", { className: "gov-sub", style: "margin-top:4px", text: "Baru di v2.65.0: Preset Viral (Cucu & Nenek, Suami Istri, Warung Salah Pesan, Tetangga Kepo), Multi-Scene & Durasi Bebas (10–60s × 1–12 scene), Poles Dialog (Punch-Up), Skor Mutu Naskah 0–100, Kunci Dialog Verbatim, & Default Video Bersih (Tanpa Subtitle/Overlay/Kinetic)." }),
        el("div", { style: "margin-top:10px" },
          step("Langkah 1 — Pastikan API AI Aktif (Gratis)", "Cek tombol atas '10/10 Key' (Gemini), OpenRouter, atau Groq (wajib isi Base URL Worker Proxy). Tanpa API aktif, Anda tetap bisa memakai tombol '📋 Template Starter (0 Token)' untuk belajar/uji alur."),
          step("Langkah 2 — Tinjau Master List atau Pilih Template Viral (Tab 1)", "Seluruh 100 episode ORPS (ORPS001–ORPS100) sudah dimuat verbatim. Untuk tema lain, klik '+ Proyek Baru' lalu pilih Template Viral (Cucu & Nenek, Suami Istri, Warung Salah Pesan, Tetangga Kepo) atau Custom. Atur durasi (10–60 dtk) & jumlah scene (1–12 scene) di kartu Spesifikasi Produksi, lalu klik '🔒 Setujui & Kunci Master List'."),
          step("Langkah 3 — Cek Character Bible & World Bible (Tab 2)", "Pastikan karakter utama (mis. ORPS-CH01 Hasan koko olive & ORPS-CH02 Fikri koko navy), lokasi tetap, dan daftar larangan sudah LOCKED. Data ini otomatis dikirim ke AI setiap kali Anda klik Buat dengan AI atau Lanjut ke Video Studio."),
          step("Langkah 4 — Pilih Episode & Klik 'Kerjakan →'", "Masuk ke Tab 3 'Kerja Episode'. Perhatikan 5 titik progres (• • • • •): abu-abu = kosong/draft, kuning = menunggu acc, hijau = disetujui, biru = terkunci."),
          step("Langkah 5 — Isi Draf & Poles Dialog dengan AI (BUKAN Ketik Manual!)", "Di kotak kerja tahap, gunakan: (a) '✨ Buat dengan AI' per tahap, (b) '⚡ Buat Paket AI (Tahap 1–4)' sekaligus, (c) '🔥 Poles Dialog (Punch-Up)' di Tahap 2 agar tektokan datar naik level (Hook → Eskalasi → Twist → Punchline + Pesan Inti), atau (d) '📋 Template Starter (0 Token)'."),
          step("Langkah 6 — Review, Edit & Save Versi (AI Tidak Pernah Self-Approve)", "Hasil AI selalu berstatus AWAITING APPROVAL. Anda boleh mengedit teks lalu klik '💾 Simpan Versi Baru' (versi lama aman & bisa dibandingkan dengan tombol 'Diff' atau dipulihkan)."),
          step("Langkah 7 — Cek Lip-Sync, Skor Mutu & Verifikasi Dalil", "Di Tahap 2 (Naskah Dialog), cek kotak Timing (hijau ±1.9–3.2 kata/detik, fleksibel untuk durasi 10–60 dtk & multi-scene) dan Skor Mutu Naskah (0–100, target Grade A/B). Jika memakai ayat/hadis, pilih 'Dalil Terverifikasi' dan isi sumbernya (QS./HR.); jika moral umum, pilih 'Tanpa Dalil Eksplisit'."),
          step("Langkah 8 — Setujui Bertahap (Gatekeeper 1 → 5)", "Klik '✓ Setujui (APPROVED)' — sistem otomatis menolak jika kotak masih kosong! Setelah disetujui, aplikasi otomatis melompat ke tahap berikutnya. Pada Tahap 5 (QC & Final), centang seluruh 10 poin QC lalu klik '🏁 Tandai COMPLETED'."),
          step("Langkah 9 — Lanjut Produksi ke Video Studio (Default Video Bersih)", "Di kotak hijau '🚀 Lanjut Produksi ke Video Studio': pilih '🎬 Video Tunggal', '📺 Video Berseri', atau '⚡ Auto-Dracin'. Dialog Tahap 2 otomatis dikunci VERBATIM (TIMED DIALOGUE), karakter & durasi/jumlah scene tersinkron, dan default video bersih (No Subtitle, No Overlay, No Kinetic Typography — tetap bisa Anda nyalakan manual kapan saja!)."),
          step("Langkah 10 — Ekspor Laporan, Render & Backup Drive", "Setelah jadi di Video Studio, lanjutkan generate gambar (CF FLUX / Gemini / Google Flow), Audio VO, & Render MP4. Kembali ke Tab 5 'Audit & Kuota' untuk ekspor JSON Governance atau tekan Backup Google Drive agar seluruh serial ikut aman lintas perangkat.")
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
          el("li", null, el("b", { text: "Kenapa kotak kosong padahal status APPROVED? " }), "Di versi lama (v2.63.0), tombol Setujui belum memblokir kotak kosong. Kini (v2.64.0+) akan muncul peringatan kuning — cukup klik '✨ Buat dengan AI' atau '⚡ Buat Paket AI (Tahap 1–4)' untuk langsung mengisinya."),
          el("li", null, el("b", { text: "Kenapa dialog Google Flow sekarang jauh lebih tajam? " }), "Mulai v2.65.0, dialog dari Tahap 2 dikirim dengan kunci verbatim ke blok [TIMED DIALOGUE — KEEP EXACTLY AS WRITTEN], voiceId tidak tertukar, dan negative prompt otomatis menyesuaikan status manual Subtitle/Overlay/Kinetic."),
          el("li", null, el("b", { text: "Mau subtitle atau teks overlay muncul di prompt video? " }), "Default v2.65.0 adalah bersih (No Subtitle, No Overlay, No Kinetic Typography). Nyalakan toggle manual Overlay / Kinetic Typography / Subtitle di Video Studio jika diperlukan — larangan text overlay otomatis dicabut saat Anda mengaktifkannya."),
          el("li", null, el("b", { text: "Preset saya sedang 'Nature & Desa', apakah ORPS ikut jadi alam tanpa dialog? " }), "Tidak! Saat Anda klik '🎬 Video Tunggal/Berseri/Auto-Dracin' dari Serial/QC, sistem otomatis mengganti ke Preset Drama / Video Berdialog & mengaktifkan DNA karakter serial tanpa merusak Kunci Modesty Anda."),
          el("li", null, el("b", { text: "Apakah modul ini tetap 100% gratis? " }), "Ya! Penyimpanan memakai IndexedDB lokal browser (gratis, bebas limit 5 MB), dan continuity check/skor mutu/lip-sync/template starter bekerja 0 token AI.")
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
        openNewProjectWizard();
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

  function createProjectFromPreset(preset) {
    const epWork = {};
    const episodes = (preset.episodes || []).map((e) => {
      epWork[e.code] = {
        code: e.code, overallStatus: "DRAFT", dalilStatus: "NONE", dalilCitation: "", voiceNotes: "",
        publishPack: { ytTitle: "", ytDesc: "", tags: "", pinnedComment: "", url: "" }, qcChecks: {},
        stages: {
          concept: { status: "DRAFT", content: "", version: 0, revisionNote: "", updatedAt: "" },
          script: { status: "DRAFT", content: "", version: 0, revisionNote: "", updatedAt: "" },
          storyboard: { status: "DRAFT", content: "", version: 0, revisionNote: "", updatedAt: "" },
          prompt: { status: "DRAFT", content: "", version: 0, revisionNote: "", updatedAt: "" },
          qc: { status: "DRAFT", content: "", version: 0, revisionNote: "", updatedAt: "" }
        },
        versions: []
      };
      return clone(e);
    });
    const newProj = {
      id: uid("proj"),
      code: preset.code,
      name: preset.name,
      slogan: preset.slogan || "Cerita Lucu, Pesan Kena.",
      createdAt: nowIso(),
      updatedAt: nowIso(),
      masterPromptVersion: "V2.0",
      masterPromptStatus: "DRAFT",
      masterPromptRules: [
        "Wajib struktur Hook 0–2s → Setup → Eskalasi → Twist → Punchline + Pesan Inti → Hold Reaksi 0.3s.",
        "Default video bersih tanpa Subtitle / Overlay / Kinetic Typography.",
        "Jaga konsistensi Character Bible & suara (voiceId) di semua episode.",
        "Pengguna adalah otoritas persetujuan tertinggi (AI tidak pernah self-approve)."
      ],
      masterListVersion: "V1.0 (Template Viral)",
      masterListStatus: "DRAFT",
      masterListLocked: false,
      productionSpec: {
        durationSec: preset.durationSec || 15,
        sceneCount: preset.sceneCount || 1,
        aspectRatio: preset.aspectRatio || "9:16",
        format: preset.format || "DIALOGUE",
        resolution: preset.aspectRatio === "16:9" ? "1920x1080" : "1080x1920",
        visualStyle: "natural cinematic Indonesian comedy"
      },
      categories: clone(preset.categories || { A: "A. Utama" }),
      characters: clone(preset.characters || []),
      worldBible: clone(preset.worldBible || { version: "V1.0", locked: false, locations: [], recurringProps: [], visualRules: "", comedyRules: "", forbiddenRules: [] }),
      episodes,
      epWork
    };
    state.projects.push(newProj);
    state.activeProjectId = newProj.id;
    state.activeEpisodeCode = episodes[0]?.code || "";
    activeTab = "master";
    addAudit("NEW_PROJECT_PRESET", `${newProj.code} — ${newProj.name} (${episodes.length} Ep)`);
    saveNow();
    renderModalContent();
    updateBadgeCount();
    toast(`✓ Proyek "${newProj.name}" dibuat (${episodes.length} episode siap pakai)!`);
    return newProj;
  }

  function openNewProjectWizard() {
    const body = document.getElementById("govModalBody");
    if (!body) return;
    const nameInp = el("input", { type: "text", className: "gov-input", placeholder: "Nama serial custom (mis. Kisah Pak RT Kocak)..." });
    const codeInp = el("input", { type: "text", className: "gov-input", style: "max-width:120px", placeholder: "Kode (RT)", value: "SERI" });
    const durSel = el("select", { className: "gov-input", style: "max-width:120px" },
      ...DURATION_PRESETS.map((s) => el("option", { value: String(s), text: `${s} detik/scene`, selected: s === 15 }))
    );
    const scSel = el("select", { className: "gov-input", style: "max-width:120px" },
      ...SCENE_COUNT_PRESETS.map((n) => el("option", { value: String(n), text: `${n} scene`, selected: n === 1 }))
    );
    const ratioSel = el("select", { className: "gov-input", style: "max-width:110px" },
      el("option", { value: "9:16", text: "9:16 Vertikal" }),
      el("option", { value: "16:9", text: "16:9 Landscape" }),
      el("option", { value: "1:1", text: "1:1 Kotak" })
    );
    const fmtSel = el("select", { className: "gov-input", style: "max-width:170px" },
      el("option", { value: "DIALOGUE", text: "Komedi / Dialog Tektokan" }),
      el("option", { value: "MOVIE_STORYTELLING", text: "Drama / Storytelling" }),
      el("option", { value: "EXPLAINER_MOTION", text: "Edukasi / Explainer" })
    );

    const presetGrid = el("div", { className: "gov-preset-grid" },
      ...VIRAL_SERIES_PRESETS.map((p) => el("div", { className: "gov-preset-card" },
        el("div", { className: "gov-row-between" },
          el("span", { className: "gov-code-pill", text: `${p.code} • ${p.sceneCount}×${p.durationSec}s` }),
          el("span", { className: "gov-badge gov-st-ok", text: p.badge })
        ),
        el("strong", { style: "font-size:13.5px;color:var(--on-surface)", text: p.name }),
        el("div", { className: "gov-sub", text: p.desc }),
        el("div", { className: "gov-sub", style: "font-size:11px", text: `Tokoh: ${p.characters.map((c) => c.name).join(" & ")} • ${p.episodes.length} Ep starter` }),
        el("button", {
          type: "button",
          className: "gov-btn-launch",
          style: "width:100%;margin-top:4px",
          text: `⚡ Pakai Template ${p.code}`,
          onClick: () => createProjectFromPreset(p)
        })
      ))
    );

    body.replaceChildren(
      el("div", { className: "gov-stack" },
        el("div", { className: "gov-row-between" },
          el("h3", { style: "margin:0", text: "✨ Pilih Template Serial Viral (1 Klik Siap Pakai)" }),
          el("button", { type: "button", className: "btn-outline gov-btn-sm", text: "← Kembali", onClick: () => renderModalContent() })
        ),
        el("div", { className: "gov-sub", text: "Semua template sudah dilengkapi Character Bible terkunci, suara akurat (voiceId), lokasi terang, aturan komedi tektokan viral, default video bersih (tanpa subtitle/overlay/kinetic), & episode starter!" }),
        presetGrid,
        el("div", { className: "gov-card" },
          el("h3", { text: "🛠 Atau Buat Proyek Serial Custom Bebas (10–60s • 1–12 Scene)" }),
          el("div", { className: "gov-row-wrap", style: "margin-top:6px" }, nameInp, codeInp, durSel, scSel, ratioSel, fmtSel),
          el("button", {
            type: "button",
            className: "btn-primary gov-btn-sm",
            style: "width:auto;margin-top:6px",
            text: "+ Buat Proyek Custom",
            onClick: () => {
              const nm = nameInp.value.trim();
              if (!nm) { toast("Isi nama proyek custom terlebih dahulu."); return; }
              const rawCode = (codeInp.value || "SERI").toUpperCase().replace(/[^A-Z0-9]/g, "").slice(0, 6) || "SERI";
              createProjectFromPreset({
                code: rawCode,
                name: nm,
                durationSec: parseInt(durSel.value, 10) || 15,
                sceneCount: parseInt(scSel.value, 10) || 1,
                aspectRatio: ratioSel.value || "9:16",
                format: fmtSel.value || "DIALOGUE",
                categories: { A: "A. Utama" },
                characters: [],
                episodes: [{ code: `${rawCode}001`, title: "Episode Perdana", message: "Isi pesan inti episode ini.", categoryCode: "A" }]
              });
            }
          })
        )
      )
    );
  }

  window.TKS_GOVERNANCE = Object.freeze({
    get version() { return getGovVersion(); },
    STATUS_META,
    STAGES,
    QC_ITEMS,
    VIRAL_SERIES_PRESETS,
    DURATION_PRESETS,
    SCENE_COUNT_PRESETS,
    openModal,
    openNewProjectWizard,
    createProjectFromPreset,
    exportSnapshot,
    importSnapshot,
    recordUsage,
    parseMasterListText,
    estimateDialogueTiming,
    scoreScriptQuality,
    runContinuityCheck,
    diffLines,
    buildProductionReport,
    buildStarterTemplate,
    buildAiPromptForStage,
    polishScriptWithAI,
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
