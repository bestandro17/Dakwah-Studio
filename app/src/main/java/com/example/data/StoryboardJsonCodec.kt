package com.example.data

import org.json.JSONArray
import org.json.JSONObject

object StoryboardJsonCodec {

    fun toProjectPayload(sb: GeneratedStoryboard, exportedAt: String): String {
        val root = JSONObject()
        root.put("kind", "dakwah_studio_full_project")
        root.put("version", APP_VERSION)
        root.put("exportedAt", exportedAt)
        root.put("storyboard", toJson(sb))
        return root.toString(2)
    }

    fun toJson(sb: GeneratedStoryboard): JSONObject = JSONObject().apply {
        put("title", sb.title)
        put("genre", sb.genre)
        put("formatLabel", sb.formatLabel)
        put("aspectRatio", sb.aspectRatio)
        put("visualStyle", sb.visualStyle)
        put("durationLabel", sb.durationLabel)
        put("synopsis", sb.synopsis)
        put("cta", sb.cta)
        put("characterDnaSummary", sb.characterDnaSummary)
        if (sb.episodeNumber != null) put("episodeNumber", sb.episodeNumber)
        sb.seoPack?.let { seo ->
            put("seoPack", JSONObject().apply {
                put("viralTitles", JSONArray(seo.viralTitles))
                put("seoDescription", seo.seoDescription)
                put("hashtags", JSONArray(seo.hashtags))
                put("thumbnailPromptEn", seo.thumbnailPromptEn)
                put("heroImagePromptEn", seo.heroImagePromptEn)
                put("voiceDirectionPrompt", seo.voiceDirectionPrompt)
            })
        }
        put("scenes", JSONArray().apply {
            sb.scenes.forEach { s ->
                put(JSONObject().apply {
                    put("sceneNumber", s.sceneNumber)
                    put("durationSec", s.durationSec)
                    put("speaker", s.speaker)
                    put("dialogue", s.dialogue)
                    put("suggestedVoiceId", s.suggestedVoiceId)
                    put("imagePromptEn", s.imagePromptEn)
                    put("imagePromptId", s.imagePromptId)
                    put("videoPromptEn", s.videoPromptEn)
                    put("negativePrompt", s.negativePrompt)
                    put("location", s.location)
                    put("wardrobeNote", s.wardrobeNote)
                    put("overlayTextContent", s.overlayTextContent)
                    put("options", JSONObject().apply {
                        put("voiceOver", s.options.voiceOver)
                        put("overlayText", s.options.overlayText)
                        put("kineticTypography", s.options.kineticTypography)
                        put("wardrobeLock", s.options.wardrobeLock)
                        put("ambienceSfx", s.options.ambienceSfx)
                        put("subtitleSafeZone", s.options.subtitleSafeZone)
                    })
                    put("dialogueLines", JSONArray().apply {
                        s.dialogueLines.forEach { dl ->
                            put(JSONObject().apply {
                                put("speaker", dl.speaker)
                                put("voiceId", dl.voiceId)
                                put("text", dl.text)
                            })
                        }
                    })
                    put("shots", JSONArray().apply {
                        s.shots.forEach { sh ->
                            put(JSONObject().apply {
                                put("shotNumber", sh.shotNumber)
                                put("shotType", sh.shotType)
                                put("imagePromptEn", sh.imagePromptEn)
                                put("videoPromptEn", sh.videoPromptEn)
                            })
                        }
                    })
                })
            }
        })
    }

    fun fromAnyJson(rawJson: String): Result<GeneratedStoryboard> = runCatching {
        val root = JSONObject(rawJson)
        val obj = root.optJSONObject("storyboard") ?: root
        fromJson(obj)
    }

