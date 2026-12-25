# TKS Studio v3.0 — Blueprint Standar Modul Tema, DNA Terisolasi & Roadmap Komersial

> **Status Dokumen:** Patokan Resmi Paralel (tidak di-load oleh `web/ v2.21.0` maupun `beta/ v2.32.0`).  
> **Rebranding Target:** **Dakwah Studio → TKS Studio** (`@tksstudio.id`).  
> **Prinsip Utama:** Ringan, 100% gratis untuk pengguna BYOK, **semua proyek & aset disimpan di Google Drive masing-masing user**, dan **siap dijual** melalui *License Gate* tipis yang bisa di-ON/OFF-kan.

---

## 1. Standar Resmi 4 Lapis untuk Setiap Modul Tema

Setiap modul baru (lama maupun masa depan) wajib mengikuti pola baku yang sudah terbukti di `BETA v2.32.0` (`BRAND_PROFILES_DEFAULT`) — diperluas dengan **DNA Terisolasi** dan **Policy Verifikasi**:

1. **Identitas & Routing:** `id`, `codePrefix`, `label`, `icon`, `accent`, `houseId`, `workflowMode`, `videoFormat`, `packGroup` (mis. `ISLAM`, `BUDAYA`, `LIFESTYLE`, `NATURE`, `UMKM`, `EDUKASI`).
2. **Setting Default 1-Klik:** `genreId`, `genreGroup`, `visualStyleId`, `modestyMode` (`MUSLIM_DRAMATIC` / `NETRAL_UMUM` / `NONE`), `langCode`, `sceneDurSec`, `epDurSec`, `ratio`, `directorProfile`, `overlayTextOff`, `zeroVo`, `referencePolicy` (`DALIL_VIA` / `DALIL_ISLAM_MAIN` / `FACT_CHECK_EDU` / `MEANING_LOCK_JAWA` / `ZERO_VO_AMBIENT` / `PRODUCT_TRUTH_UGC` / `OFF`).
3. **Kunci Konten & Isolasi:** `dnaTag`, `directivePrompt`, `mandatoryNegative`, `endCardFooter`, `defaultHashtags`, `defaultAffiliateCta` (wajib terpisah dari dialog/VO).
4. **Paket Aset Pendamping (Opsional per Seri):**
   - `heroBible` (tokoh khusus seri tersebut, terkunci dengan `seriesTag`),
   - `setBible` (lokasi/latar tetap),
   - `episodeQueueFormat` (`SIMPLE_CODE_TITLE_NOTE` atau `MEANING_LOCK_4_LINE` seperti NJ V2.0).

### Peta Setting Default Modul Aktif & Rencana

| Modul / Tema | `codePrefix` | `videoFormat` | `modestyMode` | `referencePolicy` | `zeroVo` | Default Durasi | Catatan Kunci |
|---|---|---|---|---|---|---|---|
| **Nasihat Jawa (NJ V2.0)** | `NJ` | `DIALOGUE` | `MUSLIM_DRAMATIC` | `MEANING_LOCK_JAWA` | `false` | 30 dtk (3×10) | Bahasa `jv-ID`, kunci makna 4-baris & auditor anti-mismatch |
| **Ceramah & Podcast Islami** | `CRM` | `DIALOGUE` | `MUSLIM_DRAMATIC` | `DALIL_ISLAM_MAIN` | `false` | 60 dtk (6×10) | EQuran.id v2 + HadeethEnc ID + Dalil Card PNG |
| **Video Islam Anak (VIA)** | `VIA` | `DIALOGUE` | `MUSLIM_DRAMATIC` | `DALIL_VIA` | `false` | 15 dtk (3×5) | Animasi 3D, Dalil Card pastel anak, tanpa promosi di dialog |
| **ASMR Alam / Sleep Stories** | `ASM` | `PURE_AMBIENT` | **`NONE`** *(fix P1)* | `ZERO_VO_AMBIENT` | `true` | 60 dtk (6×10) | Tanpa manusia/aturan busana, seamless loop, ambience alam |
| **Dapur Takeshi** | `DT` | `DIALOGUE` | `MUSLIM_DRAMATIC` | `OFF` | `false` | 30 dtk (3×10) | `overlayTextOff: true`, 5 babak masak, Hero Bible 10 & Set 7 |
| **TKS Kids** | `TK` | `DIALOGUE` | `MUSLIM_DRAMATIC` | `OFF` | `false` | 15 dtk (3×5) | Komedi slapstick bersih + SFX kartun |
| **TKS Journey** | `TJ` | `MOVIE_STORYTELLING` | `MUSLIM_DRAMATIC` | `OFF` | `false` | 24 dtk (3×8) | Alur 3 tahap: Hook Lokasi → Rute → Fakta/Hikmah |
| **UMKM & Affiliate (UGC)** | `UGC` | `DIALOGUE` | `NETRAL_UMUM` | `PRODUCT_TRUTH_UGC` | `false` | 20–30 dtk | Hook 3 dtk, demo jujur, CTA keranjang **khusus caption** |
| **Edukasi & Sekolah** | `EDU` | `DIALOGUE` | `NETRAL_UMUM` | `FACT_CHECK_EDU` | `false` | 30–60 dtk | Hierarki: Jenjang → Usia/Kelas → Mapel → Format |

---

## 2. Aturan Wajib Isolasi Bible Karakter (Solusi Permanen Poin 3)

Masalah saat ini di `beta/index.html`: `state.characterDna` tampil dengan default `dnaSeriesFilter: "ALL"`, sehingga `Pak Budi / Mak Ijah / Raka` terlihat di semua tema.

