package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.TipsAndUpdates
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BrandKit
import com.example.data.GeneratedIdea
import com.example.data.StudioCatalog
import com.example.ui.GenUiState
import com.example.ui.components.AiSuggestButton
import com.example.ui.components.PrimaryGenerateButton
import com.example.ui.components.StudioEmptyStateCard
import com.example.ui.components.StudioErrorCard
import com.example.ui.components.StudioLoadingCard
import com.example.ui.components.StudioPillBadge
import com.example.ui.components.StudioSectionHeader
import com.example.ui.components.copyTextToClipboard

@Composable
fun IdeaGeneratorTab(
    brandKit: BrandKit,
    topic: String,
    inputError: String?,
    selectedAngle: String,
    ideaState: GenUiState<List<GeneratedIdea>>,
    isSuggesting: Boolean = false,
    onTopicChange: (String) -> Unit,
    onSelectAngle: (String) -> Unit,
    onSuggestTopic: () -> Unit = {},
    onGenerate: () -> Unit,
    onSaveIdea: (GeneratedIdea) -> Unit,
    onUseIdeaInCopywriter: (GeneratedIdea) -> Unit,
    onUseIdeaInVideo: (GeneratedIdea) -> Unit = {},
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()

    LaunchedEffect(ideaState) {
        if (ideaState is GenUiState.Loading || ideaState is GenUiState.Success || ideaState is GenUiState.Error) {
            listState.animateScrollToItem(2)
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Editorial Hero Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(24.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_studio),
                    contentDescription = "Arsitektur halaman masjid tenang",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xE8062B20),
                                    Color(0xAA062B20),
                                    Color(0x33062B20)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = Color(0x33E6C37A),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = brandKit.studioName,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFF6DFAB),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = "Ide Generator\nDakwah",
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color(0xFFFBF8F1)
                    )
                    Text(
                        text = "Storytelling, momen Hijriyah, & miskonsepsi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFE7E2D5)
                    )
                }
            }
        }

        // Prompt Input Card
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
                            title = "Topik atau Kebutuhan Audiens",
                            subtitle = "Ketik sendiri atau tekan 'Saran AI'",
                            modifier = Modifier.weight(1f)
                        )
                        AiSuggestButton(
                            isLoading = isSuggesting,
                            onClick = onSuggestTopic,
                            testTag = "suggest_idea_topic_button"
                        )
                    }
                    OutlinedTextField(
                        value = topic,
                        onValueChange = onTopicChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("idea_topic_input"),
                        isError = inputError != null,
                        supportingText = inputError?.let { msg -> { Text(msg) } },
                        placeholder = {
                            Text("Tulis topik dakwah Anda di sini...")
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

                    StudioSectionHeader(title = "Sudut Pandang Konten")
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(StudioCatalog.ideaAngles) { angle ->
                            val selected = angle == selectedAngle
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectAngle(angle) },
                                label = { Text(angle) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }

                    StudioSectionHeader(
                        title = "Pintasan Momentum Hijriyah",
                        subtitle = "Ketuk untuk langsung mengisi topik"
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(StudioCatalog.hijriMoments) { moment ->
                            AssistChip(
                                onClick = {
                                    onTopicChange(moment)
                                    onSelectAngle("Kalender Hijriyah")
                                },
                                label = { Text(moment, style = MaterialTheme.typography.labelSmall) },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                )
                            )
                        }
                    }

                    PrimaryGenerateButton(
                        label = "Hasilkan 5 Ide Konten",
                        isLoading = ideaState is GenUiState.Loading,
                        onClick = onGenerate,
                        testTag = "generate_ideas_button",
                        icon = Icons.Outlined.TipsAndUpdates
                    )
                }
            }
        }

        // Dynamic Result States
        when (ideaState) {
            GenUiState.Idle -> {
                item {
                    StudioEmptyStateCard(
                        icon = Icons.Outlined.Lightbulb,
                        title = "Siap meracik ide berikutnya",
                        description = "Masukkan topik atau pilih momentum Hijriyah di atas untuk mendapatkan 5 ide lengkap dengan hook slide 1 dan rekomendasi framework."
                    )
                }
            }

            GenUiState.Loading -> {
                item {
                    StudioLoadingCard(
                        message = "Menyusun 5 sudut pandang dakwah yang relevan & menyentuh hati..."
                    )
                }
            }

            is GenUiState.Error -> {
                item {
                    StudioErrorCard(
                        message = ideaState.message,
                        onRetry = onGenerate
                    )
                }
            }

            is GenUiState.Success -> {
                item {
                    StudioSectionHeader(
                        title = "Hasil Ide Siap Pakai (${ideaState.data.size})",
                        subtitle = "Ketuk 'Jadikan Naskah' untuk langsung menulis slide carousel"
                    )
                }
                itemsIndexed(ideaState.data) { index, idea ->
                    AnimatedVisibility(visible = true) {
                        GeneratedIdeaCard(
                            number = index + 1,
                            idea = idea,
                            onSave = { onSaveIdea(idea) },
                            onCopy = {
                                copyTextToClipboard(
                                    context,
                                    "Ide Dakwah",
                                    "${idea.title}\nHook: ${idea.hook}\nFramework: ${idea.suggestedFramework}\n${idea.impactNote}"
                                )
                                onShowMessage("Ide disalin ke clipboard.")
                            },
                            onUseInCopywriter = { onUseIdeaInCopywriter(idea) },
                            onUseInVideo = { onUseIdeaInVideo(idea) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GeneratedIdeaCard(
    number: Int,
    idea: GeneratedIdea,
    onSave: () -> Unit,
    onCopy: () -> Unit,
    onUseInCopywriter: () -> Unit,
    onUseInVideo: () -> Unit
) {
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(MaterialTheme.colorScheme.primary, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = number.toString(),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    StudioPillBadge(text = idea.angle, isAccent = false)
                }
                StudioPillBadge(text = idea.suggestedFramework, isAccent = true)
            }

            Text(
                text = idea.title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "HOOK SLIDE 1",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "\"${idea.hook}\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (idea.impactNote.isNotBlank()) {
                Text(
                    text = idea.impactNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onCopy) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = "Salin ide",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onSave) {
                        Icon(
                            imageVector = Icons.Outlined.BookmarkAdd,
                            contentDescription = "Simpan ke pustaka",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onUseInVideo) {
                        Text(
                            text = "Video",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    TextButton(
                        onClick = onUseInCopywriter,
                        modifier = Modifier.testTag("use_idea_button_$number")
                    ) {
                        Text(
                            text = "Naskah",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}
