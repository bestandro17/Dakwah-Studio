# QA Checklist Produksi & Laporan Audit Read-Only (`BETA v2.32.0`)

> **Status File Aplikasi:** `web/` (`v2.21.0` Stabil) dan `beta/` (`v2.32.0` Beta) **100% TIDAK DIUBAH**.  
> **Ukuran Audit `beta/index.html`:** `14.582` baris (`971.061` bytes).

---

## 1. Temuan Audit Read-Only `BETA v2.32.0` (Tanpa Edit Kode)

| ID | Prioritas | Lokasi Terverifikasi | Temuan Nyata | Dampak | Rencana Fix Batch `BETA v2.33.0` |
|---|---|---|---|---|---|
| **BUG-01** | **P1** | `beta/index.html`: `L6293`, `L6306`, `L5985`, `L5986`, `L5691`, `L4010`, `L4022`, `L6373`, `L6943`, `L12684` | **`mod.directive` (`ISLAMIC MODEST DRAMATIC RULE (HERO SYAR'I)`) ikut disuntikkan ke mode `PURE_AMBIENT` / `NATURE_SLOW` (ASMR Hujan Malam)** — terlihat langsung di Screenshot #3 (*Gambar Hero Judul* & *Thumbnail*). | Prompt alam/tanpa manusia terpolusi instruksi busana karakter wanita. | Buat helper `getEffectiveModestyDirective(context)` → return `""` saat `PURE_AMBIENT`, `NATURE_SLOW`, atau `modestyMode === "NONE"`. |
| **UX-01** | **P1** | `beta/index.html`: `L2972` | `dnaSeriesFilter: "ALL"` menjadi default global, sehingga **`Pak Budi`, `Mak Ijah`, `Raka` selalu tampil di semua tema** (walau `Sertakan DNA: OFF`). | Membingungkan pengguna saat pindah tema & berisiko salah aktifkan karakter. | Ubah ke **Strict Theme Scope** (filter default mengikuti `activeBrandId` / `seriesTag`), sembunyikan panel di mode Zero-VO, tambah tombol `+ Impor dari Riwayat Karakter`, & auto-prompt simpan **New Hero** ke tema aktif. |
| **BR-01** | **P2** | `beta/index.html` `L8`, `beta/manifest.json`, `beta/sw.js` | Header UI sudah **`TKS Studio` (`@tksstudio.id`)**, tetapi `<title>`, `manifest.json`, `short_name`, dan `CACHE_NAME` masih **`Dakwah Studio Beta v2.32.0`**. | Rebranding belum seragam di tab browser, ikon PWA, & nama backup. | Selaraskan ke **`TKS Studio`** sambil mempertahankan migrasi aman untuk `localStorage` & import backup lama. |
| **SEC-01** | **INFO** | `beta/index.html` (seluruh file) | **Hasil Audit Keamanan Statis BERSIH:** `innerHTML =` **0 hit**, `eval()` / `new Function()` **0 hit**, komentar `TODO/FIXME/HACK` **0 hit**. | Aman & bersih secara DOM/XSS. | Pertahankan disiplin DOM helper `el()` di setiap rilis baru. |
| **PERF-01** | **P2** | `beta/index.html` (`14.582` baris / `971 KB`) | File tunggal mulai besar (walau masih cepat di browser desktop). | Pemeliharaan makin berat saat menambah Pack Edukasi, UMKM, & Admin. | Saat masuk Fase v3.0, pisahkan data statis (`Theme Packs`, `Hero/Set Bible`, `NJ Seed`) ke file JSON ringan yang di-load sesuai kebutuhan (*lazy pack loading*). |

---

## 2. QA Checklist Harian Per Modul (Untuk Anda Pakai Saat Testing)

Beri tanda `[x]` saat sudah diuji di `BETA v2.32.0`, lalu kirim catatan/screenshot bila menemukan masalah:

### A. Nasihat Jawa (`NJ V2.0`)
- [ ] Impor file `MASTER_LIST_NASIHAT_JAWA_TKS_STUDIO_V2.0_CLEAN.txt` (`200/200` episode terbaca tanpa error).
- [ ] Luncurkan 1 episode (`NJxxx`) → bahasa otomatis `jv-ID`, durasi 30 dtk (3×10), Dalil **OFF**, DNA terisolasi ke `NJ`.
- [ ] Makna & visual storyboard sesuai `MAKNA:` dan `BRIEF VISUAL AI:` (tidak melenceng dari judul).
- [ ] Tombol auditor anti-mismatch bekerja & hasil revisi mudah dibaca.

### B. Video Islam Anak (`VIA`)
- [ ] Pilih `VIA` → gaya 3D, durasi 15 dtk (3×5), Dalil Mode `VIA` aktif, CTA affiliate **hanya** di caption (bukan di dialog).
- [ ] Tarik Dalil resmi (EQuran.id v2 / HadeethEnc ID) → ekspor **PNG Dalil Card** (`9:16` / transparan), cek huruf Arab RTL rapi & tidak terpotong.
- [ ] Cue Dalil Card muncul di scene & timestamp yang pas.

### C. Ceramah & Podcast Islami
- [ ] Dalil scope otomatis `ISLAM_MAIN` (tidak bercampur dengan `VIA`).
- [ ] Generator PNG Dalil Card tema `EMERALD` / `BROADCAST_LT` terbaca jelas.
- [ ] Teleprompter offline berjalan mulus.

### D. ASMR Alam / Sleep Stories (`PURE_AMBIENT`)
- [ ] Mode `Zero-VO (Ambient)` aktif, skor `Loop` muncul, panduan rakit 6 klip tampil.
- [ ] *(Bug diketahui **BUG-01**)* Abaikan sementara kalimat `ISLAMIC MODEST RULE` di Hero/Thumbnail — sudah tercatat untuk diperbaiki di `BETA v2.33.0`.
- [ ] Cek apakah audio/soundscape prompt sudah sesuai tanpa narator.

### E. Dapur Takeshi (`DT`)
- [ ] Preset 1-klik: `overlayTextOff: true`, 5 babak masak, Hero Bible 10 & Set Bible 7 aktif tanpa bocor ke `VIA`/`NJ`.
- [ ] Dialog lip-sync natural Indonesia selesai sebelum scene habis.

### F. TKS Kids & TKS Journey
- [ ] `TKS Kids`: humor bersih, SFX kartun, durasi 15 dtk.
- [ ] `TKS Journey`: 3 tahap (Hook Lokasi → Aksi/Rute → Fakta/Hikmah), ambience alami.

### G. Sistem Inti (Router, DNA & Google Drive)
- [ ] `Tes Semua Key` & rotasi multi-slot berjalan lancar (tidak macet saat 1 key kena limit).
- [ ] Ekspor & Impor JSON backup lokal utuh (termasuk API keys opsional / proyek / antrean seri).
- [ ] Simpan & muat ulang proyek dari Google Drive (pastikan nama & tanggal file jelas).

---

## 3. Format Lapor Bug Cepat
Setiap kali menemukan kendala saat testing, cukup kirim dengan format singkat ini:
```
Modul: (mis. VIA / NJ / ASMR / DT / Drive)
Gejala: (apa yang salah / tidak sesuai)
Harapan: (harusnya seperti apa)
Screenshot: (opsional)
```
Semua temuan akan saya kelompokkan dan perbaiki sekaligus dalam **1 batch rilis rapi (`BETA v2.33.0`)** setelah Anda memberi lampu hijau.
