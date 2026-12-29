# Software Requirement Specification (SRS) — TKS Studio Beta

**Versi Dokumen:** `1.0.0` (Baseline untuk **`beta v2.51.1`**)  
**Tanggal:** 2026-12-28  
**Mode Produk:** **Alat Pribadi / Kreator BYOK** (*Bring Your Own Key* — statis PWA tanpa server backend)  
**Kategori Aplikasi (V2.0 §4):** `A. Web Application (PWA)` + `E. AI Application`  
**Status Dokumen:** `WAITING FOR USER APPROVAL (CHECKPOINT 1)`

---

## 1. Tujuan Aplikasi & Batas Ruang Lingkup
TKS Studio Beta adalah **studio produksi konten video, narasi, prompt visual, dan suara (Voice Over) berbasis AI** yang berjalan langsung di browser sebagai Progressive Web App (PWA) statis dengan model **BYOK** (pengguna memakai API key sendiri).

### Batas Ruang Lingkup (Terkunci)
- **Dalam ruang lingkup:** Channel **`/beta/`** (saat ini `v2.51.1`, `beta/index.html`, `beta/sw.js`, `beta/manifest.json`, `beta/versions.json`).
- **Di luar ruang lingkup (BEKU — dilarang diubah):**
  - Channel produksi stabil **`/web/`** (`v2.21.0`).
  - Proyek Native Android (`v2.13.0`).
  - Backend server multi-pengguna, billing/langganan SaaS, dan autentikasi server-side *(di luar jalur BYOK yang disetujui)*.
- **Aturan preservasi fitur:** Seluruh fitur yang sudah berjalan dan alur UI urutan 1–12 yang sudah disetujui **wajib dipertahankan** tanpa penghapusan diam-diam.

---

## 2. Target Pengguna
1. **Pemilik Program & Kreator Konten Solo / Tim Kecil** (Dakwah, Edukasi & Sekolah, UMKM & Affiliate UGC, Drama/Dracin, Jawa NJ, Alam/ASMR, Siaran/Podcast/Stand-Up Comedy) yang mengelola API key Gemini / Cloudflare Workers / provider fallback milik sendiri.
2. **Pengguna Non-Teknis** yang membutuhkan preset rumah produksi otomatis 1-klik, tetapi tetap ingin bereksperimen dengan pengaturan custom secara transparan.

---

## 3. Daftar Kebutuhan Fungsional (FR) — Terpetakan ke Fitur Aktual

