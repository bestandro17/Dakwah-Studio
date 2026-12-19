package com.example.ui

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BrandKit
import com.example.data.ContentTone
import com.example.data.CopywritingFramework
import com.example.data.DakwahAiService
import com.example.data.DakwahDraft
import com.example.data.DraftType
import com.example.data.GeneratedIdea
import com.example.data.GeneratedScript
import com.example.data.GeneratedStoryboard
import com.example.data.GeneratedVisualPrompt
import com.example.data.GeneratedVoiceOver
import com.example.data.ModestyMode
import com.example.data.StudioCatalog
import com.example.data.StudioMode
import com.example.data.StudioRepository
import com.example.data.StudioV2Catalog
import com.example.data.VideoFormat
import com.example.data.VideoGenre
import com.example.data.VideoScene
import com.example.data.VoiceLanguage
import com.example.data.VoicePersona
import java.io.File
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class StudioTab(val label: String) {
    IDEA("Ide"),
    COPYWRITER("Narasi"),
    VISUAL("Visual"),
    VOICE("Suara"),
    LIBRARY("Pustaka")
}

sealed interface GenUiState<out T> {
    data object Idle : GenUiState<Nothing>
    data object Loading : GenUiState<Nothing>
    data class Success<T>(val data: T) : GenUiState<T>
    data class Error(val message: String) : GenUiState<Nothing>
}

sealed interface LibraryUiState {
    data object Loading : LibraryUiState
    data class Success(val drafts: List<DakwahDraft>) : LibraryUiState
    data class Error(val message: String) : LibraryUiState
}

