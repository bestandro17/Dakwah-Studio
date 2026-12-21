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
        // 15 Male Voices
        VoicePersona("Charon", "Charon", VoiceGender.MALE, "Tenang, informatif & berwibawa untuk muhasabah/dokumenter"),
        VoicePersona("Orus", "Orus", VoiceGender.MALE, "Tegas, jelas & mantap untuk edukasi & sejarah"),
        VoicePersona("Fenrir", "Fenrir", VoiceGender.MALE, "Hangat, bersemangat & dramatis untuk motivasi"),
        VoicePersona("Puck", "Puck", VoiceGender.MALE, "Ringan, ceria & akrab untuk Reels/Shorts santai"),
        VoicePersona("Enceladus", "Enceladus", VoiceGender.MALE, "Lembut, berbisik tenang untuk misteri/renungan malam"),
        VoicePersona("Iapetus", "Iapetus", VoiceGender.MALE, "Jernih, artikulatif & rapi untuk narasi sains/berita"),
        VoicePersona("Umbriel", "Umbriel", VoiceGender.MALE, "Santai, natural & bersahabat untuk storytelling"),
        VoicePersona("Algieba", "Algieba", VoiceGender.MALE, "Halus, elegan & profesional untuk bisnis/biografi"),
        VoicePersona("Algenib", "Algenib", VoiceGender.MALE, "Berat, serak sinematik untuk horor/epos sejarah"),
        VoicePersona("Rasalgethi", "Rasalgethi", VoiceGender.MALE, "Informatif, tenang & meyakinkan untuk ulasan mendalam"),
        VoicePersona("Alnilam", "Alnilam", VoiceGender.MALE, "Kuat, mantap & tegas untuk pidato/kutipan besar"),
        VoicePersona("Schedar", "Schedar", VoiceGender.MALE, "Stabil, seimbang & netral untuk narator utama"),
        VoicePersona("Achird", "Achird", VoiceGender.MALE, "Ramah, hangat & dekat untuk konten keluarga/anak"),
        VoicePersona("Zubenelgenubi", "Zubenelgenubi", VoiceGender.MALE, "Kasual, obrolan santai untuk dialog tokoh muda"),
        VoicePersona("Sadaltager", "Sadaltager", VoiceGender.MALE, "Berwawasan, bijak & dewasa untuk guru/ulama"),
        // 15 Female Voices
        VoicePersona("Aoede", "Aoede", VoiceGender.FEMALE, "Lembut, sejuk & natural untuk refleksi hati"),
        VoicePersona("Kore", "Kore", VoiceGender.FEMALE, "Tegas, jernih & meyakinkan untuk kajian/edukasi"),
        VoicePersona("Zephyr", "Zephyr", VoiceGender.FEMALE, "Cerah, jernih & hangat untuk storytelling"),
        VoicePersona("Leda", "Leda", VoiceGender.FEMALE, "Muda, anggun & hidup untuk dongeng/dialog"),
        VoicePersona("Callirrhoe", "Callirrhoe", VoiceGender.FEMALE, "Santai, mengalir & akrab untuk vlog/carousel"),
        VoicePersona("Autonoe", "Autonoe", VoiceGender.FEMALE, "Terang, optimis & segar untuk motivasi pagi"),
        VoicePersona("Despina", "Despina", VoiceGender.FEMALE, "Halus, menenangkan & mewah untuk narasi puitis"),
        VoicePersona("Erinome", "Erinome", VoiceGender.FEMALE, "Sangat jernih & artikulatif untuk berita/fakta"),
        VoicePersona("Laomedeia", "Laomedeia", VoiceGender.FEMALE, "Ceria, dinamis & ekspresif untuk konten viral"),
        VoicePersona("Achernar", "Achernar", VoiceGender.FEMALE, "Lembut, pelan & teduh untuk doa/muhasabah malam"),
        VoicePersona("Gacrux", "Gacrux", VoiceGender.FEMALE, "Dewasa, matang & bijaksana untuk tokoh ibu/mentor"),
        VoicePersona("Pulcherrima", "Pulcherrima", VoiceGender.FEMALE, "Maju, percaya diri & tegas untuk presentasi"),
        VoicePersona("Vindemiatrix", "Vindemiatrix", VoiceGender.FEMALE, "Lembut, empatik & penuh kasih untuk kisah keluarga"),
        VoicePersona("Sadachbia", "Sadachbia", VoiceGender.FEMALE, "Lincah, ekspresif & penuh energi untuk drama/komedi"),
        VoicePersona("Sulafat", "Sulafat", VoiceGender.FEMALE, "Hangat, merangkul & dalam untuk storytelling emosional")
    )

    val voiceLanguages = listOf(
        VoiceLanguage("id-ID", "Indonesia", "ID"),
        VoiceLanguage("en-US", "English", "EN"),
        VoiceLanguage("zh-CN", "Mandarin (中文)", "ZH"),
        VoiceLanguage("ja-JP", "Jepang (日本語)", "JP"),
        VoiceLanguage("su-ID", "Basa Sunda", "SU"),
        VoiceLanguage("jv-ID", "Basa Jawa", "JV"),
        VoiceLanguage("hi-IN", "India (हिन्दी)", "HI"),
        VoiceLanguage("ru-RU", "Rusia (Русский)", "RU"),
        VoiceLanguage("ar-EG", "Arab (العربية)", "AR"),
        VoiceLanguage("ms-MY", "Melayu (Malaysia)", "MY"),
        VoiceLanguage("id-MY", "Campuran Melayu & ID", "ID+MY")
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

// --- v2.11.0 43 Genre (+8 Wisata/Relaksasi/Gaya), Poster Hollywood + Upload, Gaya Visual Deskriptif, Audit ON/OFF, Default 10 dtk, Dashboard Produksi ---

const val APP_VERSION = "v2.13.0"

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
    val defaultNegative: String,
    val dnaGuidance: String
) {
    STRICT_FACELESS(
        label = "Ketat Faceless (Syariat)",
        shortLabel = "Faceless",
        description = "Tanpa wajah, tanpa sosok manusia/makhluk bernyawa.",
        promptDirective = "STRICTLY FACELESS and aniconic (100% Sharia-compliant): NO human faces, NO human figures, NO silhouettes of people, NO animals or living creatures. Focus purely on Islamic architecture, nature, objects, light, calligraphy textures, and geometric shadows.",
        defaultNegative = "human face, portrait, person, human figure, silhouette of people, hands, body, animals, birds, living creatures, text, watermark, blurry, low quality",
        dnaGuidance = "Kunci Arsitektur, Objek & Palet Warna (tanpa wajah/sosok manusia)."
    ),
    MODEST_SILHOUETTE(
        label = "Moderat (Siluet / Belakang)",
        shortLabel = "Moderat",
        description = "Tanpa detail wajah jelas; boleh punggung atau siluet jauh.",
        promptDirective = "MODEST visual framing: NO visible facial features, NO close-up faces, NO eye/nose/mouth details. If a human presence appears for storytelling, show ONLY distant silhouette, rear view (from behind), or gentle blurred figure in modest clothing.",
        defaultNegative = "detailed face, front-facing portrait, eyes, close-up human face, revealing clothing, text, watermark, deformed anatomy, low quality",
        dnaGuidance = "Kunci Busana Syar'i, Jilbab/Pakaian, Postur & Siluet (tanpa detail wajah)."
    ),
    OPEN_GENERAL(
        label = "Bebas / Umum",
        shortLabel = "Bebas",
        description = "Boleh menampilkan wajah & karakter untuk konten umum.",
        promptDirective = "General cinematic storytelling framing: expressive characters and faces are allowed when suitable for the scene, kept respectful, well-lit, and tasteful.",
        defaultNegative = "text, watermark, signature, distorted face, extra limbs, low quality, blurry, nsfw, gore",
        dnaGuidance = "Kunci Wajah, Usia, Ekspresi, Busana & Fisik Karakter."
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
        label = "Mode Gratis (Prompt & Audio)",
        requirement = "Tanpa billing",
        description = "Storyboard dialog + 4 prompt shot/adegan + SEO & Thumbnail + Voice Over."
    ),
    MODE_B_AI_IMAGE(
        code = "Opsi B",
        label = "Mode AI Image (3 Engine)",
        requirement = "CF Gratis / Blaze",
        description = "Semua fitur Opsi A + generate gambar per shot (Cloudflare FLUX.1, Gemini API, atau Google Flow)."
    ),
    MODE_C_MOTION(
        code = "Opsi C",
        label = "Mode Motion Video",
        requirement = "Animasi & Audio",
        description = "Pratinjau & rakit slideshow bergerak (Ken Burns + subtitle + audio multi-suara)."
    )
}

