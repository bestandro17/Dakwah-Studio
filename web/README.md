# Dakwah Studio — Versi Web Statis (`v2.15.2`)

File `index.html` ini tetap **single-file** (tanpa proses build maupun server backend) dan dilengkapi `manifest.json` + `sw.js` agar bisa dipasang sebagai aplikasi (**PWA / Install App**).

## Fitur Utama (`v2.15.2`)
- **AI Teks Cadangan 3-Lapis Anti-503 (`OpenRouter` + `Custom OpenAI-Compatible / Groq Proxy`)**:
  - **Tahap 1 — OpenRouter Auto-Fallback**: 1 API key (`sk-or-v1-...`) langsung dari browser (mendukung CORS tanpa proxy), preset cepat (`openrouter/free`, `gpt-4o-mini`, `deepseek-chat`), daftar model cadangan otomatis, tombol **`Tes OpenRouter`**, dan sakelar ON/OFF.
  - **Tahap 2 — Custom OpenAI-Compatible (Groq / Proxy)**: hubungkan endpoint `chat/completions` custom (mis. **Groq** lewat Cloudflare Worker Proxy), lengkap dengan tombol 1-klik **`Salin Kode Proxy Groq`** & **`Tes Custom Endpoint`**.
  - **Sakelar `Utamakan Cadangan dulu`**: arahkan generate teks/JSON langsung ke OpenRouter/Custom saat jam sibuk Gemini *(TTS & Gambar Gemini tetap memakai API key Gemini)*.
