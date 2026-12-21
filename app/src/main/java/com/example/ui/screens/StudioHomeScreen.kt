package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.data.APP_VERSION
import com.example.data.DakwahDraft
import com.example.data.DriveAuthResult
import com.example.data.GoogleDriveBackupClient
import com.example.data.findActivity
import com.example.data.signOutUser
import com.example.ui.StudioTab
import com.example.ui.StudioViewModel
import com.example.ui.components.shareText
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

@Composable
fun StudioHomeScreen(
    viewModel: StudioViewModel,
    onSignedOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val brandKit by viewModel.brandKit.collectAsStateWithLifecycle()
    val libraryState by viewModel.libraryState.collectAsStateWithLifecycle()

    val ideaTopic by viewModel.ideaTopic.collectAsStateWithLifecycle()
    val ideaInputError by viewModel.ideaInputError.collectAsStateWithLifecycle()
    val ideaAngle by viewModel.ideaAngle.collectAsStateWithLifecycle()
    val ideaState by viewModel.ideaState.collectAsStateWithLifecycle()

    val scriptTopic by viewModel.scriptTopic.collectAsStateWithLifecycle()
    val scriptInputError by viewModel.scriptInputError.collectAsStateWithLifecycle()
    val selectedFramework by viewModel.selectedFramework.collectAsStateWithLifecycle()
    val slideCount by viewModel.slideCount.collectAsStateWithLifecycle()
    val selectedTone by viewModel.selectedTone.collectAsStateWithLifecycle()
    val scriptState by viewModel.scriptState.collectAsStateWithLifecycle()

    val visualConcept by viewModel.visualConcept.collectAsStateWithLifecycle()
    val visualStyle by viewModel.visualStyle.collectAsStateWithLifecycle()
    val visualRatio by viewModel.visualRatio.collectAsStateWithLifecycle()
    val visualLighting by viewModel.visualLighting.collectAsStateWithLifecycle()
    val visualState by viewModel.visualState.collectAsStateWithLifecycle()

    val voiceText by viewModel.voiceText.collectAsStateWithLifecycle()
    val voiceInputError by viewModel.voiceInputError.collectAsStateWithLifecycle()
    val selectedVoice by viewModel.selectedVoice.collectAsStateWithLifecycle()
    val selectedLanguage by viewModel.selectedLanguage.collectAsStateWithLifecycle()
    val selectedVoiceStyle by viewModel.selectedVoiceStyle.collectAsStateWithLifecycle()
    val customVoiceStyle by viewModel.customVoiceStyle.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()

    val studioMode by viewModel.studioMode.collectAsStateWithLifecycle()
    val modestyMode by viewModel.modestyMode.collectAsStateWithLifecycle()
    val imageEngine by viewModel.imageEngine.collectAsStateWithLifecycle()
    val cloudflareWorkersText by viewModel.cloudflareWorkersText.collectAsStateWithLifecycle()
    val visualSubTab by viewModel.visualSubTab.collectAsStateWithLifecycle()
    val suggestingField by viewModel.suggestingField.collectAsStateWithLifecycle()

    val workflowMode by viewModel.workflowMode.collectAsStateWithLifecycle()
    val videoTitle by viewModel.videoTitle.collectAsStateWithLifecycle()
    val videoInputError by viewModel.videoInputError.collectAsStateWithLifecycle()
    val genreSearchQuery by viewModel.genreSearchQuery.collectAsStateWithLifecycle()
    val selectedGenre by viewModel.selectedGenre.collectAsStateWithLifecycle()
    val selectedFormat by viewModel.selectedFormat.collectAsStateWithLifecycle()
    val selectedDuration by viewModel.selectedDuration.collectAsStateWithLifecycle()
    val selectedVisualStyle by viewModel.selectedVisualStyle.collectAsStateWithLifecycle()
    val videoRatio by viewModel.videoRatio.collectAsStateWithLifecycle()
    val angleIdeasState by viewModel.angleIdeasState.collectAsStateWithLifecycle()
    val characterDnaList by viewModel.characterDnaList.collectAsStateWithLifecycle()
    val seriesEpisodeCount by viewModel.seriesEpisodeCount.collectAsStateWithLifecycle()
    val seriesBibleState by viewModel.seriesBibleState.collectAsStateWithLifecycle()
    val storyboardProgress by viewModel.storyboardProgress.collectAsStateWithLifecycle()
    val storyboardState by viewModel.storyboardState.collectAsStateWithLifecycle()
    val sceneImages by viewModel.sceneImages.collectAsStateWithLifecycle()
    val sceneAudios by viewModel.sceneAudios.collectAsStateWithLifecycle()
    val batchFilter by viewModel.batchFilter.collectAsStateWithLifecycle()
    val batchCooldownSec by viewModel.batchCooldownSec.collectAsStateWithLifecycle()
    val isBatchRunning by viewModel.isBatchRunning.collectAsStateWithLifecycle()
    val batchStatusText by viewModel.batchStatusText.collectAsStateWithLifecycle()
    val diagnosticLogs by viewModel.diagnosticLogs.collectAsStateWithLifecycle()
    val cfTestStatus by viewModel.cfTestStatus.collectAsStateWithLifecycle()
    val dracinGenre by viewModel.dracinGenre.collectAsStateWithLifecycle()
    val dracinBlockCount by viewModel.dracinBlockCount.collectAsStateWithLifecycle()
    val dracinPanelsPerBlock by viewModel.dracinPanelsPerBlock.collectAsStateWithLifecycle()
    val dracinCulturalTheme by viewModel.dracinCulturalTheme.collectAsStateWithLifecycle()
    val dracinLocation by viewModel.dracinLocation.collectAsStateWithLifecycle()
    val dracinAudience by viewModel.dracinAudience.collectAsStateWithLifecycle()
    val dracinMood by viewModel.dracinMood.collectAsStateWithLifecycle()
    val promptLangMode by viewModel.promptLangMode.collectAsStateWithLifecycle()
    val turnaroundImages by viewModel.turnaroundImages.collectAsStateWithLifecycle()
    val defaultSceneDurationSec by viewModel.defaultSceneDurationSec.collectAsStateWithLifecycle()
    val defaultSceneOptions by viewModel.defaultSceneOptions.collectAsStateWithLifecycle()
    val customEpisodeDurationSec by viewModel.customEpisodeDurationSec.collectAsStateWithLifecycle()
    val driveProjectFiles by viewModel.driveProjectFiles.collectAsStateWithLifecycle()
    val activityLog by viewModel.activityLog.collectAsStateWithLifecycle()
    val productionProjects by viewModel.productionProjects.collectAsStateWithLifecycle()
    val driveSyncBusy by viewModel.driveSyncBusy.collectAsStateWithLifecycle()
    val driveSyncStatus by viewModel.driveSyncStatus.collectAsStateWithLifecycle()
    val currentUserEmail = remember { Firebase.auth.currentUser?.email }

    var showSettingsDialog by remember { mutableStateOf(false) }
    var pendingDriveAction by remember { mutableStateOf<String?>(null) }
    var pendingDriveFileId by remember { mutableStateOf<String?>(null) }
    var pendingDriveDrafts by remember { mutableStateOf<List<DakwahDraft>>(emptyList()) }

    val driveAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val activity = context.findActivity()
        if (result.resultCode == Activity.RESULT_OK && activity != null) {
            GoogleDriveBackupClient.extractTokenFromIntent(activity, result.data)
                .onSuccess { token ->
                    when (pendingDriveAction) {
                        "backup" -> viewModel.backupToGoogleDrive(token, pendingDriveDrafts)
                        "restore" -> viewModel.restoreFromGoogleDrive(token, pendingDriveDrafts)
                        "save_project" -> viewModel.saveActiveStoryboardToDrive(token)
                        "list_projects" -> viewModel.listDriveProjects(token)
                        "load_project" -> pendingDriveFileId?.let { viewModel.loadProjectFromDrive(token, it) }
                    }
                }
                .onFailure { err ->
                    viewModel.setDriveSyncError(err.localizedMessage ?: "Izin Google Drive gagal.")
                }
        } else {
            viewModel.setDriveSyncError("Izin Google Drive dibatalkan.")
        }
        pendingDriveAction = null
        pendingDriveFileId = null
    }

    val startDriveFlow: (String, List<DakwahDraft>, String?) -> Unit = { action, drafts, fileId ->
        val activity = context.findActivity()
        if (activity == null) {
            viewModel.setDriveSyncError("Tidak dapat membuka izin Google Drive tanpa Activity.")
        } else {
            scope.launch {
                when (val authRes = GoogleDriveBackupClient.authorizeDrive(activity)) {
                    is DriveAuthResult.Authorized -> {
                        when (action) {
                            "backup" -> viewModel.backupToGoogleDrive(authRes.accessToken, drafts)
                            "restore" -> viewModel.restoreFromGoogleDrive(authRes.accessToken, drafts)
                            "save_project" -> viewModel.saveActiveStoryboardToDrive(authRes.accessToken)
                            "list_projects" -> viewModel.listDriveProjects(authRes.accessToken)
                            "load_project" -> fileId?.let { viewModel.loadProjectFromDrive(authRes.accessToken, it) }
                        }
                    }
                    is DriveAuthResult.NeedsResolution -> {
                        pendingDriveAction = action
                        pendingDriveDrafts = drafts
                        pendingDriveFileId = fileId
                        driveAuthLauncher.launch(IntentSenderRequest.Builder(authRes.intentSender).build())
                    }
                    is DriveAuthResult.Error -> {
                        viewModel.setDriveSyncError(authRes.message)
                    }
                }
            }
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val showMessage: (String) -> Unit = { msg ->
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    val navItems = remember {
        listOf(
            Triple(StudioTab.IDEA, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
            Triple(StudioTab.COPYWRITER, Icons.Filled.EditNote, Icons.Outlined.EditNote),
            Triple(StudioTab.VISUAL, Icons.Filled.Image, Icons.Outlined.Image),
            Triple(StudioTab.VOICE, Icons.Filled.RecordVoiceOver, Icons.Outlined.RecordVoiceOver),
            Triple(StudioTab.LIBRARY, Icons.Filled.Bookmark, Icons.Outlined.BookmarkBorder)
        )
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        navItems.forEach { (tab, selectedIcon, unselectedIcon) ->
                            val selected = selectedTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) selectedIcon else unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        navItems.forEach { (tab, selectedIcon, unselectedIcon) ->
                            val selected = selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) selectedIcon else unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp)

                    Column(modifier = contentModifier) {
                        // Compact v2.0.0 status & Info Update bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = { showSettingsDialog = true },
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = APP_VERSION,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "• ${studioMode.code} • ${modestyMode.shortLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Surface(
                                onClick = { showSettingsDialog = true },
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(50)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Tune,
                                        contentDescription = "Mode & Info Update",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Mode & Update",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            when (selectedTab) {
                                StudioTab.IDEA -> IdeaGeneratorTab(
                                    brandKit = brandKit,
                                    topic = ideaTopic,
                                    inputError = ideaInputError,
                                    selectedAngle = ideaAngle,
                                    ideaState = ideaState,
                                    isSuggesting = suggestingField == "idea",
                                    onTopicChange = viewModel::updateIdeaTopic,
                                    onSelectAngle = viewModel::selectIdeaAngle,
                                    onSuggestTopic = { viewModel.suggestForField("idea") },
                                    onGenerate = viewModel::generateIdeas,
                                    onSaveIdea = viewModel::saveIdeaDraft,
                                    onUseIdeaInCopywriter = viewModel::sendIdeaToCopywriter,
                                    onUseIdeaInVideo = { idea -> viewModel.sendTopicToVideoStudio("${idea.title} — ${idea.hook}") },
                                    onShowMessage = showMessage,
                                    modifier = Modifier.fillMaxSize()
                                )

                                StudioTab.COPYWRITER -> CopywriterTab(
                                    brandKit = brandKit,
                                    topic = scriptTopic,
                                    inputError = scriptInputError,
                                    selectedFramework = selectedFramework,
                                    slideCount = slideCount,
                                    selectedTone = selectedTone,
                                    scriptState = scriptState,
                                    isSuggesting = suggestingField == "script",
                                    onTopicChange = viewModel::updateScriptTopic,
                                    onSuggestTopic = { viewModel.suggestForField("script") },
                                    onSelectFramework = viewModel::selectFramework,
                                    onSelectSlideCount = viewModel::selectSlideCount,
                                    onSelectTone = viewModel::selectTone,
                                    onGenerate = viewModel::generateScript,
                                    onSaveScript = viewModel::saveScriptDraft,
                                    onSendCueToVisual = viewModel::sendCueToVisualStudio,
                                    onSendToVoiceOver = viewModel::sendScriptToVoiceOver,
                                    onShowMessage = showMessage,
                                    modifier = Modifier.fillMaxSize()
                                )

                                StudioTab.VISUAL -> Column(modifier = Modifier.fillMaxSize()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilterChip(
                                            selected = visualSubTab == 0,
                                            onClick = { viewModel.selectVisualSubTab(0) },
                                            label = { Text("Prompt Tunggal") },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        )
                                        FilterChip(
                                            selected = visualSubTab == 1,
                                            onClick = { viewModel.selectVisualSubTab(1) },
                                            label = { Text("Video & Storyboard") },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        )
                                    }
                                    if (visualSubTab == 0) {
                                        VisualStudioTab(
                                            concept = visualConcept,
                                            selectedStyle = visualStyle,
                                            selectedRatio = visualRatio,
                                            selectedLighting = visualLighting,
                                            visualState = visualState,
                                            modestyMode = modestyMode,
                                            isSuggesting = suggestingField == "visual",
                                            onConceptChange = viewModel::updateVisualConcept,
                                            onSuggestConcept = { viewModel.suggestForField("visual") },
                                            onSelectStyle = viewModel::selectVisualStyle,
                                            onSelectRatio = viewModel::selectVisualRatio,
                                            onSelectLighting = viewModel::selectVisualLighting,
                                            onGenerate = viewModel::generateVisualPrompt,
                                            onSavePrompt = viewModel::saveVisualDraft,
                                            onShowMessage = showMessage,
                                            modifier = Modifier.weight(1f).fillMaxWidth()
                                        )
                                    } else {
                                        VideoStudioTab(
                                            titleOrBrief = videoTitle,
                                            inputError = videoInputError,
                                            workflowMode = workflowMode,
                                            genreSearchQuery = genreSearchQuery,
                                            selectedGenre = selectedGenre,
                                            selectedFormat = selectedFormat,
                                            selectedDuration = selectedDuration,
                                            selectedVisualStyle = selectedVisualStyle,
                                            aspectRatio = videoRatio,
                                            studioMode = studioMode,
                                            modestyMode = modestyMode,
                                            imageEngine = imageEngine,
                                            isSuggesting = suggestingField == "video",
                                            angleIdeasState = angleIdeasState,
                                            characterDnaList = characterDnaList,
                                            seriesEpisodeCount = seriesEpisodeCount,
                                            seriesBibleState = seriesBibleState,
                                            storyboardProgress = storyboardProgress,
                                            storyboardState = storyboardState,
                                            sceneImages = sceneImages,
                                            sceneAudios = sceneAudios,
                                            batchFilter = batchFilter,
                                            batchCooldownSec = batchCooldownSec,
                                            isBatchRunning = isBatchRunning,
                                            batchStatusText = batchStatusText,
                                            diagnosticLogs = diagnosticLogs,
                                            dracinGenre = dracinGenre,
                                            dracinBlockCount = dracinBlockCount,
                                            dracinPanelsPerBlock = dracinPanelsPerBlock,
                                            dracinCulturalTheme = dracinCulturalTheme,
                                            dracinLocation = dracinLocation,
                                            dracinAudience = dracinAudience,
                                            dracinMood = dracinMood,
                                            promptLangMode = promptLangMode,
                                            turnaroundImages = turnaroundImages,
                                            defaultSceneDurationSec = defaultSceneDurationSec,
                                            defaultSceneOptions = defaultSceneOptions,
                                            brandDirectorName = brandKit.studioName,
                                            customEpisodeDurationSec = customEpisodeDurationSec,
                                            onCustomEpisodeDurationChange = viewModel::updateCustomEpisodeDurationSec,
                                            onSaveProjectToDrive = { startDriveFlow("save_project", emptyList(), null) },
                                            onWorkflowModeChange = viewModel::selectWorkflowMode,
                                            onTitleChange = viewModel::updateVideoTitle,
                                            onGenreSearchChange = viewModel::updateGenreSearch,
                                            onSelectGenre = viewModel::selectGenre,
                                            onSelectFormat = viewModel::selectVideoFormat,
                                            onSelectDuration = viewModel::selectDuration,
                                            onSelectVisualStyle = viewModel::selectVisualStylePreset,
                                            onSelectRatio = viewModel::selectVideoRatio,
                                            onSelectImageEngine = viewModel::selectImageEngine,
                                            onOpenSettings = { showSettingsDialog = true },
                                            onSuggestTitle = { viewModel.suggestForField("video") },
                                            onGenerateAngles = viewModel::generateVideoAngles,
                                            onSelectAngle = viewModel::selectAngleIdea,
                                            onAddCharacterDna = viewModel::addCharacterDna,
                                            onRemoveCharacterDna = viewModel::removeCharacterDna,
                                            onSelectSeriesEpisodes = viewModel::selectSeriesEpisodeCount,
                                            onGenerateSeriesBible = viewModel::generateSeriesBible,
                                            onSelectDracinGenre = viewModel::selectDracinGenre,
                                            onSelectDracinBlockCount = viewModel::selectDracinBlockCount,
                                            onSelectDracinPanelsPerBlock = viewModel::selectDracinPanelsPerBlock,
                                            onDracinCulturalThemeChange = viewModel::updateDracinCulturalTheme,
                                            onDracinLocationChange = viewModel::updateDracinLocation,
                                            onDracinAudienceChange = viewModel::updateDracinAudience,
                                            onDracinMoodChange = viewModel::updateDracinMood,
                                            onGenerateDracinFullAuto = viewModel::generateDracinFullAuto,
                                            onSelectPromptLangMode = viewModel::selectPromptLangMode,
                                            onUpdateStoryboardTitle = viewModel::updateStoryboardTitle,
                                            onRenderTurnaroundSheet = viewModel::renderTurnaroundSheet,
                                            onSendFullNarasiToVoice = viewModel::sendFullNarasiToVoiceOver,
                                            onSelectDefaultSceneDuration = viewModel::selectDefaultSceneDurationSec,
                                            onApplyDefaultDurationAll = viewModel::applyDefaultDurationToAllScenes,
                                            onUpdateDefaultSceneOptions = viewModel::updateDefaultSceneOptions,
                                            onApplyDefaultOptionsAll = viewModel::applyDefaultOptionsToAllScenes,
                                            onUpdateSceneDuration = viewModel::updateSceneDuration,
                                            onUpdateSceneOptions = viewModel::updateSceneOptions,
                                            onUpdateSceneOverlayText = viewModel::updateSceneOverlayText,
                                            onGenerateStoryboard = viewModel::generateVideoStoryboard,
                                            onGenerateSceneImage = viewModel::generateSceneImage,
                                            onGenerateSceneAudio = viewModel::generateSceneAudio,
                                            onUpdateDialogueVoice = viewModel::updateDialogueLineVoice,
                                            onClearLogs = viewModel::clearDiagnosticLogs,
                                            onSelectBatchFilter = viewModel::selectBatchFilter,
                                            onSelectBatchCooldown = viewModel::selectBatchCooldown,
                                            onStartBatch = viewModel::startBatchQueue,
                                            onStopBatch = viewModel::stopBatchQueue,
                                            onSaveStoryboard = viewModel::saveStoryboardDraft,
                                            onShowMessage = showMessage,
                                            modifier = Modifier.weight(1f).fillMaxWidth()
                                        )
                                    }
                                }

                                StudioTab.VOICE -> VoiceOverTab(
                                    text = voiceText,
                                    inputError = voiceInputError,
                                    selectedVoice = selectedVoice,
                                    selectedLanguage = selectedLanguage,
                                    selectedStyle = selectedVoiceStyle,
                                    customStyle = customVoiceStyle,
                                    voiceState = voiceState,
                                    isSuggesting = suggestingField == "voice",
                                    onTextChange = viewModel::updateVoiceText,
                                    onSuggestText = { viewModel.suggestForField("voice") },
                                    onSelectVoice = viewModel::selectVoicePersona,
                                    onSelectLanguage = viewModel::selectVoiceLanguage,
                                    onSelectStyle = viewModel::selectVoiceStyle,
                                    onCustomStyleChange = viewModel::updateCustomVoiceStyle,
                                    onGenerate = viewModel::generateVoiceOver,
                                    onShowMessage = showMessage,
                                    modifier = Modifier.fillMaxSize()
                                )

                                StudioTab.LIBRARY -> LibraryTab(
                                    brandKit = brandKit,
                                    libraryState = libraryState,
                                    userEmail = currentUserEmail,
                                    activityLog = activityLog,
                                    productionProjects = productionProjects,
                                    driveProjectFiles = driveProjectFiles,
                                    driveSyncBusy = driveSyncBusy,
                                    driveSyncStatus = driveSyncStatus,
                                    onSaveBrandKit = viewModel::saveBrandKit,
                                    onToggleFavorite = viewModel::toggleDraftFavorite,
                                    onDeleteDraft = viewModel::deleteDraft,
                                    onContinueProject = { proj ->
                                        viewModel.prepareContinueProject(proj)
                                        viewModel.selectTab(StudioTab.VISUAL)
                                    },
                                    onMarkProjectEpisodeDone = viewModel::markProjectEpisodeDone,
                                    onUpdateProjectStatus = viewModel::updateProjectStatus,
                                    onToggleProjectChecklistItem = viewModel::toggleProjectChecklistItem,
                                    onAddManualProject = viewModel::addManualProject,
                                    onDeleteProject = viewModel::deleteProductionProject,
                                    onNewIdeaShortcut = { viewModel.selectTab(StudioTab.IDEA) },
                                    onBackupToDrive = { drafts -> startDriveFlow("backup", drafts, null) },
                                    onRestoreFromDrive = { drafts -> startDriveFlow("restore", drafts, null) },
                                    onListDriveProjects = { startDriveFlow("list_projects", emptyList(), null) },
                                    onLoadDriveProject = { fileId -> startDriveFlow("load_project", emptyList(), fileId) },
                                    onExportBackup = { drafts ->
                                        val json = viewModel.buildBackupJson(drafts)
                                        shareText(context, "Dakwah Studio Backup $APP_VERSION", json)
                                        showMessage("File JSON siap dibagikan / disimpan!")
                                    },
                                    onSignOut = {
                                        signOutUser(
                                            credentialManager = credentialManager,
                                            scope = scope,
                                            onSignOutComplete = onSignedOut
                                        )
                                    },
                                    onShowMessage = showMessage,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showSettingsDialog) {
            StudioSettingsDialog(
                studioMode = studioMode,
                modestyMode = modestyMode,
                imageEngine = imageEngine,
                cloudflareWorkersText = cloudflareWorkersText,
                cfTestStatus = cfTestStatus,
                onSelectStudioMode = viewModel::selectStudioMode,
                onSelectModestyMode = viewModel::selectModestyMode,
                onSelectImageEngine = viewModel::selectImageEngine,
                onCloudflareWorkersChange = viewModel::updateCloudflareWorkersText,
                onTestCloudflareWorkers = viewModel::testCloudflareWorkers,
                onDismiss = { showSettingsDialog = false }
            )
        }
    }
}