enum class ImageEngineBackend(
    val label: String,
    val shortLabel: String,
    val badge: String,
    val description: String
) {
    CLOUDFLARE_WORKER(
        label = "Cloudflare Worker (FLUX.1)",
        shortLabel = "CF FLUX.1",
        badge = "GRATIS",
        description = "Gratis via Worker pribadi (pool rotasi otomatis hingga 10 URL)."
    ),
    GEMINI_API(
        label = "Gemini API (Nano Banana)",
        shortLabel = "Gemini",
        badge = "PRO",
        description = "Kualitas sinematik via Firebase AI Logic (membutuhkan billing Blaze)."
    ),
    GOOGLE_FLOW(
        label = "Google Flow (Handoff)",
        shortLabel = "Flow",
        badge = "VIDEO AI",
        description = "Salin prompt siap pakai & buka Google Flow untuk video/gambar bergerak."
    )
}

enum class VideoFormat(val label: String, val shortDesc: String) {
    MOVIE_STORYTELLING("Film Storytelling", "Video bergerak + narator sinematik"),
    DIALOGUE("Video Berdialog", "Multi-karakter & ganti suara"),
    CAROUSEL_MOTION("Video Carousel", "Narasi slide-by-slide bergerak")
}

data class ActivityLogEntry(
    val timestamp: String,
    val category: String,
    val title: String,
    val detail: String
)

enum class VideoWorkflowMode(val label: String) {
    SINGLE("Video Tunggal"),
    SERIES("Drama Berseri"),
    AUTO_DRACIN("Auto-Dracin")
}

enum class BatchFilterMode(val label: String) {
    ALL("Semua"),
    PENDING("Belum Jadi"),
    IMAGES_ONLY("Hanya Gambar"),
    AUDIO_ONLY("Hanya Audio")
}

data class VideoDurationOption(
    val minutes: Int,
    val label: String,
    val tag: String,
    val sceneCount: Int
)

data class VideoGenre(
    val id: String,
    val name: String,
    val badge: String,
    val description: String,
    val icon: String = "🎬",
    val group: String = "CORE",
    val accentStart: Long = 0xFF0B4232,
    val accentEnd: Long = 0xFF1E6E52
)

data class VisualStylePreset(
    val id: String,
    val name: String,
    val promptSuffix: String,
    val icon: String = "🎨",
    val shortDesc: String = "",
    val accentStart: Long = 0xFF0B4232,
    val accentEnd: Long = 0xFF1E6E52
)

enum class ProjectStatus(val label: String, val icon: String) {
    IN_PROGRESS("Berjalan", "▶"),
    COMPLETED("Selesai", "✓"),
    PAUSED("Jeda", "⏸"),
    IDEA("Ide / Draf", "💡");

    companion object {
        fun fromRaw(raw: String): ProjectStatus = entries.firstOrNull { it.name == raw } ?: IN_PROGRESS
    }
}

data class ProjectChecklistItem(
    val id: String,
    val label: String,
    val done: Boolean = false,
    val dueDate: String = ""
)

fun defaultProjectChecklist(): List<ProjectChecklistItem> = listOf(
    ProjectChecklistItem("idea", "Ide & Konsep"),
    ProjectChecklistItem("script", "Naskah / Dialog"),
    ProjectChecklistItem("storyboard", "Storyboard & Prompt"),
    ProjectChecklistItem("visual", "Gambar / Visual"),
    ProjectChecklistItem("voice", "Voice Over / Audio"),
    ProjectChecklistItem("edit", "Editing / Render"),
    ProjectChecklistItem("publish", "Upload / Publish")
)

data class DriveProjectFile(
    val id: String,
    val name: String,
    val modifiedTime: String = ""
)

data class ProductionProject(
    val id: String = java.util.UUID.randomUUID().toString(),
    val title: String,
    val genre: String,
    val genreIcon: String = "🎬",
    val formatLabel: String = "Film Storytelling",
    val totalEpisodes: Int = 1,
    val completedEpisodes: List<Int> = emptyList(),
    val status: ProjectStatus = ProjectStatus.IN_PROGRESS,
    val updatedAt: String = "",
    val notes: String = "",
    val parentProjectId: String? = null,
    val isMainProject: Boolean = true,
    val targetDate: String = "",
    val checklist: List<ProjectChecklistItem> = defaultProjectChecklist()
) {
    val nextMissingEpisode: Int?
        get() = (1..totalEpisodes.coerceAtLeast(1)).firstOrNull { it !in completedEpisodes }

    val progressPercent: Int
        get() = if (totalEpisodes <= 0) 0 else ((completedEpisodes.distinct().size.toFloat() / totalEpisodes) * 100f).toInt().coerceIn(0, 100)

    val checklistPercent: Int
        get() = if (checklist.isEmpty()) 0 else ((checklist.count { it.done }.toFloat() / checklist.size) * 100f).toInt().coerceIn(0, 100)

    val actualProgressPercent: Int
        get() = if (checklist.isEmpty()) progressPercent else ((progressPercent + checklistPercent) / 2).coerceIn(0, 100)
}

data class VideoAngleIdea(
    val title: String,
    val storyAngle: String,
    val openingHook10s: String
)

data class CharacterDnaProfile(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String,
    val role: String,
    val voiceId: String,
    val dnaDescription: String
)

data class SceneShot(
    val shotNumber: Int,
    val shotType: String,
    val imagePromptEn: String,
    val videoPromptEn: String
)

data class DialogueLine(
    val speaker: String,
    val voiceId: String,
    val text: String
)

data class YoutubeSeoPack(
    val viralTitles: List<String>,
    val seoDescription: String,
    val hashtags: List<String>,
    val thumbnailPromptEn: String,
    val heroImagePromptEn: String = "",
    val voiceDirectionPrompt: String = ""
)

data class ScenePromptOptions(
    val voiceOver: Boolean = true,
    val overlayText: Boolean = true,
    val kineticTypography: Boolean = true,
    val wardrobeLock: Boolean = true,
    val ambienceSfx: Boolean = true,
    val subtitleSafeZone: Boolean = false
)

data class DracinBlockSummary(
    val blockCode: String,
    val title: String,
    val summary: String
)

data class DracinConcept(
    val title: String,
    val genre: String,
    val tropes: List<String>,
    val dramaticMatrix: String,
    val wardrobeDna: String,
    val posterPrompt916En: String,
    val blocks: List<DracinBlockSummary>,
    val characters: List<CharacterDnaProfile> = emptyList()
)

data class VideoScene(
    val sceneNumber: Int,
    val durationSec: Int,
    val speaker: String,
    val dialogue: String,
    val suggestedVoiceId: String,
    val imagePromptEn: String,
    val videoPromptEn: String,
    val negativePrompt: String,
    val shots: List<SceneShot> = emptyList(),
    val dialogueLines: List<DialogueLine> = emptyList(),
    val imagePromptId: String = "",
    val location: String = "",
    val wardrobeNote: String = "",
    val overlayTextContent: String = "",
    val options: ScenePromptOptions = ScenePromptOptions()
)

