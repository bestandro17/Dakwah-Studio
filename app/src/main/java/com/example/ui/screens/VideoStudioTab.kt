package com.example.ui.screens

import android.graphics.Bitmap
import android.media.MediaPlayer
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.APP_VERSION
import com.example.data.BatchFilterMode
import com.example.data.CharacterDnaProfile
import com.example.data.GeneratedStoryboard
import com.example.data.GeneratedVoiceOver
import com.example.data.ImageEngineBackend
import com.example.data.ModestyMode
import com.example.data.ScenePromptOptions
import com.example.data.SeriesBible
import com.example.data.StudioCatalog
import com.example.data.StudioMode
import com.example.data.StudioV2Catalog
import com.example.data.VideoAngleIdea
import com.example.data.VideoDurationOption
import com.example.data.VideoFormat
import com.example.data.VideoGenre
import com.example.data.VideoScene
import com.example.data.VideoWorkflowMode
import com.example.data.VisualStylePreset
import com.example.ui.GenUiState
import com.example.ui.components.AiSuggestButton
import com.example.ui.components.PrimaryGenerateButton
import com.example.ui.components.StudioEmptyStateCard
import com.example.ui.components.StudioErrorCard
import com.example.ui.components.StudioLoadingCard
import com.example.ui.components.StudioPillBadge
import com.example.ui.components.StudioSectionHeader
import com.example.ui.components.copyTextToClipboard
import kotlinx.coroutines.delay
import java.io.File

