# Dakwah Studio — Versi Web Statis (`v2.0.0`)

File `index.html` ini adalah versi web tunggal (*single-file static web app*) dari **Dakwah Studio** tanpa server backend maupun proses build.

## Fitur Utama (`v2.0.0`)
- **Mode Produksi (Opsi A / B / C)**:
  - **Opsi A (Gratis / Semua Akun)**: Storyboard dialog + prompt gambar/video per scene + Voice Over 8 suara.
  - **Opsi B (AI Image — perlu billing aktif)**: Semua fitur Opsi A + tombol **Generate Gambar AI** per scene (`gemini-nano-banana-2.1`).
  - **Opsi C (Motion Video `.webm`)**: Rakit gambar tiap scene (hasil AI **atau unggah sendiri**) + animasi *Ken Burns* + subtitle + watermark + audio menjadi file video **`.webm`** siap unggah.
- **Preferensi Visual Muslim / Wajah**: *Ketat Faceless (Syariat)*, *Moderat (Siluet/Belakang)*, atau *Bebas / Umum*.
- **Video Studio (12 Genre)**: format **Video Berdialog** (multi-suara pria/wanita) & **Video Carousel**, plus prompt gambar & motion video (Veo/Kling/Runway) per scene.
- **Tombol `✨ Saran AI` di Setiap Menu Isian**: Ide, Narasi, Judul Video, Visual, dan Voice Over.
- **Pool hingga 10 Gemini API Key**: disimpan lokal di browser (`localStorage`) dengan **rotasi otomatis** saat limit kuota (`429`) tercapai.
- **Voice Over Studio**: 8 karakter suara (**4 Pria**: Charon, Orus, Fenrir, Puck & **4 Wanita**: Aoede, Kore, Zephyr, Leda), **6 bahasa**, dan unduh `.wav`.
- **Pustaka, Brand Kit White-Label, Backup JSON & Info Update (`v2.0.0`)**.

## Riwayat Versi
- **`v2.0.0`**: Mode Opsi A/B/C, Toggle Faceless/Moderat/Bebas, Video Berdialog & Carousel 12 Genre, `Saran AI` di semua menu, Generate & Upload Gambar per scene, Render Motion `.webm`, Pool 10 API Key rotasi otomatis, & Info Update.
- **`v1.2.0`**: Voice Over Studio 8 suara pria & wanita, 6 bahasa, ekspor `.wav`.
- **`v1.1.0`**: Migrasi model ke `gemini-3.5-flash-lite` & `gemini-4-hydrogen`, preset visual cepat, auto-scroll hasil.
- **`v1.0.0`**: Rilis awal Ide Generator, Copywriter 15 Framework, Visual Studio Prompts, Brand Kit & Pustaka.

## Cara Pakai oleh Pembeli
1. Buka alamat website yang Anda bagikan (misalnya via GitHub Pages / Netlify / Vercel).
2. Klik tombol **`0/10 Key`** di pojok kanan atas dan tambahkan 1 sampai 10 Gemini API Key (gratis di [Google AI Studio](https://aistudio.google.com/apikey)).
3. API Key disimpan hanya di browser masing-masing (`localStorage`), tidak tertanam di dalam file.