data class GeneratedStoryboard(
    val title: String,
    val genre: String,
    val formatLabel: String,
    val aspectRatio: String,
    val visualStyle: String,
    val durationLabel: String,
    val synopsis: String,
    val scenes: List<VideoScene>,
    val cta: String,
    val seoPack: YoutubeSeoPack? = null,
    val characterDnaSummary: String = "",
    val episodeNumber: Int? = null,
    val dracinConcept: DracinConcept? = null
) {
    fun buildFullNarrationText(): String = scenes.joinToString("\n\n") { s ->
        if (s.dialogueLines.isNotEmpty()) {
            s.dialogueLines.joinToString("\n") { line -> "${line.speaker}: ${line.text}" }
        } else {
            s.dialogue
        }
    }.trim()

    fun buildHeroImagePrompt(modestyMode: ModestyMode, styleSuffix: String): String {
        val existing = seoPack?.heroImagePromptEn?.trim().orEmpty()
        if (existing.isNotBlank()) return existing
        val dnaBlock = buildString {
            if (characterDnaSummary.isNotBlank()) append(" Consistent subjects: $characterDnaSummary.")
            dracinConcept?.wardrobeDna?.takeIf { it.isNotBlank() }?.let { append(" Wardrobe DNA: $it.") }
        }
        return "Hero banner key visual ($aspectRatio) for episode title \"$title\" ($genre). $synopsis.$dnaBlock $styleSuffix. ${modestyMode.promptDirective} Ultra-detailed cinematic hero composition, balanced negative space for episode title typography, dramatic rim lighting, refined color grading, no watermark."
    }

    fun buildThumbnailPrompt(modestyMode: ModestyMode, styleSuffix: String, includeOverlayCue: Boolean): String {
        val base = seoPack?.thumbnailPromptEn?.trim().orEmpty().ifBlank {
            "High-CTR cinematic YouTube thumbnail ($aspectRatio) for \"$title\" ($genre). Strong focal point, dramatic light contrast, vivid yet tasteful color grading, $styleSuffix. ${modestyMode.promptDirective}"
        }
        return if (includeOverlayCue) {
            "$base Leave clean bold upper-third negative space for concise Indonesian headline overlay text: \"${title.take(36)}\"."
        } else {
            "$base Clean visual cover without any text, letters, logos, or watermarks."
        }
    }

    fun buildHollywoodPosterPrompt(
        modestyMode: ModestyMode,
        styleSuffix: String,
        posterRatio: String = "2:3",
        tagline: String = "",
        directorCredit: String = "STUDIO CREATOR",
        releaseTag: String = "COMING SOON • 4K CINEMATIC",
        hasUserReferenceImage: Boolean = false,
        userReferenceNote: String = ""
    ): String = buildString {
        val cleanTagline = tagline.trim().ifBlank {
            synopsis.split(Regex("[.!?]")).firstOrNull { it.isNotBlank() }?.trim()?.take(90)
                ?: "Every frame carries a timeless story"
        }
        val epTag = if (episodeNumber != null) "EPISODE $episodeNumber" else "FEATURE PRESENTATION"
        val dnaBlock = buildString {
            if (characterDnaSummary.isNotBlank()) append(" Main Subject DNA: $characterDnaSummary.")
            dracinConcept?.wardrobeDna?.takeIf { it.isNotBlank() }?.let { append(" Wardrobe DNA: $it.") }
        }
        appendLine("Official Hollywood theatrical one-sheet movie poster ($posterRatio vertical composition), ultra-high-resolution key art.")
        if (hasUserReferenceImage) {
            appendLine("REFERENCE IMAGE DIRECTIVE: Use the user's uploaded reference photo as the primary visual anchor — preserve its mood, silhouette, palette, architecture, or subject composition while elevating lighting, depth, and theatrical color grading${if (userReferenceNote.isNotBlank()) " ($userReferenceNote)" else ""}.")
        }
        appendLine("KEY ART COMPOSITION: Dramatic centered pyramidal focal point depicting \"$title\" ($genre — $formatLabel). $synopsis.$dnaBlock Epic atmospheric perspective, volumetric rim light, golden hour / teal-and-orange cinema color grading, subtle film grain, razor-sharp hero focus with dreamy layered background depth. Style: $styleSuffix.")
        appendLine("MODESTY & VISUAL RULE: ${modestyMode.promptDirective}")
        appendLine("HOLLYWOOD TYPOGRAPHY LAYOUT:")
        appendLine("- Top Tagline (small wide-tracked refined serif/sans, upper 10%): \"$cleanTagline\"")
        appendLine("- Main Poster Title (large metallic/embossed theatrical display typography in lower-middle third, strong contrast & legibility): \"${title.uppercase()}\"")
        appendLine("- Billing Block (authentic miniature tall condensed Hollywood credit block along bottom 10%): \"DIRECTED BY ${directorCredit.uppercase()} • PRODUCED BY ${directorCredit.uppercase()} • SCREENPLAY & STORY BY ${directorCredit.uppercase()} • ORIGINAL SCORE & SOUND • $epTag\"")
        appendLine("- Release Badge (crisp centered footer line): \"${releaseTag.uppercase()}\"")
        append("QUALITY & NEGATIVE: Award-winning A24 / IMAX theatrical poster finish, balanced negative space, crisp print-ready layout, zero watermarks, zero misspelled text, no cluttered borders.")
    }.trim()

    fun buildVoiceDirectionPrompt(globalVoiceOverOn: Boolean = true): String = buildString {
        appendLine("=== PROMPT ARAHAN SUARA / VOICE OVER ($title) ===")
        appendLine("Format: $formatLabel | Total Scene: ${scenes.size} | Estimasi Durasi: ${scenes.sumOf { it.durationSec }} dtk")
        val voices = scenes.flatMap { s ->
            if (s.dialogueLines.isNotEmpty()) s.dialogueLines.map { "${it.speaker} -> ${it.voiceId}" }
            else listOf("${s.speaker} -> ${s.suggestedVoiceId}")
        }.distinct()
        if (voices.isNotEmpty()) appendLine("Casting Suara: ${voices.joinToString(" | ")}")
        appendLine("Arahan Umum: Baca natural berbahasa Indonesia, artikulasi jernih, jeda napas 350ms antar kalimat/tokoh, sesuaikan intonasi dengan emosi tiap scene.")
        appendLine()
        scenes.forEach { s ->
            val voOn = globalVoiceOverOn && s.options.voiceOver
            if (!voOn) {
                appendLine("[Scene ${s.sceneNumber} • ${s.durationSec} dtk] (Voice Over: OFF — visual & ambience saja)")
            } else if (s.dialogueLines.isNotEmpty()) {
                appendLine("[Scene ${s.sceneNumber} • ${s.durationSec} dtk]")
                s.dialogueLines.forEach { line ->
                    appendLine("  - ${line.speaker} (Voice: ${line.voiceId}): \"${line.text}\"")
                }
            } else {
                appendLine("[Scene ${s.sceneNumber} • ${s.durationSec} dtk] ${s.speaker} (Voice: ${s.suggestedVoiceId}): \"${s.dialogue}\"")
            }
        }
    }.trim()

    fun buildFlowMasterPromptForScene(
        scene: VideoScene,
        modestyMode: ModestyMode,
        styleSuffix: String,
        characterDnaProfiles: List<CharacterDnaProfile> = emptyList()
    ): String = buildString {
        val totalScenes = scenes.size
        val dur = scene.durationSec.coerceIn(1, 120)
        val prevScene = scenes.firstOrNull { it.sceneNumber == scene.sceneNumber - 1 }
        val nextScene = scenes.firstOrNull { it.sceneNumber == scene.sceneNumber + 1 }
        val opts = scene.options

        val modeHint = if (formatLabel.contains("Storytelling", ignoreCase = true)) {
            "CINEMATIC MOTION STORYTELLING (Narrator-Led Movie Mode — visual bergerak penuh emosi, tanpa ping-pong dialog 2 orang)"
        } else {
            formatLabel
        }
        appendLine("=== GOOGLE FLOW ALL-IN-ONE MASTER PROMPT — SCENE ${scene.sceneNumber}/$totalScenes (${dur}s) ===")
        appendLine("Format Mode: $modeHint")
        appendLine("Specs: Exact duration ${dur} seconds | Aspect ratio $aspectRatio | Style: $visualStyle ($styleSuffix) | 24fps cinematic motion, crisp focus, professional color grading.")
        appendLine("Continuity Link: ${if (prevScene != null) "Continues seamlessly from Scene ${prevScene.sceneNumber} lighting/wardrobe/tone." else "Opening establishing scene for episode \"$title\"."} ${if (nextScene != null) "End frame transitions smoothly (match-cut/gentle pan) into Scene ${nextScene.sceneNumber}." else "Closing hold frame suitable for ending CTA."}")
        appendLine("Modesty & Safety: ${modestyMode.promptDirective}")
        appendLine()

        if (opts.wardrobeLock) {
            appendLine("[CHARACTER & WARDROBE LOCK]")
            when {
                characterDnaProfiles.isNotEmpty() -> {
                    characterDnaProfiles.forEach { c ->
                        appendLine("- ${c.name} (${c.role}): ${c.dnaDescription}. Maintain identical outfit, colors, accessories, and appearance/silhouette across all shots.")
                    }
                }
                characterDnaSummary.isNotBlank() -> {
                    appendLine("- Locked DNA: $characterDnaSummary. Keep wardrobe, fabric color, accessories, and proportions strictly identical across every scene.")
                }
                else -> {
                    appendLine("- Primary subject: ${scene.speaker}. Maintain consistent outfit, colors, and props across the entire episode.")
                }
            }
            dracinConcept?.wardrobeDna?.takeIf { it.isNotBlank() }?.let {
                appendLine("- Wardrobe DNA: $it")
            }
            if (scene.wardrobeNote.isNotBlank()) {
                appendLine("- Scene Wardrobe Note: ${scene.wardrobeNote}")
            }
            appendLine()
        }

        appendLine("[LOCATION, SET & LIGHTING]")
        val locText = scene.location.ifBlank { "Consistent episode environment matching \"$title\" ($genre) atmosphere" }
        appendLine("- Setting: $locText. Keep architectural details, props, time of day, weather, and lighting temperature consistent across shots.")
        appendLine("- Master Still Reference: ${scene.imagePromptEn}")
        appendLine()

        appendLine("[VISUAL TIMELINE & CAMERA CHOREOGRAPHY (0s–${dur}s)]")
        if (scene.shots.isNotEmpty()) {
            val ranges = buildShotTimeRanges(dur, scene.shots.size)
            scene.shots.forEachIndexed { idx, sh ->
                val range = ranges.getOrElse(idx) { "0s–${dur}s" }
                appendLine("- [$range] Shot ${sh.shotNumber} (${sh.shotType}): ${sh.imagePromptEn} | Camera & Motion: ${sh.videoPromptEn}")
            }
        } else {
            appendLine("- [0s–${dur}s] Action & Camera: ${scene.videoPromptEn.ifBlank { scene.imagePromptEn }}")
        }
        appendLine()

        if (opts.voiceOver) {
            appendLine("[VOICE OVER / SPOKEN DIALOG — ON]")
            if (scene.dialogueLines.isNotEmpty()) {
                scene.dialogueLines.forEach { line ->
                    appendLine("- ${line.speaker} (Voice ${line.voiceId}, natural Indonesian delivery, 350ms pause): \"${line.text}\"")
                }
            } else {
                appendLine("- ${scene.speaker} (Voice ${scene.suggestedVoiceId}, natural Indonesian delivery): \"${scene.dialogue}\"")
            }
        } else {
            appendLine("[VOICE OVER — OFF]")
            appendLine("- NO spoken narration or dialogue in this clip. Tell the story visually.")
        }
        appendLine()

        val resolvedOverlay = scene.overlayTextContent.ifBlank {
            deriveDefaultOverlayText(scene.dialogue)
        }
        if (opts.overlayText) {
            appendLine("[OVERLAY TEXT — ON]")
            appendLine("- Display clean, high-contrast minimal Indonesian overlay text: \"$resolvedOverlay\" (positioned in upper/lower safe zone, crisp modern sans-serif, subtle fade-in/out).")
        } else {
            appendLine("[OVERLAY TEXT — OFF]")
            appendLine("- NO on-screen overlay text, captions, titles, or callout badges.")
        }

        if (opts.kineticTypography) {
            appendLine("[KINETIC TYPOGRAPHY — ON]")
            appendLine("- Animate key emphasis words from \"$resolvedOverlay\" with smooth spring kinetic typography synced to audio rhythm, clean contrast, tasteful motion without clutter.")
        } else {
            appendLine("[KINETIC TYPOGRAPHY — OFF]")
            appendLine("- NO kinetic typography or animated floating text.")
        }

        if (opts.subtitleSafeZone) {
            appendLine("[SUBTITLE SAFE ZONE — ON]")
            appendLine("- Reserve the bottom 20% of the $aspectRatio frame uncluttered with soft natural contrast for captions.")
        }

        if (opts.ambienceSfx) {
            appendLine("[AUDIO, AMBIENCE & SFX — ON]")
            appendLine("- Add natural room tone matching location, subtle realistic foley SFX synced to visual movement, and soft emotional background score under voice level (-18dB).")
        } else {
            appendLine("[AUDIO, AMBIENCE & SFX — OFF]")
            appendLine("- NO background music or extra sound effects.")
        }
        appendLine()

        val negParts = mutableListOf(scene.negativePrompt.ifBlank { modestyMode.defaultNegative })
        if (!opts.overlayText && !opts.kineticTypography) {
            negParts.add("text, subtitles, captions, typography, letters, words, logo")
        }
        negParts.add("flicker, morphing face, inconsistent wardrobe, deformed hands, watermark, low resolution, jittery camera")
        append("[NEGATIVE / AVOID]: ${negParts.distinct().joinToString(", ")}")
    }.trim()

    fun formatForCopy(
        modestyMode: ModestyMode = ModestyMode.STRICT_FACELESS,
        styleSuffix: String = visualStyle,
        characterDnaProfiles: List<CharacterDnaProfile> = emptyList()
    ): String = buildString {
        if (episodeNumber != null) appendLine("EPISODE $episodeNumber")
        appendLine("$title ($genre • $formatLabel • $durationLabel • $aspectRatio)")
        appendLine("Gaya Visual: $visualStyle")
        if (characterDnaSummary.isNotBlank()) {
            appendLine("DNA Konsistensi: $characterDnaSummary")
        }
        appendLine(synopsis)
        appendLine()
        appendLine("=== GAMBAR HERO EPISODE (PROMPT EN) ===")
        appendLine(buildHeroImagePrompt(modestyMode, styleSuffix))
        appendLine()
        appendLine("=== THUMBNAIL EPISODE (PROMPT EN) ===")
        appendLine(buildThumbnailPrompt(modestyMode, styleSuffix, includeOverlayCue = true))
        appendLine()
        appendLine("=== POSTER FILM HOLLYWOOD 2:3 (PROMPT EN) ===")
        appendLine(buildHollywoodPosterPrompt(modestyMode, styleSuffix))
        appendLine()
        appendLine(buildVoiceDirectionPrompt())
        appendLine()
        dracinConcept?.let { dc ->
            appendLine("=== KONSEP AUTO-DRACIN ===")
            appendLine("Matriks Dramatik: ${dc.dramaticMatrix}")
            if (dc.tropes.isNotEmpty()) appendLine("Tropes: ${dc.tropes.joinToString(", ")}")
            if (dc.wardrobeDna.isNotBlank()) appendLine("Wardrobe DNA: ${dc.wardrobeDna}")
            dc.blocks.forEach { b -> appendLine("Blok ${b.blockCode} (${b.title}): ${b.summary}") }
            if (dc.posterPrompt916En.isNotBlank()) appendLine("Poster 9:16 (EN): ${dc.posterPrompt916En}")
            appendLine()
        }
        seoPack?.let { seo ->
            appendLine("=== ASET SEO & JUDUL ===")
            if (seo.viralTitles.isNotEmpty()) {
                appendLine("Judul Viral:")
                seo.viralTitles.forEach { appendLine("- $it") }
            }
            appendLine("Deskripsi: ${seo.seoDescription}")
            appendLine("Hashtag: ${seo.hashtags.joinToString(" ")}")
            appendLine()
        }
        scenes.forEach { s ->
            appendLine(buildFlowMasterPromptForScene(s, modestyMode, styleSuffix, characterDnaProfiles))
            appendLine()
            appendLine("----------------------------------------")
            appendLine()
        }
        append("CTA: $cta")
    }.trim()
}

