# Dakwah Studio — Versi Web Statis & Android (`v2.0.0`)

**Dakwah Studio** adalah suite pembuatan konten dakwah & edukasi AI (*single-file static web app* di `web/index.html` + aplikasi native **Android Kotlin/Jetpack Compose**).

## Fitur Utama (`v2.0.0`)
- **Mode Produksi (Opsi A / B / C)** — satu aplikasi *full version*, pengguna memilih mode sesuai akun masing-masing:
  - **Opsi A (Gratis / Semua Akun)**: Storyboard dialog + prompt gambar/video per scene + Voice Over 8 suara.
  - **Opsi B (AI Image — perlu billing aktif)**: Semua fitur Opsi A + tombol **Generate Gambar AI** per scene (`gemini-nano-banana-2.1`).
  - **Opsi C (Motion Video `.webm` / Preview)**: Rakit gambar tiap scene (hasil AI **atau unggah sendiri**) + animasi *Ken Burns* (zoom/pan) + subtitle + watermark + audio scene menjadi file video **`.webm`** di browser (dan pratinjau animasi bergerak di Android).
- **Preferensi Visual Muslim / Wajah** — toggle 3 pilihan:
  - **Ketat Faceless (Syariat)**: tanpa wajah, manusia, atau makhluk bernyawa.
  - **Moderat (Siluet / Belakang)**: tanpa detail wajah jelas; boleh punggung atau siluet jauh.
  - **Bebas / Umum**: boleh menampilkan wajah & karakter untuk konten umum.
- **Video Studio & Storyboard (12 Genre)**: *Kisah Islami, Sejarah & Peradaban, Psikologi, Edukasi & Sains, Bisnis & Keuangan, Misteri, Nilai Kehidupan, Biografi, Drama & Dialog, Dongeng Anak, Kesehatan,* dan *Budaya Nusantara*. Mendukung format **Video Berdialog** (multi-suara pria/wanita) dan **Video Carousel**.
- **Tombol `✨ Saran AI` di Setiap Input**: Ide, Narasi, Video/Judul, Visual, dan Voice Over.
- **Pool hingga 10 Gemini API Key (Web)**: simpan hingga 10 API Key di `localStorage` dengan **rotasi otomatis** saat terkena limit kuota (`429`) atau error autentikasi. *(Catatan: Android menggunakan Firebase AI Logic + App Check otomatis tanpa input API Key manual.)*
- **Ide Generator**: 6 sudut pandang + pintasan momentum Hijriyah + handoff ke **Naskah** & **Video**.
- **Copywriter Narasi**: 15 framework carousel (PAS, AIDA, Open Loop, BAB, Storytelling, dll.), 5/7/10 slide, caption, hashtag & CTA Brand Kit.
- **Voice Over Studio**: 8 karakter suara (**4 Pria**: Charon, Orus, Fenrir, Puck & **4 Wanita**: Aoede, Kore, Zephyr, Leda), **6 bahasa** (Indonesia, English, Arab, Melayu, Turki, Jepang), 4 gaya penyampaian, unduh `.wav`.
- **Pustaka & Brand Kit White-Label**: simpan draf lokal, favorit, cari/filter, kustomisasi nama/handle/CTA, Ekspor & Impor JSON, serta modal **Info Update (`v2.0.0`)**.

## Riwayat Versi
- **`v2.0.0`**: Mode Opsi A/B/C, Toggle Faceless/Moderat/Bebas, Video Berdialog & Carousel (12 Genre), `Saran AI` di setiap isian, Prompt & Generate Gambar AI per scene, Upload Gambar per scene, Render Video Motion `.webm` (Web), Pool 10 API Key rotasi otomatis (Web), & Info Update.
- **`v1.2.0`**: Studio Voice Over 8 suara pria & wanita, 6 bahasa, 4 gaya intonasi, ekspor `.wav`.
- **`v1.1.0`**: Migrasi model ke `gemini-3.5-flash-lite` & `gemini-4-hydrogen`, preset visual cepat, auto-scroll hasil.
- **`v1.0.0`**: Rilis awal (Ide Generator, Copywriter 15 Framework, Visual Faceless Prompts, Brand Kit, Pustaka).

## Cara Membagikan Versi Web ke Pembeli
Unggah folder `web/` ke **GitHub Pages**, **Netlify Drop** (`https://app.netlify.com/drop`), **Vercel**, atau **Cloudflare Pages**. Setiap pembeli mengatur API Key pribadi mereka sendiri melalui tombol **0/10 Key** di pojok kanan atas (`https://aistudio.google.com/apikey`).
