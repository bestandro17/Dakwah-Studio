# Dakwah Studio — Versi Web Statis (`v2.3.0`)

File `index.html` ini tetap **single-file** (tanpa proses build maupun server backend) dan dilengkapi `manifest.json` + `sw.js` agar bisa dipasang sebagai aplikasi (**PWA / Install App**).

## Fitur Utama (`v2.3.0`)
- **Mode Film / Drama Berseri (`Series Bible`)**: karakter tetap + kunci suara (`voiceId`), Episode `1..N`, *cliffhanger*, dan buat storyboard tiap episode dengan 1 klik.
- **Durasi 1–30 Menit (`3–42 adegan × 4 visual shot`)** dengan *chunked generation* (4 adegan/batch).
- **16 Niche/Genre + Pencarian & 3 Angle Ide + Hook 10 Detik Pertama**.
- **16 Gaya Visual** & **Studio Kunci DNA Konsistensi** (otomatis adaptif dengan Toggle Muslim: *Faceless / Moderat / Bebas*).
- **3 Engine Gambar**: **Cloudflare Worker FLUX.1** (pool rotasi hingga 10 URL gratis), **Gemini API (`gemini-nano-banana-2.1`)**, dan **Google Flow Handoff**.
- **Batch Auto-Generator Queue** dengan filter & jeda aman RPM (`5 / 10 / 15 / 20 dtk`).
- **Voice Over Studio**: **30 suara** (**15 Pria & 15 Wanita**), **6 bahasa**, gaya bicara kustom, & unduh `.wav`.
- **Paket SEO & Thumbnail YouTube**, **Dialog Turn-Taking**, **Shot-Reverse-Shot**, **Panduan Pemula**, **Render Video `.webm` (Opsi C)**, **Simpan/Muat Proyek Video**, **Pool 10 API Key**, & **Brand Kit White-Label**.

## Riwayat Versi
- **`v2.3.0`**: Mode Film / Drama Berseri (`Series Bible`), Dialogue Turn-Taking, *Shot-Reverse-Shot*, & PWA Install App.
- **`v2.2.0`**: 3 Engine Gambar (CF FLUX.1 10-URL + template gratis, Gemini API, Google Flow), DNA Studio adaptif, Batch Queue + RPM timer, & Muat Proyek Video.
- **`v2.1.0`**: Durasi `1–30 menit` (`× 4 shot` chunked), 16 Niche, 3 Angle Ide + Hook 10s, 16 Gaya Visual, 30 Suara TTS + gaya kustom, SEO & Thumbnail YouTube, & Panduan Pemula.
- **`v2.0.0`**: Mode Opsi A/B/C, Toggle Faceless/Moderat/Bebas, Video Berdialog & Carousel 12 Genre, `Saran AI`, Render `.webm`, Pool 10 API Key.
- **`v1.2.0`**: Voice Over Studio 8 suara, 6 bahasa, ekspor `.wav`.
- **`v1.1.0`**: Migrasi model ke `gemini-3.5-flash-lite` & `gemini-4-hydrogen`.
- **`v1.0.0`**: Rilis awal Ide, Copywriter 15 Framework, Visual Faceless, Brand Kit & Pustaka.

## Cara Pakai & Setup
1. **Buka & Install (PWA)**: buka lewat GitHub Pages / Netlify / Vercel, lalu klik tombol **📲 Install** (jika didukung browser) atau *Add to Home Screen*.
2. **Gemini API Key**: klik **`0/10 Key`** di pojok kanan atas dan tambahkan 1–10 key dari [Google AI Studio](https://aistudio.google.com/apikey).
3. **Cloudflare Worker FLUX.1 (Gratis)**: di modal **`Key`**, klik **Salin Kode Worker FLUX.1 Gratis**, deploy di Cloudflare Workers dengan binding Workers AI bernama `AI`, lalu tempel hingga 10 URL (`https://...|token_opsional`).
4. **Google Flow**: klik **↗ Flow** pada scene/shot untuk menyalin prompt lalu tempel di [Google Flow](https://labs.google/fx/tools/flow).
5. Semua API Key, URL Worker, DNA, draf, & proyek tersimpan lokal di browser (`localStorage`).