fun buildShotTimeRanges(durationSec: Int, shotCount: Int): List<String> {
    if (shotCount <= 0) return emptyList()
    val safeDur = durationSec.coerceIn(1, 120)
    val base = safeDur / shotCount
    val rem = safeDur % shotCount
    var cursor = 0
    return (0 until shotCount).map { idx ->
        val seg = base + if (idx < rem) 1 else 0
        val start = cursor
        val end = (cursor + seg).coerceAtMost(safeDur)
        cursor = end
        "${start}s–${if (end <= start) start + 1 else end}s"
    }
}

fun deriveDefaultOverlayText(dialogue: String): String {
    val clean = dialogue.trim().replace("\"", "").replace(Regex("\\s+"), " ")
    if (clean.isBlank()) return "Pesan Utama Episode"
    val words = clean.split(" ").filter { it.isNotBlank() }
    return words.take(7).joinToString(" ") + if (words.size > 7) "…" else ""
}

fun buildTurnaroundSheetPrompt(
    character: CharacterDnaProfile,
    modestyMode: ModestyMode,
    visualStyle: VisualStylePreset
): String = when (modestyMode) {
    ModestyMode.STRICT_FACELESS ->
        "4-view architectural/object turnaround reference sheet, clean neutral studio cream background, showing front view, side profile, rear view, and 3/4 isometric view of ${character.name} (${character.role}): ${character.dnaDescription}. ${visualStyle.promptSuffix}. Strictly faceless, zero humans, zero faces, zero animals, ultra-consistent material textures and color palette, grid layout, no text."
    ModestyMode.MODEST_SILHOUETTE ->
        "4-view modest wardrobe turnaround reference sheet, clean neutral light studio background, showing rear view, left side silhouette, right side silhouette, and distant 3/4 view of ${character.name} (${character.role}) wearing ${character.dnaDescription}. ${visualStyle.promptSuffix}. Modest covered attire, NO facial features, NO visible eyes/nose/mouth, consistent fabric folds and colors, neat sheet layout, no text."
    ModestyMode.OPEN_GENERAL ->
        "Professional 4-view character turnaround model sheet, clean neutral grey studio background, showing front view, left side profile, back view, and 3/4 dynamic pose of ${character.name} (${character.role}): ${character.dnaDescription}. ${visualStyle.promptSuffix}. Highly consistent proportions, hairstyle, outfit details, and color palette across all 4 angles, crisp studio lighting, no text."
}

