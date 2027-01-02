(() => {
  "use strict";
      const APP_VERSION = "v2.72.0";
      const IS_BETA_CHANNEL = /\/beta(\/|$)/i.test(location.pathname || "");
      const MAX_API_KEYS = 10;
      const GOOGLE_FLOW_URL = "https://labs.google/fx/tools/flow";
      const SUPPORTED_MODELS = ["gemini-3.5-flash-lite", "gemini-4-hydrogen", "gemini-3.8-flash"];
      const TTS_MODEL = "gemini-3.1-flash-tts-preview";
      const IMAGE_MODEL = "gemini-nano-banana-2.1";
      const CF_FLUX_MODELS = [
        {
          id: "flux-1-schnell",
          cfModel: "@cf/black-forest-labs/flux-1-schnell",
          label: "FLUX.1 Schnell (Hemat Kuota)",
          shortLabel: "FLUX.1 Schnell",
          needsV3: false,
          defaultSteps: 4,
          note: "Paling cepat & hemat neuron (cocok untuk batch 20–40 shot). Kompatibel Worker v2.1 & v3."
        },
        {
          id: "flux-2-klein-4b",
          cfModel: "@cf/black-forest-labs/flux-2-klein-4b",
          label: "FLUX.2 Klein 4B (Tajam & Cepat)",
          shortLabel: "FLUX.2 Klein 4B",
          needsV3: true,
          defaultSteps: 4,
          note: "Generasi FLUX.2 ringan, lebih tajam & rapi dari FLUX.1 Schnell. Butuh Worker v3."
        },
        {
          id: "flux-2-klein-9b",
          cfModel: "@cf/black-forest-labs/flux-2-klein-9b",
          label: "FLUX.2 Klein 9B (Detail Tinggi)",
          shortLabel: "FLUX.2 Klein 9B",
          needsV3: true,
          defaultSteps: 4,
          note: "Detail tangan, kain hijab & pencahayaan lebih stabil. Butuh Worker v3."
        },
        {
          id: "flux-2-dev",
          cfModel: "@cf/black-forest-labs/flux-2-dev",
          label: "FLUX.2 Dev (Hero / Cover)",
          shortLabel: "FLUX.2 Dev",
          needsV3: true,
          defaultSteps: 12,
          note: "Kualitas realisme tertinggi (neuron lebih berat — disarankan khusus cover/poster). Butuh Worker v3."
        }
      ];
      const CF_WORKER_TEMPLATE = `// TKS Studio Cloudflare Worker v3.1 — Gratis, ROTASI 10 Akun, FLUX.1 + FLUX.2 (skema resmi ketat anti HTTP 400)!
// Mode 1 (Default): pakai binding Workers AI bernama 'AI' (Settings > Bindings).
// Mode 2 (Relay Multi-Akun): jika app mengirim { accountId, apiToken }, Worker meneruskan ke akun Cloudflare tsb (bebas CORS).
const DEFAULT_MODEL = "@cf/black-forest-labs/flux-1-schnell";
const ALLOWED_MODELS = new Set([
  "@cf/black-forest-labs/flux-1-schnell",
  "@cf/black-forest-labs/flux-2-klein-4b",
  "@cf/black-forest-labs/flux-2-klein-9b",
  "@cf/black-forest-labs/flux-2-dev"
]);
export default {
  async fetch(request, env) {
    if (request.method === "OPTIONS") {
      return new Response(null, { status: 204, headers: corsHeaders() });
    }
    if (request.method !== "POST") {
      return new Response("POST only", { status: 405, headers: corsHeaders() });
    }
    try {
      if (env.AUTH_TOKEN && request.headers.get("Authorization") !== "Bearer " + env.AUTH_TOKEN) {
        return jsonResp({ error: "Unauthorized" }, 401);
      }
      const body = await request.json().catch(() => ({}));
      const rawPrompt = String(body.prompt || "").trim();
      if (!rawPrompt) return jsonResp({ error: "Field 'prompt' kosong." }, 400);
      // Cloudflare FLUX.1-schnell max prompt length is 2048 chars
      const prompt = rawPrompt.slice(0, 2000);
      const reqModel = String(body.model || DEFAULT_MODEL).trim();
      const model = ALLOWED_MODELS.has(reqModel) ? reqModel : DEFAULT_MODEL;
      const isFlux2 = model.includes("flux-2-");
      const isKlein = model.includes("flux-2-klein-");
      const isFlux2Dev = model === "@cf/black-forest-labs/flux-2-dev";
      const maxSteps = isFlux2Dev ? 25 : 8;
      const defSteps = isFlux2Dev ? 12 : 4;
      const rawSteps = Number(body.steps ?? body.num_steps ?? defSteps);
      const steps = Math.min(maxSteps, Math.max(1, Number.isFinite(rawSteps) ? Math.round(rawSteps) : defSteps));
      const snapDim = (v) => Math.min(1024, Math.max(512, Math.round(Number(v) / 64) * 64));
      const width = (Number.isFinite(Number(body.width)) && Number(body.width) >= 256) ? snapDim(body.width) : null;
      const height = (Number.isFinite(Number(body.height)) && Number(body.height) >= 256) ? snapDim(body.height) : null;
      const seed = (Number.isFinite(Number(body.seed)) && Number(body.seed) >= 0) ? (Math.round(Number(body.seed)) % 2147483647) : null;

      // Strict per-model schemas per official Cloudflare Workers AI docs:
      // - flux-1-schnell: ONLY { prompt, steps } (sending width/height/seed triggers HTTP 400!)
      // - flux-2-klein-4b/9b: FormData { prompt, width?, height?, seed? } (steps is fixed at 4!)
      // - flux-2-dev: FormData { prompt, steps, width?, height?, seed? }
      const buildForm = () => {
        const form = new FormData();
        form.append("prompt", prompt);
        if (!isKlein) form.append("steps", String(steps));
        if (width) form.append("width", String(width));
        if (height) form.append("height", String(height));
        if (seed !== null) form.append("seed", String(seed));
        return form;
      };
      const aiInput = { prompt, steps };

      // Mode 2: Relay multi-akun Cloudflare (Account ID 32 hex + API Token)
      const relayAcc = String(body.accountId || request.headers.get("X-CF-Account-Id") || "").trim();
      const relayTok = String(body.apiToken || request.headers.get("X-CF-Api-Token") || "").trim();
      if (relayAcc && relayTok) {
        if (!/^[a-f0-9]{32}$/i.test(relayAcc)) {
          return jsonResp({ error: "Format Account ID tidak valid (harus 32 karakter hex)." }, 400);
        }
        const metaHdr = { "X-TKS-Proxy-Mode": "relay", "X-TKS-Worker-Ver": "3.1", "X-TKS-Model": model };
        const upInit = isFlux2
          ? { method: "POST", headers: { "Authorization": "Bearer " + relayTok }, body: buildForm() }
          : { method: "POST", headers: { "Authorization": "Bearer " + relayTok, "Content-Type": "application/json" }, body: JSON.stringify(aiInput) };
        const upstream = await fetch(\`https://api.cloudflare.com/client/v4/accounts/\${relayAcc}/ai/run/\${model}\`, upInit);
        const upCt = (upstream.headers.get("content-type") || "").toLowerCase();
        if (!upstream.ok) {
          const upJson = upCt.includes("json") ? await upstream.json().catch(() => null) : null;
          const msg = (upJson && upJson.errors && upJson.errors[0] && upJson.errors[0].message) || ("HTTP " + upstream.status);
          return jsonResp({ error: msg, model }, upstream.status, metaHdr);
        }
        if (upCt.startsWith("image/")) {
          const b64 = bytesToBase64(new Uint8Array(await upstream.arrayBuffer()));
          return jsonResp({ image: b64, proxyMode: "relay", model, workerVer: 3.1 }, 200, metaHdr);
        }
        const upJson = await upstream.json().catch(() => null);
        const img = (upJson && upJson.result && upJson.result.image) || (upJson && upJson.image);
        if (!img) return jsonResp({ error: "Workers AI relay tidak mengembalikan field image.", model }, 502, metaHdr);
        return jsonResp({ image: img, proxyMode: "relay", model, workerVer: 3.1 }, 200, metaHdr);
      }

      // Mode 1: Default binding 'AI' milik Worker ini
      if (!env.AI || typeof env.AI.run !== "function") {
        return jsonResp({ error: "Binding Workers AI bernama 'AI' belum terpasang di Settings > Bindings." }, 500);
      }
      const metaHdr = { "X-TKS-Proxy-Mode": "binding", "X-TKS-Worker-Ver": "3.1", "X-TKS-Model": model };
      let res;
      if (isFlux2) {
        const formResp = new Response(buildForm());
        res = await env.AI.run(model, {
          multipart: { body: formResp.body, contentType: formResp.headers.get("content-type") || "multipart/form-data" }
        });
      } else {
        res = await env.AI.run(model, aiInput);
      }
      if (!res || !res.image) return jsonResp({ error: "Workers AI tidak mengembalikan field image.", model }, 502, metaHdr);
      return jsonResp({ image: res.image, proxyMode: "binding", model, workerVer: 3.1 }, 200, metaHdr);
    } catch (err) {
      return jsonResp({ error: err && err.message ? String(err.message) : "Internal Worker Error" }, 500);
    }
  }
};
function bytesToBase64(bytes) {
  let bin = "";
  const chunk = 0x8000;
  for (let i = 0; i < bytes.length; i += chunk) {
    bin += String.fromCharCode.apply(null, bytes.subarray(i, i + chunk));
  }
  return btoa(bin);
}
function jsonResp(obj, status, extraHeaders = {}) {
  return new Response(JSON.stringify(obj), {
    status,
    headers: { ...corsHeaders(), "Content-Type": "application/json", ...extraHeaders }
  });
}
function corsHeaders() {
  return {
    "Access-Control-Allow-Origin": "*",
    "Access-Control-Allow-Methods": "POST, OPTIONS",
    "Access-Control-Allow-Headers": "Content-Type, Authorization, X-CF-Account-Id, X-CF-Api-Token",
    "Access-Control-Expose-Headers": "X-TKS-Proxy-Mode, X-TKS-Worker-Ver, X-TKS-Model",
    "Access-Control-Max-Age": "86400"
  };
}`;

      const GROQ_PROXY_WORKER_TEMPLATE = `// Deploy gratis di Cloudflare Workers (proxy CORS untuk Groq / OpenAI-Compatible API)
// Opsional: simpan secret GROQ_API_KEY di Cloudflare Settings > Variables & Secrets
export default {
  async fetch(request, env) {
    if (request.method === "OPTIONS") {
      return new Response(null, { status: 204, headers: corsHeaders() });
    }
    if (request.method !== "POST") {
      return new Response("POST only", { status: 405, headers: corsHeaders() });
    }
    try {
      const targetUrl = env.TARGET_CHAT_URL || "https://api.groq.com/openai/v1/chat/completions";
      const incomingAuth = request.headers.get("Authorization") || "";
      const auth = env.GROQ_API_KEY ? ("Bearer " + env.GROQ_API_KEY) : incomingAuth;
      if (!auth) {
        return jsonResp({ error: { message: "API Key kosong. Isi secret GROQ_API_KEY di Worker atau kirim via app." } }, 401);
      }
      const bodyText = await request.text();
      const upstream = await fetch(targetUrl, {
        method: "POST",
        headers: { "Content-Type": "application/json", "Authorization": auth },
        body: bodyText
      });
      const respText = await upstream.text();
      return new Response(respText, {
        status: upstream.status,
        headers: { ...corsHeaders(), "Content-Type": "application/json" }
      });
    } catch (err) {
      return jsonResp({ error: { message: err && err.message ? String(err.message) : "Proxy error" } }, 500);
    }
  }
};
function jsonResp(obj, status) {
  return new Response(JSON.stringify(obj), {
    status,
    headers: { ...corsHeaders(), "Content-Type": "application/json" }
  });
}
function corsHeaders() {
  return {
    "Access-Control-Allow-Origin": "*",
    "Access-Control-Allow-Methods": "POST, OPTIONS",
    "Access-Control-Allow-Headers": "Content-Type, Authorization",
    "Access-Control-Max-Age": "86400"
  };
}`;

      const STORAGE_KEYS = {
        API_KEY_LEGACY: "dakwah_studio_api_key",
        API_KEYS: "dakwah_studio_api_keys",
        ACTIVE_KEY_IDX: "dakwah_studio_active_key_idx",
        AUTO_ROTATE: "dakwah_studio_auto_rotate",
        MODEL: "dakwah_studio_model",
        BRAND: "dakwah_studio_brand_kit",
        DRAFTS: "dakwah_studio_drafts",
        THEME: "dakwah_studio_theme",
        MODE: "dakwah_studio_mode",
        MODESTY: "dakwah_studio_modesty",
        MODESTY_LOCK: "dakwah_studio_modesty_lock",
        IMAGE_ENGINE: "dakwah_studio_image_engine",
        CF_WORKERS: "dakwah_studio_cf_workers",
        CF_FLUX_MODEL: "dakwah_studio_cf_flux_model",
        DNA_LIST: "dakwah_studio_dna_list",
        ACTIVITY_LOG: "dakwah_studio_activity_log",
        PROJECTS: "dakwah_studio_projects",
        GDRIVE_CLIENT_ID: "dakwah_studio_gdrive_client_id",
        GDRIVE_SESSION: "dakwah_studio_gdrive_session",
        GDRIVE_AUTO_SAVE: "dakwah_studio_gdrive_auto_save",
        GDRIVE_INCLUDE_MEDIA: "dakwah_studio_gdrive_include_media",
        PENDING_DRIVE_SYNC: "dakwah_studio_pending_drive_sync",
        DIRECTOR_PROFILE: "dakwah_studio_director_profile",
        HOLLYWOOD_MODE: "dakwah_studio_hollywood_mode",
        VIDEO_RENDER_OPTS: "dakwah_studio_video_render_opts",
        USE_DNA: "dakwah_studio_use_dna",
        TEXT_FALLBACK: "dakwah_studio_text_fallback",
        JAWA_PRO: "dakwah_studio_jawa_pro",
        NJ_QUEUE: "dakwah_studio_nj_queue",
        VIRAL_CREATOR: "dakwah_studio_viral_creator",
        NATURE_STUDIO: "dakwah_studio_nature_studio",
        ACTIVE_HOUSE: "dakwah_studio_active_house",
        BROADCAST_STUDIO: "dakwah_studio_broadcast_studio",
        DALIL_SETTINGS: "dakwah_studio_dalil_settings",
        SERIES_QUEUES: "dakwah_studio_series_queues",
        BRAND_PROFILES: "dakwah_studio_brand_profiles",
        ACTIVE_BRAND_ID: "dakwah_studio_active_brand_id",
        DT_SETS: "dakwah_studio_dt_sets",
        CREDENTIAL_LOCK: "dakwah_studio_credential_lock",
        DELETE_TRASH: "dakwah_studio_delete_trash",
        SCRIPT_DOCTOR_AUTO: "dakwah_studio_script_doctor_auto",
        WHITEBOARD_STUDIO: "dakwah_studio_whiteboard_studio",
        WHATS_NEW_DISMISSED: "dakwah_studio_whats_new_dismissed",
        IDEA_BOARD_STATE: "tks_idea_board_state",
        FLOW_PROMPT_MODE: "dakwah_studio_flow_prompt_mode"
      };

      const SUBTITLE_PRESETS = [
        { id: "zamrud_islami", name: "Zamrud Islami", sample: "Aa Zamrud", bg: "rgba(6,41,31,0.86)", fg: "#FBF8F1", accent: "#F6DFAB", font: "Plus Jakarta Sans", weight: 700, mode: "scrim" },
        { id: "klasik_emas", name: "Klasik Emas Sinematik", sample: "Aa Sinema", bg: "rgba(18,14,8,0.65)", fg: "#FFF6DE", accent: "#E6C37A", font: "Playfair Display", weight: 700, mode: "plain_shadow" },
        { id: "netflix_doc", name: "Netflix Dokumenter", sample: "Aa Dokumen", bg: "rgba(0,0,0,0.5)", fg: "#FFFFFF", accent: "#E5E7EB", font: "Plus Jakarta Sans", weight: 600, mode: "stroke" },
        { id: "hormozi_viral", name: "Hormozi Viral", sample: "AA VIRAL", bg: "#111827", fg: "#FFFFFF", accent: "#FFE135", font: "Plus Jakarta Sans", weight: 800, mode: "word_pop", upper: true },
        { id: "tiktok_kapsul", name: "TikTok Kapsul", sample: "Aa Kapsul", bg: "rgba(10,10,12,0.82)", fg: "#FFFFFF", accent: "#6EE7B7", font: "Plus Jakarta Sans", weight: 700, mode: "pill" },
        { id: "minimalis_putih", name: "Minimalis Putih", sample: "Aa Bersih", bg: "rgba(0,0,0,0.35)", fg: "#F9FAFB", accent: "#D1D5DB", font: "Plus Jakarta Sans", weight: 500, mode: "plain_shadow" },
        { id: "emerald_glass", name: "Glassmorphism Zamrud", sample: "Aa Glass", bg: "rgba(9,52,39,0.72)", fg: "#F6FFF9", accent: "#F0C86B", font: "Plus Jakarta Sans", weight: 600, mode: "glass" },
        { id: "marhaban_arabesque", name: "Emas Arabesque", sample: "Aa Elegan", bg: "rgba(16,22,18,0.72)", fg: "#FAF3E0", accent: "#D4AF37", font: "Playfair Display", weight: 700, mode: "arabesque" },
        { id: "news_ticker", name: "Berita Lower-Third", sample: "Aa Berita", bg: "#0B4232", fg: "#FFFFFF", accent: "#F6DFAB", font: "Plus Jakarta Sans", weight: 700, mode: "lower_third" },
        { id: "neon_amber", name: "Neon Hangat Senja", sample: "Aa Senja", bg: "rgba(24,12,4,0.78)", fg: "#FFF4D6", accent: "#F59E0B", font: "Plus Jakarta Sans", weight: 800, mode: "glow" },
        { id: "mono_cinema", name: "Monokrom Festival", sample: "Aa Noir", bg: "rgba(0,0,0,0.72)", fg: "#E5E7EB", accent: "#FFFFFF", font: "Playfair Display", weight: 600, mode: "plain_shadow" },
        { id: "bold_kuning", name: "Kuning Bioskop", sample: "Aa Bioskop", bg: "rgba(0,0,0,0.45)", fg: "#FFE26A", accent: "#FFFFFF", font: "Plus Jakarta Sans", weight: 700, mode: "stroke" },
        { id: "soft_cream", name: "Pita Krem Lembut", sample: "Aa Krem", bg: "rgba(249,243,229,0.92)", fg: "#0B4232", accent: "#92621A", font: "Plus Jakarta Sans", weight: 700, mode: "pill_light" },
        { id: "podcast_wave", name: "Podcast Highlight", sample: "Aa Podcast", bg: "rgba(10,16,14,0.78)", fg: "#FBF8F1", accent: "#E6C37A", font: "Plus Jakarta Sans", weight: 700, mode: "bar_left" },
        { id: "reels_pop", name: "Reels Pop Hijau", sample: "AA REELS", bg: "rgba(5,25,18,0.85)", fg: "#FFFFFF", accent: "#34D399", font: "Plus Jakarta Sans", weight: 800, mode: "word_pop", upper: true }
      ];
      const CAMERA_MOTIONS = [
        { id: "AUTO", label: "Otomatis (Variasi)" },
        { id: "ZOOM_IN", label: "Zoom In (Ken Burns)" },
        { id: "ZOOM_OUT", label: "Zoom Out Lembut" },
        { id: "PAN_LEFT", label: "Pan Kiri" },
        { id: "PAN_RIGHT", label: "Pan Kanan" },
        { id: "PAN_UP", label: "Tilt / Pan Atas" },
        { id: "STATIC", label: "Diam (Tenang)" },
        { id: "WHITEBOARD_DRAW", label: "✍️ Whiteboard: Tangan + Spidol" },
        { id: "PENCIL_SKETCH_DRAW", label: "✏️ Speedpaint: Pensil di Kertas" },
        { id: "CHALK_BLACKBOARD_DRAW", label: "🖍️ Doodly: Kapur Papan Hitam" },
        { id: "DYNAMIC_DOCU", label: "🎬 Dokumenter Dinamis (Pan+Zoom+Napas)" }
      ];
      const PARTICLE_EFFECTS = [
        { id: "NONE", label: "Tanpa Partikel" },
        { id: "GOLD_DUST", label: "Debu Emas Melayang" },
        { id: "SOFT_BOKEH", label: "Bokeh Cahaya Hangat" },
        { id: "RAIN", label: "Hujan Halus" },
        { id: "STARLIGHT", label: "Kilau Bintang Malam" },
        { id: "SNOW", label: "Embun / Salju Lembut" }
      ];
      const COLOR_FILTERS = [
        { id: "NONE", label: "Asli (Tanpa Filter)", css: "none", tint: "" },
        { id: "WARM_GOLD", label: "Emas Hangat", css: "contrast(1.06) saturate(1.14) sepia(0.18)", tint: "rgba(245,178,66,0.08)" },
        { id: "CINEMATIC_TEAL", label: "Teal & Amber", css: "contrast(1.12) saturate(1.10)", tint: "rgba(18,72,78,0.14)" },
        { id: "EMERALD_MOOD", label: "Zamrud Tenang", css: "contrast(1.05) saturate(0.95) hue-rotate(6deg)", tint: "rgba(11,66,50,0.16)" },
        { id: "FADED_FILM", label: "Film Nostalgia", css: "contrast(0.94) brightness(1.04) saturate(0.84) sepia(0.12)", tint: "rgba(224,205,178,0.09)" },
        { id: "HIGH_CONTRAST", label: "Kontras Tajam", css: "contrast(1.22) saturate(1.18)", tint: "" },
        { id: "BW_NOIR", label: "Hitam Putih Noir", css: "grayscale(1) contrast(1.18)", tint: "" }
      ];
      const WATERMARK_POSITIONS = [
        { id: "TOP_RIGHT", label: "Kanan Atas" },
        { id: "TOP_LEFT", label: "Kiri Atas" },
        { id: "BOTTOM_RIGHT", label: "Kanan Bawah" },
        { id: "BOTTOM_LEFT", label: "Kiri Bawah" }
      ];
      const DEFAULT_VIDEO_RENDER_OPTS = {
        subtitleEnabled: false,
        speakerEnabled: true,
        sceneBadgeEnabled: true,
        subtitlePresetId: "zamrud_islami",
        subtitlePosition: "BOTTOM",
        subtitleScale: 1.0,
        fitMode: "COVER",
        cameraMotion: "AUTO",
        particleEffect: "GOLD_DUST",
        colorFilter: "WARM_GOLD",
        vignettePct: 35,
        watermarkTextOn: true,
        watermarkText: "",
        watermarkPos: "TOP_RIGHT",
        logoSizePct: 12,
        logoOpacityPct: 80,
        bgmVolumePct: 22,
        voVolumePct: 100,
        bgmAutoDuck: true,
        ambiencePresetId: "none",
        ambienceVolumePct: 18,
        ambienceAutoDuck: true,
        sfxEnabled: true,
        sfxVolumePct: 68,
        dualSubtitleEnabled: false,
        endCardEnabled: false,
        endCardDurationSec: 2.8,
        endCardCode: "NJ014",
        endCardTitle: "",
        endCardSubtitle: "",
        endCardFooter: "",
        endCardTheme: "JAWA_WARM",
        endCardBgMode: "LAST_SCENE",
        exportFormat: "MP4",
        exportQuality: "HIGH",
        dataOverlayEnabled: false
      };

      const JAWA_DIALECTS = [
        { id: "OFF", label: "Standar (Sesuai Bahasa)", prompt: "" },
        { id: "MIX_RESPECT", label: "Unggah-Ungguh Otomatis (Mbah: Ngoko, Cucu: Krama)", prompt: "Apply authentic Javanese speech levels (undhak-usuk basa): elders/parents speaking warmly to youth use natural Ngoko (e.g. le, ndhuk, kowe, aja, kudu); younger characters speaking to elders MUST use polite Krama Madya/Inggil (e.g. Mbah/Bapak/Ibu, kula, panjenengan, nyuwun pangapunten, matur nuwun sanget). Keep Javanese idiomatic and natural, never stiff textbook translation." },
        { id: "NGOKO", label: "Ngoko (Akrab / Sehari-hari)", prompt: "Write spoken dialogue in natural everyday Javanese Ngoko (warm, relatable, conversational East/Central Java tone)." },
        { id: "KRAMA_MADYA", label: "Krama Madya (Sopan Umum)", prompt: "Write spoken dialogue in polite conversational Javanese Krama Madya suitable for neighbors, colleagues, and respectful daily life." },
        { id: "KRAMA_INGGIL", label: "Krama Inggil (Halus / Sesepuh / Keraton)", prompt: "Write spoken dialogue in refined Javanese Krama Inggil with noble diction, respectful phrasing, and poetic wisdom." },
        { id: "CAMPURAN_ID", label: "Campuran Jawa + Indonesia", prompt: "Write dialogue blending approachable Indonesian with key authentic Javanese phrases/proverbs (pitutur luhur), immediately understandable by nationwide Indonesian audiences." }
      ];
      const JAWA_AMBIENCES = [
        { id: "AUTO", label: "Otomatis Adegan", cue: "Authentic Javanese environmental ambience matched to scene time and location." },
        { id: "PAGI_DESA", label: "Pagi Desa (Burung & Bambu)", cue: "Crisp morning village birdsong, gentle bamboo leaves rustling, distant rooster, warm earthy breeze, quiet acoustic foley." },
        { id: "GAMELAN_SOFT", label: "Gamelan & Suling Halus", cue: "Soft distant Javanese bamboo flute (suling) and sparse gentle metallophone/gender notes underneath dialogue at -20dB." },
        { id: "MALAM_ANGKRINGAN", label: "Malam Jangkrik & Angkringan", cue: "Quiet Javanese night crickets, distant motor passing softly, faint kettle boiling hiss, warm intimate porch ambience." },
        { id: "KERATON_EPIC", label: "Kolosal Keraton (Kendang & Gong)", cue: "Cinematic Javanese orchestral hybrid score with deep soft gong resonance, restrained kendang pulse, echoing pendopo acoustics." }
      ];
      const JAWA_ERAS = [
        { id: "DESA_MODERN", label: "Desa Modern Hangat", prompt: "Contemporary rural Javanese home (wooden/gedhek terrace, bamboo bench 'lincak', terracotta pots, banana trees, authentic modest batik/t-shirt/sarong/blangkon wardrobe)." },
        { id: "JOGLO_TRAD", label: "Joglo & Pendopo Tradisional", prompt: "Traditional Javanese Joglo house with carved teakwood pillars, warm brass oil/hanging lanterns, clay courtyard, lurik/kebaya/batik tulis wardrobe, classic earthenware props." },
        { id: "KLASIK_80_90", label: "Nostalgia Jawa 1980–90an", prompt: "Nostalgic 1980s-1990s Java: vintage painted wooden windows, enamel teapots, woven bamboo fans, classic bicycle, muted warm Kodak film color palette, humble retro Indonesian clothing." },
        { id: "KOLOSAL_NUSANTARA", label: "Kolosal Kerajaan Nusantara", prompt: "Grand historical Javanese kingdom (Majapahit/Mataram era) theatrical box-office production: terracotta temple gates, grand stone pendopo, flickering torches, intricate beskap/jarik/keris royal attire, misty volcanic mountain horizon." }
      ];
      const DEFAULT_JAWA_PRO = {
        enabled: false,
        dialect: "MIX_RESPECT",
        ambience: "PAGI_DESA",
        era: "DESA_MODERN",
        continuityLock: true,
        dualSubtitle: true,
        screenLeftChar: "",
        screenRightChar: "",
        keyPropNote: "",
        salutationNote: "",
        panelOpen: false,
        reuseDnaInNewSeries: false,
        tksNjRules: false
      };

      const DEFAULT_VIRAL_CREATOR = {
        panelOpen: false,
        durationSec: 15,
        platform: "ALL",
        nicheStyle: "STORY_HOOK",
        gapGoal: "KOMENTAR",
        gapAudience: "",
        gapCompetitor: "",
        lastGapPlan: null,
        lastIdeas: [],
        lastMultiPack: null,
        lastHooksAb: []
      };

      const NATURE_LOOP_PLANS = [
        { id: "LOOP_10S", label: "10 dtk Loop", shortTag: "1 Klip Seamless", scenes: 1, durSec: 10, targetLabel: "10 dtk Seamless Loop (1 klip × 10 dtk)", savingsPct: 0, assemblyGuide: "Putar klip 10 dtk ini berulang (seamless loop) untuk Reels/Shorts/Status — pastikan awal & akhir gerak air/hujan menyatu mulus." },
        { id: "JOURNEY_1M", label: "1 mnt Journey", shortTag: "6 Klip Progres", scenes: 6, durSec: 10, targetLabel: "1 Menit Ambient Journey (6 klip × 10 dtk)", savingsPct: 0, assemblyGuide: "Susun 6 klip berurutan (embun awal → rintik hujan → sungai/daun makro → kabut → reda) dengan crossfade lembut 1 dtk & 1 bed audio hujan." },
        { id: "HEALING_5M", label: "5 mnt Healing", shortTag: "8 Master Loop (Hemat!)", scenes: 8, durSec: 10, targetLabel: "5 Menit Healing/Sleep (8 Master Loop × 10 dtk • Hemat 73% kuota)", savingsPct: 73, assemblyGuide: "Ulangi 8 Master Loop (mis. 1→2→3→4→5→6→7→8 lalu putar perlahan/mirror variasi 4×) dengan crossfade 1,5 dtk + audio hujan kontinu untuk mencapai tepat 5:00 tanpa menguras kuota AI!" }
      ];

      const SOUNDSCAPE_LAYERS = [
        { id: "rain_soft", label: "Hujan Rintik", cue: "gentle steady tropical drizzle pattering softly on wide jungle leaves" },
        { id: "rain_heavy", label: "Hujan Deras", cue: "lush heavy monsoon rain drumming organically on lush rainforest canopy and mossy rocks" },
        { id: "forest_stream", label: "Gemericik Sungai", cue: "clear shallow forest brook babbling and trickling smoothly over wet mossy stones" },
        { id: "waterfall", label: "Air Terjun Kecil", cue: "soft miniature rainforest cascade rushing gently into a misty green pool" },
        { id: "distant_birds", label: "Burung Hutan Jauh", cue: "subtle distant tropical songbirds calling peacefully through damp canopy" },
        { id: "wind_leaves", label: "Angin Daun / Bambu", cue: "calm breeze rustling fern fronds and swaying tall green bamboo stalks" },
        { id: "soft_thunder", label: "Guntur Jauh Lembut", cue: "very faint distant rolling thunder echoing softly far beyond the hills" },
        { id: "night_crickets", label: "Jangkrik & Katak", cue: "tranquil evening crickets and soft tree frogs chirping in humid forest air" },
        { id: "village_rooster", label: "Suasana Desa Pagi", cue: "serene rural Indonesian village dawn ambience, gentle distant rooster and breeze through rice fields" },
        { id: "wood_eaves_drip", label: "Tetes Atap Kayu", cue: "rhythmic soothing raindrops dripping slowly off bamboo and wooden Joglo eaves into wet soil" }
      ];

      const NATURE_THEMES = [
        {
          id: "RAINY_FOREST",
          label: "Hutan Hujan Tropis",
          icon: "🌧️",
          genreId: "relaxation_meditation",
          titleSample: "Hutan Hujan Tropis Tenang — Suara Rintik & Kabut Pagi",
          defaultLayers: ["rain_soft", "wind_leaves", "distant_birds"],
          visualHint: "lush tropical rainforest in gentle rain, glistening wet emerald ferns, drifting mist between tall trees, dark moody natural green color grade, slow locked-off tripod cinema",
          captionEn: "Let the rain wash away the noise, while the forest whispers its peaceful song. 🌧️🌿",
          captionId: "Biarkan rintik hujan membasuh bising hari ini, sementara hutan berbisik tenang. 🌧️🌿",
          hashtags: ["#RainyForest", "#NatureLovers", "#ForestVibes", "#RainSounds", "#NatureHealing", "#PeacefulNature", "#RainyDay", "#ExploreNature", "#EarthBeauty", "#NaturePhotography", "#NatureSound"]
        },
        {
          id: "FOREST_STREAM",
          label: "Sungai Hutan & Pakis",
          icon: "💧",
          genreId: "natural_exploration",
          titleSample: "Aliran Sungai Hutan Berlumut — Tenang di Balik Rintik",
          defaultLayers: ["forest_stream", "rain_soft", "distant_birds"],
          visualHint: "crystal-clear rainforest stream flowing gently over mossy volcanic boulders, lush hanging ferns framing vertical foreground, silky water droplets, overcast diffused lighting, locked tripod seamless loop",
          captionEn: "Calm beneath the drizzle, blooming in silence. Flowing gently, healing without a sound. 🌿💧",
          captionId: "Tenang di balik rintik, mekar dalam sunyi. Mengalir pelan, menyembuhkan tanpa suara. 🌿💧",
          hashtags: ["#ForestStream", "#GreenEscape", "#NatureHealing", "#RainSounds", "#PeacefulNature", "#RainyForest", "#WaterSounds", "#NatureSound", "#ForestVibes", "#CalmMind"]
        },
        {
          id: "RURAL_VILLAGE_MORNING",
          label: "Pagi Desa & Sawah",
          icon: "🌾",
          genreId: "jawa_keluarga_desa",
          titleSample: "Pagi Tenang di Desa Jawa — Kabut Sawah & Embun Bambu",
          defaultLayers: ["village_rooster", "wind_leaves", "distant_birds"],
          visualHint: "peaceful misty Indonesian rural village at golden dawn, dewy terraced green rice paddies, wooden Joglo porch with gentle steam from morning tea, warm natural sunlight filtering through bamboo grove, calm slow cinema",
          captionEn: "Slow mornings in the village, where mist rests on the rice fields and the heart finally exhales. 🌾☕",
          captionId: "Pagi pelan di desa, saat kabut menyelimuti sawah dan hati akhirnya bisa bernapas lega. 🌾☕",
          hashtags: ["#VillageLife", "#KehidupanDesa", "#SuasanaDesa", "#MorningMist", "#PeacefulNature", "#NatureHealing", "#RuralVibes", "#SawahPadi", "#HealingAlam", "#CalmMorning"]
        },
        {
          id: "BAMBOO_RAIN",
          label: "Hujan di Teras Bambu",
          icon: "🎋",
          genreId: "relaxation_meditation",
          titleSample: "Hujan di Rumpun Bambu & Tetes Air Teras Kayu",
          defaultLayers: ["rain_soft", "wood_eaves_drip", "wind_leaves"],
          visualHint: "cozy traditional Indonesian wooden terrace overlooking a dense green bamboo forest in steady rain, rainwater glistening and dripping from curved clay tile eaves, warm subtle tungsten lantern glow, tranquil ASMR mood",
          captionEn: "Just rain on bamboo leaves, dripping eaves, and a quiet corner to rest your mind. 🎋🌧️",
          captionId: "Hanya hujan di daun bambu, tetes air dari atap kayu, dan sudut tenang untuk mengistirahatkan pikiran. 🎋🌧️",
          hashtags: ["#RainOnBamboo", "#RainSounds", "#VillageRain", "#CozyRain", "#NatureHealing", "#PeacefulNature", "#SuaraHujan", "#ASMRRain", "#GreenEscape", "#RainyDay"]
        },
        {
          id: "NIGHT_RAIN_WINDOW",
          label: "Hujan Malam & Jendela",
          icon: "🌙",
          genreId: "asmr_sleep_stories",
          titleSample: "Hujan Malam Pengantar Tidur — Tetes Air di Kaca Jendela",
          defaultLayers: ["rain_heavy", "soft_thunder", "night_crickets"],
          visualHint: "moody peaceful night rain streaming down a rustic wooden cottage windowpane, blurred warm lamp bokeh reflected on wet glass, lush dark tropical foliage swaying faintly outside, cozy sleep ASMR atmosphere",
          captionEn: "Heavy rain outside, warm stillness inside. Close your eyes and let the night heal you. 🌙🌧️",
          captionId: "Hujan deras di luar, hangat sunyi di dalam. Pejamkan mata dan biarkan malam menenangkanmu. 🌙🌧️",
          hashtags: ["#SleepSounds", "#NightRain", "#RainSounds", "#DeepSleep", "#ASMRSleep", "#NatureSound", "#PeacefulNight", "#SuaraHujanMalam", "#Relaxation", "#HealingVibes"]
        },
        {
          id: "MISTY_MOUNTAIN",
          label: "Pegunungan Berkabut",
          icon: "🏔️",
          genreId: "natural_exploration",
          titleSample: "Pegunungan Pinus Berkabut — Angin Lembut & Kedamaian Alam",
          defaultLayers: ["wind_leaves", "distant_birds", "waterfall"],
          visualHint: "serene misty tropical highland pine valley at dawn, slow-moving clouds drifting through tall mossy trees, soft silver-blue overcast lighting with warm faint sunrise break, expansive tranquil slow-cinema composition",
          captionEn: "Above the noise, where low clouds drift softly through the pines and silence feels like home. 🏔️🌫️",
          captionId: "Di atas hiruk pikuk dunia, tempat kabut berjalan pelan di antara pinus dan sunyi terasa seperti rumah. 🏔️🌫️",
          hashtags: ["#MistyMountain", "#NatureLovers", "#EarthBeauty", "#PeacefulNature", "#NatureHealing", "#ExploreNature", "#ForestVibes", "#MorningFog", "#CalmNature", "#GreenEscape"]
        }
      ];

      const WHITEBOARD_THEMES = [
        { id: "WHITEBOARD", icon: "📋", label: "Papan Putih (VideoScribe)", bgHex: "#FBFBF9", fgHex: "#1E293B", paperPrompt: "clean bright pure white dry-erase whiteboard surface, subtle marker texture, crisp high-contrast black ink line art with selective emerald/amber/blue marker accents, zero clutter" },
        { id: "BLACKBOARD", icon: "🖤", label: "Papan Kapur (Doodly)", bgHex: "#1F2A26", fgHex: "#F8FAFC", paperPrompt: "authentic matte dark charcoal-green chalkboard surface with faint dusty eraser smudges, hand-drawn white, warm yellow, and mint chalk doodle illustrations" },
        { id: "CREAM_SKETCH", icon: "📜", label: "Kertas Krem (RSA Animate)", bgHex: "#F6EFE0", fgHex: "#292524", paperPrompt: "warm textured cream cotton sketchbook paper, fine hand-drawn graphite pencil & ink sketchnote doodles, gentle cross-hatching and muted watercolor highlights" },
        { id: "BLUEPRINT", icon: "📐", label: "Blueprint Sains / Teknik", bgHex: "#0E3A5D", fgHex: "#E0F2FE", paperPrompt: "crisp architectural cyanotype blueprint paper with subtle grid lines, precise white technical ink diagrams, geometric arrows and cross-sections" },
        { id: "STICKY_NOTES", icon: "🟨", label: "Papan Ide & Sticky Notes", bgHex: "#F4F1EA", fgHex: "#1F2937", paperPrompt: "clean minimalist cork/ivory strategy board with neat pastel sticky notes, simple hand-drawn flow arrows and doodle icons connecting ideas visually" },
        { id: "PARCHMENT_MAP", icon: "🗺️", label: "Kertas Perkamen Sejarah", bgHex: "#EBDAB8", fgHex: "#3E2723", paperPrompt: "aged warm parchment atlas paper, classic sepia ink contour lines, hand-drawn historical routes, compass motif and antique map storytelling illustration" }
      ];
      const WHITEBOARD_TOOLS = [
        { id: "MARKER", icon: "🖊️", label: "Spidol Hitam", cue: "black chisel-tip whiteboard marker pen" },
        { id: "PENCIL", icon: "✏️", label: "Pensil Grafit", cue: "sharpened wooden graphite drawing pencil" },
        { id: "CHALK", icon: "🖍️", label: "Kapur Putih", cue: "white stick of classroom chalkboard chalk" },
        { id: "FOUNTAIN", icon: "✒️", label: "Pena Kaligrafi", cue: "elegant dark-ink fountain calligraphy pen" },
        { id: "NONE", icon: "✨", label: "Speedpaint (Tanpa Tangan)", cue: "self-drawing magical ink stroke reveal with no hand visible" }
      ];
      const WHITEBOARD_HAND_STYLES = [
        { id: "REAL", label: "Tangan Realistis (VideoScribe)", cue: "natural overhead view of a real human right hand (modest sleeve) actively sketching the illustration stroke by stroke" },
        { id: "ILLUSTRATED", label: "Tangan Kartun Bersih", cue: "clean minimal illustrated hand silhouette drawing smoothly across the canvas" },
        { id: "TOOL_ONLY", label: "Pensil/Spidol Saja", cue: "floating drawing instrument tip sketching crisp strokes cleanly without obstructing the artwork" }
      ];
      const DEFAULT_WHITEBOARD_STUDIO = {
        panelOpen: false,
        themeId: "WHITEBOARD",
        toolId: "MARKER",
        handStyleId: "REAL",
        autoCycleThemes: false,
        autoSyncCanvasFx: true,
        inkColorV2: true,
        virtualCamera: true
      };

      const PRODUCTION_HOUSES = [
        { id: "DAKWAH", label: "Dakwah", icon: "🕌", sub: "Islami & Hikmah", cat: "CORE", tag: "dakwah", accent: "#0B4232", genreId: "islamic", panels: [] },
        { id: "JAWA", label: "Jawa (NJ/TKS)", icon: "🌾", sub: "Budaya & Antrean", cat: "CORE", tag: "jawa", accent: "#9E7427", genreId: "jawa_nasihat", panels: ["jawaProBox", "njQueueBox"] },
        { id: "DRAMA", label: "Drama Keluarga", icon: "🎭", sub: "Serial & Tata Krama", cat: "STORY", tag: "drama", accent: "#7C2D12", genreId: "drama_slice_comedy", panels: [] },
        { id: "VIRAL", label: "Viral Short", icon: "⚡", sub: "10–30 dtk Reels/YT", cat: "GROWTH", tag: "viral", accent: "#A62B2B", genreId: "drama_slice_comedy", panels: ["viralCreatorBox"] },
        { id: "WHITEBOARD", label: "Whiteboard & Explainer", icon: "✍️", sub: "Scribe, Pensil & Papan", cat: "EDU", tag: "whiteboard", accent: "#0F766E", genreId: "whiteboard_animation", panels: ["whiteboardStudioBox"] },
        { id: "SEJARAH_DATA", label: "Sejarah, Peta & Data", icon: "🗺️", sub: "Atlas, Grafik & Fakta", cat: "EDU", tag: "sejarah", accent: "#854D0E", genreId: "history_map", panels: ["whiteboardStudioBox"] },
        { id: "MISTERI_HOROR", label: "Misteri & Kisah Malam", icon: "🕵️", sub: "Investigasi & Twist", cat: "STORY", tag: "misteri", accent: "#312E81", genreId: "mystery", panels: [] },
        { id: "TECH_FINANCE", label: "Bisnis, Finansial & AI", icon: "💼", sub: "High RPM & Studi Kasus", cat: "GROWTH", tag: "finansial", accent: "#134E4A", genreId: "personal_finance", panels: [] },
        { id: "NATURE", label: "Nature & Desa", icon: "🌧️", sub: "Zero-VO & Loop", cat: "CORE", tag: "nature", accent: "#1B4332", genreId: "relaxation_meditation", panels: ["natureStudioBox"] },
        { id: "SIARAN", label: "Panggung & Siaran", icon: "🎙️", sub: "Podcast/Ceramah/TV", cat: "CORE", tag: "siaran", accent: "#1E3A8A", genreId: "siaran_ceramah_akbar", panels: ["broadcastStudioBox"] },
        { id: "EDUKASI", label: "Edukasi & Sekolah", icon: "🎓", sub: "PAUD/TK–SD–SMP–SMA", cat: "EDU", tag: "edukasi", accent: "#1D4ED8", genreId: "education", panels: ["eduPackBox"] },
        { id: "UMKM", label: "UMKM & Affiliate", icon: "🛍️", sub: "UGC & Shopee/TikTok", cat: "GROWTH", tag: "umkm", accent: "#EA580C", genreId: "food_travelers", panels: ["umkmPackBox"] }
      ];

      const BROADCAST_MODES = [
        {
          id: "PODCAST_ISLAMI", icon: "🎙️", label: "Podcast Islami", dir: "PODCAST_MCAM", genreId: "siaran_podcast_islami", format: "DIALOGUE",
          soloOnly: false, defaultVenue: "STUDIO_PODCAST", defaultSpeaker: "HOST_DUO", defaultReaction: "TANPA_PENONTON", defaultPhStyle: "WARM_ACOUSTIC",
          defaultVideotron: "Podcast & Bincang Hangat", defaultLowerThird: "Host & Narasumber • Topik Obrolan",
          speakerLabels: { PRIA_USTADZ: "Host Pria (Solo)", WANITA_USTADZAH: "Host Wanita (Solo)", ANAK_DAI: "Host Muda (Solo)", HOST_DUO: "Host + Narasumber" },
          desc: "Multi-cam Host + Tamu, mic boom, ruang akustik hangat & kutipan bawah layar."
        },
        {
          id: "CERAMAH_ISLAMI", icon: "🕌", label: "Ceramah Islami", dir: "TABLIGH_LIVE", genreId: "siaran_ceramah_akbar", format: "LIVE_STAGE_SPEECH",
          soloOnly: true, defaultVenue: "PENGAJIAN_AKBAR", defaultSpeaker: "PRIA_USTADZ", defaultReaction: "KHIDMAT_AAMIIN", defaultPhStyle: "GRAND_LED_STAGE",
          defaultVideotron: "Kajian Akbar & Refleksi Hati", defaultLowerThird: "Ustadz / Penceramah • Tema Kajian",
          speakerLabels: { PRIA_USTADZ: "Pria / Ustadz", WANITA_USTADZAH: "Wanita / Ustadzah", ANAK_DAI: "Anak / Da'i Cilik" },
          desc: "Penceramah solo (Pria/Wanita/Anak) bicara langsung orang pertama di Studio, Masjid, Live TV, atau Pengajian Akbar + Videotron LED."
        },
        {
          id: "STANDUP_COMEDY", icon: "🎤", label: "Stand-Up Comedy", dir: "STANDUP_STAGE", genreId: "siaran_standup_comedy", format: "LIVE_STAGE_SPEECH",
          soloOnly: true, defaultVenue: "COMEDY_CLUB", defaultSpeaker: "PRIA_USTADZ", defaultReaction: "TAWA_TEPUK", defaultPhStyle: "COMEDY_SPOTLIGHT",
          defaultVideotron: "Malam Komedi • Stand-Up Live", defaultLowerThird: "Komika • Judul Materi / Setlist",
          speakerLabels: { PRIA_USTADZ: "Komika Pria (Solo)", WANITA_USTADZAH: "Komika Wanita (Solo)", ANAK_DAI: "Komika Muda / Cilik (Solo)" },
          desc: "Monolog 1 komika tunggal di panggung spotlight dengan mic stand/handheld, ritme setup-punchline-pause & tawa penonton (bukan 2 orang/sketsa)."
        },
        {
          id: "TV_NEWS", icon: "📺", label: "Wawancara TV / News", dir: "TV_NEWSROOM", genreId: "siaran_tv_news", format: "DIALOGUE",
          soloOnly: false, defaultVenue: "LIVE_TV", defaultSpeaker: "HOST_DUO", defaultReaction: "TANPA_PENONTON", defaultPhStyle: "BROADCAST_4K",
          defaultVideotron: "Live Report • Berita Utama", defaultLowerThird: "Presenter & Narasumber • Berita Hari Ini",
          speakerLabels: { PRIA_USTADZ: "Anchor Pria (Solo)", WANITA_USTADZAH: "Anchor Wanita (Solo)", ANAK_DAI: "Reporter Muda", HOST_DUO: "Host + Narasumber" },
          desc: "Meja anchor/newsroom, lower-third nama & jabatan, cutaway B-roll & breaking banner."
        },
        {
          id: "TALKSHOW_PANEL", icon: "🪑", label: "Talkshow / Panel", dir: "PODCAST_MCAM", genreId: "siaran_podcast_islami", format: "DIALOGUE",
          soloOnly: false, defaultVenue: "LIVE_TV", defaultSpeaker: "HOST_DUO", defaultReaction: "DISKUSI_AKTIF", defaultPhStyle: "BROADCAST_4K",
          defaultVideotron: "Talkshow Spesial • Diskusi Panel", defaultLowerThird: "Moderator & Panelis • Topik Diskusi",
          speakerLabels: { PRIA_USTADZ: "Moderator Pria", WANITA_USTADZAH: "Moderator Wanita", ANAK_DAI: "Host Muda", HOST_DUO: "Host + Narasumber" },
          desc: "Moderator + 2–3 narasumber diskusi/debat sehat beradab ala acara TV."
        },
        {
          id: "KEYNOTE_MC", icon: "🎯", label: "Keynote / MC Event", dir: "TABLIGH_LIVE", genreId: "siaran_ceramah_akbar", format: "LIVE_STAGE_SPEECH",
          soloOnly: true, defaultVenue: "PENGAJIAN_AKBAR", defaultSpeaker: "PRIA_USTADZ", defaultReaction: "KHIDMAT_AAMIIN", defaultPhStyle: "GRAND_LED_STAGE",
          defaultVideotron: "Keynote Session • Inspirasi Utama", defaultLowerThird: "Pembicara / MC • Judul Sesi",
          speakerLabels: { PRIA_USTADZ: "Pembicara Pria (Solo)", WANITA_USTADZAH: "Pembicara Wanita (Solo)", ANAK_DAI: "MC / Pembicara Muda" },
          desc: "1 pembicara seminar/TED-style atau MC pembukaan acara resmi bicara langsung dengan layar LED besar."
        }
      ];
      const SPEAKER_TYPES = [
        { id: "PRIA_USTADZ", icon: "🧔", label: "Pria / Ustadz", prompt: "Indonesian Muslim male speaker/ustadz wearing neat modest koko/gamis/suit and optional songkok/peci, calm dignified posture, warm expressive delivery." },
        { id: "WANITA_USTADZAH", icon: "🧕", label: "Wanita / Ustadzah", prompt: "Indonesian Muslim female speaker/ustadzah wearing loose modest syar'i hijab and elegant abaya/gamis (strictly modest, dignified, calm serene expression)." },
        { id: "ANAK_DAI", icon: "🧒", label: "Anak / Da'i Cilik", prompt: "Indonesian Muslim child speaker (8-11 years old) wearing neat modest koko/peci or modest hijab, cheerful polite confident stage presence, family-friendly bright tone." },
        { id: "HOST_DUO", icon: "👥", label: "Host + Narasumber", prompt: "Two modest Indonesian speakers seated neatly across a broadcast desk/studio table (host screen-left, guest screen-right, strict 180-degree axis lock, warm natural conversational chemistry)." }
      ];
      const STAGE_VENUES = [
        { id: "STUDIO_PODCAST", icon: "🎧", label: "Studio Podcast", prompt: "intimate warm acoustic podcast studio with wood slat wall panels, dynamic broadcast microphones on boom arms, soft warm LED strip accent, coffee mugs, soundproof room tone" },
        { id: "MIMBAR_MASJID", icon: "🕌", label: "Mimbar Masjid", prompt: "grand serene Indonesian mosque interior with carved wooden mimbar/pulpit, emerald carpets, arches, warm chandelier sunlight, seated congregation listening respectfully, natural soft mosque reverb" },
        { id: "LIVE_TV", icon: "📡", label: "Studio Live TV", prompt: "sleek modern Indonesian television broadcast studio with curved desk, clean LED backdrop wall, multi-camera jib & dolly rails, soft diffused 3-point broadcast lighting, crisp 4K feed" },
        { id: "PENGAJIAN_AKBAR", icon: "🏟️", label: "Pengajian Akbar + LED", prompt: "massive grand Islamic gathering hall / auditorium packed with hundreds of respectful seated audience, elevated stage with giant bright LED videotron backdrop displaying Islamic geometric motif and event title, dramatic stage spotlights, sweeping jib/crane cameras, subtle stage haze" },
        { id: "COMEDY_CLUB", icon: "🎭", label: "Panggung Stand-Up", prompt: "intimate live comedy stage with warm single overhead spotlight, dark textured brick/curtain backdrop, vintage handheld microphone on stand, engaged audience silhouettes in soft darkness" }
      ];
      const AUDIENCE_REACTIONS = [
        { id: "KHIDMAT_AAMIIN", label: "Khidmat / Aamiin", prompt: "respectful audience nodding attentively, soft choral 'Aamiin' ambience, peaceful focused faces" },
        { id: "TAWA_TEPUK", label: "Tawa & Tepuk Tangan", prompt: "warm natural audience laughter bursts and polite applause timed after punchline pauses" },
        { id: "DISKUSI_AKTIF", label: "Diskusi / Catat", prompt: "engaged studio/forum audience listening intently, occasional subtle nods and note-taking" },
        { id: "TANPA_PENONTON", label: "Fokus Studio (Privat)", prompt: "closed private broadcast studio, zero live crowd noise, crisp dry vocal acoustics" }
      ];
      const PH_STYLE_PRESETS = [
        { id: "BROADCAST_4K", label: "Broadcast TV 4K", prompt: "crisp 4K 50fps/24fps broadcast multi-camera grade, neutral accurate skin tones, razor sharp lens focus, clean studio key/fill/hair light" },
        { id: "WARM_ACOUSTIC", label: "Warm Acoustic Podcast", prompt: "warm intimate golden-brown acoustic podcast cinema grade, 50mm shallow depth of field, cozy practical tungsten lamp bokeh, crisp close-mic sound" },
        { id: "COMEDY_SPOTLIGHT", label: "Spotlight Stand-Up", prompt: "dramatic warm overhead single-spotlight stand-up special look, crisp dark brick/curtain stage contrast, tight reaction close-ups on solo comic and soft silhouetted laughing crowd cutaways, punchy dry live mic audio" },
        { id: "GRAND_LED_STAGE", label: "Grand Stage LED Akbar", prompt: "epic live-event multi-cam production with sweeping crane/jib shots, vibrant balanced LED videotron glow, atmospheric backlight beams, wide crowd cutaways" },
        { id: "FIELD_REPORT", label: "Liputan Dokumenter", prompt: "authentic on-location broadcast ENG/gimbal reportage look, natural practical daylight, crisp handheld steadiness, immersive street/hall ambience" },
        { id: "EDITORIAL_CLEAN", label: "Editorial Minimalis", prompt: "modern minimalist talkshow aesthetic, clean architectural travertine/ivory backdrop, soft diffused daylight, calm uncluttered lower-third safe zone" }
      ];
      const DEFAULT_BROADCAST_STUDIO = {
        panelOpen: false,
        modeId: "CERAMAH_ISLAMI",
        speakerTypeId: "PRIA_USTADZ",
        venueId: "PENGAJIAN_AKBAR",
        reactionId: "KHIDMAT_AAMIIN",
        phStyleId: "GRAND_LED_STAGE",
        videotronText: "Kajian Akbar & Refleksi Hati",
        lowerThirdTitle: "Ustadz / Penceramah • Tema Kajian",
        cleanComedyGuard: true
      };

      const DEFAULT_NATURE_STUDIO = {
        panelOpen: false,
        themeId: "RAINY_FOREST",
        loopPlanId: "LOOP_10S",
        selectedLayers: ["rain_soft", "wind_leaves", "distant_birds"],
        poeticLang: "DUAL",
        poeticOverlayOnScreen: false,
        customCaptionEn: "",
        customCaptionId: "",
        lastAiCaptions: []
      };

      const DEFAULT_CUSTOM_SLOTS = [
        { label: "Groq #1", key: "", enabled: true, baseUrl: "", model: "" },
        { label: "Groq #2 / Akun B", key: "", enabled: true, baseUrl: "", model: "" },
        { label: "Cerebras", key: "", enabled: true, baseUrl: "https://api.cerebras.ai/v1", model: "gpt-oss-120b" },
        { label: "SambaNova", key: "", enabled: true, baseUrl: "https://api.sambanova.ai/v1", model: "Meta-Llama-3.3-70B-Instruct" },
        { label: "Cadangan #5", key: "", enabled: true, baseUrl: "", model: "" }
      ];
      const DEFAULT_TEXT_FALLBACK = {
        routerMode: "SMART",
        parallelSafe: true,
        preferFallbackFirst: false,
        openRouter: { enabled: false, apiKey: "", model: "openrouter/free", fallbackModels: "" },
        customOpenAi: { enabled: false, baseUrl: "", apiKey: "", model: "openai/gpt-oss-120b", slots: DEFAULT_CUSTOM_SLOTS.map(s => ({ ...s })) }
      };

      const DIRECTOR_PROFILES = [
        {
          id: "AUTO",
          icon: "🎬",
          grad: "linear-gradient(135deg,#0B4232,#1F7A5D)",
          label: "Otomatis Genre",
          badge: "Adaptif 60 Genre",
          desc: "Menyesuaikan lensa, tata cahaya, ritme cut & nuansa secara otomatis sesuai genre aktif.",
          instruction: "Automatically adapt cinematography grammar, focal length, pacing, lighting, and sound design to match the active genre's highest theatrical benchmark."
        },
        {
          id: "HOLLYWOOD",
          icon: "🏆",
          grad: "linear-gradient(135deg,#8C5A12,#D49B35)",
          label: "Hollywood Blockbuster",
          badge: "IMAX / 35mm",
          desc: "Skala layar lebar epik, establishing dramatis, rim light kontras tinggi, teal-amber grade & match-cut mulus.",
          instruction: "Direct like a major Hollywood theatrical director (IMAX/35mm aesthetic): sweeping establishing shots, motivated chiaroscuro & rim lighting, anamorphic depth-of-field, heroic camera choreography (dolly/crane/steadicam), rich teal-and-warm-amber color grading, crisp 180-degree continuity, dramatic J-cut/L-cut & match-cut transitions, layered theatrical SFX."
        },
        {
          id: "INTIMATE",
          icon: "🎞",
          grad: "linear-gradient(135deg,#5B3A66,#9E679F)",
          label: "Intimate Cinema",
          badge: "Festival / A24",
          desc: "Nuansa puitis & emosional: cahaya jendela alami, depth-of-field dangkal, akting mikro & subtext mendalam.",
          instruction: "Direct like an award-winning A24/festival auteur: poetic negative space, soft motivated natural window lighting, shallow 50mm/85mm depth-of-field, tactile textures, quiet emotional subtext & micro-expressions, lingering deliberate camera breath, organic filmic color palette, intimate foley ambience."
        },
        {
          id: "DOCU",
          icon: "🎥",
          grad: "linear-gradient(135deg,#1E4E68,#3A88A8)",
          label: "Docu-Realism",
          badge: "Autentik / Real",
          desc: "Gaya dokumenter jujur: gimbal/handheld halus, cahaya realistis lokasi & detail ambience hidup.",
          instruction: "Direct like a prestige National Geographic / Netflix documentary filmmaker: authentic handheld/gimbal observational framing, realistic on-location practical lighting, natural candid textures, grounded true-to-life color grade, rich diegetic environmental soundscapes, clear visual storytelling."
        },
        {
          id: "VIRAL",
          icon: "⚡",
          grad: "linear-gradient(135deg,#A62B2B,#E0633D)",
          label: "Viral High-Retention",
          badge: "Shorts / Reels",
          desc: "Hook visual kuat 0–2 dtk, pergantian sudut cepat, kontras tajam & payoff emosional tinggi.",
          instruction: "Direct for peak short-form retention (Reels/Shorts/TikTok cinema): explosive visual hook in the first 0-2 seconds, dynamic framing variety every 2-3 seconds, punchy foreground-background parallax, bold contrast and crisp readability, kinetic editorial cuts, tactile riser/whoosh SFX cues synced to story beats."
        },
        {
          id: "JAWA_POETIC",
          icon: "🌾",
          grad: "linear-gradient(135deg,#6B4B1A,#C99846)",
          label: "Sinema Jawa Puitis",
          badge: "Joglo / Golden Hour",
          desc: "Nasihat & drama Jawa hangat: cahaya fajar desa, push-in halus saat wejangan, macro insert tangan/properti & ambience gamelan/burung.",
          instruction: "Direct like an acclaimed Javanese cinema auteur: warm golden-hour rural sunlight filtering through bamboo and teakwood Joglo eaves, organic earthy palettes (terracotta, deep batik brown, olive green, warm amber). Open with tactile macro prop insert (soil, seeds, ceramic teacup, weathered hands), disciplined 180-degree locked screen positions, Over-The-Shoulder shot-reverse-shot dialogue, slow intimate dolly push-in on pivotal Javanese proverb ('pitutur luhur'), natural unhurried micro-expressions, and diegetic village birdsong/breeze/soft suling ambience."
        },
        {
          id: "JAWA_EPIC",
          icon: "👑",
          grad: "linear-gradient(135deg,#3E2414,#A66E2E)",
          label: "Epik Box Office Nusantara",
          badge: "Keraton / 35mm",
          desc: "Drama kolosal & film bioskop Jawa: kabut pegunungan, pendopo obor, chiaroscuro dramatis, dolly/crane epik & skor gamelan orkestra.",
          instruction: "Direct like a theatrical Indonesian Box Office historical/drama director (35mm anamorphic IMAX benchmark): sweeping crane/aerial reveals over misty Javanese volcanoes, grand terracotta temple gates and carved teakwood pendopo, chiaroscuro oil-lamp and torchlight balanced against cool dawn fog, authentic Javanese royal/traditional wardrobe textures (batik tulis, lurik, kebaya, beskap, blangkon), heroic dolly tracking shots, strict 180-degree blocking continuity, match-cut transitions, and layered orchestral gamelan/gong hybrid sound design."
        },
        {
          id: "NATURE_SLOW",
          icon: "🌧️",
          grad: "linear-gradient(135deg,#1B4332,#40916C)",
          label: "Nature & ASMR Slow-Cinema",
          badge: "Zero-VO / Loop",
          desc: "Film alam, hujan hutan & desa tenang: tripod terkunci, gerak air/kabut mulus, makro embun, zero dialog & seamless loop.",
          instruction: "Direct like an award-winning BBC Earth / Nature Healing slow-cinema filmmaker (ZERO human speech, ZERO lip-sync, ZERO abrupt cuts): prioritize rock-steady locked-off tripod or ultra-slow imperceptible micro-dolly frames, crisp realistic raindrop physics splashing on wet ferns and moss, silky natural forest stream motion, drifting volumetric mist through tall canopy, authentic overcast diffused daylight or cozy golden village dawn light, rich earthy emerald/moss color grade, micro-macro textures, seamless loopable end-to-start motion continuity, zero strobe flicker, and deeply layered diegetic nature/ASMR soundscapes."
        },
        {
          id: "PODCAST_MCAM",
          icon: "🎙️",
          grad: "linear-gradient(135deg,#1E3A8A,#2563EB)",
          label: "Podcast Multi-Cam",
          badge: "Cam A/B/Wide",
          desc: "Studio podcast & talkshow profesional: shot bergantian Host/Tamu, mic boom, lampu hangat & eyeline akurat.",
          instruction: "Direct like a top-tier multi-camera podcast/talkshow director: alternate crisply between Cam A (host medium close-up 50mm), Cam B (guest medium close-up 50mm), and Cam C (two-shot wide 28mm). Maintain strict 180-degree axis lock, accurate eyeline match, cozy practical key/fill/hair lighting, crisp broadcast dynamic microphones on boom arms, subtle active-listening reactions (nods/smiles), clean lower-third safe zone, and warm dry acoustic sound."
        },
        {
          id: "TABLIGH_LIVE",
          icon: "🕌",
          grad: "linear-gradient(135deg,#0B4232,#0F766E)",
          label: "Tabligh Akbar / Live TV",
          badge: "Videotron + Jamaah",
          desc: "Ceramah panggung besar/masjid/live TV: crane/jib shot, layar LED videotron, reaksi jamaah khidmat & gema halus.",
          instruction: "Direct like a senior live-broadcast television director for a major Islamic lecture/tabligh akbar: open with a sweeping crane/jib establishing shot revealing the grand stage, bright LED videotron backdrop (avoid garbled text!), and packed respectful audience. Alternate between dignified medium close-up on the speaker (male ustadz, female ustadzah in modest syar'i hijab, or child da'i), angled side profile shots, and respectful crowd reaction cutaways nodding softly. Crisp 3-point stage wash & backlight, clean lower-third safe zone, subtle natural hall/mosque ambience."
        },
        {
          id: "STANDUP_STAGE",
          icon: "🎤",
          grad: "linear-gradient(135deg,#7C2D12,#EA580C)",
          label: "Stand-Up Comedy Stage",
          badge: "Spotlight / Crowd",
          desc: "Panggung komedi bersih/santun: spotlight dramatis, ritme setup-punchline-jeda, cutaway tawa penonton.",
          instruction: "Direct like a Netflix/broadcast live stand-up comedy special director (clean, polite family-friendly comedy): frame the comedian under a crisp warm overhead spotlight against a dark stage backdrop with handheld mic. Pace camera cuts tightly to comedy rhythm: wider waist-up framing during setup, tighter punch-in on punchline expression, deliberate brief beat pause, and quick cutaway to laughing/clapping audience."
        },
        {
          id: "TV_NEWSROOM",
          icon: "📺",
          grad: "linear-gradient(135deg,#0F172A,#334155)",
          label: "Wawancara TV / News",
          badge: "Anchor & B-Roll",
          desc: "Gaya siaran berita & wawancara resmi: lower-third aman, desk anchor tajam, OTS reporter & sisipan B-roll.",
          instruction: "Direct like an authoritative national TV news & in-depth interview director: crisp 4K broadcast framing, balanced neutral key lighting, disciplined eye-line toward interviewer or camera lens, reserve the bottom 20% cleanly for lower-third name/title strap, intercut authoritative anchor/host questions with guest responses and crisp relevant B-roll cutaways."
        },
        {
          id: "WHITEBOARD_SCRIBE",
          icon: "✍️",
          grad: "linear-gradient(135deg,#0F766E,#14B8A6)",
          label: "Whiteboard & Scribe Animator",
          badge: "VideoScribe / RSA",
          desc: "Tangan & pensil/spidol/kapur menggambar sketsa bertahap di papan putih/hitam/kertas krem seiring narasi.",
          instruction: "Direct like a master Whiteboard Animation / RSA Animate / VideoScribe storyteller: keep a crisp top-down locked flat-lay camera over clean paper/whiteboard/chalkboard. Reveal each idea visually with clean black/chalk line-art sketches drawn progressively by a hand holding a marker/pencil/chalk. Connect concepts with neat hand-drawn arrows, simple visual metaphors, and zero visual clutter. Pace each stroke cleanly to spoken narration beats with soft tactile pencil/marker scribble foley."
        },
        {
          id: "EXPLAINER_DATA",
          icon: "📊",
          grad: "linear-gradient(135deg,#1D4ED8,#0EA5E9)",
          label: "Editorial & Data Director",
          badge: "Vox / Kurzgesagt",
          desc: "Motion graphic editorial bersih: diagram, grafik perbandingan, spotlight poin kunci & transisi tajam.",
          instruction: "Direct like a flagship Vox / Kurzgesagt editorial explainer director: crisp visual hierarchy, minimalist uncluttered geometry, smooth purposeful zooms onto the key visual metaphor or diagram, harmonious limited color palette, clean negative space for local overlays/subtitles (no garbled AI text inside images), punchy rhythmic paper-flip and soft pop SFX."
        },
        {
          id: "MAP_HISTORY",
          icon: "🗺️",
          grad: "linear-gradient(135deg,#78350F,#D97706)",
          label: "Historical Map & Atlas",
          badge: "Peta Kuno / Rute",
          desc: "Kamera menyusuri peta perkamen kuno, jalur ekspedisi, wilayah berubah & arsip sejarah dramatis.",
          instruction: "Direct like a prestige historical-map documentary director: sweeping overhead flat-lay pans across textured antique parchment maps, glowing route lines illustrating voyages/migrations, sepia archival vignette framing, crisp compass and terrain elevation cues, authentic tactile parchment & quill foley without garbled random labels."
        },
        {
          id: "SHADOW_FOLK",
          icon: "🎭",
          grad: "linear-gradient(135deg,#451A03,#B45309)",
          label: "Wayang & Cerita Nusantara",
          badge: "Siluet / Tradisi",
          desc: "Siluet wayang kulit & panggung cahaya blencong hangat penuh atmosfer kisah klasik Nusantara.",
          instruction: "Direct like a poetic Indonesian shadow-puppetry (wayang kulit) & folklore auteur: dramatic warm amber blencong oil-lamp backlight casting crisp intricate silhouettes across a woven cotton kelir screen, gentle layered shadow parallax, dignified traditional storytelling rhythm, subtle gamelan/gender resonance and calm measured pacing."
        }
      ];

      const BRAND_PROFILES_DEFAULT = [
        {
          id: "NJ", codePrefix: "NJ", label: "Nasihat Jawa (NJ)", icon: "🌾", accent: "#9E7427",
          houseId: "JAWA", workflowMode: "SINGLE", videoFormat: "DIALOGUE",
          genreId: "jawa_nasihat", genreGroup: "JAWA", visualStyleId: "cinematic",
          modestyMode: "MUSLIM_DRAMATIC", langCode: "jv-ID", sceneDurSec: 10, epDurSec: 30,
          ratio: "9:16", directorProfile: "JAWA_POETIC", dalilMode: "OFF",
          endCardFooter: "NASIHAT JAWA • TKS STUDIO",
          defaultHashtags: "#NasihatJawa #PituturLuhur #FilosofiJawa #Hikmah #Jawa #FBreels",
          defaultAffiliateCta: "",
          dnaTag: "NJ",
          directivePrompt: ""
        },
        {
          id: "VIA", codePrefix: "VIA", label: "Video Islam Anak (VIA)", icon: "🧸", accent: "#0B4232",
          houseId: "DAKWAH", workflowMode: "SINGLE", videoFormat: "DIALOGUE",
          genreId: "kids", genreGroup: "CORE", visualStyleId: "pixar_3d",
          modestyMode: "MUSLIM_DRAMATIC", langCode: "id-ID", sceneDurSec: 5, epDurSec: 15,
          ratio: "9:16", directorProfile: "VIRAL", dalilMode: "VIA",
          endCardFooter: "VIDEO ISLAM ANAK • TKS STUDIO",
          defaultHashtags: "#VideoIslamAnak #DakwahAnak #TausiyahAnak #ParentingMuslim #EdukasiAnak #FBreels",
          defaultAffiliateCta: "Cek rekomendasi buku cerita & perlengkapan anak Muslim di keranjang/link bio ya, Bunda!",
          dnaTag: "VIA",
          directivePrompt: "PRESET VIDEO ISLAM ANAK (VIA): gaya animasi 3D ramah anak, suasana rumah Muslim Indonesia yang hangat, cerah & sederhana, warna lembut. Gunakan bahasa Indonesia ringan, lembut, penuh kasih sayang, panggilan santun (Kakak/Adik), dan 1 pesan akhlak/doa praktis yang mudah ditiru anak. DILARANG menyebut promosi, jualan, keranjang kuning, atau affiliate di dalam dialog maupun voice-over."
        },
        {
          id: "DAPUR_TAKESHI", codePrefix: "DT", label: "Dapur Takeshi", icon: "🍜", accent: "#B45309",
          houseId: "VIRAL", workflowMode: "SINGLE", videoFormat: "DIALOGUE",
          genreId: "food_travelers", genreGroup: "LIFESTYLE", visualStyleId: "cinematic",
          modestyMode: "MUSLIM_DRAMATIC", langCode: "id-ID", sceneDurSec: 10, epDurSec: 30,
          ratio: "9:16", directorProfile: "DOCU", overlayTextOff: true, dalilMode: "OFF",
          endCardFooter: "DAPUR TAKESHI • RESEP RUM. MURAH",
          defaultHashtags: "#FBreels #DapurTakeshi #ResepRumahan #MasakanIndonesia #VlogMasak #MasakBareng",
          defaultAffiliateCta: "",
          dnaTag: "DAPUR_TAKESHI",
          directivePrompt: "MASTER PROMPT DAPUR TAKESHI (VERSI FINAL TERKUNCI): Konten Facebook Reels masak keluarga Indonesia (Tangerang, Banten). Tagline: Resep Rumahan, Murah, Gampang, Anti Gagal.\n- PILAR: (1) Masak Harian 1 menu murah, (2) Belanja Pagi (Tukang Sayur/Pasar Rakyat Pagi + tawar lucu natural), (3) Keluarga Nyicip (Ayah, Tata, Kenzie, Shirin reaksi jujur & lucu), (4) Pekarangan Hidup (panen, kambing/ayam/bebek/lele, TOGA), (5) Sapaan Harian.\n- POLA 5 BABAK (Episode 30-50 dtk / 3-5 scene × 10 dtk; episode pendek 20 dtk / 2 sc): Sc1 Masalah/Belanja/Bahan datang → Sc2 Masak di Dapur Kotor (lucu natural) → Sc3 Plating di Dapur Bersih → Sc4 Keluarga nyicip (reaksi paling lucu) → Sc5 Bunda tutup & tanya penonton 'Masak apa besok?'.\n- ATURAN GOOGLE FLOW WAJIB: Vertikal 9:16, fotorealistik sinematik 35mm, cahaya pagi cerah hangat, 24fps, 1 scene tepat 10 detik. DIALOG ON multi-karakter lip-sync Bahasa Indonesia natural (ada jeda wajar, WAJIB selesai 0,5 detik sebelum scene berakhir), dilarang diam/cuma narator! Gerakan wajib aktif (jalan, aduk, iris, angkat, sajikan, nyicip, tertawa). Musik akustik ceria pelan di bawah dialog. OVERLAY OFF (tanpa teks, tanpa subtitle, tanpa judul di video, tanpa watermark). Prompt visual Bahasa Inggris, dialog Bahasa Indonesia. DILARANG mencampur proyek lain (seperti VIA/Tata 3D) atau menyebut jualan/affiliate di dialog."
        },
        {
          id: "TKS_KIDS", codePrefix: "TK", label: "TKS Kids", icon: "🎈", accent: "#0284C7",
          houseId: "VIRAL", workflowMode: "SINGLE", videoFormat: "DIALOGUE",
          genreId: "kids", genreGroup: "CORE", visualStyleId: "pixar_3d",
          modestyMode: "MUSLIM_DRAMATIC", langCode: "id-ID", sceneDurSec: 5, epDurSec: 15,
          ratio: "9:16", directorProfile: "VIRAL", dalilMode: "OFF",
          endCardFooter: "TKS KIDS • ANIMASI CERIA",
          defaultHashtags: "#TKSKids #AnimasiAnak #CeritaLucuAnak #EdukasiAnak #ReelsAnak #FBreels",
          defaultAffiliateCta: "Mainan edukatif & buku aktivitas seru untuk si kecil ada di keranjang/link bio!",
          dnaTag: "TKS_KIDS",
          directivePrompt: "PRESET ANIMASI KOMEDI ANAK (TKS KIDS): ekspresi wajah ceria, jenaka & hangat, warna cerah ramah mata anak, humor slapstick bersih (tanpa kekerasan/ejekan kasar), ritme ceria dengan SFX kartun ringan (pop, boing, giggle, sparkle) dan ending positif. DILARANG menyebut promosi/link affiliate di dalam dialog maupun voice-over."
        },
        {
          id: "TKS_JOURNEY", codePrefix: "TJ", label: "TKS Journey", icon: "🧭", accent: "#0F766E",
          houseId: "VIRAL", workflowMode: "SINGLE", videoFormat: "MOVIE_STORYTELLING",
          genreId: "vlog_travelers", genreGroup: "LIFESTYLE", visualStyleId: "cinematic",
          modestyMode: "MUSLIM_DRAMATIC", langCode: "id-ID", sceneDurSec: 8, epDurSec: 24,
          ratio: "9:16", directorProfile: "DOCU", dalilMode: "OFF",
          endCardFooter: "TKS JOURNEY • PETUALANGAN",
          defaultHashtags: "#TKSJourney #TravelVlogIndonesia #JelajahNusantara #WisataDesa #AlamIndonesia #FBreels",
          defaultAffiliateCta: "Cek perlengkapan traveling & outdoor andalan TKS Journey di keranjang/link bio!",
          dnaTag: "TKS_JOURNEY",
          directivePrompt: "PRESET TRAVEL VLOG (TKS JOURNEY): wajib ikuti alur visual 3 tahap — (1) Hook Lokasi ikonik (establishing wide/aerial kota, desa, atau alam bebas), (2) Aksi & Rute perjalanan (tracking gimbal/POV jalan kaki, suasana & interaksi warga ramah), (3) Fakta Unik / Hikmah Lokal penutup. Sertakan ambience lokasi alami (angin, ombak, pasar desa, langkah kaki). DILARANG menyebut promosi/link affiliate di dalam voice-over."
        },
        {
          id: "ASMR_ALAM", codePrefix: "ASM", label: "ASMR Alam & Sleep", icon: "🌧️", accent: "#1B4332",
          houseId: "NATURE", workflowMode: "SINGLE", videoFormat: "PURE_AMBIENT",
          genreId: "relaxation_meditation", genreGroup: "NATURE", visualStyleId: "cinematic",
          modestyMode: "NONE", langCode: "id-ID", sceneDurSec: 10, epDurSec: 60,
          ratio: "9:16", directorProfile: "NATURE_SLOW", overlayTextOff: true, dalilMode: "OFF",
          endCardFooter: "ASMR ALAM • TKS STUDIO",
          defaultHashtags: "#ASMRAlam #HujanMalam #NatureSounds #SleepStories #HealingAlam #SlowCinema",
          defaultAffiliateCta: "",
          dnaTag: "ASMR_ALAM",
          directivePrompt: "PRESET ASMR ALAM / ZERO-VO: murni pemandangan alam tenang (hujan, hutan, sungai, kabut, jendela kayu) tanpa karakter manusia, tanpa voice-over, tanpa dialog, tanpa teks/watermark, dan tanpa instruksi busana. Fokus fisika air/angin/cahaya alami, tripod stabil, audio ambient berlapis & seamless loop."
        },
        {
          id: "EDUKASI_SEKOLAH", codePrefix: "EDU", label: "Edukasi & Sekolah", icon: "🎓", accent: "#1D4ED8",
          houseId: "EDUKASI", workflowMode: "SINGLE", videoFormat: "DIALOGUE",
          genreId: "education", genreGroup: "CORE", visualStyleId: "pixar_3d",
          modestyMode: "NETRAL_UMUM", langCode: "id-ID", sceneDurSec: 8, epDurSec: 32,
          ratio: "9:16", directorProfile: "DOCU", overlayTextOff: false, dalilMode: "OFF",
          endCardFooter: "TKS EDUKASI • BELAJAR SERU",
          defaultHashtags: "#TKSEdukasi #VideoPembelajaran #GuruKreatif #KurikulumMerdeka #BelajarSeru #EdukasiAnak",
          defaultAffiliateCta: "",
          dnaTag: "EDUKASI_SEKOLAH",
          directivePrompt: "MASTER PROMPT EDUKASI & SEKOLAH (NETRAL & FAKTUAL): Sesuaikan kosa kata, tempo, dan contoh secara ketat dengan Jenjang + Sub-Level (Usia/Kelas) + Mata Pelajaran + Format Konten. WAJIB akurat secara ilmiah (hindari fakta mengarang, beri catatan rujukan buku/sumber). Gunakan aturan NO TEXT / NO LABEL di dalam gambar/video AI; label anatomi/rumus/poin kunci selalu dirender via Edu Fact/Label Card PNG lokal atau diagram terverifikasi (Wikimedia Commons). Bersifat netral & inklusif untuk sekolah umum maupun madrasah."
        },
        {
          id: "UMKM_AFFILIATE", codePrefix: "UGC", label: "UMKM & Affiliate (UGC)", icon: "🛍️", accent: "#EA580C",
          houseId: "UMKM", workflowMode: "SINGLE", videoFormat: "DIALOGUE",
          genreId: "food_travelers", genreGroup: "LIFESTYLE", visualStyleId: "cinematic",
          modestyMode: "NETRAL_UMUM", langCode: "id-ID", sceneDurSec: 5, epDurSec: 20,
          ratio: "9:16", directorProfile: "VIRAL", overlayTextOff: false, dalilMode: "OFF",
          endCardFooter: "REVIEW JUJUR • TKS STUDIO",
          defaultHashtags: "#RekomendasiProduk #ReviewJujur #UMKMIndonesia #ShopeeAffiliate #TikTokShop #RacunBelanja",
          defaultAffiliateCta: "Link produk asli & promo terbaru sudah disematkan di keranjang/kolom komentar. Pastikan cek ulasan & varian sebelum checkout ya!",
          dnaTag: "UMKM_AFFILIATE",
          directivePrompt: "MASTER PROMPT UMKM & AFFILIATE (UGC JUJUR): Gaya rekaman smartphone natural terang (bukan iklan TV kaku). Wajib jujur sesuai fungsi nyata produk — DILARANG klaim berlebihan/medis palsu/BPOM palsu. Struktur: Hook Masalah 3 dtk → Close-up/Unboxing Produk → Demo & 1 catatan jujur → Penutup natural. CTA keranjang/link HANYA ditulis di CAPTION, bukan dipaksakan keras di dialog/VO."
        }
      ];

      const DT_MANDATORY_NEGATIVE = "no cartoon, no watermark, no morphing face, no changing face, no changing outfit, no transparent hijab, no tight clothes, no deformed hands, no extra fingers, no flicker, no jittery camera";

      const DT_HERO_BIBLE_10 = [
        { name: "Bunda Takeshi", role: "Hero Utama / Ibu (43 th)", voiceId: "Sulafat", seriesTag: "DAPUR_TAKESHI", hijrahArc: "SYARI_ALWAYS", desc: "43-year-old graceful Indonesian Muslim woman (NOT 25), healthy bright skin, sparkling eyes, warm gentle smile. Modest opaque SAGE GREEN syar'i hijab covering chest (#A8B8A0), loose sage green gamis dress, cream apron printed 'DAPUR TAKESHI' (#E8DCC8), light brown flat shoes (#C9A47A). Caring, energetic, skilled home cook." },
        { name: "Ayah Takeshi", role: "Ayah / Tukang Nyicip (48 th)", voiceId: "Orus", seriesTag: "DAPUR_TAKESHI", desc: "48-year-old Indonesian father, short black hair, neat light beard, relaxed warm smile. Plain dark gray t-shirt, black sweatpants, brown flip-flops. STRICTLY NO kopiah, NO peci, NO batik, NO sarung in home scenes. Friendly head of family, number 1 taste tester." },
        { name: "Tata", role: "Anak ke-1 (20 th)", voiceId: "Leda", seriesTag: "DAPUR_TAKESHI", hijrahArc: "SYARI_ALWAYS", desc: "20-year-old cheerful modern Indonesian Muslim young woman. Stylish opaque DUSTY PINK modern syar'i hijab covering chest, loose dusty pink modern gamis, cream apron 'DAPUR TAKESHI' when cooking, white sneakers. Cheerful, loves helping Bunda cook." },
        { name: "Kenzie", role: "Anak ke-2 (6 th)", voiceId: "Puck", seriesTag: "DAPUR_TAKESHI", desc: "6-year-old cute cheerful Indonesian boy, neat short black hair, wide innocent smile. LIGHT BLUE t-shirt with small frying pan illustration, cream shorts, blue flip-flops, cream kid apron 'DAPUR TAKESHI' when cooking. Active, funny, loves tasting food." },
        { name: "Shirin", role: "Anak ke-3 (5 th)", voiceId: "Aoede", seriesTag: "DAPUR_TAKESHI", hijrahArc: "SYARI_ALWAYS", desc: "5-year-old adorable Indonesian little girl, chubby cheeks, sweet innocent smile. Loose modest LIGHT LAVENDER PURPLE kids gamis and neat matching light lavender purple kids hijab (STRICTLY NOT pink, NOT dusty pink), cream kid apron 'DAPUR TAKESHI' when cooking, white shoes." },
        { name: "Tukang Sayur", role: "Penjual Sayur Keliling (50 th)", voiceId: "Charon", seriesTag: "DAPUR_TAKESHI", desc: "50-year-old friendly Indonesian male vegetable seller, green t-shirt, woven bamboo caping hat, loose black pants, flip-flops, black sling bag. Black underbone motorbike plate 'B 4721 KZ' with wooden rear box cart (NOT pushcart, NOT matic scooter), large colorful red-yellow-green-blue umbrella. Neat fresh spinach, kangkung, chili, tomato, carrot, cabbage, tofu, tempe, eggs, hanging scale." },
        { name: "Kambing", role: "Hewan Pekarangan", voiceId: "Puck", seriesTag: "DAPUR_TAKESHI", desc: "Young male goat, white fur with light brown patch on head, small curved horns, small red collar bell. Inside bamboo fence pen with straw bedding and bucket of cassava leaves. Sound: 'Mbeek... mbeek!'" },
        { name: "Ayam", role: "Hewan Pekarangan", voiceId: "Aoede", seriesTag: "DAPUR_TAKESHI", desc: "Golden brown hen with small red comb followed by 5 cute yellow chicks. Straw nest box with 3 eggs. Sound: 'Petok... petok!'" },
        { name: "Bebek", role: "Hewan Pekarangan", voiceId: "Leda", seriesTag: "DAPUR_TAKESHI", desc: "White female duck with yellow-orange beak followed by 4 yellow ducklings walking in a neat line near small clear pond. Sound: 'Kwek... kwek!'" },
        { name: "Ikan Lele", role: "Hewan Pekarangan", voiceId: "Orus", seriesTag: "DAPUR_TAKESHI", desc: "Shiny dark gray catfish with long whiskers swimming in a clean rectangular blue tarpaulin fish pond with clear water and fish pellets." }
      ];

      const DT_SET_BIBLE_7 = [
        { id: "DAPUR_KOTOR", icon: "🔥", label: "Dapur Kotor", desc: "Back cooking kitchen: gray cast-concrete counter, 2-burner gas stove on left, seasoned dark wok, white ceramic tile wall with small floral pattern, 2-basin stainless sink on right, green LPG cylinder, stainless dish rack. Authentic clean Indonesian kitchen (NOT dirty, NOT dark, NOT trash)." },
        { id: "DAPUR_BERSIH", icon: "✨", label: "Dapur Bersih", desc: "Front plating/filming kitchen: large bright teak wood table in center, clean white wall, hanging wooden shelf, white ceramic plates, clay bowls, wooden utensils, green houseplants, fresh flowers, large morning-light window. STRICTLY NO burnt wok, NO LPG cylinder visible." },
        { id: "DALAM_RUMAH", icon: "🛋️", label: "Dalam Rumah", desc: "Warm modest Indonesian family interior (not luxurious): cream fabric sofa, woven brown rug, 6-chair teak dining table, rattan pendant lamp, cream-white walls, cream curtains, family photos." },
        { id: "HALAMAN_RUMAH", icon: "🌳", label: "Halaman Rumah", desc: "Cream ceramic terrace, 2 wooden chairs and small table, large mango tree on left, small wooden swing, brown paving blocks, neat green grass, colorful flower pots, low black iron fence, wooden gate." },
        { id: "PEKARANGAN", icon: "🌿", label: "Pekarangan", desc: "Home backyard garden: raised beds of spinach, water spinach, chili, tomato; goat pen, chicken coop, blue tarpaulin catfish pond, TOGA herbal pots (ginger, turmeric, lemongrass, aloe vera), banana trees, bamboo fence." },
        { id: "DEPAN_PAGAR", icon: "🛵", label: "Depan Pagar", desc: "Front paved residential road right outside house gate, regular morning stop for motorbike vegetable seller, bright warm morning sunlight." },
        { id: "PASAR_RAKYAT_PAGI", icon: "🏪", label: "Pasar Rakyat Pagi", desc: "Morning-only traditional market: bamboo archway sign 'PASAR RAKYAT PAGI', alternating blue and orange tarp canopies, neat stalls for fresh veggies, fruit, fish on ice, meat, hijabi female vendors, bamboo baskets, green market scales. Lively yet tidy (NOT muddy slum, NOT night market, NOT supermarket)." }
      ];

      const DT_SEED_EPISODES = [
        { code: "DT001", title: "Bunda Belanja Pagi ke Tukang Sayur", note: "Menu: Sayur Bayam Jagung + Tempe Goreng • 20 dtk (2 scene) • Depan Pagar", done: true },
        { code: "DT002", title: "Bunda Masak Sayur Bayam Jagung + Tempe Goreng", note: "Menu: Sayur Bayam Jagung + Tempe Goreng • 30 dtk (3 scene) • Dapur Kotor & Bersih", done: false }
      ];

      const NJ_V2_GROUPS = {
        A: "Watak & Pengendalian Diri",
        B: "Keluarga & Antargenerasi",
        C: "Tetangga & Masyarakat",
        D: "Rezeki & Pekerjaan",
        E: "Ilmu, Adab & Tutur Kata",
        F: "Sabar & Cobaan Hidup",
        G: "Falsafah & Kedewasaan",
        H: "Tradisi & Kearifan Lokal"
      };
      const NJ_V2_TAG_STYLES = {
        "P": { bg: "#DCFCE7", fg: "#166534", label: "P • Paribasan" },
        "P/N": { bg: "#CCFBF1", fg: "#115E59", label: "P/N • Tradisi+Nilai" },
        "N": { bg: "#DBEAFE", fg: "#1E40AF", label: "N • Nilai Jawa" },
        "N/M": { bg: "#E0E7FF", fg: "#3730A3", label: "N/M • Nilai+Modern" },
        "N/P": { bg: "#FEF3C7", fg: "#92400E", label: "N/P • Cek Urutan" },
        "M": { bg: "#F1F5F9", fg: "#334155", label: "M • Modern" }
      };
      // 200 episode terkunci Nasihat Jawa V2.0: [code, title, tag, makna, briefVisual, group]
      const NJ_V2_SEED_COMPACT = [["NJ001","OJO DUMEH","P","Jangan mentang-mentang punya kelebihan lalu merendahkan orang.","orang kaya memperlakukan tetangga lamanya dengan buruk.","A"],["NJ002","OJO ADIGANG, ADIGUNG, ADIGUNA","P","Jangan menyombongkan kekuatan, kekuasaan, atau kepintaran.","orang berkuasa gagal karena meremehkan orang kecil.","A"],["NJ003","OJO KEMINTER","M","Jangan merasa paling pintar dan menolak pendapat orang lain.","orang sok tahu melakukan kesalahan karena tidak mau mendengar.","A"],["NJ004","DADI WONG KUDU ANDHAP ASOR","M","Rendah hati bukan merendahkan diri; tetap menghormati siapa pun tanpa merasa lebih tinggi.","Orang berilmu membantu warga sederhana dengan sopan dan tidak memamerkan kepintarannya.","A"],["NJ005","OJO KEMENTHUS","M","Jangan congkak atau merasa paling hebat.","seseorang membanggakan diri, lalu menyadari keterbatasannya.","A"],["NJ006","OJO NESU","M","Kendalikan amarah sebelum berbicara atau bertindak.","seseorang menahan emosi saat dipancing pertengkaran.","A"],["NJ007","OJO KESUSU","M","Jangan terburu-buru mengambil keputusan.","orang tergesa memilih jalan lalu menghadapi akibatnya.","A"],["NJ008","ALON-ALON WATON KELAKON","P","Bertindak cermat dan terarah, bukan asal lambat.","pekerjaan yang selesai rapi karena dikerjakan teliti.","A"],["NJ009","OJO NGERSULA","M","Jangan terus menggerutu tanpa mencari jalan keluar.","orang mengeluh tentang pekerjaan, sementara masalahnya tak diselesaikan.","A"],["NJ010","OJO IRI ATI","M","Jangan iri atas rezeki atau keberhasilan orang lain.","seseorang sibuk membandingkan hidup, lalu lupa mengembangkan dirinya.","A"],["NJ011","OJO KERAS KEPALA","M","Terbuka terhadap masukan yang masuk akal.","seseorang menolak saran, kemudian mengakui kesalahannya.","A"],["NJ012","OJO PLIN-PLAN","M","Jangan mudah berubah pendirian karena tekanan sesaat.","seseorang menepati keputusan yang sudah dipertimbangkan.","A"],["NJ013","OJO MALES","M","Jangan membiasakan diri menghindari usaha.","kesempatan datang, tetapi tokoh memilih bermalas-malasan.","A"],["NJ014","OJO KAKEHAN ALASAN","M","Jangan menjadikan alasan sebagai cara lari dari tanggung jawab.","pekerjaan terbengkalai karena selalu ditunda.","A"],["NJ015","OJO GAMPANG NYERAH","M","Jangan berhenti hanya karena mengalami kegagalan.","seseorang memperbaiki hasil kerja setelah percobaan pertama gagal.","A"],["NJ016","OJO NGEMIS PUJIAN","M","Berbuat baik bukan semata-mata untuk dipuji.","seseorang membantu diam-diam tanpa menunggu ucapan terima kasih.","A"],["NJ017","OJO SENENG NGECE","M","Jangan menjadikan kekurangan orang sebagai bahan ejekan.","seseorang diejek karena penampilannya, lalu dibela dengan bijak.","A"],["NJ018","OJO GAMPANG TERSINGGUNG","M","Jangan cepat bereaksi sebelum memahami maksud ucapan.","salah paham yang selesai setelah kedua pihak berbicara.","A"],["NJ019","OJO KAKEHAN MAIDO","M","Jangan hanya mencela; berikan solusi yang membangun.","orang yang mengkritik diminta ikut memperbaiki masalah.","A"],["NJ020","OJO NGAPUSI","M","Jangan berbohong untuk memperoleh keuntungan.","kebohongan dalam transaksi terbongkar.","A"],["NJ021","OJO NYINDIR","M","Sampaikan keberatan dengan jujur dan santun.","sindiran memicu salah paham, lalu tokoh belajar bicara langsung.","A"],["NJ022","OJO NGADU DOMBA","M","Jangan memecah hubungan dengan menyebarkan cerita.","dua sahabat hampir bertengkar akibat kabar yang dipelintir.","A"],["NJ023","OJO NGOMONG SAKAREPE DEWE","M","Pikirkan dampak ucapan sebelum berbicara.","kata-kata kasar melukai orang dekat.","A"],["NJ024","OJO MERASA PALING BENER","M","Jangan menutup diri dari fakta dan pendapat lain.","tokoh akhirnya mengakui bahwa ia salah.","A"],["NJ025","OJO LALI NGACA","M","Periksa kekurangan diri sebelum menghakimi orang lain.","tokoh mencela orang, lalu menyadari kesalahan serupa pada dirinya.","A"],["NJ026","NGAJENI WONG TUO","N","Hormati orang tua dengan ucapan dan tindakan.","anak dewasa merawat dan mendengarkan orang tuanya.","B"],["NJ027","OJO KASAR KARO BOJO","M","Jangan menyakiti pasangan dengan ucapan atau tindakan.","pertengkaran rumah tangga diselesaikan dengan komunikasi.","B"],["NJ028","OJO LALI KELUARGA","M","Jangan mengejar pekerjaan sampai melupakan keluarga.","seseorang pulang dan menyadari anaknya menunggu.","B"],["NJ029","OJO MUNG NUNTUT KARO BOJO","M","Jangan hanya menuntut pasangan; hargai perjuangannya.","suami dan istri saling memahami beban masing-masing.","B"],["NJ030","OJO MBEDAKKE ANAK","M","Berikan kasih sayang dan kesempatan secara adil.","orang tua menyadari perlakuan berbeda terhadap dua anak.","B"],["NJ031","OJO LALI NDIDIK ANAK","M","Pendidikan anak dimulai dari teladan keluarga.","anak meniru perilaku baik orang tuanya.","B"],["NJ032","OJO BENTAK ANAK","M","Tegas tanpa merendahkan atau menakut-nakuti.","orang tua mengganti bentakan dengan penjelasan.","B"],["NJ033","OJO LALI NGAJAK ANAK NGOBROL","M","Dengarkan perasaan dan cerita anak.","orang tua meletakkan ponsel untuk mendengarkan anak.","B"],["NJ034","OJO GENGSI NYUWUN SEPURO","M","Jangan gengsi meminta maaf kepada keluarga.","orang tua mengakui kesalahan kepada anak.","B"],["NJ035","NGAJENI MOROTUO","N","Hormati mertua dan jaga hubungan keluarga pasangan.","menantu menyambut dan membantu mertua.","B"],["NJ036","OJO LALI KIRIM KABAR","M","Perhatian sederhana menjaga kedekatan keluarga.","anak merantau menelepon orang tuanya.","B"],["NJ037","OJO REBUTAN KARO SEDULUR","M","Jangan biarkan persaingan merusak persaudaraan.","saudara berselisih soal harta, lalu berdamai.","B"],["NJ038","TULUNG-TINULUNG KARO SEDULUR","N","Saling membantu tanpa terus menghitung balasan.","saudara membantu ketika keluarga tertimpa kesulitan.","B"],["NJ039","OJO NGOMONG ELEK KARO SEDULUR","M","Jangan menjelekkan keluarga sendiri.","konflik saudara diselesaikan melalui musyawarah.","B"],["NJ040","OJO LALI SILATURAHMI","M","Rawat hubungan meskipun berjauhan.","keluarga lama bertemu kembali.","B"],["NJ041","OMAH KUWI PANGGONAN AYEM","M","Rumah harus menjadi tempat aman dan nyaman.","keluarga saling mendengarkan saat makan bersama.","B"],["NJ042","MIKUL DHUWUR, MENDHEM JERO","P/N","Junjung kebaikan orang tua dan jaga kehormatan keluarga secara bijaksana; bukan menutupi kejahatan.","anak mengenang jasa orang tua sambil menyelesaikan masalah keluarga dengan benar.","B"],["NJ043","OJO NGUNGKIT KESALAHAN LAWAS","M","Jangan terus menggunakan kesalahan lama untuk melukai pasangan atau keluarga.","pertengkaran berhenti ketika tokoh memilih fokus pada solusi.","B"],["NJ044","OJO MUNG NYALAHKE BOJO","M","Jangan menjadikan pasangan kambing hitam setiap masalah.","pasangan membagi tanggung jawab rumah tangga.","B"],["NJ045","OJO LALI NGAJENI ANAK","M","Hormati anak sebagai pribadi yang sedang belajar tumbuh.","orang tua meminta pendapat anak dengan sungguh-sungguh.","B"],["NJ046","OJO NGANCAM ANAK","M","Jangan menggunakan ancaman sebagai pola mendidik.","orang tua menjelaskan konsekuensi dengan tenang.","B"],["NJ047","OJO JANJI SING ORA BISA DITEPATI","M","Jangan memberi harapan palsu kepada anak.","anak menunggu janji yang tidak ditepati, lalu orang tua memperbaikinya.","B"],["NJ048","OJO LALI NGURUS WONG TUO","M","Perhatikan kebutuhan orang tua yang semakin lanjut usia.","anak membantu orang tua beraktivitas.","B"],["NJ049","OJO NGUTAMAKKE GENGSI TINIMBANG KELUARGA","M","Jangan mengorbankan kebutuhan keluarga demi penampilan sosial.","keluarga memilih kebutuhan pokok daripada pamer kemewahan.","B"],["NJ050","OJO LALI MATUR NUWUN KARO KELUARGA","M","Jangan menganggap pengorbanan keluarga sebagai hal biasa.","anggota keluarga saling berterima kasih atas pekerjaan kecil.","B"],["NJ051","TEPA SLIRA","N","Menimbang perasaan orang lain sebelum bertindak.","tokoh mengecilkan suara karena tetangga sedang sakit.","C"],["NJ052","GUYUB RUKUN","N","Menjaga kerukunan dan menyelesaikan perselisihan secara damai.","warga berbeda pendapat akhirnya bermusyawarah.","C"],["NJ053","GOTONG ROYONG","N","Beban bersama menjadi ringan ketika dikerjakan bersama.","warga memperbaiki jalan kampung.","C"],["NJ054","SAMBATAN","N","Saling membantu dalam pekerjaan atau hajatan warga.","tetangga membantu memasang tenda hajatan.","C"],["NJ055","GUGUR GUNUNG","N","Kerja bersama demi kepentingan masyarakat.","warga membersihkan saluran air bersama.","C"],["NJ056","OJO NGRASANI","M","Jangan membicarakan keburukan orang di belakangnya.","obrolan gosip dihentikan dengan ajakan bicara baik-baik.","C"],["NJ057","OJO NGUTANG TANPA ITUNG-ITUNGAN","M","Jangan berutang tanpa menghitung kemampuan membayar.","keluarga menyusun anggaran sebelum meminjam.","C"],["NJ058","OJO LALI BAYAR UTANG","M","Tunaikan kewajiban kepada orang yang telah membantu.","tokoh datang membayar utang sesuai kesepakatan.","C"],["NJ059","OJO PAMER KARO TETANGGA","M","Jangan membuat tetangga merasa rendah dengan pamer kekayaan.","tokoh memilih hidup sederhana.","C"],["NJ060","OJO NGATUR URIP TETANGGA","M","Hormati privasi dan keputusan rumah tangga orang lain.","warga menahan diri dari campur tangan.","C"],["NJ061","OJO NGALAHKE TETANGGA","M","Jangan menjadikan hidup bertetangga sebagai perlombaan.","dua keluarga berhenti saling pamer.","C"],["NJ062","OJO CURIGA TANPA BUKTI","M","Jangan menuduh tetangga tanpa dasar.","salah sangka diselesaikan setelah fakta diketahui.","C"],["NJ063","OJO LALI NYAPA","M","Sapaan menjaga keakraban dan rasa hormat.","tetangga yang lama tak bertegur sapa mulai menyapa.","C"],["NJ064","OJO NGOMONG MBURI","M","Selesaikan masalah secara langsung dan santun.","warga berbicara baik-baik dengan orang yang bersangkutan.","C"],["NJ065","OJO NOLAK REWANG TANPA ALASAN","M","Jangan menutup diri dari kebiasaan saling membantu jika mampu.","warga ikut membantu hajatan.","C"],["NJ066","OJO NGELUH TANPA SOLUSI","M","Sampaikan masalah kampung dengan usulan perbaikan.","warga mengusulkan solusi saat rapat.","C"],["NJ067","JAGA RESIK KAMPUNG","N","Kebersihan lingkungan adalah tanggung jawab bersama.","warga membersihkan selokan dan jalan.","C"],["NJ068","OJO BUANG SAMPAH SEMBARANGAN","M","Jangan merusak lingkungan yang digunakan bersama.","orang membuang sampah pada tempatnya.","C"],["NJ069","OJO NGAPUSI WARGA","M","Jangan menipu atau menyalahgunakan kepercayaan masyarakat.","pengurus mengembalikan uang kas secara transparan.","C"],["NJ070","OJO LALI MUSYAWARAH","N","Cari keputusan bersama dengan mendengarkan berbagai pihak.","rapat kampung yang semula tegang menjadi tertib.","C"],["NJ071","RUMANGSA MELU HANDARBENI","N","Merasa ikut memiliki dan bertanggung jawab atas lingkungan.","warga menjaga fasilitas umum.","C"],["NJ072","RUMANGSA WAJIB HANGRUNGKEBI","N","Merasa wajib menjaga sesuatu yang menjadi tanggung jawab bersama.","warga mencegah kerusakan fasilitas kampung.","C"],["NJ073","AJA MENANG DEWE","P/N","Jangan memaksakan kemenangan sendiri.","tokoh mengalah demi keputusan yang adil.","C"],["NJ074","WANI NGALAH LUHUR WEKASANE","P","Mengalah secara bijak dapat menjaga hubungan dan kehormatan.","dua orang berhenti bertengkar demi perdamaian.","C"],["NJ075","YEN MENANG AJA SAWENANG-WENANG","P","Jangan sewenang-wenang ketika berada di posisi unggul.","pemenang memberi kesempatan pihak yang kalah.","C"],["NJ076","OJO MBURU DUIT TOK","M","Jangan menjadikan uang satu-satunya tujuan hidup.","pekerja menyadari keluarganya membutuhkan waktu bersama.","D"],["NJ077","OJO LALI ASAL-USUL","M","Jangan melupakan asal-usul dan orang yang pernah membantu.","orang sukses kembali menemui guru lamanya.","D"],["NJ078","OJO NGELUH REJEKI","M","Jangan hanya mengeluh; evaluasi usaha dan peluang.","pedagang memperbaiki cara berjualan.","D"],["NJ079","OJO LALI KERJA KERAS","M","Hasil baik memerlukan usaha dan ketekunan.","petani merawat tanaman sampai panen.","D"],["NJ080","OJO NGAPUSI DAGANG","M","Jangan menipu pembeli atau memanipulasi kualitas barang.","pedagang mengembalikan timbangan ke ukuran benar.","D"],["NJ081","OJO LALI NABUNG","M","Sisihkan penghasilan untuk kebutuhan mendatang.","keluarga memasukkan uang ke tabungan.","D"],["NJ082","OJO BOROS","M","Bedakan kebutuhan dan keinginan.","tokoh membatalkan pembelian yang tidak diperlukan.","D"],["NJ083","OJO PAMER REJEKI","M","Jangan memamerkan harta demi pengakuan.","tokoh memilih membantu daripada memamerkan barang baru.","D"],["NJ084","OJO NGIRI REJEKINE WONG","M","Jangan iri pada rezeki orang lain.","pedagang fokus memperbaiki dagangannya sendiri.","D"],["NJ085","OJO NGREMEHKE PEMBELI","M","Hargai pembeli dengan pelayanan yang jujur.","pedagang melayani pelanggan lanjut usia dengan sabar.","D"],["NJ086","OJO NUNDA-NUNDA KERJA","M","Selesaikan tugas tepat waktu.","pekerja menyelesaikan tugas sebelum tenggat.","D"],["NJ087","OJO LALI ISTIRAHAT","M","Kerja perlu diimbangi istirahat.","pekerja berhenti sejenak setelah pekerjaan berat.","D"],["NJ088","OJO NGAPUSI BOS","M","Jangan memanipulasi laporan atau pekerjaan.","karyawan memilih jujur tentang kesalahan kerja.","D"],["NJ089","OJO NGREMEHKE KANCA KERJA","M","Hargai kontribusi setiap rekan kerja.","tim mengakui peran petugas kebersihan.","D"],["NJ090","OJO TEKAN TELAT","M","Hargai waktu dan kesepakatan.","pekerja datang lebih awal untuk menyiapkan tugas.","D"],["NJ091","KERJA KANGGO URIP, DUDU URIP KANGGO KERJA","N/M","Pekerjaan penting, tetapi bukan seluruh kehidupan.","tokoh menutup laptop dan menghabiskan waktu bersama keluarga.","D"],["NJ092","NRIMA ING PANDUM","N","Menerima bagian atau keadaan dengan lapang hati, bukan berhenti berusaha.","petani menerima hasil panen sederhana sambil merencanakan musim berikutnya.","D"],["NJ093","JER BASUKI MAWA BEYA","P","Keberhasilan memerlukan biaya, usaha, atau pengorbanan yang sepadan.","pemuda berlatih tekun untuk mencapai keahlian.","D"],["NJ094","SEPI ING PAMRIH, RAME ING GAWE","N","Bekerja sungguh-sungguh tanpa menjadikan pujian sebagai tujuan utama.","warga menyelesaikan pekerjaan sosial tanpa mencari sorotan.","D"],["NJ095","OJO NGGAMPANGKE DUIT","M","Hargai uang hasil kerja dan gunakan dengan bijak.","seseorang menghitung pengeluaran sebelum membeli.","D"],["NJ096","OJO NGUTANG KANGGO GAYA","M","Jangan berutang demi mempertahankan penampilan.","tokoh menolak membeli barang mewah dengan pinjaman.","D"],["NJ097","OJO NGAPUSI TIMBANGAN","M","Jangan mengurangi hak pembeli dalam transaksi.","pedagang mengoreksi timbangan yang tidak tepat.","D"],["NJ098","OJO NGGAMPANGKE PEKERJAAN WONG","M","Jangan meremehkan pekerjaan orang lain.","seseorang menghargai pekerja kasar yang menyelesaikan tugas penting.","D"],["NJ099","OJO NYALAHGUNAKKE WEWENANG","M","Jangan memakai jabatan atau kuasa untuk menekan orang lain atau mengambil keuntungan pribadi.","Seorang atasan menolak permintaan curang dan menggunakan kewenangannya untuk melindungi anggota tim.","D"],["NJ100","OJO LALI TANGGUNG JAWAB","M","Jangan meninggalkan kewajiban saat keadaan tidak nyaman.","pekerja menyelesaikan tugas yang sudah diterima.","D"],["NJ101","OJO LALI NGAJENI GURU","M","Hormati orang yang mengajarkan ilmu.","murid dewasa kembali mengucapkan terima kasih kepada gurunya.","E"],["NJ102","OJO LALI SINAU","M","Jangan berhenti belajar meskipun sudah dewasa.","seorang ayah belajar keterampilan baru bersama anaknya.","E"],["NJ103","OJO NYONTEK","M","Jangan mengambil hasil kerja orang lain sebagai milik sendiri.","siswa memilih mengerjakan ujian dengan jujur.","E"],["NJ104","OJO LALI TATA KRAMA","N","Jaga kesopanan dalam sikap dan perilaku sesuai situasi serta lawan bicara.","Pemuda bersikap sopan saat bertamu dan menghormati tuan rumah.","E"],["NJ105","OJO NGOMONG KASAR","M","Ucapan kasar dapat melukai orang meskipun tidak ada kekerasan fisik.","seseorang memperbaiki ucapannya setelah melihat temannya tersinggung.","E"],["NJ106","OJO LALI PAMIT","M","Beri tahu orang rumah ketika hendak pergi.","anak berpamitan kepada orang tua sebelum berangkat.","E"],["NJ107","OJO NYELA WONG NGOMONG","M","Dengarkan orang sampai selesai sebelum menanggapi.","tokoh menahan diri untuk tidak memotong pembicaraan.","E"],["NJ108","OJO TAKON SING NGLARANI","M","Jangan bertanya dengan cara mempermalukan atau melukai perasaan.","seseorang mengganti pertanyaan sensitif dengan ucapan empatik.","E"],["NJ109","OJO LALI NGAJENI TAMU","N","Sambut tamu dengan ramah dan hormat.","keluarga menyambut tamu yang datang ke rumah.","E"],["NJ110","OJO LALI MATUR NUWUN","M","Biasakan berterima kasih atas bantuan sekecil apa pun.","anak berterima kasih kepada petugas kebersihan.","E"],["NJ111","AJINING DIRI SAKA LATHI","P","Kehormatan seseorang tercermin dari tutur katanya.","Tokoh memilih kata yang santun ketika berbeda pendapat.","E"],["NJ112","AJINING RAGA SAKA BUSANA","P","Penampilan yang pantas menunjukkan penghormatan terhadap diri dan situasi.","pemuda berpakaian rapi saat menghadiri acara adat.","E"],["NJ113","EMPAN PAPAN","N","Tahu menempatkan diri sesuai keadaan dan tempat.","tokoh menyesuaikan perilaku ketika berada di rumah duka dan pesta.","E"],["NJ114","TANGGAP ING SASMITA","N","Peka terhadap isyarat dan perasaan orang lain.","seseorang menyadari temannya sedang tidak nyaman lalu mengubah topik.","E"],["NJ115","AJA WATON OMONG","P/N","Jangan berbicara sembarangan tanpa memikirkan kebenaran dan akibatnya.","tokoh menghentikan rumor sebelum menyebarkannya.","E"],["NJ116","MENENG KUWI EMAS","P/N","Dalam keadaan tertentu, diam lebih bijaksana daripada membalas provokasi atau memperpanjang pertengkaran.","Tokoh memilih tidak membalas hinaan, menenangkan diri, lalu mengajak bicara saat suasana membaik.","E"],["NJ117","NGONO YO NGONO, NING OJO NGONO","P/N","Sesuatu yang boleh dilakukan tetap memiliki batas kepantasan.","bercanda yang berlebihan membuat teman terluka, lalu tokoh meminta maaf.","E"],["NJ118","KEBO NUSU GUDEL","P","Orang yang lebih tua pun dapat belajar dari generasi muda.","Kakek belajar menggunakan teknologi dari cucunya.","E"],["NJ119","NGELMU KUWI KALAKONE KANTHI LAKU","P/N","Ilmu harus diwujudkan dalam perilaku, bukan hanya diucapkan.","orang yang mengajarkan kejujuran terlihat jujur dalam transaksi.","E"],["NJ120","AJA MUNG NGERTI, NING KUDU NGERTENI","M","Jangan hanya mengetahui informasi; pahami keadaan dan akibatnya.","tokoh mencari tahu latar belakang sebelum menghakimi.","E"],["NJ121","WANI NGAKU SALAH","M","Berani mengakui kesalahan merupakan awal perbaikan.","pemimpin meminta maaf kepada timnya.","E"],["NJ122","OJO KAGETAN, OJO GUMUNAN","N","Jangan mudah silau oleh hal baru, kemewahan, atau pujian.","tokoh tetap sederhana ketika melihat tetangga membeli barang mahal.","E"],["NJ123","OJO NGASORKE WONG SING LAGI SINAU","M","Jangan merendahkan orang yang belum menguasai sesuatu; beri ruang untuk belajar dan berkembang.","Seorang pemula melakukan kesalahan, lalu rekan yang lebih berpengalaman membimbingnya tanpa mengejek.","E"],["NJ124","OJO NGOMONG JANJI PALSU","M","Jangan mengucapkan janji yang tidak sungguh-sungguh ingin ditepati.","tokoh memilih berkata jujur daripada menjanjikan sesuatu.","E"],["NJ125","OJO NYEBARKE KABAR DURUNG CETHA","M","Jangan menyebarkan kabar yang belum jelas kebenarannya karena dapat merugikan orang lain.","Tokoh menghentikan pesan berantai yang belum terverifikasi dan memilih memeriksa sumbernya.","E"],["NJ126","SABAR NING KANGELAN","N/M","Hadapi kesulitan dengan tenang sambil tetap berikhtiar.","petani menghadapi gagal panen lalu menyiapkan penanaman berikutnya.","F"],["NJ127","OJO NYALAHKE GUSTI","M","Jangan menjadikan kesulitan sebagai alasan berhenti berusaha dan memperbaiki diri.","seseorang berdoa lalu mengambil langkah nyata menyelesaikan masalah.","F"],["NJ128","OJO PUTUS ASA NING SAKIT","M","Saat sakit, tetap berusaha menjalani perawatan dan menjaga harapan.","pasien menjalani pemulihan dengan dukungan keluarga.","F"],["NJ129","OJO LALI NDONGA","N","Berdoa dan berharap sembari melakukan usaha yang dapat dikerjakan.","tokoh berdoa sebelum kembali bekerja.","F"],["NJ130","OJO NGELUH TERUS","M","Jangan terjebak dalam keluhan; cari langkah kecil yang bisa dilakukan.","tokoh berhenti mengeluh lalu mulai membereskan masalah.","F"],["NJ131","OJO NGUNGKIT MUSIBAH","M","Jangan memakai musibah masa lalu untuk menyakiti orang lain.","seseorang menahan diri agar tidak mengungkit kejadian lama.","F"],["NJ132","OJO NGREMEHKE UJIAN WONG","M","Jangan meremehkan beban yang sedang ditanggung orang lain.","warga mendengarkan masalah tetangganya tanpa menghakimi.","F"],["NJ133","OJO NYALAHKE WONG NING MUSIBAH","M","Jangan terburu-buru mencari kambing hitam ketika musibah terjadi.","warga lebih dulu menolong korban sebelum mencari penyebab.","F"],["NJ134","OJO LALI BANGKIT MANEH","M","Setelah jatuh, evaluasi dan mulai kembali.","pedagang membuka warung kembali setelah mengalami kerugian.","F"],["NJ135","OJO MERASA PALING SUSAH","M","Jangan menganggap hanya diri sendiri yang memiliki penderitaan.","dua orang saling mendengarkan dan menyadari beban masing-masing.","F"],["NJ136","OJO NGILANGKE PANGAREP-AREP WONG LIYO","M","Jangan mematahkan harapan orang lain dengan ucapan sembrono ketika mereka sedang berjuang.","Seseorang hampir menyerah setelah diremehkan, lalu mendapat dukungan tulus untuk mencoba lagi.","F"],["NJ137","OJO NGELUH SAKIT TANPA USAHA","M","Keluhan perlu diikuti tindakan yang tepat, termasuk mencari bantuan saat dibutuhkan.","orang sakit memeriksakan diri dan mengikuti saran perawatan.","F"],["NJ138","OJO KEKEHAN MIKIR NASIB","M","Jangan menghabiskan tenaga untuk meratapi nasib tanpa bertindak.","pemuda mulai mencari pekerjaan setelah lama merasa putus asa.","F"],["NJ139","OJO KAPOK NGGAWE APIK","M","Jangan berhenti berbuat baik hanya karena pernah dikecewakan.","tokoh tetap menolong orang lain dengan batas yang sehat.","F"],["NJ140","IKHLAS TANPA NYERAH","N/M","Menerima hal yang tak bisa diubah sambil tetap memperjuangkan yang masih bisa diperbaiki.","tokoh menerima kegagalan dan menyusun rencana baru.","F"],["NJ141","OJO LALI SYUKUR NING SUSAH","M","Tetap mengenali hal baik di tengah kesulitan tanpa menyangkal rasa sedih.","keluarga sederhana saling menguatkan saat menghadapi masalah.","F"],["NJ142","OJO LALI SYUKUR NING SEHAT","M","Hargai kesehatan dengan menjaga tubuh dan kebiasaan sehari-hari.","seseorang mulai merawat tubuh setelah pulih dari sakit.","F"],["NJ143","SING SABAR BAKAL SUBUR","P/N","Kesabaran yang disertai usaha dapat menghasilkan sesuatu yang baik.","benih yang dirawat tumbuh menjadi tanaman.","F"],["NJ144","OJO NGREMEHKE PROSES","M","Hasil yang baik sering membutuhkan waktu dan tahapan.","tukang kayu mengerjakan perabot secara bertahap.","F"],["NJ145","OJO MUNG NYALAHKE NASIB","M","Jangan hanya menyalahkan keadaan; kenali pilihan yang masih tersedia.","tokoh mengubah strategi setelah gagal.","F"],["NJ146","ELING LAN WASPADA","P/N","Ingat tujuan dan jati diri, sekaligus waspada terhadap bahaya dari luar maupun dorongan diri sendiri.","tokoh menolak ajakan melakukan kecurangan.","F"],["NJ147","OJO KEPEPET NGANTI LALI AKAL","M","Dalam keadaan terdesak, tetap berpikir jernih.","tokoh mencari jalan aman ketika menghadapi masalah mendadak.","F"],["NJ148","OJO GAMPANG PANIK","M","Jangan membuat keadaan semakin buruk karena panik.","warga mengatur langkah saat menghadapi keadaan darurat.","F"],["NJ149","OJO NINGGALKE KANCA NING KANGELAN","M","Jangan meninggalkan teman yang sedang membutuhkan dukungan.","teman menemani sahabat melewati masa sulit.","F"],["NJ150","OJO LALI NYUWUN TULUNG","M","Meminta bantuan saat diperlukan bukan tanda kelemahan.","tokoh akhirnya meminta pertolongan kepada tetangga.","F"],["NJ151","URIP IKU URUP","N","Hidup hendaknya memberi manfaat dan menerangi kehidupan orang lain.","orang sederhana membantu banyak warga.","G"],["NJ152","MEMAYU HAYUNING BAWANA","N","Menjaga keharmonisan, keselamatan, dan kebaikan hubungan manusia dengan alam.","warga merawat sumber air dan lingkungan.","G"],["NJ153","SAPA NANDUR BAKAL NGUNDHUH","P","Setiap tindakan membawa akibat yang pada waktunya akan dirasakan.","seseorang yang menanam kebaikan menerima pertolongan saat membutuhkan.","G"],["NJ154","BECIK KETITIK, ALA KETARA","P","Kebaikan dan keburukan pada akhirnya akan tampak.","kebohongan terbongkar, sementara kejujuran terbukti.","G"],["NJ155","OJO KETUNGKUL MARANG KALUNGGUHAN","N","Jangan terobsesi pada jabatan hingga melupakan nilai kemanusiaan.","pejabat memilih mendengar keluhan warga daripada mengejar pujian.","G"],["NJ156","OJO KETUNGKUL MARANG KADONYAN","N","Jangan diperbudak harta dan kesenangan duniawi.","tokoh menyadari harta tidak menggantikan hubungan keluarga.","G"],["NJ157","URIP MUNG MAMPIR NGOMBE","P/N","Hidup di dunia bersifat sementara; gunakan waktu dengan bijak.","orang tua merenungkan perjalanan hidup bersama cucu.","G"],["NJ158","OJO LALI SANGKAN PARANING DUMADI","N","Ingat asal-usul dan tujuan kehidupan; jangan hidup tanpa arah.","tokoh merenungkan perjalanan hidup dan tanggung jawabnya.","G"],["NJ159","OJO NGENTEKKE WAKTU KANGGO DENDAM","M","Jangan menghabiskan hidup untuk memelihara dendam.","tokoh memilih menyelesaikan perselisihan dan melanjutkan hidup.","G"],["NJ160","OJO NGUKUR WONG SAKA BANDHA","M","Jangan menilai martabat seseorang hanya dari kekayaan.","orang sederhana menunjukkan ketulusan saat orang kaya membutuhkan bantuan.","G"],["NJ161","OJO NGUKUR WONG SAKA PAKAIAN","M","Jangan menilai karakter seseorang dari penampilan luar.","orang berpakaian sederhana ternyata memiliki keahlian dan kebaikan.","G"],["NJ162","OJO LALI WAKTU","M","Waktu yang berlalu tidak dapat dikembalikan.","seseorang menyadari kesempatan yang disia-siakan.","G"],["NJ163","OJO NUNDA KEBAIKAN","M","Lakukan kebaikan ketika kesempatan masih ada.","tokoh segera mengunjungi orang tua yang sedang menunggu.","G"],["NJ164","OJO NGENTEKKE URIP KANGGO PAMER","M","Jangan menjadikan hidup sebagai perlombaan pengakuan sosial.","tokoh berhenti membuat konten pamer dan mulai membantu sekitar.","G"],["NJ165","OJO LALI NGURI-URI KESENIAN JAWA","N","Rawat seni pertunjukan dan keterampilan tradisional agar tetap dikenal generasi berikutnya.","Anak muda belajar memainkan alat musik tradisional bersama seniman sepuh.","G"],["NJ166","OJO NGREMEHKE WONG CILIK","M","Hormati setiap orang tanpa melihat status sosial.","tokoh berkuasa meminta maaf kepada pekerja kecil.","G"],["NJ167","OJO NGANTI KALAH KARO KAREP","M","Kendalikan keinginan agar tidak menguasai keputusan.","tokoh menolak pembelian impulsif.","G"],["NJ168","URIP KUDU TANGGUNG JAWAB","M","Jalani hidup dengan bertanggung jawab atas pilihan, kewajiban, dan dampaknya terhadap orang lain.","Tokoh menepati kewajiban yang sempat diabaikan dan memperbaiki dampak tindakannya.","G"],["NJ169","OJO MUNG NGGOLEK PANGURIPAN, NING GOLEKNA PANGURIPAN SING APIK","M","Jangan sekadar mencari nafkah; bangun hidup yang bermakna dan bertanggung jawab.","pekerja memilih pekerjaan jujur meski hasilnya lebih sederhana.","G"],["NJ170","OJO LALI NGAPRESIASI WONG LIYO","M","Hargai kontribusi orang lain.","pemimpin menyebut nama semua anggota tim.","G"],["NJ171","OJO NGUNGKIT KEBAIKAN DEWE","M","Jangan terus mengungkit bantuan yang pernah diberikan.","tokoh menolong tanpa menagih pujian.","G"],["NJ172","OJO NGGOLEK MENANG DEWE","M","Hubungan baik lebih penting daripada selalu memenangkan perdebatan.","dua saudara mencari kesepakatan.","G"],["NJ173","OJO NGANTI KEKAYAAN NGILANGKE KELUARGA","M","Jangan sampai mengejar harta merusak hubungan keluarga.","tokoh menolak lembur yang tidak perlu demi hadir pada momen keluarga.","G"],["NJ174","OJO LALI NYAWANG DIRI","M","Luangkan waktu mengevaluasi perilaku dan tujuan hidup.","tokoh bercermin setelah menerima teguran.","G"],["NJ175","OJO LALI URIP KUWI ANA WATESÉ","M","Sadari keterbatasan manusia dan gunakan waktu dengan bijaksana.","orang tua mewariskan nasihat kepada cucunya.","G"],["NJ176","AJA LALI BASA LAN BUDAYA","N/M","Gunakan dan wariskan bahasa serta kebiasaan budaya yang baik dalam kehidupan sehari-hari.","Kakek mengajari cucu ungkapan Jawa dan menjelaskan kapan ungkapan itu digunakan.","H"],["NJ177","OJO NGREMEHKE BASA JAWA","M","Jangan malu mempelajari dan menggunakan bahasa Jawa.","anak muda berbicara Jawa dengan bangga kepada kakeknya.","H"],["NJ178","OJO LALI UNGGAH-UNGGUH BASA","N","Gunakan tingkat tutur bahasa Jawa secara tepat sebagai bentuk penghormatan kepada lawan bicara.","Pemuda memilih tutur krama ketika berbicara dengan orang yang lebih tua.","H"],["NJ179","OJO LALI TEMBUNG SING APIK","M","Pilih kata yang membangun dan tidak mempermalukan orang lain.","Tokoh mengganti kalimat kasar dengan ungkapan yang tegas tetapi tetap santun.","H"],["NJ180","OJO NGANTI ILANG TRADISI TULUNG-TINULUNG","N","Pertahankan kebiasaan saling membantu dalam masyarakat.","warga melakukan sambatan.","H"],["NJ181","OJO LALI REMBUG DESA","N","Keputusan masyarakat sebaiknya dibicarakan bersama.","warga duduk bermusyawarah di balai desa.","H"],["NJ182","OJO LALI NGURI-URI TEMBANG JAWA","N","Kenalkan tembang dan sastra lisan kepada generasi muda.","orang tua mengajarkan tembang dolanan.","H"],["NJ183","OJO LALI WAYANG LAN PIWULANGE","N","Kenali nilai moral dalam kisah pewayangan tanpa menyederhanakan tokohnya.","dalang memperlihatkan adegan wayang dan menjelaskan satu pelajaran.","H"],["NJ184","OJO NGREMEHKE GAMELAN","N","Hargai seni musik tradisional sebagai bagian warisan budaya.","anak muda belajar memainkan gamelan.","H"],["NJ185","OJO LALI ADAT SING APIK","N","Pertahankan adat yang membawa kebaikan dan hormati perbedaan praktik daerah.","keluarga menjalankan tradisi dengan penjelasan maknanya.","H"],["NJ186","OJO NGANTI RUSAK ALAM","N/M","Jangan merusak alam yang menopang kehidupan.","warga mencegah pencemaran sungai.","H"],["NJ187","NGREKSA BUMI, NGREKSA URIP","N/M","Menjaga bumi berarti menjaga kehidupan manusia.","warga menanam pohon dan menjaga mata air.","H"],["NJ188","OJO NGOTORI BANYU","M","Jangan mencemari sumber air bersama.","warga membersihkan sungai dari sampah.","H"],["NJ189","OJO NEBANG WIT SEMBARANGAN","M","Jangan merusak pohon tanpa pertimbangan dan pengelolaan.","warga menanam kembali pohon setelah penebangan terencana.","H"],["NJ190","OJO LALI NGURI-URI DESA","N/M","Rawat lingkungan desa dan fasilitas bersama.","pemuda memperbaiki jalan kampung.","H"],["NJ191","OJO NGANTI ILANG RASA HANDARBENI","N","Jangan kehilangan rasa memiliki terhadap lingkungan dan budaya.","warga merawat balai desa yang terbengkalai.","H"],["NJ192","OJO LALI NGHORMATI PANGURIPAN LIYO","N/M","Hormati kehidupan makhluk lain dan jangan bertindak semena-mena.","warga menjaga hewan ternak dan habitat sekitar.","H"],["NJ193","OJO NGREMEHKE PETANI","M","Hargai kerja petani yang menyediakan pangan.","keluarga menyadari perjalanan beras dari sawah ke meja makan.","H"],["NJ194","OJO LALI ASAL PANGAN","M","Jangan menyia-nyiakan makanan dan hargai proses produksinya.","anak mengambil makanan secukupnya.","H"],["NJ195","OJO MUNG GELEM DITULUNGI","M","Jangan hanya mau menerima bantuan; belajarlah ikut membantu ketika orang lain membutuhkan dan kita mampu.","Warga yang dulu sering dibantu kini datang membantu tetangga yang sedang kesusahan.","H"],["NJ196","OJO LALI NGAJENI SESEPUH","N/M","Hormati orang berpengalaman tanpa harus menerima semua pendapat tanpa berpikir kritis.","pemuda mendengarkan nasihat sesepuh lalu berdiskusi santun.","H"],["NJ197","OJO LALI SINAMBUNG GENERASI","N/M","Wariskan pengetahuan dan budaya kepada generasi selanjutnya.","kakek mengajari cucu membuat kerajinan tradisional.","H"],["NJ198","OJO LALI KENANGAN APIK","M","Tinggalkan kenangan baik melalui perilaku dan manfaat nyata.","warga mengenang seseorang yang dahulu suka membantu.","H"],["NJ199","OJO NINGGALKE UTANG LAN MASALAH","M","Selesaikan tanggung jawab agar tidak membebani keluarga yang ditinggalkan.","orang tua merapikan catatan kewajiban keluarga.","H"],["NJ200","NGERTI WATES, NGERTI PRIORITAS","M","Kenali batas kemampuan dan dahulukan hal yang paling penting agar hidup tetap seimbang.","Mbah Wiryo membantu Dimas menyusun prioritas antara pekerjaan, kesehatan, dan keluarga saat senja di pendopo.","H"]];

      const CHANGELOG = [
        { version: "v2.72.0", date: "Rilis Stabil & Beta", summary: "TKS Studio v2.72.0 — Fix Google Flow Omni Flash 'Audio generation failed' (0 Extra Token, 100% Gratis): (1) Akar masalah ditemukan: prompt Master Flow lama terlalu panjang (±2.500–4.000 karakter), menyelipkan ID suara internal Gemini TTS (Voice Puck/Sadachbia) yang tidak dikenal Omni Flash, memakai timestamp desimal rapat 5–6 giliran dalam 10 dtk, kata teknis audio (-18dB / ~150ms), SFX keras (beep/alarm/teriak), serta double-negation audio di [NEGATIVE]. (2) Default baru '🛡️ Omni Flash Aman Audio' (OMNI_SAFE): prompt ringkas bahasa alami (±600–1.200 karakter), bebas ID TTS internal, 1 lapis audio bersih tanpa konflik, sanitasi otomatis SFX pemicu error, dan penyederhanaan emosi ke Bahasa Inggris alami. (3) Tambah mode '🔇 Video Bisu (Paling Aman)' + panduan resmi Settings → Return silent videos agar bisa gabung dengan Gemini TTS Tab Suara tanpa pernah gagal audio & tanpa boros kredit Flow. (4) Mode '📋 Lengkap' tetap tersedia (juga sudah bebas ID TTS internal & sanitasi SFX), lengkap dengan deteksi otomatis risiko gagal audio per scene (0 token)." },
        { version: "v2.71.0", date: "Rilis Stabil & Beta", summary: "TKS Studio v2.71.0 — Teleprompter per Scene, Tombol Proyek Baru (Clear) + Guard Anti-Campur Topik/DNA, & SEO Multi-Platform + TAG YouTube (0 Extra Token): (1) Tambah tombol '📜 Teleprompter Sc X' & '📜 Baca Sc' langsung di setiap kartu adegan untuk cek dialog & emosi per scene dengan cepat. (2) Fix kebocoran karakter DNA lama (kasus muncul 'Ujang'/'Raka' di cerita baru): tambah aturan Kunci Pemeran di prompt DNA, peringatan jelas saat >4 DNA aktif + tombol 'Reset Centang DNA'. (3) Fix cerita sejarah (kasus 'Perang Diponegoro 1825–1830' masuk ke mode Komedi Raka/Mak Ijah): tambah Blueprint Serial baru 'Sejarah / Dokumenter / Data', tombol khusus '🧹 Proyek Baru (Clear)' dengan popup konfirmasi aman, & Guard otomatis deteksi bentrok Topik ↔ Genre/DNA dengan popup 1-klik 'Auto-Sesuaikan & Lepas DNA Lama'. (4) Upgrade Kartu SEO menjadi Multi-Platform (0 Extra Token — tetap 1 panggilan AI!): tab Semua (1–4) / YouTube / TikTok / IG Reels / FB Reels lengkap dengan Blok 1 Judul YouTube (+ #Shorts otomatis untuk 9:16), Blok 2 Deskripsi & Hashtag, Blok 3 TAG Khusus YouTube (koma, ≤500 karakter), & Blok 4 Pinned Comment plus tombol 'Salin Semua Blok'." },
        { version: "v2.70.0", date: "Rilis Stabil & Beta", summary: "TKS Studio v2.70.0 — Mesin Retensi & Packaging Outlier YouTube Lintas Semua Niche (100% Gratis): (1) Berdasarkan audit analitik nyata EP026 vs EP027 & 50+ Shorts outlier: tambah Playbook Outlier otomatis untuk SEMUA genre/niche (Komedi/POV/Keluarga, Aksi Ekstrem/Parkour/Hal Aneh, Sejarah/Data/Bisnis, Misteri/Horor, Dakwah/Hikmah, Whiteboard/Explainer, Drama/Dracin, & UMKM/Affiliate). (2) Auto-hapus kode episode di awal judul viral (EP026:/EP 1:/Part 1:/#NJ014 → dipindah ke deskripsi), tambah Komentar Sematan (Pinned Comment) pemicu debat/tag + tombol Salin, & panduan ritme upload 1–2 Shorts/hari di kartu SEO, ekspor TXT, dan Publish Pack Governance (dengan peringatan judul EPxxx). (3) Prompt Storyboard kini wajib Cold Open 0.0 detik (tanpa jeda sunyi 0–4 dtk / salam lambat), Anti-Echo/Anti-Paraphrase antar scene, & Payoff/Twist 3–5 dtk terakhir sesuai niche. (4) AI Script Doctor naik 6 → 9 poin cek (Cold Open 0.0s, Anti-Duplikat, Payoff Akhir) & Skor Mutu Naskah 0-token otomatis mengurangi poin untuk dialog berulang (-15) & pembuka lambat (-8)." },
        { version: "v2.69.0", date: "Rilis Stabil & Beta", summary: "TKS Studio v2.69.0 — Fix Anti-Nyangkut Riwayat ATM, Arketipe Parkour/Ekstrem/Unik Viral & Sinkron Otomatis Mode Video Tunggal: (1) Fix bug serius saat mengganti sampel video/link baru di 'Bedah & ATM Viral' (kasus Parkour Bambu Gunung Fuji terbaca 'Komedi / Satir Live-Action'): kini mengunggah video/link pertama untuk topik baru otomatis membersihkan riwayat chat & saran sebelumnya (plus tombol Reset kini menjaga pilihan Arah ATM), dan AI memprioritaskan sinyal lampiran saat ini. (2) Hapus fallback buta yang melabeli semua video 9:16 ≤90 dtk sebagai 'Komedi Live-Action', tambah 2 arketipe viral baru: 'Aksi Ekstrem / Parkour / Stunt Viral' & 'Hal Aneh / Momen Unik Viral' lengkap dengan preset tombol cepat. (3) Fix bug Mode 'Berseri' & DNA Drama lama yang ikut terbawa: tombol 'Terapkan Preset + Brief Twist ke Studio' kini otomatis menyetel Mode ke 'Video Tunggal' (bila bukan serial), melepas antrean episode lama, & menampilkan badge mode + alur 5 langkah yang jelas langsung di Papan Cerita." },
        { version: "v2.68.0", date: "Rilis Stabil & Beta", summary: "TKS Studio v2.68.0 — Presisi ATM Viral + VideoScribe Pro V3 (100% Gratis): (1) Fix Besar 'Bedah & ATM Viral': tambah kunci kesesuaian '🎯 Ikuti Gaya & Format Asli' (default) vs '🔀 Boleh Ganti Niche/Model' agar video sampel komedi/satir/live-action tetap direkomendasikan sebagai Viral/Drama/Dialog/Sinematik (tidak melenceng ke Keuangan/Explainer!), kirim daftar lengkap directorId + nama genre ke AI Vision, auto-correction anti-melenceng, reset DNA scope yang nyangkut (mis. EDUKASI_SEKOLAH), & bersihkan nama file hash panjang di chat. (2) Upgrade Besar 'VideoScribe Pro V3' hasil audit frame-by-frame MP4: resolusi deteksi garis naik dari 152px → 512px (11× lebih tajam!), auto hapus latar putih/krem FLUX (alpha blend mulus tanpa kotak abu-abu), kunci 1 tema papan default (tidak loncat ke papan hitam gelap di Scene 3!), eliminasi flash frame kosong & debu emas mengganggu di papan putih, prompt FLUX terisolasi vektor 2D murni #FFFFFF (tanpa efek 3D/ruangan/gradien), serta siluet tangan & spidol Bezier yang jauh lebih halus dan realistis." },
        { version: "v2.67.0", date: "Rilis Stabil & Beta", summary: "TKS Studio v2.67.0 — AI Chat Multimodal (Link, Gambar, Video & Dokumen) + Mode Bedah & ATM Viral (100% Gratis): (1) Papan Cerita & Diskusi Ide AI kini mendukung Lampiran Multi-Sumber langsung di browser (tanpa server berbayar): Link YouTube (oEmbed + thumbnail), artikel web (via r.jina.ai bebas CORS), link Facebook/TikTok/IG (deteksi jujur batas CORS + panduan tempel caption/screenshot), Gambar (upload/drag-drop/paste Ctrl+V otomatis dikompres), Video Sampel (.mp4/.webm/.mov → deteksi otomatis rasio, durasi, & 6 keyframe thumbnail langsung di browser!), serta Dokumen/Transkrip (.txt/.md/.srt/.vtt/.csv/.json) dan info Audio (.mp3/.wav/.m4a). (2) Upgrade Router AI Multimodal: Gemini Free otomatis membaca gambar/keyframe video lewat Vision (inlineData) dengan fallback OpenRouter multimodal & analisis lokal 0-token saat offline. (3) Mode baru '🔥 Bedah & ATM Viral (Remake + Upgrade)': membedah DNA Viral video/gambar/link sampel (Hook 0–3 dtk, ritme/visual, alasan viral, celah perbaikan), menciptakan 3 Twist Ide Baru yang segar & tidak plagiat, lalu 1-klik menerapkan preset + rasio/durasi + brief twist ke Studio Utama!" },
        { version: "v2.66.0", date: "Rilis Stabil & Beta", summary: "TKS Studio v2.66.0 — VideoScribe Pro V2 (Contour Ink→Warna + Virtual Camera), Dokumenter Dinamis >10 Menit + Grafik Data, & Papan Cerita Diskusi Ide AI: (1) Upgrade besar renderer internal Whiteboard / Video Scribe: deteksi tepi (Sobel edge) & sketsa tinta asli yang di-cache via WeakMap sehingga tangan benar-benar menelusuri garis objek (melewati ruang kosong!) → isi warna halus (Ink→Warna V2) → Zoom-Out reveal halus (tidak lagi membeku!), ditambah Virtual Camera pan & zoom, kemiringan pergelangan tangan dinamis, bayangan angkat, dan jari lebih realistis. (2) Mode gerak baru 'Dokumenter Dinamis (Pan+Zoom+Napas)' + toggle manual '📊 Grafik Data Otomatis' (default OFF agar Video Bersih tetap terjaga) yang memvisualisasikan tahun/angka/persentase secara hidup di video sejarah/analisa data + peringatan memori aman untuk render MP4 >10 menit. (3) Modul baru '🧭 Papan Cerita & Diskusi Ide AI' tepat di atas Studio Visual & Video: pemula cukup tulis ide atau ngobrol multi-turn (AI gratis via router Gemini/OpenRouter/Groq + fallback lokal 0-token offline!), lalu AI merekomendasikan seluruh rangkaian produksi (Rumah Produksi, Format, Niche, Gaya Visual, Sutradara, Rasio, Durasi, Gerak Kamera & Roadmap 5 Tahap) dengan 1-klik '🚀 Terapkan Rekomendasi Preset' — semua preset & opsi manual tetap terbuka penuh!" },
        { version: "v2.65.0", date: "Rilis Stabil & Beta", summary: "TKS Studio v2.65.0 — Upgrade Mesin Dialog Komedi Viral, Google Flow TIMED DIALOGUE Bersih, Default Tanpa Subtitle/Overlay/Kinetic, & Template Serial Populer (P0+P1+P2): (1) Default Video Bersih: Subtitle MP4, Overlay Text & Kinetic Typography kini default OFF (tetap bisa dinyalakan manual kapan saja per global atau per scene), serta otomatis menghapus kontradiksi 'text overlay' di [NEGATIVE] saat dinyalakan manual. (2) Mesin Cerita Mikro Komedi + Few-Shot Emas: wajib 4–6 giliran tektokan cepat (10s) / 6–9 giliran (15–20s) dengan pola Hook → Setup → Eskalasi → Twist → Punchline + Pesan Inti → Reaction Hold, bebas negative priming suara, & batas kata cerdas (1.9–3.3 kata/dtk untuk komedi). (3) Kunci Dialog Verbatim (Pass-Through): naskah yang sudah disetujui di Studio Serial & QC TIDAK lagi ditulis ulang oleh AI Video Studio — tetap utuh kata demi kata lengkap dengan timestamp! (4) Google Flow Master Prompt Baru: blok 'TIMED DIALOGUE — KEEP EXACTLY AS WRITTEN' terpadu dengan timestamp presisi & gestur mikro, aturan modesty sadar-cast (aturan perempuan syar'i tidak ikut masuk ke adegan khusus pria), & negative anti-ngaco (no random dialogue, no artificial laughter, no misspelled subtitles). (5) Upgrade Studio Serial & QC: Wizard '+ Proyek Baru' berisi 4 Template Viral siap pakai (Cucu & Nenek, Suami & Istri, Warung Salah Pesan, Tetangga Kepo) + Custom Multi-Scene (10/15/20/30/60 dtk & 1–12 scene), tombol '🔥 Poles Dialog (Punch-Up Pass)', & Skor Mutu Naskah Otomatis 0–100 (0 token)." },
        { version: "v2.64.0", date: "Rilis Stabil & Beta", summary: "TKS Studio v2.64.0 — Upgrade Studio Serial, Approval QC & Bridge Video Studio: (1) Tombol AI langsung di Kerja Episode: '✨ Buat dengan AI (Tahap Ini)' dan '⚡ Buat Paket Lengkap AI (1–4)' memakai router Gemini/OpenRouter/Groq Anda (selalu tersimpan sebagai DRAFT/AWAITING APPROVAL — tidak pernah self-approve), plus '📋 Template Starter (0 Token)' untuk uji cepat/offline. (2) Anti-Approve Kosong: blokir Ajukan/Setujui/Kunci pada tahap yang isinya masih kosong, deteksi tahap lama yang terlanjur APPROVED kosong, & perbaiki status episode Master List menjadi 'IN PROGRESS' dengan dot progres 0/5..5/5 sampai tahap 1–4 lengkap. (3) Ganti alur buntu 'Kirim ke Narasi' menjadi Panel 'Lanjut Produksi Video Studio' (Video Tunggal / Video Berseri / Auto-Dracin) yang otomatis menyinkronkan Preset Rumah Produksi (Drama/Berdialog, 9:16, 10 dtk), menyalin Character Bible (Hasan & Fikri) ke Studio Kunci DNA Konsistensi, mengisi brief yang sudah disetujui, & opsi langsung klik Generate Storyboard. (4) Tab 'Panduan' diperbarui menjadi Manual Lengkap 10 Langkah sesuai urutan logika AI & FAQ Troubleshooting." },
        { version: "v2.63.1", date: "Hotfix Stabil & Beta", summary: "TKS Studio v2.63.1 — Fix OpenRouter & Groq Hilang Setelah Loading / Refresh: (1) Auto-Save real-time di semua kolom OpenRouter, Groq/Custom AI, Base URL, model, sakelar & 5 Slot Provider Cepat + otomatis simpan saat menutup modal (✕ / klik luar), plus tombol '💾 Simpan Sekarang' & badge jumlah key di tab 'Cadangan & Router'. (2) Fix bug all-or-nothing di restoreCredentialsFromIdb(): sebelumnya jika Gemini & Cloudflare sudah ada, OpenRouter & Groq di IndexedDB tidak pernah dipulihkan — kini Auto-Heal bekerja per bagian (Gemini, CF, OpenRouter, Groq Base URL & tiap slot 1–5). (3) Tambah normalizeTextFallback() & mergeTextFallback() dengan anti-regression guard di persistCredentialVaultNow(): tidak pernah menimpa key/Base URL yang sudah ada dengan string kosong '' saat restore atau auto-save latar. (4) Badge status lebih jujur & jelas (mis. '⚠ 3 slot — isi Base URL' atau '⚠ Key ada — centang Aktifkan' dibanding sekadar 'OFF')." },
        { version: "v2.63.0", date: "Rilis Stabil & Beta", summary: "TKS Studio v2.63.0 — Studio Serial, Master List Lock (ORPS 100 Ep), Character/World Bible, Approval 6-Status & QC Otomatis (100% Gratis, Zero Backend): (1) Modul baru terpisah 'engine-governance.js' + 'orps-seed.js' di IndexedDB lokal khusus (bebas limit 5 MB localStorage, 0 cold start). (2) Master List Verbatim ORPS001–ORPS100 (V1.1) dimuat lengkap persis dokumen pengguna dengan status awal AWAITING APPROVAL & tombol 1-klik 'Setujui & Kunci' (wajib ketik 'BUKA KUNCI' untuk edit), plus Importer/Validator CSV/TSV/JSON (cek kode hilang/duplikat/kosong). (3) Character Bible V1.0 terkunci (ORPS-CH01 Hasan koko olive & ORPS-CH02 Fikri koko navy) + editor World Bible + daftar larangan. (4) Approval Workflow 6-status (DRAFT / AWAITING APPROVAL / APPROVED / LOCKED / REVISION REQUIRED / COMPLETED) & Gatekeeper 5 tahap (tidak bisa lompat tahap sebelum disetujui pengguna). (5) Version Control immutable per tahap + visual Diff + Pulihkan ke versi baru, Continuity Check otomatis 0-token, Estimator Lip-Sync 10 detik, Badge Verifikasi Dalil, Checklist QC 10-poin, Laporan Produksi 11-bagian (.md/.json), Library Aset/Prompt & Audit Log — ikut tercadangkan di Backup Google Drive (tanpa API Key polos)." },
        { version: "v2.62.0", date: "Rilis Stabil & Beta", summary: "TKS Studio v2.62.0 — Sinkron Cloud 1-Klik, Auto-Heal Total & UI API Key 4 Tab (100% Gratis, Tanpa Server): (1) FIX KRITIS Auto-Heal: perbaikan bug di restoreActiveWorkspaceFromDb() yang sebelumnya melewatkan pemulihan Brankas IndexedDB, kunci persist browser & cek channel sebelah saat workspace kosong, plus fix countFallbackProviderKeys() untuk 5 Slot Provider Cepat (Groq/Cerebras/SambaNova). (2) Mirror IndexedDB 'studio_snapshot_backup' baru otomatis mencadangkan proyek, draf, riwayat aktivitas, DNA, profil brand, & antrean serial sehingga pekerjaan & riwayat ikut pulih otomatis! (3) Modal API Key dirombak jadi 4 tab bersih (Gemini 10 Key, Cloudflare 10 Akun, Cadangan & Router, Brankas & Cloud) + tabel estimasi kuota harian gratis + tombol cepat terpisah di header (Gemini, CF, Proyek Saya). (4) Sync Cloud 1-Klik: saat login Google, aplikasi otomatis mengecek keberadaan Brankas Terenkripsi & Backup Penuh di Drive lalu menampilkan banner pemulihan 1-klik + sakelar Auto-Sync Brankas (kata sandi hanya di memori sesi tab). (5) Popup 'Fitur Baru & Peningkatan Studio Kini Aktif' dengan opsi 'Jangan Tampilkan Lagi' per versi." },
        { version: "v2.61.0", date: "Rilis Stabil & Beta", summary: "TKS Studio v2.61.0 — Brankas Kredensial Anti-Hilang 3 Lapis (Gratis, AES-256-GCM, Tanpa Server): (1) Lapis 1 Otomatis: seluruh API Key (Gemini, Cloudflare Worker, OpenRouter, Groq/Cerebras/SambaNova), OAuth Client ID & preferensi studio kini otomatis di-mirror ke IndexedDB + meminta navigator.storage.persist() agar tahan pembersihan browser; jika localStorage mendadak kosong saat boot, aplikasi otomatis memulihkan (Auto-Heal) dari IndexedDB atau menawarkan 1-klik pulihkan dari channel sebelah (Beta ↔ Stabil). (2) Lapis 2 Offline: Ekspor/Impor File Brankas Terenkripsi AES-256-GCM (PBKDF2 120.000 iterasi, Web Crypto bawaan browser) — aman disimpan di PC/flashdisk/email pribadi. (3) Lapis 3 Cloud Pribadi: Simpan & Pulihkan Brankas Terenkripsi ('tks-vault-encrypted.json') langsung di Google Drive pribadi Anda (scope aman drive.file, tidak pernah menyimpan key polos!). (4) Backup Penuh Google Drive kini ikut menyimpan & memulihkan whiteboardStudio, modestyMode/Lock, directorProfile, hollywoodMode, videoRenderOpts, imageEngine, cfFluxModel, model, autoRotate, scriptDoctorAuto & gdriveClientId." },
        { version: "v2.60.1", date: "Hotfix Stabil & Beta", summary: "TKS Studio v2.60.1 — Perbaikan Besar Whiteboard / Speedpaint & Guard FLUX Sadar-Gaya: (1) Fix bug gambar Whiteboard/Pensil yang sempat ter-render sebagai foto manusia realistis akibat kata 'photography' & 'no ink marks' di Guard FLUX (Hero Syar'i/Netral) — kini Guard FLUX otomatis sadar-gaya (Whiteboard, Papan Kapur, Pensil, Kartun, Anime, Clay, Wayang, Data, Peta) sehingga tetap syar'i namun murni ilustrasi/sketsa! (2) Perhalus animasi tangan menggambar dari potongan kotak 5 baris kaku menjadi goresan kuas/zigzag diagonal 14 jalur organik + debu kapur/grafit/tinta di ujung alat & transisi sketsa→warna mulus + gambar tangan jauh lebih natural. (3) Sakelar 'Variasi Tema Otomatis antar-Scene ON' kini benar-benar mengganti warna papan/kertas & alat tulis antar-scene di Live Preview & Export MP4. (4) Memilih niche Whiteboard/Scribe/Papan Kapur kini langsung memunculkan panel Whiteboard Studio otomatis." },
        { version: "v2.60.0", date: "Rilis Stabil & Beta", summary: "TKS Studio v2.60.0 — Ekspansi Katalog Besar (12 Rumah Produksi • 60 Niche • 24 Gaya Visual • 16 Sutradara • 8 Format) + Whiteboard / Scribe Animation Gratis Langsung di Browser: (1) Tambah 4 Rumah Produksi baru: ✍️ Whiteboard & Explainer (gaya VideoScribe/Doodly/RSA Animate), 🗺️ Sejarah/Peta & Data, 🕵️ Misteri & Kisah Malam, dan 💼 Bisnis/Finansial & AI — lengkap dengan strip angka katalog & filter kategori ramah pemula. (2) Tambah 8 Niche baru (total 60) termasuk Whiteboard Animation, Scribe / Draw My Life, Papan Kapur (Chalkboard), Explainer Konsep, Data Storytelling, Peta Sejarah, Keuangan Pribadi & Luar Angkasa. (3) Tambah 8 Gaya Visual baru (total 24) dengan filter kelompok + 4 Profil Sutradara baru (total 16) + 3 Format Video baru (total 8). (4) BONUS 100% GRATIS: Modul Whiteboard Studio + Efek Animasi Tangan/Pensil/Spidol/Kapur Menggambar (Draw-On Speedpaint) langsung di Live Preview & Export MP4 browser!" },
        { version: "v2.59.0", date: "Rilis Stabil & Beta", summary: "TKS Studio v2.59.0 — Kontrol Penuh Batch (Pause, Lanjut, Stop & Abort) + Perbaikan Bug dari Uji Live FLUX.2: (1) Tambah 4 kontrol penuh di Batch Auto-Generator: ⏸ Pause (jeda aman setelah item aktif selesai), ▶ Lanjut (teruskan tepat dari posisi terakhir), ⏹ Stop (hentikan rapi setelah item aktif tersimpan), dan 🛑 Abort (batal paksa seketika via AbortController — langsung memutus request jaringan tanpa menunggu timeout). (2) Fix tombol Stop yang sebelumnya hilang saat UI me-render ulang di tengah batch. (3) Fix false-fallback FLUX.2 → FLUX.1 saat 1 akun terkena error kuota 4006 (kini langsung loncat ke Akun #2–#10 tetap dengan FLUX.2 Klein 4B!). (4) Fix bug helper el() agar dropdown Model CF selalu menampilkan model aktif yang benar + hilangkan teks 'null' di bawah tombol Subtitle Ganda." },
        { version: "v2.58.1", date: "Hotfix Stabil & Beta", summary: "TKS Studio v2.58.1 — Hotfix FLUX HTTP 400 ('Additional or unevaluated properties /width, /height, /seed'): (1) Perbaiki payload FLUX.1 Schnell agar hanya mengirim { prompt, steps } sesuai skema resmi Cloudflare (maks 2000 karakter) — Worker v3/v2.1 yang sudah Anda deploy langsung normal kembali tanpa perlu deploy ulang. (2) Tambah auto-retry strip field yang ditolak bila Cloudflare pernah membalas HTTP 400 schema mismatch. (3) Upgrade template Worker v3.1 (opsional): flux-1-schnell ketat { prompt, steps }; flux-2-klein-4b/9b tanpa field steps (fixed 4 steps); flux-2-dev mendukung steps + width/height/seed." },
        { version: "v2.58.0", date: "Rilis Stabil & Beta", summary: "TKS Studio v2.58.0 — Anti-Duplikat Google Drive, Panduan Muat vs Pulihkan & Upgrade Kualitas FLUX.2 (100% Gratis): (1) Fix penyebab file kembar di Google Drive (19:27, 19:27, 19:28) dengan kunci antrean per nama file (mutex) + cache ID sementara agar auto-save/auto-backup paralel selalu memperbarui (PATCH) file yang sama. (2) UI Google Drive diperjelas: panduan 2 baris (melanjutkan produksi = Proyek Studio, ganti perangkat = Backup Penuh), backup lama & duplikat dilipat otomatis + tombol hapus 🗑, lencana 'Duplikat', dan tombol 1-klik '🧹 Bersihkan Duplikat' (aman ke Sampah Drive, sisakan versi terbaru). (3) Optimizer prompt FLUX.1/2 membersihkan buzzword kosong (8k, masterpiece, ultra hd, dll.) + pencegahan teks kecil acak pada permukaan polos. (4) Pilihan model Cloudflare FLUX (FLUX.1 Schnell, FLUX.2 Klein 4B/9B, FLUX.2 Dev) + template Worker v3 (opsional, kompatibel mundur & auto-fallback aman bila Worker masih v2.1)." },
        { version: "v2.55.1", date: "Hotfix Stabil & Beta", summary: "TKS Studio v2.55.1 — Smart Cooldown Kuota Harian Cloudflare (4006) & Deteksi Worker v1 vs v2: (1) Akun Cloudflare yang mencapai batas 10.000 neurons/hari (error 4006) otomatis ditandai '⏳ Kuota Habis (Skip)' selama 6 jam sehingga Batch Shot S1–S4 langsung loncat ke Akun #2–#10 tanpa buang waktu. (2) Pesan tes otomatis mendeteksi apakah Worker masih v1 (belum mendukung Relay Multi-Akun) atau sudah v2, sehingga user tahu persis kapan rotasi 10 akun aktif penuh." },
        { version: "v2.55.0", date: "Rilis Stabil & Beta", summary: "TKS Studio v2.55.0 — Auto-Render Semua Shot S1–S4 (1 Klik) & Rotasi 10 Akun Cloudflare via 1 Worker: (1) Fix Batch Auto-Generator yang sebelumnya hanya merender 1 gambar utama scene (bukan Shot S1–S4). Kini tersedia filter baru 'Shot S1–S4 Saja', sakelar '🎞 Sekaligus render semua Shot S1–S4 per scene' (default ON), tombol 1-klik per scene '🖼 Render S1–S4 (x belum)', dan salin otomatis Shot 1 ke gambar utama scene bila masih kosong (hemat 10 kuota render!). (2) Upgrade template Cloudflare Worker v2 + Relay Mode: cukup deploy ulang 1 Worker Anda sekali, lalu Akun #2–#10 cukup masukkan Account ID + API Token (tanpa bikin 10 Worker!) untuk rotasi bergantian bebas CORS di Web (tetap aman dengan validasi 32-hex anti-SSRF & kompatibel penuh dengan Worker lama)." },
        { version: "v2.54.1", date: "Hotfix Stabil & Beta", summary: "TKS Studio v2.54.1 — Audit CSP Multi-Provider & Fix Prioritas Worker FLUX.1 di Web: (1) Konfirmasi audit CSP connect-src ('self' https: http://localhost:* http://127.0.0.1:*) TIDAK memblokir Cloudflare Worker (*.workers.dev), Groq/Proxy, OpenRouter, Cerebras, SambaNova, Gemini, EQuran, HadeethEnc, Wikimedia, maupun Google Drive. (2) Fix kebingungan tes form Cloudflare: 'Tes Koneksi' pada URL form yang belum disimpan kini tidak lagi menulis 'Akun #1 aktif' melainkan mengingatkan klik '+ Verifikasi & Simpan Akun'. (3) Prioritas otomatis Web: generate gambar FLUX.1 kini selalu mendahulukan akun Worker/Proxy URL (✓ Siap Web) sebelum Direct REST API (📱 APK Only yang diblokir CORS oleh server Cloudflare). (4) Badge jelas ✓ Siap Web vs 📱 APK Only + pembersih trailing slash URL Worker." },
        { version: "v2.54.0", date: "Rilis Stabil & Beta", summary: "TKS Studio v2.54.0 — Always-Connected Feel Google Drive, Antrean Auto-Backup & Vault Series Bible 30+ Episode (Hemat API Key): (1) Perpanjangan token Google otomatis tanpa pop-up (silent refresh prompt:'none') setiap ±55 menit, saat aplikasi dibuka, dan saat kembali ke tab — plus status jujur jika browser mewajibkan 1-klik sambung ulang (aturan keamanan OAuth2 browser tanpa server). (2) Antrean Auto-Sync Persisten (Pending Drive Sync Queue): bila generate dilakukan saat token habis/offline, proyek, Series Bible & Backup Penuh otomatis masuk antrean dan langsung terunggah ke Google Drive begitu sesi tersambung kembali (tidak ada lagi karya hilang). (3) Auto-Backup Penuh Debounced (4 dtk) setiap kali selesai generate storyboard, Series Bible, atau edit booking episode. (4) Series Bible Vault Permanen (IndexedDB 'series_bibles' + file Drive 'series_*.json' + backup penuh): paket 30 episode tidak akan pernah hilang lagi meski Anda membuka proyek tunggal atau menekan 'Tutup Serial', lengkap dengan pemulihan 1-klik (0 token) di Dashboard Produksi & daftar Drive." },
        { version: "v2.53.0", date: "Rilis Stabil & Beta", summary: "TKS Studio v2.53.0 — Pemulihan Lintas Channel, Status Drive Dashboard & Sinkron Rumah Produksi: (1) Badge status penyimpanan di tiap kartu Dashboard Produksi (☁ Di Drive / 💾 Lokal / ○ Belum di Drive). (2) Tombol 'Buka di Studio' kini melakukan pemulihan 5 tahap: IndexedDB Lokal → Draf Pustaka → Pemulihan Read-Only dari Channel Sebelah (tks_studio_beta_db ↔ tks_studio_stable_db) → Google Drive → Studio Bersih Tersinkron Otomatis ke Rumah Produksi & Mode Siaran yang tepat (fix kebocoran Jawa NJ/TKS & DNA lama ke Stand-Up Comedy). (3) Peringatan jelas saat Auto-Save Google Drive dilewati karena sesi OAuth habis/belum login (tidak lagi gagal diam-diam). (4) Banner pengingat bila Backup Penuh di Drive masih versi lama (mis. v2.21.0 vs v2.53.0) lengkap dengan tombol 1-klik '☁ Perbarui Backup'." },
        { version: "v2.52.2", date: "Hotfix Stabil & Beta", summary: "TKS Studio v2.52.2 — Hotfix Google Drive CSP & Buka Proyek Dashboard: (1) Izinkan https://accounts.google.com pada script-src & frame-src di Content-Security-Policy agar login Google OAuth & daftar backup Google Drive langsung termuat normal (data di Drive aman). (2) Tambah timeout 12 dtk & pesan jelas di loadGisScript() agar status tidak menggantung. (3) Perbaiki tombol 'Buka di Studio' di Dashboard Produksi agar langsung memuat storyboard/draf yang cocok (dan membersihkan proyek/Series Bible lama agar klik 'Antrian KTP' tidak lagi menampilkan 'Kebun Pitutur' atau 'Serial Komedi POV')." },
        { version: "v2.52.1", date: "Rilis Stabil & Beta", summary: "TKS Studio v2.52.1 — Poles Console 0-Error, Anti-Overlap Diagnostic & Promosi Stabil: (1) Tambah favicon SVG inline agar tidak lagi muncul 404 /favicon.ico di Console. (2) Posisi tombol melayang SYSTEM LOG & DIAGNOSTIC kini tetap di atas dock navigasi bawah hingga lebar 1240px agar tidak menutupi tombol Pustaka / Menu Cepat. (3) Isolasi IndexedDB otomatis per channel (tks_studio_stable_db di /web/ & tks_studio_beta_db di /beta/). (4) Promosi penuh hasil hardening v2.52.x (modular, CSP ketat, mediabunny@1.66.8, safeSetStorage, aksesibilitas dasar) ke jalur Stabil /web/ (backup v2.21.0 tersimpan di backups/web-v2.21.0/)." },
        { version: "v2.52.0", date: "Beta Terbaru", summary: "TKS Studio Beta v2.52.0 — Hardening Keamanan BYOK, Modularisasi & Aksesibilitas (Master Prompt V2.0): (1) Modularisasi aman tanpa ubah tampilan/alur: CSS dipisah ke ./css/app.css, wrapper storage aman di ./js/storage-safe.js, katalog statis di ./js/constants.js, dan logika inti di ./js/app.js. (2) Keamanan: Meta Content-Security-Policy ketat (script-src tanpa unsafe-inline), pin versi mediabunny@1.66.8, hapus ID proyek Google Cloud dari tombol klien, dan validasi URL Worker/Proxy Custom wajib https:// (kecuali localhost/127.0.0.1). (3) Reliabilitas: semua tulis localStorage lewat safeSetStorage() (tahan kuota penuh/mode privat) + logging peringatan di blok error penting & Service Worker. (4) Aksesibilitas & PWA: :focus-visible, prefers-reduced-motion, default type='button' otomatis di el(), alt pada gambar pratinjau edukasi, role=dialog/aria-modal pada modal, aria-live pada toast, meta description, dan selaraskan theme-color #9E7427. (5) Bersihkan 4 fungsi tak terpakai." },
        { version: "v2.51.1", date: "Beta Terbaru", summary: "TKS Studio Beta v2.51.1 — Stand-Up Comedy Solo Komika & Sinkron Mode Siaran: (1) Fix bug preset Panggung & Siaran saat memilih Stand-Up Comedy yang sebelumnya masih nyangkut 'Host + Narasumber' (2 orang), gaya 'Warm Acoustic Podcast', dan teks Videotron/Lower-Third 'Kajian Akbar / Ustadz'. (2) Stand-Up Comedy, Ceramah Islami & Keynote/MC kini ditandai mode soloOnly (1 pembicara di panggung), menyembunyikan 'Host + Narasumber' pada mode monolog + menampilkan catatan jelas bahwa Stand-Up adalah monolog 1 komika. (3) Label talent adaptif sesuai mode (mis. Komika Pria / Komika Wanita / Komika Muda di Stand-Up), tambah gaya PH baru 'Spotlight Stand-Up', serta prompt AI Stand-Up kini mengunci 1 komika tunggal berbusana panggung kasual rapi (bukan 2 orang / bukan format ustadz). (4) Detektor Bentrok otomatis menangkap kombinasi Stand-Up + Host Duo, Stand-Up + Format Berdialog, atau Stand-Up + Warm Acoustic Podcast lengkap dengan tombol perbaikan 1-klik." },
        { version: "v2.51.0", date: "Beta Sebelumnya", summary: "TKS Studio Beta v2.51.0 — Urutan Studio Rapi Selaras Alur AI, Panel Edukasi/UMKM Bisa Dilipat, Status Preset vs Custom Lengkap & Reset 1-Klik: (1) Susun ulang menu Visual & Video mengikuti alur kerja user & AI (semua pilihan tetap selalu terbuka, tanpa laci tertutup): Mode → Preset Rumah Produksi → Status Preset vs Custom (+ Detektor Bentrok & Reset 1-Klik) → Modul Khusus → Format → 52 Niche → 16 Gaya Visual/Animasi → Sutradara Hollywood → Kontrol & Target Durasi → Rasio & Engine → DNA → Judul/Topik & Generate. (2) Pindahkan Edukasi & Sekolah dan UMKM & Affiliate ke slot modul khusus dengan tombol lipat ▲/▼ yang seragam seperti panel Jawa/Viral/Nature/Siaran/Dalil. (3) Perluas deteksi Preset vs Custom ke seluruh 8 setelan utama (Format, Genre, Gaya Visual, Sutradara, Durasi/Scene, Rasio, Engine, Tipe Serial) + tombol 1-klik '↺ Reset ke Default Preset'. (4) Hapus duplikat tombol 'Buat 3 Angle Ide' & duplikat banner 'Panduan Cepat 4 Langkah', serta perbarui teks Panduan Cepat Pemula agar sesuai fitur terbaru (Preset, Export MP4 langsung, SFX/Ambience, Booking Serial & Google Drive)." },
        { version: "v2.50.1", date: "Beta Sebelumnya", summary: "TKS Studio Beta v2.50.1 — Semua Niche, Gaya Visual & Paket Kembali Tampil Penuh (Tidak Disembunyikan): Memperbaiki v2.50.0 yang sempat melipat Niche/Genre, Gaya Visual/Animasi, Format Video, Sutradara, Durasi, Rasio & Engine ke dalam laci tertutup. Kini alur kembali familiar & terbuka penuh: Preset Rumah Produksi di atas otomatis memilihkan saran awal + Ringkasan Preset vs Custom & Detektor Bentrok 1-Klik, sedangkan seluruh 52 Niche, 16 Gaya Visual/Animasi, Format Video, Sutradara, panel khusus (Jawa/Viral/Nature/Siaran/Dalil), Durasi, Rasio, Engine & DNA tetap langsung terlihat dan bebas diubah. Seluruh perbaikan bug (reset Orasi/Tipe Serial, pesan DNA lebih jelas, & Riset Gap Viral) tetap aktif." },
        { version: "v2.50.0", date: "Beta Sebelumnya", summary: "TKS Studio Beta v2.50.0 — Layout Preset-Pertama (Custom di Bawah), Detektor Bentrok Otomatis & Riset Gap Viral: (1) Susun ulang layar Visual & Video menjadi 2 zona jelas: ATAS = Preset & Produksi Cepat (Rumah Produksi, Mode, Ringkasan Preset vs Custom, Panel Kontekstual Preset, Judul/Premis, DNA & Tombol Generate); BAWAH = Pengaturan Custom / Lanjutan yang bisa dilipat (Format Video, 52 Genre, Sutradara, Dalil Card, Kontrol Durasi, Target Durasi, 16 Gaya Visual, Rasio & Engine Gambar) dengan penghitung berapa setting yang di-override. (2) Fix bug serius lintas Rumah Produksi dari hasil analisa 7 screenshot: switchProductionHouse() kini otomatis mereset Format 'Orasi / Ceramah Langsung' (LIVE_STAGE_SPEECH) dan 'Tipe Serial' manual agar tidak nyangkut saat pindah dari Ceramah ke Dakwah/Jawa/Drama/Edukasi/UMKM. (3) Tambah Detektor Bentrok Otomatis di Ringkasan Preset dengan tombol 1-klik 'Sesuaikan ke Serial' / 'Ganti ke Berdialog' / 'Reset Tipe Otomatis' + perjelas pesan DNA saat serial aktif sudah punya daftar tokoh sendiri. (4) Tambah fitur baru '📊 Riset Gap & Rencana Aksi' di Viral Short (10–30 dtk): input topik/tren, target penonton, tujuan (Komentar/Share/Follow/Jualan), & catatan kompetitor → hasilkan Skor Kesiapan Viral, 3 Gap Analysis + Solusi, Rencana Aksi per Detik, dan tombol 1-klik 'Terapkan ke Produksi'." },
        { version: "v2.49.0", date: "Beta Sebelumnya", summary: "TKS Studio Beta v2.49.0 — Serial Multi-Tema & Sistem Booking Episode (Ceramah, Podcast, Stand-Up, Edukasi, UMKM, Dakwah, Jawa, Nature & Drama): (1) 9 Blueprint Serial adaptif otomatis (CERAMAH, PODCAST, STANDUP, EDUKASI, UMKM, DAKWAH, JAWA, NATURE, DRAMA) + dropdown override 'Tipe Serial'. Ceramah & Kajian berseri kini mengunci profil Penceramah orang pertama & poin bahasan/dalil/aksi nyata (bukan cliffhanger sinetron atau aturan penghuni rumah!). Podcast/Talkshow mengunci Host + topik diskusi, pertanyaan inti & quote/teaser. Edukasi menyusun kurikulum bertahap; UMKM menyusun kalender kampanye; Nature/Ambient menyusun koleksi suasana Zero-VO tanpa karakter manusia. (2) Sistem Booking Episode lengkap di Series Bible: status 4 tahap (○ Rencana / 📅 Di-booking / ⏳ Produksi / ✓ Tayang), jadwal tanggal tayang target (Auto-Booking Harian/2-Hari/3-Hari/Mingguan saat generate), tag tema per episode, catatan produksi/dalil/pertanyaan, ringkasan jumlah booking, filter cepat (Semua/Booking/Belum/Tersimpan/Tayang), tombol '+ Tambah Episode' manual, dan hapus episode aman dengan konfirmasi. (3) Label antarmuka, tombol Saran AI, dan konteks generate Storyboard kini otomatis menyesuaikan blueprint serial aktif." },
        { version: "v2.48.0", date: "Beta Sebelumnya", summary: "TKS Studio Beta v2.48.0 — Paket Audio Pro (SFX Synthesizer + Ambience Lokasi + Auto-Cue Dialog): (1) 14 SFX bawaan Web Audio API 100% gratis & bebas copyright (Ba-Dum-Tss, Slide Whistle Naik/Turun, Boing, Dun-Dun-Dun, Sad Trombone, Krik-Krik, Whoosh, Ding!, Record Scratch, Bubble Pop, Bonk, Shock Chord, Tepuk Tangan Halus) yang berbunyi identik di Live Preview Player maupun Export MP4 (OfflineAudioContext) & WebM. (2) 7 Ambience / Suara Lokasi prosedural seamless loop (Ruang Tamu/Kipas, Pagi Kampung/Burung, Hujan Rintik, Malam Jangkrik, Warung/Pasar Halus, Dapur Memasak, Kelas/Studio Tenang) lengkap dengan slider volume & Auto-Ducking saat dialog berjalan. (3) Kontrol '+ SFX' & tombol dengar cepat '▶' di setiap baris Dialog Turn-Taking serta level Scene, tombol 1-klik '✨ Auto-Pasang SFX' (menganalisis emosi, teks punchline, & sfxCue), sinkronisasi timing akurat dari stitcher dialog multi-suara, limiter anti-distorsi, serta tersimpan otomatis di workspace & backup Google Drive." },
        { version: "v2.47.0", date: "Beta Sebelumnya", summary: "TKS Studio Beta v2.47.0 — Kunci Hapus Admin, Edit Judul Episode, Filter Cast Poster & Anti-Duplikat Dialog: (1) Pengaman hapus kredensial ala menu Admin: tambah toggle '🔒 Kunci Hapus Kredensial' (default ON) di modal API Key, modal konfirmasi kustom dengan fokus aman di Batal, verifikasi ketik kata 'HAPUS' untuk aksi massal (Hapus Semua Key, Hapus Tema DNA, Kosongkan Antrean), Undo Toast 10 detik ('↩ Urungkan'), dan Sampah Pemulihan Lokal (10 item terakhir untuk Gemini Key, Cloudflare Worker URL/Token, & DNA). Melindungi 7 tombol hapus yang sebelumnya 1-klik tanpa konfirmasi. (2) Tambah tombol '✎ Edit Judul / Premis' langsung di setiap kartu episode Series Bible 100 Episode (ubah judul, sinopsis & cliffhanger sebelum generate storyboard). (3) Fix Poster Film Hollywood & Master Prompt Google Flow yang kemasukan karakter tidak relevan (mis. Pak Slamet/Kurir/Sinta): filter otomatis cast relevan episode/scene + chip centang tokoh manual di atas Poster + pembersih catatan editor/Jawa & teks 'from ... Ep X' lama. (4) Cegah dialog berulang antar-batch (mis. Scene 2 → Scene 3 beda tokoh): kirim riwayat dialog terpakai ke batch berikutnya + detektor kemiripan dialog otomatis & banner lompat cepat. (5) Sinkron jeda dinamis komedi di Prompt Arahan Suara (tidak lagi mengunci 350ms), judul pendek rapi di Thumbnail High-CTR, dan header Antrean Multi-Seri netral saat di mode Bebas/Drama." },
        { version: "v2.46.0", date: "Beta Sebelumnya", summary: "TKS Studio Beta v2.46.0 — Fix Intonasi Komedi POV, Restore Kategori Google Drive & Isolasi Hero Bersih: (1) Perbaiki intonasi/prosodi TTS Dialog Komedi POV: setiap baris kini membawa konteks giliran sebelumnya (tanpa dibacakan), panduan nada tanda baca (?/!/.../—), pembeda kata kembar/berulang, dan disambiguasi homograf Indonesia (tahu, bisa, apel, masa, kali, mental, serang, teras, kecap, seri) agar kata pendek tidak datar atau berubah makna; trim hening mati PCM + jeda dinamis 115–260 ms. (2) Fix bug load Google Drive yang memunculkan kategori 'Kisah Islami & Hikmah' pada proyek POV Komedi: captureProjectSettings() & buildFullProjectPayload() kini menyimpan activeHouse, activeBrandId, selectedVoiceStyle, selectedVoiceId, dan dnaSeriesFilter; applyFullProjectPayload() & restoreActiveWorkspaceFromDb() memulihkan seluruh riwayat terakhir plus resolusi alias genre otomatis untuk file Drive lama. (3) Perketat isolasi & sanitasi Hero POV: tambah cleanSpeakerName(), isValidHeroSpeakerName(), dan sanitizeHeroRole() agar dialog/nomor adegan tidak pernah terbawa ke peran/nama Hero; getActiveDnaList() & merge DNA saat load Drive mencegah Hero proyek/serial lain ikut masuk ke POV aktif." },
        { version: "v2.45.0", date: "Beta Sebelumnya", summary: "TKS Studio Beta v2.45.0 — Live Preview Player Pra-Render MP4 + Fix Kebocoran Brand TKS Kids & Poster Hollywood: (1) Tambah Live Preview Player real-time tepat di bawah canvas sebelum Render MP4 (tombol ▶ Putar Preview / ⏸ Jeda / ↺ Ulang, slider timeline scrubber, timecode & badge scene aktif, memutar visual + gerak kamera + subtitle + End-Card + audio VO & BGM auto-ducking langsung tanpa perlu render file dulu!). (2) Fix bug switchProductionHouse('VIRAL') yang sebelumnya memaksa activeBrandId='TKS_KIDS' sehingga Hero baru (mis. Budi/Siti di cerita dewasa 'Seduh Cerita di Trotoar') & Caption Medsos (#TKSKids) ikut terstempel TKS Kids. (3) Bersihkan kalimat instruksi editor '(update peran & deskripsi visual...)' agar tidak lagi bocor ke prompt Poster Film Hollywood bahasa Inggris, sekaligus perbaiki titik ganda ('..') setelah sinopsis. (4) Label 'ALTERNATIF JUDUL VIRAL' di Paket SEO kini dinamis mengikuti jumlah judul sebenarnya (3/5)." },
        { version: "v2.44.0", date: "Beta Sebelumnya", summary: "TKS Studio Beta v2.44.0 — Isolasi Ketat Video Tunggal vs Serial & Tombol Proyek Baru (Layar Bersih): (1) Fix kebocoran Series Bible (mis. Drama POV 100 Episode) saat pindah ke mode Video Tunggal / Auto-Dracin — panel #seriesBibleBox kini otomatis tersembunyi di mode non-serial tanpa menghapus data tersimpan di Pustaka/Drive. (2) Tambah tombol '🧹 Proyek Baru (Layar Bersih)' di bar proyek aktif & '✕ Tutup Panel Serial' di header Series Bible untuk mengosongkan judul lama, panel episode, & storyboard aktif secara bersih (tetap aman di Library Episode & Google Drive). (3) Tutup 4 kebocoran metadata tersembunyi: getProjectStableKey(), registerEpisodeStoryboard(), buildFullProjectPayload(), dan isComedyDialogueContext() kini tidak lagi menempelkan seriesTitle, 100 episode seriesBible, atau gaya suara komedi dari seri lama ke Video Tunggal baru. (4) Simpan & pulihkan workflowMode (Tunggal/Berseri/Auto-Dracin) di IndexedDB agar refresh tetap sesuai mode terakhir." },
        { version: "v2.43.0", date: "Beta Sebelumnya", summary: "TKS Studio Beta v2.43.0 — Export Video MP4 Gratis Langsung di Browser (Tanpa Server & Tanpa API Berbayar): (1) Engine 3-lapis otomatis: WebCodecs + Mediabunny H.264/AAC (render cepat frame-per-frame di browser + OfflineAudioContext untuk sinkronisasi VO & BGM auto-ducking bebas patah-patah walau ganti tab) → fallback otomatis ke MediaRecorder MP4 native → fallback terakhir WebM. (2) Pilihan Format (MP4 / WebM) & Kualitas (Standar Cepat / HD Tajam), badge cek dukungan browser otomatis, dan tombol Batal Render. (3) Pratinjau pemutar <video> langsung di aplikasi sebelum unduh, info ukuran file (MB) & codec hasil render, serta nama file rapi otomatis mengikuti judul episode." },
        { version: "v2.42.0", date: "Beta Sebelumnya", summary: "TKS Studio Beta v2.42.0 — Audit & Fix 5 Slot Provider Cepat (Groq / Cerebras / SambaNova): (1) Tambah kolom Model ID opsional per slot agar Groq (openai/gpt-oss-120b), Cerebras (gpt-oss-120b), dan SambaNova (Meta-Llama-3.3-70B-Instruct) tidak lagi bentrok 404 Model Not Found saat rotasi otomatis. (2) Auto-normalisasi cerdas: jika slot Cerebras/SambaNova dikosongkan Model ID-nya, prefix 'openai/' otomatis disesuaikan. (3) Cooldown pintar: jeda 35 detik untuk 429 rate-limit & 5 menit untuk 401/403 (key salah) atau 404 (model salah) agar tidak mengulang kegagalan terus-menerus. (4) Tombol '⚡ Tes' langsung di tiap slot + tombol utama '⚡ Tes Custom Endpoint' kini menguji seluruh slot aktif sekaligus dan menampilkan hasil per provider." },
        { version: "v2.41.0", date: "Beta Sebelumnya", summary: "TKS Studio Beta v2.41.0 — Backup, Restore & Library Episode Anti-Hilang (Hemat Token API): (1) Backup Drive & Ekspor JSON Lokal kini menyertakan currentStoryboard, seriesBible, episodeStoryboards, serta seluruh setting/queue. (2) Restore Google Drive mendukung pencarian lintas versi otomatis (tidak lagi terkunci ke APP_VERSION) & pagination penuh tanpa batas 30 file. (3) Series Bible menampilkan badge status tiap episode (✓ Tersimpan Lokal / ☁ Di Drive / ○ Belum) dengan tombol '📂 Buka Storyboard (0 Token)', sinkronisasi nomor episode agar tidak bentrok (kasus EPISODE 4 vs EP026), dan nama file Drive stabil per episode (anti-duplikat). (4) Penyimpanan otomatis IndexedDB untuk workspace + aset media (gambar scene, gambar shot, & audio VO/TTS) sehingga refresh browser tidak menghapus hasil generate, plus opsi backup/restore file media sidecar di Google Drive." },
        { version: "v2.40.0", date: "Beta Sebelumnya", summary: "TKS Studio Beta v2.40.0 — Dialog & Suara Drama Komedi Lebih Hidup (Anti-Robot): (1) Tambah 3 gaya suara TTS baru: 'Santai & Komedi Natural', 'Dialog Hangat Sehari-hari', dan 'Lincah, Celetukan & Ekspresif'. (2) Auto-override cerdas: jika Drama Komedi / POV / Slice of Life masih memakai gaya default dakwah 'Tenang & Merenung', TTS otomatis memakai intonasi obrolan hidup (tidak datar/seperti membaca pengajian). (3) Jeda tektokan komedi dipercepat dari 350 ms menjadi 150 ms dinamis di Audio Stitcher maupun Master Prompt Google Flow (tetap 350 ms untuk tema muhasabah/dakwah). (4) Tambah arahan dialog lisan santai, celetukan alami, punchline, variasi emosi spesifik, dan rekomendasi suara lincah (Puck/Zubenelgenubi/Sadachbia/Laomedeia) untuk komedi tanpa mengorbankan aturan anti-salah peran/non-penghuni." },
        { version: "v2.39.0", date: "Sebelumnya", summary: "TKS Studio Beta v2.39.0 — Fix Peran Tetangga & Non-Penghuni di Drama Komedi: (1) Tambah isNonHouseholdRole() agar karakter tetangga/tamu/kurir/RT/warung/teman (mis. Pak Slamet) TIDAK lagi salah dianggap suami, ayah, atau penghuni rumah utama hanya karena namanya diawali 'Pak/Bu'. (2) Perketat detectSpousePairsFromDna() & buildFamilyRelationGuardText() dengan batas tegas penghuni rumah utama vs non-penghuni (tetangga hanya bertamu di teras/pagar/pintu, tidak tinggal di rumah utama, dan tetap dipanggil dengan gelar sopan seperti 'Pak Slamet'). (3) Scope analyzeDialogueEtiquette() & autoFixDialogueSalutations() agar hanya memakai DNA tema aktif, menghapus fallback keras Pak Budi/Mak Ijah di luar tema NJ, dan tidak mengubah 'Pak Slamet' menjadi 'Bapak'. (4) Tambah status non-penghuni otomatis di buildDnaBlockText(), panduan peran di Series Bible, dan klasifikasi otomatis di New Hero." },
        { version: "v2.38.0", date: "Sebelumnya", summary: "TKS Studio Beta v2.38.0 — Audit Prompt Engineering & Red-Team: (1) Hapus kontradiksi Master Prompt Google Flow (mode PURE_AMBIENT kini 100% bebas wardrobe/VO/overlay/negative manusia, overlay text dinamis mengikuti bahasa aktif, blok Jawa & Broadcast terkunci per storyboard, safe zone subtitle diperjelas agar Flow tidak membakar teks). (2) Hapus 4 fallback diam-diam getBrandProfileObj()→NJ pada pembuatan Storyboard, Brand Directive, Caption Medsos & Inspector sehingga Drama/Siaran/Dakwah tidak lagi terstempel NJ atau #NasihatJawa. (3) Proteksi QuotaExceededError pada saveJson() agar penyimpanan lokal penuh tidak membuat aplikasi crash. (4) Tombol Aktifkan/Matikan/Hapus di DNA Studio kini mengikuti tema aktif (tidak lagi menghapus/mengaktifkan tema lain secara tidak sengaja). (5) Guard tambahan pada buildJawaProDirectiveBlock() agar NJ/tksNjRules tidak bocor ke Edukasi/UMKM/Nature/VIA/Dapur Takeshi." },
        { version: "v2.37.0", date: "Sebelumnya", summary: "TKS Studio Beta v2.37.0 — Audit Runtime Mendalam & Fix Kritis Isolasi: (1) Fix getActiveDnaList(), detectSpousePairsFromDna(), dan syncDialogueVoicesWithDna() agar benar-benar memfilter DNA sesuai tema aktif — mengakhiri kebocoran karakter (Pak Budi/Mak Ijah/Raka) ke prompt Edukasi/UMKM/Drama/Siaran/ASMR. (2) Tambah findBrandProfileExact() agar nilai 'NONE'/'DRAMA'/'SIARAN'/'DAKWAH' tidak diam-diam fallback ke profil NJ (Nasihat Jawa). (3) Fix switchProductionHouse() untuk DRAMA, SIARAN, VIRAL, dan DAKWAH agar tidak nyangkut di profil & Dalil VIA. (4) Tambah fetchWithTimeout() (AbortController) untuk seluruh panggilan eksternal: EQuran.id, HadeethEnc, Wikimedia Commons, Cloudflare Workers, Google UserInfo & Google Drive API. (5) Hardening keamanan: proteksi CSV Formula Injection pada ekspor log Admin, validasi resp.ok di Service Worker, perluas filter New Hero agar tidak memicu prompt pada penceramah/komika live lintas versi, dan tambah styling .quote-text." },
        { version: "v2.36.0", date: "Sebelumnya", summary: "TKS Studio Beta v2.36.0 — Audit Menyeluruh & 16 Perbaikan Sistemik: (1) Cegah kehilangan data: membuat Series Bible tidak lagi menghapus DNA karakter tema lain (kini digabung & diberi tag tema aktif). (2) Hapus sumber kebocoran lintas tema: activeQueueBrandId selalu disinkronkan saat pindah Rumah Produksi, Profil Brand, tab antrean seri, atau memuat 13 Ep Edukasi — DNA, Dalil, Overlay-OFF & Antrean tidak lagi nyangkut di seri sebelumnya. (3) Fix visual seluruh modal dinamis (Admin, Tutorial 6 Tab, Gate Preview, Impor Riwayat Karakter, Pre-Flight Cek Dialog) yang sebelumnya memakai class CSS '.modal-sheet' tidak terdaftar → diganti '.modal', plus 4 alias variabel warna terang/gelap (--surface-container, --surface-high, --surface-container-high, --text). (4) Fix DNA kosong di NJ Mode BAHAN (baca c.desc), bahasa dialog Master Prompt Google Flow dinamis mengikuti bahasa aktif (Jawa/Inggris/Indonesia), proteksi JSON.parse draf proyek, sinkron otomatis durasi Edukasi & pratinjau PNG, filter New Hero agar tidak memicu dialog untuk penceramah live, klasifikasi Drive edukasi/umkm, CSV newline escape, dan bersih-bersih label/versi lama." },
        { version: "v2.35.0", date: "Beta Sebelumnya", summary: "TKS Studio Beta v2.35.0 — Anti-Salah Dialog, Sinkron Suara DNA & Pre-Flight Google Flow (Ide 1 + 2 + 3): (1) Fix kritis fungsi el() untuk atribut selected/checked/disabled sehingga semua ~19 dropdown (termasuk pemilih suara Mak Ijah → Aoede, Pak Budi → Enceladus, tidak lagi jatuh ke Charon) tampil akurat. (2) Tombol inline '✎ Edit' pada setiap baris Dialog Turn-Taking (ubah pembicara, emosi & teks dialog langsung tersimpan dan sinkron ke Master Prompt & .txt) + tombol '⬇ Unduh .txt' Master Prompt Google Flow. (3) Matriks Relasi Keluarga & Anti-Self-Call di prompt AI + sinkronisasi otomatis voiceId ke DNA saat storyboard dibuat. (4) Pemeriksa Tata Krama diperluas untuk mendeteksi & memperbaiki otomatis SELF_CALL (pembicara memanggil namanya sendiri), CHILD_CALLS_PARENT_BY_TITLE (anak memanggil orang tua 'Pak Budi'/'Mak Ijah' → 'Bapak'/'Mak'), dan VOICE_DNA_MISMATCH, lengkap dengan lencana ⚠ per baris dialog. (5) Modal Pre-Flight Cek Dialog 0-detik (tanpa kuota AI) sebelum Salin Lengkap, Unduh .txt, atau Buka Google Flow dengan 1-klik 'Perbaiki Otomatis & Lanjutkan'." },
        { version: "v2.34.0", date: "Beta Sebelumnya", summary: "TKS Studio Beta v2.34.0 — Asisten Kurikulum 1-Klik Edukasi, Anti-Stall Pipeline AI (10-Ep / Hybrid Hollywood) & Sinkronisasi Bersih Lintas Rumah Produksi (Ide 1 + 2 + 3): (1) Edukasi & Sekolah kini dilengkapi label jelas di setiap kolom, perbaikan bug nilai textarea (Edu Fact Card PNG selalu sinkron 100%), Bank Topik Kurikulum Merdeka bawaan (termasuk Biologi: Susunan Tubuh Manusia, Jantung, Pernapasan, Pencernaan, Fotosintesis), tombol '✨ Ide AI Kurikulum & Isi Otomatis' (3 ide + auto-isi Judul, Kartu Edu PNG & kueri Wikimedia), tombol '⬇ Muat 13 Ep Edukasi (EDU001–EDU013)', serta filter Wikimedia Commons yang memprioritaskan diagram .SVG / resolusi tinggi. (2) Anti-Stall AI Router: bila Custom AI gagal validasi JSON langsung dialihkan ke Gemini sehat (tanpa memicu 429 retry ganda), timeout Gemini diturunkan ke 14–16 dtk + jeda otomatis 90 dtk pada key lambat, dan status progres tahap tampil live di kartu loading. (3) Sinkronisasi bersih pindah Rumah Produksi (EDUKASI/UMKM/DAKWAH/JAWA/NATURE/SIARAN tidak lagi menyisakan genre atau mode kesopanan sebelumnya, hapus bug panel Nature terbuka di UMKM), rapikan teks bocor ('VO anak!' di UMKM, saran NJ di antrean non-NJ, 48→52 Genre), serta tambah padding bawah ekstra agar kartu terbawah tidak tertutup bar navigasi." },
        { version: "v2.33.0", date: "Beta Sebelumnya", summary: "TKS Studio v2.33.0 — Rebranding, Fix BUG-01 ASMR, Strict DNA Isolation, Edukasi & Sekolah (4 Level + Wikimedia Commons + Edu Fact Card PNG), UMKM Affiliate UGC, 3 Angle Ide, Tutorial 6 Tab & Dashboard Admin (License Gate ON/OFF Default OPEN ALL): (1) Rebranding tab, manifest & cache PWA ke TKS Studio (data lama tetap aman). (2) Fix BUG-01: aturan busana syar'i tidak lagi bocor ke ASMR/Zero-VO/tema netral (mode baru NONE & NETRAL_UMUM). (3) Strict Theme DNA Isolation: panel DNA hanya memuat tokoh sesuai tema aktif (+ sembunyi otomatis di ASMR), tombol Impor Riwayat Karakter lintas tema, & dialog simpan New Hero ke tema aktif. (4) Modul baru Edukasi & Sekolah (Pra-Sekolah usia, SD K1–6, SMP K7–9, SMA/SMK K10–12, Mapel, Format Konten) + pencarian diagram anatomi/sains resmi Wikimedia Commons gratis + Generator Edu Fact/Label Card PNG zero-typo (transparan CapCut). (5) Modul UMKM & Affiliate UGC (5 sub-format + template caption Shopee/TikTok/FB Reels) + profil 1-klik ASMR Alam. (6) UX Pemula: tombol Buat 3 Angle Ide Video, label proyek Lokal vs Google Drive, Panduan Cepat 4 Langkah & Modal Tutorial 6 Tab (kuota Gemini per Project). (7) Mesin License Gate ON/OFF (default OPEN_ALL) + Dashboard Admin (Database Pelanggan, Renewal, Riwayat Penggunaan, Sakelar Gate & Preview Layar Non-Pembeli)." },
        { version: "v2.32.0", date: "Beta Sebelumnya", summary: "Dalil Card PNG Zero-Typo, Isolasi Dalil per Seri (VIA, Ceramah & Podcast) & Ekspor .txt NJ V2.0: (1) Isolasi Dalil per seri: keranjang dalil VIA & DAKWAH/SIARAN (Ceramah, Podcast Islami, Tabligh) terpisah dan terlindungi anti-halusinasi otomatis, sementara NJ, Dapur Takeshi, TKS Kids & TKS Journey terkunci OFF (nol kebocoran lintas seri) + tombol rekomendasi cepat tema Al-Qur'an (EQuran.id v2 Kemenag RI) & Hadits (HadeethEnc ID). (2) Generator Dalil Card PNG presisi tinggi lokal browser (font Arab Amiri RTL, rasio 9:16/16:9/1:1, opsi transparan overlay CapCut) dengan 3 tema (VIA Pastel Anak, Zamrud Emas, Broadcast Lower-Third) langsung dari panel Dalil & hasil Storyboard. (3) Penanda 'Dalil Card Cue' per scene (nomor scene + detik tampil) & larangan AI menggambar huruf Arab sendiri di Google Flow + tombol '📤 Ekspor .txt NJ V2.0' di panel NJ." },
        { version: "v2.31.0", date: "Beta Sebelumnya", summary: "NJ Series V2.0 Lengkap — Impor 4 Baris, Kunci Makna & Auditor Anti-Komplain (Ide 1 + 2 + 3): (1) Parser blok 4 baris NJ V2.0 (NJxxx / JUDUL / MAKNA / BRIEF VISUAL AI + tag kategori P/N/M & grup A–H) sekaligus tetap kompatibel format 1 baris VIA/DT/TKS + tombol 1-klik '⬇ Muat 200 Ep NJ V2.0' (4 koreksi ejaan/tag dirapikan otomatis: NJ074 NGALAH, NJ108 NGLARANI, NJ146 P/N, NJ196 SESEPUH + catatan verifikasi editorial NJ116) + badge kategori & tombol '🧹 Rapikan Koreksi Ejaan/Tag'. (2) Kontrak Prompt Kunci Makna NJ V2.0 (terisolasi dari VIA/Dapur Takeshi/Kids/Journey): mengunci MAKNA & BRIEF VISUAL AI sebagai peristiwa nyata (konflik→pilihan→aksi→akibat, anti-ceramah berdiri, anti-stereotip), melarang label 'pepatah Jawa kuno' untuk judul modern (M), & melarang klaim sejarah/dalil/asal-usul tanpa sumber. (3) Auditor Keselarasan Judul–Makna–Dialog otomatis (skor lokal instan + Audit Mendalam AI gratis via router Groq/Gemini) lengkap dengan tombol '↻ Revisi Dialog agar Sesuai Makna'." },
        { version: "v2.30.0", date: "Beta Sebelumnya", summary: "Dapur Takeshi Master Prompt Terkunci (10 Hero Bible + 7 Set Bible + Google Flow Guard): (1) Preset DAPUR_TAKESHI diselaraskan ke DIALOGUE (multi-karakter lip-sync ID, selesai 0,5 dtk sebelum akhir scene), tepat 10 dtk/scene (pilihan cepat 20/30/40/50 dtk), Overlay OFF (tanpa teks/subtitle/watermark di video), musik akustik pelan, 5 Pilar Konten + pola 5 babak, & 11 Negative Prompt wajib. (2) Tombol 1-klik '⬇ Muat 10 Hero Bible' (Bunda 43 th Sage Green #A8B8A0, Ayah TANPA kopiah/peci/batik/sarung, Tata 20 th Dusty Pink, Kenzie 6 th Biru Muda, Shirin 5 th Ungu Lavender BUKAN pink, Tukang Sayur plat B 4721 KZ, + 4 hewan pekarangan — terisolasi total dari DNA VIA/NJ) + pemilih 7 Set Lokasi terkunci (pemisah ketat Dapur Kotor vs Dapur Bersih) + format Hero Sheet 4-panel fotorealistik. (3) Formatter Caption Facebook khusus DT (awali DTxxx: Judul, sapa Sahabat, tutup 'Masak apa besok?', maks 6 hashtag wajib #FBreels #DapurTakeshi, hapus #DTxxx, affiliate default kosong) + tombol 'Seed DT001–DT002'." },
        { version: "v2.29.0", date: "Beta Sebelumnya", summary: "Ide 1 + 2 + 3 Lengkap — Antrean Multi-Seri Universal, Profil Brand + Grup DNA & Affiliate Caption Terpisah: (1) Antrean Judul terpisah per seri (NJ, VIA, Dapur Takeshi, TKS Kids, TKS Journey, + tambah seri kustom) dengan dukungan kode hingga 6 huruf + 6 angka (mis. VIA26001 : Doa Sebelum Makan), catatan episode opsional (setelah tanda |), dan deteksi duplikat per seri (data lama NJ otomatis bermigrasi aman). (2) Profil Brand 1-klik: meluncurkan episode menerapkan preset seri miliknya sendiri (bahasa, gaya 3D/Sinematik, genre, rasio, durasi, footer End-Card) tanpa memaksa Bahasa Jawa, sekaligus otomatis mengaktifkan hanya tokoh DNA yang memiliki Grup Seri cocok (mis. VIA → Taza/Kenzie/Shirin). (3) Preset khusus Kuliner (Bahan→Proses→Sizzle/Plating), Kids (Komedi Bersih + SFX Kartun), Travel (Hook Lokasi→Aksi/Rute→Fakta/Hikmah), & VIA + kolom Affiliate/CTA Keranjang terpisah di kartu Caption Medsos (dialog/VO tetap bersih tanpa nada jualan)." },
        { version: "v2.28.0", date: "Beta Sebelumnya", summary: "Dalil Terverifikasi, 5 Slot Provider Cepat, Hero Syar'i & Perbaikan Ceramah: (1) 5 Slot Cepat Groq/Cerebras/SambaNova + catatan jujur kuota per akun/organisasi + badge sumber (⚡ Groq / ✨ Gemini). (2) Modul Dalil Al-Qur'an (EQuran.id v2 Kemenag RI) & Hadits (HadeethEnc ID) gratis anti-halusinasi + sakelar Wajib Verifikasi Dalil & status pill. (3) Mode Kesopanan 'Islami Beradab (Hero Syar'i)' sebagai default baru + toggle Alur Hijrah per tokoh DNA. (4) Perbaikan Ceramah/Stand-Up/Keynote menjadi Orasi Langsung Orang Pertama (1 suara pembicara terkunci, bebas storytelling 'Ustadz menekankan...'). (5) Validator wajib 4 shot per scene + perbaikan otomatis / tombol '↺ Lengkapi 4 Shot' di Matriks & kartu scene. (6) Preset durasi 15 & 20 dtk untuk ceramah mengalir + perbaikan placeholder durasi kustom." },
        { version: "v2.27.0", date: "Beta Sebelumnya", summary: "Ide 1 + 2 + 3 Lengkap — Panggung & Siaran Studio + Smart AI Router + Teleprompter: (1) Rumah Produksi ke-6 '🎙️ Panggung & Siaran' (Podcast Islami, Ceramah Pria/Wanita/Anak di Studio/Masjid/Live TV/Pengajian Akbar + Videotron LED + Jamaah, Stand-Up Comedy bersih, Wawancara TV/News, Talkshow Panel, & Keynote/MC) + 4 Profil Sutradara Broadcast (grid 4×3 rapi) + 4 Genre Siaran (total 52 genre) + 5 Preset Gaya PH + Safe-Zone Preview Lower-Third/Videotron + tag Drive 'projek_siaran_...'. (2) Smart AI Router otomatis (Tugas ringan → Groq/Custom, Tugas berat → Gemini Flash, auto-fallback 2 arah) + Multi-Key Custom AI (pisah koma, rotasi saat 429) + Auto-Trim konteks hemat token ±30–40% + Parallel Aman (SEO/Hook bersamaan di luar batch adegan). (3) Teleprompter & Cue Card gratis offline (Play/Pause, kecepatan, ukuran huruf, mode cermin, & ambil langsung dari Storyboard)." },
        { version: "v2.26.0", date: "Sebelumnya", summary: "Tahap 2 — Multi-Production House Switcher + 8 Perbaikan Hasil Audit 16 Screenshot + JSON Drive Terlabel House: (1) Bar 5 Rumah Produksi 1-klik (Dakwah, Jawa NJ/TKS, Drama Keluarga, Viral Short, Nature & Desa) + tombol 'Tampilkan Semua Panel' agar layar ringkas & bebas salah setting. (2) Grid simetris di layar lebar: Format Video 2×2, Profil Sutradara 4×2, Gaya Visual 4×4. (3) Label DNA konsisten saat Global OFF ('Siap (Global OFF)') + bersihkan tanda bintang '*' markdown di deskripsi tokoh. (4) Selaraskan default audio layer tema Hutan Hujan Tropis ('Angin Daun / Bambu'). (5) Masking privasi '👁' pada OAuth Client ID di Pustaka. (6) Dashboard rapi (hapus versi lama v2.12, perjelas 'Checklist Upload (Opsional)') + pindahkan tombol 'Bersihkan Riwayat' ke dalam panel lipat. (7) Nama file proyek JSON bertag House (projek_<house>_<judul>_...) + filter per House, pencarian, & tombol hapus file duplikat di daftar Google Drive." },
        { version: "v2.25.0", date: "Sebelumnya", summary: "Tahap 1 — Nature & Village Healing Studio (100% Gratis & Ringan): (1) Profil Sutradara ke-8 'Nature & ASMR Slow-Cinema' + Format Video ke-4 'Pure Ambient / Zero-VO' (otomatis matikan Voice Over & Wardrobe Lock, fokus tripod stabil, fisika hujan/sungai/kabut, anti-flicker, & seamless loop). (2) Panel lipat 'Nature & Village Healing Studio': 6 tema (Hutan Hujan, Sungai Pakis, Pagi Desa, Teras Bambu, Hujan Malam, Pegunungan Kabut), Soundscape Layer Builder 10 lapisan audio alam, & Generator Caption Puitis 1 baris EN/ID + paket hashtag alam (opsional Variasi AI). (3) Multi-Duration Loop Planner: 10 dtk Seamless Loop, 1 mnt Journey (6 klip), & 5 mnt Healing/Sleep (8 Master Loop × 10 dtk — hemat ±73% kuota AI) lengkap dengan panduan susun crossfade. (4) Penilai otomatis di hasil storyboard berubah ke 'Visual & Loop Score' + status 'Zero-VO (Ambient)' untuk video alam." },
        { version: "v2.24.1", date: "Sebelumnya", summary: "Perbaikan Minor Hasil Review 15 Screenshot Produksi: (1) Cap waktu lokal lengkap (YYYYMMDD-HHmmss) di nama file Backup/Proyek JSON + jam:menit (YYYY-MM-DD HH:mm) di daftar Google Drive agar urutan file langsung jelas. (2) Deteksi otomatis pasangan Istri ↔ Suami dari DNA (mis. Mak Ijah & Pak Budi) — otomatis melarang AI memanggil 'Nak' ke pasangan, dan tombol 'Cek Tata Krama & Hook' + 'Perbaiki Sapaan Otomatis' kini langsung menangkap & mengganti salah panggilan 'Nak' menjadi 'Pak'. (3) Fix rasio gambar preview Gemini agar mengikuti target rasio proyek (mis. 9:16 portrait). (4) Sinkron label tab 43 → 48 Genre + perapian grid kartu ke-7 Profil Sutradara & bar tombol Paket 3 Sosmed." },
        { version: "v2.24.0", date: "Sebelumnya", summary: "Suite Content Creator Viral (10–30 dtk) + Language Guard + Tata Krama + Drive Rapi: (1) Cooldown otomatis 35 dtk saat GroqCloud kena 429 Rate Limit agar batch besar lancar tanpa mengetuk ulang. (2) Tombol 1-klik 'Mode Indonesia (Non-Jawa)' + Pop-up Pre-Flight Cek Bahasa otomatis sebelum Generate jika Mode Jawa masih nyala pada proyek Indonesia. (3) Aturan Sapaan & Tata Krama tokoh (mis. istri → suami wajib 'Pak', bukan nama langsung) di kartu DNA & panel Budaya + Pemeriksa Cepat Voice Over & 1-klik perbaiki sapaan. (4) Nama file Backup Google Drive diperbaiki (tanpa ep__, ep0 kembar, atau potong tengah kata) + label Dashboard 'Belum' (bukan 'Terlewat'). (5) Panel baru 'Viral Short Creator (10–30 dtk)': Preset 1-klik 9:16 + Racik 3 Ide Viral AI + Paket Caption 3 Sosmed (IG Reels/YT Shorts/FB Reels) + Skor Hook & 3 Alternatif Hook A/B." },
        { version: "v2.23.0", date: "Sebelumnya", summary: "Antrean 200 Judul Seri (NJ001–NJ200) + Preset NJ 30 Detik (TKS Rules): (1) Panel baru 'Antrean List Judul Seri' — upload file .txt atau paste 200 baris judul, pencarian kode/judul, filter (Semua/Belum/Selesai/Kembar), deteksi otomatis judul kembar (mis. NJ003/NJ004), checklist tersimpan, dan tombol 1-klik 'Produksi Episode Ini' (otomatis mengisi judul, End-Card kode seri, durasi 3×10 dtk, 9:16, & mode Tunggal/Berdialog). (2) Preset 'NJ 30 Detik (TKS Rules)' — Kunci Wajah Saja (Wardrobe Lock OFF agar pakaian berganti sesuai tema), tanpa dalil (pepatah Jawa saja), sapaan 'Lur', label Google Flow Mode BAHAN, serta filter otomatis caption max 6 hashtag wajib #FBreels (hapus otomatis #TKS / kode episode / dalil). (3) Rotasi cepat Gemini diperketat (<5 dtk) agar 7 key tercepat (0,4–1,0 dtk) lebih diprioritaskan." },
        { version: "v2.22.1", date: "Sebelumnya", summary: "Polish & Fix 5 Temuan Uji Produksi BETA: (1) Fix kebocoran pemeran antar Serial Baru — DNA lama tidak lagi tercampur ke Series Bible baru (ditambah sakelar 'Pakai DNA Lama di Serial Baru' default OFF, tag nama serial pada kartu DNA, serta injeksi otomatis Budaya Jawa Pro ke Series Bible). (2) Fix teks 'Belum ada foto acuan' yang menempel ke deskripsi di kartu DNA (kini rapi di baris baru). (3) Sinkron label 43 → 48 genre pada kotak cari & badge Otomatis Genre. (4) Grid Profil Sutradara lebih seimbang + tombol 'Preset Cepat: Nasihat Mbah (NJ)' kini otomatis menyorot kategori Jawa, kartu genre, & bahasa di layar. (5) Rotasi merata antar Gemini key sehat & cepat (<12 dtk) agar kuota RPM 10 key lebih awet." },
        { version: "v2.22.0", date: "Sebelumnya", summary: "Paket Budaya Jawa Pro + Continuity Lock (Beta terpisah, /web/ tetap beku di v2.21.0): (1) 2 Profil Sutradara baru (Sinema Jawa Puitis & Epik Box Office Nusantara) + 5 Sub-Genre Budaya Jawa (total 48 genre). (2) Panel Kontrol Budaya Jawa & Kontinuitas: pemilih Undhak-Usuk Basa (Unggah-Ungguh Otomatis, Ngoko, Krama Madya, Krama Inggil, Campuran ID), Ambience Khas Jawa, Era/Latar Visual, serta Kunci Kiri/Kanan (180° rule) & Properti Awal→Akhir anti-error seperti kasus pot/wajah tertukar. (3) Subtitle Ganda otomatis (baris 1 dialog asli/Jawa + baris 2 arti Indonesia) di video .webm & prompt. (4) Tab baru End-Card Seri Bernomor (ala NJ013) dengan 3 tema, pratinjau live, auto-append 2,8 dtk di .webm, & tombol Unduh Cover PNG." },
        { version: "v2.21.0", date: "Stabil", summary: "Stabilitas Produksi & Workflow Drive: (1) Panel Penggabungan Video Ringan (.webm) kini SELALU tampil di semua mode (Opsi A/B/C) tanpa perlu pindah mode manual. (2) Fix lipat/buka penuh Studio Kunci DNA Konsistensi (melipat daftar, toolbar, & form sekaligus) dengan tombol '+ Tambah Karakter DNA Baru' terpisah. (3) Nama file JSON bertanda versi (projek_<judul>_v2.21.0.json & dakwah-studio-backup_v2.21.0.json) + badge versi di daftar Google Drive. (4) Sakelar Auto-Save ke Google Drive otomatis tiap selesai produksi Storyboard / Auto-Dracin. (5) Timeout OpenRouter lebih responsif (22 dtk) + jeda retry 503 Gemini seimbang (1,5 dtk) + peringatan 'Utamakan Cadangan'. (6) Pemilih Channel Stabil / Beta (versions.json) di modal Info Versi." },
        { version: "v2.20.0", date: "Sebelumnya", summary: "Audit & Fix 4 Bug Utama: (1) Tombol Generate Naskah kini ikut sinkron saat durasi episode diketik manual / Reset / Ide AI. (2) Fix OpenRouter 'OK tapi 0 hasil' — bersihkan blok <think>, dukung fallback reasoning, tolak JSON kosong/echo schema, normalisasi alias ide/scenes, & tampilkan tombol Coba Ulang jika hasil tetap kosong. (3) Studio Kunci DNA Pro — tombol Edit karakter & prompt Turnaround Sheet editable + Simpan, Upload/Ganti foto profil/sheet langsung dengan zoom klik, plus Isolasi Cast (toggle ON/OFF global & per-karakter + banner daftar tokoh aktif di atas tombol Generate agar karakter proyek lama tidak bocor ke video baru). (4) Optimasi kecepatan Gemini — urutkan key sehat tercepat (lastLatencyMs), timeout teks adaptif 22–28 dtk, dan jeda retry lebih ringkas." },
        { version: "v2.19.0", date: "Sebelumnya", summary: "Tahap 3 (Ide C) — Upgrade Penggabungan Video Pro (.webm): 15 Preset Subtitle sinematik (Zamrud Islami, Klasik Emas, Netflix Dokumenter, Hormozi Viral, TikTok Kapsul, Glassmorphism, Arabesque, dll.), Gerak Kamera & Partikel per klip, Mode Fit Cover / Blur Fit, 7 Filter Warna + Vignette, Watermark Teks & Logo PNG 4 sudut, Audio Mixer BGM MP3/WAV (loop, fade, auto-ducking & volume), serta Pratinjau Frame Live WYSIWYG." },
        { version: "v2.18.0", date: "Sebelumnya", summary: "Tahap 2 (Ide B) — Kendali Produksi per Adegan & Shot: Matriks Checklist Adegan/Shot ([✓ VO] [✓ IMG] [✓ Shot 1–4], Pilih 1 Adegan, filter cepat & counter live), tombol ↓ Lompat ke Penggabungan Video, pilihan Rasio + Upload/Ganti Gambar + Generate per Shot, tombol Jadikan Acuan Karakter (DNA) dengan thumbnail referensi, serta render .webm otomatis mengikuti adegan & shot terpilih." },
        { version: "v2.17.0", date: "Sebelumnya", summary: "Tahap 1 — Standar Google/Meta (Ide A): sakelar Feature Flag Mode Sutradara Hollywood (Otomatis Auto-Degrade / ON Penuh / OFF Ringan), tombol ⚡ Tes Semua Key sekali klik + Circuit Breaker prioritas key sehat & cepat, preset model gratis GroqCloud terbaru (openai/gpt-oss-120b, openai/gpt-oss-20b, qwen3.8-27b), serta fix pemotongan judul di prompt thumbnail agar tidak terpotong di tengah kata." },
        { version: "v2.16.0", date: "Sebelumnya", summary: "Perbaikan Kritis Anti-Macet (Ide 1): timeout penuh melindungi pembacaan body JSON (res.text() + JSON.parse()) agar mustahil menggantung >1 jam, tombol Batal Proses + timer detik berjalan di kartu loading, BATCH_SIZE storyboard diperkecil (4→2) agar 2× lebih cepat & anti-timeout, rotasi cepat pada Timeout/503, deteksi & tombol Hapus Duplikat API Key, tombol ⚡ Tes per slot key, serta panduan 'Create API key in new project'." },
        { version: "v2.15.2", date: "Sebelumnya", summary: "Anti-macet/gantung selamanya di OpenRouter & Gemini: tambah batas waktu otomatis (Timeout 45 dtk teks OpenRouter/Custom, 40 dtk Gemini teks, 20 dtk tes koneksi), serta kirim opsi reasoning {effort:'low', exclude:true} pada openrouter/free agar model reasoning gratis tidak berpikir ber menit-menit sebelum membalas JSON." },
        { version: "v2.15.1", date: "Sebelumnya", summary: "Fix Failover Cepat Gemini → OpenRouter/Custom AI saat semua model Gemini 503: berhenti setelah 2× 503 di model Gemini terakhir (tidak lagi menghabiskan Key #1–#10 ~50 dtk), jeda 45 dtk per model penuh (otomatis dilewati di batch berikutnya agar langsung ke OpenRouter dalam 0 dtk), serta retry lebih ringkas (1,2 dtk) saat cadangan aktif." },
        { version: "v2.15.0", date: "Sebelumnya", summary: "Auto-Fallback AI Teks 3-Lapis anti-503: Tahap 1 integrasi OpenRouter bebas CORS (1 API key, openrouter/free atau model kustom seperti gpt-4o-mini/deepseek-chat + daftar fallback koma) & Tahap 2 Custom OpenAI-Compatible Endpoint (Groq via Cloudflare Worker Proxy + template kode Worker 1-klik), konverter JSON Schema Gemini → OpenAI otomatis, mode Utamakan Cadangan saat jam sibuk, serta tombol Tes Koneksi." },
        { version: "v2.14.0", date: "Sebelumnya", summary: "Login / Logout Google persisten (sesi tersimpan di browser + perbarui token halus prompt:\"\" + login_hint + auto-retry 401 agar tidak muncul pop-up berulang) dengan bar Akun di topbar & kartu Drive, serta upgrade AI menjadi Multi-Genre Storyboard Director & AI Video Production Specialist (5 profil sutradara ala Hollywood + Cinematography Sheet di JSON, Master Prompt Flow & badge di tiap Scene Card), Full Project Snapshot, fast-failover 503 antar model Gemini, plus fix tombol '+ Ide Baru' Dashboard & teks 'null'." },
        { version: "v2.13.0", date: "Sebelumnya", summary: "Fix akurasi Target Durasi sesuai standar 10 dtk/scene (1 Menit = 6 Sc, 3 Menit = 18 Sc, dst. & ikut berubah jika pilih 5/8/10/custom), pindah Kontrol Kunci Durasi ke atas sebelum Generate, Kartu Genre Auto-Dracin lengkap ikon & deskripsi singkat, fix bug .map(ensureSceneMeta) penyebab durasi kacau, serta Google Drive Folder Sync 'My Drive / Dakwah Studio AI' langsung di Web." },
        { version: "v2.12.0", date: "Sebelumnya", summary: "Fix kunci durasi 10 dtk/scene (anti-20 dtk), kolom bebas Durasi per Episode + Ide AI (otomatis hitung scene), UI Lipat/Buka Episode & Scene (hanya yang aktif terbuka + Pintasan & tab Shot 1–4), Simpan/Muat Proyek Penuh JSON (bisa diedit ulang), & Dashboard Pro v2 (Projek Utama & Sub-Project, Checklist & % Aktual, Grafik Donut/Bar, & Kalender Proyek)." },
        { version: "v2.11.0", date: "Sebelumnya", summary: "43 Genre (+8 Niche: Relaxation & Meditation, Natural Exploration, Vlog Travelers, Food Travelers, ASMR Sleep, Arsitektur, DIY & Tech), Poster Film Standar Hollywood + Upload Gambar Referensi User, Gaya Visual berikon & deskripsi, Audit Status ON/OFF jelas di semua menu, Default durasi 10 dtk/scene, & Dashboard Produksi + Monitoring Proyek." },
        { version: "v2.10.0", date: "Sebelumnya", summary: "35 Niche & Genre Lengkap (16 Umum + 19 Drama & Film dari list Auto Dracin V5.0) dengan filter kategori, Thumbnail Ikon Berwarna di setiap menu/kartu, serta Menu Cepat Floating Auto-Hide di bagian bawah Web App (Mobile & Desktop) dengan tombol Ke Atas & Pin/Hide." },
        { version: "v2.9.0", date: "Sebelumnya", summary: "Mode Movie Maker 'Film Storytelling' (video bergerak + narator sinematik tanpa dialog 2 orang), Drama/Film Berseri fleksibel 6/10/20/30 atau ketik bebas s/d 100 episode (chunked per 10 ep), Riwayat Aktivitas Produksi otomatis (tersimpan lokal & ikut Ekspor JSON Backup), serta Master Prompt Google Flow berlabel Format Mode." },
        { version: "v2.8.0", date: "Sebelumnya", summary: "Fokus Prompt Produksi Lengkap (Suara, Gambar, Storyboard, Gambar Hero & Thumbnail per Judul Episode), Master Prompt Google Flow All-in-One per Scene (Character/Wardrobe Lock, Lokasi, Timeline Shot, VO, Overlay Text, Kinetic Typography & SFX), Toggle ON/OFF global + per scene, serta Durasi per Scene (5 / 8 / 10 dtk + ketik bebas)." },
        { version: "v2.7.0", date: "Sebelumnya", summary: "Pool 10 Akun Cloudflare Workers AI (Account ID 32 hex + API Token + opsi URL Worker/Proxy Custom): Android memanggil REST API langsung (anti blokir workers.dev, tanpa perlu bikin Worker!), Web dilengkapi kartu akun Tersimpan N/10, panduan lengkap, Tes Koneksi & Verifikasi." },
        { version: "v2.6.1", date: "Sebelumnya", summary: "Perbaikan Cloudflare Worker FLUX.1: pakai parameter resmi `steps` (1–8, hapus `width`/`height` yang ditolak model), bungkus `try/catch` dengan header CORS di semua respons agar pesan error terbaca jelas (tidak tersembunyi sebagai `Failed to fetch`)." },
        { version: "v2.6.0", date: "Sebelumnya", summary: "Production UX & Turnaround Visual Sheet 4-sudut per DNA (adaptif Toggle Muslim), Toggle Bahasa Prompt ID/EN, Edit Judul Inline, Panel Full Narasi TTS-Ready (Salin & Kirim ke Tab Suara), Toolbar Gambar Scene (Zoom, Edit Prompt, Regenerate, Unduh), & Toggle Layout 1-Kolom/2-Kolom di Web." },
        { version: "v2.5.0", date: "Sebelumnya", summary: "Auto-Dracin Drama Engine: 1-Box Full Auto Pipeline (Blok A–F × 3–6 panel), 19 Genre Drama, Tema Budaya/Lokasi/Audiens/Mood, Kartu Konsep Drama (Dramatic Matrix, Tropes, Wardrobe DNA, Ringkasan Blok A–F & Poster 9:16), serta 11 Bahasa Dialog." },
        { version: "v2.4.0", date: "Sebelumnya", summary: "Smart Retry (2s→5s→10s) & auto-fallback model teks saat jalur sibuk (503), jeda kuota 60 dtk per kategori (teks/gambar/TTS) tanpa mematikan key permanen, Multi-Voice Dialogue Stitcher (dropdown suara per dialog + gabung 1 file .wav jeda 350 ms), validator URL Cloudflare Worker & format API Key (AQ./AIza), tombol Uji Worker, & System Log & Diagnostic live." },
        { version: "v2.3.0", date: "Sebelumnya", summary: "Mode Film / Drama Berseri (Series Bible + pemeran tetap + alur Episode 1..N + cliffhanger), Dialogue Turn-Taking, Prompt Shot-Reverse-Shot untuk Google Flow/Veo/Kling, & PWA Install App." },
        { version: "v2.2.0", date: "Sebelumnya", summary: "3 Engine Gambar (Cloudflare Worker FLUX.1 pool 10 URL + template kode gratis, Gemini API, Google Flow Handoff), Kunci DNA adaptif Toggle Muslim, Batch Auto-Generator + Jeda RPM (5/10/15/20 dtk), & Muat Proyek Tersimpan." },
        { version: "v2.1.0", date: "Sebelumnya", summary: "Durasi 1–30 Menit (3–42 adegan × 4 visual shot via chunked generation), 16 Niche + Pencarian, 3 Angle Ide + Hook 10 detik, 16 Gaya Visual, 30 Suara Gemini TTS (15P/15W) + Gaya Bicara Kustom, SEO & Thumbnail YouTube, & Panduan Pemula." },
        { version: "v2.0.0", date: "Sebelumnya", summary: "Pool 10 API Key rotasi otomatis, Mode Opsi A/B/C, Toggle Muslim Faceless/Moderat/Bebas, Saran AI di setiap input, Video Berdialog & Carousel 12 Genre, Upload Gambar & Render .webm." },
        { version: "v1.2.0", date: "Sebelumnya", summary: "Studio Voice Over 8 suara, 6 bahasa, 4 gaya intonasi & unduh .wav." },
        { version: "v1.1.0", date: "Sebelumnya", summary: "Migrasi model ke gemini-3.5-flash-lite & gemini-4-hydrogen, preset visual & panduan GitHub Pages." },
        { version: "v1.0.0", date: "Rilis Awal", summary: "Ide Generator, Copywriter 15 Framework, Visual Studio Faceless, Brand Kit & Pustaka." }
      ];

      const STUDIO_MODES = [
        {
          id: "MODE_A",
          code: "Opsi A",
          label: "Mode Gratis (Semua Akun)",
          req: "Tanpa billing",
          desc: "Storyboard berdialog + prompt gambar/video per scene + Voice Over 8 suara."
        },
        {
          id: "MODE_B",
          code: "Opsi B",
          label: "Mode AI Image",
          req: "Perlu billing aktif",
          desc: "Semua fitur Opsi A + tombol Generate Gambar AI langsung per scene (gemini-nano-banana-2.1)."
        },
        {
          id: "MODE_C",
          code: "Opsi C",
          label: "Mode Motion Video (.webm)",
          req: "Render Browser",
          desc: "Semua fitur Opsi A/B + rakit gambar (AI atau unggah sendiri), animasi zoom/pan, subtitle, & audio menjadi file video .webm."
        }
      ];

      const MODESTY_MODES = [
        {
          id: "STRICT_FACELESS",
          label: "Ketat Faceless (Syariat)",
          shortLabel: "Faceless",
          desc: "Tanpa wajah, tanpa sosok manusia atau makhluk bernyawa.",
          directive: "STRICTLY FACELESS and aniconic (100% Sharia-compliant): NO human faces, NO human figures, NO silhouettes of people, NO animals or living creatures. Focus on Islamic architecture, nature, objects, light, and geometric shadows.",
          negative: "human face, portrait, person, human figure, silhouette of people, animals, birds, living creatures, text, watermark, low quality"
        },
        {
          id: "MODEST_SILHOUETTE",
          label: "Moderat (Siluet / Belakang)",
          shortLabel: "Moderat",
          desc: "Tanpa detail wajah jelas; boleh punggung atau siluet jauh.",
          directive: "MODEST visual framing: NO visible facial features, NO close-up faces, NO eyes/nose/mouth details. If a human presence appears for storytelling, show ONLY distant silhouette or rear view from behind in modest clothing.",
          negative: "detailed face, front-facing portrait, eyes, close-up human face, revealing clothing, text, watermark, low quality"
        },
        {
          id: "MUSLIM_DRAMATIC",
          label: "Islami Beradab (Hero Syar'i)",
          shortLabel: "Hero Syar'i",
          desc: "Tokoh utama wanita (remaja–nenek) wajib jilbab syar'i; figuran realistis sesuai cerita & dukung Alur Hijrah.",
          directive: "ISLAMIC MODEST DRAMATIC RULE (HERO SYAR'I): Every main/hero female character (from teenager to elderly grandmother) MUST wear a loose modest syar'i hijab/khimar covering hair, neck, and chest with loose abaya/gamis/modest long dress. Supporting/minor background characters or crowd may wear realistic modest everyday Indonesian social clothing fitting the story context (unless marked syar'i in Character DNA or after their Hijrah Arc episode). Male characters dress neatly and modestly. Respectful expressive faces are allowed.",
          negative: "revealing clothing, tight outfit on female hero, uncovered hair on Muslim female hero, nsfw, text, watermark, distorted face, extra limbs, low quality, blurry"
        },
        {
          id: "OPEN_GENERAL",
          label: "Bebas / Umum",
          shortLabel: "Bebas",
          desc: "Boleh menampilkan wajah & karakter untuk konten umum / non-Islami.",
          directive: "General cinematic storytelling framing: expressive characters and faces are allowed when suitable for the scene, kept respectful, well-lit, and tasteful.",
          negative: "text, watermark, signature, distorted face, extra limbs, low quality, blurry, nsfw"
        },
        {
          id: "NETRAL_UMUM",
          label: "Netral Sopan (Edukasi / UMKM)",
          shortLabel: "Netral",
          desc: "Pakaian rapi & sopan inklusif untuk sekolah umum, guru, UMKM & konten keluarga lintas segmen.",
          directive: "Neutral respectful everyday framing: characters wear clean, tidy, modest modern Indonesian clothing suitable for schools, families, or general audiences (no forced religious attire unless requested by the scene or Character DNA). Clear friendly expressive faces allowed.",
          negative: "revealing clothing, inappropriate attire, nsfw, text, watermark, distorted face, extra limbs, low quality, blurry"
        },
        {
          id: "NONE",
          label: "Tanpa Aturan Busana (Alam / ASMR / Diagram)",
          shortLabel: "Alam/Netral",
          desc: "Untuk video alam, ASMR Zero-VO, produk, atau objek tanpa manusia — nol polusi aturan busana.",
          directive: "",
          negative: "human intrusion, crowds, text, watermark, signature, low quality, blurry, flicker"
        }
      ];

      const IMAGE_ENGINES = [
        { id: "CLOUDFLARE_WORKER", label: "CF FLUX.1", badge: "GRATIS", desc: "Cloudflare Worker pribadi (pool rotasi hingga 10 URL)." },
        { id: "GEMINI_API", label: "Gemini", badge: "PRO", desc: "gemini-nano-banana-2.1 (perlu API Key billing aktif)." },
        { id: "GOOGLE_FLOW", label: "Google Flow", badge: "VIDEO AI", desc: "Salin prompt & buka Google Flow untuk video bergerak." }
      ];

      const DURATION_OPTIONS = [
        { minutes: 1, label: "1 Menit", tag: "Shorts / Reels", sceneCount: 6 },
        { minutes: 3, label: "3 Menit", tag: "Video Ringkas", sceneCount: 18 },
        { minutes: 5, label: "5 Menit", tag: "YouTube Standar", sceneCount: 30 },
        { minutes: 10, label: "10 Menit", tag: "Deep Storytelling", sceneCount: 60 },
        { minutes: 15, label: "15 Menit", tag: "Dokumenter Padat", sceneCount: 90 },
        { minutes: 20, label: "20 Menit", tag: "Long-Form Epik", sceneCount: 120 },
        { minutes: 30, label: "30 Menit", tag: "Master Dokumenter", sceneCount: 180 }
      ];

      const VISUAL_STYLES_16 = [
        { id: "cinematic", group: "CINEMA", name: "Sinematik Realistis", icon: "🎬", desc: "Foto-realistis 35mm ala layar lebar, pencahayaan dramatis & bokeh.", bg: "linear-gradient(135deg,#1E293B,#D97706)", suffix: "photorealistic cinematic film still, 35mm lens, shallow depth of field, atmospheric lighting, color graded" },
        { id: "islamic_arch", group: "CINEMA", name: "Arsitektur Islami", icon: "🕌", desc: "Lengkung travertine, cahaya fajar & nuansa masjid tenang.", bg: "linear-gradient(135deg,#0B4232,#10B981)", suffix: "minimalist luxury Islamic architecture photography, warm travertine, arches, natural sunlight shadows" },
        { id: "whiteboard_marker", group: "WHITEBOARD", name: "Whiteboard Spidol", icon: "✍️", desc: "Gambar spidol hitam di papan putih ala VideoScribe & RSA Animate.", bg: "linear-gradient(135deg,#0F766E,#2DD4BF)", suffix: "minimalist 2D black-ink vector doodle icon isolated on 100% solid pure white #FFFFFF background, VideoScribe SVG clipart style, crisp uniform black marker outlines, minimal flat solid spot-color accents only, zero 3D, zero gradients, zero shadows, zero room scenery, wide pure white margins" },
        { id: "blackboard_chalk", group: "WHITEBOARD", name: "Papan Kapur (Doodly)", icon: "🖤", desc: "Sketsa kapur putih & kuning di papan tulis hitam ala Doodly.", bg: "linear-gradient(135deg,#1F2A26,#475569)", suffix: "minimalist flat 2D chalk doodle icon isolated on solid matte dark charcoal-green #1F2A26 blackboard, crisp white and warm yellow chalk outlines, zero 3D, zero photoreal shading, wide empty board margin" },
        { id: "pencil_speedpaint", group: "WHITEBOARD", name: "Sketsa Tangan Pensil", icon: "✏️", desc: "Coretan pensil bertahap di kertas krem (Speedpaint / Draw My Life).", bg: "linear-gradient(135deg,#78716C,#D6D3D1)", suffix: "minimalist 2D graphite pencil line-art doodle isolated on clean warm cream cotton paper, crisp outline strokes, light cross-hatching only, zero 3D shading, wide empty paper margin" },
        { id: "editorial_explainer", group: "WHITEBOARD", name: "Editorial Explainer", icon: "📊", desc: "Motion graphic modern & bersih ala Vox / infografis premium.", bg: "linear-gradient(135deg,#1D4ED8,#38BDF8)", suffix: "modern editorial motion-graphic explainer illustration, crisp flat geometric shapes, high-contrast minimalist palette, clean visual metaphor, magazine infographic aesthetic, ample negative space" },
        { id: "data_storytelling", group: "WHITEBOARD", name: "Data Storytelling", icon: "📈", desc: "Grafik, diagram & alur pensil rapi di kertas krem.", bg: "linear-gradient(135deg,#134E4A,#14B8A6)", suffix: "clean minimalist data storytelling illustration drawn in ink and pencil on warm ivory paper, visual bar charts, timeline arrows and simple comparison icons, no garbled small text" },
        { id: "historical_map", group: "WHITEBOARD", name: "Peta Sejarah & Rute", icon: "🗺️", desc: "Peta kuno perkamen, rute ekspedisi & batas wilayah klasik.", bg: "linear-gradient(135deg,#78350F,#D97706)", suffix: "vintage hand-drawn historical parchment atlas map illustration, sepia ink coastlines, subtle compass rose, glowing travel route arcs, warm museum documentary cartography, no garbled text labels" },
        { id: "stickman_white", group: "CARTOON", name: "Stickman Putih 2D", icon: "🧍", desc: "Animasi edukasi stickman putih bersih di latar gelap.", bg: "linear-gradient(135deg,#334155,#64748B)", suffix: "clean 2D white stickman figure animation style on dark slate background, crisp vector lines" },
        { id: "stickman_cave", group: "CARTOON", name: "Stickman Purba", icon: "🦴", desc: "Coretan purba lucu di kertas perkamen untuk cerita santai.", bg: "linear-gradient(135deg,#78350F,#D97706)", suffix: "hand-drawn prehistoric stickman illustration on warm parchment paper, earthy tones" },
        { id: "flat_cartoon", group: "CARTOON", name: "Kartun Flat 2D", icon: "🎨", desc: "Ilustrasi pastel modern garis tegas bersih untuk edukasi & cerita.", bg: "linear-gradient(135deg,#2563EB,#F472B6)", suffix: "clean modern 2D flat cartoon illustration, soft pastel color palette, crisp uniform dark outlines, friendly expressive characters, minimalist vector storybook style" },
        { id: "wayang_shadow", group: "ART", name: "Wayang Bayangan", icon: "🎭", desc: "Siluet wayang kulit berukir di layar kain bercahaya hangat.", bg: "linear-gradient(135deg,#451A03,#CA8A04)", suffix: "dramatic Indonesian traditional wayang kulit shadow puppetry silhouette illustration on glowing warm amber cotton screen, intricate carved shadows, warm lamp vignette, poetic cultural art" },
        { id: "pencil_sketch", group: "ART", name: "Sketsa Pensil", icon: "📝", desc: "Sketsa grafit detail dengan arsiran halus di kertas krem.", bg: "linear-gradient(135deg,#3F3F46,#A1A1AA)", suffix: "detailed graphite pencil hand-drawn sketch on cream sketchbook paper, cross-hatching shading" },
        { id: "anime_2d", group: "CARTOON", name: "Anime Jepang 2D", icon: "🌸", desc: "Ilustrasi anime 2D kualitas film dengan langit berpendar.", bg: "linear-gradient(135deg,#831843,#F472B6)", suffix: "high quality 2D Japanese anime film style, painted backgrounds, glowing sky, delicate linework" },
        { id: "pixar_3d", group: "CARTOON", name: "Animasi 3D Stylized", icon: "🧸", desc: "Render 3D lembut penuh warna cerah ala film animasi.", bg: "linear-gradient(135deg,#0284C7,#38BDF8)", suffix: "stylized 3D animated movie frame, soft subsurface scattering, warm global illumination" },
        { id: "clay_3d", group: "CARTOON", name: "Clay 3D / Plastisin", icon: "🧱", desc: "Diorama plastisin stop-motion buatan tangan yang unik.", bg: "linear-gradient(135deg,#9A3412,#FB923C)", suffix: "handcrafted stop-motion claymation diorama, soft clay texture, warm studio lighting" },
        { id: "paper_collage", group: "ART", name: "Kolase Kertas", icon: "✂️", desc: "Potongan kertas berlapis ala dokumenter editorial modern.", bg: "linear-gradient(135deg,#475569,#94A3B8)", suffix: "layered papercraft collage art style, torn textured paper edges, editorial documentary look" },
        { id: "watercolor", group: "ART", name: "Cat Air Lembut", icon: "💧", desc: "Sapuan cat air transparan penuh nuansa puitis & damai.", bg: "linear-gradient(135deg,#0E7490,#67E8F9)", suffix: "soft dreamy watercolor painting illustration, translucent washes, gentle poetic mood" },
        { id: "travertine", group: "CINEMA", name: "Editorial Travertine", icon: "🏛️", desc: "Estetika krem travertine mewah, zaitun & cahaya lembut.", bg: "linear-gradient(135deg,#78716C,#D6D3D1)", suffix: "architectural editorial photography, beige travertine stone, olive branches, calm daylight" },
        { id: "mashrabiya", group: "CINEMA", name: "Mashrabiya & Emas", icon: "✨", desc: "Kisi geometris zamrud & emas mewah dengan bayangan artistik.", bg: "linear-gradient(135deg,#065F46,#EAB308)", suffix: "intricate emerald and brushed gold Islamic geometric mashrabiya lattice shadows, luxury minimal" },
        { id: "noir_comic", group: "ART", name: "Komik Noir B&W", icon: "🖤", desc: "Tinta hitam-putih kontras tinggi penuh atmosfer misterius.", bg: "linear-gradient(135deg,#09090B,#52525B)", suffix: "dramatic black and white graphic novel noir illustration, high contrast ink shadows, rain streaks" },
        { id: "macro_diorama", group: "CINEMA", name: "Diorama Miniatur", icon: "🔍", desc: "Fotografi tilt-shift dunia miniatur mungil tajam & hangat.", bg: "linear-gradient(135deg,#365314,#84CC16)", suffix: "tilt-shift macro photography of handcrafted miniature diorama world, crisp focus, dramatic lighting" },
        { id: "oil_painting", group: "ART", name: "Lukisan Minyak", icon: "🖼️", desc: "Sapuan kuas lukisan minyak klasik ala museum & emas.", bg: "linear-gradient(135deg,#713F12,#CA8A04)", suffix: "classic museum oil painting masterpiece, painterly brushstrokes, chiaroscuro golden lighting" },
        { id: "kids_pastel", group: "CARTOON", name: "Buku Anak Pastel", icon: "🌈", desc: "Warna pastel hangat & tekstur gouache ramah anak.", bg: "linear-gradient(135deg,#7E22CE,#C084FC)", suffix: "charming pastel children storybook illustration, soft gouache texture, cozy whimsical mood" }
      ];

      const VIDEO_GENRES = [
        // 16 Niche Utama (Dakwah, Edukasi & Umum)
        { id: "history", name: "Sejarah & Peradaban", badge: "POPULER", desc: "Dokumenter sejarah dunia & Nusantara", icon: "🏛️", group: "CORE", bg: "linear-gradient(135deg,#5C4033,#9C7248)" },
        { id: "mystery", name: "Misteri & Investigasi", badge: "TINGGI RETENSI", desc: "Kasus unik, arsip rahasia & investigasi", icon: "🕵️", group: "CORE", bg: "linear-gradient(135deg,#1F2A44,#3E517A)" },
        { id: "horror", name: "Cerita Horor & Mistis", badge: "VIRAL", desc: "Kisah atmosferik, urban legend & twist", icon: "👻", group: "CORE", bg: "linear-gradient(135deg,#2E1437,#5A2A6B)" },
        { id: "islamic", name: "Kisah Islami & Hikmah", badge: "POPULER", desc: "Teladan sahabat, adab & muhasabah hati", icon: "🕌", group: "CORE", bg: "linear-gradient(135deg,#0B4232,#1B7A58)" },
        { id: "education", name: "Edukasi & Sains", badge: "CERDAS", desc: "Antariksa, fisika & fakta ilmiah", icon: "🔬", group: "CORE", bg: "linear-gradient(135deg,#0E4D64,#2187A8)" },
        { id: "psychology", name: "Psikologi & Self-Dev", badge: "POPULER", desc: "Ketenangan batin & perilaku manusia", icon: "🧠", group: "CORE", bg: "linear-gradient(135deg,#3D348B,#7678ED)" },
        { id: "business", name: "Bisnis & Keuangan", badge: "HIGH RPM", desc: "Studi kasus merek, dagang halal & ekonomi", icon: "💼", group: "CORE", bg: "linear-gradient(135deg,#134E4A,#0F766E)" },
        { id: "health", name: "Kesehatan & Gaya Hidup", badge: "HARIAN", desc: "Nutrisi, tidur sehat & kebugaran", icon: "🌿", group: "CORE", bg: "linear-gradient(135deg,#14532D,#22A06B)" },
        { id: "news", name: "Berita & Geopolitik", badge: "TRENDING", desc: "Analisis kebijakan global & ekonomi dunia", icon: "🌍", group: "CORE", bg: "linear-gradient(135deg,#1E3A8A,#3B82F6)" },
        { id: "biography", name: "Biografi Tokoh Dunia", badge: "INSPIRATIF", desc: "Perjalanan ilmuwan & tokoh berpengaruh", icon: "📜", group: "CORE", bg: "linear-gradient(135deg,#6B4226,#A67346)" },
        { id: "drama", name: "Alur Drama & Dracin", badge: "HIGH RPM", desc: "Drama emosional, intrik & pembalikan nasib", icon: "🎭", group: "CORE", bg: "linear-gradient(135deg,#7C2D12,#C2410C)" },
        { id: "kids", name: "Dongeng & Anak", badge: "RAMAH ANAK", desc: "Fabel lembut penuh pesan moral", icon: "🧸", group: "CORE", bg: "linear-gradient(135deg,#0284C7,#38BDF8)" },
        { id: "culture", name: "Budaya & Nusantara", badge: "NUSANTARA", desc: "Kearifan lokal & sejarah leluhur", icon: "🪕", group: "CORE", bg: "linear-gradient(135deg,#713F12,#CA8A04)" },
        { id: "family", name: "Nilai Kehidupan", badge: "HANGAT", desc: "Refleksi, parenting & keluarga", icon: "🏡", group: "CORE", bg: "linear-gradient(135deg,#9D174D,#DB2777)" },
        { id: "animals", name: "Hewan & Dunia Satwa", badge: "VIRAL", desc: "Fakta unik satwa & kisah menyentuh", icon: "🦁", group: "CORE", bg: "linear-gradient(135deg,#365314,#65A30D)" },
        { id: "sports", name: "Olahraga & Momen Epik", badge: "TRENDING", desc: "Comeback legendaris & perjuangan atlet", icon: "🏆", group: "CORE", bg: "linear-gradient(135deg,#991B1B,#DC2626)" },
        // 19 Genre Drama & Film (Auto Dracin V5.0 List)
        { id: "drama_romance_revenge", name: "Romance Revenge", badge: "DRAMA • HIT", desc: "Pengkhianatan cinta, tekad & kebangkitan elegan", icon: "💔", group: "DRAMA", bg: "linear-gradient(135deg,#881337,#BE123C)" },
        { id: "drama_mafia_romance", name: "Mafia Romance", badge: "DRAMA • HOT", desc: "Dunia kelam penuh bahaya & ikatan perlindungan", icon: "🕶️", group: "DRAMA", bg: "linear-gradient(135deg,#18181B,#52525B)" },
        { id: "drama_cinderella", name: "Cinderella Story", badge: "DRAMA • KLASIK", desc: "Dari keterbatasan menuju panggung kemuliaan", icon: "👑", group: "DRAMA", bg: "linear-gradient(135deg,#854D0E,#EAB308)" },
        { id: "drama_reinkarnasi", name: "Reinkarnasi / Isekai", badge: "DRAMA • FANTASI", desc: "Kesempatan hidup kedua mengubah takdir", icon: "🌀", group: "DRAMA", bg: "linear-gradient(135deg,#4C1D95,#8B5CF6)" },
        { id: "drama_ceo", name: "CEO Arogan Jatuh Cinta", badge: "DRAMA • VIRAL", desc: "Pemimpin dingin luluh oleh ketulusan hati", icon: "🏢", group: "DRAMA", bg: "linear-gradient(135deg,#0F172A,#334155)" },
        { id: "drama_hidden_billionaire", name: "Hidden Billionaire", badge: "DRAMA • HIGH RPM", desc: "Identitas konglomerat tersembunyi hingga akhir", icon: "💎", group: "DRAMA", bg: "linear-gradient(135deg,#064E3B,#10B981)" },
        { id: "drama_fake_marriage", name: "Fake Marriage", badge: "DRAMA • TREND", desc: "Pernikahan kontrak penuh rahasia & ketulusan", icon: "💍", group: "DRAMA", bg: "linear-gradient(135deg,#9A3412,#EA580C)" },
        { id: "drama_enemies_lovers", name: "Enemies to Lovers", badge: "DRAMA • POPULER", desc: "Persaingan tajam berubah saling memahami", icon: "⚔️", group: "DRAMA", bg: "linear-gradient(135deg,#7F1D1D,#EF4444)" },
        { id: "drama_second_chance", name: "Second Chance Romance", badge: "DRAMA • EMOSI", desc: "Pertemuan kembali menyembuhkan luka lama", icon: "🕊️", group: "DRAMA", bg: "linear-gradient(135deg,#1E3A5F,#4F83CC)" },
        { id: "drama_supernatural", name: "Supernatural Romance", badge: "DRAMA • MISTIS", desc: "Takdir lintas alam berbalut misteri", icon: "✨", group: "DRAMA", bg: "linear-gradient(135deg,#312E81,#6366F1)" },
        { id: "drama_intrik_kerajaan", name: "Intrik Kerajaan", badge: "DRAMA • EPIK", desc: "Perebutan takhta, strategi istana & kesetiaan", icon: "🏰", group: "DRAMA", bg: "linear-gradient(135deg,#78350F,#D97706)" },
        { id: "drama_revenge_comeback", name: "Revenge & Comeback", badge: "DRAMA • PUAS", desc: "Bangkit dari titik terendah secara bermartabat", icon: "🔥", group: "DRAMA", bg: "linear-gradient(135deg,#7C2D12,#F97316)" },
        { id: "drama_scifi_dystopia", name: "Sci-Fi Dystopia", badge: "DRAMA • FUTURIS", desc: "Bertahan hidup di masa depan penuh aturan", icon: "🚀", group: "DRAMA", bg: "linear-gradient(135deg,#083344,#06B6D4)" },
        { id: "drama_horror_thriller", name: "Horror Thriller", badge: "DRAMA • TEGANG", desc: "Teror psikologis berlapis rahasia & twist", icon: "🩸", group: "DRAMA", bg: "linear-gradient(135deg,#3B0764,#9333EA)" },
        { id: "drama_cyberpunk", name: "Cyberpunk Romance", badge: "DRAMA • NEON", desc: "Kisah hati di kota neon penuh konspirasi", icon: "🌃", group: "DRAMA", bg: "linear-gradient(135deg,#1D4ED8,#C026D3)" },
        { id: "drama_detektif", name: "Detektif / Misteri", badge: "DRAMA • CERDAS", desc: "Petunjuk, alibi palsu & kasus menegangkan", icon: "🔍", group: "DRAMA", bg: "linear-gradient(135deg,#27272A,#64748B)" },
        { id: "drama_slice_comedy", name: "Slice of Life / Comedy", badge: "DRAMA • HANGAT", desc: "Keseharian lucu, segar & dekat realitas", icon: "😄", group: "DRAMA", bg: "linear-gradient(135deg,#0D9488,#14B8A6)" },
        { id: "drama_medical", name: "Medical Drama", badge: "DRAMA • HARU", desc: "Ruang operasi, dilema etika & harapan", icon: "🏥", group: "DRAMA", bg: "linear-gradient(135deg,#0369A1,#0EA5E9)" },
        { id: "drama_sports_ambition", name: "Sports Ambition", badge: "DRAMA • SEMANGAT", desc: "Latihan keras, rivalitas & ambisi juara", icon: "🥇", group: "DRAMA", bg: "linear-gradient(135deg,#991B1B,#F59E0B)" },

        // 8 Niche Wisata, Relaksasi & Gaya Hidup (v2.11.0)
        { id: "relaxation_meditation", name: "Relaxation & Meditation", badge: "TENANG • LONG", desc: "Visual ambien lembut, napas tenang & hujan damai", icon: "🧘", group: "LIFESTYLE", bg: "linear-gradient(135deg,#0F766E,#5EEAD4)" },
        { id: "natural_exploration", name: "Natural Exploration", badge: "SINEMATIK", desc: "Eksplorasi hutan, gunung, laut & keajaiban alam", icon: "🌲", group: "LIFESTYLE", bg: "linear-gradient(135deg,#14532D,#4ADE80)" },
        { id: "vlog_travelers", name: "Vlog Travelers", badge: "POPULER • VLOG", desc: "Jurnal destinasi unik, budaya lokal & itinerary", icon: "🧳", group: "LIFESTYLE", bg: "linear-gradient(135deg,#0369A1,#38BDF8)" },
        { id: "food_travelers", name: "Food Travelers", badge: "VIRAL • KULINER", desc: "Kuliner jalanan, warung legendaris & cita rasa", icon: "🍜", group: "LIFESTYLE", bg: "linear-gradient(135deg,#B45309,#FBBF24)" },
        { id: "asmr_sleep_stories", name: "ASMR & Sleep Stories", badge: "RETENSI TINGGI", desc: "Cerita malam damai, hujan & pengantar tidur", icon: "🌙", group: "LIFESTYLE", bg: "linear-gradient(135deg,#1E1B4B,#6366F1)" },
        { id: "architecture_luxury", name: "Architecture & Luxury Tour", badge: "HIGH RPM", desc: "Tur masjid ikonik, arsitektur estetik & vila", icon: "🏛️", group: "LIFESTYLE", bg: "linear-gradient(135deg,#44403C,#A8A29E)" },
        { id: "diy_craft_restore", name: "DIY, Craft & Restoration", badge: "MEMUASKAN", desc: "Kerajinan tangan, restorasi & proses kreatif", icon: "🛠️", group: "LIFESTYLE", bg: "linear-gradient(135deg,#7C2D12,#FB923C)" },
        { id: "tech_future_innovation", name: "Tech & Future Innovation", badge: "HIGH RPM • TREND", desc: "Gadget masa depan, robotika, AI & penemuan unik", icon: "🤖", group: "LIFESTYLE", bg: "linear-gradient(135deg,#0C4A6E,#22D3EE)" },

        // 5 Sub-Genre Budaya Jawa Pro (v2.22.0 Beta)
        { id: "jawa_nasihat", name: "Nasihat Jawa & Pitutur Luhur", badge: "JAWA • HIT", desc: "Filosofi Jawa, pepatah, & wejangan Mbah hangat", icon: "🌾", group: "JAWA", bg: "linear-gradient(135deg,#6B4B1A,#C99846)" },
        { id: "jawa_keluarga_desa", name: "Drama Keluarga Desa Jawa", badge: "JAWA • HARU", desc: "Kisah keseharian hangat di rumah joglo & gedhek", icon: "🏡", group: "JAWA", bg: "linear-gradient(135deg,#713F12,#D97706)" },
        { id: "jawa_guyon_maton", name: "Komedi Guyon Maton", badge: "JAWA • VIRAL", desc: "Humor ringan logat Jawa, akrab & sindiran halus", icon: "😄", group: "JAWA", bg: "linear-gradient(135deg,#854D0E,#EAB308)" },
        { id: "jawa_mitologi_misteri", name: "Misteri & Mitologi Jawa", badge: "JAWA • TEGANG", desc: "Legenda malam, pusaka, sejarah & twist beradab", icon: "🕯️", group: "JAWA", bg: "linear-gradient(135deg,#3E2414,#7C2D12)" },
        { id: "jawa_epik_kerajaan", name: "Epik Kerajaan Nusantara", badge: "JAWA • BIOSKOP", desc: "Drama kolosal Majapahit/Mataram skala layar lebar", icon: "👑", group: "JAWA", bg: "linear-gradient(135deg,#451A03,#B45309)" },

        // 4 Sub-Genre Panggung & Siaran Broadcast (v2.27.0 Beta)
        { id: "siaran_podcast_islami", name: "Podcast Islami Multi-Cam", badge: "SIARAN • STUDIO", desc: "Obrolan mendalam Host & tamu, mic boom, ruang hangat & kutipan hikmah", icon: "🎙️", group: "SIARAN", bg: "linear-gradient(135deg,#1E3A8A,#2563EB)" },
        { id: "siaran_ceramah_akbar", name: "Ceramah & Pengajian Akbar", badge: "SIARAN • LIVE", desc: "Ustadz/Ustadzah/Da'i Cilik di Masjid, TV, atau Aula + Videotron & Jamaah", icon: "🕌", group: "SIARAN", bg: "linear-gradient(135deg,#0B4232,#0F766E)" },
        { id: "siaran_standup_comedy", name: "Stand-Up Comedy Santun", badge: "SIARAN • STAGE", desc: "Monolog komedi bersih di panggung spotlight dengan ritme tawa penonton", icon: "🎤", group: "SIARAN", bg: "linear-gradient(135deg,#7C2D12,#EA580C)" },
        { id: "siaran_tv_news", name: "Wawancara TV & Newsroom", badge: "SIARAN • NEWS", desc: "Meja anchor, wawancara resmi, lower-third aman & sisipan B-roll", icon: "📺", group: "SIARAN", bg: "linear-gradient(135deg,#0F172A,#334155)" },

        // 8 Sub-Genre Whiteboard, Scribe, Explainer & Data (v2.60.0)
        { id: "whiteboard_animation", name: "Whiteboard Animation", badge: "BARU • SCRIBE", desc: "Tangan & spidol menggambar di papan putih ala VideoScribe", icon: "✍️", group: "EXPLAINER", bg: "linear-gradient(135deg,#0F766E,#14B8A6)" },
        { id: "scribe_draw_my_life", name: "Scribe & Draw My Life", badge: "BARU • STORY", desc: "Cerita hidup/sejarah digambar pensil bertahap di kertas krem", icon: "✏️", group: "EXPLAINER", bg: "linear-gradient(135deg,#57534E,#A8A29E)" },
        { id: "blackboard_chalk", name: "Papan Kapur (Doodly)", badge: "BARU • CHALK", desc: "Coretan kapur putih & kuning di papan tulis hitam dramatis", icon: "🖤", group: "EXPLAINER", bg: "linear-gradient(135deg,#1F2A26,#475569)" },
        { id: "explainer_concept", name: "Explainer Video (Konsep)", badge: "BARU • EDUKASI", desc: "Sederhanakan topik rumit jadi analogi visual mudah dipahami", icon: "💡", group: "EXPLAINER", bg: "linear-gradient(135deg,#1D4ED8,#38BDF8)" },
        { id: "data_storytelling", name: "Data Storytelling & Grafik", badge: "BARU • HIGH RPM", desc: "Grafik pensil, angka kunci & perbandingan fakta yang memikat", icon: "📊", group: "EXPLAINER", bg: "linear-gradient(135deg,#134E4A,#0D9488)" },
        { id: "history_map", name: "Peta Sejarah & Geografi", badge: "BARU • ATLAS", desc: "Peta kuno perkamen, jalur ekspedisi & perubahan wilayah", icon: "🗺️", group: "EXPLAINER", bg: "linear-gradient(135deg,#78350F,#D97706)" },
        { id: "personal_finance", name: "Keuangan Pribadi & Nabung", badge: "BARU • HIGH RPM", desc: "Tips kelola gaji, bebas utang & rencana masa depan halal", icon: "💰", group: "EXPLAINER", bg: "linear-gradient(135deg,#065F46,#10B981)" },
        { id: "space_astronomy", name: "Luar Angkasa & Astronomi", badge: "BARU • SAINS", desc: "Planet, galaksi, fenomena kosmos & keajaiban ciptaan", icon: "🪐", group: "EXPLAINER", bg: "linear-gradient(135deg,#1E1B4B,#4F46E5)" }
      ];

      const VIDEO_FORMATS = [
        { id: "WHITEBOARD_SCRIBE", icon: "✍️", bg: "linear-gradient(135deg,#0F766E,#14B8A6)", label: "Whiteboard / Scribe Video", desc: "Tangan & pensil/spidol menggambar bertahap di papan/kertas" },
        { id: "EXPLAINER_MOTION", icon: "📊", bg: "linear-gradient(135deg,#1D4ED8,#0EA5E9)", label: "Explainer & Data Motion", desc: "Penjelasan visual grafis, diagram & analogi poin demi poin" },
        { id: "KINETIC_TYPO", icon: "🔤", bg: "linear-gradient(135deg,#7C2D12,#EA580C)", label: "Kinetic Typography", desc: "Kata-kata kunci tegas bergerak mengikuti ritme suara VO" },
        { id: "LIVE_STAGE_SPEECH", icon: "🎤", bg: "linear-gradient(135deg,#1E3A8A,#0F766E)", label: "Orasi / Ceramah Langsung", desc: "Orang pertama langsung ke jamaah/penonton (1 suara terkunci)" },
        { id: "MOVIE_STORYTELLING", icon: "🎥", bg: "linear-gradient(135deg,#0B4232,#1F6E54)", label: "Film Storytelling", desc: "Video bergerak + narator sinematik (bukan dialog 2 orang)" },
        { id: "DIALOGUE", icon: "🗣️", bg: "linear-gradient(135deg,#7C2D12,#D97706)", label: "Video Berdialog", desc: "Multi-karakter & ganti suara otomatis" },
        { id: "CAROUSEL_MOTION", icon: "🎞️", bg: "linear-gradient(135deg,#1E3A8A,#3B82F6)", label: "Video Carousel", desc: "Narasi slide-by-slide bergerak" },
        { id: "PURE_AMBIENT", icon: "🌧️", bg: "linear-gradient(135deg,#1B4332,#40916C)", label: "Pure Ambient / Zero-VO", desc: "Alam, hujan & desa tenang tanpa dialog — ambience & loop mulus" }
      ];

      const IDEA_ANGLES = ["Storytelling", "Kalender Hijriyah", "Bantahan Miskonsepsi", "Muhasabah Harian", "Fiqih Praktis", "Adab & Keluarga"];
      const HIJRI_MOMENTS = ["Muhasabah Jumat", "Ramadhan & Sahur", "10 Hari Dzulhijjah", "Tahun Baru Hijriyah", "Puasa Senin-Kamis", "Maulid & Sirah"];
      const TONES = [
        { id: "HANGAT", label: "Hangat & Empati", desc: "Nada lembut, hangat, merangkul tanpa menghakimi" },
        { id: "TEGAS_ELEGAN", label: "Tegas & Elegan", desc: "Nada tegas beradab, padat makna, berwibawa" },
        { id: "STORYTELLING", label: "Storytelling", desc: "Gaya bercerita dekat keseharian dan emosional" },
        { id: "ILMIAH_RINGAN", label: "Ilmiah Ringan", desc: "Berbasis hikmah dan dalil yang mudah dipahami" },
        { id: "POETIK", label: "Poetik & Teduh", desc: "Kalimat puitis menenangkan hati dan membekas" }
      ];
      const FRAMEWORKS = [
        { id: "PAS", name: "PAS", shortDesc: "Problem - Agitate - Solution" },
        { id: "AIDA", name: "AIDA", shortDesc: "Attention - Interest - Desire - Action" },
        { id: "OPEN_LOOP", name: "Open Loop", shortDesc: "Penasaran di awal, jawaban di akhir" },
        { id: "BAB", name: "BAB", shortDesc: "Before - After - Bridge" },
        { id: "STORY_REFLEKTIF", name: "Storytelling", shortDesc: "Kisah nyata penuh hikmah" },
        { id: "MISKONSEPSI", name: "Mitos vs Fakta", shortDesc: "Luruskan salah paham lembut" },
        { id: "KESALAHAN_UMUM", name: "3 Kesalahan", shortDesc: "Kesalahan umum + solusi" },
        { id: "QA_MUHASABAH", name: "Q&A Muhasabah", shortDesc: "Tanya jawab batin relevan" },
        { id: "SURAT_DIRI", name: "Surat untuk Diri", shortDesc: "Refleksi personal orang pertama" },
        { id: "LISTICLE_AMALAN", name: "Daftar Amalan", shortDesc: "Poin praktis siap diamalkan" },
        { id: "HOOK_KONTRAS", name: "Hook Kontras", shortDesc: "Bandingkan dua kebiasaan" },
        { id: "DALIL_APLIKASI", name: "Dalil & Aksi", shortDesc: "Prinsip syariat ke langkah nyata" },
        { id: "TIMELINE_HIJRIYAH", name: "Momentum Hijriyah", shortDesc: "Kaitkan waktu istimewa" },
        { id: "DOA_MAKNA", name: "Bedah Doa", shortDesc: "Makna lembut doa pilihan" },
        { id: "RINGKASAN_KAJIAN", name: "Intisari Ilmu", shortDesc: "Rangkum pesan besar jadi slide" }
      ];
      const VISUAL_PRESETS = [
        "Bukit pasir tenang saat fajar",
        "Lengkungan masjid bermandikan cahaya",
        "Jurnal terbuka & teh hangat",
        "Bayangan kisi mashrabiya di dinding",
        "Lentera kuningan di beranda senja"
      ];
      const VISUAL_STYLES = ["Arsitektur Islami", "Flat Lay Jurnal & Teh", "Lanskap Alam Tenang", "Geometri Mashrabiya", "Lentera Senja Minimalis", "Editorial Travertine"];
      const ASPECT_RATIOS = [
        { id: "9:16", label: "Reels", w: 720, h: 1280 },
        { id: "4:5", label: "Carousel", w: 864, h: 1080 },
        { id: "1:1", label: "Feed", w: 1080, h: 1080 },
        { id: "16:9", label: "YouTube", w: 1280, h: 720 }
      ];
      const LIGHTING_MOODS = ["Golden Hour Hangat", "Fajar Lembut Berkabut", "Bayangan Kisi Siang", "Senja Tenang Emerald", "Cahaya Lentera Malam"];

      const VOICE_PERSONAS = [
        // 15 Male Voices
        { id: "Charon", name: "Charon", gender: "MALE", genderLabel: "Pria", desc: "Tenang, informatif & berwibawa untuk dokumenter/muhasabah" },
        { id: "Orus", name: "Orus", gender: "MALE", genderLabel: "Pria", desc: "Tegas, jelas & mantap untuk sejarah/edukasi" },
        { id: "Fenrir", name: "Fenrir", gender: "MALE", genderLabel: "Pria", desc: "Hangat, bersemangat & dramatis untuk motivasi" },
        { id: "Puck", name: "Puck", gender: "MALE", genderLabel: "Pria", desc: "Ringan, ceria & akrab untuk Reels/Shorts" },
        { id: "Enceladus", name: "Enceladus", gender: "MALE", genderLabel: "Pria", desc: "Lembut & berbisik tenang untuk misteri/malam" },
        { id: "Iapetus", name: "Iapetus", gender: "MALE", genderLabel: "Pria", desc: "Jernih & artikulatif untuk sains/berita" },
        { id: "Umbriel", name: "Umbriel", gender: "MALE", genderLabel: "Pria", desc: "Santai & natural untuk storytelling" },
        { id: "Algieba", name: "Algieba", gender: "MALE", genderLabel: "Pria", desc: "Halus & elegan untuk bisnis/biografi" },
        { id: "Algenib", name: "Algenib", gender: "MALE", genderLabel: "Pria", desc: "Berat & serak sinematik untuk horor/epos" },
        { id: "Rasalgethi", name: "Rasalgethi", gender: "MALE", genderLabel: "Pria", desc: "Informatif & meyakinkan untuk ulasan" },
        { id: "Alnilam", name: "Alnilam", gender: "MALE", genderLabel: "Pria", desc: "Kuat & mantap untuk kutipan besar" },
        { id: "Schedar", name: "Schedar", gender: "MALE", genderLabel: "Pria", desc: "Stabil & seimbang untuk narator utama" },
        { id: "Achird", name: "Achird", gender: "MALE", genderLabel: "Pria", desc: "Ramah & hangat untuk keluarga/anak" },
        { id: "Zubenelgenubi", name: "Zubenelgenubi", gender: "MALE", genderLabel: "Pria", desc: "Kasual untuk dialog tokoh muda" },
        { id: "Sadaltager", name: "Sadaltager", gender: "MALE", genderLabel: "Pria", desc: "Berwawasan & bijak untuk guru/mentor" },
        // 15 Female Voices
        { id: "Aoede", name: "Aoede", gender: "FEMALE", genderLabel: "Wanita", desc: "Lembut, sejuk & natural untuk refleksi" },
        { id: "Kore", name: "Kore", gender: "FEMALE", genderLabel: "Wanita", desc: "Tegas, jernih & meyakinkan untuk kajian" },
        { id: "Zephyr", name: "Zephyr", gender: "FEMALE", genderLabel: "Wanita", desc: "Cerah & hangat untuk storytelling" },
        { id: "Leda", name: "Leda", gender: "FEMALE", genderLabel: "Wanita", desc: "Muda, anggun & hidup untuk dongeng/dialog" },
        { id: "Callirrhoe", name: "Callirrhoe", gender: "FEMALE", genderLabel: "Wanita", desc: "Santai & mengalir untuk vlog/carousel" },
        { id: "Autonoe", name: "Autonoe", gender: "FEMALE", genderLabel: "Wanita", desc: "Terang & optimis untuk motivasi pagi" },
        { id: "Despina", name: "Despina", gender: "FEMALE", genderLabel: "Wanita", desc: "Halus & menenangkan untuk narasi puitis" },
        { id: "Erinome", name: "Erinome", gender: "FEMALE", genderLabel: "Wanita", desc: "Sangat jernih untuk berita/fakta" },
        { id: "Laomedeia", name: "Laomedeia", gender: "FEMALE", genderLabel: "Wanita", desc: "Ceria & ekspresif untuk konten viral" },
        { id: "Achernar", name: "Achernar", gender: "FEMALE", genderLabel: "Wanita", desc: "Lembut & pelan untuk doa/muhasabah malam" },
        { id: "Gacrux", name: "Gacrux", gender: "FEMALE", genderLabel: "Wanita", desc: "Dewasa & bijaksana untuk tokoh ibu/mentor" },
        { id: "Pulcherrima", name: "Pulcherrima", gender: "FEMALE", genderLabel: "Wanita", desc: "Percaya diri & tegas untuk presentasi" },
        { id: "Vindemiatrix", name: "Vindemiatrix", gender: "FEMALE", genderLabel: "Wanita", desc: "Empatik & penuh kasih untuk kisah keluarga" },
        { id: "Sadachbia", name: "Sadachbia", gender: "FEMALE", genderLabel: "Wanita", desc: "Lincah & ekspresif untuk drama/komedi" },
        { id: "Sulafat", name: "Sulafat", gender: "FEMALE", genderLabel: "Wanita", desc: "Hangat & dalam untuk storytelling emosional" }
      ];
      const VOICE_LANGUAGES = [
        { code: "id-ID", label: "Indonesia", shortCode: "ID" },
        { code: "en-US", label: "English", shortCode: "EN" },
        { code: "zh-CN", label: "中文 (Mandarin)", shortCode: "ZH" },
        { code: "ja-JP", label: "日本語 (Jepang)", shortCode: "JP" },
        { code: "su-ID", label: "Basa Sunda", shortCode: "SU" },
        { code: "jv-ID", label: "Basa Jawa", shortCode: "JV" },
        { code: "hi-IN", label: "हिन्दी (India)", shortCode: "HI" },
        { code: "ru-RU", label: "Русский (Rusia)", shortCode: "RU" },
        { code: "ar-EG", label: "العربية (Arab)", shortCode: "AR" },
        { code: "ms-MY", label: "Melayu (Malaysia)", shortCode: "MY" },
        { code: "ms-ID", label: "Campuran Melayu & ID", shortCode: "MS+ID" }
      ];
      const DRAMA_GENRE_META = [
        { name: "Otomatis AI", icon: "✨", desc: "AI memilih genre drama paling cocok otomatis dari premis Anda.", bg: "linear-gradient(135deg,#0B4232,#10B981)" },
        { name: "Romance Revenge", icon: "💔", desc: "Balas dendam cinta dikhianati menuju kebangkitan harga diri.", bg: "linear-gradient(135deg,#881337,#E11D48)" },
        { name: "Mafia Romance", icon: "🕶️", desc: "Romansa berbahaya di dunia bayangan penuh kesetiaan & intrik.", bg: "linear-gradient(135deg,#18181B,#52525B)" },
        { name: "Cinderella Story", icon: "👑", desc: "Dari diremehkan hingga bersinar & menemukan takdir mulia.", bg: "linear-gradient(135deg,#9D174D,#F472B6)" },
        { name: "Reinkarnasi / Isekai", icon: "🌀", desc: "Terlahir kembali di dunia baru membawa ingatan masa lalu.", bg: "linear-gradient(135deg,#4C1D95,#8B5CF6)" },
        { name: "CEO Arogan Jatuh Cinta", icon: "🏢", desc: "Atasan dingin & tegas yang hatinya luluh oleh ketulusan.", bg: "linear-gradient(135deg,#1E3A8A,#3B82F6)" },
        { name: "Hidden Billionaire", icon: "💎", desc: "Miliarder menyamar sederhana, menguji siapa yang tulus.", bg: "linear-gradient(135deg,#78350F,#F59E0B)" },
        { name: "Fake Marriage", icon: "💍", desc: "Pernikahan kontrak yang perlahan berubah jadi cinta sejati.", bg: "linear-gradient(135deg,#9A3412,#FB923C)" },
        { name: "Enemies to Lovers", icon: "⚔️", desc: "Dua rival keras kepala yang berbenturan lalu saling jatuh cinta.", bg: "linear-gradient(135deg,#7F1D1D,#DC2626)" },
        { name: "Second Chance Romance", icon: "🕰️", desc: "Kesempatan kedua memperbaiki luka lama di waktu tepat.", bg: "linear-gradient(135deg,#134E4A,#14B8A6)" },
        { name: "Supernatural Romance", icon: "🌙", desc: "Cinta lintas batas dunia gaib, misteri takdir & keajaiban.", bg: "linear-gradient(135deg,#312E81,#6366F1)" },
        { name: "Intrik Kerajaan", icon: "🏯", desc: "Perebutan takhta, strategi istana & pengorbanan bangsawan.", bg: "linear-gradient(135deg,#713F12,#EAB308)" },
        { name: "Revenge & Comeback", icon: "🔥", desc: "Dijatuhkan ke titik terendah lalu bangkit membalik keadaan.", bg: "linear-gradient(135deg,#7C2D12,#EA580C)" },
        { name: "Sci-Fi Dystopia", icon: "🚀", desc: "Masa depan futuristik penuh konflik kemanusiaan & teknologi.", bg: "linear-gradient(135deg,#0C4A6E,#06B6D4)" },
        { name: "Horror Thriller", icon: "😱", desc: "Ketegangan misterius, atmosfer mencekam & plot twist tajam.", bg: "linear-gradient(135deg,#2E1065,#7E22CE)" },
        { name: "Cyberpunk Romance", icon: "🌃", desc: "Cinta di kota neon penuh AI, korporasi & perlawanan.", bg: "linear-gradient(135deg,#581C87,#EC4899)" },
        { name: "Detektif / Misteri", icon: "🕵️", desc: "Investigasi teka-teki rumit, alibi rahasia & pengungkapan fakta.", bg: "linear-gradient(135deg,#1E293B,#475569)" },
        { name: "Slice of Life / Comedy", icon: "😄", desc: "Kehidupan sehari-hari hangat, jenaka, ringan & dekat di hati.", bg: "linear-gradient(135deg,#14532D,#22C55E)" },
        { name: "Medical Drama", icon: "🏥", desc: "Perjuangan dokter menyelamatkan nyawa & dilema kemanusiaan.", bg: "linear-gradient(135deg,#0F766E,#2DD4BF)" },
        { name: "Sports Ambition", icon: "🏆", desc: "Keringat latihan, rivalitas sportif & comeback juara legendaris.", bg: "linear-gradient(135deg,#991B1B,#F97316)" }
      ];
      const DRAMA_GENRES = DRAMA_GENRE_META.map(x => x.name);
      const VOICE_STYLES = [
        "Tenang & Merenung",
        "Hangat & Bercerita",
        "Tegas & Berwibawa",
        "Semangat & Menginspirasi",
        "Santai & Komedi Natural",
        "Dialog Hangat Sehari-hari",
        "Lincah, Celetukan & Ekspresif"
      ];
      const VOICE_SAMPLES = [
        { label: "Muhasabah singkat", text: "Terkadang hati kita bukan lelah karena pekerjaan, melainkan karena terlalu banyak memikul sesuatu yang seharusnya kita titipkan kepada Allah." },
        { label: "Pengingat Jumat", text: "Jangan lupa bershalawat hari ini. Semoga setiap langkah kecil kita diberkahi, dilapangkan rezekinya, dan diberi ketenangan hati." },
        { label: "English reminder", text: "Peace does not come when life becomes easy. It begins the moment your heart remembers who is always in control." }
      ];

      const DEFAULT_BRAND = {
        studioName: "TKS Studio",
        accountHandle: "@tksstudio.id",
        tagline: "Pengingat harian yang menenangkan hati",
        defaultTone: "HANGAT",
        defaultCta: "Simpan & bagikan jika bermanfaat. Follow untuk pengingat harian lainnya."
      };


  window.TKS_CONSTANTS = Object.freeze({
    APP_VERSION,
    IS_BETA_CHANNEL,
    MAX_API_KEYS,
    GOOGLE_FLOW_URL,
    SUPPORTED_MODELS,
    TTS_MODEL,
    IMAGE_MODEL,
    CF_FLUX_MODELS,
    CF_WORKER_TEMPLATE,
    GROQ_PROXY_WORKER_TEMPLATE,
    STORAGE_KEYS,
    SUBTITLE_PRESETS,
    CAMERA_MOTIONS,
    PARTICLE_EFFECTS,
    COLOR_FILTERS,
    WATERMARK_POSITIONS,
    DEFAULT_VIDEO_RENDER_OPTS,
    JAWA_DIALECTS,
    JAWA_AMBIENCES,
    JAWA_ERAS,
    DEFAULT_JAWA_PRO,
    DEFAULT_VIRAL_CREATOR,
    NATURE_LOOP_PLANS,
    SOUNDSCAPE_LAYERS,
    NATURE_THEMES,
    PRODUCTION_HOUSES,
    BROADCAST_MODES,
    SPEAKER_TYPES,
    STAGE_VENUES,
    AUDIENCE_REACTIONS,
    PH_STYLE_PRESETS,
    DEFAULT_BROADCAST_STUDIO,
    DEFAULT_NATURE_STUDIO,
    WHITEBOARD_THEMES,
    WHITEBOARD_TOOLS,
    WHITEBOARD_HAND_STYLES,
    DEFAULT_WHITEBOARD_STUDIO,
    DEFAULT_CUSTOM_SLOTS,
    DEFAULT_TEXT_FALLBACK,
    DIRECTOR_PROFILES,
    BRAND_PROFILES_DEFAULT,
    DT_MANDATORY_NEGATIVE,
    DT_HERO_BIBLE_10,
    DT_SET_BIBLE_7,
    DT_SEED_EPISODES,
    NJ_V2_GROUPS,
    NJ_V2_TAG_STYLES,
    NJ_V2_SEED_COMPACT,
    CHANGELOG,
    STUDIO_MODES,
    MODESTY_MODES,
    IMAGE_ENGINES,
    DURATION_OPTIONS,
    VISUAL_STYLES_16,
    VIDEO_GENRES,
    VIDEO_FORMATS,
    IDEA_ANGLES,
    HIJRI_MOMENTS,
    TONES,
    FRAMEWORKS,
    VISUAL_PRESETS,
    VISUAL_STYLES,
    ASPECT_RATIOS,
    LIGHTING_MOODS,
    VOICE_PERSONAS,
    VOICE_LANGUAGES,
    DRAMA_GENRE_META,
    DRAMA_GENRES,
    VOICE_STYLES,
    VOICE_SAMPLES,
    DEFAULT_BRAND
  });
})();
