package com.example.ui.screens

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.CharacterDnaProfile
import com.example.data.DracinConcept
import com.example.data.ModestyMode
import com.example.data.StudioV2Catalog
import com.example.data.VisualStylePreset
import com.example.data.buildTurnaroundSheetPrompt
import com.example.ui.GenUiState
import com.example.ui.components.StudioPillBadge
import com.example.ui.components.copyTextToClipboard

fun saveBitmapToGallery(context: Context, bitmap: Bitmap, title: String): Boolean {
    return runCatching {
        val filename = "${title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(40)}_${System.currentTimeMillis()}.png"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, filename)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/DakwahStudio")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: return false
        context.contentResolver.openOutputStream(uri)?.use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        } ?: return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            context.contentResolver.update(uri, values, null, null)
        }
        true
    }.getOrDefault(false)
}

@Composable
fun DracinPipelineCard(
    selectedDramaGenre: String,
    blockCount: Int,
    panelsPerBlock: Int,
    culturalTheme: String,
    location: String,
    audience: String,
    mood: String,
    onSelectDramaGenre: (String) -> Unit,
    onSelectBlockCount: (Int) -> Unit,
    onSelectPanelsPerBlock: (Int) -> Unit,
    onCulturalThemeChange: (String) -> Unit,
    onLocationChange: (String) -> Unit,
    onAudienceChange: (String) -> Unit,
    onMoodChange: (String) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            StudioPillBadge(
                text = "AUTO-DRACIN • $blockCount Blok × $panelsPerBlock Panel",
                leadingIcon = Icons.Outlined.AutoAwesome,
                isAccent = true
            )
            Text(
                text = "Tulis 1 ide di atas lalu jalankan Full Auto Pipeline: otomatis buat Genre, Karakter/Wardrobe DNA, Ringkasan Blok A–F, Poster 9:16 & Storyboard!",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Blok:", style = MaterialTheme.typography.labelSmall)
                listOf(2, 3, 4, 5, 6).forEach { b ->
                    FilterChip(
                        selected = blockCount == b,
                        onClick = { onSelectBlockCount(b) },
                        label = { Text("$b") }
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Panel:", style = MaterialTheme.typography.labelSmall)
                listOf(3, 4, 5, 6).forEach { p ->
                    FilterChip(
                        selected = panelsPerBlock == p,
                        onClick = { onSelectPanelsPerBlock(p) },
                        label = { Text("$p") }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Genre Drama (19 Pilihan + Otomatis AI)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Surface(color = MaterialTheme.colorScheme.primary, shape = RoundedCornerShape(50)) {
                    val activeLabel = selectedDramaGenre.ifBlank { "Otomatis AI" }
                    Text(
                        text = "✓ ${activeLabel.take(18)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    val autoActive = selectedDramaGenre.isBlank()
                    Surface(
                        modifier = Modifier
                            .width(196.dp)
                            .clickable { onSelectDramaGenre("") },
                        color = if (autoActive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            if (autoActive) 2.dp else 1.dp,
                            if (autoActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Brush.linearGradient(listOf(Color(0xFF0B4232), Color(0xFF10B981)))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("✨", style = MaterialTheme.typography.titleSmall)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    if (autoActive) {
                                        Text("✓ AKTIF", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    }
                                    Text("Otomatis AI", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Text(
                                text = "AI memilih genre drama paling cocok otomatis dari premis cerita Anda.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                items(StudioV2Catalog.dramaGenreOptions, key = { it.name }) { opt ->
                    val isSelected = selectedDramaGenre == opt.name
                    Surface(
                        modifier = Modifier
                            .width(196.dp)
                            .clickable { onSelectDramaGenre(opt.name) },
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            if (isSelected) 2.dp else 1.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Brush.linearGradient(listOf(Color(opt.colorStart), Color(opt.colorEnd)))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(opt.icon, style = MaterialTheme.typography.titleSmall)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    if (isSelected) {
                                        Text("✓ AKTIF", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    }
                                    Text(opt.name, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Text(
                                text = opt.desc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            OutlinedTextField(
                value = culturalTheme,
                onValueChange = onCulturalThemeChange,
                label = { Text("Tema Budaya / Agama / Outfit") },
                placeholder = { Text("Cth: Islami Modern, Nusantara Elegan...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("dracin_cultural_input"),
                shape = RoundedCornerShape(12.dp)
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = location,
                    onValueChange = onLocationChange,
                    label = { Text("Lokasi") },
                    placeholder = { Text("Cth: Jakarta / Observatorium") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = mood,
                    onValueChange = onMoodChange,
                    label = { Text("Mood") },
                    placeholder = { Text("Cth: Tegang, Hangat") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                )
            }
            OutlinedTextField(
                value = audience,
                onValueChange = onAudienceChange,
                label = { Text("Target Audiens (opsional)") },
                placeholder = { Text("Cth: Gen-Z, Keluarga Muslim...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
        }
    }
}

@Composable
fun DracinConceptCard(
    concept: DracinConcept,
    onOpenFlow: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StudioPillBadge(text = "AUTO-DRACIN CONCEPT", isAccent = true)
                StudioPillBadge(text = concept.genre)
            }
            Text(concept.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            if (concept.tropes.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(concept.tropes) { trope ->
                        StudioPillBadge(text = trope)
                    }
                }
            }
            Text(concept.dramaticMatrix, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (concept.wardrobeDna.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("WARDROBE & BUDAYA DNA", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text(concept.wardrobeDna, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            concept.blocks.forEach { blk ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Blok ${blk.blockCode}: ${blk.title}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                        Text(blk.summary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if (concept.posterPrompt916En.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("PROMPT POSTER 9:16 (EN)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Text(concept.posterPrompt916En, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    copyTextToClipboard(context, "Poster 9:16", concept.posterPrompt916En)
                                    onShowMessage("Prompt poster 9:16 disalin.")
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Outlined.ContentCopy, null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Salin")
                            }
                            OutlinedButton(
                                onClick = { onOpenFlow(concept.posterPrompt916En) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.OpenInNew, null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Flow")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FullNarasiTtsCard(
    narrationText: String,
    onSendToVoiceTab: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    if (narrationText.isBlank()) return
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            StudioPillBadge(text = "Full Narasi (TTS Ready)", leadingIcon = Icons.Outlined.RecordVoiceOver)
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = narrationText.take(600) + if (narrationText.length > 600) "\n..." else "",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(10.dp)
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        copyTextToClipboard(context, "Full Narasi", narrationText)
                        onShowMessage("Full narasi TTS disalin.")
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Outlined.ContentCopy, null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Salin Semua", maxLines = 1)
                }
                Button(
                    onClick = { onSendToVoiceTab(narrationText) },
                    modifier = Modifier.weight(1f).testTag("send_full_narasi_tts_button"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Outlined.RecordVoiceOver, null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Kirim ke Suara", maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun TurnaroundSheetDialog(
    character: CharacterDnaProfile,
    modestyMode: ModestyMode,
    visualStyle: VisualStylePreset,
    sheetImageState: GenUiState<Bitmap>,
    onRenderSheet: (String) -> Unit,
    onOpenFlow: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val prompt = remember(character, modestyMode, visualStyle) {
        buildTurnaroundSheetPrompt(character, modestyMode, visualStyle)
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.padding(18.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StudioPillBadge(text = "Turnaround Sheet 4-Sudut", leadingIcon = Icons.Outlined.GridView, isAccent = true)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "Tutup")
                    }
                }
                Text("${character.name} (${character.role})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Mode aktif: ${modestyMode.label}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                when (sheetImageState) {
                    is GenUiState.Loading -> Box(
                        modifier = Modifier.fillMaxWidth().height(160.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                    is GenUiState.Success -> {
                        Image(
                            bitmap = sheetImageState.data.asImageBitmap(),
                            contentDescription = "Turnaround ${character.name}",
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)),
                            contentScale = ContentScale.FillWidth
                        )
                        OutlinedButton(
                            onClick = {
                                val ok = saveBitmapToGallery(context, sheetImageState.data, "turnaround_${character.name}")
                                onShowMessage(if (ok) "Turnaround disimpan ke Galeri." else "Gagal menyimpan gambar.")
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Outlined.Download, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Simpan Sheet ke Galeri")
                        }
                    }
                    is GenUiState.Error -> Text(sheetImageState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    GenUiState.Idle -> Unit
                }
                Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(12.dp)) {
                    Text(
                        text = prompt,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            copyTextToClipboard(context, "Turnaround ${character.name}", prompt)
                            onShowMessage("Prompt turnaround disalin.")
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.ContentCopy, null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Salin")
                    }
                    OutlinedButton(
                        onClick = { onOpenFlow(prompt) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.OpenInNew, null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Flow")
                    }
                }
                Button(
                    onClick = { onRenderSheet(prompt) },
                    enabled = sheetImageState !is GenUiState.Loading,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Refresh, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Render Turnaround Sheet")
                }
            }
        }
    }
}

@Composable
fun ImageZoomDialog(
    bitmap: Bitmap,
    title: String,
    onDownload: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            modifier = Modifier.fillMaxWidth().padding(12.dp).background(Color(0xEE081812), RoundedCornerShape(20.dp)).padding(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(title, style = MaterialTheme.typography.titleSmall, color = Color(0xFFFBF8F1))
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "Tutup", tint = Color(0xFFFBF8F1))
                    }
                }
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = title,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)),
                    contentScale = ContentScale.FillWidth
                )
                Button(onClick = onDownload, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.Download, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Simpan ke Galeri")
                }
            }
        }
    }
}

@Composable
fun PromptEditDialog(
    initialPrompt: String,
    title: String,
    onApplyAndRegenerate: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember(initialPrompt) { mutableStateOf(initialPrompt) }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Outlined.Edit, null, tint = MaterialTheme.colorScheme.primary)
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Batal")
                    }
                    Button(
                        onClick = { onApplyAndRegenerate(draft.trim()) },
                        enabled = draft.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Render Ulang")
                    }
                }
            }
        }
    }
}
