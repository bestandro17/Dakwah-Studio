package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CharacterDnaProfile
import com.example.data.GeneratedStoryboard
import com.example.data.ModestyMode
import com.example.data.ScenePromptOptions
import com.example.data.VisualStylePreset
import com.example.ui.components.StudioPillBadge

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SceneDurationSelectorRow(
    durationSec: Int,
    onSelectDuration: (Int) -> Unit,
    label: String = "Durasi Scene (dtk)"
) {
    val presets = remember { listOf(5, 8, 10) }
    var customInput by remember(durationSec) {
        mutableStateOf(if (durationSec !in presets) durationSec.toString() else "")
    }

    LaunchedEffect(durationSec) {
        if (durationSec in presets && customInput.isNotEmpty()) {
            customInput = ""
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    text = "✓ Aktif: $durationSec dtk",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            presets.forEach { sec ->
                val selected = durationSec == sec
                FilterChip(
                    selected = selected,
                    onClick = {
                        customInput = ""
                        onSelectDuration(sec)
                    },
                    leadingIcon = if (selected) {
                        { Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(15.dp)) }
                    } else null,
                    label = {
                        Text(
                            text = if (selected) "${sec} dtk • ON" else "${sec} dtk",
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    },
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                        selectedBorderColor = MaterialTheme.colorScheme.primary,
                        selectedBorderWidth = 1.5.dp
                    ),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
            OutlinedTextField(
                value = customInput,
                onValueChange = { raw ->
                    val digits = raw.filter { it.isDigit() }.take(3)
                    customInput = digits
                    digits.toIntOrNull()?.takeIf { it in 1..120 }?.let { onSelectDuration(it) }
                },
                placeholder = { Text("15", style = MaterialTheme.typography.bodySmall) },
                suffix = { Text("dtk", style = MaterialTheme.typography.labelSmall) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.width(106.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SceneToggleChipsGrid(
    options: ScenePromptOptions,
    onUpdateOptions: ((ScenePromptOptions) -> ScenePromptOptions) -> Unit
) {
    val activeCount = listOf(
        options.voiceOver,
        options.overlayText,
        options.kineticTypography,
        options.wardrobeLock,
        options.ambienceSfx,
        options.subtitleSafeZone
    ).count { it }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Elemen Prompt Aktif:",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Surface(
                color = if (activeCount > 0) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    text = "$activeCount/6 ON",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (activeCount > 0) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            TogglePromptChip("Voice Over", options.voiceOver) {
                onUpdateOptions { o -> o.copy(voiceOver = !o.voiceOver) }
            }
            TogglePromptChip("Overlay Text", options.overlayText) {
                onUpdateOptions { o -> o.copy(overlayText = !o.overlayText) }
            }
            TogglePromptChip("Kinetic Typo", options.kineticTypography) {
                onUpdateOptions { o -> o.copy(kineticTypography = !o.kineticTypography) }
            }
            TogglePromptChip("Wardrobe Lock", options.wardrobeLock) {
                onUpdateOptions { o -> o.copy(wardrobeLock = !o.wardrobeLock) }
            }
            TogglePromptChip("SFX / BGM", options.ambienceSfx) {
                onUpdateOptions { o -> o.copy(ambienceSfx = !o.ambienceSfx) }
            }
            TogglePromptChip("Safe Subtitle", options.subtitleSafeZone) {
                onUpdateOptions { o -> o.copy(subtitleSafeZone = !o.subtitleSafeZone) }
            }
        }
    }
}

@Composable
private fun TogglePromptChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = active,
        onClick = onClick,
        leadingIcon = if (active) {
            { Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
        } else null,
        label = {
            Text(
                text = "${if (active) "● ON" else "○ OFF"} • $label",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1
            )
        },
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = active,
            borderColor = MaterialTheme.colorScheme.outlineVariant,
            selectedBorderColor = MaterialTheme.colorScheme.primary,
            selectedBorderWidth = 1.5.dp
        ),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surface,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
        )
    )
}

@Composable
fun GlobalProductionDefaultsCard(
    defaultDurationSec: Int,
    defaultOptions: ScenePromptOptions,
    hasStoryboard: Boolean,
    onSelectDuration: (Int) -> Unit,
    onApplyDurationAll: () -> Unit,
    onUpdateOptions: ((ScenePromptOptions) -> ScenePromptOptions) -> Unit,
    onApplyOptionsAll: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Outlined.Tune, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text(
                    text = "Kontrol Prompt Produksi (Default Awal)",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = "Atur ON/OFF & durasi sebelum membuat storyboard. Setiap scene juga punya kontrol sendiri yang langsung memperbarui Master Prompt Google Flow.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            SceneDurationSelectorRow(
                durationSec = defaultDurationSec,
                onSelectDuration = onSelectDuration,
                label = "Durasi Default per Scene (Default: 10 dtk)"
            )
            SceneToggleChipsGrid(
                options = defaultOptions,
                onUpdateOptions = onUpdateOptions
            )
            if (hasStoryboard) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onApplyDurationAll,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Terapkan ${defaultDurationSec}d ke Semua", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onApplyOptionsAll,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Terapkan ON/OFF Semua", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
fun EpisodePromptPackCard(
    storyboard: GeneratedStoryboard,
    modestyMode: ModestyMode,
    visualStyle: VisualStylePreset,
    characterDna: List<CharacterDnaProfile>,
    defaultVoiceOverOn: Boolean,
    onCopy: (String, String) -> Unit,
    onOpenFlow: (String) -> Unit,
    onSendVoiceTab: (String) -> Unit
) {
    val heroPrompt = remember(storyboard, modestyMode, visualStyle) {
        storyboard.buildHeroImagePrompt(modestyMode, visualStyle.promptSuffix)
    }
    val thumbPrompt = remember(storyboard, modestyMode, visualStyle) {
        storyboard.buildThumbnailPrompt(modestyMode, visualStyle.promptSuffix, includeOverlayCue = true)
    }
    val voicePrompt = remember(storyboard, defaultVoiceOverOn) {
        storyboard.buildVoiceDirectionPrompt(defaultVoiceOverOn)
    }

    var expandedVoice by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StudioPillBadge(text = "Paket Prompt Episode", leadingIcon = Icons.Outlined.AutoAwesome, isAccent = true)
                Text("${storyboard.scenes.size} scene • ${storyboard.scenes.sumOf { it.durationSec }} dtk", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            PromptAssetBox(
                label = "1. GAMBAR HERO JUDUL EPISODE (${storyboard.aspectRatio})",
                text = heroPrompt,
                onCopy = { onCopy(heroPrompt, "Prompt Gambar Hero disalin!") },
                onOpenFlow = { onOpenFlow(heroPrompt) }
            )

            PromptAssetBox(
                label = "2. THUMBNAIL EPISODE (HIGH-CTR)",
                text = thumbPrompt,
                onCopy = { onCopy(thumbPrompt, "Prompt Thumbnail disalin!") },
                onOpenFlow = { onOpenFlow(thumbPrompt) }
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedVoice = !expandedVoice },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "3. PROMPT ARAHAN SUARA (VOICE OVER)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Icon(if (expandedVoice) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, contentDescription = "Toggle voice prompt", modifier = Modifier.size(18.dp))
                    }
                    AnimatedVisibility(visible = expandedVoice) {
                        Text(voicePrompt, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onCopy(voicePrompt, "Prompt Arahan Suara disalin!") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Outlined.ContentCopy, null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Salin Suara", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onSendVoiceTab(storyboard.buildFullNarrationText()) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Outlined.RecordVoiceOver, null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Tab Suara", maxLines = 1)
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val all = storyboard.formatForCopy(modestyMode, visualStyle.promptSuffix, characterDna)
                    onCopy(all, "Seluruh paket prompt episode disalin!")
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Outlined.ContentCopy, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Salin Semua Prompt Produksi Episode")
            }
        }
    }
}

@Composable
private fun PromptAssetBox(
    label: String,
    text: String,
    onCopy: () -> Unit,
    onOpenFlow: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(text, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace), maxLines = 5, overflow = TextOverflow.Ellipsis)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onCopy, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) {
                    Icon(Icons.Outlined.ContentCopy, null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Salin", maxLines = 1)
                }
                OutlinedButton(onClick = onOpenFlow, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) {
                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Buka Flow", maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun FlowMasterPromptCard(
    sceneNumber: Int,
    durationSec: Int,
    masterPrompt: String,
    onCopy: (String, String) -> Unit,
    onOpenFlow: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(true) }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "🎬 MASTER PROMPT GOOGLE FLOW (${durationSec} dtk • ALL-IN-ONE)",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                Icon(if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, contentDescription = "Toggle Flow Prompt", modifier = Modifier.size(18.dp))
            }
            AnimatedVisibility(visible = expanded) {
                Text(
                    text = masterPrompt,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onCopy(masterPrompt, "Master Prompt Flow Scene $sceneNumber disalin!") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Outlined.ContentCopy, null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Salin Lengkap", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onOpenFlow(masterPrompt) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Google Flow", maxLines = 1)
                }
            }
        }
    }
}