| ID | Modul / Tab | Kebutuhan Fungsional | Bukti Status di `v2.51.1` |
| :--- | :--- | :--- | :--- |
| **FR-01** | Navigasi Utama (5 Tab) | Menyediakan 5 tab utama: `idea` (Ide), `script` (Narasi), `visual` (Studio Video & Prompt Tunggal), `voice` (Voice Over Studio), dan `library` (Pustaka). | Terpasang (`data-tab` + `viewVideoStudio` / `viewSinglePrompt`). |
| **FR-02** | Ide & Sudut Pandang | Menghasilkan ide konten, 3 Angle Ide dengan hook 10 detik, serta integrasi verifikasi sumber dalil/edukasi eksternal bila aktif (`equran.id`, `hadeethenc.com`, `commons.wikimedia.org`). | Terpasang (perlu verifikasi E2E). |
| **FR-03** | Copywriter Narasi & Teleprompter | Menyusun naskah/narasi terstruktur, mengirim 1-klik ke tab Suara, dan menyediakan Teleprompter & Cue Card offline. | Terpasang. |
| **FR-04** | Rumah Produksi & Preset Otomatis | Menyediakan **8 Preset Rumah Produksi** (`DAKWAH`, `JAWA`, `DRAMA`, `VIRAL`, `NATURE`, `SIARAN`, `EDUKASI`, `UMKM`) yang menerapkan default cerdas tetapi tetap menampilkan seluruh opsi custom, indikator perbedaan Preset vs Custom (`getPresetDiffFlags()`), dan tombol 1-klik `Reset ke Default Preset`. | Terpasang di `v2.51.0`. |
| **FR-05** | Katalog Produksi Video | Menyediakan **52 Niche/Genre** (`VIDEO_GENRES`), **16 Gaya Visual** (`VISUAL_STYLES_16`), **12 Profil Sutradara** (`DIRECTOR_PROFILES`), **20 Genre Drama** (`DRAMA_GENRE_META`), Mode Tunggal / Berseri (`Series Bible`) / Auto-Dracin, dan pengaturan durasi & rasio (`9:16`, `4:5`, `1:1`, `16:9`). | Terpasang. |
| **FR-06** | Modul Spesifik Collapsible | Menyediakan modul lipat `Edukasi & Sekolah` (`eduPackBox`) dan `UMKM & Affiliate` (`umkmPackBox`) yang tetap terhubung ke alur utama. | Terpasang di `v2.51.0`. |
| **FR-07** | Panggung & Siaran Studio | Menyediakan format `Podcast Islami`, `Ceramah Islami`, `Stand-Up Comedy`, `Wawancara TV/News`, `Talkshow/Panel`, `Keynote/MC`, **6 gaya PH** (`PH_STYLE_PRESETS`), dan aturan `soloOnly` (Stand-Up, Ceramah, Keynote mengunci 1 talent tunggal) beserta detektor bentrok otomatis. | Terpasang & diperbaiki di `v2.51.1`. |
| **FR-08** | Studio Kunci DNA & Toggle Modesty | Mengelola referensi karakter/wardrobe konsisten (`characterDna`), riwayat impor, lembar 4-sudut, serta mode *Faceless / Moderat / Bebas*. | Terpasang. |
| **FR-09** | Engine Gambar & Video | Mendukung **3 jalur gambar**: Cloudflare Workers `FLUX.1` (pool hingga 10 akun/worker), Gemini Image API, dan handoff **Google Flow**, serta ekspor video client-side (`mediabunny` MP4 WebCodecs / fallback `.webm`). | Terpasang (`SEC-01`: pin versi `mediabunny` wajib diperbaiki). |
| **FR-10** | Voice Over Studio | Mendukung **30 suara** (`VOICE_PERSONAS`), berbagai bahasa (`VOICE_LANGUAGES`), gaya bicara tambahan, multi-voice stitcher `.wav`, dan antrean batch RPM-safe. | Terpasang. |
| **FR-11** | Multi-Provider AI & Key Pool | Mendukung pool hingga **10 Gemini API Key** (`gemini-3.5-flash-lite`, `gemini-4-hydrogen`, `gemini-3.8-flash`), rotasi otomatis, smart retry, cooldown per model, fallback provider opsional, dan `System Log & Diagnostic`. | Terpasang. |
| **FR-12** | Penyimpanan Lokal & Backup Drive | Menyimpan **36 kunci** `localStorage` (`dakwah_studio_*`), **1 database IndexedDB** (`tks_studio_beta_db` v1 dengan store `kv` & `media`), Trash/Undo, serta sinkronisasi Google Drive opsional lewat OAuth klien. | Terpasang (`QA-04`: `safeSetStorage` perlu dirapikan). |
| **FR-13** | PWA Offline & Versi | Menyediakan `manifest.json`, Service Worker `sw.js` berversi (`tks-studio-beta-v2-51-1`), dan `versions.json` terpisah dari channel stabil. | Terpasang (minor mismatch `theme-color`: `#0B4232` vs `#9E7427`, dan `sw.js` silent `.catch`). |

---

## 4. Kebutuhan Non-Fungsional (NFR) — Mode BYOK