@Composable
fun VideoStudioTab(
    titleOrBrief: String,
    inputError: String?,
    workflowMode: VideoWorkflowMode,
    genreSearchQuery: String,
    selectedGenre: VideoGenre,
    selectedFormat: VideoFormat,
    selectedDuration: VideoDurationOption,
    selectedVisualStyle: VisualStylePreset,
    aspectRatio: String,
    studioMode: StudioMode,
    modestyMode: ModestyMode,
    imageEngine: ImageEngineBackend,
    isSuggesting: Boolean,
    angleIdeasState: GenUiState<List<VideoAngleIdea>>,
    characterDnaList: List<CharacterDnaProfile>,
    seriesEpisodeCount: Int,
    seriesBibleState: GenUiState<SeriesBible>,
    storyboardProgress: String,
    storyboardState: GenUiState<GeneratedStoryboard>,
    sceneImages: Map<Int, GenUiState<Bitmap>>,
    sceneAudios: Map<Int, GenUiState<GeneratedVoiceOver>>,
    batchFilter: BatchFilterMode,
    batchCooldownSec: Int,
    isBatchRunning: Boolean,
    batchStatusText: String,
    diagnosticLogs: List<String>,
    dracinGenre: String,
    dracinBlockCount: Int,
    dracinPanelsPerBlock: Int,
    dracinCulturalTheme: String,
    dracinLocation: String,
    dracinAudience: String,
    dracinMood: String,
    promptLangMode: String,
    turnaroundImages: Map<String, GenUiState<Bitmap>>,
    defaultSceneDurationSec: Int,
    defaultSceneOptions: ScenePromptOptions,
    brandDirectorName: String = "STUDIO CREATOR",
    customEpisodeDurationSec: Int? = null,
    onCustomEpisodeDurationChange: (Int?) -> Unit = {},
    onSaveProjectToDrive: () -> Unit = {},
    onWorkflowModeChange: (VideoWorkflowMode) -> Unit,
    onTitleChange: (String) -> Unit,
    onGenreSearchChange: (String) -> Unit,
    onSelectGenre: (VideoGenre) -> Unit,
    onSelectFormat: (VideoFormat) -> Unit,
    onSelectDuration: (VideoDurationOption) -> Unit,
    onSelectVisualStyle: (VisualStylePreset) -> Unit,
    onSelectRatio: (String) -> Unit,
    onSelectImageEngine: (ImageEngineBackend) -> Unit,
    onOpenSettings: () -> Unit,
    onSuggestTitle: () -> Unit,
    onGenerateAngles: () -> Unit,
    onSelectAngle: (VideoAngleIdea) -> Unit,
    onAddCharacterDna: (String, String, String, String) -> Unit,
    onRemoveCharacterDna: (String) -> Unit,
    onSelectSeriesEpisodes: (Int) -> Unit,
    onGenerateSeriesBible: () -> Unit,
    onSelectDracinGenre: (String) -> Unit,
    onSelectDracinBlockCount: (Int) -> Unit,
    onSelectDracinPanelsPerBlock: (Int) -> Unit,
    onDracinCulturalThemeChange: (String) -> Unit,
    onDracinLocationChange: (String) -> Unit,
    onDracinAudienceChange: (String) -> Unit,
    onDracinMoodChange: (String) -> Unit,
    onGenerateDracinFullAuto: () -> Unit,
    onSelectPromptLangMode: (String) -> Unit,
    onUpdateStoryboardTitle: (String) -> Unit,
    onRenderTurnaroundSheet: (String, String) -> Unit,
    onSendFullNarasiToVoice: (String) -> Unit,
    onSelectDefaultSceneDuration: (Int) -> Unit,
    onApplyDefaultDurationAll: () -> Unit,
    onUpdateDefaultSceneOptions: ((ScenePromptOptions) -> ScenePromptOptions) -> Unit,
    onApplyDefaultOptionsAll: () -> Unit,
    onUpdateSceneDuration: (Int, Int) -> Unit,
    onUpdateSceneOptions: (Int, (ScenePromptOptions) -> ScenePromptOptions) -> Unit,
    onUpdateSceneOverlayText: (Int, String) -> Unit,
    onGenerateStoryboard: (String?, Int?) -> Unit,
    onGenerateSceneImage: (VideoScene, String?) -> Unit,
    onGenerateSceneAudio: (VideoScene, File) -> Unit,
    onUpdateDialogueVoice: (Int, Int, String) -> Unit,
    onClearLogs: () -> Unit,
    onSelectBatchFilter: (BatchFilterMode) -> Unit,
    onSelectBatchCooldown: (Int) -> Unit,
    onStartBatch: (GeneratedStoryboard, File) -> Unit,
    onStopBatch: () -> Unit,
    onSaveStoryboard: (GeneratedStoryboard) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val voiceOutputDir = remember(context) { File(context.cacheDir, "voiceovers") }
    var turnaroundTarget by remember { mutableStateOf<CharacterDnaProfile?>(null) }
    var zoomTarget by remember { mutableStateOf<Pair<String, Bitmap>?>(null) }
    var editPromptTarget by remember { mutableStateOf<VideoScene?>(null) }
    var editingTitle by remember { mutableStateOf(false) }
    var genreGroupFilter by remember { mutableStateOf("ALL") } // "ALL", "CORE", "DRAMA"
    var activeSceneNum by remember { mutableIntStateOf(1) }
    var expandAllScenes by remember { mutableStateOf(false) }
    var sceneJumpMenuOpen by remember { mutableStateOf(false) }

    val filteredGenres = remember(genreSearchQuery, genreGroupFilter) {
        val q = genreSearchQuery.trim()
        StudioV2Catalog.videoGenres.filter { g ->
            val groupOk = genreGroupFilter == "ALL" || g.group == genreGroupFilter
            val queryOk = q.isEmpty() ||
                g.name.contains(q, ignoreCase = true) ||
                g.description.contains(q, ignoreCase = true) ||
                g.badge.contains(q, ignoreCase = true)
            groupOk && queryOk
        }
    }

    LaunchedEffect(storyboardState) {
        if (storyboardState is GenUiState.Success) {
            listState.animateScrollToItem(3)
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero banner
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.primary
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF06291F), Color(0xFF0B4232), Color(0xFF5B4320))
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StudioPillBadge(
                                text = "$APP_VERSION • ${modestyMode.shortLabel} • ${imageEngine.shortLabel}",
                                leadingIcon = Icons.Outlined.Shield,
                                isAccent = true
                            )
                            Surface(
                                onClick = onOpenSettings,
                                color = Color(0x33FFFFFF),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.testTag("video_mode_settings_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Outlined.Tune, null, tint = Color(0xFFFBF8F1), modifier = Modifier.size(14.dp))
                                    Text("Engine", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFBF8F1))
                                }
                            }
                        }
                        Text(
                            text = "Movie Maker & Prompt\nProduksi All-in-One",
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color(0xFFFBF8F1)
                        )
                        Text(
                            text = "Film Storytelling, Drama Berseri 1–100 Ep, Master Prompt Google Flow, Hero, Thumbnail, Toggle ON/OFF & durasi bebas.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFE7E2D5)
                        )
                    }
                }
            }
        }

        // Collapsible Beginner Quick Guide
        item { BeginnerGuideBanner() }

        // Main Composer
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Single vs Series vs Auto-Dracin mode with quick icons
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VideoWorkflowMode.entries.forEach { mode ->
                            val selected = mode == workflowMode
                            val modeIcon = when (mode) {
                                VideoWorkflowMode.SINGLE -> Icons.Outlined.Movie
                                VideoWorkflowMode.SERIES -> Icons.Outlined.LiveTv
                                VideoWorkflowMode.AUTO_DRACIN -> Icons.Outlined.Bolt
                            }
                            FilterChip(
                                selected = selected,
                                onClick = { onWorkflowModeChange(mode) },
                                leadingIcon = { Icon(modeIcon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text(mode.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.weight(1f),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }

                    // Title / Premise + AI Suggest
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudioSectionHeader(
                            title = if (workflowMode == VideoWorkflowMode.SERIES) "Premis Serial Drama / Film" else "Judul / Topik Video",
                            modifier = Modifier.weight(1f)
                        )
                        AiSuggestButton(
                            isLoading = isSuggesting,
                            onClick = onSuggestTitle,
                            testTag = "suggest_video_title_button"
                        )
                    }
                    OutlinedTextField(
                        value = titleOrBrief,
                        onValueChange = onTitleChange,
                        modifier = Modifier.fillMaxWidth().testTag("video_title_input"),
                        isError = inputError != null,
                        supportingText = inputError?.let { msg -> { Text(msg) } },
                        placeholder = {
                            Text(
                                if (workflowMode == VideoWorkflowMode.SERIES)
                                    "Cth: Kisah dua sahabat yang mendirikan pesantren kecil di tengah ujian zaman..."
                                else
                                    "Tulis topik atau tekan 'Saran AI'..."
                            )
                        },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    )

                    // 3 Angle Ideas / Series / Auto-Dracin controls
                    when (workflowMode) {
                        VideoWorkflowMode.SINGLE -> {
                            OutlinedButton(
                                onClick = onGenerateAngles,
                                enabled = angleIdeasState !is GenUiState.Loading,
                                modifier = Modifier.fillMaxWidth().testTag("generate_angles_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                if (angleIdeasState is GenUiState.Loading) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Outlined.AutoAwesome, null, modifier = Modifier.size(16.dp))
                                }
                                Spacer(Modifier.width(6.dp))
                                Text("Buat 3 Angle Ide + Hook 10 Detik")
                            }
                            when (angleIdeasState) {
                                is GenUiState.Success -> AngleIdeasCard(angleIdeasState.data, onSelectAngle)
                                is GenUiState.Error -> Text(angleIdeasState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                                else -> Unit
                            }
                        }
                        VideoWorkflowMode.SERIES -> {
                            var customEpText by remember(seriesEpisodeCount) {
                                mutableStateOf(seriesEpisodeCount.toString())
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "Jumlah Episode (otomatis bertahap per 10 ep, maks 100):",
                                    style = MaterialTheme.typography.labelMedium
                                )
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    items(listOf(6, 10, 20, 30)) { epCount ->
                                        FilterChip(
                                            selected = seriesEpisodeCount == epCount,
                                            onClick = { onSelectSeriesEpisodes(epCount) },
                                            label = { Text("$epCount Ep") }
                                        )
                                    }
                                    item {
                                        OutlinedTextField(
                                            value = customEpText,
                                            onValueChange = { raw ->
                                                val digits = raw.filter { it.isDigit() }.take(3)
                                                customEpText = digits
                                                digits.toIntOrNull()?.takeIf { it in 1..100 }?.let(onSelectSeriesEpisodes)
                                            },
                                            label = { Text("Bebas") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            modifier = Modifier
                                                .width(92.dp)
                                                .testTag("custom_series_episode_input"),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                    }
                                }
                            }
                        }
                        VideoWorkflowMode.AUTO_DRACIN -> {
                            DracinPipelineCard(
                                selectedDramaGenre = dracinGenre,
                                blockCount = dracinBlockCount,
                                panelsPerBlock = dracinPanelsPerBlock,
                                culturalTheme = dracinCulturalTheme,
                                location = dracinLocation,
                                audience = dracinAudience,
                                mood = dracinMood,
                                onSelectDramaGenre = onSelectDracinGenre,
                                onSelectBlockCount = onSelectDracinBlockCount,
                                onSelectPanelsPerBlock = onSelectDracinPanelsPerBlock,
                                onCulturalThemeChange = onDracinCulturalThemeChange,
                                onLocationChange = onDracinLocationChange,
                                onAudienceChange = onDracinAudienceChange,
                                onMoodChange = onDracinMoodChange
                            )
                        }
                    }

                    // 43 Searchable Niches & Genres with Thumbnail Icons & Active Status
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudioSectionHeader(title = "Pilih Niche / Genre (${filteredGenres.size}/${StudioV2Catalog.videoGenres.size})")
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "✓ ${selectedGenre.icon} ${selectedGenre.name.take(16)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(
                            listOf(
                                "ALL" to "Semua (43)",
                                "DRAMA" to "Drama & Film (19)",
                                "LIFESTYLE" to "Wisata & Gaya (8)",
                                "CORE" to "Umum & Dakwah (16)"
                            )
                        ) { (key, label) ->
                            val isSel = genreGroupFilter == key
                            FilterChip(
                                selected = isSel,
                                onClick = { genreGroupFilter = key },
                                leadingIcon = if (isSel) {
                                    { Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                } else null,
                                label = { Text(label, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }
                    OutlinedTextField(
                        value = genreSearchQuery,
                        onValueChange = onGenreSearchChange,
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        placeholder = { Text("Cari 43 genre (Relaxation, Travel, Food, CEO, Islami...)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("genre_search_input"),
                        shape = RoundedCornerShape(12.dp)
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(filteredGenres, key = { it.id }) { genre ->
                            val selected = genre.id == selectedGenre.id
                            Surface(
                                modifier = Modifier.width(196.dp).clickable { onSelectGenre(genre) },
                                color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(
                                    if (selected) 2.dp else 1.dp,
                                    if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(
                                                    Brush.linearGradient(
                                                        listOf(Color(genre.accentStart), Color(genre.accentEnd))
                                                    )
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(text = genre.icon, style = MaterialTheme.typography.titleMedium)
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = genre.badge,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = genre.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Text(
                                        text = genre.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Format Video (Scrollable with crisp icon thumbnails)
                    StudioSectionHeader(title = "Mode Format Video (Multi-Fungsi)")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(VideoFormat.entries) { fmt ->
                            val selected = fmt == selectedFormat
                            val fmtIcon = when (fmt) {
                                VideoFormat.MOVIE_STORYTELLING -> Icons.Outlined.Movie
                                VideoFormat.DIALOGUE -> Icons.Outlined.RecordVoiceOver
                                VideoFormat.CAROUSEL_MOTION -> Icons.Outlined.ViewCarousel
                            }
                            Surface(
                                modifier = Modifier
                                    .width(188.dp)
                                    .clickable { onSelectFormat(fmt) }
                                    .testTag("video_format_${fmt.name.lowercase()}"),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(
                                    if (selected) 1.5.dp else 1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(
                                                if (selected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.secondaryContainer
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = fmtIcon,
                                            contentDescription = null,
                                            tint = if (selected) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(fmt.label, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(fmt.shortDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }

                    // v2.13.0 Global Production Prompt Controls placed BEFORE Target Durasi so AI & UI share the locked duration
                    GlobalProductionDefaultsCard(
                        defaultDurationSec = defaultSceneDurationSec,
                        defaultOptions = defaultSceneOptions,
                        hasStoryboard = storyboardState is GenUiState.Success,
                        onSelectDuration = onSelectDefaultSceneDuration,
                        onApplyDurationAll = onApplyDefaultDurationAll,
                        onUpdateOptions = onUpdateDefaultSceneOptions,
                        onApplyOptionsAll = onApplyDefaultOptionsAll
                    )

                    // Target Duration (1–30 Menit) dynamically synced to locked per-scene duration
                    val safeSceneDur = defaultSceneDurationSec.coerceIn(1, 120)
                    val activePresetScenes = ((selectedDuration.minutes * 60) + safeSceneDur - 1) / safeSceneDur
                    val calcScenes = customEpisodeDurationSec?.let { ((it + safeSceneDur - 1) / safeSceneDur).coerceIn(1, 48) }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudioSectionHeader(title = "Target Durasi (× 4 Shot/Adegan)")
                        Surface(color = MaterialTheme.colorScheme.primary, shape = RoundedCornerShape(50)) {
                            Text(
                                text = if (calcScenes != null) "✓ ${customEpisodeDurationSec}s • $calcScenes Sc" else "✓ ${selectedDuration.label} • $activePresetScenes Sc",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(StudioV2Catalog.durationOptions, key = { it.minutes }) { opt ->
                            val selected = customEpisodeDurationSec == null && opt.minutes == selectedDuration.minutes
                            val exactScenes = ((opt.minutes * 60) + safeSceneDur - 1) / safeSceneDur
                            Surface(
                                modifier = Modifier.width(152.dp).clickable {
                                    onCustomEpisodeDurationChange(null)
                                    onSelectDuration(opt.copy(sceneCount = exactScenes))
                                },
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    if (selected) 2.dp else 1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Icon(
                                                if (selected) Icons.Outlined.Check else Icons.Outlined.Schedule,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(opt.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        }
                                        if (selected) {
                                            Text("ON", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                    Text(opt.tag, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                    Text("$exactScenes Sc × ${safeSceneDur}s", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }

                    // v2.12.0 Custom Free-Input Episode Duration + Ide AI (auto scene calculation from locked default)
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Durasi Bebas per Episode (detik)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                FilterChip(
                                    selected = customEpisodeDurationSec == null,
                                    onClick = { onCustomEpisodeDurationChange(null) },
                                    label = { Text("Pakai Preset", style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = customEpisodeDurationSec?.toString().orEmpty(),
                                    onValueChange = { raw ->
                                        val digits = raw.filter { it.isDigit() }.take(3)
                                        onCustomEpisodeDurationChange(digits.toIntOrNull()?.coerceIn(10, 600))
                                    },
                                    placeholder = { Text("Contoh: 50 atau 100") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f).testTag("custom_episode_duration_input"),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                OutlinedButton(
                                    onClick = {
                                        val smartSec = when (selectedFormat) {
                                            VideoFormat.CAROUSEL_MOTION -> 50
                                            VideoFormat.MOVIE_STORYTELLING -> 100
                                            VideoFormat.DIALOGUE -> 60
                                        }
                                        onCustomEpisodeDurationChange(smartSec)
                                        onShowMessage("Ide AI: $smartSec dtk (${((smartSec + safeSceneDur - 1) / safeSceneDur)} scene × $safeSceneDur dtk)!")
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.height(52.dp)
                                ) {
                                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Ide AI", maxLines = 1)
                                }
                            }
                            Text(
                                text = if (calcScenes != null) {
                                    "✓ Terkunci: $customEpisodeDurationSec dtk ÷ $safeSceneDur dtk/scene = $calcScenes scene otomatis (dialog disesuaikan)."
                                } else {
                                    "Opsional: ketik angka bebas (mis. 50 atau 100 dtk). Default scene tetap dikunci $safeSceneDur dtk."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (calcScenes != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // 16 Visual Styles with Icon Thumbnails, Descriptions & ON Status
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudioSectionHeader(title = "Gaya Visual (16 Pilihan)")
                        Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = RoundedCornerShape(50)) {
                            Text(
                                text = "✓ ${selectedVisualStyle.icon} ${selectedVisualStyle.name.take(15)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(StudioV2Catalog.visualStyles16, key = { it.id }) { style ->
                            val selected = style.id == selectedVisualStyle.id
                            Surface(
                                modifier = Modifier.width(214.dp).clickable { onSelectVisualStyle(style) },
                                color = if (selected) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(
                                    if (selected) 2.dp else 1.dp,
                                    if (selected) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(
                                                    Brush.linearGradient(
                                                        listOf(Color(style.accentStart), Color(style.accentEnd))
                                                    )
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(text = style.icon, style = MaterialTheme.typography.titleMedium)
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            if (selected) {
                                                Text(
                                                    text = "✓ AKTIF",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.tertiary
                                                )
                                            }
                                            Text(
                                                text = style.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Text(
                                        text = style.shortDesc.ifBlank { style.promptSuffix },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Aspect Ratio with crisp ON checkmark
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(StudioCatalog.aspectRatios) { (ratio, label) ->
                            val active = ratio == aspectRatio
                            FilterChip(
                                selected = active,
                                onClick = { onSelectRatio(ratio) },
                                leadingIcon = if (active) {
                                    { Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                } else null,
                                label = { Text("$ratio ${label.substringBefore(" ")}", fontWeight = if (active) FontWeight.Bold else FontWeight.Normal) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }

                    StudioSectionHeader(title = "Engine Gambar (Aktif: ${imageEngine.shortLabel})")
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ImageEngineBackend.entries.forEach { eng ->
                            val active = eng == imageEngine
                            val engIcon = when {
                                active -> Icons.Outlined.Check
                                eng == ImageEngineBackend.CLOUDFLARE_WORKER -> Icons.Outlined.Bolt
                                eng == ImageEngineBackend.GEMINI_API -> Icons.Outlined.AutoAwesome
                                else -> Icons.AutoMirrored.Outlined.OpenInNew
                            }
                            FilterChip(
                                selected = active,
                                onClick = { onSelectImageEngine(eng) },
                                leadingIcon = { Icon(engIcon, contentDescription = null, modifier = Modifier.size(15.dp)) },
                                label = { Text(eng.shortLabel, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Character DNA Lock Studio + Turnaround Sheet
                    CharacterDnaCard(
                        modestyMode = modestyMode,
                        characters = characterDnaList,
                        onAddCharacter = onAddCharacterDna,
                        onRemoveCharacter = onRemoveCharacterDna,
                        onOpenTurnaround = { turnaroundTarget = it }
                    )

                    // (GlobalProductionDefaultsCard moved above Target Durasi in v2.13.0)

                    when (workflowMode) {
                        VideoWorkflowMode.SERIES -> {
                            PrimaryGenerateButton(
                                label = "Buat Series Bible ($seriesEpisodeCount Episode)",
                                isLoading = seriesBibleState is GenUiState.Loading,
                                onClick = onGenerateSeriesBible,
                                testTag = "generate_series_bible_button",
                                icon = Icons.Outlined.Movie
                            )
                        }
                        VideoWorkflowMode.AUTO_DRACIN -> {
                            PrimaryGenerateButton(
                                label = "⚡ Full Auto Pipeline ($dracinBlockCount Blok × $dracinPanelsPerBlock Panel)",
                                isLoading = storyboardState is GenUiState.Loading,
                                onClick = onGenerateDracinFullAuto,
                                testTag = "generate_dracin_button",
                                icon = Icons.Outlined.AutoAwesome
                            )
                        }
                        VideoWorkflowMode.SINGLE -> {
                            PrimaryGenerateButton(
                                label = "Generate Naskah + 4 Shot/Adegan (${selectedDuration.label})",
                                isLoading = storyboardState is GenUiState.Loading,
                                onClick = { onGenerateStoryboard(null, null) },
                                testTag = "generate_storyboard_button",
                                icon = Icons.Outlined.Movie
                            )
                        }
                    }
                }
            }
        }

        // Series Bible output
        if (workflowMode == VideoWorkflowMode.SERIES) {
            when (seriesBibleState) {
                GenUiState.Loading -> item {
                    StudioLoadingCard(
                        storyboardProgress.ifBlank {
                            "Merancang Series Bible, karakter tetap & alur $seriesEpisodeCount episode..."
                        }
                    )
                }
                is GenUiState.Error -> item { StudioErrorCard(seriesBibleState.message, onGenerateSeriesBible) }
                is GenUiState.Success -> item {
                    SeriesBibleCard(
                        bible = seriesBibleState.data,
                        onGenerateEpisode = { epBrief, epNum -> onGenerateStoryboard(epBrief, epNum) }
                    )
                }
                GenUiState.Idle -> Unit
            }
        }

        // Storyboard Results
        when (storyboardState) {
            GenUiState.Idle -> {
                item {
                    StudioEmptyStateCard(
                        icon = Icons.Outlined.Movie,
                        title = "Siap memproduksi film & video AI",
                        description = "Pilih durasi (1–30 menit), gaya visual & engine gambar (Cloudflare FLUX.1, Gemini API, atau Google Flow), lalu tekan Generate."
                    )
                }
            }

            GenUiState.Loading -> {
                item {
                    StudioLoadingCard(
                        message = storyboardProgress.ifBlank {
                            "Menyusun ${selectedDuration.sceneCount} scene × 4 visual shot (${selectedVisualStyle.name})..."
                        }
                    )
                }
            }

            is GenUiState.Error -> {
                item {
                    StudioErrorCard(
                        message = storyboardState.message,
                        onRetry = { onGenerateStoryboard(null, null) }
                    )
                }
            }

            is GenUiState.Success -> {
                val sb = storyboardState.data
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${if (sb.episodeNumber != null) "EP ${sb.episodeNumber} • " else ""}${sb.genre.uppercase()} • ${sb.durationLabel} • ${sb.scenes.size} SCENE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    onClick = { editingTitle = !editingTitle },
                                    color = Color(0x28FFFFFF),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.Edit, null, tint = Color(0xFFFBF8F1), modifier = Modifier.size(12.dp))
                                        Spacer(Modifier.width(3.dp))
                                        Text(if (editingTitle) "Selesai" else "Edit Judul", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFBF8F1))
                                    }
                                }
                            }
                            if (editingTitle) {
                                OutlinedTextField(
                                    value = sb.title,
                                    onValueChange = onUpdateStoryboardTitle,
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                                    )
                                )
                            } else {
                                Text(sb.title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onPrimary)
                            }
                            Text(sb.synopsis, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f))
                            // Prompt Language Toggle ID / EN
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Prompt:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f))
                                listOf("EN", "ID").forEach { code ->
                                    Surface(
                                        onClick = { onSelectPromptLangMode(code) },
                                        color = if (promptLangMode == code) MaterialTheme.colorScheme.secondaryContainer else Color(0x22FFFFFF),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = code,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (promptLangMode == code) MaterialTheme.colorScheme.onSecondaryContainer else Color(0xFFFBF8F1),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        copyTextToClipboard(
                                            context,
                                            sb.title,
                                            sb.formatForCopy(modestyMode, selectedVisualStyle.promptSuffix, characterDnaList)
                                        )
                                        onShowMessage("Paket prompt lengkap disalin.")
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.35f))
                                ) {
                                    Icon(Icons.Outlined.ContentCopy, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Salin", color = MaterialTheme.colorScheme.onPrimary)
                                }
                                OutlinedButton(
                                    onClick = { onSaveStoryboard(sb) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondaryContainer)
                                ) {
                                    Icon(Icons.Outlined.BookmarkAdd, null, tint = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Simpan", color = MaterialTheme.colorScheme.secondaryContainer)
                                }
                            }
                            OutlinedButton(
                                onClick = onSaveProjectToDrive,
                                modifier = Modifier.fillMaxWidth().testTag("save_full_project_drive_button"),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f))
                            ) {
                                Icon(Icons.Outlined.Download, null, tint = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Simpan Proyek Penuh ke Google Drive (Bisa Diedit Lagi)", color = MaterialTheme.colorScheme.secondaryContainer, maxLines = 1)
                            }
                        }
                    }
                }

                // Auto-Dracin Concept & Blok A-F Summary Card
                sb.dracinConcept?.let { dc ->
                    item {
                        DracinConceptCard(
                            concept = dc,
                            onOpenFlow = { prompt -> openPromptInGoogleFlow(context, "Poster 9:16", prompt, onShowMessage) },
                            onShowMessage = onShowMessage
                        )
                    }
                }

                // v2.8.0 Episode Production Prompt Pack (Hero + Thumbnail + Voice Direction + Master Copy All)
                item {
                    EpisodePromptPackCard(
                        storyboard = sb,
                        modestyMode = modestyMode,
                        visualStyle = selectedVisualStyle,
                        characterDna = characterDnaList,
                        defaultVoiceOverOn = defaultSceneOptions.voiceOver,
                        onCopy = { txt, msg ->
                            copyTextToClipboard(context, sb.title, txt)
                            onShowMessage(msg)
                        },
                        onOpenFlow = { prompt -> openPromptInGoogleFlow(context, "Flow ${sb.title}", prompt, onShowMessage) },
                        onSendVoiceTab = onSendFullNarasiToVoice
                    )
                }

                // v2.11.0 Hollywood Theatrical Poster Studio + User Photo Picker
                item {
                    HollywoodPosterStudioCard(
                        storyboard = sb,
                        modestyMode = modestyMode,
                        visualStyle = selectedVisualStyle,
                        defaultDirectorCredit = brandDirectorName,
                        onCopy = { txt, msg ->
                            copyTextToClipboard(context, "Poster ${sb.title}", txt)
                            onShowMessage(msg)
                        },
                        onOpenFlow = { prompt -> openPromptInGoogleFlow(context, "Poster ${sb.title}", prompt, onShowMessage) }
                    )
                }

                // Full Narasi (TTS Ready) Card
                item {
                    FullNarasiTtsCard(
                        narrationText = sb.buildFullNarrationText(),
                        onSendToVoiceTab = onSendFullNarasiToVoice,
                        onShowMessage = onShowMessage
                    )
                }

                // SEO & Thumbnail YouTube Pack
                sb.seoPack?.let { seo ->
                    item {
                        SeoPackCard(
                            seo = seo,
                            onSelectTitle = onTitleChange,
                            onShowMessage = onShowMessage
                        )
                    }
                }

                // Batch Auto-Generator Queue with RPM Timer
                item {
                    BatchQueueCard(
                        imageEngine = imageEngine,
                        batchFilter = batchFilter,
                        cooldownSec = batchCooldownSec,
                        isRunning = isBatchRunning,
                        statusText = batchStatusText,
                        onSelectFilter = onSelectBatchFilter,
                        onSelectCooldown = onSelectBatchCooldown,
                        onStart = { onStartBatch(sb, voiceOutputDir) },
                        onStop = onStopBatch
                    )
                }

                // Mode C Preview
                if (studioMode == StudioMode.MODE_C_MOTION) {
                    item {
                        MotionReelPreviewCard(
                            storyboard = sb,
                            sceneImages = sceneImages,
                            sceneAudios = sceneAudios
                        )
                    }
                }

                // v2.12.0 Pintasan Adegan Bar (Collapse / Expand All / Jump Dropdown)
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Pintasan Adegan (${sb.scenes.size} Total) • Aktif: Scene $activeSceneNum",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    OutlinedButton(
                                        onClick = { sceneJumpMenuOpen = true },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("Lompat: Scene $activeSceneNum ▾", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                    }
                                    DropdownMenu(
                                        expanded = sceneJumpMenuOpen,
                                        onDismissRequest = { sceneJumpMenuOpen = false }
                                    ) {
                                        sb.scenes.forEach { s ->
                                            DropdownMenuItem(
                                                text = { Text("Scene ${s.sceneNumber} (${s.durationSec} dtk): ${s.speaker}", maxLines = 1) },
                                                onClick = {
                                                    activeSceneNum = s.sceneNumber
                                                    expandAllScenes = false
                                                    sceneJumpMenuOpen = false
                                                }
                                            )
                                        }
                                    }
                                }
                                OutlinedButton(onClick = { expandAllScenes = false }, shape = RoundedCornerShape(10.dp)) {
                                    Text("Lipat", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                }
                                OutlinedButton(onClick = { expandAllScenes = true }, shape = RoundedCornerShape(10.dp)) {
                                    Text("Buka Semua", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                }
                            }
                        }
                    }
                }

                itemsIndexed(sb.scenes, key = { _, s -> s.sceneNumber }) { sIdx, scene ->
                    val flowMasterPrompt = remember(scene, sb, modestyMode, selectedVisualStyle, characterDnaList) {
                        sb.buildFlowMasterPromptForScene(scene, modestyMode, selectedVisualStyle.promptSuffix, characterDnaList)
                    }
                    val isExpanded = expandAllScenes || activeSceneNum == scene.sceneNumber
                    val prevSceneNum = sb.scenes.getOrNull(sIdx - 1)?.sceneNumber
                    val nextSceneNum = sb.scenes.getOrNull(sIdx + 1)?.sceneNumber
                    VideoSceneCard(
                        scene = scene,
                        isExpanded = isExpanded,
                        onToggleExpand = {
                            expandAllScenes = false
                            activeSceneNum = if (activeSceneNum == scene.sceneNumber) -1 else scene.sceneNumber
                        },
                        prevSceneNum = prevSceneNum,
                        nextSceneNum = nextSceneNum,
                        onJumpScene = { target ->
                            expandAllScenes = false
                            activeSceneNum = target
                        },
                        studioMode = studioMode,
                        imageEngine = imageEngine,
                        promptLangMode = promptLangMode,
                        flowMasterPrompt = flowMasterPrompt,
                        imageState = sceneImages[scene.sceneNumber] ?: GenUiState.Idle,
                        audioState = sceneAudios[scene.sceneNumber] ?: GenUiState.Idle,
                        onUpdateDuration = { sec -> onUpdateSceneDuration(scene.sceneNumber, sec) },
                        onUpdateOptions = { fn -> onUpdateSceneOptions(scene.sceneNumber, fn) },
                        onUpdateOverlayText = { txt -> onUpdateSceneOverlayText(scene.sceneNumber, txt) },
                        onGenerateImage = { promptOverride -> onGenerateSceneImage(scene, promptOverride) },
                        onGenerateAudio = { onGenerateSceneAudio(scene, voiceOutputDir) },
                        onUpdateDialogueVoice = { lineIdx, newVoice -> onUpdateDialogueVoice(scene.sceneNumber, lineIdx, newVoice) },
                        onZoomImage = { bmp -> zoomTarget = "Scene ${scene.sceneNumber}" to bmp },
                        onEditPrompt = { editPromptTarget = scene },
                        onDownloadImage = { bmp ->
                            val ok = saveBitmapToGallery(context, bmp, "${sb.title}_sc${scene.sceneNumber}")
                            onShowMessage(if (ok) "Scene ${scene.sceneNumber} disimpan ke Galeri!" else "Gagal menyimpan gambar.")
                        },
                        onCopyPrompt = { text, msg ->
                            copyTextToClipboard(context, "Scene ${scene.sceneNumber}", text)
                            onShowMessage(msg)
                        },
                        onOpenFlow = { prompt -> openPromptInGoogleFlow(context, "Flow Scene ${scene.sceneNumber}", prompt, onShowMessage) }
                    )
                }
            }
        }

        item {
            DiagnosticLogCard(
                logs = diagnosticLogs,
                onClear = onClearLogs,
                onCopyAll = { txt ->
                    copyTextToClipboard(context, "System Log", txt)
                    onShowMessage("Log diagnostik disalin.")
                }
            )
        }
    }

    turnaroundTarget?.let { ch ->
        TurnaroundSheetDialog(
            character = ch,
            modestyMode = modestyMode,
            visualStyle = selectedVisualStyle,
            sheetImageState = turnaroundImages[ch.id] ?: GenUiState.Idle,
            onRenderSheet = { prompt -> onRenderTurnaroundSheet(ch.id, prompt) },
            onOpenFlow = { prompt -> openPromptInGoogleFlow(context, "Turnaround ${ch.name}", prompt, onShowMessage) },
            onShowMessage = onShowMessage,
            onDismiss = { turnaroundTarget = null }
        )
    }

    zoomTarget?.let { (label, bmp) ->
        ImageZoomDialog(
            bitmap = bmp,
            title = label,
            onDownload = {
                val ok = saveBitmapToGallery(context, bmp, label)
                onShowMessage(if (ok) "Gambar disimpan ke Galeri!" else "Gagal menyimpan gambar.")
            },
            onDismiss = { zoomTarget = null }
        )
    }

    editPromptTarget?.let { scene ->
        PromptEditDialog(
            initialPrompt = scene.imagePromptEn,
            title = "Edit Prompt Scene ${scene.sceneNumber}",
            onApplyAndRegenerate = { updatedPrompt ->
                editPromptTarget = null
                onGenerateSceneImage(scene, updatedPrompt)
            },
            onDismiss = { editPromptTarget = null }
        )
    }
}

@Composable
private fun VideoSceneCard(
    scene: VideoScene,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    prevSceneNum: Int?,
    nextSceneNum: Int?,
    onJumpScene: (Int) -> Unit,
    studioMode: StudioMode,
    imageEngine: ImageEngineBackend,
    promptLangMode: String,
    flowMasterPrompt: String,
    imageState: GenUiState<Bitmap>,
    audioState: GenUiState<GeneratedVoiceOver>,
    onUpdateDuration: (Int) -> Unit,
    onUpdateOptions: ((ScenePromptOptions) -> ScenePromptOptions) -> Unit,
    onUpdateOverlayText: (String) -> Unit,
    onGenerateImage: (String?) -> Unit,
    onGenerateAudio: () -> Unit,
    onUpdateDialogueVoice: (Int, String) -> Unit,
    onZoomImage: (Bitmap) -> Unit,
    onEditPrompt: () -> Unit,
    onDownloadImage: (Bitmap) -> Unit,
    onCopyPrompt: (String, String) -> Unit,
    onOpenFlow: (String) -> Unit
) {
    var isPlayingAudio by remember { mutableStateOf(false) }
    var activePlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var selectedShotTab by remember { mutableIntStateOf(0) } // 0 = All, 1..4 = specific shot

    DisposableEffect(Unit) {
        onDispose { runCatching { activePlayer?.release() } }
    }

    val audioStatusBadge = if (audioState is GenUiState.Success) "VO ✓" else "VO -"
    val imgStatusBadge = if (imageState is GenUiState.Success) "IMG ✓" else "IMG -"

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = if (isExpanded) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(
            if (isExpanded) 1.4.dp else 0.9.dp,
            if (isExpanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().clickable { onToggleExpand() },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    StudioPillBadge(text = "SC ${scene.sceneNumber} • ${scene.durationSec} dtk")
                    Text(
                        text = "$imgStatusBadge | $audioStatusBadge",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                Surface(
                    color = if (isExpanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = if (isExpanded) "▲ Tutup" else "▼ Buka",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isExpanded) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (!isExpanded) {
                Text(
                    text = "${scene.speaker}: ${scene.dialogue}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable { onToggleExpand() }
                )
            } else {
            StudioPillBadge(
                text = if (scene.dialogueLines.size > 1) "${scene.dialogueLines.size} Suara Dialog" else "${scene.speaker} (${scene.suggestedVoiceId})",
                isAccent = true
            )

            // v2.8.0 Per-Scene Duration (5/8/10/custom) & ON/OFF Toggle Chips
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SceneDurationSelectorRow(
                        durationSec = scene.durationSec,
                        onSelectDuration = onUpdateDuration,
                        label = "Durasi Scene ${scene.sceneNumber}"
                    )
                    SceneToggleChipsGrid(
                        options = scene.options,
                        onUpdateOptions = onUpdateOptions
                    )
                    if (scene.options.overlayText) {
                        OutlinedTextField(
                            value = scene.overlayTextContent,
                            onValueChange = onUpdateOverlayText,
                            label = { Text("Teks Overlay Scene (opsional)") },
                            placeholder = { Text("Kosong = otomatis dari dialog") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                }
            }

            if (scene.dialogueLines.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    scene.dialogueLines.forEachIndexed { lineIdx, line ->
                        var voiceMenuOpen by remember { mutableStateOf(false) }
                        val currentPersona = StudioCatalog.voicePersonas.firstOrNull { it.id == line.voiceId }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = line.speaker,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Box {
                                        Surface(
                                            onClick = { voiceMenuOpen = true },
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = "🎙 ${currentPersona?.name ?: line.voiceId} (${currentPersona?.gender?.label ?: ""}) ▾",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = voiceMenuOpen,
                                            onDismissRequest = { voiceMenuOpen = false }
                                        ) {
                                            StudioCatalog.voicePersonas.forEach { persona ->
                                                DropdownMenuItem(
                                                    text = { Text("${persona.name} (${persona.gender.label})") },
                                                    onClick = {
                                                        voiceMenuOpen = false
                                                        onUpdateDialogueVoice(lineIdx, persona.id)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                                Text("\"${line.text}\"", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            } else {
                Text("\"${scene.dialogue}\"", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            }

            when (imageState) {
                is GenUiState.Loading -> {
                    Surface(modifier = Modifier.fillMaxWidth().height(140.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(14.dp)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.5.dp)
                            Spacer(Modifier.height(8.dp))
                            Text("Membuat gambar (${imageEngine.shortLabel})...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                is GenUiState.Success -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Image(
                            bitmap = imageState.data.asImageBitmap(),
                            contentDescription = "Visual Scene ${scene.sceneNumber}",
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 10f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onZoomImage(imageState.data) },
                            contentScale = ContentScale.Crop
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = { onZoomImage(imageState.data) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)) {
                                Icon(Icons.Outlined.ZoomIn, null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("Zoom", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                            OutlinedButton(onClick = onEditPrompt, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)) {
                                Icon(Icons.Outlined.Edit, null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("Edit", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                            OutlinedButton(onClick = { onGenerateImage(null) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)) {
                                Icon(Icons.Outlined.Refresh, null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("Ulang", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                            OutlinedButton(onClick = { onDownloadImage(imageState.data) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)) {
                                Icon(Icons.Outlined.Download, null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("Simpan", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                        }
                    }
                }
                is GenUiState.Error -> StudioErrorCard(message = imageState.message, onRetry = { onGenerateImage(null) })
                GenUiState.Idle -> Unit
            }

            // ID/EN Prompt display card
            val displayPrompt = if (promptLangMode == "ID" && scene.imagePromptId.isNotBlank()) scene.imagePromptId else scene.imagePromptEn
            val displayLabel = if (promptLangMode == "ID" && scene.imagePromptId.isNotBlank()) "IMAGE PROMPT (ID)" else "IMAGE PROMPT (EN)"
            Surface(modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(12.dp)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(displayLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Edit", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.clickable { onEditPrompt() }.padding(4.dp))
                            Text("Salin", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable { onCopyPrompt(displayPrompt, "Prompt disalin.") }.padding(4.dp))
                        }
                    }
                    Text(displayPrompt, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace))
                }
            }

            // 4 Visual Shots with Semua Shot / Shot 1–4 tabs
            if (scene.shots.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = selectedShotTab == 0,
                            onClick = { selectedShotTab = 0 },
                            label = { Text("Semua (${scene.shots.size})", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                    items(scene.shots, key = { it.shotNumber }) { sh ->
                        FilterChip(
                            selected = selectedShotTab == sh.shotNumber,
                            onClick = { selectedShotTab = sh.shotNumber },
                            label = { Text("Shot ${sh.shotNumber}", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
            val visibleShots = if (selectedShotTab == 0) scene.shots else scene.shots.filter { it.shotNumber == selectedShotTab }
            SceneShotStrip(
                sceneNumber = scene.sceneNumber,
                shots = visibleShots,
                onCopyPrompt = onCopyPrompt,
                onGenerateFromShot = { p -> onGenerateImage(p) },
                onOpenInFlow = onOpenFlow
            )

            // v2.8.0 All-in-One Complete Google Flow Video Master Prompt
            FlowMasterPromptCard(
                sceneNumber = scene.sceneNumber,
                durationSec = scene.durationSec,
                masterPrompt = flowMasterPrompt,
                onCopy = onCopyPrompt,
                onOpenFlow = onOpenFlow
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        if (audioState is GenUiState.Success) {
                            runCatching {
                                if (isPlayingAudio) {
                                    activePlayer?.pause()
                                    isPlayingAudio = false
                                } else {
                                    activePlayer?.release()
                                    val mp = MediaPlayer().apply {
                                        setDataSource(audioState.data.filePath)
                                        prepare()
                                        setOnCompletionListener { isPlayingAudio = false }
                                        start()
                                    }
                                    activePlayer = mp
                                    isPlayingAudio = true
                                }
                            }
                        } else {
                            onGenerateAudio()
                        }
                    },
                    enabled = audioState !is GenUiState.Loading,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (audioState is GenUiState.Loading) {
                        CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(
                            if (audioState is GenUiState.Success) {
                                if (isPlayingAudio) Icons.Outlined.Pause else Icons.Outlined.PlayArrow
                            } else Icons.Outlined.RecordVoiceOver,
                            contentDescription = "Audio Scene",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(Modifier.width(5.dp))
                    Text(
                        when {
                            audioState is GenUiState.Loading -> "Merekam..."
                            audioState is GenUiState.Success && isPlayingAudio -> "Jeda"
                            audioState is GenUiState.Success -> "Putar"
                            else -> "Audio"
                        },
                        maxLines = 1
                    )
                }

                if (imageEngine == ImageEngineBackend.GOOGLE_FLOW) {
                    OutlinedButton(
                        onClick = { onOpenFlow(flowMasterPrompt) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.OpenInNew, null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Buka Flow", maxLines = 1)
                    }
                } else if (studioMode != StudioMode.MODE_A_FREE) {
                    OutlinedButton(
                        onClick = { onGenerateImage(null) },
                        enabled = imageState !is GenUiState.Loading,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.Image, null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(imageEngine.shortLabel, maxLines = 1)
                    }
                }
            }
            if (audioState is GenUiState.Error) {
                Text(audioState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            // Prev / Next Scene Quick Jump Buttons
            if (prevSceneNum != null || nextSceneNum != null) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (prevSceneNum != null) {
                        OutlinedButton(onClick = { onJumpScene(prevSceneNum) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) {
                            Text("⏮ Scene $prevSceneNum", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    }
                    if (nextSceneNum != null) {
                        OutlinedButton(onClick = { onJumpScene(nextSceneNum) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) {
                            Text("Scene $nextSceneNum ⏭", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    }
                }
            }
            } // end isExpanded
        }
    }
}

@Composable
private fun MotionReelPreviewCard(
    storyboard: GeneratedStoryboard,
    sceneImages: Map<Int, GenUiState<Bitmap>>,
    sceneAudios: Map<Int, GenUiState<GeneratedVoiceOver>>
) {
    var playing by remember { mutableStateOf(false) }
    var activeIndex by remember { mutableIntStateOf(0) }
    val currentScene = storyboard.scenes.getOrNull(activeIndex) ?: storyboard.scenes.firstOrNull()
    val scale by animateFloatAsState(
        targetValue = if (playing) 1.1f else 1.0f,
        animationSpec = tween(durationMillis = (currentScene?.durationSec ?: 4) * 1000, easing = LinearEasing),
        label = "kenBurns"
    )

    LaunchedEffect(playing, activeIndex) {
        if (!playing || storyboard.scenes.isEmpty()) return@LaunchedEffect
        val scene = storyboard.scenes[activeIndex]
        val audioState = sceneAudios[scene.sceneNumber]
        val mp = if (audioState is GenUiState.Success) {
            runCatching {
                MediaPlayer().apply {
                    setDataSource(audioState.data.filePath)
                    prepare()
                    start()
                }
            }.getOrNull()
        } else null
        try {
            delay((scene.durationSec.coerceAtLeast(3)) * 1000L)
            activeIndex = (activeIndex + 1) % storyboard.scenes.size
        } finally {
            runCatching { mp?.stop(); mp?.release() }
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                StudioPillBadge(text = "Opsi C • Pratinjau Motion", isAccent = true)
                Text("Scene ${activeIndex + 1}/${storyboard.scenes.size}", style = MaterialTheme.typography.labelSmall)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF06291F), Color(0xFF0E4A38), Color(0xFF4B3719))))
            ) {
                val imgState = currentScene?.let { sceneImages[it.sceneNumber] }
                if (imgState is GenUiState.Success) {
                    Image(
                        bitmap = imgState.data.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().graphicsLayer(scaleX = scale, scaleY = scale)
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color(0x22000000), Color(0xCC06291F))))
                        .padding(14.dp)
                ) {
                    if (currentScene != null) {
                        Column(modifier = Modifier.align(Alignment.BottomStart), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(currentScene.speaker, style = MaterialTheme.typography.labelSmall, color = Color(0xFFF6DFAB), fontWeight = FontWeight.Bold)
                            Text(currentScene.dialogue, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFFBF8F1), maxLines = 3, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            OutlinedButton(onClick = { playing = !playing }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                Icon(if (playing) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (playing) "Hentikan Motion" else "Putar Motion")
            }
            Text("Tip: untuk render file video .webm lengkap, gunakan versi Web Statis.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