data class SeriesEpisodeOutline(
    val episodeNumber: Int,
    val title: String,
    val summary: String,
    val cliffhanger: String
)

data class SeriesBible(
    val seriesTitle: String,
    val genre: String,
    val logline: String,
    val totalEpisodes: Int,
    val characters: List<CharacterDnaProfile>,
    val episodes: List<SeriesEpisodeOutline>
)

object StudioV2Catalog {
    val durationOptions = listOf(
        VideoDurationOption(1, "1 Menit", "Shorts / Reels", 6),
        VideoDurationOption(3, "3 Menit", "Video Ringkas", 18),
        VideoDurationOption(5, "5 Menit", "YouTube Standar", 30),
        VideoDurationOption(10, "10 Menit", "Deep Storytelling", 60),
        VideoDurationOption(15, "15 Menit", "Dokumenter Padat", 90),
        VideoDurationOption(20, "20 Menit", "Long-Form Epik", 120),
        VideoDurationOption(30, "30 Menit", "Master Dokumenter", 180)
    )

    val rpmCooldownOptions = listOf(5, 10, 15, 20)

    val videoGenres = listOf(
        // 16 Niche Utama (Dakwah, Edukasi & Umum)
        VideoGenre("history", "Sejarah & Peradaban", "POPULER", "Dokumenter sejarah dunia, kerajaan Nusantara & masa lalu", "🏛️", "CORE", 0xFF5C4033, 0xFF9C7248),
        VideoGenre("mystery", "Misteri & Investigasi", "TINGGI RETENSI", "Kasus unik, arsip rahasia, fenomena ganjil & investigasi", "🕵️", "CORE", 0xFF1F2A44, 0xFF3E517A),
        VideoGenre("horror", "Cerita Horor & Mistis", "VIRAL", "Kisah seram atmosferik, urban legend & plot twist", "👻", "CORE", 0xFF2E1437, 0xFF5A2A6B),
        VideoGenre("islamic", "Kisah Islami & Hikmah", "POPULER", "Sejarah Islam, teladan sahabat & renungan menyentuh hati", "🕌", "CORE", 0xFF0B4232, 0xFF1B7A58),
        VideoGenre("education", "Edukasi & Sains Modern", "CERDAS", "Antariksa, fisika, teknologi & fakta ilmiah sederhana", "🔬", "CORE", 0xFF0E4D64, 0xFF2187A8),
        VideoGenre("psychology", "Psikologi & Self-Dev", "POPULER", "Kebiasaan sukses, ketenangan batin & perilaku manusia", "🧠", "CORE", 0xFF3D348B, 0xFF7678ED),
        VideoGenre("business", "Bisnis & Keuangan", "HIGH RPM", "Studi kasus merek, ekonomi, strategi dagang halal", "💼", "CORE", 0xFF134E4A, 0xFF0F766E),
        VideoGenre("health", "Kesehatan & Gaya Hidup", "HARIAN", "Nutrisi, tidur berkualitas & edukasi kebugaran", "🌿", "CORE", 0xFF14532D, 0xFF22A06B),
        VideoGenre("news", "Berita & Geopolitik", "TRENDING", "Analisis kebijakan global, ekonomi dunia & isu strategis", "🌍", "CORE", 0xFF1E3A8A, 0xFF3B82F6),
        VideoGenre("biography", "Biografi Tokoh Dunia", "INSPIRATIF", "Perjalanan hidup, perjuangan & warisan tokoh berpengaruh", "📜", "CORE", 0xFF6B4226, 0xFFA67346),
        VideoGenre("drama", "Alur Drama & Dracin", "HIGH RPM", "Narasi drama emosional, intrik & pembalikan nasib", "🎭", "CORE", 0xFF7C2D12, 0xFFC2410C),
        VideoGenre("kids", "Dongeng & Animasi Anak", "RAMAH ANAK", "Cerita fabel imajinatif ramah anak penuh pesan moral", "🧸", "CORE", 0xFF0284C7, 0xFF38BDF8),
        VideoGenre("culture", "Budaya & Nusantara", "NUSANTARA", "Kearifan lokal, filosofi daerah & sejarah leluhur", "🪕", "CORE", 0xFF713F12, 0xFFCA8A04),
        VideoGenre("family", "Nilai Kehidupan & Keluarga", "HANGAT", "Refleksi kebijaksanaan, parenting & pembelajaran moral", "🏡", "CORE", 0xFF9D174D, 0xFFDB2777),
        VideoGenre("animals", "Hewan & Dunia Satwa", "VIRAL", "Fakta unik satwa liar & cerita menyentuh tentang hewan", "🦁", "CORE", 0xFF365314, 0xFF65A30D),
        VideoGenre("sports", "Olahraga & Momen Epik", "TRENDING", "Comeback legendaris, taktik & perjuangan atlet dunia", "🏆", "CORE", 0xFF991B1B, 0xFFDC2626),

        // 19 Genre Drama & Film (Auto Dracin V5.0 List)
        VideoGenre("drama_romance_revenge", "Romance Revenge", "DRAMA • HIT", "Pengkhianatan cinta, tekad balas dendam & kebangkitan elegan", "💔", "DRAMA", 0xFF881337, 0xFFBE123C),
        VideoGenre("drama_mafia_romance", "Mafia Romance", "DRAMA • HOT", "Dunia kelam penuh bahaya dengan ikatan perlindungan tak terduga", "🕶️", "DRAMA", 0xFF18181B, 0xFF52525B),
        VideoGenre("drama_cinderella", "Cinderella Story", "DRAMA • KLASIK", "Dari keterbatasan sederhana menuju panggung kemuliaan & kehormatan", "👑", "DRAMA", 0xFF854D0E, 0xFFEAB308),
        VideoGenre("drama_reinkarnasi", "Reinkarnasi / Isekai", "DRAMA • FANTASI", "Kesempatan hidup kedua untuk mengubah takdir & memperbaiki kesalahan", "🌀", "DRAMA", 0xFF4C1D95, 0xFF8B5CF6),
        VideoGenre("drama_ceo", "CEO Arogan Jatuh Cinta", "DRAMA • VIRAL", "Pemimpin dingin yang perlahan luluh oleh ketulusan hati", "🏢", "DRAMA", 0xFF0F172A, 0xFF334155),
        VideoGenre("drama_hidden_billionaire", "Hidden Billionaire", "DRAMA • HIGH RPM", "Identitas konglomerat yang disembunyikan hingga momen pembuktian", "💎", "DRAMA", 0xFF064E3B, 0xFF10B981),
        VideoGenre("drama_fake_marriage", "Fake Marriage", "DRAMA • TREND", "Pernikahan kontrak penuh rahasia yang tumbuh menjadi ketulusan", "💍", "DRAMA", 0xFF9A3412, 0xFFEA580C),
        VideoGenre("drama_enemies_lovers", "Enemies to Lovers", "DRAMA • POPULER", "Persaingan tajam dua kubu yang berubah menjadi saling memahami", "⚔️", "DRAMA", 0xFF7F1D1D, 0xFFEF4444),
        VideoGenre("drama_second_chance", "Second Chance Romance", "DRAMA • EMOSI", "Pertemuan kembali di masa dewasa untuk menyembuhkan luka lama", "🕊️", "DRAMA", 0xFF1E3A5F, 0xFF4F83CC),
        VideoGenre("drama_supernatural", "Supernatural Romance", "DRAMA • MISTIS", "Kisah takdir lintas alam berbalut misteri dan pengorbanan", "✨", "DRAMA", 0xFF312E81, 0xFF6366F1),
        VideoGenre("drama_intrik_kerajaan", "Intrik Kerajaan", "DRAMA • EPIK", "Perebutan takhta, strategi istana & kesetiaan di balik tirai emas", "🏰", "DRAMA", 0xFF78350F, 0xFFD97706),
        VideoGenre("drama_revenge_comeback", "Revenge & Comeback", "DRAMA • PUAS", "Bangkit dari titik terendah dan membalikkan keadaan secara bermartabat", "🔥", "DRAMA", 0xFF7C2D12, 0xFFF97316),
        VideoGenre("drama_scifi_dystopia", "Sci-Fi Dystopia", "DRAMA • FUTURIS", "Perjuangan bertahan hidup di masa depan dunia yang penuh aturan ketat", "🚀", "DRAMA", 0xFF083344, 0xFF06B6D4),
        VideoGenre("drama_horror_thriller", "Horror Thriller", "DRAMA • TEGANG", "Teror psikologis berlapis rahasia kelam & plot twist mengejutkan", "🩸", "DRAMA", 0xFF3B0764, 0xFF9333EA),
        VideoGenre("drama_cyberpunk", "Cyberpunk Romance", "DRAMA • NEON", "Kisah hati di kota neon masa depan penuh teknologi & konspirasi", "🌃", "DRAMA", 0xFF1D4ED8, 0xFFC026D3),
        VideoGenre("drama_detektif", "Detektif / Misteri", "DRAMA • CERDAS", "Penelusuran petunjuk, alibi palsu & pemecahan kasus menegangkan", "🔍", "DRAMA", 0xFF27272A, 0xFF64748B),
        VideoGenre("drama_slice_comedy", "Slice of Life / Comedy", "DRAMA • HANGAT", "Cerita keseharian lucu, segar, ringan & dekat dengan realitas", "😄", "DRAMA", 0xFF0D9488, 0xFF14B8A6),
        VideoGenre("drama_medical", "Medical Drama", "DRAMA • HARU", "Perjuangan ruang operasi, dilema etika & harapan kesembuhan", "🏥", "DRAMA", 0xFF0369A1, 0xFF0EA5E9),
        VideoGenre("drama_sports_ambition", "Sports Ambition", "DRAMA • SEMANGAT", "Latihan keras, rivalitas sehat & ambisi menembus panggung juara", "🥇", "DRAMA", 0xFF991B1B, 0xFFF59E0B),

        // 8 Niche Wisata, Relaksasi & Gaya Hidup (v2.11.0)
        VideoGenre("relaxation_meditation", "Relaxation & Meditation", "TENANG • LONG", "Visual ambien lembut, napas tenang, suara hujan & ketenangan batin", "🧘", "LIFESTYLE", 0xFF0F766E, 0xFF5EEAD4),
        VideoGenre("natural_exploration", "Natural Exploration", "SINEMATIK", "Eksplorasi hutan tropis, pegunungan, air terjun & keajaiban alam", "🌲", "LIFESTYLE", 0xFF14532D, 0xFF4ADE80),
        VideoGenre("vlog_travelers", "Vlog Travelers", "POPULER • VLOG", "Jurnal perjalanan destinasi unik, budaya lokal, tips & itinerary", "🧳", "LIFESTYLE", 0xFF0369A1, 0xFF38BDF8),
        VideoGenre("food_travelers", "Food Travelers", "VIRAL • KULINER", "Petualangan kuliner jalanan, warung legendaris & kisah cita rasa", "🍜", "LIFESTYLE", 0xFFB45309, 0xFFFBBF24),
        VideoGenre("asmr_sleep_stories", "ASMR & Sleep Stories", "RETENSI TINGGI", "Kisah malam damai, ambient perapian, hujan & pengantar tidur", "🌙", "LIFESTYLE", 0xFF1E1B4B, 0xFF6366F1),
        VideoGenre("architecture_luxury", "Architecture & Luxury Tour", "HIGH RPM", "Tur masjid ikonik, arsitektur estetik, interior minimalis & vila", "🏛️", "LIFESTYLE", 0xFF44403C, 0xFFA8A29E),
        VideoGenre("diy_craft_restore", "DIY, Craft & Restoration", "MEMUASKAN", "Kerajinan tangan, restorasi klasik & proses kreatif step-by-step", "🛠️", "LIFESTYLE", 0xFF7C2D12, 0xFFFB923C),
        VideoGenre("tech_future_innovation", "Tech & Future Innovation", "HIGH RPM • TREND", "Gadget unik, robotika, AI & inovasi teknologi masa depan", "🤖", "LIFESTYLE", 0xFF0C4A6E, 0xFF22D3EE)
    )

