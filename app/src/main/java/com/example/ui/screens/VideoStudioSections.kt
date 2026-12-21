package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BatchFilterMode
import com.example.data.CharacterDnaProfile
import com.example.data.ImageEngineBackend
import com.example.data.ModestyMode
import com.example.data.SceneShot
import com.example.data.SeriesBible
import com.example.data.StudioCatalog
import com.example.data.StudioV2Catalog
import com.example.data.VideoAngleIdea
import com.example.data.YoutubeSeoPack
import com.example.ui.components.StudioPillBadge
import com.example.ui.components.copyTextToClipboard

const val GOOGLE_FLOW_URL = "https://labs.google/fx/tools/flow"

fun openPromptInGoogleFlow(
    context: android.content.Context,
    label: String,
    prompt: String,
    onMessage: (String) -> Unit
) {
    copyTextToClipboard(context, label, prompt)
    onMessage("Prompt disalin! Membuka Google Flow...")
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(GOOGLE_FLOW_URL)))
    }.onFailure {
        onMessage("Prompt disalin. Buka labs.google/fx/tools/flow di browser.")
    }
}

@Composable
fun BeginnerGuideBanner() {
    var expanded by remember { mutableStateOf(false) }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .testTag("beginner_guide_toggle"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.School, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Panduan Cepat Pemula (4 Langkah)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Icon(
                    if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = "Buka panduan"
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "1. Pilih mode (Video Tunggal / Film Berseri), niche, gaya visual (16 opsi) & durasi (1–30 menit).",
                        "2. Tulis topik lalu tekan 'Buat 3 Angle Ide' untuk mendapatkan hook 10 detik terbaik.",
                        "3. Kunci DNA Karakter/Objek (otomatis adaptif dengan Toggle Faceless/Moderat/Bebas).",
                        "4. Gunakan Batch Auto-Generator (jeda RPM) atau tekan 'Buka di Flow' untuk video bergerak."
                    ).forEach { step ->
                        Text(step, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun AngleIdeasCard(
    angles: List<VideoAngleIdea>,
    onSelectAngle: (VideoAngleIdea) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Pilih 1 Angle Ide Terbaik:",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
        angles.forEachIndexed { idx, angle ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectAngle(angle) },
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    StudioPillBadge(text = "ANGLE #${idx + 1}", isAccent = true)
                    Text(angle.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    Text(angle.storyAngle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = "Hook 10 dtk: \"${angle.openingHook10s}\"",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
fun CharacterDnaCard(
    modestyMode: ModestyMode,
    characters: List<CharacterDnaProfile>,
    onAddCharacter: (String, String, String, String) -> Unit,
    onRemoveCharacter: (String) -> Unit,
    onOpenTurnaround: (CharacterDnaProfile) -> Unit = {}
) {
    var expanded by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("Tokoh Utama") }
    var voiceId by remember { mutableStateOf("Charon") }
    var desc by remember { mutableStateOf("") }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Outlined.PersonOutline, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Text("Studio Kunci DNA (${characters.size})", style = MaterialTheme.typography.titleSmall)
                }
                Icon(if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, contentDescription = "Toggle DNA")
            }
            Text(
                text = modestyMode.dnaGuidance,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
            characters.forEach { c ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${c.name} • ${c.role} (${c.voiceId})", style = MaterialTheme.typography.labelLarge)
                            Text(c.dnaDescription, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onOpenTurnaround(c) }) {
                            Icon(Icons.Outlined.GridView, contentDescription = "Turnaround Sheet", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onRemoveCharacter(c.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Hapus DNA", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nama Tokoh / Elemen Kunci") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = role,
                        onValueChange = { role = it },
                        label = { Text("Peran / Fungsi") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(StudioCatalog.voicePersonas.take(10), key = { it.id }) { v ->
                            FilterChip(
                                selected = voiceId == v.id,
                                onClick = { voiceId = v.id },
                                label = { Text("${v.name} (${v.gender.label.take(1)})") }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Ciri Konsisten (sesuai toggle Muslim)") },
                        placeholder = { Text("Cth: gamis navy & selendang krem / arsitektur batu pasir hangat") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedButton(
                        onClick = {
                            onAddCharacter(name, role, voiceId, desc)
                            name = ""
                            desc = ""
                        },
                        enabled = name.isNotBlank() && desc.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Kunci DNA Ini")
                    }
                }
            }
        }
    }
}

@Composable
fun SeriesBibleCard(
    bible: SeriesBible,
    onGenerateEpisode: (String, Int) -> Unit
) {
    var activeEpNum by remember(bible) { mutableStateOf(bible.episodes.firstOrNull()?.episodeNumber ?: 1) }
    var expandAll by remember(bible) { mutableStateOf(false) }
    var jumpOpen by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            StudioPillBadge(text = "SERIES BIBLE • ${bible.totalEpisodes} EPISODE", isAccent = true)
            Text(bible.seriesTitle, style = MaterialTheme.typography.headlineSmall)
            Text(bible.logline, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (bible.characters.isNotEmpty()) {
                Text("Pemeran Tetap (dikunci ke DNA):", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                bible.characters.forEach { c ->
                    Text("• ${c.name} (${c.role}, suara ${c.voiceId}): ${c.dnaDescription}", style = MaterialTheme.typography.bodySmall)
                }
            }

            // Pintasan Episode Bar (Lipat / Buka / Lompat Langsung)
            if (bible.episodes.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Pintasan Episode (${bible.episodes.size} Total) — Aktif: Ep $activeEpNum",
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
                                    onClick = { jumpOpen = true },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Lompat: Ep $activeEpNum ▾", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                                }
                                androidx.compose.material3.DropdownMenu(
                                    expanded = jumpOpen,
                                    onDismissRequest = { jumpOpen = false }
                                ) {
                                    bible.episodes.forEach { ep ->
                                        androidx.compose.material3.DropdownMenuItem(
                                            text = { Text("Ep ${ep.episodeNumber}: ${ep.title}", maxLines = 1) },
                                            onClick = {
                                                activeEpNum = ep.episodeNumber
                                                expandAll = false
                                                jumpOpen = false
                                            }
                                        )
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = { expandAll = false },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Lipat", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { expandAll = true },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Buka Semua", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                        }
                    }
                }
            }

            bible.episodes.forEachIndexed { idx, ep ->
                val isOpen = expandAll || activeEpNum == ep.episodeNumber
                val prevEp = bible.episodes.getOrNull(idx - 1)
                val nextEp = bible.episodes.getOrNull(idx + 1)
                Surface(
                    color = if (isOpen) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        if (isOpen) 1.2.dp else 0.8.dp,
                        if (isOpen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    expandAll = false
                                    activeEpNum = if (activeEpNum == ep.episodeNumber) -1 else ep.episodeNumber
                                },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Episode ${ep.episodeNumber}: ${ep.title}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = if (isOpen) 2 else 1
                                )
                            }
                            Surface(
                                color = if (isOpen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = if (isOpen) "▲ Tutup" else "▼ Buka",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isOpen) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if (isOpen) {
                            Text(ep.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Cliffhanger: ${ep.cliffhanger}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.SemiBold)
                            OutlinedButton(
                                onClick = { onGenerateEpisode("${bible.seriesTitle} — Ep ${ep.episodeNumber}: ${ep.title}. ${ep.summary}", ep.episodeNumber) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Outlined.Movie, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Buat Storyboard Episode ${ep.episodeNumber}")
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (prevEp != null) {
                                    OutlinedButton(
                                        onClick = { expandAll = false; activeEpNum = prevEp.episodeNumber },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text("⏮ Ep ${prevEp.episodeNumber}", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                    }
                                }
                                if (nextEp != null) {
                                    OutlinedButton(
                                        onClick = { expandAll = false; activeEpNum = nextEp.episodeNumber },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text("Ep ${nextEp.episodeNumber} ⏭", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SeoPackCard(
    seo: YoutubeSeoPack,
    onSelectTitle: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            StudioPillBadge(text = "Aset Pra-Produksi SEO & Thumbnail", isAccent = true)
            if (seo.viralTitles.isNotEmpty()) {
                Text("Alternatif Judul Viral (ketuk untuk pakai):", style = MaterialTheme.typography.labelLarge)
                seo.viralTitles.forEach { title ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().clickable {
                            onSelectTitle(title)
                            onShowMessage("Judul disalin ke kolom utama.")
                        }
                    ) {
                        Text("• $title", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Deskripsi SEO", style = MaterialTheme.typography.labelLarge)
                Text(
                    "Salin",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable {
                        copyTextToClipboard(context, "Deskripsi SEO", "${seo.seoDescription}\n\n${seo.hashtags.joinToString(" ")}")
                        onShowMessage("Deskripsi & hashtag disalin.")
                    }.padding(6.dp)
                )
            }
            Text(seo.seoDescription, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (seo.hashtags.isNotEmpty()) {
                Text(seo.hashtags.joinToString(" "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
            if (seo.thumbnailPromptEn.isNotBlank()) {
                Surface(color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("PROMPT THUMBNAIL (EN)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            IconButton(onClick = {
                                copyTextToClipboard(context, "Thumbnail Prompt", seo.thumbnailPromptEn)
                                onShowMessage("Prompt thumbnail disalin.")
                            }) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = "Salin thumbnail prompt", modifier = Modifier.size(16.dp))
                            }
                        }
                        Text(seo.thumbnailPromptEn, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace))
                    }
                }
            }
        }
    }
}

@Composable
fun BatchQueueCard(
    imageEngine: ImageEngineBackend,
    batchFilter: BatchFilterMode,
    cooldownSec: Int,
    isRunning: Boolean,
    statusText: String,
    onSelectFilter: (BatchFilterMode) -> Unit,
    onSelectCooldown: (Int) -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                StudioPillBadge(text = "Batch Auto-Generator", leadingIcon = Icons.Outlined.AutoAwesome)
                StudioPillBadge(text = imageEngine.shortLabel, isAccent = true)
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(BatchFilterMode.entries) { mode ->
                    FilterChip(
                        selected = mode == batchFilter,
                        onClick = { onSelectFilter(mode) },
                        label = { Text(mode.label) }
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Jeda RPM:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                StudioV2Catalog.rpmCooldownOptions.forEach { sec ->
                    FilterChip(
                        selected = cooldownSec == sec,
                        onClick = { onSelectCooldown(sec) },
                        label = { Text("${sec}d") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer
                        )
                    )
                }
            }
            if (statusText.isNotBlank()) {
                Text(statusText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
            }
            if (isRunning) {
                OutlinedButton(
                    onClick = onStop,
                    modifier = Modifier.fillMaxWidth().testTag("stop_batch_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Outlined.Stop, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Hentikan Antrean")
                }
            } else {
                Button(
                    onClick = onStart,
                    modifier = Modifier.fillMaxWidth().testTag("start_batch_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Outlined.PlayArrow, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Mulai Generate Otomatis")
                }
            }
        }
    }
}

@Composable
fun SceneShotStrip(
    sceneNumber: Int,
    shots: List<SceneShot>,
    onCopyPrompt: (String, String) -> Unit,
    onGenerateFromShot: (String) -> Unit,
    onOpenInFlow: (String) -> Unit
) {
    if (shots.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "4 Visual Shot Sinematik (Scene $sceneNumber)",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(shots, key = { it.shotNumber }) { shot ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.width(260.dp)
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Shot ${shot.shotNumber} • ${shot.shotType}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "IMG: ${shot.imagePromptEn}",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            maxLines = 3
                        )
                        Text(
                            text = "VID: ${shot.videoPromptEn}",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.tertiary,
                            maxLines = 3
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { onCopyPrompt("IMAGE:\n${shot.imagePromptEn}\n\nVIDEO:\n${shot.videoPromptEn}", "Shot ${shot.shotNumber} disalin.") },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Salin", style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = { onOpenInFlow(shot.videoPromptEn.ifBlank { shot.imagePromptEn }) },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.OpenInNew, null, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("Flow", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DiagnosticLogCard(
    logs: List<String>,
    onClear: () -> Unit,
    onCopyAll: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "● System Log & Diagnostic (${logs.size} events)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (expanded) "Tutup ▲" else "Buka ▼",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (expanded) {
                if (logs.isEmpty()) {
                    Text(
                        text = "Belum ada log aktivitas. Setiap retry, rotasi, dan error akan tercatat di sini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onCopyAll(logs.joinToString("\n")) }, shape = RoundedCornerShape(8.dp)) {
                            Text("Salin Log", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(onClick = onClear, shape = RoundedCornerShape(8.dp)) {
                            Text("Bersihkan", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    logs.take(20).forEach { entry ->
                        Text(
                            text = entry,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = if (entry.contains("ERROR", ignoreCase = true) || entry.contains("TIMEOUT", ignoreCase = true)) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        }
    }
}

