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
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.GeneratedStoryboard
import com.example.data.GeneratedVoiceOver
import com.example.data.ModestyMode
import com.example.data.StudioCatalog
import com.example.data.StudioMode
import com.example.data.StudioV2Catalog
import com.example.data.VideoFormat
import com.example.data.VideoGenre
import com.example.data.VideoScene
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
    selectedGenre: VideoGenre,
    selectedFormat: VideoFormat,
    sceneCount: Int,
    aspectRatio: String,
    studioMode: StudioMode,
    modestyMode: ModestyMode,
    isSuggesting: Boolean,
    storyboardState: GenUiState<GeneratedStoryboard>,
    sceneImages: Map<Int, GenUiState<Bitmap>>,
    sceneAudios: Map<Int, GenUiState<GeneratedVoiceOver>>,
    onTitleChange: (String) -> Unit,
    onSelectGenre: (VideoGenre) -> Unit,
    onSelectFormat: (VideoFormat) -> Unit,
    onSelectSceneCount: (Int) -> Unit,
    onSelectRatio: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onSuggestTitle: () -> Unit,
    onGenerateStoryboard: () -> Unit,
    onGenerateSceneImage: (VideoScene) -> Unit,
    onGenerateSceneAudio: (VideoScene, File) -> Unit,
    onSaveStoryboard: (GeneratedStoryboard) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val voiceOutputDir = remember(context) { File(context.cacheDir, "voiceovers") }

    LaunchedEffect(storyboardState) {
        if (storyboardState is GenUiState.Loading || storyboardState is GenUiState.Success || storyboardState is GenUiState.Error) {
            listState.animateScrollToItem(2)
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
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
                                text = "${studioMode.code} • ${modestyMode.shortLabel}",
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
                                    Text("Mode", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFBF8F1))
                                }
                            }
                        }
                        Text(
                            text = "Video Bergerak &\nStoryboard Dialog",
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color(0xFFFBF8F1)
                        )
                        Text(
                            text = "12 genre, dialog multi-suara, prompt & gambar per scene, plus pratinjau motion video.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFE7E2D5)
                        )
                    }
                }
            }
        }

        // Composer card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudioSectionHeader(
                            title = "Judul / Premis Video",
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("video_title_input"),
                        isError = inputError != null,
                        supportingText = inputError?.let { msg -> { Text(msg) } },
                        placeholder = { Text("Tulis judul atau tekan 'Saran AI' untuk ide otomatis...") },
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

                    StudioSectionHeader(title = "Format Video")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VideoFormat.entries.forEach { fmt ->
                            val selected = fmt == selectedFormat
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onSelectFormat(fmt) },
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    if (selected) 1.5.dp else 1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(fmt.label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                    Text(fmt.shortDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }

                    StudioSectionHeader(title = "Pilih Genre / Niche (${StudioV2Catalog.videoGenres.size})")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(StudioV2Catalog.videoGenres, key = { it.id }) { genre ->
                            val selected = genre.id == selectedGenre.id
                            Surface(
                                modifier = Modifier
                                    .width(172.dp)
                                    .clickable { onSelectGenre(genre) },
                                color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    if (selected) 1.5.dp else 1.dp,
                                    if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = genre.badge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = genre.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Scene:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        listOf(3, 5, 7).forEach { count ->
                            FilterChip(
                                selected = sceneCount == count,
                                onClick = { onSelectSceneCount(count) },
                                label = { Text("$count Scene") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(StudioCatalog.aspectRatios) { (ratio, label) ->
                            FilterChip(
                                selected = ratio == aspectRatio,
                                onClick = { onSelectRatio(ratio) },
                                label = { Text("$ratio ${label.substringBefore(" ")}") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            )
                        }
                    }

                    PrimaryGenerateButton(
                        label = "Buat Storyboard & Prompt Scene",
                        isLoading = storyboardState is GenUiState.Loading,
                        onClick = onGenerateStoryboard,
                        testTag = "generate_storyboard_button",
                        icon = Icons.Outlined.Movie
                    )
                }
            }
        }

        // Storyboard Results
        when (storyboardState) {
            GenUiState.Idle -> {
                item {
                    StudioEmptyStateCard(
                        icon = Icons.Outlined.Movie,
                        title = "Storyboard video siap dirancang",
                        description = "Pilih genre & format (Berdialog atau Carousel), lalu tekan 'Buat Storyboard & Prompt Scene'. Gunakan Mode B untuk generate gambar AI per scene atau Mode C untuk pratinjau animasi."
                    )
                }
            }

            GenUiState.Loading -> {
                item {
                    StudioLoadingCard(
                        message = "Menyusun $sceneCount scene ${selectedFormat.label} (${selectedGenre.name})..."
                    )
                }
            }

            is GenUiState.Error -> {
                item {
                    StudioErrorCard(
                        message = storyboardState.message,
                        onRetry = onGenerateStoryboard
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
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${sb.genre.uppercase()} • ${sb.formatLabel.uppercase()} • ${sb.aspectRatio}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondaryContainer
                            )
                            Text(sb.title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onPrimary)
                            Text(sb.synopsis, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        copyTextToClipboard(context, sb.title, sb.formatForCopy())
                                        onShowMessage("Storyboard lengkap disalin.")
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.35f))
                                ) {
                                    Icon(Icons.Outlined.ContentCopy, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Salin Semua", color = MaterialTheme.colorScheme.onPrimary)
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
                        }
                    }
                }

                // Mode C: Animated Motion Video Preview (Ken Burns + subtitles + synced scene audio)
                if (studioMode == StudioMode.MODE_C_MOTION) {
                    item {
                        MotionReelPreviewCard(
                            storyboard = sb,
                            sceneImages = sceneImages,
                            sceneAudios = sceneAudios
                        )
                    }
                }

                itemsIndexed(sb.scenes, key = { _, s -> s.sceneNumber }) { _, scene ->
                    VideoSceneCard(
                        scene = scene,
                        studioMode = studioMode,
                        imageState = sceneImages[scene.sceneNumber] ?: GenUiState.Idle,
                        audioState = sceneAudios[scene.sceneNumber] ?: GenUiState.Idle,
                        onGenerateImage = { onGenerateSceneImage(scene) },
                        onGenerateAudio = { onGenerateSceneAudio(scene, voiceOutputDir) },
                        onCopyPrompt = { text, msg ->
                            copyTextToClipboard(context, "Scene ${scene.sceneNumber}", text)
                            onShowMessage(msg)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun VideoSceneCard(
    scene: VideoScene,
    studioMode: StudioMode,
    imageState: GenUiState<Bitmap>,
    audioState: GenUiState<GeneratedVoiceOver>,
    onGenerateImage: () -> Unit,
    onGenerateAudio: () -> Unit,
    onCopyPrompt: (String, String) -> Unit
) {
    val context = LocalContext.current
    var isPlayingAudio by remember { mutableStateOf(false) }
    var activePlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { activePlayer?.release() }
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StudioPillBadge(text = "SCENE ${scene.sceneNumber} • ${scene.durationSec} dtk")
                StudioPillBadge(text = "${scene.speaker} (${scene.suggestedVoiceId})", isAccent = true)
            }

            Text(
                text = "\"${scene.dialogue}\"",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Scene Image result (if Mode B or Mode C or generated)
            when (imageState) {
                is GenUiState.Loading -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth().height(150.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.5.dp)
                            Spacer(Modifier.height(8.dp))
                            Text("Merender gambar AI (30-60 dtk)...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                is GenUiState.Success -> {
                    Image(
                        bitmap = imageState.data.asImageBitmap(),
                        contentDescription = "Visual AI Scene ${scene.sceneNumber}",
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 10f)
                            .clip(RoundedCornerShape(14.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
                is GenUiState.Error -> {
                    StudioErrorCard(message = imageState.message, onRetry = onGenerateImage)
                }
                GenUiState.Idle -> Unit
            }

            // Image prompt box
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("IMAGE PROMPT (EN)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        Text(
                            "Salin",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable { onCopyPrompt(scene.imagePromptEn, "Image prompt scene ${scene.sceneNumber} disalin.") }.padding(4.dp)
                        )
                    }
                    Text(scene.imagePromptEn, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace))
                }
            }

            // Video motion prompt box
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.42f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("VIDEO MOTION PROMPT (EN)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.Bold)
                        Text(
                            "Salin",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.clickable { onCopyPrompt(scene.videoPromptEn, "Video prompt scene ${scene.sceneNumber} disalin.") }.padding(4.dp)
                        )
                    }
                    Text(scene.videoPromptEn, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace))
                }
            }

            // Scene actions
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
                    Spacer(Modifier.width(6.dp))
                    Text(
                        when {
                            audioState is GenUiState.Loading -> "Merekam..."
                            audioState is GenUiState.Success && isPlayingAudio -> "Jeda"
                            audioState is GenUiState.Success -> "Putar Audio"
                            else -> "Audio Scene"
                        },
                        maxLines = 1
                    )
                }

                if (studioMode != StudioMode.MODE_A_FREE) {
                    OutlinedButton(
                        onClick = onGenerateImage,
                        enabled = imageState !is GenUiState.Loading,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.Image, contentDescription = "Buat Gambar AI", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (imageState is GenUiState.Success) "Ulang Gambar" else "Gambar AI", maxLines = 1)
                    }
                }
            }
            if (audioState is GenUiState.Error) {
                Text(audioState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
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

    DisposableEffect(Unit) {
        onDispose { }
    }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StudioPillBadge(text = "Opsi C • Pratinjau Motion", isAccent = true)
                Text(
                    "Scene ${activeIndex + 1}/${storyboard.scenes.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(listOf(Color(0xFF06291F), Color(0xFF0E4A38), Color(0xFF4B3719)))
                    )
            ) {
                val imgState = currentScene?.let { sceneImages[it.sceneNumber] }
                if (imgState is GenUiState.Success) {
                    Image(
                        bitmap = imgState.data.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(scaleX = scale, scaleY = scale)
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
                            Text(
                                currentScene.dialogue,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFFBF8F1),
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { playing = !playing },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(if (playing) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (playing) "Hentikan Motion" else "Putar Motion")
                }
            }
            Text(
                "Tip: untuk ekspor file video .webm lengkap, gunakan Opsi C pada versi Web Statis.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