    val visualStyles16 = listOf(
        VisualStylePreset("cinematic", "Sinematik Realistis", "photorealistic cinematic film still, 35mm lens, shallow depth of field, rich atmospheric lighting, color graded", "🎬", "Foto-realistis ala layar lebar 35mm dengan pencahayaan dramatis & bokeh.", 0xFF1E293B, 0xFFD97706),
        VisualStylePreset("islamic_arch", "Arsitektur Islami Minimalis", "minimalist luxury Islamic architecture editorial photography, warm travertine, arches, natural sunlight shadows", "🕌", "Lengkung batu travertine, cahaya matahari hangat & nuansa masjid tenang.", 0xFF0B4232, 0xFF10B981),
        VisualStylePreset("stickman_white", "Stickman Putih 2D", "clean 2D white stickman figure animation style on dark slate background, crisp vector lines, expressive minimal poses", "🧍", "Animasi edukasi stickman putih bersih di atas latar gelap minimalis.", 0xFF334155, 0xFF64748B),
        VisualStylePreset("stickman_cave", "Stickman Manusia Purba", "playful hand-drawn prehistoric stickman illustration on warm parchment paper, simple earthy tones, storybook look", "🦴", "Gaya coretan purba lucu di kertas perkamen untuk cerita sejarah santai.", 0xFF78350F, 0xFFD97706),
        VisualStylePreset("pencil_sketch", "Sketsa Gambar Tangan", "detailed graphite pencil hand-drawn sketch on textured cream sketchbook paper, fine cross-hatching shading", "✏️", "Sketsa pensil grafit detail dengan arsiran halus di kertas krem.", 0xFF3F3F46, 0xFFA1A1AA),
        VisualStylePreset("anime_2d", "Anime Jepang 2D", "high quality 2D Japanese anime film art style, painted backgrounds, glowing sky, delicate linework, cinematic composition", "🌸", "Ilustrasi anime 2D kualitas film dengan langit berpendar & detail rapi.", 0xFF831843, 0xFFF472B6),
        VisualStylePreset("pixar_3d", "Animasi 3D Stylized", "stylized 3D animated movie frame, soft subsurface scattering, warm global illumination, detailed miniature world", "🧸", "Render 3D lembut penuh warna cerah ala film animasi keluarga.", 0xFF0284C7, 0xFF38BDF8),
        VisualStylePreset("clay_3d", "Clay 3D / Plastisin", "handcrafted stop-motion claymation diorama, soft fingerprint clay texture, warm studio miniature lighting", "🧱", "Tekstur plastisin stop-motion buatan tangan yang unik & hangat.", 0xFF9A3412, 0xFFFB923C),
        VisualStylePreset("paper_collage", "Kolase & Potongan Kertas", "layered papercraft collage art style, torn textured paper edges, subtle drop shadows, editorial documentary aesthetic", "✂️", "Potongan kertas berlapis ala dokumenter modern & editorial majalah.", 0xFF475569, 0xFF94A3B8),
        VisualStylePreset("watercolor", "Lukisan Cat Air Lembut", "soft dreamy watercolor painting illustration, translucent washes, subtle paper grain, gentle poetic mood", "💧", "Sapuan cat air transparan lembut penuh nuansa puitis & damai.", 0xFF0E7490, 0xFF67E8F9),
        VisualStylePreset("travertine", "Editorial Travertine", "high-fashion architectural editorial photography, beige travertine stone, olive branches, calm diffused daylight", "🏛️", "Estetika krem travertine mewah, daun zaitun & cahaya lembut elegan.", 0xFF78716C, 0xFFD6D3D1),
        VisualStylePreset("mashrabiya", "Geometri Mashrabiya & Emas", "intricate emerald and brushed gold Islamic geometric mashrabiya lattice shadows, ultra-refined luxury minimal art", "✨", "Pola kisi geometris zamrud & emas mewah dengan bayangan artistik.", 0xFF065F46, 0xFFEAB308),
        VisualStylePreset("noir_comic", "Komik Noir Hitam-Putih", "dramatic black and white graphic novel noir illustration, high contrast ink shadows, cinematic rain streaks", "🖤", "Tinta hitam-putih kontras tinggi penuh bayangan misterius & hujan.", 0xFF09090B, 0xFF52525B),
        VisualStylePreset("macro_diorama", "Diorama Miniatur Makro", "tilt-shift macro photography of handcrafted miniature diorama world, crisp focus band, warm dramatic lighting", "🔍", "Fotografi tilt-shift dunia miniatur mungil yang sangat tajam & unik.", 0xFF365314, 0xFF84CC16),
        VisualStylePreset("oil_painting", "Lukisan Minyak Klasik", "classic museum oil painting masterpiece, visible painterly brushstrokes, dramatic chiaroscuro golden lighting", "🖼️", "Sapuan kuas lukisan minyak klasik ala museum dengan cahaya emas.", 0xFF713F12, 0xFFCA8A04),
        VisualStylePreset("kids_pastel", "Ilustrasi Buku Anak Pastel", "charming pastel children storybook illustration, soft gouache texture, cozy whimsical atmosphere", "🌈", "Warna pastel hangat & tekstur gouache ramah anak untuk dongeng.", 0xFF7E22CE, 0xFFC084FC)
    )

