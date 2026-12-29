# UI/UX & Accessibility Specification — TKS Studio Beta

**Versi Dokumen:** `1.0.0` (Baseline `v2.51.1` → Target `v2.52.0`)  
**Tanggal:** 2026-12-28  
**Referensi:** `docs/SRS.md` & `docs/SAD.md` (`APPROVED`)  
**Prinsip Utama:** **Preservasi penuh** — tidak merombak tampilan, warna, tipografi, maupun urutan kerja 1–12 yang sudah disetujui Pemilik Program. Hanya mengunci standar aksesibilitas, semantik, metadata, dan konsistensi Beta.  
**Status Dokumen:** `WAITING FOR USER APPROVAL (CHECKPOINT 3)`

---

## 1. Struktur Navigasi (Terkunci)
- **5 Tab Utama** (Top tab bar pada desktop + Bottom navigation `.bnav-btn` pada mobile):
  1. `idea` — ✨ Ide
  2. `script` — 📝 Narasi
  3. `visual` — 🎬 Visual & Video (`viewVideoStudio` / `viewSinglePrompt`)
  4. `voice` — 🎙 Suara
  5. `library` — 🔖 Pustaka
- **11 Modal Utama:** `apiModal`, `teleprompterModal`, `modeModal`, `versionModal`, `brandModal`, `draftModal`, `turnaroundModal`, `zoomModal`, `editPromptModal`, `quickDnaModal`, `langGuardModal`.
- **Alur Kerja Studio Film & Video (Urutan 1–12, Disetujui di `v2.51.0` & `v2.51.1`):**
  1. Tunggal | Berseri | Auto-Dracin
  2. Pilih Preset Rumah Produksi (default otomatis, seluruh opsi custom tetap terbuka)
  3. Status Preset vs Custom + tombol 1-klik `Reset ke Default Preset`
  4. Detail & Pengaturan Custom (termasuk Panggung & Siaran dengan aturan `soloOnly` Stand-Up Comedy)
  5. Modul lipat kontekstual (`Edukasi & Sekolah`, `UMKM & Affiliate`) + Katalog 52 Niche, 16 Gaya Visual, 12 Profil Sutradara, DNA, Engine Gambar & Ekspor Video.

---

## 2. Design System & Token Warna (Terkunci)
- **Tipografi:** `"Plus Jakarta Sans"` (UI), `"Playfair Display"` (aksen judul), `"Amiri"` (teks Arab).
- **Tema Terang (`:root`)** & **Tema Gelap (`[data-theme="dark"]`)**:
  - Primary: `#0B4232` (gelap: `#82D5B6`)
  - Secondary (aksen Beta emas): `#9E7427` (gelap: `#E6C37A`)
  - Background / Surface: `#FAF7F1` / `#FFFDF8` (gelap: `#0E1614` / `#131D1A`)
  - Error: `#A6322E` (gelap: `#F2B8B5`)
  - Radius: `--radius-lg: 22px`, `--radius-md: 14px`
- **Responsivitas Eksisting:** Breakpoint `@media` pada `500px`, `520px`, `560px` (mobile), `760px`, `820px` (tablet), dan `920px` (desktop).

---

## 3. Penambahan Wajib di Checkpoint 4 (Aksesibilitas, SEO & PWA)

| ID | Target Perubahan Minimal (Tanpa Ubah Desain) | Lokasi |
| :--- | :--- | :--- |
| **`A11Y-01a`** | Tambahkan aturan `:focus-visible` dengan outline kontras tinggi (`2px solid var(--secondary); outline-offset: 2px;`) pada `button, a, input, select, textarea, [tabindex]`. | `beta/css/app.css` |
| **`A11Y-01b`** | Tambahkan `@media (prefers-reduced-motion: reduce)` untuk menonaktifkan animasi/transisi berlebih bagi pengguna sensitif gerak. | `beta/css/app.css` |
| **`A11Y-02a`** | Di helper `el(tag, attrs, ...)`, set otomatis `type="button"` bila `tag === "button"` dan `attrs.type` tidak diisi (menutup **175** tombol dinamis tanpa `type`). | `beta/js/app.js` |
| **`A11Y-02b`** | Tambahkan `alt: "Pratinjau diagram edukasi"` pada `eduCardPreviewImg` (`L20412`). | `beta/js/app.js` |
| **`A11Y-02c`** | Tambahkan `aria-live="polite"` pada `#toast`, serta `aria-label` / `aria-pressed` dasar pada navigasi tab aktif & sinkronisasi `role="dialog"` / `aria-modal="true"` pada modal statis. | `beta/index.html` & `beta/js/app.js` |
| **`SEO-01`** | Tambahkan `<meta name="description" content="...">` berbahasa Indonesia. | `beta/index.html` |
| **`PWA-02`** | Selaraskan `<meta name="theme-color" content="#9E7427" />` di `beta/index.html` dengan `theme_color` di `beta/manifest.json` agar identitas visual channel Beta konsisten. | `beta/index.html` |

---

## 4. Batasan Verifikasi Visual
- Pemeriksaan tampilan nyata lintas ukuran layar (HP/tablet/desktop) dan pembaca layar (TalkBack/NVDA) **tidak tersedia di container tanpa browser GUI**, sehingga akan dilaporkan sebagai **`NOT VERIFIED`** di Checkpoint 5 dan disarankan diuji singkat oleh Pemilik Program saat preview rilis.

---

**Status: `WAITING FOR USER APPROVAL` — CHECKPOINT 3 (UI/UX & Aksesibilitas)**
