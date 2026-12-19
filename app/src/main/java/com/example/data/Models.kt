package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class DraftType(val label: String) {
    IDEA("Ide"),
    SCRIPT("Narasi"),
    VISUAL_PROMPT("Visual");

    companion object {
        fun fromRaw(raw: String): DraftType =
            entries.firstOrNull { it.name == raw } ?: IDEA
    }
}

enum class ContentTone(val label: String, val instruction: String) {
    HANGAT("Hangat & Empati", "Nada lembut, hangat, merangkul pembaca tanpa menghakimi"),
    TEGAS_ELEGAN("Tegas & Elegan", "Nada tegas namun beradab, padat makna, dan berwibawa"),
    STORYTELLING("Storytelling", "Gaya bercerita yang dekat dengan keseharian, mengalir, dan menyentuh emosi"),
    ILMIAH_RINGAN("Ilmiah Ringan", "Berbasis hikmah dan dalil yang mudah dipahami masyarakat awam"),
    POETIK("Poetik & Teduh", "Kalimat puitis yang menenangkan hati, pendek, dan membekas");

    companion object {
        fun fromRaw(raw: String): ContentTone =
            entries.firstOrNull { it.name == raw } ?: HANGAT
    }
}

@Keep
@IgnoreExtraProperties
data class BrandKit(
    @DocumentId val id: String = "profile",
    val userId: String = "",
    val studioName: String = "Dakwah Studio",
    val accountHandle: String = "@namakonten.id",
    val tagline: String = "Pengingat harian yang menenangkan hati",
    val defaultTone: String = ContentTone.HANGAT.name,
    val defaultCta: String = "Simpan & bagikan jika bermanfaat. Follow untuk pengingat harian lainnya.",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DakwahDraft(
    @DocumentId val id: String = "",
    val userId: String = "",
    val draftType: String = DraftType.IDEA.name,
    val title: String = "",
    val category: String = "",
    val framework: String = "",
    val content: String = "",
    val promptSummary: String = "",
    val favorite: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// Domain DTOs parsed from Gemini structured JSON responses
data class GeneratedIdea(
    val title: String,
    val angle: String,
    val hook: String,
    val suggestedFramework: String,
    val impactNote: String
)

data class CarouselSlide(
    val slideNumber: Int,
    val title: String,
    val body: String,
    val visualCue: String
)

data class GeneratedScript(
    val headline: String,
    val framework: String,
    val slides: List<CarouselSlide>,
    val caption: String,
    val hashtags: List<String>,
    val cta: String
) {
    fun formatForCopy(brandHandle: String): String = buildString {
        appendLine(headline)
        appendLine("Framework: $framework")
        appendLine()
        slides.forEach { slide ->
            appendLine("[Slide ${slide.slideNumber}] ${slide.title}")
            appendLine(slide.body)
            appendLine("Arahan visual: ${slide.visualCue}")
            appendLine()
        }
        appendLine("CTA: $cta")
        if (brandHandle.isNotBlank()) {
            appendLine("Watermark: $brandHandle")
        }
        appendLine()
        appendLine("Caption:")
        appendLine(caption)
        if (hashtags.isNotEmpty()) {
            appendLine()
            appendLine(hashtags.joinToString(" "))
        }
    }.trim()
}

data class GeneratedVisualPrompt(
    val title: String,
    val englishPrompt: String,
    val negativePrompt: String,
    val styleNotes: String,
    val lightingGuide: String,
    val aspectRatio: String
) {
    fun formatForCopy(): String = buildString {
        appendLine("PROMPT (EN):")
        appendLine(englishPrompt)
        appendLine()
        appendLine("NEGATIVE PROMPT:")
        appendLine(negativePrompt)
        appendLine()
        appendLine("Rasio: $aspectRatio | Pencahayaan: $lightingGuide")
        appendLine("Catatan Gaya: $styleNotes")
    }.trim()
}

data class CopywritingFramework(
    val id: String,
    val name: String,
    val shortDesc: String
)

object StudioCatalog {
    val ideaAngles = listOf(
        "Storytelling",
        "Kalender Hijriyah",
        "Bantahan Miskonsepsi",
        "Muhasabah Harian",
        "Fiqih Praktis",
        "Adab & Keluarga"
    )

    val hijriMoments = listOf(
        "Muhasabah Jumat",
        "Ramadhan & Sahur",
        "10 Hari Dzulhijjah",
        "Tahun Baru Hijriyah",
        "Puasa Senin-Kamis",
        "Maulid & Sirah"
    )

    // 15 proven frameworks for dakwah carousel storytelling
    val frameworks = listOf(
        CopywritingFramework("PAS", "PAS", "Problem - Agitate - Solution"),
        CopywritingFramework("AIDA", "AIDA", "Attention - Interest - Desire - Action"),
        CopywritingFramework("OPEN_LOOP", "Open Loop", "Penasaran di awal, jawaban di akhir"),
        CopywritingFramework("BAB", "BAB", "Before - After - Bridge"),
        CopywritingFramework("STORY_REFLEKTIF", "Storytelling", "Kisah nyata penuh hikmah & jeda"),
        CopywritingFramework("MISKONSEPSI", "Mitos vs Fakta", "Luruskan salah paham secara lembut"),
        CopywritingFramework("KESALAHAN_UMUM", "3 Kesalahan", "Kesalahan umum + cara memperbaiki"),
        CopywritingFramework("QA_MUHASABAH", "Q&A Muhasabah", "Tanya jawab batin yang relevan"),
        CopywritingFramework("SURAT_DIRI", "Surat untuk Diri", "Refleksi personal orang pertama"),
        CopywritingFramework("LISTICLE_AMALAN", "Daftar Amalan", "Poin praktis mudah langsung diamalkan"),
        CopywritingFramework("HOOK_KONTRAS", "Hook Kontras", "Bandingkan dua kebiasaan berbeda"),
        CopywritingFramework("DALIL_APLIKASI", "Dalil & Aksi", "Prinsip syariat ke langkah nyata"),
        CopywritingFramework("TIMELINE_HIJRIYAH", "Momentum Hijriyah", "Kaitkan waktu istimewa dengan amal"),
        CopywritingFramework("DOA_MAKNA", "Bedah Doa", "Makna lembut di balik doa pilihan"),
        CopywritingFramework("RINGKASAN_KAJIAN", "Intisari Ilmu", "Rangkum pesan besar jadi slide ringkas")
    )

    val visualStyles = listOf(
        "Arsitektur Islami",
        "Flat Lay Jurnal & Teh",
        "Lanskap Alam Tenang",
        "Geometri Mashrabiya",
        "Lentera Senja Minimalis",
        "Editorial Travertine"
    )

    val aspectRatios = listOf(
        "4:5" to "Carousel IG",
        "9:16" to "Story / Reels",
        "1:1" to "Feed Persegi",
        "16:9" to "Thumbnail / Banner"
    )

    val lightingMoods = listOf(
        "Golden Hour Hangat",
        "Fajar Lembut Berkabut",
        "Bayangan Kisi Siang",
        "Senja Tenang Emerald",
        "Cahaya Lentera Malam"
    )

    val visualScenePresets = listOf(
        "Bukit pasir tenang saat fajar",
        "Lengkungan masjid bermandikan cahaya",
        "Jurnal terbuka & teh hangat",
        "Bayangan kisi mashrabiya di dinding",
        "Lentera kuningan di beranda senja"
    )

    val voicePersonas = listOf(
        VoicePersona("Charon", "Charon", VoiceGender.MALE, "Tenang, dalam & berwibawa untuk muhasabah"),
        VoicePersona("Orus", "Orus", VoiceGender.MALE, "Tegas, jelas & mantap untuk edukasi"),
        VoicePersona("Fenrir", "Fenrir", VoiceGender.MALE, "Hangat & penuh semangat untuk motivasi"),
        VoicePersona("Puck", "Puck", VoiceGender.MALE, "Ringan, ramah & akrab untuk Reels santai"),
        VoicePersona("Aoede", "Aoede", VoiceGender.FEMALE, "Lembut, teduh & natural untuk refleksi"),
        VoicePersona("Kore", "Kore", VoiceGender.FEMALE, "Tegas, jernih & meyakinkan untuk kajian"),
        VoicePersona("Zephyr", "Zephyr", VoiceGender.FEMALE, "Cerah, halus & hangat untuk storytelling"),
        VoicePersona("Leda", "Leda", VoiceGender.FEMALE, "Anggun, puitis & menenangkan hati")
    )

    val voiceLanguages = listOf(
        VoiceLanguage("id-ID", "Indonesia", "ID"),
        VoiceLanguage("en-US", "English", "EN"),
        VoiceLanguage("ar-EG", "العربية (Arab)", "AR"),
        VoiceLanguage("ms-MY", "Melayu", "MY"),
        VoiceLanguage("tr-TR", "Türkçe", "TR"),
        VoiceLanguage("ja-JP", "日本語", "JP")
    )

    val voiceStyles = listOf(
        "Tenang & Merenung",
        "Hangat & Bercerita",
        "Tegas & Berwibawa",
        "Semangat & Menginspirasi"
    )

    val voiceSamples = listOf(
        "Muhasabah singkat" to "Terkadang hati kita bukan lelah karena pekerjaan, melainkan karena terlalu banyak memikul sesuatu yang seharusnya kita titipkan kepada Allah.",
        "Pengingat Jumat" to "Jangan lupa bershalawat hari ini. Semoga setiap langkah kecil kita diberkahi, dilapangkan rezekinya, dan diberi ketenangan hati.",
        "English reminder" to "Peace does not come when life becomes easy. It begins the moment your heart remembers who is always in control."
    )
}

enum class VoiceGender(val label: String) {
    MALE("Pria"),
    FEMALE("Wanita")
}

data class VoicePersona(
    val id: String,
    val name: String,
    val gender: VoiceGender,
    val description: String
)

data class VoiceLanguage(
    val code: String,
    val label: String,
    val shortCode: String
)

data class GeneratedVoiceOver(
    val filePath: String,
    val voiceName: String,
    val genderLabel: String,
    val languageLabel: String,
    val durationSec: Float
)

// --- v2.0.0 Studio Modes, Modesty Toggle, Version History & Video Storyboard ---

const val APP_VERSION = "v2.0.0"

data class VersionEntry(
    val version: String,
    val date: String,
    val summary: String
)

enum class ModestyMode(
    val label: String,
    val shortLabel: String,
    val description: String,
    val promptDirective: String,
    val defaultNegative: String
) {
    STRICT_FACELESS(
        label = "Ketat Faceless (Syariat)",
        shortLabel = "Faceless",
        description = "Tanpa wajah, tanpa sosok manusia/makhluk bernyawa.",
        promptDirective = "STRICTLY FACELESS and aniconic (100% Sharia-compliant): NO human faces, NO human figures, NO silhouettes of people, NO animals or living creatures. Focus purely on Islamic architecture, nature, objects, light, calligraphy textures, and geometric shadows.",
        defaultNegative = "human face, portrait, person, human figure, silhouette of people, hands, body, animals, birds, living creatures, text, watermark, blurry, low quality"
    ),
    MODEST_SILHOUETTE(
        label = "Moderat (Siluet / Belakang)",
        shortLabel = "Moderat",
        description = "Tanpa detail wajah jelas; boleh punggung atau siluet jauh.",
        promptDirective = "MODEST visual framing: NO visible facial features, NO close-up faces, NO eye/nose/mouth details. If a human presence appears for storytelling, show ONLY distant silhouette, rear view (from behind), or gentle blurred figure in modest clothing.",
        defaultNegative = "detailed face, front-facing portrait, eyes, close-up human face, revealing clothing, text, watermark, deformed anatomy, low quality"
    ),
    OPEN_GENERAL(
        label = "Bebas / Umum",
        shortLabel = "Bebas",
        description = "Boleh menampilkan wajah & karakter untuk konten umum.",
        promptDirective = "General cinematic storytelling framing: expressive characters and faces are allowed when suitable for the scene, kept respectful, well-lit, and tasteful.",
        defaultNegative = "text, watermark, signature, distorted face, extra limbs, low quality, blurry, nsfw, gore"
    )
}

enum class StudioMode(
    val code: String,
    val label: String,
    val requirement: String,
    val description: String
) {
    MODE_A_FREE(
        code = "Opsi A",
        label = "Mode Gratis (Semua Akun)",
        requirement = "Tanpa billing",
        description = "Storyboard dialog + prompt gambar/video per scene + Voice Over."
    ),
    MODE_B_AI_IMAGE(
        code = "Opsi B",
        label = "Mode AI Image",
        requirement = "Perlu billing Blaze",
        description = "Semua fitur Opsi A + tombol generate gambar AI langsung per scene."
    ),
    MODE_C_MOTION(
        code = "Opsi C",
        label = "Mode Motion Video",
        requirement = "Animasi & Audio",
        description = "Pratinjau & rakit slideshow bergerak (Ken Burns + subtitle + audio scene)."
    )
}

enum class VideoFormat(val label: String, val shortDesc: String) {
    DIALOGUE("Video Berdialog", "Multi-karakter & ganti suara"),
    CAROUSEL_MOTION("Video Carousel", "Narasi slide-by-slide bergerak")
}

data class VideoGenre(
    val id: String,
    val name: String,
    val badge: String,
    val description: String
)

data class VideoScene(
    val sceneNumber: Int,
    val durationSec: Int,
    val speaker: String,
    val dialogue: String,
    val suggestedVoiceId: String,
    val imagePromptEn: String,
    val videoPromptEn: String,
    val negativePrompt: String
)

data class GeneratedStoryboard(
    val title: String,
    val genre: String,
    val formatLabel: String,
    val aspectRatio: String,
    val synopsis: String,
    val scenes: List<VideoScene>,
    val cta: String
) {
    fun formatForCopy(): String = buildString {
        appendLine("$title ($genre • $formatLabel • $aspectRatio)")
        appendLine(synopsis)
        appendLine()
        scenes.forEach { s ->
            appendLine("[Scene ${s.sceneNumber} • ${s.durationSec} dtk] ${s.speaker} (${s.suggestedVoiceId})")
            appendLine("Dialog: \"${s.dialogue}\"")
            appendLine("Image Prompt (EN): ${s.imagePromptEn}")
            appendLine("Video Prompt (EN): ${s.videoPromptEn}")
            appendLine("Negative: ${s.negativePrompt}")
            appendLine()
        }
        append("CTA: $cta")
    }.trim()
}

object StudioV2Catalog {
    val videoGenres = listOf(
        VideoGenre("islamic", "Kisah Islami & Hikmah", "POPULER", "Teladan sahabat, adab, muhasabah & renungan hati"),
        VideoGenre("history", "Sejarah & Peradaban", "RETENSI", "Peradaban dunia, kerajaan Nusantara & kisah masa lalu"),
        VideoGenre("psychology", "Psikologi & Self-Dev", "POPULER", "Ketenangan batin, kebiasaan baik & perilaku manusia"),
        VideoGenre("education", "Edukasi & Sains Modern", "CERDAS", "Fakta ilmiah, teknologi & alam semesta sederhana"),
        VideoGenre("business", "Bisnis & Keuangan", "HIGH RPM", "Strategi dagang halal, ekonomi & kisah usaha"),
        VideoGenre("mystery", "Misteri & Investigasi", "VIRAL", "Arsip unik, fenomena alam & storytelling penuh rasa ingin tahu"),
        VideoGenre("family", "Nilai Kehidupan & Keluarga", "HANGAT", "Parenting, pasangan, orang tua & keteduhan rumah"),
        VideoGenre("biography", "Biografi Tokoh Dunia", "INSPIRATIF", "Perjalanan hidup ilmuwan & tokoh berpengaruh"),
        VideoGenre("drama", "Drama & Dialog Inspiratif", "SERU", "Percakapan dua tokoh dengan pesan moral mendalam"),
        VideoGenre("kids", "Dongeng & Animasi Anak", "RAMAH ANAK", "Cerita fabel lembut penuh pesan kebaikan"),
        VideoGenre("health", "Kesehatan & Gaya Hidup", "HARIAN", "Tidur berkualitas, pola hidup sehat & kebugaran"),
        VideoGenre("culture", "Budaya & Nusantara", "LOKAL", "Kearifan lokal, sejarah daerah & tradisi positif")
    )

    val changelog = listOf(
        VersionEntry(
            version = "v2.0.0",
            date = "Terbaru",
            summary = "Mode Opsi A/B/C, Toggle Muslim Faceless/Moderat/Bebas, Video Berdialog & Carousel (12 Genre), Saran AI di setiap isian, Prompt & Generate Gambar AI per Scene, serta 10 API Key rotasi otomatis (Web) dan Render Video Motion .webm (Web)."
        ),
        VersionEntry(
            version = "v1.2.0",
            date = "Sebelumnya",
            summary = "Studio Voice Over dengan 8 suara pria & wanita (Charon, Orus, Fenrir, Puck, Aoede, Kore, Zephyr, Leda), 6 bahasa, 4 gaya intonasi, ekspor WAV."
        ),
        VersionEntry(
            version = "v1.1.0",
            date = "Sebelumnya",
            summary = "Migrasi model ke gemini-3.5-flash-lite & gemini-4-hydrogen, preset visual cepat, auto-scroll hasil, dan panduan GitHub Pages."
        ),
        VersionEntry(
            version = "v1.0.0",
            date = "Rilis Awal",
            summary = "Ide Generator, Copywriter 15 Framework, Visual Studio Faceless Prompts, Brand Kit white-label & Pustaka."
        )
    )
}

