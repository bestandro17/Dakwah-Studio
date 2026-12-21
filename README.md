# Dakwah Studio — Versi Web Statis & Android (`v2.9.0`)

**Dakwah Studio** adalah studio produksi konten dakwah, edukasi, & film/drama AI (*single-file static web app* di `web/index.html` + aplikasi native **Android Kotlin/Jetpack Compose**).

## Fitur Utama (`v2.9.0`)
- **Mode Movie Maker `Film Storytelling` (`v2.9.0`)**: pilihan format multi-fungsi baru selain *Video Berdialog* — **1 narator sinematik** + video film bergerak dinamis (*tracking shot, dolly in, aerial establishing*) tanpa dialog ping-pong 2 orang, lengkap dengan label `Format Mode` di **Master Prompt Google Flow**.
- **Drama / Film Berseri Fleksibel `1–100 Episode` (`v2.9.0`)**: pilih cepat **`6 / 10 / 20 / 30 Episode`** atau **ketik jumlah bebas (1–100)**; AI memproses **bertahap per 10 episode** (*chunked continuity*) agar alur cerita, karakter DNA, & *cliffhanger* tidak terpotong.
- **Riwayat Aktivitas Produksi & Backup Drive/JSON (`v2.9.0`)**: setiap *Storyboard, Series Bible, Auto-Dracin,* dan draf yang disimpan tercatat otomatis; Android menampilkan akun **Google Sign-In** aktif + tombol **`Backup / Drive`**, dan Web menyertakan `activityLog` ke file **Ekspor JSON**.
- **Fokus Prompt Produksi Episode Lengkap (`v2.8.0`)**: buat seluruh paket prompt siap pakai per judul episode — **Gambar Hero Episode**, **Thumbnail High-CTR**, **Arahan Suara (Voice Over Direction)**, **Prompt Gambar**, **Storyboard 4-Shot**, & **Master Prompt Google Flow All-in-One** per scene (Character & Wardrobe Lock, Lokasi & Pencahayaan, Timeline `0s–Xs`, Voice Over, Overlay Text, Kinetic Typography, Safe Subtitle, SFX/BGM, Continuity Link & Negative Guardrails).
- **Toggle ON/OFF Global + Per Scene & Durasi Scene Fleksibel (`v2.8.0`)**: atur **ON/OFF** (*Voice Over, Overlay Text, Kinetic Typography, Wardrobe Lock, SFX/BGM, Safe Subtitle*) baik **sebelum produksi** (default global + tombol *Terapkan ke Semua Scene*) maupun **per scene**, plus pilihan **durasi `5 dtk` / `8 dtk` / `10 dtk` / ketik bebas** (mis. `15 dtk`) yang otomatis menghitung ulang timeline shot secara *live*.
- **Pool 10 Akun Cloudflare Workers AI (`Account ID + API Token`)**: Android memanggil langsung `api.cloudflare.com/client/v4/accounts/{id}/ai/run/@cf/black-forest-labs/flux-1-schnell` (**tanpa perlu deploy Worker & anti blokir `*.workers.dev`**). Web dilengkapi form 10 akun, panduan ambil Account ID & Token, tombol `Tes Koneksi` / `+ Verifikasi & Simpan Akun`, serta opsi **URL Worker/Proxy Custom** (karena browser statis dibatasi CORS oleh Cloudflare REST API).
- **Production UX & Turnaround Visual Sheet 4-Sudut (`v2.6.0`)**: lembar referensi 4-sudut (**Depan / Samping / Belakang / Detail Wardrobe**) per karakter DNA (adaptif Toggle Muslim: *Faceless / Moderat / Bebas*), **Toggle Bahasa Prompt `EN / ID`**, **Edit Judul Inline**, panel **Full Narasi (TTS Ready)** + **1-klik Kirim ke Tab Suara**, toolbar gambar (**Zoom Lightbox, Edit Prompt, Regenerate, Simpan Galeri / Unduh**), & **Toggle Layout `1-Kolom / 2-Kolom` (Web)**.
- **Auto-Dracin Drama Engine (`v2.5.0`)**: **1-Box Full Auto Pipeline** (`Blok A–F` × `3–6 panel`), **19 Genre Drama** (atau Otomatis AI), input opsional **Tema Budaya/Agama, Lokasi, Target Audiens, Mood/Vibe**, **Kartu Konsep Drama** (Dramatic Matrix, Tropes, Wardrobe & Budaya DNA, Ringkasan Blok A–F, & Poster 9:16), serta **11 Bahasa Dialog**.
- **Smart Retry, Per-Model Cooldown & Auto-Fallback**: retry otomatis (`2s → 5s → 10s`) saat jalur AI sibuk (`503`/`500`), fallback model teks (`gemini-3.5-flash-lite` → `gemini-3.8-flash` → `gemini-4-hydrogen`), dan jeda kuota `60 dtk` terpisah per kategori (Teks / Gambar / TTS) agar key tidak terkunci `"LIMIT"` permanen.
- **Multi-Voice Dialogue Stitcher**: setiap baris dialog memiliki **dropdown suara sendiri**, tombol tes per baris, dan otomatis digabung ke **1 file `.wav` utuh** (`24 kHz 16-bit mono`, jeda `350 ms` antar pembicara).
- **Validator & Tombol `Uji Worker`**: deteksi otomatis jika kode JS Worker atau URL `api.cloudflare.com/client/v4` salah ditempel ke kotak URL Worker, cek format Gemini API Key (`AQ.` & `AIza`), serta tombol **`⚡ Uji Worker`** langsung.
- **System Log & Diagnostic Live**: log waktu-nyata (retry, fallback, rotasi key, uji Worker, progres TTS, & error) dengan tombol **Salin** dan **Bersihkan**.
- **Mode Film / Drama Berseri (`Series Bible`)**: susun judul serial, logline, latar dunia, pemeran tetap + kunci suara (`voiceId`), alur Episode `1..N` lengkap dengan *cliffhanger*, dan buat storyboard per episode dengan 1 klik.
- **Durasi 1–30 Menit (`× 4 Visual Shot/Adegan`)**: pilih `1 / 3 / 5 / 10 / 15 / 20 / 30 menit` (`3 / 6 / 10 / 16 / 24 / 30 / 42 adegan`) yang diproses bertahap (*chunked generation* 4 adegan/batch) agar stabil dan tidak terpotong.
- **16 Niche/Genre + Pencarian & 3 Angle Ide**: cari cepat dari 16 niche berbadge, lalu buat **3 Angle Ide + Hook 10 detik pertama**.
- **16 Gaya Visual & DNA Konsistensi Adaptif Muslim**: kunci ciri karakter/objek yang otomatis menyesuaikan Toggle Muslim (*Ketat Faceless*, *Moderat Siluet*, *Bebas / Umum*).
- **3 Engine Generator Gambar**:
  1. **Cloudflare Worker FLUX.1 (Gratis)**: pool rotasi hingga **10 URL Worker** (`url|token`) + tombol **Salin Kode Worker**.
  2. **Gemini API (`gemini-nano-banana-2.1`)**: render langsung di dalam studio (memerlukan billing aktif).
  3. **Google Flow Handoff**: salin prompt otomatis & buka `https://labs.google/fx/tools/flow` untuk video bergerak.
