/* TKS Studio — ORPS Seed Data (VERBATIM from MASTER_LIST_ORPS___100_EPISODE & ORPS_MASTER_PROMPT_PINDAH) */
(() => {
  "use strict";

  const ORPS_SEED = {
    projectId: "proj_orps_v1",
    code: "ORPS",
    name: "Obrolan Receh, Pesan Serius",
    slogan: "Kreativitas Tanpa Batas, Cerita Penuh Makna.",
    masterPromptVersion: "V1.0",
    masterPromptStatus: "LOCKED",
    masterListVersion: "V1.1 (Usulan Rekonstruksi — Menunggu Persetujuan Bos)",
    masterListStatus: "AWAITING_APPROVAL",
    productionSpec: {
      durationSec: 10,
      aspectRatio: "9:16",
      resolution: "1080x1920",
      targetGenerator: "Google Flow Omni Flash (handoff manual bila API tidak tersedia)",
      dialogueLang: "Indonesia",
      visualPromptLang: "English (bila lebih efektif)",
      visualStyle: "natural cinematic Indonesian comedy",
      recommendedWordsMin: 14,
      recommendedWordsMax: 26
    },
    categories: {
  "A": "A. Kebiasaan dan kehidupan sehari-hari (ORPS001–010)",
  "B": "B. Sikap, karakter, dan pengendalian diri (ORPS011–020)",
  "C": "C. Persahabatan dan hubungan sosial (ORPS021–030)",
  "D": "D. Uang, rezeki, dan tanggung jawab (ORPS031–040)",
  "E": "E. Keluarga dan rumah tangga (ORPS041–050)",
  "F": "F. Kejujuran dan tanggung jawab pribadi (ORPS051–060)",
  "G": "G. Media sosial dan kehidupan modern (ORPS061–070)",
  "H": "H. Agama, ibadah, dan akhlak (ORPS071–080)",
  "I": "I. Mental, perjuangan, dan pengembangan diri (ORPS081–090)",
  "J": "J. Makna hidup dan kebijaksanaan (ORPS091–100)"
},
    characters: [
      {
        code: "ORPS-CH01",
        name: "Hasan",
        role: "Si Lugu",
        age: 28,
        locked: true,
        traits: "Lugu, spontan, ekspresif, sering memahami sesuatu secara sederhana. Menjadi sumber humor melalui respons dan pertanyaannya.",
        wardrobeLock: "Koko warna olive (identitas visual wajib konsisten di setiap episode)",
        wardrobeKeywords: ["olive", "koko"],
        voiceProfile: "Medium, tempo bicara relatif lebih cepat, ekspresif dan natural",
        doNotRules: "Jangan ubah usia (28), warna koko (olive), karakter lugu, atau tempo suara cepat tanpa izin pengguna."
      },
      {
        code: "ORPS-CH02",
        name: "Fikri",
        role: "Si Cerdas",
        age: 30,
        locked: true,
        traits: "Cerdas, tenang, rasional, memiliki respons deadpan. Menyampaikan jawaban atau sudut pandang yang membuka pesan utama.",
        wardrobeLock: "Koko warna navy (identitas visual wajib konsisten di setiap episode)",
        wardrobeKeywords: ["navy", "koko"],
        voiceProfile: "Medium-low, tenang, stabil dan natural",
        doNotRules: "Jangan ubah usia (30), warna koko (navy), respons deadpan, atau karakter suara tenang tanpa izin pengguna."
      }
    ],
    worldBible: {
      version: "V1.0",
      locked: false,
      locations: [
        "Teras rumah / kursi kayu sederhana dengan cahaya sore alami",
        "Warung kopi pinggir jalan khas Indonesia (sore/malam hangat)",
        "Halaman / selasar masjid seusai shalat (suasana tenang)",
        "Ruang tamu sederhana atau meja makan minimalis"
      ],
      recurringProps: [
        "Gelas teh hangat / kopi hitam",
        "Ponsel pintar (untuk adegan kebiasaan modern)",
        "Buku catatan kecil / pulpen",
        "Sandal jepit / tas kerja sederhana"
      ],
      visualRules: "Natural cinematic Indonesian comedy, lighting hangat natural, framing 9:16 aman subtitle bawah, konsistensi wajah & kostum Hasan (olive) vs Fikri (navy).",
      comedyRules: "Obrolan ringan sehari-hari, humor natural tidak dipaksakan, tidak seperti ceramah kaku, pesan serius terasa mengena di penutup.",
      forbiddenRules: [
        "Jangan merendahkan agama, ibadah, ulama, atau kelompok tertentu",
        "Jangan mengarang dalil, hadis, atau kutipan ayat",
        "Jangan memasukkan humor kasar, sarkasme kejam, atau slapstick berlebihan",
        "Jangan mengubah identitas Hasan/Fikri atau pesan utama Master List"
      ]
    },
    masterPromptRules: [
      "Menghibur tanpa kehilangan substansi.",
      "Pesan serius disampaikan secara ringan dan mudah dipahami.",
      "Humor tidak merendahkan agama, ibadah, atau kelompok tertentu.",
      "Dialog terasa alami, bukan seperti ceramah kaku.",
      "Setiap episode memiliki inti pesan yang jelas sesuai Master List.",
      "Tidak mengarang dalil, hadis, atau kutipan agama; jika memakai dalil wajib verifikasi sumber."
    ],
    episodes: [
  {
    "code": "ORPS001",
    "title": "Niat Berubah, Bangun Masih Susah",
    "message": "Perubahan harus dimulai dengan tindakan.",
    "categoryCode": "A"
  },
  {
    "code": "ORPS002",
    "title": "Sibuk Scroll, Katanya Tidak Punya Waktu",
    "message": "Prioritaskan waktu untuk hal bermanfaat.",
    "categoryCode": "A"
  },
  {
    "code": "ORPS003",
    "title": "Besok Saja, Besok Lagi",
    "message": "Jangan membiasakan menunda pekerjaan.",
    "categoryCode": "A"
  },
  {
    "code": "ORPS004",
    "title": "Rumah Berantakan, Pikiran Ikut Berantakan",
    "message": "Kedisiplinan dimulai dari hal kecil.",
    "categoryCode": "A"
  },
  {
    "code": "ORPS005",
    "title": "Rajin Membuat Rencana, Malas Menjalankan",
    "message": "Rencana tanpa tindakan tidak menghasilkan apa-apa.",
    "categoryCode": "A"
  },
  {
    "code": "ORPS006",
    "title": "Mau Hidup Sehat, Tapi Pantang Menolak Gorengan",
    "message": "Konsistensi lebih penting daripada sekadar niat.",
    "categoryCode": "A"
  },
  {
    "code": "ORPS007",
    "title": "Waktu Luang Habis untuk Mengeluh",
    "message": "Gunakan waktu untuk mencari solusi.",
    "categoryCode": "A"
  },
  {
    "code": "ORPS008",
    "title": "Bangun Siang, Menyalahkan Nasib",
    "message": "Jangan menyalahkan keadaan atas kebiasaan sendiri.",
    "categoryCode": "A"
  },
  {
    "code": "ORPS009",
    "title": "Pekerjaan Kecil Selalu Diremehkan",
    "message": "Tanggung jawab besar dimulai dari hal sederhana.",
    "categoryCode": "A"
  },
  {
    "code": "ORPS010",
    "title": "Katanya Mau Produktif, Malah Rebahan",
    "message": "Disiplin membutuhkan usaha, bukan alasan.",
    "categoryCode": "A"
  },
  {
    "code": "ORPS011",
    "title": "Mulut Lebih Cepat daripada Otak",
    "message": "Berpikir sebelum berbicara.",
    "categoryCode": "B"
  },
  {
    "code": "ORPS012",
    "title": "Merasa Paling Benar, Padahal Belum Tentu",
    "message": "Belajar menerima pendapat orang lain.",
    "categoryCode": "B"
  },
  {
    "code": "ORPS013",
    "title": "Mudah Tersinggung, Sulit Introspeksi",
    "message": "Periksa diri sebelum menyalahkan orang lain.",
    "categoryCode": "B"
  },
  {
    "code": "ORPS014",
    "title": "Sabar di Status, Marah di Dunia Nyata",
    "message": "Kesabaran harus terlihat dalam tindakan.",
    "categoryCode": "B"
  },
  {
    "code": "ORPS015",
    "title": "Gengsi Minta Maaf, Berani Menyakiti",
    "message": "Rendah hati untuk mengakui kesalahan.",
    "categoryCode": "B"
  },
  {
    "code": "ORPS016",
    "title": "Paling Jago Menasihati, Paling Sulit Dinasehati",
    "message": "Nasihat harus dimulai dari diri sendiri.",
    "categoryCode": "B"
  },
  {
    "code": "ORPS017",
    "title": "Sedikit Dipuji, Langsung Merasa Hebat",
    "message": "Jangan biarkan pujian membuat sombong.",
    "categoryCode": "B"
  },
  {
    "code": "ORPS018",
    "title": "Marahnya Lama, Ingat Salahnya Sebentar",
    "message": "Belajar mengendalikan emosi dan memaafkan.",
    "categoryCode": "B"
  },
  {
    "code": "ORPS019",
    "title": "Tidak Mau Kalah dalam Segala Hal",
    "message": "Tidak semua hal harus dimenangkan.",
    "categoryCode": "B"
  },
  {
    "code": "ORPS020",
    "title": "Mengaku Sederhana, Selalu Ingin Dipuji",
    "message": "Ketulusan tidak membutuhkan pengakuan.",
    "categoryCode": "B"
  },
  {
    "code": "ORPS021",
    "title": "Teman Datang Saat Ada Maunya",
    "message": "Persahabatan sejati tidak hanya soal keuntungan.",
    "categoryCode": "C"
  },
  {
    "code": "ORPS022",
    "title": "Bercanda Kok Sampai Menyakiti?",
    "message": "Humor harus tetap menghormati perasaan orang.",
    "categoryCode": "C"
  },
  {
    "code": "ORPS023",
    "title": "Rahasia Teman Jadi Bahan Cerita",
    "message": "Jaga kepercayaan orang lain.",
    "categoryCode": "C"
  },
  {
    "code": "ORPS024",
    "title": "Baik di Depan, Membicarakan di Belakang",
    "message": "Jaga kejujuran dalam pergaulan.",
    "categoryCode": "C"
  },
  {
    "code": "ORPS025",
    "title": "Minta Tolong Selalu, Terima Kasih Tidak Pernah",
    "message": "Belajar menghargai bantuan orang.",
    "categoryCode": "C"
  },
  {
    "code": "ORPS026",
    "title": "Teman Berhasil, Kok Kita Malah Kesal?",
    "message": "Ikut bahagia atas keberhasilan orang lain.",
    "categoryCode": "C"
  },
  {
    "code": "ORPS027",
    "title": "Salah Paham Gara-Gara Pesan Singkat",
    "message": "Jangan cepat menyimpulkan tanpa klarifikasi.",
    "categoryCode": "C"
  },
  {
    "code": "ORPS028",
    "title": "Dekat Saat Senang, Hilang Saat Susah",
    "message": "Hadir dan peduli dalam keadaan sulit.",
    "categoryCode": "C"
  },
  {
    "code": "ORPS029",
    "title": "Tidak Sependapat Bukan Berarti Bermusuhan",
    "message": "Perbedaan pendapat tidak harus merusak hubungan.",
    "categoryCode": "C"
  },
  {
    "code": "ORPS030",
    "title": "Membantu Orang, Tapi Ingin Dipuji",
    "message": "Menolong dengan tulus tanpa menuntut balasan.",
    "categoryCode": "C"
  },
  {
    "code": "ORPS031",
    "title": "Gaji Baru Masuk, Dompet Sudah Menangis",
    "message": "Belajar mengatur pengeluaran.",
    "categoryCode": "D"
  },
  {
    "code": "ORPS032",
    "title": "Diskon Besar, Padahal Tidak Butuh",
    "message": "Hemat berarti membeli sesuai kebutuhan.",
    "categoryCode": "D"
  },
  {
    "code": "ORPS033",
    "title": "Utang Kecil, Ingatnya Bisa Hilang",
    "message": "Tunaikan kewajiban membayar utang.",
    "categoryCode": "D"
  },
  {
    "code": "ORPS034",
    "title": "Ingin Kaya, Tidak Mau Belajar Mengelola Uang",
    "message": "Kemampuan mengelola uang sama pentingnya dengan mencari uang.",
    "categoryCode": "D"
  },
  {
    "code": "ORPS035",
    "title": "Pamer Barang, Cicilan Menumpuk",
    "message": "Jangan memaksakan gaya hidup.",
    "categoryCode": "D"
  },
  {
    "code": "ORPS036",
    "title": "Rezeki Orang Lain Kok Dihitung Terus?",
    "message": "Fokus memperbaiki usaha sendiri.",
    "categoryCode": "D"
  },
  {
    "code": "ORPS037",
    "title": "Pinjam Uang, Menghindar Saat Ditagih",
    "message": "Bertanggung jawab atas janji keuangan.",
    "categoryCode": "D"
  },
  {
    "code": "ORPS038",
    "title": "Banyak Penghasilan, Tidak Punya Simpanan",
    "message": "Biasakan menyiapkan dana untuk masa depan.",
    "categoryCode": "D"
  },
  {
    "code": "ORPS039",
    "title": "Takut Kehilangan Uang, Lupa Kehilangan Waktu",
    "message": "Hargai waktu dan gunakan dengan bijak.",
    "categoryCode": "D"
  },
  {
    "code": "ORPS040",
    "title": "Sedikit Rezeki, Banyak Mengeluh",
    "message": "Belajar bersyukur tanpa berhenti berusaha.",
    "categoryCode": "D"
  },
  {
    "code": "ORPS041",
    "title": "Di Luar Ramah, di Rumah Gampang Marah",
    "message": "Keluarga juga berhak mendapat sikap terbaik.",
    "categoryCode": "E"
  },
  {
    "code": "ORPS042",
    "title": "Orang Tua Tidak Selamanya Ada",
    "message": "Hargai dan sayangi orang tua selagi ada.",
    "categoryCode": "E"
  },
  {
    "code": "ORPS043",
    "title": "Sibuk Bekerja, Lupa Mengobrol dengan Keluarga",
    "message": "Kehadiran lebih dari sekadar memenuhi kebutuhan materi.",
    "categoryCode": "E"
  },
  {
    "code": "ORPS044",
    "title": "Minta Dimengerti, Tidak Mau Mengerti",
    "message": "Hubungan membutuhkan saling memahami.",
    "categoryCode": "E"
  },
  {
    "code": "ORPS045",
    "title": "Hal Kecil yang Membuat Pasangan Bahagia",
    "message": "Perhatian sederhana bisa berarti besar.",
    "categoryCode": "E"
  },
  {
    "code": "ORPS046",
    "title": "Anak Tidak Butuh Orang Tua yang Selalu Marah",
    "message": "Didik dengan ketegasan dan kasih sayang.",
    "categoryCode": "E"
  },
  {
    "code": "ORPS047",
    "title": "Membandingkan Pasangan dengan Orang Lain",
    "message": "Hargai kelebihan pasangan sendiri.",
    "categoryCode": "E"
  },
  {
    "code": "ORPS048",
    "title": "Rumah Bukan Tempat Melampiaskan Emosi",
    "message": "Ciptakan suasana rumah yang aman dan nyaman.",
    "categoryCode": "E"
  },
  {
    "code": "ORPS049",
    "title": "Lupa Mengucapkan Terima Kasih kepada Keluarga",
    "message": "Jangan anggap pengorbanan keluarga sebagai kewajiban tanpa penghargaan.",
    "categoryCode": "E"
  },
  {
    "code": "ORPS050",
    "title": "Ingin Dihormati Anak, Tapi Tidak Memberi Contoh",
    "message": "Keteladanan lebih kuat daripada perintah.",
    "categoryCode": "E"
  },
  {
    "code": "ORPS051",
    "title": "Bohong Sedikit Katanya Tidak Apa-Apa",
    "message": "Kebohongan kecil bisa merusak kepercayaan.",
    "categoryCode": "F"
  },
  {
    "code": "ORPS052",
    "title": "Janji Tinggal Janji",
    "message": "Jaga ucapan dengan tindakan nyata.",
    "categoryCode": "F"
  },
  {
    "code": "ORPS053",
    "title": "Menyalahkan Orang Lain atas Kesalahan Sendiri",
    "message": "Berani bertanggung jawab.",
    "categoryCode": "F"
  },
  {
    "code": "ORPS054",
    "title": "Takut Mengaku Salah, Akhirnya Makin Rumit",
    "message": "Mengakui kesalahan lebih baik daripada menutupinya.",
    "categoryCode": "F"
  },
  {
    "code": "ORPS055",
    "title": "Bekerja Hanya Saat Dilihat Atasan",
    "message": "Integritas tetap penting meski tidak diawasi.",
    "categoryCode": "F"
  },
  {
    "code": "ORPS056",
    "title": "Mengambil yang Bukan Haknya",
    "message": "Hormati hak dan kepemilikan orang lain.",
    "categoryCode": "F"
  },
  {
    "code": "ORPS057",
    "title": "Satu Alasan untuk Menutupi Seribu Kesalahan",
    "message": "Berhenti mencari pembenaran.",
    "categoryCode": "F"
  },
  {
    "code": "ORPS058",
    "title": "Katanya Amanah, Tapi Sering Mengingkari",
    "message": "Kepercayaan harus dijaga.",
    "categoryCode": "F"
  },
  {
    "code": "ORPS059",
    "title": "Ingin Dipercaya, Tapi Tidak Bisa Menjaga Rahasia",
    "message": "Kepercayaan dibangun dari sikap konsisten.",
    "categoryCode": "F"
  },
  {
    "code": "ORPS060",
    "title": "Tidak Ada yang Melihat, Bukan Berarti Boleh",
    "message": "Tetap berbuat benar meski sendirian.",
    "categoryCode": "F"
  },
  {
    "code": "ORPS061",
    "title": "Hidup Orang Lain Terlihat Lebih Bahagia",
    "message": "Jangan membandingkan hidup dengan tampilan media sosial.",
    "categoryCode": "G"
  },
  {
    "code": "ORPS062",
    "title": "Semua Momen Harus Difoto Dulu",
    "message": "Nikmati momen tanpa selalu mengejar dokumentasi.",
    "categoryCode": "G"
  },
  {
    "code": "ORPS063",
    "title": "Komentar Pedas, Hati Tidak Pernah Diperiksa",
    "message": "Bijak sebelum berkomentar.",
    "categoryCode": "G"
  },
  {
    "code": "ORPS064",
    "title": "Berita Belum Jelas, Sudah Ikut Menyebarkan",
    "message": "Periksa kebenaran informasi sebelum membagikan.",
    "categoryCode": "G"
  },
  {
    "code": "ORPS065",
    "title": "Ponsel Dekat, Orang Terdekat Terabaikan",
    "message": "Beri perhatian kepada orang di sekitar.",
    "categoryCode": "G"
  },
  {
    "code": "ORPS066",
    "title": "Ingin Viral, Sampai Lupa Batas",
    "message": "Jangan mengorbankan etika demi popularitas.",
    "categoryCode": "G"
  },
  {
    "code": "ORPS067",
    "title": "Debat Panjang di Internet, Tidak Ada Hasil",
    "message": "Pilih perdebatan yang bermanfaat.",
    "categoryCode": "G"
  },
  {
    "code": "ORPS068",
    "title": "Terlalu Percaya pada Informasi yang Viral",
    "message": "Popularitas bukan jaminan kebenaran.",
    "categoryCode": "G"
  },
  {
    "code": "ORPS069",
    "title": "Sibuk Melihat Kehidupan Orang, Lupa Memperbaiki Diri",
    "message": "Fokus pada perkembangan diri.",
    "categoryCode": "G"
  },
  {
    "code": "ORPS070",
    "title": "Punya Banyak Pengikut, Tapi Sedikit Kepedulian",
    "message": "Nilai seseorang bukan jumlah pengikutnya.",
    "categoryCode": "G"
  },
  {
    "code": "ORPS071",
    "title": "Rajin Mengingatkan, Lupa Memperbaiki Diri",
    "message": "Nasihat agama juga harus diterapkan sendiri.",
    "categoryCode": "H"
  },
  {
    "code": "ORPS072",
    "title": "Ibadah Bukan Hanya Saat Sedang Susah",
    "message": "Jaga kedekatan dengan Allah dalam segala keadaan.",
    "categoryCode": "H"
  },
  {
    "code": "ORPS073",
    "title": "Sedekah Sedikit, Mengeluhnya Banyak",
    "message": "Berbagi sesuai kemampuan dengan ikhlas.",
    "categoryCode": "H"
  },
  {
    "code": "ORPS074",
    "title": "Takut Rezeki Kurang, Lupa Bersyukur",
    "message": "Syukur dan ikhtiar harus berjalan bersama.",
    "categoryCode": "H"
  },
  {
    "code": "ORPS075",
    "title": "Rajin Beribadah, Tapi Masih Suka Merendahkan",
    "message": "Ibadah seharusnya membentuk akhlak yang baik.",
    "categoryCode": "H"
  },
  {
    "code": "ORPS076",
    "title": "Doa Terus, Usaha Belum Dimulai",
    "message": "Sertai doa dengan ikhtiar.",
    "categoryCode": "H"
  },
  {
    "code": "ORPS077",
    "title": "Mudah Menilai Dosa Orang Lain",
    "message": "Hindari merasa paling suci dan mudah menghakimi.",
    "categoryCode": "H"
  },
  {
    "code": "ORPS078",
    "title": "Memaafkan Itu Mudah Diucapkan",
    "message": "Belajar melepaskan dendam secara bertahap.",
    "categoryCode": "H"
  },
  {
    "code": "ORPS079",
    "title": "Berbuat Baik Tidak Harus Menunggu Kaya",
    "message": "Kebaikan bisa dimulai dari hal sederhana.",
    "categoryCode": "H"
  },
  {
    "code": "ORPS080",
    "title": "Takut Kehilangan Dunia, Lupa Mempersiapkan Akhirat",
    "message": "Seimbangkan urusan dunia dan akhirat.",
    "categoryCode": "H"
  },
  {
    "code": "ORPS081",
    "title": "Gagal Sekali, Langsung Menyerah",
    "message": "Kegagalan adalah bagian dari proses belajar.",
    "categoryCode": "I"
  },
  {
    "code": "ORPS082",
    "title": "Terlalu Takut Memulai",
    "message": "Keberanian dimulai dari langkah pertama.",
    "categoryCode": "I"
  },
  {
    "code": "ORPS083",
    "title": "Melihat Orang Sukses, Lupa Prosesnya",
    "message": "Setiap keberhasilan memiliki perjalanan.",
    "categoryCode": "I"
  },
  {
    "code": "ORPS084",
    "title": "Ingin Cepat Berhasil, Tidak Sabar Berproses",
    "message": "Hargai proses dan konsistensi.",
    "categoryCode": "I"
  },
  {
    "code": "ORPS085",
    "title": "Selalu Merasa Kurang Mampu",
    "message": "Kenali kemampuan dan kembangkan diri.",
    "categoryCode": "I"
  },
  {
    "code": "ORPS086",
    "title": "Terlalu Banyak Mendengar Omongan Orang",
    "message": "Jangan biarkan penilaian orang mengendalikan hidup.",
    "categoryCode": "I"
  },
  {
    "code": "ORPS087",
    "title": "Istirahat Bukan Berarti Malas",
    "message": "Kenali batas kemampuan dan jaga keseimbangan.",
    "categoryCode": "I"
  },
  {
    "code": "ORPS088",
    "title": "Tidak Semua Kesempatan Harus Diambil",
    "message": "Belajar menentukan prioritas.",
    "categoryCode": "I"
  },
  {
    "code": "ORPS089",
    "title": "Sibuk Mengejar Kesempurnaan, Tidak Pernah Selesai",
    "message": "Lebih baik berkembang daripada menunggu sempurna.",
    "categoryCode": "I"
  },
  {
    "code": "ORPS090",
    "title": "Umur Bertambah, Kebiasaan Tidak Berubah",
    "message": "Gunakan waktu untuk terus memperbaiki diri.",
    "categoryCode": "I"
  },
  {
    "code": "ORPS091",
    "title": "Kita Sibuk Mengejar, Tapi Lupa Menikmati",
    "message": "Hargai perjalanan hidup, bukan hanya tujuan.",
    "categoryCode": "J"
  },
  {
    "code": "ORPS092",
    "title": "Tidak Semua yang Hilang Harus Dikejar Kembali",
    "message": "Belajar menerima hal yang sudah berlalu.",
    "categoryCode": "J"
  },
  {
    "code": "ORPS093",
    "title": "Orang Baik Belum Tentu Selalu Disukai",
    "message": "Tetap berbuat baik tanpa bergantung pada penilaian orang.",
    "categoryCode": "J"
  },
  {
    "code": "ORPS094",
    "title": "Hidup Bukan Perlombaan Siapa Paling Cepat",
    "message": "Setiap orang memiliki perjalanan berbeda.",
    "categoryCode": "J"
  },
  {
    "code": "ORPS095",
    "title": "Semakin Banyak Tahu, Seharusnya Semakin Rendah Hati",
    "message": "Ilmu seharusnya melahirkan kebijaksanaan.",
    "categoryCode": "J"
  },
  {
    "code": "ORPS096",
    "title": "Kita Mudah Melupakan Kebaikan Orang",
    "message": "Biasakan mengingat kebaikan dan menghargai sesama.",
    "categoryCode": "J"
  },
  {
    "code": "ORPS097",
    "title": "Tidak Semua Perpisahan Berarti Permusuhan",
    "message": "Berpisah dengan baik adalah bentuk kedewasaan.",
    "categoryCode": "J"
  },
  {
    "code": "ORPS098",
    "title": "Yang Sederhana Kadang Justru Paling Berharga",
    "message": "Kebahagiaan tidak selalu berasal dari kemewahan.",
    "categoryCode": "J"
  },
  {
    "code": "ORPS099",
    "title": "Jangan Menunggu Kehilangan untuk Menghargai",
    "message": "Hargai orang dan kesempatan selagi masih ada.",
    "categoryCode": "J"
  },
  {
    "code": "ORPS100",
    "title": "Obrolan Selesai, Pesannya Jangan Dilupakan",
    "message": "Jadikan pelajaran hidup sebagai tindakan nyata.",
    "categoryCode": "J"
  }
]
  };

  window.TKS_ORPS_SEED = Object.freeze(ORPS_SEED);
})();