- **Snapshot Proyek Penuh & Pemulihan Setting Otomatis (`v2.14.1`)**: `projek_*.json` menyimpan seluruh parameter produksi (*Genre, Kategori, Profil Sutradara, Format, Durasi, Toggle Scene, Gaya Visual, Rasio, Bahasa, Character DNA, Series Bible*) dan otomatis memulihkan UI (termasuk deteksi cerdas file lama).
- **Failover Model `503` Cerdas & Diagnostik Akurat (`v2.14.2`)**: rotasi otomatis ke model Gemini cadangan setelah 2× `503` beruntun (cooldown 45 dtk per model) tanpa menghabiskan 10 key, serta pemisahan error `401/403` vs `503`.
- **Login / Logout Google Persisten & Anti Pop-Up Berulang**: sesi Google Drive (token, masa aktif, email, nama, avatar) tersimpan aman di `localStorage`, perbaruan token halus (`prompt: ""` + `login_hint` + auto-retry `401`), plus bar Akun (`Masuk Google` / `Ganti Akun` / `Keluar / Logout`) di topbar dan kartu Google Drive.
- **Multi-Genre Storyboard Director & AI Video Production Specialist (Hollywood Grade)**: 5 profil sutradara (**Otomatis Genre, Hollywood Blockbuster, Intimate Cinema, Docu-Realism, Viral High-Retention**), instruksi sutradara adaptif 43 genre, **Cinematography Sheet** (`cameraRig`, `lightingMood`, `colorGrade`, `actingSubtext`, `matchCutTransition`, `sfxCue`) di JSON, Master Prompt Google Flow, & badge ringkas di tiap Scene Card.
- **Perbaikan Tombol `+ Ide Baru` Dashboard**: diarahkan tepat ke tab Ide (`switchTab("idea")`).
- **Akurasi Target Durasi (`10 dtk/scene` Standar) & Kontrol Kunci Durasi di Atas**: `1 Menit = 6 Sc`, `3 Menit = 18 Sc`, `5 Menit = 30 Sc`, dst. (otomatis berubah sesuai pilihan `5 / 8 / 10 dtk` atau custom) dan diletakkan **sebelum Target Durasi & Generate**.
- **Kartu Genre Auto-Dracin Berikon & Deskripsi**: 19 genre drama + `Otomatis AI` tampil dengan ikon gradien berwarna dan penjelasan singkat.
- **Google Drive Folder Sync (`My Drive / Dakwah Studio AI`) di Web**: backup & kirim/muat proyek penuh (`projek_*.json`) langsung ke Drive lewat Google Identity Services (dengan panduan Origin 1 klik).
- **Perbaikan Bug `.map(ensureSceneMeta)`**: mencegah indeks array menimpa durasi scene.
- **Kunci Durasi `10 dtk/scene` (Perbaikan Bug `20 dtk`) & Input Durasi Episode Bebas + Ide AI**: durasi per scene terkunci langsung pada prompt AI & hasil scene (`ensureSceneMeta`), lengkap dengan input bebas **Durasi per Episode (detik)** + tombol **`Ide AI`** penghitung jumlah scene otomatis.
- **Episode & Scene Lipat/Buka Aktif**: ringkas halaman panjang dengan mode aktif-saja, **`Pintasan` dropdown**, **`Lipat / Buka Semua`**, navigasi **`Sebelumnya / Berikutnya`**, & tab **`Semua Shot / Shot 1–4`**.
- **Ekspor & Impor JSON Proyek Penuh**: simpan seluruh storyboard (`projek_*.json`) lalu muat ulang langsung ke editor Studio untuk lanjut mengedit.
- **Dashboard Produksi Pro v2**: hierarki **Projek Utama & Sub-Project** (`+ Sub`), **Checklist 7 langkah + % aktual**, tab **Grafik** (Donut & Bar progres), serta **Kalender Planner bulanan** interaktif berbasis target tanggal.
- **43 Genre Lengkap (`16 Umum` + `19 Drama & Film` + `8 Wisata, Relaksasi & Gaya Hidup`)**: termasuk **Relaxation & Meditation, Natural Exploration, Vlog Travelers, Food Travelers, ASMR & Sleep Stories, Architecture & Luxury Tour, DIY/Craft/Restoration, & Tech & Future Innovation**.
- **Poster Film Standar Hollywood + Upload Foto Referensi**: rasio `2:3 / 4:5 / 9:16 / 16:9`, Tagline, Judul Utama, Billing Block Kredit, Label Rilis, & preview upload foto sendiri.
- **16 Gaya Visual Berikon & Deskripsi**: kartu bergambar ikon gradien + penjelasan singkat isi tiap gaya.
- **Audit Status ON/OFF & Default 10 dtk/Scene**: seluruh tombol pilihan & toggle menampilkan badge **`✓ ON` / `○ OFF`** berkontras tinggi dengan default **10 detik/scene**.
- **Dashboard Produksi & Monitoring Proyek**: pantau progres episode, deteksi episode terlewat, filter status, **`▶ Lanjutkan Ep X`**, **`+ Catat Proyek`**, & ikut Ekspor/Impor JSON.
- **Menu Cepat Floating Auto-Hide**: dock navigasi bawah untuk **Mobile & Desktop** yang otomatis tersembunyi saat scroll turun, dilengkapi tombol **`↑ Ke Atas`**, **Pin/Auto-Hide**, & tombol handle **`☰ Menu Cepat`**.
- **Mode Movie Maker `Film Storytelling` (`v2.9.0`)**: format video bergerak + 1 narator sinematik (tanpa dialog 2 orang) lengkap dengan label `Format Mode` di **Master Prompt Google Flow**.
- **Drama / Film Berseri Fleksibel `1–100 Episode` (`v2.9.0`)**: pilihan **`6 / 10 / 20 / 30 Ep`** atau **ketik bebas (`1–100`)** dengan *chunked generation* per 10 episode.
- **Riwayat Aktivitas Produksi (`v2.9.0`)**: tercatat otomatis di `localStorage` pada tab Pustaka dan ikut diekspor/diimpor bersama file **Backup JSON**.
- **Fokus Prompt Produksi Episode Lengkap (`v2.8.0`)**: paket **Gambar Hero Episode**, **Thumbnail High-CTR**, **Arahan Suara (Voice Over Direction)**, **Storyboard 4-Shot**, & **Master Prompt Google Flow All-in-One** per scene (Character/Wardrobe Lock, Lokasi & Pencahayaan, Timeline `0s–Xs`, Voice Over, Overlay Text, Kinetic Typography, Safe Subtitle, SFX/BGM, Continuity Link & Negative Guardrails).
- **Toggle ON/OFF Global + Per Scene & Durasi Fleksibel (`v2.8.0`)**: kontrol **ON/OFF** (*Voice Over, Overlay Text, Kinetic Typography, Wardrobe Lock, SFX/BGM, Safe Subtitle*) sebelum produksi & per scene, serta pilihan **durasi `5 dtk` / `8 dtk` / `10 dtk` / ketik bebas** (mis. `15 dtk`) yang otomatis memperbarui timeline shot secara *live*.
- **Pool 10 Akun Cloudflare Workers AI (`Account ID + API Token`)**: UI 10 akun lengkap dengan panduan ambil **Account ID (32 hex)** & **API Token**, tombol `Tes Koneksi`, `+ Verifikasi & Simpan Akun`, per-akun `Tes` / `Hapus`, serta kolom opsional **URL Worker/Proxy Custom** *(catatan: browser statis tanpa backend dibatasi CORS `405` oleh `api.cloudflare.com`, sedangkan APK Android memanggil langsung tanpa Worker & anti blokir `workers.dev`)*.
- **Production UX & Turnaround Visual Sheet 4-Sudut (`v2.6.0`)**: buat lembar referensi **Depan / Samping / Belakang / Detail Wardrobe** per karakter DNA (adaptif Toggle Muslim: *Faceless / Moderat / Bebas*), **Toggle Bahasa Prompt `EN / ID`**, **Edit Judul Inline**, panel **Full Narasi (TTS Ready)** + **Kirim ke Tab Suara**, toolbar gambar (**Zoom Lightbox, Edit Prompt, Regenerate, Unduh**), & **Toggle Layout `1-Kolom / 2-Kolom`**.
- **Auto-Dracin Drama Engine (`v2.5.0`)**: **1-Box Full Auto Pipeline** (`Blok A–F` × `3–6 panel`), **19 Genre Drama** (atau Otomatis AI), input opsional **Tema Budaya/Agama, Lokasi, Target Audiens, Mood/Vibe**, **Kartu Konsep Drama** (Dramatic Matrix, Tropes, Wardrobe DNA, Ringkasan Blok A–F, & Poster 9:16), serta **11 Bahasa Dialog**.
- **Smart Retry, Per-Model Cooldown & Auto-Fallback**: retry (`2s → 5s → 10s`) pada `503`/`500`, fallback model teks otomatis, dan jeda kuota `60 dtk` per kategori (Teks / Gambar / TTS).
- **Multi-Voice Dialogue Stitcher**: pilih suara per baris dialog, tes suara per baris, dan gabungkan otomatis menjadi **1 file `.wav`** (`24 kHz 16-bit mono`, jeda `350 ms`).
- **Validator & Tombol `Uji Worker`**: deteksi salah tempel kode JS / URL `api.cloudflare.com/client/v4`, peringatan format API Key non-`AQ.`/`AIza`, & uji koneksi live.
- **System Log & Diagnostic Live**: panel melayang yang bisa dilipat untuk memantau retry, rotasi key, uji Worker, & proses TTS.
- **Mode Film / Drama Berseri (`Series Bible`)**: karakter tetap + kunci suara (`voiceId`), Episode `1..N`, *cliffhanger*, dan buat storyboard tiap episode dengan 1 klik.
- **Durasi 1–30 Menit (`3–42 adegan × 4 visual shot`)** dengan *chunked generation* (4 adegan/batch).
- **43 Niche/Genre + Pencarian & 3 Angle Ide + Hook 10 Detik Pertama**.
- **16 Gaya Visual** & **Studio Kunci DNA Konsistensi** (otomatis adaptif dengan Toggle Muslim: *Faceless / Moderat / Bebas*).
- **3 Engine Gambar**: **Cloudflare Worker FLUX.1** (pool rotasi hingga 10 URL gratis), **Gemini API (`gemini-nano-banana-2.1`)**, dan **Google Flow Handoff**.
- **Batch Auto-Generator Queue** dengan filter & jeda aman RPM (`5 / 10 / 15 / 20 dtk`).
- **Voice Over Studio**: **30 suara** (**15 Pria & 15 Wanita**), **11 bahasa** (ID, EN, Mandarin, Jepang, Sunda, Jawa, India, Rusia, Arab, Melayu MY, Campuran MY+ID), gaya bicara kustom, & unduh `.wav`.
- **Paket SEO & Thumbnail YouTube**, **Dialog Turn-Taking**, **Shot-Reverse-Shot**, **Panduan Pemula**, **Render Video `.webm` (Opsi C)**, **Simpan/Muat Proyek Video**, **Pool 10 API Key**, & **Brand Kit White-Label**.