    val dramaGenres = listOf(
        "Romance Revenge",
        "Mafia Romance",
        "Cinderella Story",
        "Reinkarnasi / Isekai",
        "CEO Arogan Jatuh Cinta",
        "Hidden Billionaire",
        "Fake Marriage",
        "Enemies to Lovers",
        "Second Chance Romance",
        "Supernatural Romance",
        "Intrik Kerajaan",
        "Revenge & Comeback",
        "Sci-Fi Dystopia",
        "Horror Thriller",
        "Cyberpunk Romance",
        "Detektif / Misteri",
        "Slice of Life / Comedy",
        "Medical Drama",
        "Sports Ambition"
    )

    data class DramaGenreOption(
        val name: String,
        val icon: String,
        val desc: String,
        val colorStart: Long,
        val colorEnd: Long
    )

    val dramaGenreOptions = listOf(
        DramaGenreOption("Romance Revenge", "💔", "Balas dendam cinta dikhianati menuju kebangkitan penuh harga diri.", 0xFF881337, 0xFFE11D48),
        DramaGenreOption("Mafia Romance", "🕶️", "Romansa berbahaya di dunia bayangan penuh kesetiaan & intrik.", 0xFF18181B, 0xFF52525B),
        DramaGenreOption("Cinderella Story", "👑", "Kisah dari diremehkan hingga bersinar & menemukan takdir mulia.", 0xFF9D174D, 0xFFF472B6),
        DramaGenreOption("Reinkarnasi / Isekai", "🌀", "Terlahir kembali di dunia baru membawa ingatan masa lalu.", 0xFF4C1D95, 0xFF8B5CF6),
        DramaGenreOption("CEO Arogan Jatuh Cinta", "🏢", "Atasan dingin & tegas yang hatinya luluh oleh ketulusan.", 0xFF1E3A8A, 0xFF3B82F6),
        DramaGenreOption("Hidden Billionaire", "💎", "Miliarder menyamar sederhana, membongkar siapa yang benar-benar tulus.", 0xFF78350F, 0xFFF59E0B),
        DramaGenreOption("Fake Marriage", "💍", "Pernikahan kontrak yang perlahan berubah menjadi cinta sejati.", 0xFF9A3412, 0xFFFB923C),
        DramaGenreOption("Enemies to Lovers", "⚔️", "Dua rival keras kepala yang saling berbenturan lalu saling jatuh cinta.", 0xFF7F1D1D, 0xFFDC2626),
        DramaGenreOption("Second Chance Romance", "🕰️", "Kesempatan kedua memperbaiki luka lama di waktu yang tepat.", 0xFF134E4A, 0xFF14B8A6),
        DramaGenreOption("Supernatural Romance", "🌙", "Cinta lintas batas dunia gaib, misteri takdir & keajaiban.", 0xFF312E81, 0xFF6366F1),
        DramaGenreOption("Intrik Kerajaan", "🏯", "Perebutan takhta, strategi istana & pengorbanan bangsawan.", 0xFF713F12, 0xFFEAB308),
        DramaGenreOption("Revenge & Comeback", "🔥", "Dijatuhkan sampai titik terendah lalu bangkit membalikkan keadaan.", 0xFF7C2D12, 0xFFEA580C),
        DramaGenreOption("Sci-Fi Dystopia", "🚀", "Masa depan futuristik penuh konflik kemanusiaan & teknologi.", 0xFF0C4A6E, 0xFF06B6D4),
        DramaGenreOption("Horror Thriller", "😱", "Ketegangan misterius, atmosfer mencekam & plot twist tajam.", 0xFF2E1065, 0xFF7E22CE),
        DramaGenreOption("Cyberpunk Romance", "🌃", "Cinta di kota neon penuh AI, korporasi & perlawanan.", 0xFF581C87, 0xFFEC4899),
        DramaGenreOption("Detektif / Misteri", "🕵️", "Investigasi teka-teki rumit, alibi rahasia & pengungkapan fakta.", 0xFF1E293B, 0xFF475569),
        DramaGenreOption("Slice of Life / Comedy", "😄", "Kehidupan sehari-hari hangat, jenaka, ringan & dekat di hati.", 0xFF14532D, 0xFF22C55E),
        DramaGenreOption("Medical Drama", "🏥", "Perjuangan dokter menyelamatkan nyawa & dilema kemanusiaan.", 0xFF0F766E, 0xFF2DD4BF),
        DramaGenreOption("Sports Ambition", "🏆", "Keringat latihan, rivalitas sportif & comeback juara legendaris.", 0xFF991B1B, 0xFFF97316)
    )

