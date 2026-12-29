# Software Architecture Document (SAD) — TKS Studio Beta

**Versi Dokumen:** `1.0.0` (Desain Target **`beta v2.52.0`** dari baseline `v2.51.1`)  
**Tanggal:** 2026-12-28  
**Referensi SRS:** `docs/SRS.md` (`APPROVED`)  
**Mode Produk:** **BYOK** (*Bring Your Own Key* — PWA statis tanpa server backend)  
**Status Dokumen:** `WAITING FOR USER APPROVAL (CHECKPOINT 2)`

---

## 1. Pilihan Technology Stack & Alasan Teknis
- **Runtime:** Pure HTML5, CSS3, dan Vanilla JavaScript (zero-build static PWA) — tetap selaras dengan arsitektur `/beta/` saat ini agar dapat dibuka/di-hosting langsung tanpa bundler tambahan, dengan waktu muat ringan dan kompatibel penuh dengan Service Worker (`sw.js`).
- **Penyimpanan Klien:**
  - `localStorage` (`36` kunci `dakwah_studio_*`) untuk preferensi, preset, API key BYOK, dan metadata ringan.
  - `IndexedDB` (`tks_studio_beta_db` v1, store `kv` & `media`) untuk workspace aktif, storyboard episode, dan blob media.
  - Google Drive API (opsional, OAuth klien) untuk backup/restore pribadi pengguna.
- **Integrasi AI & Eksternal (HTTPS):** Gemini API (`generativelanguage.googleapis.com`), Cloudflare Workers/API (`api.cloudflare.com` / worker custom HTTPS), provider teks fallback opsional (`api.groq.com`, `api.cerebras.ai`, `api.sambanova.ai`, `openrouter.ai`), referensi edukasi/dalil (`equran.id`, `hadeethenc.com`, `commons.wikimedia.org`), Google Fonts (`fonts.googleapis.com`, `fonts.gstatic.com`), dan encoder video browser **`mediabunny@1.66.8`** (`cdn.jsdelivr.net`, dipin versi).
- **Verifikasi Otomatis Lokal:** `node --check` (validasi sintaks JS), skrip uji unit/regresi Node.js (preset diff, Stand-Up solo mode, validator URL HTTPS, `safeSetStorage`), dan pemindai keamanan statis.

---

## 2. Arsitektur Modular Bertahap (Menutup `ARCH-01` & `ARCH-02`)

Karena `/beta/` berjalan tanpa bundler dan tanpa browser GUI interaktif di container ini, pemecahan *big-bang* menjadi puluhan ES module sekaligus berisiko regresi tinggi. Oleh karena itu diterapkan **Modularisasi Bertahap Aman (Phase A di Checkpoint 4)**:

```text
beta/
├── index.html              # Markup semantik ramping + CSP + SEO meta (tanpa inline CSS/JS besar)
├── manifest.json           # Metadata PWA (theme_color diselaraskan dengan index.html)
├── sw.js                   # Service Worker berversi + logging error cache + APP_SHELL lengkap
├── versions.json           # Metadata channel Beta & pointer Stabil (v2.21.0 beku)
├── css/
│   └── app.css             # Ekstrak dari <style> L12–L942 + :focus-visible + prefers-reduced-motion
└── js/
    ├── storage-safe.js     # Wrapper safeSetStorage/safeGetStorage/safeRemoveStorage (Quota/Private-mode safe)
    ├── constants.js        # Katalog murni & konstanta data (hanya data statis tanpa closure UI)
    └── app.js              # Logika inti, renderer UI, pipeline AI & integrasi (dicek dengan node --check)
```

- **Keuntungan utama Phase A:**
  1. Memisahkan **Presentation (`index.html`, `css/app.css`)**, **Static Data (`js/constants.js`)**, **Storage Infrastructure (`js/storage-safe.js`)**, dan **Application Logic (`js/app.js`)**.
  2. Menghapus kebutuhan `'unsafe-inline'` pada `script-src` di **Content-Security-Policy** (`SEC-02`).
  3. Memungkinkan pengecekan sintaks cepat via `node --check beta/js/*.js`.
- **Kopling global (`ARCH-02`):** Seluruh `65` referensi `window.__*` didokumentasikan dan konsolidasi awal dilakukan melalui namespace tunggal `window.TKS_APP` *(dengan alias sementara untuk kompatibilitas mundur jika diperlukan, sehingga tidak memutus perilaku runtime)*.
- **Phase B (Rencana Masa Depan — di luar rilis ini):** Pemecahan lanjutan `js/app.js` ke folder `api/`, `features/`, dan `ui/` ES modules dilakukan setelah uji browser E2E nyata memvalidasi Phase A.

---

## 3. Arsitektur Keamanan BYOK (Menutup `SEC-01` s.d. `SEC-05`)

1. **`SEC-01` — Pin Versi Modul `mediabunny`:**
   - Ganti URL dinamis unpinned di `loadMediabunnyModule()` menjadi versi terkunci:
     - Primer: `https://cdn.jsdelivr.net/npm/mediabunny@1.66.8/dist/bundles/mediabunny.min.mjs`
     - Fallback: `https://cdn.jsdelivr.net/npm/mediabunny@1.66.8/+esm`
   - Validasi export wajib (`Output`, `Mp4OutputFormat`, `CanvasSource`, `BufferTarget`) dipertahankan, dengan pesan error jelas jika CDN gagal / offline (pengguna diarahkan ke fallback `.webm` bila tersedia).
   - *Catatan:* `import()` dinamis tidak mendukung atribut HTML `integrity=` secara langsung; mitigasi lanjutan (self-host file bundle di `beta/vendor/`) dicatat untuk evaluasi berikutnya bila dibutuhkan.