## Riwayat Versi
- **`v2.15.2`**: **Anti-Macet/Gantung OpenRouter & Gemini**: tambah batas waktu otomatis (`AbortController` timeout **45 dtk** OpenRouter/Custom, **40 dtk** Gemini teks, **20 dtk** tes koneksi) dan opsi `reasoning: { effort: "low", exclude: true }` pada `openrouter/free` agar model reasoning gratis tidak menggantung ber menit-menit.
- **`v2.15.1`**: **Fix Failover Cepat Gemini → OpenRouter / Custom AI**: saat model Gemini terakhir (`gemini-3.8-flash`) ikut sibuk `503` di 2 key, langsung beralih ke **OpenRouter / Custom AI** (tidak lagi membuang waktu ke Key #1–#10 ~50 dtk), serta otomatis melewati Gemini pada batch berikutnya selama masa jeda `45 dtk`.
- **`v2.15.0`**: **AI Teks Cadangan 3-Lapis Anti-503** — **Tahap 1: OpenRouter Auto-Fallback** (direct CORS, `openrouter/free` / `gpt-4o-mini` / `deepseek-chat`, multi-model fallback, tombol `Tes OpenRouter`), **Tahap 2: Custom OpenAI-Compatible Endpoint** (dukungan Groq via tombol `Salin Kode Proxy Groq` & `Tes Custom Endpoint`), sakelar **`Utamakan Cadangan dulu`**, konversi skema JSON otomatis, **Snapshot Proyek Penuh** + deteksi cerdas file lama (`v2.14.1`), perbaikan teks `"null"` pada bar akun, serta **Failover Model `503` Cerdas** & pemisahan log error `401/403` (`v2.14.2`).
- **`v2.14.0`**: **Login / Logout Google Persisten & Anti Pop-Up Berulang** (bar Akun di topbar & kartu Drive, cache sesi lokal, `prompt: ""` + `login_hint` + auto-retry `401`), **Multi-Genre Storyboard Director & AI Video Production Specialist** (5 profil sutradara Hollywood + Cinematography Sheet di JSON, Master Prompt Flow & Scene Card), serta fix tombol `+ Ide Baru` Dashboard.
- **`v2.13.0`**: **Fix akurasi Target Durasi (`1 Menit = 6 Sc`, `3 Menit = 18 Sc`, dst.)**, **Kontrol Kunci Durasi dipindah sebelum Generate**, **Kartu Genre Auto-Dracin berikon & deskripsi**, **fix bug `.map(ensureSceneMeta)`**, serta **Google Drive Folder Sync (`My Drive / Dakwah Studio AI`) langsung di Web**.
- **`v2.12.0`**: **Kunci Durasi `10 dtk/scene` (fix bug `20 dtk`) + Input Durasi Episode Bebas & Ide AI**, **Episode & Scene Lipat/Buka Aktif** (*Pintasan dropdown, Lipat/Buka Semua, Prev/Next, tab Shot 1–4*), **Ekspor & Impor JSON Proyek Penuh**, serta **Dashboard Produksi Pro v2** (*Projek Utama & Sub-Project, Checklist 7-langkah, Grafik Donut/Bar, & Kalender Planner bulanan*).
- **`v2.11.0`**: **43 Genre (+8 Niche)**, **Poster Film Standar Hollywood + Upload Foto Referensi**, **16 Gaya Visual berikon & deskripsi**, **Audit Status ON/OFF jelas**, **Default 10 dtk/scene**, & **Dashboard Produksi + Monitoring Proyek**.
- **`v2.10.0`**: **35 Genre Lengkap** (16 Umum + 19 Drama & Film), **Thumbnail Ikon Berwarna** di setiap menu, & **Menu Cepat Floating Auto-Hide** (Mobile & Desktop).
- **`v2.9.0`**: Mode Movie Maker **Film Storytelling** (video bergerak + 1 narator), **Drama Berseri `6 / 10 / 20 / 30` / bebas `1–100 Ep`** (*chunked* per 10 ep), & **Riwayat Aktivitas Produksi** otomatis yang ikut Ekspor/Impor JSON.
- **`v2.8.0`**: Fokus Prompt Produksi Lengkap (**Gambar Hero, Thumbnail, Arahan Suara, Storyboard**), **Master Prompt Google Flow All-in-One** per scene, **Toggle ON/OFF global + per scene**, dan **Durasi `5 / 8 / 10 dtk` + ketik bebas**.
- **`v2.7.0`**: Pool 10 Akun Cloudflare Workers AI (`Account ID + API Token` + panduan + opsi URL Worker/Proxy Custom).
- **`v2.6.1`**: Perbaikan Cloudflare Worker FLUX.1 — gunakan parameter resmi `steps` (1–8) & `try/catch` dengan header CORS agar error asli terbaca jelas.
- **`v2.6.0`**: Turnaround Visual Sheet 4-sudut per DNA (adaptif Toggle Muslim), Toggle Prompt `EN/ID`, Edit Judul Inline, Panel Full Narasi (TTS Ready) + Kirim ke Tab Suara, Toolbar Gambar (Zoom, Edit Prompt, Ulang, Unduh), & Layout `1-Kolom / 2-Kolom`.
- **`v2.5.0`**: Auto-Dracin Drama Engine (1-Box Full Auto `Blok A–F` × `3–6` panel, 19 Genre Drama, Konsep Drama + Wardrobe DNA + Poster 9:16, & 11 Bahasa Dialog).
- **`v2.4.0`**: Smart Retry (`2s→5s→10s`), fallback model teks, cooldown `60 dtk` per kategori, Multi-Voice Dialogue Stitcher (`1 .wav` jeda `350 ms`), validator CF Worker & format key (`AQ.`/`AIza`), tombol `Uji Worker`, & System Log & Diagnostic live.
- **`v2.3.0`**: Mode Film / Drama Berseri (`Series Bible`), Dialogue Turn-Taking, *Shot-Reverse-Shot*, & PWA Install App.
- **`v2.2.0`**: 3 Engine Gambar (CF FLUX.1 10-URL + template gratis, Gemini API, Google Flow), DNA Studio adaptif, Batch Queue + RPM timer, & Muat Proyek Video.
- **`v2.1.0`**: Durasi `1–30 menit` (`× 4 shot` chunked), 16 Niche, 3 Angle Ide + Hook 10s, 16 Gaya Visual, 30 Suara TTS + gaya kustom, SEO & Thumbnail YouTube, & Panduan Pemula.
- **`v2.0.0`**: Mode Opsi A/B/C, Toggle Faceless/Moderat/Bebas, Video Berdialog & Carousel 12 Genre, `Saran AI`, Render `.webm`, Pool 10 API Key.
- **`v1.2.0`**: Voice Over Studio 8 suara, 6 bahasa, ekspor `.wav`.
- **`v1.1.0`**: Migrasi model ke `gemini-3.5-flash-lite` & `gemini-4-hydrogen`.
- **`v1.0.0`**: Rilis awal Ide, Copywriter 15 Framework, Visual Faceless, Brand Kit & Pustaka.

## Cara Pakai & Setup
1. **Buka & Install (PWA)**: buka lewat GitHub Pages / Netlify / Vercel, lalu klik tombol **📲 Install** (jika didukung browser) atau *Add to Home Screen*.
2. **Gemini API Key**: klik **`0/10 Key`** di pojok kanan atas dan tambahkan 1–10 key dari [Google AI Studio](https://aistudio.google.com/apikey) (format resmi: berawalan **`AQ.`** atau **`AIza`**).
3. **Cloudflare Worker FLUX.1 (Gratis)**: di modal **`Key`**, klik **Salin Kode Worker FLUX.1 Gratis**, deploy di Cloudflare Workers dengan binding Workers AI bernama `AI`, lalu tempel **URL hasil deploy** (`https://...|token_opsional` — **bukan** kode JS Worker atau URL `api.cloudflare.com/client/v4`). Klik **`⚡ Uji Worker`** untuk mengecek koneksi.
4. **Google Flow**: klik **↗ Flow** pada scene/shot untuk menyalin prompt lalu tempel di [Google Flow](https://labs.google/fx/tools/flow).
5. **OpenRouter / Custom AI Cadangan (Opsional)**: di modal **`Key`**, aktifkan **OpenRouter Auto-Fallback** (tempel `sk-or-v1-...` — langsung berjalan dari browser tanpa proxy) atau **Custom OpenAI-Compatible** (klik **Salin Kode Proxy Groq** bila memakai Groq via Cloudflare Worker).
6. Semua API Key, URL Worker, pengaturan fallback, DNA, draf, & proyek tersimpan lokal di browser (`localStorage`).