class StudioViewModel(
    private val repository: StudioRepository,
    private val aiService: DakwahAiService,
    val currentUserId: String
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(StudioTab.IDEA)
    val selectedTab: StateFlow<StudioTab> = _selectedTab.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = _events.asSharedFlow()

    // Live Brand Kit from Firestore
    val brandKit: StateFlow<BrandKit> = repository.observeBrandKit(currentUserId)
        .map { it ?: BrandKit(userId = currentUserId) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing brand kit", firestoreError ?: error)
            emit(BrandKit(userId = currentUserId))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = BrandKit(userId = currentUserId)
        )

    // Live saved drafts from Firestore
    val libraryState: StateFlow<LibraryUiState> = repository.observeDrafts(currentUserId)
        .map<List<DakwahDraft>, LibraryUiState> { LibraryUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing drafts", rootError)
            emit(LibraryUiState.Error(rootError.localizedMessage ?: "Gagal memuat pustaka draf."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = LibraryUiState.Loading
        )

    // Idea Generator state
    private val _ideaTopic = MutableStateFlow("")
    val ideaTopic: StateFlow<String> = _ideaTopic.asStateFlow()

    private val _ideaInputError = MutableStateFlow<String?>(null)
    val ideaInputError: StateFlow<String?> = _ideaInputError.asStateFlow()

    private val _ideaAngle = MutableStateFlow(StudioCatalog.ideaAngles.first())
    val ideaAngle: StateFlow<String> = _ideaAngle.asStateFlow()

    private val _ideaState = MutableStateFlow<GenUiState<List<GeneratedIdea>>>(GenUiState.Idle)
    val ideaState: StateFlow<GenUiState<List<GeneratedIdea>>> = _ideaState.asStateFlow()

    // Copywriter state
    private val _scriptTopic = MutableStateFlow("")
    val scriptTopic: StateFlow<String> = _scriptTopic.asStateFlow()

    private val _scriptInputError = MutableStateFlow<String?>(null)
    val scriptInputError: StateFlow<String?> = _scriptInputError.asStateFlow()

    private val _selectedFramework = MutableStateFlow(StudioCatalog.frameworks.first())
    val selectedFramework: StateFlow<CopywritingFramework> = _selectedFramework.asStateFlow()

    private val _slideCount = MutableStateFlow(7)
    val slideCount: StateFlow<Int> = _slideCount.asStateFlow()

    private val _selectedTone = MutableStateFlow(ContentTone.HANGAT)
    val selectedTone: StateFlow<ContentTone> = _selectedTone.asStateFlow()

    private val _scriptState = MutableStateFlow<GenUiState<GeneratedScript>>(GenUiState.Idle)
    val scriptState: StateFlow<GenUiState<GeneratedScript>> = _scriptState.asStateFlow()

    // Visual Studio state
    private val _visualConcept = MutableStateFlow("")
    val visualConcept: StateFlow<String> = _visualConcept.asStateFlow()

    private val _visualStyle = MutableStateFlow(StudioCatalog.visualStyles.first())
    val visualStyle: StateFlow<String> = _visualStyle.asStateFlow()

    private val _visualRatio = MutableStateFlow(StudioCatalog.aspectRatios.first().first)
    val visualRatio: StateFlow<String> = _visualRatio.asStateFlow()

    private val _visualLighting = MutableStateFlow(StudioCatalog.lightingMoods.first())
    val visualLighting: StateFlow<String> = _visualLighting.asStateFlow()

    private val _visualState = MutableStateFlow<GenUiState<GeneratedVisualPrompt>>(GenUiState.Idle)
    val visualState: StateFlow<GenUiState<GeneratedVisualPrompt>> = _visualState.asStateFlow()

    // Voice Over state
    private val _voiceText = MutableStateFlow("")
    val voiceText: StateFlow<String> = _voiceText.asStateFlow()

    private val _voiceInputError = MutableStateFlow<String?>(null)
    val voiceInputError: StateFlow<String?> = _voiceInputError.asStateFlow()

    private val _selectedVoice = MutableStateFlow(StudioCatalog.voicePersonas.first())
    val selectedVoice: StateFlow<VoicePersona> = _selectedVoice.asStateFlow()

    private val _selectedLanguage = MutableStateFlow(StudioCatalog.voiceLanguages.first())
    val selectedLanguage: StateFlow<VoiceLanguage> = _selectedLanguage.asStateFlow()

    private val _selectedVoiceStyle = MutableStateFlow(StudioCatalog.voiceStyles.first())
    val selectedVoiceStyle: StateFlow<String> = _selectedVoiceStyle.asStateFlow()

    private val _voiceState = MutableStateFlow<GenUiState<GeneratedVoiceOver>>(GenUiState.Idle)
    val voiceState: StateFlow<GenUiState<GeneratedVoiceOver>> = _voiceState.asStateFlow()

    // --- v2.0.0 Studio Mode, Modesty Toggle, AI Suggest & Video Studio state ---
    private val _studioMode = MutableStateFlow(StudioMode.MODE_A_FREE)
    val studioMode: StateFlow<StudioMode> = _studioMode.asStateFlow()

    private val _modestyMode = MutableStateFlow(ModestyMode.STRICT_FACELESS)
    val modestyMode: StateFlow<ModestyMode> = _modestyMode.asStateFlow()

    private val _visualSubTab = MutableStateFlow(0) // 0 = Prompt Tunggal, 1 = Video & Storyboard
    val visualSubTab: StateFlow<Int> = _visualSubTab.asStateFlow()

    private val _suggestingField = MutableStateFlow<String?>(null)
    val suggestingField: StateFlow<String?> = _suggestingField.asStateFlow()

    private val _videoTitle = MutableStateFlow("")
    val videoTitle: StateFlow<String> = _videoTitle.asStateFlow()

    private val _videoInputError = MutableStateFlow<String?>(null)
    val videoInputError: StateFlow<String?> = _videoInputError.asStateFlow()

    private val _selectedGenre = MutableStateFlow(StudioV2Catalog.videoGenres.first())
    val selectedGenre: StateFlow<VideoGenre> = _selectedGenre.asStateFlow()

    private val _selectedFormat = MutableStateFlow(VideoFormat.DIALOGUE)
    val selectedFormat: StateFlow<VideoFormat> = _selectedFormat.asStateFlow()

    private val _videoSceneCount = MutableStateFlow(5)
    val videoSceneCount: StateFlow<Int> = _videoSceneCount.asStateFlow()

    private val _videoRatio = MutableStateFlow("9:16")
    val videoRatio: StateFlow<String> = _videoRatio.asStateFlow()

    private val _storyboardState = MutableStateFlow<GenUiState<GeneratedStoryboard>>(GenUiState.Idle)
    val storyboardState: StateFlow<GenUiState<GeneratedStoryboard>> = _storyboardState.asStateFlow()

    private val _sceneImages = MutableStateFlow<Map<Int, GenUiState<Bitmap>>>(emptyMap())
    val sceneImages: StateFlow<Map<Int, GenUiState<Bitmap>>> = _sceneImages.asStateFlow()

    private val _sceneAudios = MutableStateFlow<Map<Int, GenUiState<GeneratedVoiceOver>>>(emptyMap())
    val sceneAudios: StateFlow<Map<Int, GenUiState<GeneratedVoiceOver>>> = _sceneAudios.asStateFlow()

    // Navigation & form setters
    fun selectTab(tab: StudioTab) {
        _selectedTab.value = tab
    }

    fun selectStudioMode(mode: StudioMode) {
        _studioMode.value = mode
    }

    fun selectModestyMode(mode: ModestyMode) {
        _modestyMode.value = mode
    }

    fun selectVisualSubTab(index: Int) {
        _visualSubTab.value = index
    }

    fun updateVideoTitle(value: String) {
        _videoTitle.value = value
        if (value.isNotBlank()) _videoInputError.value = null
    }

    fun selectGenre(genre: VideoGenre) {
        _selectedGenre.value = genre
    }

    fun selectVideoFormat(format: VideoFormat) {
        _selectedFormat.value = format
    }

    fun selectVideoSceneCount(count: Int) {
        _videoSceneCount.value = count
    }

    fun selectVideoRatio(ratio: String) {
        _videoRatio.value = ratio
    }

    fun updateIdeaTopic(value: String) {
        _ideaTopic.value = value
        if (value.isNotBlank()) _ideaInputError.value = null
    }

    fun selectIdeaAngle(angle: String) {
        _ideaAngle.value = angle
    }

    fun updateScriptTopic(value: String) {
        _scriptTopic.value = value
        if (value.isNotBlank()) _scriptInputError.value = null
    }

    fun selectFramework(framework: CopywritingFramework) {
        _selectedFramework.value = framework
    }

    fun selectSlideCount(count: Int) {
        _slideCount.value = count
    }

    fun selectTone(tone: ContentTone) {
        _selectedTone.value = tone
    }

    fun updateVisualConcept(value: String) {
        _visualConcept.value = value
    }

    fun selectVisualStyle(style: String) {
        _visualStyle.value = style
    }

    fun selectVisualRatio(ratio: String) {
        _visualRatio.value = ratio
    }

    fun selectVisualLighting(mood: String) {
        _visualLighting.value = mood
    }

    fun updateVoiceText(value: String) {
        _voiceText.value = value
        if (value.isNotBlank()) _voiceInputError.value = null
    }

    fun selectVoicePersona(persona: VoicePersona) {
        _selectedVoice.value = persona
    }

    fun selectVoiceLanguage(language: VoiceLanguage) {
        _selectedLanguage.value = language
    }

    fun selectVoiceStyle(style: String) {
        _selectedVoiceStyle.value = style
    }

    // Cross-tab workflow handoffs
    fun sendIdeaToCopywriter(idea: GeneratedIdea) {
        _scriptTopic.value = "${idea.title}\nHook: ${idea.hook}"
        val matched = StudioCatalog.frameworks.firstOrNull {
            idea.suggestedFramework.contains(it.name, ignoreCase = true) ||
                idea.suggestedFramework.contains(it.id, ignoreCase = true)
        }
        if (matched != null) _selectedFramework.value = matched
        _selectedTab.value = StudioTab.COPYWRITER
    }

    fun sendCueToVisualStudio(visualCue: String) {
        _visualConcept.value = visualCue
        _visualSubTab.value = 0
        _selectedTab.value = StudioTab.VISUAL
    }

    fun sendTopicToVideoStudio(topicText: String) {
        _videoTitle.value = topicText
        _videoInputError.value = null
        _visualSubTab.value = 1
        _selectedTab.value = StudioTab.VISUAL
    }

    fun sendScriptToVoiceOver(script: GeneratedScript) {
        val narration = buildString {
            appendLine(script.headline)
            appendLine()
            script.slides.forEach { slide ->
                appendLine(slide.title)
                appendLine(slide.body)
                appendLine()
            }
            append(script.cta)
        }.trim()
        _voiceText.value = narration
        _voiceInputError.value = null
        _selectedTab.value = StudioTab.VOICE
    }

    // AI generation actions
    fun generateIdeas() {
        val topic = _ideaTopic.value.trim()
        if (topic.isEmpty()) {
            _ideaInputError.value = "Tulis topik atau pilih pintasan momentum Hijriyah dulu."
            _events.tryEmit("Tulis topik atau audiens terlebih dahulu.")
            return
        }
        _ideaInputError.value = null
        viewModelScope.launch {
            _ideaState.value = GenUiState.Loading
            try {
                val activeBrand = brandKit.value
                val activeTone = ContentTone.fromRaw(activeBrand.defaultTone)
                val ideas = aiService.generateIdeas(
                    topic = topic,
                    angle = _ideaAngle.value,
                    tone = activeTone,
                    brandName = activeBrand.studioName
                )
                if (ideas.isEmpty()) {
                    _ideaState.value = GenUiState.Error("Belum ada ide yang dihasilkan. Coba topik lebih spesifik.")
                } else {
                    _ideaState.value = GenUiState.Success(ideas)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Idea generation timed out", e)
                _ideaState.value = GenUiState.Error("Waktu pembuatan ide habis. Silakan coba lagi.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Idea generation failed", e)
                _ideaState.value = GenUiState.Error(e.localizedMessage ?: "Gagal membuat ide konten.")
            }
        }
    }

    fun generateScript() {
        val topic = _scriptTopic.value.trim()
        if (topic.isEmpty()) {
            _scriptInputError.value = "Isi topik atau tekan 'Jadikan Naskah' dari tab Ide."
            _events.tryEmit("Isi topik atau tempel ide konten terlebih dahulu.")
            return
        }
        _scriptInputError.value = null
        viewModelScope.launch {
            _scriptState.value = GenUiState.Loading
            try {
                val script = aiService.generateCarouselScript(
                    topic = topic,
                    framework = _selectedFramework.value,
                    slideCount = _slideCount.value,
                    tone = _selectedTone.value,
                    brandKit = brandKit.value
                )
                _scriptState.value = GenUiState.Success(script)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Script generation timed out", e)
                _scriptState.value = GenUiState.Error("Waktu pembuatan naskah habis. Silakan coba lagi.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Script generation failed", e)
                _scriptState.value = GenUiState.Error(e.localizedMessage ?: "Gagal membuat naskah carousel.")
            }
        }
    }

    fun generateVisualPrompt() {
        val rawConcept = _visualConcept.value.trim()
        val effectiveConcept = if (rawConcept.isEmpty()) {
            "Komposisi ${_visualStyle.value} yang tenang dan estetik dengan nuansa ${_visualLighting.value}"
        } else {
            rawConcept
        }
        if (rawConcept.isEmpty()) {
            _visualConcept.value = effectiveConcept
        }
        viewModelScope.launch {
            _visualState.value = GenUiState.Loading
            try {
                val result = aiService.generateVisualPrompt(
                    sceneConcept = effectiveConcept,
                    stylePreset = _visualStyle.value,
                    aspectRatio = _visualRatio.value,
                    lightingMood = _visualLighting.value,
                    modestyMode = _modestyMode.value
                )
                _visualState.value = GenUiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Visual prompt generation timed out", e)
                _visualState.value = GenUiState.Error("Waktu pembuatan prompt habis. Silakan coba lagi.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Visual prompt generation failed", e)
                _visualState.value = GenUiState.Error(e.localizedMessage ?: "Gagal membuat prompt visual.")
            }
        }
    }

    fun generateVoiceOver(outputDir: File) {
        val text = _voiceText.value.trim()
        if (text.isEmpty()) {
            _voiceInputError.value = "Tulis naskah atau pilih contoh teks terlebih dahulu."
            _events.tryEmit("Tulis naskah voice over terlebih dahulu.")
            return
        }
        _voiceInputError.value = null
        viewModelScope.launch {
            _voiceState.value = GenUiState.Loading
            try {
                val result = aiService.generateVoiceOver(
                    text = text,
                    voice = _selectedVoice.value,
                    language = _selectedLanguage.value,
                    deliveryStyle = _selectedVoiceStyle.value,
                    outputDir = outputDir
                )
                _voiceState.value = GenUiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Voice over generation timed out", e)
                _voiceState.value = GenUiState.Error("Waktu pembuatan audio habis. Coba teks lebih singkat.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Voice over generation failed", e)
                _voiceState.value = GenUiState.Error(e.localizedMessage ?: "Gagal membuat audio voice over.")
            }
        }
    }

    // --- v2.0.0 AI Suggestion & Video Studio Actions ---
    fun suggestForField(fieldKey: String) {
        if (_suggestingField.value != null) return
        val instruction = when (fieldKey) {
            "idea" -> "Sarankan 1 topik konten dakwah Islam yang segar, relevan untuk audiens Indonesia hari ini, dengan sudut pandang ${_ideaAngle.value}."
            "script" -> "Sarankan 1 judul carousel dakwah yang kuat & menyentuh hati dalam Bahasa Indonesia untuk gaya bahasa ${_selectedTone.value.label}."
            "visual" -> "Sarankan 1 deskripsi adegan visual pendek dalam Bahasa Indonesia sesuai gaya ${_visualStyle.value}, pencahayaan ${_visualLighting.value}, dan aturan: ${_modestyMode.value.description}"
            "voice" -> "Tuliskan 1 naskah voice over dakwah/hikmah singkat (2 kalimat) dalam bahasa ${_selectedLanguage.value.label} dengan gaya ${_selectedVoiceStyle.value}."
            "video" -> "Sarankan 1 judul video pendek yang menarik dan memicu rasa penasaran untuk genre ${_selectedGenre.value.name} (${_selectedGenre.value.description}) dengan format ${_selectedFormat.value.label}."
            else -> return
        }
        viewModelScope.launch {
            _suggestingField.value = fieldKey
            try {
                val suggestion = aiService.suggestFieldText(instruction)
                when (fieldKey) {
                    "idea" -> updateIdeaTopic(suggestion)
                    "script" -> updateScriptTopic(suggestion)
                    "visual" -> updateVisualConcept(suggestion)
                    "voice" -> updateVoiceText(suggestion)
                    "video" -> updateVideoTitle(suggestion)
                }
                _events.tryEmit("Saran AI berhasil diisi!")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI suggestion failed for $fieldKey", e)
                _events.tryEmit(e.localizedMessage ?: "Gagal memuat saran AI.")
            } finally {
                _suggestingField.value = null
            }
        }
    }

    fun generateVideoStoryboard() {
        val title = _videoTitle.value.trim()
        if (title.isEmpty()) {
            _videoInputError.value = "Isi judul/premis atau tekan 'Saran AI' di atas."
            _events.tryEmit("Isi judul video terlebih dahulu.")
            return
        }
        _videoInputError.value = null
        viewModelScope.launch {
            _storyboardState.value = GenUiState.Loading
            _sceneImages.value = emptyMap()
            _sceneAudios.value = emptyMap()
            try {
                val sb = aiService.generateVideoStoryboard(
                    titleOrBrief = title,
                    genre = _selectedGenre.value,
                    format = _selectedFormat.value,
                    sceneCount = _videoSceneCount.value,
                    aspectRatio = _videoRatio.value,
                    modestyMode = _modestyMode.value,
                    brandKit = brandKit.value
                )
                _storyboardState.value = GenUiState.Success(sb)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Storyboard timed out", e)
                _storyboardState.value = GenUiState.Error("Waktu pembuatan storyboard habis. Silakan coba lagi.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Storyboard failed", e)
                _storyboardState.value = GenUiState.Error(e.localizedMessage ?: "Gagal membuat storyboard video.")
            }
        }
    }

    fun generateSceneImage(scene: VideoScene) {
        viewModelScope.launch {
            _sceneImages.value = _sceneImages.value + (scene.sceneNumber to GenUiState.Loading)
            try {
                val bmp = aiService.generateSceneImage(scene.imagePromptEn, scene.negativePrompt)
                _sceneImages.value = _sceneImages.value + (scene.sceneNumber to GenUiState.Success(bmp))
            } catch (e: TimeoutCancellationException) {
                _sceneImages.value = _sceneImages.value + (scene.sceneNumber to GenUiState.Error("Timeout 60 detik saat membuat gambar."))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Scene image failed", e)
                _sceneImages.value = _sceneImages.value + (scene.sceneNumber to GenUiState.Error(
                    e.localizedMessage ?: "Gagal membuat gambar AI. Pastikan paket Firebase Blaze aktif."
                ))
            }
        }
    }

    fun generateSceneAudio(scene: VideoScene, outputDir: File) {
        val voice = StudioCatalog.voicePersonas.firstOrNull { it.id == scene.suggestedVoiceId }
            ?: _selectedVoice.value
        viewModelScope.launch {
            _sceneAudios.value = _sceneAudios.value + (scene.sceneNumber to GenUiState.Loading)
            try {
                val result = aiService.generateVoiceOver(
                    text = scene.dialogue,
                    voice = voice,
                    language = _selectedLanguage.value,
                    deliveryStyle = _selectedVoiceStyle.value,
                    outputDir = outputDir
                )
                _sceneAudios.value = _sceneAudios.value + (scene.sceneNumber to GenUiState.Success(result))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Scene audio failed", e)
                _sceneAudios.value = _sceneAudios.value + (scene.sceneNumber to GenUiState.Error(
                    e.localizedMessage ?: "Gagal membuat audio scene."
                ))
            }
        }
    }

    fun saveStoryboardDraft(sb: GeneratedStoryboard) {
        viewModelScope.launch {
            val result = repository.saveDraft(
                draftType = DraftType.VISUAL_PROMPT,
                title = sb.title,
                category = sb.genre,
                framework = sb.formatLabel,
                content = sb.formatForCopy(),
                promptSummary = sb.synopsis
            )
            result.onSuccess {
                _events.tryEmit("Storyboard tersimpan ke Pustaka.")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Gagal menyimpan storyboard.")
            }
        }
    }

    // Firestore persistence actions
    fun saveIdeaDraft(idea: GeneratedIdea) {
        viewModelScope.launch {
            val content = buildString {
                appendLine("Judul: ${idea.title}")
                appendLine("Sudut Pandang: ${idea.angle}")
                appendLine("Hook Slide 1: ${idea.hook}")
                appendLine("Rekomendasi Framework: ${idea.suggestedFramework}")
                if (idea.impactNote.isNotBlank()) {
                    appendLine("Alasan Potensial: ${idea.impactNote}")
                }
            }.trim()
            val result = repository.saveDraft(
                draftType = DraftType.IDEA,
                title = idea.title,
                category = idea.angle,
                framework = idea.suggestedFramework,
                content = content,
                promptSummary = _ideaTopic.value.trim()
            )
            result.onSuccess {
                _events.tryEmit("Ide tersimpan ke Pustaka.")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Gagal menyimpan ide.")
            }
        }
    }

    fun saveScriptDraft(script: GeneratedScript) {
        viewModelScope.launch {
            val result = repository.saveDraft(
                draftType = DraftType.SCRIPT,
                title = script.headline,
                category = _selectedTone.value.label,
                framework = script.framework,
                content = script.formatForCopy(brandKit.value.accountHandle),
                promptSummary = _scriptTopic.value.trim()
            )
            result.onSuccess {
                _events.tryEmit("Naskah carousel tersimpan ke Pustaka.")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Gagal menyimpan naskah.")
            }
        }
    }

    fun saveVisualDraft(prompt: GeneratedVisualPrompt) {
        viewModelScope.launch {
            val result = repository.saveDraft(
                draftType = DraftType.VISUAL_PROMPT,
                title = prompt.title,
                category = _visualStyle.value,
                framework = prompt.aspectRatio,
                content = prompt.formatForCopy(),
                promptSummary = _visualConcept.value.trim()
            )
            result.onSuccess {
                _events.tryEmit("Prompt visual tersimpan ke Pustaka.")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Gagal menyimpan prompt.")
            }
        }
    }

    fun saveBrandKit(
        studioName: String,
        accountHandle: String,
        tagline: String,
        defaultTone: ContentTone,
        defaultCta: String
    ) {
        viewModelScope.launch {
            val result = repository.saveBrandKit(
                studioName = studioName,
                accountHandle = accountHandle,
                tagline = tagline,
                defaultTone = defaultTone,
                defaultCta = defaultCta
            )
            result.onSuccess {
                _selectedTone.value = defaultTone
                _events.tryEmit("Brand Kit berhasil diperbarui.")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Gagal menyimpan Brand Kit.")
            }
        }
    }

    fun toggleDraftFavorite(draft: DakwahDraft) {
        if (draft.id.isBlank()) return
        viewModelScope.launch {
            repository.toggleFavorite(draft.id, !draft.favorite)
                .onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "Gagal memperbarui favorit.")
                }
        }
    }

    fun deleteDraft(draft: DakwahDraft) {
        if (draft.id.isBlank()) return
        viewModelScope.launch {
            repository.deleteDraft(draft.id)
                .onSuccess { _events.tryEmit("Draf dihapus.") }
                .onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "Gagal menghapus draf.")
                }
        }
    }

    private companion object {
        const val TAG = "StudioViewModel"
    }
}