**Standar baru v3.0:**
1. **Strict Theme Scope (Default):** saat pengguna membuka tema `X`, panel `Studio Kunci DNA Konsistensi` **otomatis hanya menampilkan karakter dengan `seriesTag === X`**. Untuk tema `ZERO_VO_AMBIENT` (ASMR Alam), panel DNA disembunyikan secara default (ringkas: *"Mode Alam Tanpa Karakter"*).
2. **Riwayat Karakter Lintas Tema (Opt-in):** sediakan tombol **`+ Impor dari Riwayat Karakter`** agar pengguna yang sengaja ingin meminjam tokoh dari seri lain tetap bisa melakukannya (dengan pilihan *Salin ke tema ini* atau *Tautkan*).
3. **Auto-Prompt Karakter Baru:** ketika hasil generate storyboard memunculkan tokoh baru yang belum ada di `seriesTag` aktif, tampilkan dialog ringan non-blocking:
   - Judul: *"Karakter baru terdeteksi: [Nama]"*
   - Pilihan default (centang ON): **Simpan ke daftar New Hero tema `[Tema Aktif]`**
   - Aksi: `Simpan & Pakai Ulang` / `Lewati Kali Ini`.
   - Karakter yang disimpan otomatis hanya muncul di tema tempat ia dibuat.

---

## 3. Strategi Rebranding: `Dakwah Studio` → `TKS Studio`

Target penyelarasan (saat rilis v3.0, **bukan** saat ini):
- `<title>` HTML, `manifest.json` (`name`, `short_name`, `description`), dan `CACHE_NAME` di `sw.js` (`tks-studio-beta-...` dengan migrasi aman dari cache lama).
- Nama file ekspor/backup (`tks-studio-backup_vX.Y.Z.json`, tetap bisa mengimpor file lama `dakwah-studio-backup_*.json`).
- **Jaga `localStorage` keys lama** atau buat migrator 1× jalan agar data user lama (`Pak Budi`, antrean `NJ`/`VIA`, API keys) **tidak hilang**.
- Identitas dakwah tetap kuat sebagai **Pack Unggulan** (`Pack Dakwah & Muslim`) di dalam payung besar **TKS Studio**.

---

## 4. Arsitektur 5 Ide Gabungan (Ringan, Free & Siap Jual)

1. **Ide 1 — Pack-Based Master Skill:** 1 mesin inti memuat file `JSON < 50 KB` per *Theme Pack* (`Dakwah & Muslim`, `Budaya & Jawa`, `Lifestyle & Kuliner`, `Nature & ASMR`, `UMKM & Affiliate`, `Edukasi & Sekolah`).
2. **Ide 2 — UX Pemula 3 Langkah + Parallel Batch + Tutorial Kuota:**
   - Tombol **`Buat 3 Angle Ide Video`** (angle + hook 10 detik pertama).
   - **Parallel Batch Engine:** generate adegan dalam batch paralel memakai rotasi slot API key sehat.
   - Label jelas di daftar proyek: `Lokal Browser` vs `Google Drive` + status `Naskah Saja / Lengkap Media`.
   - **Panduan Cepat 4 Langkah** pasca-generate + **Modal Tutorial 6 Tab** (termasuk fakta penting kuota gratis Gemini: **per Project, bukan per Key**).
3. **Ide 3 — License Gate Rp 0 Server (ON/OFF Switch) + Dashboard Admin:**
   - Flag `LICENSE_GATE_ENABLED`: default **`false` (`OPEN_ALL`)** saat masa testing & produksi.
   - Saat diaktifkan untuk uji/rilis publik: **Google Login → cek metadata tipis** (`email`, `tier`, `activePacks`, `expiredAt`) di **Firebase Auth + Firestore Spark (gratis)** atau **Cloudflare Worker + webhook Scalev/Lynk.id/Mayar**.
   - **Data proyek & media tetap 100% di Google Drive masing-masing user** (`drive.file`).
   - **Dashboard Admin** khusus email owner (`bestandro17@gmail.com`) untuk kelola database pelanggan, masa aktif, riwayat penggunaan, dan update/renewal paket.
   - *Catatan keamanan:* mode `OFF/SIMULASI` client-side hanya untuk uji UX; saat komersial wajib diverifikasi di server-side agar tidak bisa di-bypass lewat *Inspect Element*.
4. **Ide 4 — Cetakan Universal `MODULE_PACK_TEMPLATE.json`:** 1 skema baku untuk semua tema baru (termasuk `referencePolicy` dan `modestyMode` adaptif).
5. **Ide 5 — QA Scorecard 7 Poin per Modul:** standar evaluasi objektif sebelum sebuah modul dipromosikan dari `Draft` → `Beta` → `Stabil`.

---

## 5. Urutan Eksekusi Aman yang Direkomendasikan
1. **Fase A (Sekarang — Paralel, 0% Ganggu Beta):** Anda terus menguji `BETA v2.32.0` untuk produksi konten sambil dokumen & draft pack ini siap dipakai.
2. **Fase B (Batch Perbaikan `BETA v2.33.0`):** perbaiki bug `P1` bocornya `ISLAMIC MODEST RULE` ke ASMR/Zero-VO + aktifkan **Strict Theme DNA Isolation** + tombol Impor Riwayat Karakter + Rebranding tab/manifest ke **TKS Studio**.
3. **Fase C (Fitur Multi-Tema & UX Pemula):** muat `Pack Edukasi & Sekolah` + `Pack UMKM & Affiliate` + `Buat 3 Angle Ide` + Tutorial Kuota + Parallel Batch.
4. **Fase D (Komersialisasi — Paling Akhir):** hubungkan **License Gate** (`LICENSE_GATE_ENABLED: true`) + **Dashboard Admin** ke Firebase/Cloudflare Worker + webhook checkout lokal.