- **Batch Auto-Generator Queue + Jeda Aman RPM**: filter `Belum Selesai / Semua / Gambar Saja / Audio Saja` dengan jeda countdown `5 / 10 / 15 / 20 dtk`.
- **Voice Over Studio (`30 Suara` — 15 Pria & 15 Wanita, 11 Bahasa)**: Indonesia, English, Mandarin (`中文`), Jepang (`日本語`), Sunda, Jawa, India (`हिन्दी`), Rusia (`Русский`), Arab (`العربية`), Melayu (Malaysia), & Campuran Melayu+ID — lengkap dengan kolom **Gaya Bicara Tambahan (opsional)** dan unduh `.wav`.
- **Paket SEO & Thumbnail YouTube**: 3 alternatif judul viral, deskripsi SEO, hashtag, & prompt thumbnail EN.
- **Dialog Turn-Taking & Shot-Reverse-Shot**: daftar giliran dialog multi-karakter (`dialogueLines`) dan arahan kamera antar tokoh.
- **Panduan Pemula, PWA Installable & Simpan Proyek**: banner 4 langkah yang bisa dilipat, tombol **Install App** (Web `manifest.json` + `sw.js`), serta simpan & muat ulang **Proyek Video** lengkap.
- **Pool 10 Gemini API Key (Web)**, **Mode Opsi A/B/C**, **Render `.webm` (Web)**, **Brand Kit White-Label**, **Backup JSON**, & **Info Update**.

