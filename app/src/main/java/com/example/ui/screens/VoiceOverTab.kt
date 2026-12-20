package com.example.ui.screens

import android.content.Intent
import android.media.MediaPlayer
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.data.GeneratedVoiceOver
import com.example.data.StudioCatalog
import com.example.data.VoiceGender
import com.example.data.VoiceLanguage
import com.example.data.VoicePersona
import com.example.ui.GenUiState
import com.example.ui.components.AiSuggestButton
import com.example.ui.components.PrimaryGenerateButton
import com.example.ui.components.StudioEmptyStateCard
import com.example.ui.components.StudioErrorCard
import com.example.ui.components.StudioLoadingCard
import com.example.ui.components.StudioPillBadge
import com.example.ui.components.StudioSectionHeader
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale

private enum class VoiceGenderFilter(val label: String) {
    ALL("Semua (30)"),
    MALE("Pria (15)"),
    FEMALE("Wanita (15)")
}

@Composable
fun VoiceOverTab(
    text: String,
    inputError: String?,
    selectedVoice: VoicePersona,
    selectedLanguage: VoiceLanguage,
    selectedStyle: String,
    customStyle: String = "",
    voiceState: GenUiState<GeneratedVoiceOver>,
    isSuggesting: Boolean = false,
    onTextChange: (String) -> Unit,
    onSuggestText: () -> Unit = {},
    onSelectVoice: (VoicePersona) -> Unit,
    onSelectLanguage: (VoiceLanguage) -> Unit,
    onSelectStyle: (String) -> Unit,
    onCustomStyleChange: (String) -> Unit = {},
    onGenerate: (File) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    var genderFilter by remember { mutableStateOf(VoiceGenderFilter.ALL) }

    val filteredVoices = remember(genderFilter) {
        when (genderFilter) {
            VoiceGenderFilter.ALL -> StudioCatalog.voicePersonas
            VoiceGenderFilter.MALE -> StudioCatalog.voicePersonas.filter { it.gender == VoiceGender.MALE }
            VoiceGenderFilter.FEMALE -> StudioCatalog.voicePersonas.filter { it.gender == VoiceGender.FEMALE }
        }
    }

    LaunchedEffect(voiceState) {
        if (voiceState is GenUiState.Loading || voiceState is GenUiState.Success || voiceState is GenUiState.Error) {
            listState.animateScrollToItem(2)
        }
    }

    val voiceOutputDir = remember(context) { File(context.cacheDir, "voiceovers") }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                StudioPillBadge(
                    text = "Multi-Suara & Multi-Bahasa",
                    leadingIcon = Icons.Outlined.GraphicEq,
                    isAccent = true
                )
                Text(
                    text = "Studio Voice Over",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Ubah naskah dakwah menjadi audio narasi natural dengan 30 pilihan suara pria & wanita (15P / 15W) dalam 6 bahasa.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Composer Card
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
                            title = "Teks Narasi Voice Over",
                            subtitle = "Tulis sendiri atau tekan 'Saran AI'",
                            modifier = Modifier.weight(1f)
                        )
                        AiSuggestButton(
                            isLoading = isSuggesting,
                            onClick = onSuggestText,
                            testTag = "suggest_voice_text_button"
                        )
                    }
                    OutlinedTextField(
                        value = text,
                        onValueChange = onTextChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("voice_text_input"),
                        isError = inputError != null,
                        supportingText = inputError?.let { msg -> { Text(msg) } },
                        placeholder = { Text("Masukkan kalimat yang ingin dibacakan...") },
                        minLines = 3,
                        maxLines = 8,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(StudioCatalog.voiceSamples) { (label, sample) ->
                            AssistChip(
                                onClick = {
                                    onTextChange(sample)
                                    if (label.contains("English", ignoreCase = true)) {
                                        StudioCatalog.voiceLanguages.firstOrNull { it.code == "en-US" }
                                            ?.let(onSelectLanguage)
                                    }
                                },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                )
                            )
                        }
                    }

                    // Language Picker
                    StudioSectionHeader(title = "Bahasa Narasi")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(StudioCatalog.voiceLanguages, key = { it.code }) { lang ->
                            FilterChip(
                                selected = lang.code == selectedLanguage.code,
                                onClick = { onSelectLanguage(lang) },
                                label = { Text(lang.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            )
                        }
                    }

                    // Gender filter + Voice Personas
                    StudioSectionHeader(
                        title = "Pilih Karakter Suara",
                        subtitle = "Filter pria atau wanita lalu pilih warna suara"
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VoiceGenderFilter.entries.forEach { filter ->
                            FilterChip(
                                selected = genderFilter == filter,
                                onClick = { genderFilter = filter },
                                label = { Text(filter.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(filteredVoices, key = { it.id }) { persona ->
                            val selected = persona.id == selectedVoice.id
                            Surface(
                                modifier = Modifier
                                    .width(178.dp)
                                    .clickable { onSelectVoice(persona) },
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = persona.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                        Surface(
                                            color = if (persona.gender == VoiceGender.MALE) {
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                            } else {
                                                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f)
                                            },
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = persona.gender.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (persona.gender == VoiceGender.MALE) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.tertiary
                                                },
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = persona.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Delivery style
                    StudioSectionHeader(title = "Gaya Intonasi")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(StudioCatalog.voiceStyles) { style ->
                            FilterChip(
                                selected = style == selectedStyle,
                                onClick = { onSelectStyle(style) },
                                label = { Text(style) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            )
                        }
                    }

                    OutlinedTextField(
                        value = customStyle,
                        onValueChange = onCustomStyleChange,
                        label = { Text("Gaya Bicara Tambahan (Opsional)") },
                        placeholder = { Text("Cth: pelan berjeda dramatis seperti dokumenter sejarah...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("custom_voice_style_input"),
                        shape = RoundedCornerShape(14.dp)
                    )

                    PrimaryGenerateButton(
                        label = "Buat Audio Voice Over",
                        isLoading = voiceState is GenUiState.Loading,
                        onClick = { onGenerate(voiceOutputDir) },
                        testTag = "generate_voiceover_button",
                        icon = Icons.Outlined.RecordVoiceOver
                    )
                }
            }
        }

        // Result State
        when (voiceState) {
            GenUiState.Idle -> {
                item {
                    StudioEmptyStateCard(
                        icon = Icons.Outlined.RecordVoiceOver,
                        title = "Siap merekam narasi Anda",
                        description = "Pilih suara pria/wanita, bahasa, dan gaya intonasi lalu hasilkan audio WAV siap pakai untuk Reels, TikTok, dan CapCut."
                    )
                }
            }

            GenUiState.Loading -> {
                item {
                    StudioLoadingCard(
                        message = "Merekam narasi dengan suara ${selectedVoice.name} (${selectedLanguage.label})..."
                    )
                }
            }

            is GenUiState.Error -> {
                item {
                    StudioErrorCard(
                        message = voiceState.message,
                        onRetry = { onGenerate(voiceOutputDir) }
                    )
                }
            }

            is GenUiState.Success -> {
                item {
                    VoiceOverPlayerCard(
                        voiceOver = voiceState.data,
                        onShareAudio = { file ->
                            runCatching {
                                val uri = FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.fileprovider",
                                    file
                                )
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "audio/wav"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Bagikan Audio Voice Over"))
                            }.onFailure {
                                onShowMessage("Gagal membagikan file audio.")
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun VoiceOverPlayerCard(
    voiceOver: GeneratedVoiceOver,
    onShareAudio: (File) -> Unit
) {
    val file = remember(voiceOver.filePath) { File(voiceOver.filePath) }
    var isPlaying by remember(voiceOver.filePath) { mutableStateOf(false) }
    var progress by remember(voiceOver.filePath) { mutableFloatStateOf(0f) }
    var positionMs by remember(voiceOver.filePath) { mutableStateOf(0) }
    var durationMs by remember(voiceOver.filePath) { mutableStateOf((voiceOver.durationSec * 1000).toInt().coerceAtLeast(1000)) }

    val mediaPlayer = remember(voiceOver.filePath) {
        MediaPlayer().apply {
            runCatching {
                setDataSource(voiceOver.filePath)
                prepare()
                durationMs = duration.coerceAtLeast(1000)
                setOnCompletionListener {
                    isPlaying = false
                    progress = 1f
                    positionMs = durationMs
                }
            }
        }
    }

    DisposableEffect(mediaPlayer) {
        onDispose {
            runCatching {
                if (mediaPlayer.isPlaying) mediaPlayer.stop()
                mediaPlayer.release()
            }
        }
    }

    LaunchedEffect(isPlaying, mediaPlayer) {
        while (isPlaying) {
            runCatching {
                positionMs = mediaPlayer.currentPosition
                progress = (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
            }
            delay(150L)
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StudioPillBadge(
                    text = "${voiceOver.voiceName} • ${voiceOver.genderLabel}",
                    leadingIcon = Icons.Outlined.GraphicEq
                )
                StudioPillBadge(text = voiceOver.languageLabel, isAccent = true)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                        .clickable {
                            runCatching {
                                if (mediaPlayer.isPlaying) {
                                    mediaPlayer.pause()
                                    isPlaying = false
                                } else {
                                    if (positionMs >= durationMs - 200) {
                                        mediaPlayer.seekTo(0)
                                        positionMs = 0
                                        progress = 0f
                                    }
                                    mediaPlayer.start()
                                    isPlaying = true
                                }
                            }
                        }
                        .testTag("play_pause_voiceover_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                        contentDescription = if (isPlaying) "Jeda audio" else "Putar audio",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Audio Narasi Siap Pakai",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatDuration(positionMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = formatDuration(durationMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Button(
                onClick = { onShareAudio(file) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("share_voiceover_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            ) {
                Icon(Icons.Outlined.Share, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Ekspor / Bagikan Audio (.WAV)")
            }
        }
    }
}

private fun formatDuration(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val min = totalSec / 60
    val sec = totalSec % 60
    return String.format(Locale.US, "%02d:%02d", min, sec)
}
