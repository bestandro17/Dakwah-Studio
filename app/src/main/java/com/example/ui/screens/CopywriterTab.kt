package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BrandKit
import com.example.data.CarouselSlide
import com.example.data.ContentTone
import com.example.data.CopywritingFramework
import com.example.data.GeneratedScript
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
import com.example.ui.components.shareText

@Composable
fun CopywriterTab(
    brandKit: BrandKit,
    topic: String,
    inputError: String?,
    selectedFramework: CopywritingFramework,
    slideCount: Int,
    selectedTone: ContentTone,
    scriptState: GenUiState<GeneratedScript>,
    isSuggesting: Boolean = false,
    onTopicChange: (String) -> Unit,
    onSuggestTopic: () -> Unit = {},
    onSelectFramework: (CopywritingFramework) -> Unit,
    onSelectSlideCount: (Int) -> Unit,
    onSelectTone: (ContentTone) -> Unit,
    onGenerate: () -> Unit,
    onSaveScript: (GeneratedScript) -> Unit,
    onSendCueToVisual: (String) -> Unit,
    onSendToVoiceOver: (GeneratedScript) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()

    LaunchedEffect(scriptState) {
        if (scriptState is GenUiState.Loading || scriptState is GenUiState.Success || scriptState is GenUiState.Error) {
            listState.animateScrollToItem(2)
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                StudioPillBadge(text = "15 Framework Copywriting", isAccent = true)
                Text(
                    text = "Copywriter Narasi",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Ubah satu ide menjadi naskah carousel terstruktur lengkap dengan caption & CTA ${brandKit.accountHandle}.",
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
                            title = "Topik / Brief Naskah",
                            modifier = Modifier.weight(1f)
                        )
                        AiSuggestButton(
                            isLoading = isSuggesting,
                            onClick = onSuggestTopic,
                            testTag = "suggest_script_topic_button"
                        )
                    }
                    OutlinedTextField(
                        value = topic,
                        onValueChange = onTopicChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("script_topic_input"),
                        isError = inputError != null,
                        supportingText = inputError?.let { msg -> { Text(msg) } },
                        placeholder = {
                            Text("Tempel ide dari tab Ide atau tulis topik baru...")
                        },
                        minLines = 2,
                        maxLines = 5,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    )

                    StudioSectionHeader(
                        title = "Pilih Framework (${StudioCatalog.frameworks.size})",
                        subtitle = "Geser untuk melihat semua kerangka naskah"
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(StudioCatalog.frameworks, key = { it.id }) { fw ->
                            val selected = fw.id == selectedFramework.id
                            Surface(
                                modifier = Modifier
                                    .width(156.dp)
                                    .clickable { onSelectFramework(fw) },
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
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = fw.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = fw.shortDesc,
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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Jumlah Slide:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        listOf(5, 7, 10).forEach { count ->
                            FilterChip(
                                selected = slideCount == count,
                                onClick = { onSelectSlideCount(count) },
                                label = { Text("$count Slide") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            )
                        }
                    }

                    StudioSectionHeader(title = "Gaya Bahasa")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ContentTone.entries) { tone ->
                            FilterChip(
                                selected = selectedTone == tone,
                                onClick = { onSelectTone(tone) },
                                label = { Text(tone.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }

                    PrimaryGenerateButton(
                        label = "Tulis Naskah Carousel",
                        isLoading = scriptState is GenUiState.Loading,
                        onClick = onGenerate,
                        testTag = "generate_script_button",
                        icon = Icons.Outlined.EditNote
                    )
                }
            }
        }

        when (scriptState) {
            GenUiState.Idle -> {
                item {
                    StudioEmptyStateCard(
                        icon = Icons.Outlined.EditNote,
                        title = "Naskah carousel menanti",
                        description = "Pilih salah satu dari 15 framework dan biarkan AI menyusun alur slide dari pembuka hingga CTA penutup sesuai Brand Kit Anda."
                    )
                }
            }

            GenUiState.Loading -> {
                item {
                    StudioLoadingCard(
                        message = "Menyusun alur slide dengan framework ${selectedFramework.name}..."
                    )
                }
            }

            is GenUiState.Error -> {
                item {
                    StudioErrorCard(
                        message = scriptState.message,
                        onRetry = onGenerate
                    )
                }
            }

            is GenUiState.Success -> {
                val script = scriptState.data
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "FRAMEWORK ${script.framework.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondaryContainer
                            )
                            Text(
                                text = script.headline,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    onClick = {
                                        copyTextToClipboard(
                                            context,
                                            script.headline,
                                            script.formatForCopy(brandKit.accountHandle)
                                        )
                                        onShowMessage("Seluruh naskah & caption disalin.")
                                    },
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 12.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ContentCopy,
                                            contentDescription = "Salin semua",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Salin",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                }
                                Surface(
                                    onClick = {
                                        shareText(
                                            context,
                                            script.headline,
                                            script.formatForCopy(brandKit.accountHandle)
                                        )
                                    },
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 12.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Share,
                                            contentDescription = "Bagikan",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Bagikan",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                }
                                Surface(
                                    onClick = { onSaveScript(script) },
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("save_script_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 12.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.BookmarkAdd,
                                            contentDescription = "Simpan naskah",
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Simpan",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                            }
                            Surface(
                                onClick = { onSendToVoiceOver(script) },
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("send_script_to_voiceover_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 11.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.RecordVoiceOver,
                                        contentDescription = "Buat voice over dari naskah",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Ubah Naskah Jadi Voice Over",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                items(script.slides, key = { it.slideNumber }) { slide ->
                    CarouselSlideCard(
                        slide = slide,
                        totalSlides = script.slides.size,
                        watermarkHandle = brandKit.accountHandle,
                        onGenerateVisual = { onSendCueToVisual(slide.visualCue) }
                    )
                }

                // Caption & CTA Card
                item {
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
                            StudioPillBadge(text = "CTA & Caption Siap Posting", isAccent = true)
                            Text(
                                text = script.cta,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = script.caption,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (script.hashtags.isNotEmpty()) {
                                Text(
                                    text = script.hashtags.joinToString(" "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    copyTextToClipboard(
                                        context,
                                        "Caption",
                                        "${script.caption}\n\n${script.hashtags.joinToString(" ")}"
                                    )
                                    onShowMessage("Caption & hashtag disalin.")
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Salin Caption & Hashtag")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CarouselSlideCard(
    slide: CarouselSlide,
    totalSlides: Int,
    watermarkHandle: String,
    onGenerateVisual: () -> Unit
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
                Box(
                    modifier = Modifier
                        .background(
                            MaterialTheme.colorScheme.primaryContainer,
                            RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "SLIDE ${slide.slideNumber} / $totalSlides",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                if (watermarkHandle.isNotBlank()) {
                    Text(
                        text = watermarkHandle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = slide.title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = slide.body,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ARAHAN VISUAL FACELESS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = slide.visualCue,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = onGenerateVisual) {
                        Icon(
                            imageVector = Icons.Outlined.Image,
                            contentDescription = "Buat prompt visual",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Visual", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}