| ID | Aspek | Target Persyaratan | Status Saat Ini |
| :--- | :--- | :--- | :--- |
| **NFR-01** | **Keamanan Client-Side** | Bebas DOM XSS sink (`innerHTML`/`eval`), bebas secret hardcoded, URL worker/proxy wajib `https://` (kecuali `localhost`/`127.0.0.1`), modul CDN eksternal wajib dipin versi & aman fallback, dan `<meta Content-Security-Policy>` aktif tanpa memutus API/Fonts/CDN yang sah. | Sebagian (`SEC-01`, `SEC-02`, `SEC-04`, `SEC-05` terbuka). |
| **NFR-02** | **Privasi (BYOK)** | Kunci API, draf, dan media tetap di perangkat pengguna (kecuali saat pengguna sendiri mengirim prompt ke API pilihan atau mengaktifkan backup Google Drive pribadinya). Tidak boleh ada telemetri tersembunyi pihak ketiga. | Terpenuhi secara arsitektural (perlu teks pemberitahuan jelas di dokumentasi). |
| **NFR-03** | **Reliabilitas & Error Handling** | Semua tulis `localStorage` wajib dibungkus penanganan error kuota/private-mode (`safeSetStorage`); tidak boleh ada blok `catch {}` yang menelan kegagalan kritis tanpa log diagnostik; `fetch()` wajib punya timeout/abort yang wajar. | Sebagian (`QA-02`, `QA-04` terbuka). |
| **NFR-04** | **Aksesibilitas (WCAG 2.2 Dasar)** | Semua `<img>` wajib punya `alt` bermakna, semua tombol dinamis wajib `type="button"` (kecuali submit), `:focus-visible` jelas untuk navigasi keyboard, dukungan `prefers-reduced-motion`, dan atribut ARIA dasar pada modal/tab. | Sebagian (`A11Y-01`, `A11Y-02` terbuka). |
| **NFR-05** | **Maintainability & Modularitas** | Kode dipecah bertahap dari 1 file monolitik (`20.995` baris) menjadi struktur modul yang jelas batas tanggung jawabnya, kode mati dihapus setelah konfirmasi, dan ketergantungan `window.__*` dikurangi. | Belum (`ARCH-01`, `ARCH-02`, `QA-01` terbuka). |
| **NFR-06** | **Kompatibilitas & PWA** | Berjalan di browser modern (Chrome/Edge/Firefox/Safari terbaru) pada layar mobile, tablet, dan desktop; `manifest.json` dan `<meta name="theme-color">` konsisten; Service Worker menangani error caching dengan log. | Sebagian (`NOT VERIFIED` lintas browser). |
| **NFR-07** | **Dokumentasi** | Tersedia `SRS.md`, `SAD.md`, `UIUX_SPEC.md`, laporan QA/Security terbaru, changelog, serta panduan backup/rollback. | Sedang dibangun (`DOC-01`). |

---

## 5. Kriteria Lulus (Acceptance Criteria) untuk Jalur Utama BYOK
1. Seluruh temuan **`HIGH`** (`SEC-01`, `ARCH-01`) dan temuan **`MEDIUM`** prioritas (`SEC-02`, `SEC-04` penghapusan ID proyek GCP di klien, `QA-02`, `QA-04`, `A11Y-01`, `A11Y-02`) serta `LOW` cepat (`SEC-05`, `QA-01`, `SEO-01`) terselesaikan di `/beta/`.
2. Seluruh fitur inti (`FR-01` s.d. `FR-13`) lulus uji statis/sintaks dan uji logika terotomatisasi (Node.js) **tanpa regresi** terhadap perbaikan `v2.51.0` (urutan 1–12 & preset diff) dan `v2.51.1` (Stand-Up solo komika).
3. `/web/` (`v2.21.0`) terverifikasi **tidak tersentuh** (hanya pointer versi beta di `/web/versions.json` yang diperbarui saat bump versi beta).
4. Laporan akhir **jujur** membedakan hasil terverifikasi statis/unit test vs area `NOT VERIFIED` (mis. uji live API berbayar, OAuth Google Drive live, render MP4 WebCodecs lintas perangkat, Lighthouse nyata).
5. Tersedia backup & panduan rollback sebelum perubahan kode besar di Checkpoint 4.

---

## 6. Asumsi, Batasan & Risiko Kunci
- **Asumsi:** Lingkungan kerja di sini adalah container tanpa browser GUI interaktif untuk OAuth Google Drive / API berbayar nyata, sehingga pengujian runtime GUI penuh & performa Lighthouse diberi status `NOT VERIFIED` sampai diuji oleh Pemilik Program di browser nyata.
- **Batasan BYOK:** Karena aplikasi statis tanpa server backend, `localStorage` menyimpan kredensial milik pengguna sendiri dan `licenseGateEnabled` tetap **nonaktif (`false`)** sebagai sakelar pengembangan (bukan proteksi komersial).
- **Risiko Utama (Modularisasi `ARCH-01`):** Memecah file `20.995` baris berisiko memutus referensi antar-fungsi atau jalur offline Service Worker jika dilakukan sekaligus. **Mitigasi:** Dirancang di Checkpoint 2 dengan pemisahan bertahap yang aman, tetap bisa dijalankan statis (`./js/...` + `APP_SHELL` di `sw.js`), dan dilengkapi backup + rollback sebelum eksekusi.

---

**Status: `WAITING FOR USER APPROVAL` — CHECKPOINT 1 (SRS)**