    fun fromJson(obj: JSONObject): GeneratedStoryboard {
        val scenesArr = obj.optJSONArray("scenes") ?: JSONArray()
        val scenes = buildList {
            for (i in 0 until scenesArr.length()) {
                val s = scenesArr.optJSONObject(i) ?: continue
                val optObj = s.optJSONObject("options")
                val opts = ScenePromptOptions(
                    voiceOver = optObj?.optBoolean("voiceOver", true) ?: true,
                    overlayText = optObj?.optBoolean("overlayText", true) ?: true,
                    kineticTypography = optObj?.optBoolean("kineticTypography", true) ?: true,
                    wardrobeLock = optObj?.optBoolean("wardrobeLock", true) ?: true,
                    ambienceSfx = optObj?.optBoolean("ambienceSfx", true) ?: true,
                    subtitleSafeZone = optObj?.optBoolean("subtitleSafeZone", false) ?: false
                )
                val dlArr = s.optJSONArray("dialogueLines") ?: JSONArray()
                val dialogueLines = buildList {
                    for (j in 0 until dlArr.length()) {
                        val dl = dlArr.optJSONObject(j) ?: continue
                        add(
                            DialogueLine(
                                speaker = dl.optString("speaker", "Narator"),
                                voiceId = dl.optString("voiceId", "Charon"),
                                text = dl.optString("text", dl.optString("line", ""))
                            )
                        )
                    }
                }
                val shArr = s.optJSONArray("shots") ?: JSONArray()
                val shots = buildList {
                    for (j in 0 until shArr.length()) {
                        val sh = shArr.optJSONObject(j) ?: continue
                        add(
                            SceneShot(
                                shotNumber = sh.optInt("shotNumber", j + 1),
                                shotType = sh.optString("shotType", sh.optString("framing", "Shot ${j + 1}")),
                                imagePromptEn = sh.optString("imagePromptEn", ""),
                                videoPromptEn = sh.optString("videoPromptEn", "")
                            )
                        )
                    }
                }
                add(
                    VideoScene(
                        sceneNumber = s.optInt("sceneNumber", i + 1),
                        durationSec = s.optInt("durationSec", 10).coerceIn(1, 120),
                        speaker = s.optString("speaker", "Narator"),
                        dialogue = s.optString("dialogue", ""),
                        suggestedVoiceId = s.optString("suggestedVoiceId", "Charon"),
                        imagePromptEn = s.optString("imagePromptEn", ""),
                        imagePromptId = s.optString("imagePromptId", ""),
                        videoPromptEn = s.optString("videoPromptEn", ""),
                        negativePrompt = s.optString("negativePrompt", ""),
                        shots = shots,
                        dialogueLines = dialogueLines,
                        location = s.optString("location", ""),
                        wardrobeNote = s.optString("wardrobeNote", ""),
                        overlayTextContent = s.optString("overlayTextContent", ""),
                        options = opts
                    )
                )
            }
        }
        val seoObj = obj.optJSONObject("seoPack")
        val seoPack = seoObj?.let { so ->
            val vtArr = so.optJSONArray("viralTitles") ?: JSONArray()
            val htArr = so.optJSONArray("hashtags") ?: JSONArray()
            YoutubeSeoPack(
                viralTitles = (0 until vtArr.length()).mapNotNull { vtArr.optString(it).takeIf(String::isNotBlank) },
                seoDescription = so.optString("seoDescription", ""),
                hashtags = (0 until htArr.length()).mapNotNull { htArr.optString(it).takeIf(String::isNotBlank) },
                thumbnailPromptEn = so.optString("thumbnailPromptEn", ""),
                heroImagePromptEn = so.optString("heroImagePromptEn", ""),
                voiceDirectionPrompt = so.optString("voiceDirectionPrompt", "")
            )
        }
        val title = obj.optString("title", "Proyek Studio").ifBlank { "Proyek Studio" }
        require(scenes.isNotEmpty()) { "File proyek tidak memiliki daftar scene yang valid." }
        return GeneratedStoryboard(
            title = title,
            genre = obj.optString("genre", "Film Storytelling"),
            formatLabel = obj.optString("formatLabel", "Film Storytelling"),
            aspectRatio = obj.optString("aspectRatio", "9:16"),
            visualStyle = obj.optString("visualStyle", "Cinematic"),
            durationLabel = obj.optString("durationLabel", "${scenes.sumOf { it.durationSec }} dtk"),
            synopsis = obj.optString("synopsis", ""),
            scenes = scenes,
            cta = obj.optString("cta", ""),
            seoPack = seoPack,
            characterDnaSummary = obj.optString("characterDnaSummary", ""),
            episodeNumber = if (obj.has("episodeNumber") && !obj.isNull("episodeNumber")) obj.optInt("episodeNumber") else null
        )
    }
}