2. **`SEC-02` — Content-Security-Policy (Meta Tag Ketat yang Kompatibel BYOK):**
   - Setelah JS & CSS diekstrak ke file eksternal, terapkan di `<head>` `beta/index.html`:
     - `default-src 'self'`
     - `script-src 'self' https://cdn.jsdelivr.net` *(tanpa `'unsafe-inline'` dan tanpa `'unsafe-eval'`)*
     - `style-src 'self' 'unsafe-inline' https://fonts.googleapis.com` *(izinkan inline style atribut dinamis yang masih dipakai `el()`, sambil tetap membatasi sumber stylesheet luar)*
     - `font-src 'self' https://fonts.gstatic.com data:`
     - `img-src 'self' data: blob: https:` *(gambar hasil AI, thumbnail Wikimedia, avatar Google)*
     - `media-src 'self' data: blob: https:` *(audio WAV TTS & video hasil render)*
     - `connect-src 'self' https: http://localhost:* http://127.0.0.1:* blob: data:` *(mendukung API AI resmi sekaligus URL Cloudflare Worker custom milik pengguna BYOK)*
     - `worker-src 'self' blob:`
     - `object-src 'none'`
     - `base-uri 'self'`
   - *Catatan:* `frame-ancestors` tidak berlaku pada tag `<meta>` (hanya efektif di header HTTP server hosting); dicatat di panduan deployment Checkpoint 6.
3. **`SEC-03` — Tata Kelola Kredensial BYOK:**
   - Tetap di sisi klien (tidak ada server penampung). Tidak boleh ada logging nilai API key ke diagnostik/console.
4. **`SEC-04` — Pembersihan Eksposur ID Proyek & Penegasan Status Lisensi:**
   - Ubah tombol `↗ Google Cloud` (`L19853`) agar membuka URL netral `https://console.cloud.google.com/apis/credentials` (tanpa parameter `project=gen-lang-client-0483751929`).
   - Pastikan `licenseGateEnabled` tetap `false` disertai komentar eksplisit bahwa ini hanya mode dev lokal, bukan DRM/kontrol akses komersial.
5. **`SEC-05` — Validasi URL Worker/Proxy Custom (`formatCfEntryLine`):**
   - Wajibkan `https://`. Izinkan `http://` **hanya** untuk host pengembangan lokal (`localhost`, `127.0.0.1`, `[::1]`) melalui parsing `new URL(u)` yang aman (`try/catch`).

---

## 4. Arsitektur Reliabilitas Storage & Error Handling (`QA-02`, `QA-04`)

- **Helper Baru (`beta/js/storage-safe.js`):**
  - `safeSetStorage(key, value)` — membungkus `localStorage.setItem` dalam `try/catch`, mengembalikan boolean `true/false`, memanggil logger diagnostik opsional (`onWarn`), dan memicu toast kuota penuh hanya untuk `QuotaExceededError`.
  - `safeGetStorage(key, fallback = null)` & `safeRemoveStorage(key)` — tahan terhadap `SecurityError` saat mode privat ketat / cookie diblokir.
- **Migrasi:** Seluruh pemanggilan `localStorage.setItem` langsung di luar `saveJson()` dialihkan ke `safeSetStorage()`.
- **Audit `catch {}` (`QA-02`) & `sw.js`:**
  - Blok `catch {}` kritis (IndexedDB `L6341`, blob media `L6441`, dan `cache.addAll` / `cache.put` di `beta/sw.js`) diubah agar mencatat peringatan diagnostik non-mengganggu (tidak mematikan fallback offline).
  - Blok `catch {}` kecil yang murni probing UI (mis. `focus()`, `URL` probe) tetap aman dan diberi alasan singkat bila relevan.

---

## 5. Arsitektur Aliran Data (BYOK)

```text
[Pengguna / UI: index.html + app.css]
        │
        ▼
[State & Preset Engine: app.js + constants.js]
        │
        ├──► [Penyimpanan Lokal: storage-safe.js → localStorage (36 kunci) + IndexedDB (kv, media)]
        ├──► [API AI / Referensi (HTTPS + AbortController): Gemini / CF Worker / Fallback / eQuran / HadeethEnc]
        ├──► [Encoder Video Lokal: mediabunny@1.66.8 (WebCodecs MP4) / Fallback .webm]
        └──► [Backup Opsional: Google Drive OAuth (klien pribadi)]
```

---

## 6. Strategi Backup, Rollback & Deployment (§13)

1. **Pra-Eksekusi (Checkpoint 4):** Buat salinan penuh **`beta/index.html`, `beta/sw.js`, `beta/manifest.json`, `beta/versions.json`** ke folder `backups/beta-v2.51.1/` sebelum file apa pun diubah.
2. **Isolasi Channel:** `/web/` (`v2.21.0`) tidak diubah (hanya pointer versi `beta` di `/web/versions.json` diperbarui setelah verifikasi sukses).
3. **Cache Busting PWA:** Naikkan versi beta ke **`v2.52.0`** dan nama cache `beta/sw.js` ke `tks-studio-beta-v2-52-0` dengan `APP_SHELL` mencakup semua file CSS/JS baru.
4. **Prosedur Rollback (Jika Terjadi Kegagalan):** Salin kembali isi `backups/beta-v2.51.1/` ke `beta/`, hapus file `beta/css/` & `beta/js/` hasil ekstraksi baru, dan verifikasi ulang dengan skrip cek sintaks.

---

**Status: `WAITING FOR USER APPROVAL` — CHECKPOINT 2 (SAD)**
