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

    private val storyboardSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Judul video yang menarik"),
            "synopsis" to Schema.string(description = "Ringkasan 1-2 kalimat alur cerita/pesan"),
            "cta" to Schema.string(description = "Kalimat penutup Call to Action"),
            "scenes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "sceneNumber" to Schema.integer(description = "Nomor urut adegan mulai 1"),
                        "durationSec" to Schema.integer(description = "Durasi adegan dalam detik, antara 4 sampai 8"),
                        "speaker" to Schema.string(description = "Nama pembicara seperti Narator, Tokoh A, Tokoh B"),
                        "dialogue" to Schema.string(description = "Kalimat dialog atau narasi yang akan dibacakan"),
                        "suggestedVoiceId" to Schema.string(description = "Salah satu ID suara: Charon, Orus, Fenrir, Puck (pria) atau Aoede, Kore, Zephyr, Leda (wanita)"),
                        "imagePromptEn" to Schema.string(description = "Detailed English still-image prompt strictly honoring the modesty rule"),
                        "videoPromptEn" to Schema.string(description = "Detailed English motion video prompt describing camera movement, ambient motion, and mood"),
                        "negativePrompt" to Schema.string(description = "English negative prompt matching the modesty rule")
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

    private val storyboardPrimary by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, storyboardSchema, 8192) }
    private val storyboardFallback by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, storyboardSchema, 8192) }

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

    suspend fun generateVideoStoryboard(
        titleOrBrief: String,
        genre: VideoGenre,
        format: VideoFormat,
        sceneCount: Int,
        aspectRatio: String,
        modestyMode: ModestyMode,
        brandKit: BrandKit
    ): GeneratedStoryboard {
        val formatRule = if (format == VideoFormat.DIALOGUE) {
            "Gunakan format DIALOG bergantian minimal 2 karakter (misalnya Narator & Tokoh A, atau Tokoh A & Tokoh B) dengan suggestedVoiceId berbeda agar terasa hidup (pria: Charon, Orus, Fenrir, Puck; wanita: Aoede, Kore, Zephyr, Leda)."
        } else {
            "Gunakan format VIDEO CAROUSEL NARASI slide-by-slide yang padat dan emosional dengan 1 suara Narator konsisten."
        }
        val prompt = """
            Buatkan storyboard video pendek siap produksi dalam Bahasa Indonesia.
            Judul/Topik: $titleOrBrief
            Genre/Niche: ${genre.name} (${genre.description})
            Format: ${format.label} — $formatRule
            Jumlah scene tepat: $sceneCount scene
            Rasio aspek: $aspectRatio
            Brand/Watermark: ${brandKit.studioName} (${brandKit.accountHandle})
            CTA default: ${brandKit.defaultCta}
            ATURAN VISUAL WAJIB UNTUK SEMUA SCENE: ${modestyMode.promptDirective}
            Pastikan setiap scene memiliki:
            - imagePromptEn (bahasa Inggris detail untuk gambar diam per adegan)
            - videoPromptEn (bahasa Inggris detail gerakan kamera seperti slow dolly-in, pan, ambient light, particle drift)
            - negativePrompt (sesuai aturan visual wajib di atas)
        """.trimIndent()

        val rawJson = streamJsonWithFallback(storyboardPrimary, storyboardFallback, prompt)
        if (rawJson.isBlank()) error("Respons storyboard kosong. Silakan coba lagi.")

        val root = JSONObject(rawJson)
        val scenesArr = root.getJSONArray("scenes")
        val validVoices = StudioCatalog.voicePersonas.map { it.id }.toSet()
        val scenes = (0 until scenesArr.length()).map { idx ->
            val s = scenesArr.getJSONObject(idx)
            val rawVoice = s.optString("suggestedVoiceId", "Charon")
            VideoScene(
                sceneNumber = s.optInt("sceneNumber", idx + 1),
                durationSec = s.optInt("durationSec", 5).coerceIn(3, 12),
                speaker = s.optString("speaker", if (format == VideoFormat.DIALOGUE && idx % 2 == 1) "Tokoh B" else "Narator"),
                dialogue = s.optString("dialogue", ""),
                suggestedVoiceId = if (rawVoice in validVoices) rawVoice else StudioCatalog.voicePersonas[idx % 2].id,
                imagePromptEn = s.optString("imagePromptEn", ""),
                videoPromptEn = s.optString("videoPromptEn", ""),
                negativePrompt = s.optString("negativePrompt", modestyMode.defaultNegative)
            )
        }
        return GeneratedStoryboard(
            title = root.optString("title", titleOrBrief.take(80)),
            genre = genre.name,
            formatLabel = format.label,
            aspectRatio = aspectRatio,
            synopsis = root.optString("synopsis", ""),
            scenes = scenes,
            cta = root.optString("cta", brandKit.defaultCta)
        )
    }

    suspend fun generateSceneImage(
        englishPrompt: String,
        negativePrompt: String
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
        val response = withTimeout(IMAGE_TIMEOUT_MS) {
            model.generateContent(fullPrompt)
        }
        val imagePart = response.candidates.firstOrNull()
            ?.content?.parts?.filterIsInstance<ImagePart>()?.firstOrNull()
            ?: error("Model gambar tidak mengembalikan visual. Pastikan proyek Firebase sudah memakai paket Blaze / billing aktif.")
        return imagePart.image
    }

    @OptIn(PublicPreviewAPI::class)
    suspend fun generateVoiceOver(
        text: String,
        voice: VoicePersona,
        language: VoiceLanguage,
        deliveryStyle: String,
        outputDir: File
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

        val prompt = """
            Bacakan teks narasi berikut secara natural dalam bahasa ${language.label} (${language.code}) dengan gaya intonasi "$deliveryStyle".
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
            // Keep cache tidy: remove previous temp files older than latest 3
            outputDir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(3)?.forEach {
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

    private fun isWavHeader(bytes: ByteArray): Boolean =
        bytes.size >= 4 &&
            bytes[0] == 'R'.code.toByte() &&
            bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() &&
            bytes[3] == 'F'.code.toByte()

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
