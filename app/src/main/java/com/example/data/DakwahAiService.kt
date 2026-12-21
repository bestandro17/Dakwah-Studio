package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

private const val TAG = "DakwahAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val TTS_MODEL = "gemini-3.1-flash-tts-preview"
private const val IMAGE_MODEL = "gemini-nano-banana-2.1"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class DakwahAiService {
    private val systemPrompt = content {
        text(
            "Anda adalah seorang direktur kreatif dan copywriter konten dakwah Islam profesional di Indonesia. " +
                "Tulis dengan adab yang tinggi, hangat, empatik, mudah dipahami, bebas ujaran kebencian, " +
                "tidak mengarang dalil atau nomor ayat/hadits jika tidak yakin pasti, dan selalu menjaga prinsip visual " +
                "faceless (tanpa wajah manusia atau makhluk bernyawa) sesuai prinsip syariat."
        )
    }

    private val ideaListSchema = Schema.obj(
        properties = mapOf(
            "ideas" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Judul konten dakwah yang menarik dan relevan"),
                        "angle" to Schema.string(description = "Sudut pandang singkat konten"),
                        "hook" to Schema.string(description = "Kalimat pembuka slide 1 yang kuat"),
                        "suggestedFramework" to Schema.string(description = "Nama framework copywriting yang cocok seperti PAS, AIDA, atau Open Loop"),
                        "impactNote" to Schema.string(description = "Alasan singkat mengapa ide ini mudah disimpan/dibagikan")
                    )
                ),
                description = "Daftar 5 ide konten dakwah yang segar dan aplikatif"
            )
        )
    )

    private val scriptSchema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string(description = "Judul utama carousel"),
            "framework" to Schema.string(description = "Nama framework copywriting yang dipakai"),
            "slides" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "slideNumber" to Schema.integer(description = "Nomor urut slide mulai dari 1"),
                        "title" to Schema.string(description = "Subjudul singkat slide"),
                        "body" to Schema.string(description = "Isi narasi slide yang padat dan nyaman dibaca di layar"),
                        "visualCue" to Schema.string(description = "Arahan visual faceless singkat untuk desainer atau prompt AI")
                    )
                )
            ),
            "caption" to Schema.string(description = "Caption Instagram/Threads siap unggah"),
            "hashtags" to Schema.array(
                items = Schema.string(),
                description = "5 sampai 8 hashtag Islami yang relevan"
            ),
            "cta" to Schema.string(description = "Kalimat Call to Action penutup yang lembut")
        )
    )

    private val visualPromptSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Judul singkat konsep visual dalam Bahasa Indonesia"),
            "englishPrompt" to Schema.string(description = "Detailed English prompt for AI image generators, strictly faceless and sharia-compliant with no human faces or living beings"),
            "negativePrompt" to Schema.string(description = "English negative prompt excluding faces, portraits, humans, animals, text, and watermarks"),
            "styleNotes" to Schema.string(description = "Penjelasan gaya visual dan tips penggunaan dalam Bahasa Indonesia"),
            "lightingGuide" to Schema.string(description = "Ringkasan pencahayaan dan palet warna dalam Bahasa Indonesia"),
            "aspectRatio" to Schema.string(description = "Rasio gambar seperti 4:5 atau 9:16")
        )
    )

    private fun buildJsonModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        maxTokens: Int
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = systemPrompt,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    private val angleListSchema = Schema.obj(
        properties = mapOf(
            "angles" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Judul video menarik & memicu rasa penasaran"),
                        "storyAngle" to Schema.string(description = "Sudut pandang cerita singkat 1-2 kalimat"),
                        "openingHook10s" to Schema.string(description = "Kalimat hook pembuka 10 detik pertama yang kuat")
                    )
                ),
                description = "Tepat 3 angle ide video yang berbeda"
            )
        )
    )

    private val seoSchema = Schema.obj(
        properties = mapOf(
            "viralTitles" to Schema.array(items = Schema.string(), description = "3 alternatif judul viral YouTube"),
            "seoDescription" to Schema.string(description = "Deskripsi video SEO 1 paragraf dalam Bahasa Indonesia"),
            "hashtags" to Schema.array(items = Schema.string(), description = "6-10 hashtag populer"),
            "thumbnailPromptEn" to Schema.string(description = "English clickbait-style YouTube thumbnail prompt honoring the modesty rule"),
            "heroImagePromptEn" to Schema.string(description = "English cinematic Hero Banner / key visual prompt for the opening episode title, honoring the modesty rule"),
            "voiceDirectionPrompt" to Schema.string(description = "Arahan singkat produksi voice over (pacing, emosi, intonasi, jeda) dalam Bahasa Indonesia")
        )
    )

    private val seriesBibleSchema = Schema.obj(
        properties = mapOf(
            "seriesTitle" to Schema.string(description = "Judul serial drama/film"),
            "logline" to Schema.string(description = "Premis utama 1-2 kalimat"),
            "characters" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(),
                        "role" to Schema.string(description = "Peran seperti Protagonis, Antagonis, Mentor, Narator"),
                        "voiceId" to Schema.string(description = "ID suara Gemini TTS dari 30 pilihan"),
                        "dnaDescription" to Schema.string(description = "Deskripsi konsistensi visual sesuai aturan modesty")
                    )
                )
            ),
            "episodes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "episodeNumber" to Schema.integer(),
                        "title" to Schema.string(),
                        "summary" to Schema.string(description = "Ringkasan konflik episode"),
                        "cliffhanger" to Schema.string(description = "Gantungan cerita akhir episode")
                    )
                )
            )
        )
    )

    private val storyboardChunkSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Judul video/episode"),
            "synopsis" to Schema.string(description = "Ringkasan 1-2 kalimat"),
            "cta" to Schema.string(description = "Kalimat penutup CTA"),
            "scenes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "sceneNumber" to Schema.integer(),
                        "durationSec" to Schema.integer(),
                        "speaker" to Schema.string(),
                        "dialogue" to Schema.string(description = "Ringkasan/teks utama adegan"),
                        "suggestedVoiceId" to Schema.string(),
                        "dialogueLines" to Schema.array(
                            items = Schema.obj(
                                properties = mapOf(
                                    "speaker" to Schema.string(),
                                    "voiceId" to Schema.string(),
                                    "text" to Schema.string()
                                )
                            )
                        ),
                        "shots" to Schema.array(
                            items = Schema.obj(
                                properties = mapOf(
                                    "shotNumber" to Schema.integer(),
                                    "shotType" to Schema.string(description = "Contoh: Establishing Wide, Medium Shot, Close-up / Detail, Shot-Reverse-Shot"),
                                    "imagePromptEn" to Schema.string(description = "Detailed English still-frame prompt matching visual style, character DNA, and modesty rule"),
                                    "videoPromptEn" to Schema.string(description = "Detailed English cinematic motion prompt describing camera move, actor/ambient action, lighting for Veo/Google Flow/Kling")
                                )
                            )
                        ),
                        "location" to Schema.string(description = "Lokasi adegan, waktu & pencahayaan yang konsisten (Bahasa Inggris singkat)"),
                        "wardrobeNote" to Schema.string(description = "Catatan konsistensi busana/wardrobe & properti tokoh pada scene ini"),
                        "overlayTextContent" to Schema.string(description = "Teks overlay singkat 3-7 kata yang muncul di layar dalam Bahasa Indonesia"),
                        "imagePromptId" to Schema.string(description = "Ringkasan visual scene dalam Bahasa Indonesia yang mudah dibaca"),
                        "imagePromptEn" to Schema.string(),
                        "videoPromptEn" to Schema.string(),
                        "negativePrompt" to Schema.string()
                    )
                )
            )
        )
    )

    private val dracinConceptSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Judul drama pendek yang memikat dan sinematik"),
            "genre" to Schema.string(description = "Pilih 1 genre drama paling sesuai dari 19 genre drama"),
            "tropes" to Schema.array(items = Schema.string(), description = "3 tag/trope drama singkat"),
            "dramaticMatrix" to Schema.string(description = "Matriks konflik dramatik utama 2 kalimat"),
            "wardrobeDna" to Schema.string(description = "Arahan konsistensi busana/budaya/agama karakter sesuai toggle modesty"),
            "posterPrompt916En" to Schema.string(description = "English cinematic vertical 9:16 poster prompt matching modesty rule"),
            "characters" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(),
                        "role" to Schema.string(),
                        "voiceId" to Schema.string(),
                        "dnaDescription" to Schema.string()
                    )
                )
            ),
            "blocks" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "blockCode" to Schema.string(description = "A, B, C, D, E, F"),
                        "title" to Schema.string(description = "Judul babak mis. Hook & Opening"),
                        "summary" to Schema.string(description = "Ringkasan kejadian pada babak ini")
                    )
                )
            )
        )
    )

    private val suggestModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                maxOutputTokens = 512
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
    }

    private val ideaPrimary by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, ideaListSchema, 4096) }
    private val ideaFallback by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, ideaListSchema, 4096) }

    private val scriptPrimary by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, scriptSchema, 8192) }
    private val scriptFallback by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, scriptSchema, 8192) }

    private val visualPrimary by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, visualPromptSchema, 4096) }
    private val visualFallback by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, visualPromptSchema, 4096) }

    private val anglePrimary by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, angleListSchema, 2048) }
    private val angleFallback by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, angleListSchema, 2048) }

    private val seoPrimary by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, seoSchema, 2048) }
    private val seoFallback by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, seoSchema, 2048) }

    private val seriesPrimary by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, seriesBibleSchema, 8192) }
    private val seriesFallback by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, seriesBibleSchema, 8192) }

    private val storyboardPrimary by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, storyboardChunkSchema, 8192) }
    private val storyboardFallback by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, storyboardChunkSchema, 8192) }

    private val dracinPrimary by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, dracinConceptSchema, 8192) }
    private val dracinFallback by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, dracinConceptSchema, 8192) }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun streamJsonWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        prompt: String
    ): String {
        suspend fun runAttempt(model: GenerativeModel): String {
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            return buffer.toString()
        }

        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { runAttempt(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient failure; failing over to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { runAttempt(fallback) }
    }

    suspend fun generateIdeas(
        topic: String,
        angle: String,
        tone: ContentTone,
        brandName: String
    ): List<GeneratedIdea> {
        val prompt = """
            Buatkan tepat 5 ide konten dakwah carousel/poster dalam Bahasa Indonesia.
            Topik atau kebutuhan audiens: $topic
            Sudut pandang utama: $angle
            Gaya bahasa brand "$brandName": ${tone.label} (${tone.instruction}).
            Setiap ide harus memiliki judul tajam, sudut pandang singkat, hook pembuka slide 1, rekomendasi framework copywriting, dan alasan kenapa mudah dibagikan.
        """.trimIndent()

        val rawJson = streamJsonWithFallback(ideaPrimary, ideaFallback, prompt)
        if (rawJson.isBlank()) error("Respons AI kosong. Silakan coba lagi.")

        val root = JSONObject(rawJson)
        val ideasArray = root.getJSONArray("ideas")
        return (0 until ideasArray.length()).map { index ->
            val obj = ideasArray.getJSONObject(index)
            GeneratedIdea(
                title = obj.getString("title"),
                angle = obj.optString("angle", angle),
                hook = obj.getString("hook"),
                suggestedFramework = obj.optString("suggestedFramework", "PAS"),
                impactNote = obj.optString("impactNote", "")
            )
        }
    }

    suspend fun generateCarouselScript(
        topic: String,
        framework: CopywritingFramework,
        slideCount: Int,
        tone: ContentTone,
        brandKit: BrandKit
    ): GeneratedScript {
        val prompt = """
            Buatkan naskah konten dakwah carousel siap desain dalam Bahasa Indonesia.
            Topik utama: $topic
            Framework copywriting wajib: ${framework.name} (${framework.shortDesc})
            Jumlah slide tepat: $slideCount slide
            Identitas brand: ${brandKit.studioName} (${brandKit.accountHandle})
            Gaya bahasa: ${tone.label} (${tone.instruction})
            Arahan CTA default: ${brandKit.defaultCta}
            Aturan penting:
            - Setiap slide harus ringkas, mudah dibaca di layar HP, dan memiliki visualCue yang 100% faceless (tanpa wajah manusia atau makhluk hidup).
            - Jika menyebut ayat atau hadits, hindari nomor ayat/hadits kecuali Anda 100% yakin tepat.
        """.trimIndent()

        val rawJson = streamJsonWithFallback(scriptPrimary, scriptFallback, prompt)
        if (rawJson.isBlank()) error("Respons AI kosong. Silakan coba lagi.")

        val root = JSONObject(rawJson)
        val slidesArray = root.getJSONArray("slides")
        val slides = (0 until slidesArray.length()).map { index ->
            val s = slidesArray.getJSONObject(index)
            CarouselSlide(
                slideNumber = s.optInt("slideNumber", index + 1),
                title = s.getString("title"),
                body = s.getString("body"),
                visualCue = s.optString("visualCue", "Nuansa arsitektur islami hangat tanpa wajah")
            )
        }
        val hashtagsArray = root.optJSONArray("hashtags")
        val hashtags = if (hashtagsArray != null) {
            (0 until hashtagsArray.length()).map { hashtagsArray.getString(it) }
        } else {
            emptyList()
        }

        return GeneratedScript(
            headline = root.getString("headline"),
            framework = root.optString("framework", framework.name),
            slides = slides,
            caption = root.optString("caption", ""),
            hashtags = hashtags,
            cta = root.optString("cta", brandKit.defaultCta)
        )
    }

    suspend fun generateVisualPrompt(
        sceneConcept: String,
        stylePreset: String,
        aspectRatio: String,
        lightingMood: String,
        modestyMode: ModestyMode = ModestyMode.STRICT_FACELESS
    ): GeneratedVisualPrompt {
        val prompt = """
            Buatkan prompt gambar AI berbahasa Inggris berkualitas tinggi.
            Aturan tampilan visual WAJIB: ${modestyMode.promptDirective}
            Konsep adegan: $sceneConcept
            Gaya visual: $stylePreset
            Pencahayaan & suasana: $lightingMood
            Rasio aspek: $aspectRatio
            Sertakan parameter komposisi, tekstur editorial, palet warna elegan, negativePrompt yang kuat, dan penjelasan gaya dalam Bahasa Indonesia.
        """.trimIndent()

        val rawJson = streamJsonWithFallback(visualPrimary, visualFallback, prompt)
        if (rawJson.isBlank()) error("Respons AI kosong. Silakan coba lagi.")

        val root = JSONObject(rawJson)
        return GeneratedVisualPrompt(
            title = root.optString("title", sceneConcept.take(60)),
            englishPrompt = root.getString("englishPrompt"),
            negativePrompt = root.optString("negativePrompt", modestyMode.defaultNegative),
            styleNotes = root.optString("styleNotes", ""),
            lightingGuide = root.optString("lightingGuide", lightingMood),
            aspectRatio = root.optString("aspectRatio", aspectRatio)
        )
    }

    suspend fun suggestFieldText(
        fieldInstruction: String
    ): String {
        val response = withTimeout(18_000L) {
            suggestModel.generateContent(
                "$fieldInstruction\nBerikan HANYA 1 teks saran singkat yang langsung siap pakai tanpa tanda kutip, tanpa nomor, dan tanpa kalimat pengantar."
            )
        }
        return response.text?.trim().orEmpty().trim('"', '“', '”')
            .ifBlank { error("AI belum memberikan saran. Silakan coba lagi.") }
    }

    suspend fun generateVideoAngles(
        topic: String,
        genre: VideoGenre,
        language: VoiceLanguage
    ): List<VideoAngleIdea> {
        val prompt = """
            Buatkan tepat 3 angle ide video yang sangat menarik dalam bahasa ${language.label}.
            Niche/Genre: ${genre.name} (${genre.description})
            Topik awal: $topic
            Setiap angle harus punya judul memicu rasa penasaran, sudut pandang cerita berbeda, dan hook 10 detik pertama yang kuat.
        """.trimIndent()
        val raw = streamJsonWithFallback(anglePrimary, angleFallback, prompt)
        if (raw.isBlank()) error("Respons angle ide kosong.")
        val arr = JSONObject(raw).getJSONArray("angles")
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            VideoAngleIdea(
                title = o.optString("title", topic),
                storyAngle = o.optString("storyAngle", ""),
                openingHook10s = o.optString("openingHook10s", "")
            )
        }
    }

    suspend fun generateSeoPack(
        title: String,
        synopsis: String,
        genre: VideoGenre,
        visualStyle: VisualStylePreset,
        aspectRatio: String,
        modestyMode: ModestyMode
    ): YoutubeSeoPack {
        val prompt = """
            Buatkan paket pra-produksi SEO YouTube dalam Bahasa Indonesia untuk video:
            Judul: $title
            Genre: ${genre.name}
            Ringkasan: $synopsis
            Gaya visual: ${visualStyle.name} (${visualStyle.promptSuffix})
            Rasio thumbnail: $aspectRatio
            Aturan visual WAJIB untuk thumbnailPromptEn: ${modestyMode.promptDirective}
            Hasilkan 3 judul viral alternatif, 1 paragraf deskripsi SEO, 6-10 hashtag populer, thumbnailPromptEn (bahasa Inggris, mencolok clickbait elegan), heroImagePromptEn (bahasa Inggris untuk gambar hero/key visual judul episode dengan ruang teks), dan voiceDirectionPrompt (arahan produksi voice over/pacing/emosi Bahasa Indonesia).
        """.trimIndent()
        val raw = streamJsonWithFallback(seoPrimary, seoFallback, prompt)
        if (raw.isBlank()) error("Respons SEO kosong.")
        val root = JSONObject(raw)
        val titlesArr = root.optJSONArray("viralTitles")
        val tagsArr = root.optJSONArray("hashtags")
        return YoutubeSeoPack(
            viralTitles = titlesArr?.let { a -> (0 until a.length()).map { a.getString(it) } }.orEmpty(),
            seoDescription = root.optString("seoDescription", ""),
            hashtags = tagsArr?.let { a -> (0 until a.length()).map { a.getString(it) } }.orEmpty(),
            thumbnailPromptEn = root.optString("thumbnailPromptEn", ""),
            heroImagePromptEn = root.optString("heroImagePromptEn", ""),
            voiceDirectionPrompt = root.optString("voiceDirectionPrompt", "")
        )
    }

    suspend fun generateSeriesBible(
        premise: String,
        genre: VideoGenre,
        episodeCount: Int,
        modestyMode: ModestyMode,
        onProgress: (String) -> Unit = {}
    ): SeriesBible {
        val safeCount = episodeCount.coerceIn(1, 100)
        val chunkSize = 10
        val totalChunks = (safeCount + chunkSize - 1) / chunkSize
        val allowedVoices = StudioCatalog.voicePersonas.joinToString(", ") { "${it.id}(${it.gender.label})" }
        val validVoices = StudioCatalog.voicePersonas.map { it.id }.toSet()

        var seriesTitle = premise.take(60)
        var logline = premise
        var chars = emptyList<CharacterDnaProfile>()
        val allEpisodes = mutableListOf<SeriesEpisodeOutline>()

        for (chunkIdx in 0 until totalChunks) {
            val startEp = chunkIdx * chunkSize + 1
            val endEp = (startEp + chunkSize - 1).coerceAtMost(safeCount)
            onProgress("Menyusun Episode $startEp–$endEp dari $safeCount (bagian ${chunkIdx + 1}/$totalChunks)...")

            val prevTail = allEpisodes.takeLast(3).joinToString(" | ") {
                "Ep ${it.episodeNumber} '${it.title}': ${it.summary.take(90)} (Cliffhanger: ${it.cliffhanger.take(60)})"
            }
            val charBlock = if (chars.isNotEmpty()) {
                chars.joinToString("\n") { "- ${it.name} (${it.role}, voice=${it.voiceId}): ${it.dnaDescription}" }
            } else {
                "Buat 2-4 karakter tetap yang memiliki peran jelas."
            }
            val prompt = """
                Rancang Series Bible untuk film / drama berseri dalam Bahasa Indonesia.
                Premis serial: $premise
                Genre: ${genre.name} (${genre.description})
                Total episode serial: $safeCount episode
                Bagian saat ini: Episode $startEp sampai Episode $endEp (tepat ${endEp - startEp + 1} episode).
                ${if (prevTail.isNotBlank()) "Kontinuitas dari episode sebelumnya: $prevTail" else "Ini adalah awal serial — bangun hook dan konflik utama yang kuat."}
                ATURAN VISUAL WAJIB UNTUK DNA KARAKTER: ${modestyMode.promptDirective}
                Panduan DNA: ${modestyMode.dnaGuidance}
                Pilih voiceId untuk tiap karakter HANYA dari daftar resmi ini: $allowedVoices.
                Karakter tetap:
                $charBlock
                Hasilkan ringkasan konflik & cliffhanger akhir untuk SETIAP episode $startEp sampai $endEp.
            """.trimIndent()
            val raw = streamJsonWithFallback(seriesPrimary, seriesFallback, prompt)
            if (raw.isBlank()) error("Respons Series Bible kosong pada bagian ${chunkIdx + 1}.")
            val root = JSONObject(raw)
            if (chunkIdx == 0) {
                seriesTitle = root.optString("seriesTitle", seriesTitle)
                logline = root.optString("logline", logline)
                val charsArr = root.optJSONArray("characters")
                chars = charsArr?.let { a ->
                    (0 until a.length()).map { idx ->
                        val c = a.getJSONObject(idx)
                        val v = c.optString("voiceId", "Charon")
                        CharacterDnaProfile(
                            name = c.optString("name", "Tokoh ${idx + 1}"),
                            role = c.optString("role", "Pemeran"),
                            voiceId = if (v in validVoices) v else StudioCatalog.voicePersonas[idx % 2].id,
                            dnaDescription = c.optString("dnaDescription", "")
                        )
                    }
                }.orEmpty()
            }
            val epsArr = root.optJSONArray("episodes")
            epsArr?.let { a ->
                for (idx in 0 until a.length()) {
                    val e = a.getJSONObject(idx)
                    allEpisodes.add(
                        SeriesEpisodeOutline(
                            episodeNumber = startEp + idx,
                            title = e.optString("title", "Episode ${startEp + idx}"),
                            summary = e.optString("summary", ""),
                            cliffhanger = e.optString("cliffhanger", "")
                        )
                    )
                }
            }
        }
        return SeriesBible(
            seriesTitle = seriesTitle,
            genre = genre.name,
            logline = logline,
            totalEpisodes = safeCount,
            characters = chars,
            episodes = allEpisodes
        )
    }

    suspend fun generateVideoStoryboard(
        titleOrBrief: String,
        genre: VideoGenre,
        format: VideoFormat,
        durationOption: VideoDurationOption,
        visualStyle: VisualStylePreset,
        aspectRatio: String,
        modestyMode: ModestyMode,
        language: VoiceLanguage,
        brandKit: BrandKit,
        characterDna: List<CharacterDnaProfile> = emptyList(),
        episodeNumber: Int? = null,
        defaultSceneDurationSec: Int = 10,
        defaultSceneOptions: ScenePromptOptions = ScenePromptOptions(),
        customEpisodeDurationSec: Int? = null,
        onProgress: (String) -> Unit = {}
    ): GeneratedStoryboard {
        val safeSceneDur = defaultSceneDurationSec.coerceIn(1, 120)
        val rawTotalScenes = if (customEpisodeDurationSec != null && customEpisodeDurationSec > 0) {
            (customEpisodeDurationSec + safeSceneDur - 1) / safeSceneDur
        } else {
            ((durationOption.minutes * 60) + safeSceneDur - 1) / safeSceneDur
        }
        val totalScenes = rawTotalScenes.coerceIn(1, 48)
        val wordsPerSceneMin = (safeSceneDur * 1.8).toInt().coerceAtLeast(8)
        val wordsPerSceneMax = (safeSceneDur * 2.5).toInt().coerceAtLeast(wordsPerSceneMin + 4)
        val targetDurationLabel = if (customEpisodeDurationSec != null && customEpisodeDurationSec > 0) {
            "$customEpisodeDurationSec dtk ($totalScenes scene × $safeSceneDur dtk)"
        } else {
            "${durationOption.label} ($totalScenes scene × $safeSceneDur dtk${if (rawTotalScenes > 48) ", dibatasi 48 scene/generate agar stabil" else ""})"
        }
        val chunkSize = 4
        val validVoices = StudioCatalog.voicePersonas.map { it.id }.toSet()
        val dnaText = if (characterDna.isNotEmpty()) {
            characterDna.joinToString("\n") { "- ${it.name} (${it.role}, voice=${it.voiceId}): ${it.dnaDescription}" }
        } else {
            "Gunakan konsistensi visual seragam sesuai panduan: ${modestyMode.dnaGuidance}"
        }
        val formatRule = when (format) {
            VideoFormat.MOVIE_STORYTELLING ->
                "Gunakan FORMAT FILM STORYTELLING (MOVIE MAKER): BUKAN dialog 2 orang! Gunakan 1 suara Narator utama yang puitis/dramatis/mengalir mengiringi adegan VIDEO BERGERAK sinematik (establishing shot, slow push-in, tracking shot, B-roll atmosferik, transisi match-cut mulus antar adegan). Isi dialogueLines dengan 1 baris narasi Narator yang menyentuh per scene."
            VideoFormat.DIALOGUE ->
                "Gunakan DIALOG TURN-TAKING bergantian minimal 2 karakter (isi dialogueLines dengan speaker, voiceId berbeda, dan teks dialog natural bergantian). Gunakan sinematografi Shot-Reverse-Shot untuk Google Flow/Veo/Kling."
            VideoFormat.CAROUSEL_MOTION ->
                "Gunakan NARASI CAROUSEL slide-by-slide yang padat, emosional, dengan 1 suara Narator konsisten."
        }

        val allScenes = mutableListOf<VideoScene>()
        var finalTitle = titleOrBrief.take(80)
        var finalSynopsis = ""
        var finalCta = brandKit.defaultCta
        val totalChunks = (totalScenes + chunkSize - 1) / chunkSize

        for (chunkIdx in 0 until totalChunks) {
            val startScene = chunkIdx * chunkSize + 1
            val endScene = (startScene + chunkSize - 1).coerceAtMost(totalScenes)
            val countInChunk = endScene - startScene + 1
            onProgress("Menulis adegan $startScene–$endScene dari $totalScenes (bagian ${chunkIdx + 1}/$totalChunks)...")

            val prevTail = allScenes.takeLast(2).joinToString(" | ") {
                "Scene ${it.sceneNumber}: ${it.dialogue.take(100)}"
            }
            val prompt = """
                Buatkan bagian storyboard video (${if (episodeNumber != null) "EPISODE $episodeNumber" else "Video Tunggal"}) dalam bahasa ${language.label}.
                Judul/Premis: $titleOrBrief
                Genre/Niche: ${genre.name} (${genre.description})
                Target Total Durasi: $targetDurationLabel
                Bagian Saat Ini: Scene $startScene sampai Scene $endScene (tepat $countInChunk adegan).
                ${if (prevTail.isNotBlank()) "Kontinuitas dari adegan sebelumnya: $prevTail" else "Ini adalah adegan pembuka — mulai dengan hook kuat."}
                Format: ${format.label} — $formatRule
                Gaya Visual WAJIB: ${visualStyle.name} (${visualStyle.promptSuffix})
                Rasio aspek: $aspectRatio
                ATURAN VISUAL WAJIB UNTUK SEMUA SHOT: ${modestyMode.promptDirective}
                DNA KONSISTENSI KARAKTER/OBJEK (WAJIB DIPERTAHANKAN DI SETIAP PROMPT):
                $dnaText
                Untuk SETIAP scene wajib hasilkan:
                - sceneNumber berurutan ($startScene..$endScene)
                - durationSec WAJIB tepat $safeSceneDur detik per scene (DILARANG mengubah ke 20 atau angka lain).
                - panjang dialogue/narasi seimbang $wordsPerSceneMin–$wordsPerSceneMax kata agar pas dibacakan dalam $safeSceneDur detik.
                - location: lokasi adegan, waktu (pagi/siang/malam) & pencahayaan konsisten antar scene.
                - wardrobeNote: catatan busana/wardrobe & properti yang dikunci konsisten antar scene.
                - overlayTextContent: teks overlay singkat 3-7 kata yang kuat dalam Bahasa Indonesia.
                - dialogueLines (1-3 giliran dialog/narasi)
                - shots: tepat 4 visual shot (shot 1 Establishing Wide, shot 2 Medium/Action, shot 3 Shot-Reverse-Shot / Angle B, shot 4 Detail/Emotional Beat), masing-masing berisi imagePromptEn (masukkan gaya visual & DNA!) dan videoPromptEn (gerakan kamera, aksi karakter/lingkungan, pencahayaan standar film untuk Google Flow / Veo / Kling).
                - imagePromptId (deskripsi prompt visual dalam Bahasa Indonesia yang jelas & mudah dipahami)
                - imagePromptEn & videoPromptEn ringkasan shot 1.
                - negativePrompt sesuai aturan visual wajib.
                Brand/Watermark: ${brandKit.studioName} (${brandKit.accountHandle})
                CTA default: ${brandKit.defaultCta}
            """.trimIndent()

            val rawJson = streamJsonWithFallback(storyboardPrimary, storyboardFallback, prompt)
            if (rawJson.isBlank()) error("Respons storyboard kosong pada bagian ${chunkIdx + 1}.")
            val root = JSONObject(rawJson)
            if (chunkIdx == 0) {
                finalTitle = root.optString("title", finalTitle)
                finalSynopsis = root.optString("synopsis", "")
                finalCta = root.optString("cta", finalCta)
            }
            val scenesArr = root.optJSONArray("scenes") ?: continue
            for (idx in 0 until scenesArr.length()) {
                val s = scenesArr.getJSONObject(idx)
                val absNum = startScene + idx
                val rawVoice = s.optString("suggestedVoiceId", "Charon")
                val safeVoice = if (rawVoice in validVoices) rawVoice else StudioCatalog.voicePersonas[absNum % 2].id

                val dlArr = s.optJSONArray("dialogueLines")
                val dialogueLines = dlArr?.let { arr ->
                    (0 until arr.length()).map { i ->
                        val dl = arr.getJSONObject(i)
                        val dv = dl.optString("voiceId", safeVoice)
                        DialogueLine(
                            speaker = dl.optString("speaker", "Narator"),
                            voiceId = if (dv in validVoices) dv else safeVoice,
                            text = dl.optString("text", "")
                        )
                    }
                }.orEmpty()

                val shotsArr = s.optJSONArray("shots")
                val shots = shotsArr?.let { arr ->
                    (0 until arr.length()).map { i ->
                        val sh = arr.getJSONObject(i)
                        SceneShot(
                            shotNumber = sh.optInt("shotNumber", i + 1),
                            shotType = sh.optString("shotType", "Shot ${i + 1}"),
                            imagePromptEn = sh.optString("imagePromptEn", ""),
                            videoPromptEn = sh.optString("videoPromptEn", "")
                        )
                    }
                }.orEmpty()

                val fallbackDialogue = s.optString("dialogue").ifBlank {
                    dialogueLines.joinToString(" ") { "${it.speaker}: ${it.text}" }
                }
                allScenes.add(
                    VideoScene(
                        sceneNumber = absNum,
                        durationSec = defaultSceneDurationSec.coerceIn(1, 120),
                        speaker = s.optString("speaker", dialogueLines.firstOrNull()?.speaker ?: "Narator"),
                        dialogue = fallbackDialogue,
                        suggestedVoiceId = dialogueLines.firstOrNull()?.voiceId ?: safeVoice,
                        imagePromptEn = s.optString("imagePromptEn").ifBlank { shots.firstOrNull()?.imagePromptEn.orEmpty() },
                        videoPromptEn = s.optString("videoPromptEn").ifBlank { shots.firstOrNull()?.videoPromptEn.orEmpty() },
                        negativePrompt = s.optString("negativePrompt", modestyMode.defaultNegative),
                        shots = shots,
                        dialogueLines = dialogueLines,
                        imagePromptId = s.optString("imagePromptId"),
                        location = s.optString("location"),
                        wardrobeNote = s.optString("wardrobeNote"),
                        overlayTextContent = s.optString("overlayTextContent"),
                        options = defaultSceneOptions
                    )
                )
            }
        }

        if (allScenes.isEmpty()) error("Tidak ada adegan yang berhasil dihasilkan. Silakan coba lagi.")

        onProgress("Menyusun paket SEO & prompt thumbnail YouTube...")
        val seoPack = runCatching {
            generateSeoPack(
                title = finalTitle,
                synopsis = finalSynopsis.ifBlank { titleOrBrief },
                genre = genre,
                visualStyle = visualStyle,
                aspectRatio = aspectRatio,
                modestyMode = modestyMode
            )
        }.getOrNull()

        return GeneratedStoryboard(
            title = finalTitle,
            genre = genre.name,
            formatLabel = format.label,
            aspectRatio = aspectRatio,
            visualStyle = visualStyle.name,
            durationLabel = durationOption.label,
            synopsis = finalSynopsis.ifBlank { titleOrBrief },
            scenes = allScenes,
            cta = finalCta,
            seoPack = seoPack,
            characterDnaSummary = if (characterDna.isNotEmpty()) characterDna.joinToString(", ") { "${it.name} (${it.voiceId})" } else "",
            episodeNumber = episodeNumber
        )
    }

    suspend fun generateDracinFullAuto(
        idea: String,
        preferredGenre: String,
        blockCount: Int,
        panelsPerBlock: Int,
        culturalTheme: String,
        location: String,
        audience: String,
        mood: String,
        visualStyle: VisualStylePreset,
        aspectRatio: String,
        modestyMode: ModestyMode,
        language: VoiceLanguage,
        brandKit: BrandKit,
        defaultSceneDurationSec: Int = 10,
        defaultSceneOptions: ScenePromptOptions = ScenePromptOptions(),
        onProgress: (String) -> Unit = {},
        onLog: (String) -> Unit = {}
    ): Pair<DracinConcept, GeneratedStoryboard> {
        val safeBlocks = blockCount.coerceIn(2, 6)
        val safePanels = panelsPerBlock.coerceIn(3, 6)
        val blockLetters = ('A'..'F').take(safeBlocks).map { it.toString() }
        val allowedVoices = StudioCatalog.voicePersonas.joinToString(", ") { "${it.id}(${it.gender.label})" }
        val allowedGenres = StudioV2Catalog.dramaGenres.joinToString(", ")

        onProgress("1/3 Merancang Konsep Drama, Karakter & Wardrobe DNA...")
        onLog("Auto-Dracin: merancang konsep ($safeBlocks blok × $safePanels panel)...")

        val conceptPrompt = """
            Anda adalah showrunner Auto-Dracin profesional. Rancang paket drama pendek vertikal siap produksi dalam bahasa ${language.label}.
            Ide utama: $idea
            Genre pilihan pengguna: ${preferredGenre.ifBlank { "Otomatis pilih terbaik dari: $allowedGenres" }}
            Struktur babak tepat $safeBlocks blok: ${blockLetters.joinToString(", ")} (Blok A Hook & Opening, pertengahan Catalyst/Escalation/Climax, blok terakhir Resolution).
            Tema Budaya / Agama / Gaya Busana: ${culturalTheme.ifBlank { "Islami modern elegan / Nusantara sopan" }}
            Lokasi Spesifik: ${location.ifBlank { "Bebas sinematik" }}
            Target Audiens: ${audience.ifBlank { "Umum dewasa muda" }}
            Mood / Vibe: ${mood.ifBlank { "Dramatik, hangat, emosional" }}
            ATURAN VISUAL WAJIB (SANGAT KETAT): ${modestyMode.promptDirective}
            Panduan DNA: ${modestyMode.dnaGuidance}
            Pilih voiceId untuk tiap karakter HANYA dari daftar: $allowedVoices.
            Buat 2–4 karakter tetap + Wardrobe DNA konsisten + ringkasan Blok ${blockLetters.joinToString("–")} + posterPrompt916En berbahasa Inggris yang sinematik & patuh aturan visual wajib.
        """.trimIndent()

        val rawConcept = streamJsonWithFallback(dracinPrimary, dracinFallback, conceptPrompt)
        if (rawConcept.isBlank()) error("Respons konsep Auto-Dracin kosong.")
        val root = JSONObject(rawConcept)
        val validVoices = StudioCatalog.voicePersonas.map { it.id }.toSet()

        val chars = root.optJSONArray("characters")?.let { arr ->
            (0 until arr.length()).map { idx ->
                val c = arr.getJSONObject(idx)
                val v = c.optString("voiceId", "Charon")
                CharacterDnaProfile(
                    name = c.optString("name", "Tokoh ${idx + 1}"),
                    role = c.optString("role", "Pemeran"),
                    voiceId = if (v in validVoices) v else StudioCatalog.voicePersonas[idx % 2].id,
                    dnaDescription = c.optString("dnaDescription", "")
                )
            }
        }.orEmpty()

        val blocks = root.optJSONArray("blocks")?.let { arr ->
            (0 until arr.length()).map { idx ->
                val b = arr.getJSONObject(idx)
                DracinBlockSummary(
                    blockCode = b.optString("blockCode", blockLetters.getOrElse(idx) { "${idx + 1}" }),
                    title = b.optString("title", "Blok ${idx + 1}"),
                    summary = b.optString("summary", "")
                )
            }
        }.orEmpty()

        val tropes = root.optJSONArray("tropes")?.let { a -> (0 until a.length()).map { a.getString(it) } }.orEmpty()
        val concept = DracinConcept(
            title = root.optString("title", idea.take(60)),
            genre = root.optString("genre", preferredGenre.ifBlank { "Alur Drama & Dracin" }),
            tropes = tropes,
            dramaticMatrix = root.optString("dramaticMatrix", idea),
            wardrobeDna = root.optString("wardrobeDna", culturalTheme),
            posterPrompt916En = root.optString("posterPrompt916En", ""),
            blocks = blocks,
            characters = chars
        )
        onLog("Auto-Dracin: konsep '${concept.title}' (${concept.genre}) siap, lanjut storyboard...")

        val totalScenes = (safeBlocks * safePanels).coerceIn(6, 24)
        val syntheticDuration = VideoDurationOption(
            minutes = (totalScenes / 2).coerceAtLeast(1),
            label = "$safeBlocks Blok × $safePanels Panel",
            tag = "Auto-Dracin",
            sceneCount = totalScenes
        )
        val syntheticGenre = VideoGenre(
            id = "dracin_auto",
            name = concept.genre,
            badge = "DRACIN",
            description = concept.dramaticMatrix
        )
        val blockBrief = blocks.joinToString("\n") { "Blok ${it.blockCode} (${it.title}): ${it.summary}" }
        val fullBrief = """
            Judul Drama: ${concept.title}
            Matriks Dramatik: ${concept.dramaticMatrix}
            Wardrobe / Budaya DNA: ${concept.wardrobeDna}
            Alur Babak:
            $blockBrief
        """.trimIndent()

        val sb = generateVideoStoryboard(
            titleOrBrief = fullBrief,
            genre = syntheticGenre,
            format = VideoFormat.DIALOGUE,
            durationOption = syntheticDuration,
            visualStyle = visualStyle,
            aspectRatio = aspectRatio,
            modestyMode = modestyMode,
            language = language,
            brandKit = brandKit,
            characterDna = chars,
            defaultSceneDurationSec = defaultSceneDurationSec,
            defaultSceneOptions = defaultSceneOptions,
            onProgress = { msg -> onProgress("2/3 $msg") }
        ).copy(
            title = concept.title,
            dracinConcept = concept
        )
        onProgress("3/3 Pipeline Auto-Dracin selesai!")
        onLog("Auto-Dracin selesai: ${sb.scenes.size} panel siap dirender.")
        return concept to sb
    }

    private suspend fun <T> retryWithBackoff(
        label: String,
        maxAttempts: Int = 3,
        onLog: ((String) -> Unit)? = null,
        block: suspend () -> T
    ): T {
        val delaysMs = longArrayOf(2_000L, 5_000L, 10_000L)
        var lastErr: Exception? = null
        for (attempt in 0 until maxAttempts) {
            try {
                return block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastErr = e
                val isBusy = isTransientFailure(e) ||
                    e.message.orEmpty().lowercase().let { m ->
                        "overloaded" in m || "unavailable" in m || "503" in m || "429" in m || "high demand" in m || "sibuk" in m
                    }
                if (!isBusy || attempt >= maxAttempts - 1) throw e
                val waitMs = delaysMs.getOrElse(attempt) { 5_000L }
                onLog?.invoke("$label sibuk/limit — coba ulang #${attempt + 2} dalam ${waitMs / 1000} dtk...")
                kotlinx.coroutines.delay(waitMs)
            }
        }
        throw lastErr ?: IllegalStateException("$label gagal.")
    }

    suspend fun generateSceneImage(
        englishPrompt: String,
        negativePrompt: String,
        onLog: ((String) -> Unit)? = null
    ): Bitmap {
        val model = Firebase.ai.generativeModel(
            modelName = IMAGE_MODEL,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
        val fullPrompt = if (negativePrompt.isNotBlank()) {
            "$englishPrompt. Avoid completely: $negativePrompt."
        } else {
            englishPrompt
        }
        return retryWithBackoff("Gemini Image", maxAttempts = 2, onLog = onLog) {
            val response = withTimeout(IMAGE_TIMEOUT_MS) {
                model.generateContent(fullPrompt)
            }
            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()?.firstOrNull()
                ?: error("Model gambar tidak mengembalikan visual. Pastikan proyek Firebase sudah memakai paket Blaze / billing aktif.")
            imagePart.image
        }
    }

    @OptIn(PublicPreviewAPI::class)
    suspend fun generateVoiceOver(
        text: String,
        voice: VoicePersona,
        language: VoiceLanguage,
        deliveryStyle: String,
        outputDir: File,
        customDeliveryStyle: String = ""
    ): GeneratedVoiceOver {
        val ttsModel = Firebase.ai.generativeModel(
            modelName = TTS_MODEL,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.AUDIO)
                speechConfig = SpeechConfig(
                    voice = Voice(voice.id)
                )
            }
        )

        val extraStyle = if (customDeliveryStyle.isNotBlank()) " — instruksi gaya tambahan: $customDeliveryStyle" else ""
        val prompt = """
            Bacakan teks narasi berikut secara natural dalam bahasa ${language.label} (${language.code}) dengan gaya intonasi "$deliveryStyle"$extraStyle.
            Jangan tambahkan pembuka atau komentar tambahan—hanya bacakan isi teks berikut:

            $text
        """.trimIndent()

        val response = withTimeout(45_000L) {
            ttsModel.generateContent(prompt)
        }

        val audioPart = response.candidates.firstOrNull()
            ?.content?.parts?.filterIsInstance<InlineDataPart>()?.firstOrNull()
            ?: error("Model tidak mengembalikan data audio. Coba teks lebih singkat atau periksa koneksi.")

        val rawBytes = audioPart.inlineData
        val mime = audioPart.mimeType.lowercase()
        val sampleRate = Regex("rate=(\\d+)").find(mime)?.groupValues?.get(1)?.toIntOrNull() ?: 24000
        val wavBytes = if (mime.contains("wav") || isWavHeader(rawBytes)) {
            rawBytes
        } else {
            wrapPcm16MonoAsWav(rawBytes, sampleRate)
        }
        val durationSec = if (isWavHeader(wavBytes) && wavBytes.size > 44) {
            (wavBytes.size - 44).toFloat() / (sampleRate * 2f)
        } else {
            rawBytes.size.toFloat() / (sampleRate * 2f)
        }

        val file = withContext(Dispatchers.IO) {
            if (!outputDir.exists()) outputDir.mkdirs()
            outputDir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(20)?.forEach {
                runCatching { it.delete() }
            }
            val target = File(outputDir, "vo_${System.currentTimeMillis()}.wav")
            target.writeBytes(wavBytes)
            target
        }

        return GeneratedVoiceOver(
            filePath = file.absolutePath,
            voiceName = voice.name,
            genderLabel = voice.gender.label,
            languageLabel = language.label,
            durationSec = durationSec
        )
    }

    @OptIn(PublicPreviewAPI::class)
    private suspend fun synthesizePcm16Mono(
        text: String,
        voice: VoicePersona,
        language: VoiceLanguage,
        deliveryStyle: String,
        customDeliveryStyle: String,
        onLog: ((String) -> Unit)? = null
    ): Pair<ByteArray, Int> {
        val ttsModel = Firebase.ai.generativeModel(
            modelName = TTS_MODEL,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.AUDIO)
                speechConfig = SpeechConfig(voice = Voice(voice.id))
            }
        )
        val extraStyle = if (customDeliveryStyle.isNotBlank()) " — instruksi gaya tambahan: $customDeliveryStyle" else ""
        val prompt = """
            Bacakan teks narasi berikut secara natural dalam bahasa ${language.label} (${language.code}) dengan gaya intonasi "$deliveryStyle"$extraStyle.
            Jangan tambahkan pembuka atau komentar tambahan—hanya bacakan isi teks berikut:

            $text
        """.trimIndent()

        return retryWithBackoff("TTS ${voice.name}", maxAttempts = 2, onLog = onLog) {
            val response = withTimeout(45_000L) { ttsModel.generateContent(prompt) }
            val audioPart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<InlineDataPart>()?.firstOrNull()
                ?: error("Model tidak mengembalikan data audio untuk ${voice.name}.")
            val rawBytes = audioPart.inlineData
            val mime = audioPart.mimeType.lowercase()
            val headerRate = parseWavSampleRate(rawBytes)
            val sampleRate = headerRate ?: Regex("rate=(\\d+)").find(mime)?.groupValues?.get(1)?.toIntOrNull() ?: 24000
            val pcm = if (isWavHeader(rawBytes)) extractPcmFromWav(rawBytes) else rawBytes
            pcm to sampleRate
        }
    }

    /**
     * Multi-Voice Dialogue Stitcher: records each turn in [lines] with its own character voiceId,
     * aligns sample rates to 24 kHz 16-bit mono PCM, inserts a 350ms natural pause, and writes 1 WAV.
     */
    suspend fun generateDialogueSceneAudio(
        lines: List<DialogueLine>,
        fallbackVoice: VoicePersona,
        language: VoiceLanguage,
        deliveryStyle: String,
        outputDir: File,
        customDeliveryStyle: String = "",
        onLog: ((String) -> Unit)? = null
    ): GeneratedVoiceOver {
        val validLines = lines.filter { it.text.isNotBlank() }
        if (validLines.isEmpty()) error("Teks dialog kosong.")
        val targetRate = 24_000
        val pauseBytes = ByteArray((targetRate * 0.35f).toInt() * 2)
        val merged = java.io.ByteArrayOutputStream()
        val voiceLabels = mutableListOf<String>()

        validLines.forEachIndexed { idx, line ->
            val voice = StudioCatalog.voicePersonas.firstOrNull { it.id == line.voiceId } ?: fallbackVoice
            voiceLabels.add("${line.speaker}:${voice.name}")
            onLog?.invoke("Merekam baris ${idx + 1}/${validLines.size} — ${line.speaker} (${voice.name})...")
            val (pcm, sr) = synthesizePcm16Mono(
                text = line.text,
                voice = voice,
                language = language,
                deliveryStyle = deliveryStyle,
                customDeliveryStyle = customDeliveryStyle,
                onLog = onLog
            )
            val aligned = if (sr != targetRate) resamplePcm16Mono(pcm, sr, targetRate) else pcm
            merged.write(aligned)
            if (idx < validLines.lastIndex) merged.write(pauseBytes)
        }

        val combinedPcm = merged.toByteArray()
        val wavBytes = wrapPcm16MonoAsWav(combinedPcm, targetRate)
        val durationSec = combinedPcm.size.toFloat() / (targetRate * 2f)

        val file = withContext(Dispatchers.IO) {
            if (!outputDir.exists()) outputDir.mkdirs()
            outputDir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(20)?.forEach {
                runCatching { it.delete() }
            }
            val target = File(outputDir, "vo_dlg_${System.currentTimeMillis()}.wav")
            target.writeBytes(wavBytes)
            target
        }

        return GeneratedVoiceOver(
            filePath = file.absolutePath,
            voiceName = voiceLabels.distinct().joinToString(" + ").take(60),
            genderLabel = if (validLines.size > 1) "${validLines.size} Giliran Dialog" else fallbackVoice.gender.label,
            languageLabel = language.label,
            durationSec = durationSec
        )
    }

    private fun isWavHeader(bytes: ByteArray): Boolean =
        bytes.size >= 12 &&
            bytes[0] == 'R'.code.toByte() &&
            bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() &&
            bytes[3] == 'F'.code.toByte()

    private fun parseWavSampleRate(bytes: ByteArray): Int? {
        if (!isWavHeader(bytes) || bytes.size < 28) return null
        return ByteBuffer.wrap(bytes, 24, 4).order(ByteOrder.LITTLE_ENDIAN).int.takeIf { it in 8000..96000 }
    }

    private fun extractPcmFromWav(bytes: ByteArray): ByteArray {
        if (!isWavHeader(bytes) || bytes.size <= 44) return bytes
        var pos = 12
        while (pos + 8 <= bytes.size) {
            val id = String(bytes, pos, 4, Charsets.US_ASCII)
            val size = ByteBuffer.wrap(bytes, pos + 4, 4).order(ByteOrder.LITTLE_ENDIAN).int.coerceAtLeast(0)
            if (id == "data" && pos + 8 + size <= bytes.size) {
                return bytes.copyOfRange(pos + 8, pos + 8 + size)
            }
            pos += 8 + size + (size % 2)
        }
        return bytes.copyOfRange(44, bytes.size)
    }

    private fun resamplePcm16Mono(pcm: ByteArray, fromRate: Int, toRate: Int): ByteArray {
        val inSamples = pcm.size / 2
        if (inSamples <= 1 || fromRate == toRate) return pcm
        val outSamples = ((inSamples.toLong() * toRate) / fromRate).toInt().coerceAtLeast(1)
        val inBuf = ByteBuffer.wrap(pcm).order(ByteOrder.LITTLE_ENDIAN)
        val outBuf = ByteBuffer.allocate(outSamples * 2).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until outSamples) {
            val srcPos = (i.toDouble() * fromRate) / toRate
            val i0 = srcPos.toInt().coerceIn(0, inSamples - 1)
            val i1 = (i0 + 1).coerceAtMost(inSamples - 1)
            val frac = srcPos - i0
            val s0 = inBuf.getShort(i0 * 2).toInt()
            val s1 = inBuf.getShort(i1 * 2).toInt()
            val valOut = (s0 + (s1 - s0) * frac).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            outBuf.putShort(valOut.toShort())
        }
        return outBuf.array()
    }

    private fun wrapPcm16MonoAsWav(pcm: ByteArray, sampleRate: Int): ByteArray {
        val channels = 1
        val bitsPerSample = 16
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = channels * bitsPerSample / 8
        val headerSize = 44
        val buf = ByteBuffer.allocate(headerSize + pcm.size).order(ByteOrder.LITTLE_ENDIAN)
        buf.put("RIFF".toByteArray(Charsets.US_ASCII))
        buf.putInt(36 + pcm.size)
        buf.put("WAVE".toByteArray(Charsets.US_ASCII))
        buf.put("fmt ".toByteArray(Charsets.US_ASCII))
        buf.putInt(16) // PCM subchunk size
        buf.putShort(1) // AudioFormat PCM
        buf.putShort(channels.toShort())
        buf.putInt(sampleRate)
        buf.putInt(byteRate)
        buf.putShort(blockAlign.toShort())
        buf.putShort(bitsPerSample.toShort())
        buf.put("data".toByteArray(Charsets.US_ASCII))
        buf.putInt(pcm.size)
        buf.put(pcm)
        return buf.array()
    }
}