## Riwayat Versi
- **`v2.9.0`**: Mode Movie Maker **Film Storytelling** (video bergerak + 1 narator), **Drama Berseri `6 / 10 / 20 / 30` / bebas `1–100 Ep`** (*chunked* per 10 ep), **Riwayat Aktivitas Produksi** otomatis, badge akun **Google Sign-In**, & **Backup JSON / Drive** di Android & Web.
- **`v2.8.0`**: Fokus Prompt Produksi Lengkap (**Gambar Hero, Thumbnail, Arahan Suara, Storyboard**), **Master Prompt Google Flow All-in-One** per scene (Wardrobe Lock, Lokasi, Timeline Shot, VO, Overlay Text, Kinetic Typography, SFX/BGM), **Toggle ON/OFF global + per scene**, dan **Durasi `5 / 8 / 10 dtk` + ketik bebas** di Android & Web.
- **`v2.7.0`**: Pool 10 Akun Cloudflare Workers AI (`Account ID 32 hex + API Token` langsung di Android anti blokir `workers.dev`, plus UI 10 akun + panduan + opsi URL Worker/Proxy Custom di Web).
- **`v2.6.1`**: Perbaikan Cloudflare Worker FLUX.1 — gunakan parameter resmi `steps` (1–8, hapus `width`/`height` yang ditolak model) & `try/catch` dengan header CORS agar error asli terbaca jelas.
- **`v2.6.0`**: Production UX & Turnaround Visual Sheet 4-sudut per DNA (adaptif Toggle Muslim), Toggle Prompt `EN/ID`, Edit Judul Inline, Panel Full Narasi (TTS Ready) + Kirim ke Tab Suara, Toolbar Gambar (Zoom, Edit Prompt, Ulang, Simpan/Unduh), & Layout `1-Kolom / 2-Kolom` (Web).
- **`v2.5.0`**: Auto-Dracin Drama Engine (1-Box Full Auto `Blok A–F` × `3–6` panel, 19 Genre Drama, Konsep Drama + Wardrobe DNA + Poster 9:16, & 11 Bahasa Dialog).
- **`v2.4.0`**: Smart Retry (`2s→5s→10s`) & fallback model teks, jeda kuota `60 dtk` per kategori (teks/gambar/TTS), Multi-Voice Dialogue Stitcher (`1 .wav` jeda `350 ms` + pilih suara per baris), validator URL Cloudflare Worker & format key (`AQ.`/`AIza`), tombol `Uji Worker`, & System Log & Diagnostic live.
- **`v2.3.0`**: Mode Film / Drama Berseri (`Series Bible` + Episode `1..N` + *cliffhanger*), Dialogue Turn-Taking, Prompt *Shot-Reverse-Shot*, & PWA Install App.
- **`v2.2.0`**: 3 Engine Gambar (Cloudflare Worker FLUX.1 pool 10 URL + template gratis, Gemini API, Google Flow Handoff), Studio Kunci DNA adaptif Toggle Muslim, Batch Auto-Generator + Jeda RPM (`5/10/15/20 dtk`), & Simpan/Muat Proyek Video.
- **`v2.1.0`**: Durasi `1–30 menit` (`3–42 adegan × 4 visual shot` chunked), 16 Niche + Pencarian, 3 Angle Ide + Hook 10 detik, 16 Gaya Visual, 30 Suara Gemini TTS (`15P/15W`) + gaya bicara kustom, Paket SEO & Thumbnail YouTube, & Panduan Pemula.
- **`v2.0.0`**: Mode Opsi A/B/C, Toggle Faceless/Moderat/Bebas, Video Berdialog & Carousel 12 Genre, `Saran AI` di setiap input, Upload Gambar & Render `.webm`, Pool 10 API Key rotasi otomatis, & Info Update.
- **`v1.2.0`**: Studio Voice Over 8 suara, 6 bahasa, 4 gaya intonasi & unduh `.wav`.
- **`v1.1.0`**: Migrasi model ke `gemini-3.5-flash-lite` & `gemini-4-hydrogen`, preset visual & panduan GitHub Pages.
- **`v1.0.0`**: Rilis awal (Ide Generator, Copywriter 15 Framework, Visual Faceless, Brand Kit, Pustaka).

## Panduan Singkat Setup
- **Web (GitHub Pages)**: aktifkan GitHub Pages pada repo dan akses folder `/web/` (mis. `https://bestandro17.github.io/videoai_dakwah_generator-/web/`).
- **Gemini API Key (Web)**: klik tombol **`0/10 Key`** di kanan atas, masukkan 1–10 API key dari [Google AI Studio](https://aistudio.google.com/apikey) (format resmi berawalan **`AQ.`** atau **`AIza`** — jangan masukkan token hex/Cloudflare ke sini). *(Android memakai Firebase AI Logic + App Check otomatis.)*
- **Cloudflare Worker FLUX.1 (Opsional, Gratis)**: buka modal **`Key`**, klik **Salin Kode Worker FLUX.1 Gratis**, deploy di [Cloudflare Workers](https://dash.cloudflare.com/) dengan binding **Workers AI** bernama `AI`, lalu tempel **URL hasil deploy** (`https://nama-worker.akun.workers.dev|TOKEN_OPSIONAL` — **bukan** kode JS Worker atau URL `api.cloudflare.com/client/v4`). Klik **`⚡ Uji Worker`** untuk memastikan koneksi berhasil.
- **Google Flow (Video AI)**: pilih engine **Google Flow** atau klik **↗ Flow** pada scene/shot untuk menyalin prompt lalu tempel di [Google Flow](https://labs.google/fx/tools/flow).
