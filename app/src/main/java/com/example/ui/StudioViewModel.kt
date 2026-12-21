package com.example.ui

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.APP_VERSION
import com.example.data.ActivityLogEntry
import com.example.data.BatchFilterMode
import com.example.data.BrandKit
import com.example.data.CharacterDnaProfile
import com.example.data.CloudflareImageClient
import com.example.data.ContentTone
import com.example.data.CopywritingFramework
import com.example.data.DakwahAiService
import com.example.data.DakwahDraft
import com.example.data.DialogueLine
import com.example.data.DraftType
import com.example.data.DriveProjectFile
import com.example.data.GeneratedIdea
import com.example.data.GeneratedScript
import com.example.data.GeneratedStoryboard
import com.example.data.GeneratedVisualPrompt
import com.example.data.GeneratedVoiceOver
import com.example.data.GoogleDriveBackupClient
import com.example.data.ImageEngineBackend
import com.example.data.ModestyMode
import com.example.data.ProductionProject
import com.example.data.ProjectChecklistItem
import com.example.data.ProjectStatus
import com.example.data.ScenePromptOptions
import com.example.data.SeriesBible
import com.example.data.StoryboardJsonCodec
import com.example.data.StudioCatalog
import com.example.data.StudioMode
import com.example.data.StudioRepository
import com.example.data.StudioV2Catalog
import com.example.data.defaultProjectChecklist
import com.example.data.VideoAngleIdea
import com.example.data.VideoDurationOption
import com.example.data.VideoFormat
import com.example.data.VideoGenre
import com.example.data.VideoScene
import com.example.data.VideoWorkflowMode
import com.example.data.VisualStylePreset
import com.example.data.VoiceLanguage
import com.example.data.VoicePersona
import java.io.File
import org.json.JSONArray
import org.json.JSONObject
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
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

    private val _customVoiceStyle = MutableStateFlow("")
    val customVoiceStyle: StateFlow<String> = _customVoiceStyle.asStateFlow()

    private val _voiceState = MutableStateFlow<GenUiState<GeneratedVoiceOver>>(GenUiState.Idle)
    val voiceState: StateFlow<GenUiState<GeneratedVoiceOver>> = _voiceState.asStateFlow()

    // --- v2.3.0 Studio Mode, Modesty Toggle, Multi-Shot, 3 Engines, DNA & Series Bible state ---
    private val _studioMode = MutableStateFlow(StudioMode.MODE_B_AI_IMAGE)
    val studioMode: StateFlow<StudioMode> = _studioMode.asStateFlow()

    private val _modestyMode = MutableStateFlow(ModestyMode.STRICT_FACELESS)
    val modestyMode: StateFlow<ModestyMode> = _modestyMode.asStateFlow()

    private val _imageEngine = MutableStateFlow(ImageEngineBackend.CLOUDFLARE_WORKER)
    val imageEngine: StateFlow<ImageEngineBackend> = _imageEngine.asStateFlow()

    private val _cloudflareWorkersText = MutableStateFlow("")
    val cloudflareWorkersText: StateFlow<String> = _cloudflareWorkersText.asStateFlow()
    private var cloudflarePoolIndex = 0

    private val _visualSubTab = MutableStateFlow(0) // 0 = Prompt Tunggal, 1 = Video & Storyboard
    val visualSubTab: StateFlow<Int> = _visualSubTab.asStateFlow()

    private val _suggestingField = MutableStateFlow<String?>(null)
    val suggestingField: StateFlow<String?> = _suggestingField.asStateFlow()

    private val _workflowMode = MutableStateFlow(VideoWorkflowMode.SINGLE)
    val workflowMode: StateFlow<VideoWorkflowMode> = _workflowMode.asStateFlow()

    private val _videoTitle = MutableStateFlow("")
    val videoTitle: StateFlow<String> = _videoTitle.asStateFlow()

    private val _videoInputError = MutableStateFlow<String?>(null)
    val videoInputError: StateFlow<String?> = _videoInputError.asStateFlow()

    private val _genreSearchQuery = MutableStateFlow("")
    val genreSearchQuery: StateFlow<String> = _genreSearchQuery.asStateFlow()

    private val _selectedGenre = MutableStateFlow(StudioV2Catalog.videoGenres.first { it.id == "islamic" })
    val selectedGenre: StateFlow<VideoGenre> = _selectedGenre.asStateFlow()

    private val _selectedFormat = MutableStateFlow(VideoFormat.DIALOGUE)
    val selectedFormat: StateFlow<VideoFormat> = _selectedFormat.asStateFlow()

    private val _selectedDuration = MutableStateFlow(StudioV2Catalog.durationOptions.first())
    val selectedDuration: StateFlow<VideoDurationOption> = _selectedDuration.asStateFlow()

    private val _selectedVisualStyle = MutableStateFlow(StudioV2Catalog.visualStyles16.first())
    val selectedVisualStyle: StateFlow<VisualStylePreset> = _selectedVisualStyle.asStateFlow()

    private val _videoRatio = MutableStateFlow("9:16")
    val videoRatio: StateFlow<String> = _videoRatio.asStateFlow()

    private val _angleIdeasState = MutableStateFlow<GenUiState<List<VideoAngleIdea>>>(GenUiState.Idle)
    val angleIdeasState: StateFlow<GenUiState<List<VideoAngleIdea>>> = _angleIdeasState.asStateFlow()

    private val _characterDnaList = MutableStateFlow<List<CharacterDnaProfile>>(emptyList())
    val characterDnaList: StateFlow<List<CharacterDnaProfile>> = _characterDnaList.asStateFlow()

    private val _storyboardProgress = MutableStateFlow("")
    val storyboardProgress: StateFlow<String> = _storyboardProgress.asStateFlow()

    private val _storyboardState = MutableStateFlow<GenUiState<GeneratedStoryboard>>(GenUiState.Idle)
    val storyboardState: StateFlow<GenUiState<GeneratedStoryboard>> = _storyboardState.asStateFlow()

    private val _seriesEpisodeCount = MutableStateFlow(4)
    val seriesEpisodeCount: StateFlow<Int> = _seriesEpisodeCount.asStateFlow()

    private val _seriesBibleState = MutableStateFlow<GenUiState<SeriesBible>>(GenUiState.Idle)
    val seriesBibleState: StateFlow<GenUiState<SeriesBible>> = _seriesBibleState.asStateFlow()

    private val _sceneImages = MutableStateFlow<Map<Int, GenUiState<Bitmap>>>(emptyMap())
    val sceneImages: StateFlow<Map<Int, GenUiState<Bitmap>>> = _sceneImages.asStateFlow()

    private val _sceneAudios = MutableStateFlow<Map<Int, GenUiState<GeneratedVoiceOver>>>(emptyMap())
    val sceneAudios: StateFlow<Map<Int, GenUiState<GeneratedVoiceOver>>> = _sceneAudios.asStateFlow()

    private val _batchFilter = MutableStateFlow(BatchFilterMode.PENDING)
    val batchFilter: StateFlow<BatchFilterMode> = _batchFilter.asStateFlow()

    private val _batchCooldownSec = MutableStateFlow(10)
    val batchCooldownSec: StateFlow<Int> = _batchCooldownSec.asStateFlow()

    private val _isBatchRunning = MutableStateFlow(false)
    val isBatchRunning: StateFlow<Boolean> = _isBatchRunning.asStateFlow()

    private val _batchStatusText = MutableStateFlow("")
    val batchStatusText: StateFlow<String> = _batchStatusText.asStateFlow()

    private val _diagnosticLogs = MutableStateFlow<List<String>>(emptyList())
    val diagnosticLogs: StateFlow<List<String>> = _diagnosticLogs.asStateFlow()

    private val _activityLog = MutableStateFlow<List<ActivityLogEntry>>(emptyList())
    val activityLog: StateFlow<List<ActivityLogEntry>> = _activityLog.asStateFlow()

    private val _driveSyncBusy = MutableStateFlow(false)
    val driveSyncBusy: StateFlow<Boolean> = _driveSyncBusy.asStateFlow()

    private val _driveSyncStatus = MutableStateFlow<String?>(null)
    val driveSyncStatus: StateFlow<String?> = _driveSyncStatus.asStateFlow()

    private val _cfTestStatus = MutableStateFlow<String?>(null)
    val cfTestStatus: StateFlow<String?> = _cfTestStatus.asStateFlow()

    // --- v2.5.0 Auto-Dracin Drama Engine state ---
    private val _dracinGenre = MutableStateFlow("")
    val dracinGenre: StateFlow<String> = _dracinGenre.asStateFlow()

    private val _dracinBlockCount = MutableStateFlow(4)
    val dracinBlockCount: StateFlow<Int> = _dracinBlockCount.asStateFlow()

    private val _dracinPanelsPerBlock = MutableStateFlow(4)
    val dracinPanelsPerBlock: StateFlow<Int> = _dracinPanelsPerBlock.asStateFlow()

    private val _dracinCulturalTheme = MutableStateFlow("Islami Modern Elegan")
    val dracinCulturalTheme: StateFlow<String> = _dracinCulturalTheme.asStateFlow()

    private val _dracinLocation = MutableStateFlow("")
    val dracinLocation: StateFlow<String> = _dracinLocation.asStateFlow()

    private val _dracinAudience = MutableStateFlow("")
    val dracinAudience: StateFlow<String> = _dracinAudience.asStateFlow()

    private val _dracinMood = MutableStateFlow("Dramatik, Hangat")
    val dracinMood: StateFlow<String> = _dracinMood.asStateFlow()

    // --- v2.6.0 Production UX state ---
    private val _promptLangMode = MutableStateFlow("EN") // "EN" or "ID"
    val promptLangMode: StateFlow<String> = _promptLangMode.asStateFlow()

    private val _turnaroundImages = MutableStateFlow<Map<String, GenUiState<Bitmap>>>(emptyMap())
    val turnaroundImages: StateFlow<Map<String, GenUiState<Bitmap>>> = _turnaroundImages.asStateFlow()

    // --- v2.11.0 Prompt Production defaults (10s default + per-scene overrides) ---
    private val _defaultSceneDurationSec = MutableStateFlow(10)
    val defaultSceneDurationSec: StateFlow<Int> = _defaultSceneDurationSec.asStateFlow()

    private val _defaultSceneOptions = MutableStateFlow(ScenePromptOptions())
    val defaultSceneOptions: StateFlow<ScenePromptOptions> = _defaultSceneOptions.asStateFlow()

    // --- v2.12.0 Custom Episode Duration (e.g. 50s, 100s) ---
    private val _customEpisodeDurationSec = MutableStateFlow<Int?>(null)
    val customEpisodeDurationSec: StateFlow<Int?> = _customEpisodeDurationSec.asStateFlow()

    // --- v2.12.0 Google Drive Project Files Picker ---
    private val _driveProjectFiles = MutableStateFlow<List<DriveProjectFile>>(emptyList())
    val driveProjectFiles: StateFlow<List<DriveProjectFile>> = _driveProjectFiles.asStateFlow()

    // --- v2.11.0 Production & Monitoring Dashboard ---
    private val _productionProjects = MutableStateFlow<List<ProductionProject>>(emptyList())
    val productionProjects: StateFlow<List<ProductionProject>> = _productionProjects.asStateFlow()

    private var batchJob: Job? = null

    fun logEvent(message: String) {
        val stamp = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault())
            .format(java.util.Date())
        _diagnosticLogs.value = (listOf("[$stamp] $message") + _diagnosticLogs.value).take(60)
    }

    private fun recordActivity(category: String, title: String, detail: String) {
        val stamp = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
            .format(java.util.Date())
        val entry = ActivityLogEntry(
            timestamp = stamp,
            category = category,
            title = title.take(80),
            detail = detail.take(140)
        )
        _activityLog.value = (listOf(entry) + _activityLog.value).take(100)
    }

    fun buildBackupJson(drafts: List<DakwahDraft>): String {
        val root = JSONObject()
        root.put("version", APP_VERSION)
        root.put("exportedAt", java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US).format(java.util.Date()))
        val bk = brandKit.value
        root.put("brandKit", JSONObject().apply {
            put("studioName", bk.studioName)
            put("accountHandle", bk.accountHandle)
            put("tagline", bk.tagline)
            put("defaultTone", bk.defaultTone)
            put("defaultCta", bk.defaultCta)
        })
        root.put("characterDna", JSONArray().apply {
            _characterDnaList.value.forEach { ch ->
                put(JSONObject().apply {
                    put("id", ch.id)
                    put("name", ch.name)
                    put("role", ch.role)
                    put("voiceId", ch.voiceId)
                    put("dnaDescription", ch.dnaDescription)
                })
            }
        })
        root.put("activityLog", JSONArray().apply {
            _activityLog.value.forEach { log ->
                put(JSONObject().apply {
                    put("timestamp", log.timestamp)
                    put("category", log.category)
                    put("title", log.title)
                    put("detail", log.detail)
                })
            }
        })
        root.put("productionProjects", JSONArray().apply {
            _productionProjects.value.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("title", p.title)
                    put("genre", p.genre)
                    put("genreIcon", p.genreIcon)
                    put("formatLabel", p.formatLabel)
                    put("totalEpisodes", p.totalEpisodes)
                    put("completedEpisodes", JSONArray(p.completedEpisodes))
                    put("status", p.status.name)
                    put("updatedAt", p.updatedAt)
                    put("notes", p.notes)
                    put("parentProjectId", p.parentProjectId ?: JSONObject.NULL)
                    put("isMainProject", p.isMainProject)
                    put("targetDate", p.targetDate)
                    put("checklist", JSONArray().apply {
                        p.checklist.forEach { item ->
                            put(JSONObject().apply {
                                put("id", item.id)
                                put("label", item.label)
                                put("done", item.done)
                                put("dueDate", item.dueDate)
                            })
                        }
                    })
                })
            }
        })
        root.put("drafts", JSONArray().apply {
            drafts.forEach { d ->
                put(JSONObject().apply {
                    put("id", d.id)
                    put("draftType", d.draftType)
                    put("title", d.title)
                    put("category", d.category)
                    put("framework", d.framework)
                    put("content", d.content)
                    put("promptSummary", d.promptSummary)
                    put("favorite", d.favorite)
                })
            }
        })
        return root.toString(2)
    }

    fun setDriveSyncError(message: String) {
        _driveSyncBusy.value = false
        _driveSyncStatus.value = message
        _events.tryEmit(message)
    }

    fun backupToGoogleDrive(accessToken: String, drafts: List<DakwahDraft>) {
        if (_driveSyncBusy.value) return
        viewModelScope.launch {
            _driveSyncBusy.value = true
            _driveSyncStatus.value = "Mengunggah backup ke Google Drive..."
            try {
                val json = buildBackupJson(drafts)
                val res = GoogleDriveBackupClient.uploadBackup(accessToken, json)
                res.onSuccess { msg ->
                    _driveSyncStatus.value = msg
                    recordActivity("BACKUP DRIVE", "Google Drive", "${drafts.size} draf • ${_activityLog.value.size} aktivitas dicadangkan")
                    _events.tryEmit(msg)
                }.onFailure { err ->
                    val errMsg = err.localizedMessage ?: "Gagal mengunggah ke Google Drive."
                    _driveSyncStatus.value = errMsg
                    _events.tryEmit(errMsg)
                }
            } finally {
                _driveSyncBusy.value = false
            }
        }
    }

    fun saveActiveStoryboardToDrive(accessToken: String) {
        val sb = (_storyboardState.value as? GenUiState.Success)?.data
        if (sb == null) {
            _events.tryEmit("Buat atau buka Storyboard terlebih dahulu sebelum simpan ke Drive.")
            return
        }
        if (_driveSyncBusy.value) return
        viewModelScope.launch {
            _driveSyncBusy.value = true
            _driveSyncStatus.value = "Menyimpan proyek '${sb.title}' ke folder Dakwah Studio AI..."
            try {
                val stamp = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US).format(java.util.Date())
                val payload = StoryboardJsonCodec.toProjectPayload(sb, stamp)
                GoogleDriveBackupClient.saveProjectFile(accessToken, sb.title, payload)
                    .onSuccess { msg ->
                        _driveSyncStatus.value = msg
                        recordActivity("SIMPAN PROYEK DRIVE", sb.title, "${sb.scenes.size} scene tersimpan penuh")
                        _events.tryEmit(msg)
                    }.onFailure { err ->
                        val msg = err.localizedMessage ?: "Gagal menyimpan proyek ke Drive."
                        _driveSyncStatus.value = msg
                        _events.tryEmit(msg)
                    }
            } finally {
                _driveSyncBusy.value = false
            }
        }
    }

    fun listDriveProjects(accessToken: String) {
        if (_driveSyncBusy.value) return
        viewModelScope.launch {
            _driveSyncBusy.value = true
            _driveSyncStatus.value = "Membaca daftar proyek di folder Dakwah Studio AI..."
            try {
                GoogleDriveBackupClient.listProjectFiles(accessToken)
                    .onSuccess { files ->
                        _driveProjectFiles.value = files
                        _driveSyncStatus.value = if (files.isEmpty()) {
                            "Belum ada proyek penuh di Drive. Gunakan 'Simpan Proyek Penuh' di Studio."
                        } else {
                            "Ditemukan ${files.size} proyek di Google Drive. Pilih untuk dimuat & diedit."
                        }
                    }.onFailure { err ->
                        val msg = err.localizedMessage ?: "Gagal memuat daftar proyek Drive."
                        _driveSyncStatus.value = msg
                        _events.tryEmit(msg)
                    }
            } finally {
                _driveSyncBusy.value = false
            }
        }
    }

    fun loadProjectFromDrive(accessToken: String, fileId: String) {
        if (_driveSyncBusy.value) return
        viewModelScope.launch {
            _driveSyncBusy.value = true
            _driveSyncStatus.value = "Memuat proyek lengkap dari Google Drive ke Studio..."
            try {
                val res = GoogleDriveBackupClient.downloadProjectFile(accessToken, fileId)
                res.onFailure { err ->
                    val msg = err.localizedMessage ?: "Gagal mengunduh file proyek."
                    _driveSyncStatus.value = msg
                    _events.tryEmit(msg)
                    return@onFailure
                }
                val raw = res.getOrNull() ?: return@launch
                StoryboardJsonCodec.fromAnyJson(raw)
                    .onSuccess { sb ->
                        _sceneImages.value = emptyMap()
                        _sceneAudios.value = emptyMap()
                        _storyboardState.value = GenUiState.Success(sb)
                        _videoTitle.value = sb.title
                        _selectedTab.value = StudioTab.VISUAL
                        recordActivity("MUAT PROYEK DRIVE", sb.title, "${sb.scenes.size} scene siap diedit")
                        _driveSyncStatus.value = "Proyek '${sb.title}' (${sb.scenes.size} scene) dimuat & siap diedit!"
                        _events.tryEmit("Proyek '${sb.title}' dimuat ke Studio!")
                    }.onFailure { err ->
                        val msg = "Format file proyek tidak cocok: ${err.localizedMessage}"
                        _driveSyncStatus.value = msg
                        _events.tryEmit(msg)
                    }
            } finally {
                _driveSyncBusy.value = false
            }
        }
    }

    fun restoreFromGoogleDrive(accessToken: String, existingDrafts: List<DakwahDraft>) {
        if (_driveSyncBusy.value) return
        viewModelScope.launch {
            _driveSyncBusy.value = true
            _driveSyncStatus.value = "Mengunduh backup terbaru dari Google Drive..."
            try {
                val res = GoogleDriveBackupClient.downloadLatestBackup(accessToken)
                res.onFailure { err ->
                    val errMsg = err.localizedMessage ?: "Gagal memulihkan dari Google Drive."
                    _driveSyncStatus.value = errMsg
                    _events.tryEmit(errMsg)
                    return@onFailure
                }
                val rawJson = res.getOrNull() ?: return@launch
                val root = JSONObject(rawJson)

                root.optJSONObject("brandKit")?.let { bk ->
                    val studioName = bk.optString("studioName").trim()
                    if (studioName.isNotEmpty()) {
                        repository.saveBrandKit(
                            studioName = studioName,
                            accountHandle = bk.optString("accountHandle", brandKit.value.accountHandle),
                            tagline = bk.optString("tagline", brandKit.value.tagline),
                            defaultTone = ContentTone.fromRaw(bk.optString("defaultTone", brandKit.value.defaultTone)),
                            defaultCta = bk.optString("defaultCta", brandKit.value.defaultCta)
                        )
                    }
                }

                root.optJSONArray("characterDna")?.let { arr ->
                    val restoredChars = buildList {
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            val name = o.optString("name").trim()
                            val desc = o.optString("dnaDescription").trim()
                            if (name.isNotEmpty() && desc.isNotEmpty()) {
                                add(
                                    CharacterDnaProfile(
                                        id = o.optString("id").ifBlank { "dna_${i}_${System.currentTimeMillis()}" },
                                        name = name,
                                        role = o.optString("role", "Tokoh"),
                                        voiceId = o.optString("voiceId", "Sulafat"),
                                        dnaDescription = desc
                                    )
                                )
                            }
                        }
                    }
                    if (restoredChars.isNotEmpty()) {
                        _characterDnaList.value = restoredChars
                    }
                }

                root.optJSONArray("activityLog")?.let { arr ->
                    val restoredLogs = buildList {
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            add(
                                ActivityLogEntry(
                                    timestamp = o.optString("timestamp", "--:--"),
                                    category = o.optString("category", "AKTIVITAS"),
                                    title = o.optString("title", ""),
                                    detail = o.optString("detail", "")
                                )
                            )
                        }
                    }.take(100)
                    if (restoredLogs.isNotEmpty()) {
                        _activityLog.value = restoredLogs
                    }
                }

                root.optJSONArray("productionProjects")?.let { arr ->
                    val restored = buildList {
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            val title = o.optString("title").trim()
                            if (title.isEmpty()) continue
                            val epsArr = o.optJSONArray("completedEpisodes")
                            val doneEps = buildList {
                                if (epsArr != null) {
                                    for (j in 0 until epsArr.length()) {
                                        add(epsArr.optInt(j))
                                    }
                                }
                            }.filter { it > 0 }.distinct().sorted()
                            val chkArr = o.optJSONArray("checklist")
                            val checklist = if (chkArr != null && chkArr.length() > 0) {
                                buildList {
                                    for (k in 0 until chkArr.length()) {
                                        val co = chkArr.optJSONObject(k) ?: continue
                                        add(
                                            ProjectChecklistItem(
                                                id = co.optString("id", "step_$k"),
                                                label = co.optString("label", "Tahap ${k + 1}"),
                                                done = co.optBoolean("done", false),
                                                dueDate = co.optString("dueDate", "")
                                            )
                                        )
                                    }
                                }
                            } else defaultProjectChecklist()
                            add(
                                ProductionProject(
                                    id = o.optString("id").ifBlank { "proj_${i}_${System.currentTimeMillis()}" },
                                    title = title,
                                    genre = o.optString("genre", "Umum"),
                                    genreIcon = o.optString("genreIcon", "🎬"),
                                    formatLabel = o.optString("formatLabel", "Film Storytelling"),
                                    totalEpisodes = o.optInt("totalEpisodes", 1).coerceAtLeast(1),
                                    completedEpisodes = doneEps,
                                    status = ProjectStatus.fromRaw(o.optString("status", ProjectStatus.IN_PROGRESS.name)),
                                    updatedAt = o.optString("updatedAt", ""),
                                    notes = o.optString("notes", ""),
                                    parentProjectId = o.optString("parentProjectId").takeIf { it.isNotBlank() && it != "null" },
                                    isMainProject = o.optBoolean("isMainProject", true),
                                    targetDate = o.optString("targetDate", ""),
                                    checklist = checklist
                                )
                            )
                        }
                    }
                    if (restored.isNotEmpty()) {
                        _productionProjects.value = restored
                    }
                }

                var restoredDraftCount = 0
                val existingKeys = existingDrafts.map { "${it.draftType}|${it.title.trim().lowercase()}" }.toMutableSet()
                root.optJSONArray("drafts")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val title = o.optString("title").trim()
                        val content = o.optString("content").trim().take(12000)
                        if (title.isEmpty() || content.isEmpty()) continue
                        val type = DraftType.fromRaw(o.optString("draftType", DraftType.IDEA.name))
                        val key = "${type.name}|${title.lowercase()}"
                        if (key in existingKeys) continue
                        val saveRes = repository.saveDraft(
                            draftType = type,
                            title = title,
                            category = o.optString("category", "Backup Drive"),
                            framework = o.optString("framework", ""),
                            content = content,
                            promptSummary = o.optString("promptSummary", "").take(400)
                        )
                        if (saveRes.isSuccess) {
                            existingKeys.add(key)
                            restoredDraftCount++
                        }
                    }
                }

                val summary = "Restore Google Drive selesai ($restoredDraftCount draf baru ditambahkan)."
                _driveSyncStatus.value = summary
                recordActivity("RESTORE DRIVE", "Google Drive", summary)
                _events.tryEmit(summary)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val errMsg = e.localizedMessage ?: "File backup Google Drive tidak valid."
                _driveSyncStatus.value = errMsg
                _events.tryEmit(errMsg)
            } finally {
                _driveSyncBusy.value = false
            }
        }
    }

    fun clearDiagnosticLogs() {
        _diagnosticLogs.value = emptyList()
    }

    fun testCloudflareWorkers() {
        viewModelScope.launch {
            _cfTestStatus.value = "⏳ Menguji koneksi Worker..."
            val result = CloudflareImageClient.testWorkerPool(_cloudflareWorkersText.value.lines())
            _cfTestStatus.value = result
            logEvent("CF Worker Test: $result")
        }
    }

    fun updateDialogueLineVoice(sceneNumber: Int, lineIndex: Int, newVoiceId: String) {
        val current = _storyboardState.value as? GenUiState.Success ?: return
        val updatedScenes = current.data.scenes.map { sc ->
            if (sc.sceneNumber != sceneNumber) sc
            else {
                val updatedLines = sc.dialogueLines.mapIndexed { idx, line ->
                    if (idx == lineIndex) line.copy(voiceId = newVoiceId) else line
                }
                sc.copy(
                    dialogueLines = updatedLines,
                    suggestedVoiceId = if (lineIndex == 0) newVoiceId else sc.suggestedVoiceId
                )
            }
        }
        _storyboardState.value = GenUiState.Success(current.data.copy(scenes = updatedScenes))
        logEvent("Suara Scene $sceneNumber baris ${lineIndex + 1} diubah ke $newVoiceId")
    }

    fun selectDracinGenre(value: String) { _dracinGenre.value = value }
    fun selectDracinBlockCount(value: Int) { _dracinBlockCount.value = value }
    fun selectDracinPanelsPerBlock(value: Int) { _dracinPanelsPerBlock.value = value }
    fun updateDracinCulturalTheme(value: String) { _dracinCulturalTheme.value = value }
    fun updateDracinLocation(value: String) { _dracinLocation.value = value }
    fun updateDracinAudience(value: String) { _dracinAudience.value = value }
    fun updateDracinMood(value: String) { _dracinMood.value = value }
    fun selectPromptLangMode(lang: String) { _promptLangMode.value = lang }

    fun updateStoryboardTitle(newTitle: String) {
        val current = _storyboardState.value as? GenUiState.Success ?: return
        _storyboardState.value = GenUiState.Success(current.data.copy(title = newTitle))
    }

    fun selectDefaultSceneDurationSec(seconds: Int) {
        _defaultSceneDurationSec.value = seconds.coerceIn(1, 120)
    }

    fun applyDefaultDurationToAllScenes() {
        val current = _storyboardState.value as? GenUiState.Success ?: return
        val dur = _defaultSceneDurationSec.value.coerceIn(1, 120)
        _storyboardState.value = GenUiState.Success(
            current.data.copy(scenes = current.data.scenes.map { it.copy(durationSec = dur) })
        )
        _events.tryEmit("Durasi semua scene diatur ke ${dur} detik.")
    }

    fun updateDefaultSceneOptions(transform: (ScenePromptOptions) -> ScenePromptOptions) {
        _defaultSceneOptions.value = transform(_defaultSceneOptions.value)
    }

    fun applyDefaultOptionsToAllScenes() {
        val current = _storyboardState.value as? GenUiState.Success ?: return
        val opts = _defaultSceneOptions.value
        _storyboardState.value = GenUiState.Success(
            current.data.copy(scenes = current.data.scenes.map { it.copy(options = opts) })
        )
        _events.tryEmit("Pengaturan ON/OFF diterapkan ke semua scene.")
    }

    fun updateSceneDuration(sceneNumber: Int, seconds: Int) {
        val current = _storyboardState.value as? GenUiState.Success ?: return
        val safe = seconds.coerceIn(1, 120)
        _storyboardState.value = GenUiState.Success(
            current.data.copy(
                scenes = current.data.scenes.map { if (it.sceneNumber == sceneNumber) it.copy(durationSec = safe) else it }
            )
        )
    }

    fun updateSceneOptions(sceneNumber: Int, transform: (ScenePromptOptions) -> ScenePromptOptions) {
        val current = _storyboardState.value as? GenUiState.Success ?: return
        _storyboardState.value = GenUiState.Success(
            current.data.copy(
                scenes = current.data.scenes.map {
                    if (it.sceneNumber == sceneNumber) it.copy(options = transform(it.options)) else it
                }
            )
        )
    }

    fun updateSceneOverlayText(sceneNumber: Int, overlayText: String) {
        val current = _storyboardState.value as? GenUiState.Success ?: return
        _storyboardState.value = GenUiState.Success(
            current.data.copy(
                scenes = current.data.scenes.map {
                    if (it.sceneNumber == sceneNumber) it.copy(overlayTextContent = overlayText) else it
                }
            )
        )
    }

    private fun nowStamp(): String = java.text.SimpleDateFormat("dd/MM HH:mm", java.util.Locale.getDefault())
        .format(java.util.Date())

    private fun registerOrUpdateProject(
        title: String,
        genre: String,
        genreIcon: String,
        formatLabel: String,
        totalEpisodes: Int,
        completedEpisode: Int? = null,
        notes: String = ""
    ) {
        val cleanTitle = title.trim().ifBlank { return }
        val current = _productionProjects.value.toMutableList()
        val idx = current.indexOfFirst { it.title.equals(cleanTitle, ignoreCase = true) }
        if (idx >= 0) {
            val existing = current[idx]
            val mergedDone = if (completedEpisode != null && completedEpisode > 0) {
                (existing.completedEpisodes + completedEpisode).distinct().sorted()
            } else existing.completedEpisodes
            val mergedTotal = maxOf(existing.totalEpisodes, totalEpisodes)
            val newStatus = if (mergedDone.size >= mergedTotal) ProjectStatus.COMPLETED else existing.status
            current[idx] = existing.copy(
                totalEpisodes = mergedTotal,
                completedEpisodes = mergedDone,
                status = newStatus,
                updatedAt = nowStamp(),
                notes = notes.ifBlank { existing.notes }
            )
        } else {
            val doneList = if (completedEpisode != null && completedEpisode > 0) listOf(completedEpisode) else emptyList()
            current.add(
                0,
                ProductionProject(
                    title = cleanTitle,
                    genre = genre,
                    genreIcon = genreIcon,
                    formatLabel = formatLabel,
                    totalEpisodes = totalEpisodes.coerceAtLeast(1),
                    completedEpisodes = doneList,
                    status = if (doneList.size >= totalEpisodes.coerceAtLeast(1)) ProjectStatus.COMPLETED else ProjectStatus.IN_PROGRESS,
                    updatedAt = nowStamp(),
                    notes = notes
                )
            )
        }
        _productionProjects.value = current.take(80)
    }

    fun updateProjectStatus(projectId: String, status: ProjectStatus) {
        _productionProjects.value = _productionProjects.value.map {
            if (it.id == projectId) it.copy(status = status, updatedAt = nowStamp()) else it
        }
    }

    fun markProjectEpisodeDone(projectId: String, epNumber: Int) {
        _productionProjects.value = _productionProjects.value.map { p ->
            if (p.id == projectId) {
                val updated = (p.completedEpisodes + epNumber).distinct().sorted()
                p.copy(
                    completedEpisodes = updated,
                    status = if (updated.size >= p.totalEpisodes) ProjectStatus.COMPLETED else ProjectStatus.IN_PROGRESS,
                    updatedAt = nowStamp()
                )
            } else p
        }
    }

    fun deleteProductionProject(projectId: String) {
        _productionProjects.value = _productionProjects.value.filterNot { it.id == projectId || it.parentProjectId == projectId }
    }

    fun toggleProjectChecklistItem(projectId: String, itemId: String) {
        _productionProjects.value = _productionProjects.value.map { p ->
            if (p.id == projectId) {
                val updated = p.checklist.map { if (it.id == itemId) it.copy(done = !it.done) else it }
                val allDone = updated.isNotEmpty() && updated.all { it.done }
                p.copy(
                    checklist = updated,
                    status = if (allDone) ProjectStatus.COMPLETED else p.status,
                    updatedAt = nowStamp()
                )
            } else p
        }
    }

    fun updateProjectTargetDate(projectId: String, targetDate: String) {
        _productionProjects.value = _productionProjects.value.map { p ->
            if (p.id == projectId) p.copy(targetDate = targetDate.trim(), updatedAt = nowStamp()) else p
        }
    }

    fun addManualProject(
        title: String,
        genre: String,
        totalEpisodes: Int,
        notes: String,
        targetDate: String = "",
        parentProjectId: String? = null
    ) {
        val g = StudioV2Catalog.videoGenres.firstOrNull { it.name.equals(genre, true) || it.id.equals(genre, true) }
        val cleanTitle = title.trim().ifBlank { return }
        val proj = ProductionProject(
            title = cleanTitle,
            genre = g?.name ?: genre.ifBlank { "Umum" },
            genreIcon = g?.icon ?: "🎬",
            formatLabel = _selectedFormat.value.label,
            totalEpisodes = totalEpisodes.coerceIn(1, 100),
            status = ProjectStatus.IN_PROGRESS,
            updatedAt = nowStamp(),
            notes = notes,
            parentProjectId = parentProjectId,
            isMainProject = parentProjectId == null,
            targetDate = targetDate.trim(),
            checklist = defaultProjectChecklist()
        )
        _productionProjects.value = (listOf(proj) + _productionProjects.value).take(80)
        val kind = if (parentProjectId == null) "PROYEK UTAMA" else "SUB-PROYEK"
        recordActivity(kind, cleanTitle, "$totalEpisodes episode ditambahkan ke Dashboard")
        _events.tryEmit("$kind \"$cleanTitle\" ditambahkan ke Dashboard!")
    }

    fun updateCustomEpisodeDurationSec(seconds: Int?) {
        _customEpisodeDurationSec.value = seconds?.coerceIn(10, 600)
    }

    fun prepareContinueProject(project: ProductionProject) {
        val nextEp = project.nextMissingEpisode ?: 1
        _videoTitle.value = if (project.totalEpisodes > 1) "${project.title} - Episode $nextEp" else project.title
        StudioV2Catalog.videoGenres.firstOrNull { it.name.equals(project.genre, true) }?.let { _selectedGenre.value = it }
        _workflowMode.value = if (project.totalEpisodes > 1) VideoWorkflowMode.SERIES else VideoWorkflowMode.SINGLE
        _seriesEpisodeCount.value = project.totalEpisodes.coerceIn(1, 100)
        _events.tryEmit("Siap melanjutkan ${project.title} (Ep $nextEp)!")
    }

    fun sendFullNarasiToVoiceOver(narration: String) {
        _voiceText.value = narration
        _voiceInputError.value = null
        _selectedTab.value = StudioTab.VOICE
        _events.tryEmit("Full narasi dikirim ke tab Suara!")
    }

    fun generateDracinFullAuto() {
        val idea = _videoTitle.value.trim()
        if (idea.isEmpty()) {
            _videoInputError.value = "Tulis 1 ide drama dulu atau tekan 'Saran AI'."
            return
        }
        _videoInputError.value = null
        stopBatchQueue()
        viewModelScope.launch {
            _storyboardState.value = GenUiState.Loading
            _storyboardProgress.value = "Memulai Full Auto Pipeline Auto-Dracin..."
            _sceneImages.value = emptyMap()
            _sceneAudios.value = emptyMap()
            try {
                val (concept, sb) = aiService.generateDracinFullAuto(
                    idea = idea,
                    preferredGenre = _dracinGenre.value,
                    blockCount = _dracinBlockCount.value,
                    panelsPerBlock = _dracinPanelsPerBlock.value,
                    culturalTheme = _dracinCulturalTheme.value,
                    location = _dracinLocation.value,
                    audience = _dracinAudience.value,
                    mood = _dracinMood.value,
                    visualStyle = _selectedVisualStyle.value,
                    aspectRatio = _videoRatio.value,
                    modestyMode = _modestyMode.value,
                    language = _selectedLanguage.value,
                    brandKit = brandKit.value,
                    defaultSceneDurationSec = _defaultSceneDurationSec.value,
                    defaultSceneOptions = _defaultSceneOptions.value,
                    onProgress = { msg -> _storyboardProgress.value = msg },
                    onLog = ::logEvent
                )
                if (concept.characters.isNotEmpty()) {
                    _characterDnaList.value = concept.characters
                }
                _storyboardState.value = GenUiState.Success(sb)
                _storyboardProgress.value = ""
                recordActivity("AUTO-DRACIN", concept.title, "${sb.scenes.size} panel • ${_dracinBlockCount.value} blok")
                _events.tryEmit("Auto-Dracin '${concept.title}' siap (${sb.scenes.size} panel)!")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Auto-Dracin failed", e)
                _storyboardProgress.value = ""
                logEvent("Auto-Dracin ERROR: ${e.localizedMessage ?: "gagal"}")
                _storyboardState.value = GenUiState.Error(e.localizedMessage ?: "Gagal menjalankan Auto-Dracin.")
            }
        }
    }

    fun renderTurnaroundSheet(characterId: String, prompt: String) {
        viewModelScope.launch {
            _turnaroundImages.value = _turnaroundImages.value + (characterId to GenUiState.Loading)
            try {
                logEvent("Render Turnaround Sheet ($characterId) via ${_imageEngine.value.shortLabel}...")
                val bmp = when (_imageEngine.value) {
                    ImageEngineBackend.CLOUDFLARE_WORKER -> {
                        val workers = _cloudflareWorkersText.value.lines()
                        val (b, nextIdx) = CloudflareImageClient.generateImageWithPool(
                            workerLines = workers,
                            startIndex = cloudflarePoolIndex,
                            prompt = prompt,
                            negativePrompt = _modestyMode.value.defaultNegative,
                            aspectRatio = "16:9"
                        )
                        cloudflarePoolIndex = nextIdx
                        b
                    }
                    else -> aiService.generateSceneImage(
                        englishPrompt = prompt,
                        negativePrompt = _modestyMode.value.defaultNegative,
                        onLog = ::logEvent
                    )
                }
                _turnaroundImages.value = _turnaroundImages.value + (characterId to GenUiState.Success(bmp))
                logEvent("Turnaround Sheet ($characterId) selesai.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logEvent("Turnaround ERROR: ${e.localizedMessage ?: "gagal"}")
                _turnaroundImages.value = _turnaroundImages.value + (characterId to GenUiState.Error(e.localizedMessage ?: "Gagal render sheet."))
            }
        }
    }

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

    fun selectImageEngine(engine: ImageEngineBackend) {
        _imageEngine.value = engine
    }

    fun updateCloudflareWorkersText(value: String) {
        _cloudflareWorkersText.value = value
        _cfTestStatus.value = null
    }

    fun selectVisualSubTab(index: Int) {
        _visualSubTab.value = index
    }

    fun selectWorkflowMode(mode: VideoWorkflowMode) {
        _workflowMode.value = mode
    }

    fun updateVideoTitle(value: String) {
        _videoTitle.value = value
        if (value.isNotBlank()) _videoInputError.value = null
    }

    fun updateGenreSearch(query: String) {
        _genreSearchQuery.value = query
    }

    fun selectGenre(genre: VideoGenre) {
        _selectedGenre.value = genre
    }

    fun selectVideoFormat(format: VideoFormat) {
        _selectedFormat.value = format
    }

    fun selectDuration(option: VideoDurationOption) {
        _selectedDuration.value = option
    }

    fun selectVisualStylePreset(style: VisualStylePreset) {
        _selectedVisualStyle.value = style
    }

    fun selectVideoRatio(ratio: String) {
        _videoRatio.value = ratio
    }

    fun updateCustomVoiceStyle(value: String) {
        _customVoiceStyle.value = value
    }

    fun selectSeriesEpisodeCount(count: Int) {
        _seriesEpisodeCount.value = count.coerceIn(1, 100)
    }

    fun addCharacterDna(name: String, role: String, voiceId: String, description: String) {
        if (name.isBlank() || description.isBlank()) return
        _characterDnaList.value = _characterDnaList.value + CharacterDnaProfile(
            name = name.trim(),
            role = role.trim().ifBlank { "Tokoh" },
            voiceId = voiceId,
            dnaDescription = description.trim()
        )
    }

    fun removeCharacterDna(id: String) {
        _characterDnaList.value = _characterDnaList.value.filterNot { it.id == id }
    }

    fun selectBatchFilter(mode: BatchFilterMode) {
        _batchFilter.value = mode
    }

    fun selectBatchCooldown(seconds: Int) {
        _batchCooldownSec.value = seconds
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
                    outputDir = outputDir,
                    customDeliveryStyle = _customVoiceStyle.value.trim()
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

    // --- v2.3.0 AI Suggestion, Angles, Series Bible, Chunked Storyboard & Batch Queue ---
    fun suggestForField(fieldKey: String) {
        if (_suggestingField.value != null) return
        val instruction = when (fieldKey) {
            "idea" -> "Sarankan 1 topik konten dakwah Islam yang segar, relevan untuk audiens Indonesia hari ini, dengan sudut pandang ${_ideaAngle.value}."
            "script" -> "Sarankan 1 judul carousel dakwah yang kuat & menyentuh hati dalam Bahasa Indonesia untuk gaya bahasa ${_selectedTone.value.label}."
            "visual" -> "Sarankan 1 deskripsi adegan visual pendek dalam Bahasa Indonesia sesuai gaya ${_visualStyle.value}, pencahayaan ${_visualLighting.value}, dan aturan: ${_modestyMode.value.description}"
            "voice" -> "Tuliskan 1 naskah voice over dakwah/hikmah singkat (2 kalimat) dalam bahasa ${_selectedLanguage.value.label} dengan gaya ${_selectedVoiceStyle.value}."
            "video" -> "Sarankan 1 judul/premis ${_workflowMode.value.label} yang kuat & memicu rasa penasaran untuk genre ${_selectedGenre.value.name} (${_selectedGenre.value.description}) dengan format ${_selectedFormat.value.label}."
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

    fun generateVideoAngles() {
        val topic = _videoTitle.value.trim()
        if (topic.isEmpty()) {
            _videoInputError.value = "Isi topik awal dulu atau tekan 'Saran AI'."
            return
        }
        _videoInputError.value = null
        viewModelScope.launch {
            _angleIdeasState.value = GenUiState.Loading
            try {
                val angles = aiService.generateVideoAngles(topic, _selectedGenre.value, _selectedLanguage.value)
                _angleIdeasState.value = GenUiState.Success(angles)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Angle ideas failed", e)
                _angleIdeasState.value = GenUiState.Error(e.localizedMessage ?: "Gagal membuat 3 angle ide.")
            }
        }
    }

    fun selectAngleIdea(angle: VideoAngleIdea) {
        _videoTitle.value = "${angle.title}\nHook: ${angle.openingHook10s}"
        _videoInputError.value = null
        _events.tryEmit("Angle dipilih! Tekan Buat Storyboard.")
    }

    fun generateSeriesBible() {
        val premise = _videoTitle.value.trim()
        if (premise.isEmpty()) {
            _videoInputError.value = "Isi premis serial drama/film dulu atau tekan 'Saran AI'."
            return
        }
        _videoInputError.value = null
        viewModelScope.launch {
            _seriesBibleState.value = GenUiState.Loading
            _storyboardProgress.value = "Merancang Series Bible (${_seriesEpisodeCount.value} episode)..."
            try {
                val bible = aiService.generateSeriesBible(
                    premise = premise,
                    genre = _selectedGenre.value,
                    episodeCount = _seriesEpisodeCount.value,
                    modestyMode = _modestyMode.value,
                    onProgress = { msg -> _storyboardProgress.value = msg }
                )
                _seriesBibleState.value = GenUiState.Success(bible)
                _storyboardProgress.value = ""
                if (bible.characters.isNotEmpty()) {
                    _characterDnaList.value = bible.characters
                }
                recordActivity("SERIES BIBLE", bible.seriesTitle, "${bible.episodes.size} episode • ${bible.characters.size} karakter")
                registerOrUpdateProject(
                    title = bible.seriesTitle,
                    genre = _selectedGenre.value.name,
                    genreIcon = _selectedGenre.value.icon,
                    formatLabel = _selectedFormat.value.label,
                    totalEpisodes = bible.episodes.size.coerceAtLeast(1),
                    notes = bible.logline.take(120)
                )
                _events.tryEmit("Series Bible (${bible.episodes.size} Ep) & DNA Karakter siap!")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Series Bible failed", e)
                _storyboardProgress.value = ""
                _seriesBibleState.value = GenUiState.Error(e.localizedMessage ?: "Gagal membuat Series Bible.")
            }
        }
    }

    fun generateVideoStoryboard(overrideTitle: String? = null, episodeNumber: Int? = null) {
        val title = (overrideTitle ?: _videoTitle.value).trim()
        if (title.isEmpty()) {
            _videoInputError.value = "Isi judul/premis atau tekan 'Saran AI' di atas."
            _events.tryEmit("Isi judul video terlebih dahulu.")
            return
        }
        _videoInputError.value = null
        stopBatchQueue()
        viewModelScope.launch {
            _storyboardState.value = GenUiState.Loading
            _storyboardProgress.value = "Menyiapkan kerangka adegan..."
            _sceneImages.value = emptyMap()
            _sceneAudios.value = emptyMap()
            try {
                val sb = aiService.generateVideoStoryboard(
                    titleOrBrief = title,
                    genre = _selectedGenre.value,
                    format = _selectedFormat.value,
                    durationOption = _selectedDuration.value,
                    visualStyle = _selectedVisualStyle.value,
                    aspectRatio = _videoRatio.value,
                    modestyMode = _modestyMode.value,
                    language = _selectedLanguage.value,
                    brandKit = brandKit.value,
                    characterDna = _characterDnaList.value,
                    episodeNumber = episodeNumber,
                    defaultSceneDurationSec = _defaultSceneDurationSec.value,
                    defaultSceneOptions = _defaultSceneOptions.value,
                    customEpisodeDurationSec = _customEpisodeDurationSec.value,
                    onProgress = { msg -> _storyboardProgress.value = msg }
                )
                _storyboardState.value = GenUiState.Success(sb)
                _storyboardProgress.value = ""
                recordActivity("STORYBOARD", sb.title, "${sb.scenes.size} adegan • ${_selectedFormat.value.label}")
                val activeBible = (_seriesBibleState.value as? GenUiState.Success)?.data
                registerOrUpdateProject(
                    title = if (episodeNumber != null && activeBible != null) activeBible.seriesTitle else sb.title,
                    genre = _selectedGenre.value.name,
                    genreIcon = _selectedGenre.value.icon,
                    formatLabel = _selectedFormat.value.label,
                    totalEpisodes = if (episodeNumber != null && activeBible != null) activeBible.episodes.size else 1,
                    completedEpisode = episodeNumber ?: 1,
                    notes = sb.synopsis.take(120)
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Storyboard timed out", e)
                _storyboardProgress.value = ""
                _storyboardState.value = GenUiState.Error("Waktu pembuatan storyboard habis. Coba durasi lebih singkat.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Storyboard failed", e)
                _storyboardProgress.value = ""
                _storyboardState.value = GenUiState.Error(e.localizedMessage ?: "Gagal membuat storyboard video.")
            }
        }
    }

    fun generateSceneImage(scene: VideoScene, promptOverride: String? = null) {
        val promptToUse = (promptOverride ?: scene.imagePromptEn).trim()
        if (promptToUse.isBlank()) {
            _events.tryEmit("Prompt gambar scene ${scene.sceneNumber} kosong.")
            return
        }
        viewModelScope.launch {
            generateSceneImageSuspend(scene.sceneNumber, promptToUse, scene.negativePrompt)
        }
    }

    private suspend fun generateSceneImageSuspend(
        sceneNumber: Int,
        prompt: String,
        negativePrompt: String
    ) {
        _sceneImages.value = _sceneImages.value + (sceneNumber to GenUiState.Loading)
        try {
            val bmp = when (_imageEngine.value) {
                ImageEngineBackend.CLOUDFLARE_WORKER -> {
                    val lines = _cloudflareWorkersText.value.lines()
                    val (result, nextIdx) = CloudflareImageClient.generateImageWithPool(
                        workerLines = lines,
                        startIndex = cloudflarePoolIndex,
                        prompt = prompt,
                        negativePrompt = negativePrompt,
                        aspectRatio = _videoRatio.value
                    )
                    cloudflarePoolIndex = nextIdx
                    result
                }
                ImageEngineBackend.GEMINI_API -> {
                    logEvent("Scene $sceneNumber: generate gambar via Gemini API...")
                    aiService.generateSceneImage(prompt, negativePrompt, onLog = ::logEvent)
                }
                ImageEngineBackend.GOOGLE_FLOW -> {
                    error("Engine Google Flow memakai tombol 'Buka di Flow' untuk salin prompt & buat video bergerak.")
                }
            }
            _sceneImages.value = _sceneImages.value + (sceneNumber to GenUiState.Success(bmp))
            logEvent("Scene $sceneNumber: gambar selesai (${_imageEngine.value.shortLabel}).")
        } catch (e: TimeoutCancellationException) {
            logEvent("Scene $sceneNumber: TIMEOUT saat membuat gambar.")
            _sceneImages.value = _sceneImages.value + (sceneNumber to GenUiState.Error("Timeout saat membuat gambar."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Scene image failed", e)
            logEvent("Scene $sceneNumber GAMBAR ERROR: ${e.localizedMessage ?: "gagal"}")
            _sceneImages.value = _sceneImages.value + (sceneNumber to GenUiState.Error(
                e.localizedMessage ?: "Gagal membuat gambar AI."
            ))
        }
    }

    fun generateSceneAudio(scene: VideoScene, outputDir: File) {
        viewModelScope.launch {
            generateSceneAudioSuspend(scene, outputDir)
        }
    }

    private suspend fun generateSceneAudioSuspend(scene: VideoScene, outputDir: File) {
        val fallbackVoice = StudioCatalog.voicePersonas.firstOrNull { it.id == scene.suggestedVoiceId }
            ?: _selectedVoice.value
        val linesToRead = if (scene.dialogueLines.isNotEmpty()) {
            scene.dialogueLines
        } else {
            listOf(
                DialogueLine(
                    speaker = scene.speaker,
                    voiceId = fallbackVoice.id,
                    text = scene.dialogue
                )
            )
        }
        _sceneAudios.value = _sceneAudios.value + (scene.sceneNumber to GenUiState.Loading)
        try {
            val result = aiService.generateDialogueSceneAudio(
                lines = linesToRead,
                fallbackVoice = fallbackVoice,
                language = _selectedLanguage.value,
                deliveryStyle = _selectedVoiceStyle.value,
                outputDir = outputDir,
                customDeliveryStyle = _customVoiceStyle.value.trim(),
                onLog = ::logEvent
            )
            _sceneAudios.value = _sceneAudios.value + (scene.sceneNumber to GenUiState.Success(result))
            logEvent("Scene ${scene.sceneNumber}: audio dialog selesai (${linesToRead.size} giliran, ${"%.1f".format(result.durationSec)} dtk).")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Scene audio failed", e)
            logEvent("Scene ${scene.sceneNumber} AUDIO ERROR: ${e.localizedMessage ?: "gagal"}")
            _sceneAudios.value = _sceneAudios.value + (scene.sceneNumber to GenUiState.Error(
                e.localizedMessage ?: "Gagal membuat audio scene."
            ))
        }
    }

    fun startBatchQueue(storyboard: GeneratedStoryboard, outputDir: File) {
        if (_isBatchRunning.value) return
        val filter = _batchFilter.value
        val cooldownMs = (_batchCooldownSec.value.coerceAtLeast(3)) * 1000L
        batchJob = viewModelScope.launch {
            _isBatchRunning.value = true
            try {
                val scenes = storyboard.scenes
                for ((idx, scene) in scenes.withIndex()) {
                    val hasImg = _sceneImages.value[scene.sceneNumber] is GenUiState.Success
                    val hasAudio = _sceneAudios.value[scene.sceneNumber] is GenUiState.Success
                    val wantImg = filter != BatchFilterMode.AUDIO_ONLY &&
                        _imageEngine.value != ImageEngineBackend.GOOGLE_FLOW &&
                        (filter != BatchFilterMode.PENDING || !hasImg)
                    val wantAudio = filter != BatchFilterMode.IMAGES_ONLY &&
                        (filter != BatchFilterMode.PENDING || !hasAudio)

                    if (wantAudio) {
                        _batchStatusText.value = "Merekam VO Scene ${scene.sceneNumber}/${scenes.size}..."
                        generateSceneAudioSuspend(scene, outputDir)
                    }
                    if (wantImg) {
                        _batchStatusText.value = "Membuat gambar Scene ${scene.sceneNumber}/${scenes.size} (${_imageEngine.value.shortLabel})..."
                        generateSceneImageSuspend(scene.sceneNumber, scene.imagePromptEn, scene.negativePrompt)
                    }
                    if ((wantImg || wantAudio) && idx < scenes.lastIndex) {
                        for (sec in (cooldownMs / 1000L) downTo 1) {
                            _batchStatusText.value = "Jeda aman RPM: ${sec} dtk sebelum Scene ${scene.sceneNumber + 1}..."
                            delay(1000L)
                        }
                    }
                }
                _batchStatusText.value = "Antrean otomatis selesai!"
                _events.tryEmit("Batch Auto-Generator selesai!")
            } catch (e: CancellationException) {
                _batchStatusText.value = "Antrean dihentikan."
                throw e
            } finally {
                _isBatchRunning.value = false
            }
        }
    }

    fun stopBatchQueue() {
        batchJob?.cancel()
        batchJob = null
        _isBatchRunning.value = false
        _batchStatusText.value = ""
    }

    fun saveStoryboardDraft(sb: GeneratedStoryboard) {
        viewModelScope.launch {
            val formatted = sb.formatForCopy(
                modestyMode = _modestyMode.value,
                styleSuffix = _selectedVisualStyle.value.promptSuffix,
                characterDnaProfiles = _characterDnaList.value
            ).take(12000)
            val result = repository.saveDraft(
                draftType = DraftType.VISUAL_PROMPT,
                title = if (sb.episodeNumber != null) "EP${sb.episodeNumber}: ${sb.title}" else sb.title,
                category = "PROYEK • ${sb.genre}",
                framework = "${sb.durationLabel} • ${sb.formatLabel}",
                content = formatted,
                promptSummary = sb.synopsis.take(400)
            )
            result.onSuccess {
                recordActivity("SIMPAN PROYEK", sb.title, "${sb.scenes.size} adegan disimpan ke Pustaka Cloud")
                _events.tryEmit("Proyek video tersimpan ke Pustaka.")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Gagal menyimpan proyek.")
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
                recordActivity("SIMPAN IDE", idea.title, idea.angle)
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
                content = script.formatForCopy(brandKit.value.accountHandle).take(12000),
                promptSummary = _scriptTopic.value.trim().take(400)
            )
            result.onSuccess {
                recordActivity("SIMPAN NARASI", script.headline, "${script.slides.size} slide • ${script.framework}")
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
                content = prompt.formatForCopy().take(12000),
                promptSummary = _visualConcept.value.trim().take(400)
            )
            result.onSuccess {
                recordActivity("SIMPAN VISUAL", prompt.title, "${_visualStyle.value} • ${prompt.aspectRatio}")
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