    val changelog = listOf(
        VersionEntry(
            version = "v2.13.0",
            date = "Terbaru",
            summary = "Fix akurasi Target Durasi sesuai standar 10 dtk/scene (1 Menit = 6 Sc, 3 Menit = 18 Sc, dst. & otomatis berubah jika pilih 5/8/10/custom), pindah Kontrol Kunci Durasi ke atas sebelum Generate, Kartu Genre Auto-Dracin lengkap ikon & penjelasan singkat, fix bug .map(ensureSceneMeta) di Web, serta integrasi langsung Google Drive folder 'Dakwah Studio AI' di Web (GIS OAuth) + Ekspor/Muat proyek."
        ),
        VersionEntry(
            version = "v2.12.0",
            date = "Sebelumnya",
            summary = "Fix kunci durasi 10 dtk/scene (anti-20 dtk), kolom bebas Durasi per Episode + Ide AI (otomatis hitung scene), UI Lipat/Buka Episode & Scene (hanya yang aktif terbuka + Pintasan & tab Shot 1–4), Folder otomatis 'Dakwah Studio AI' di Google Drive + Muat & Edit Ulang Proyek JSON lengkap, serta Dashboard Pro v2 (Projek Utama & Sub-Project, Checklist & % Aktual, Grafik Donut/Bar, & Kalender Proyek)."
        ),
        VersionEntry(
            version = "v2.11.0",
            date = "Sebelumnya",
            summary = "43 Genre (+8 Niche: Relaxation & Meditation, Natural Exploration, Vlog Travelers, Food Travelers, ASMR Sleep, Arsitektur, DIY & Tech), Poster Film Standar Hollywood + Upload Gambar Referensi User, Gaya Visual berikon & deskripsi, Audit Status ON/OFF jelas di semua menu, Default durasi 10 dtk/scene, & Dashboard Produksi + Monitoring Proyek."
        ),
        VersionEntry(
            version = "v2.10.0",
            date = "Sebelumnya",
            summary = "35 Niche & Genre Lengkap (16 Umum + 19 Drama & Film dari list Auto Dracin V5.0) dengan filter kategori, Thumbnail Ikon Berwarna di setiap menu/kartu, serta Menu Cepat Floating Auto-Hide di Web App."
        ),
        VersionEntry(
            version = "v2.9.0",
            date = "Sebelumnya",
            summary = "Mode Movie Maker 'Film Storytelling' (video bergerak + 1 narator sinematik, bukan dialog 2 orang), Drama/Film Berseri 10 / 20 / 30 / ketik bebas s/d 100 episode (chunked per 10 ep anti-terpotong), Riwayat Aktivitas Produksi otomatis, & Ekspor Backup JSON/Share."
        ),
        VersionEntry(
            version = "v2.8.0",
            date = "Sebelumnya",
            summary = "Fokus Prompt Produksi Lengkap (Suara, Gambar, Storyboard, Gambar Hero & Thumbnail per Judul Episode), Master Prompt Google Flow All-in-One per Scene (Character/Wardrobe Lock, Lokasi, Timeline Shot, VO, Overlay Text, Kinetic Typography & SFX), Toggle ON/OFF global + per scene, serta Durasi per Scene (5 / 8 / 10 dtk + ketik bebas)."
        ),
        VersionEntry(
            version = "v2.7.0",
            date = "Sebelumnya",
            summary = "Pool 10 Akun Cloudflare Workers AI (Account ID 32 hex + API Token): Android memanggil REST API langsung (anti blokir workers.dev, tanpa perlu bikin Worker!), Web dilengkapi UI 10 akun + panduan 7 langkah + opsi URL Worker/Proxy Custom."
        ),
        VersionEntry(
            version = "v2.6.1",
            date = "Sebelumnya",
            summary = "Perbaikan Cloudflare Worker FLUX.1: gunakan parameter resmi `steps` (1–8, hapus `width`/`height` yang ditolak model) & error handling CORS agar pesan error terbaca jelas."
        ),
        VersionEntry(
            version = "v2.6.0",
            date = "Sebelumnya",
            summary = "Turnaround Visual Sheet 4-Sudut (adaptif Toggle Muslim), Toggle Bahasa Prompt ID/EN, Edit Judul Inline, Panel Full Narasi (TTS Ready + 1 klik kirim ke tab Suara), Toolbar Gambar (Zoom, Edit Prompt, Regenerate, Simpan ke Galeri)."
        ),
        VersionEntry(
            version = "v2.5.0",
            date = "Sebelumnya",
            summary = "Auto-Dracin Drama Engine: Full Auto Pipeline dari 1 kotak ide, 19 Genre Drama, 11 Bahasa Dialog (termasuk Jawa & Sunda), Tema Budaya/Agama & Wardrobe DNA, Ringkasan Blok A–F × 3–6 Panel, & Prompt Poster 9:16."
        ),
        VersionEntry(
            version = "v2.4.0",
            date = "Sebelumnya",
            summary = "Multi-Voice Dialogue Stitcher (auto-gabung suara 2+ tokoh dalam 1 WAV utuh + pemilih suara per baris), Smart Retry/Cooldown 60 dtk & Fallback Model anti-503 sibuk, Validator & tombol Uji Worker Cloudflare FLUX.1, serta Live System Log & Diagnostic."
        ),
        VersionEntry(
            version = "v2.3.0",
            date = "Sebelumnya",
            summary = "Mode Film / Drama Berseri (Series Bible + daftar pemeran tetap + alur Episode 1..N + cliffhanger), Dialogue Turn-Taking, Prompt Shot-Reverse-Shot untuk Google Flow/Veo/Kling, & PWA Installable (Web)."
        ),
        VersionEntry(
            version = "v2.2.0",
            date = "Sebelumnya",
            summary = "3 Engine Gambar (Cloudflare Worker FLUX.1 pool 10 URL + Gemini API + Google Flow Handoff), Studio Kunci DNA Konsistensi adaptif Toggle Muslim, Batch Auto-Generator + Jeda RPM (5/10/15/20 dtk), & Simpan Proyek Multi-Adegan."
        ),
        VersionEntry(
            version = "v2.1.0",
            date = "Sebelumnya",
            summary = "Durasi Video 1–30 Menit (3–42 adegan × 4 visual shot/adegan dengan chunked generation), 16 Niche + Pencarian, 3 Angle Ide + Hook 10 detik, 16 Gaya Visual, 30 Suara Gemini TTS (15P/15W) + Gaya Bicara Kustom, SEO & Thumbnail YouTube, & Panduan Pemula."
        ),
        VersionEntry(
            version = "v2.0.0",
            date = "Sebelumnya",
            summary = "Mode Opsi A/B/C, Toggle Muslim Faceless/Moderat/Bebas, Video Berdialog & Carousel (12 Genre), Saran AI di setiap isian, Prompt & Gambar AI per Scene, 10 API Key rotasi otomatis (Web) & Render .webm (Web)."
        ),
        VersionEntry(
            version = "v1.2.0",
            date = "Sebelumnya",
            summary = "Studio Voice Over dengan 8 suara pria & wanita, 6 bahasa, 4 gaya intonasi, ekspor WAV."
        ),
        VersionEntry(
            version = "v1.1.0",
            date = "Sebelumnya",
            summary = "Migrasi model ke gemini-3.5-flash-lite & gemini-4-hydrogen, preset visual cepat, auto-scroll hasil."
        ),
        VersionEntry(
            version = "v1.0.0",
            date = "Rilis Awal",
            summary = "Ide Generator, Copywriter 15 Framework, Visual Studio Faceless Prompts, Brand Kit white-label & Pustaka."
        )
    )
}


