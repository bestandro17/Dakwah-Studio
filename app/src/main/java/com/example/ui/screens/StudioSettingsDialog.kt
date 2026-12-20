package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.APP_VERSION
import com.example.data.ModestyMode
import com.example.data.StudioMode
import com.example.data.StudioV2Catalog
import com.example.ui.components.StudioPillBadge

@Composable
fun StudioSettingsDialog(
    studioMode: StudioMode,
    modestyMode: ModestyMode,
    imageEngine: com.example.data.ImageEngineBackend,
    cloudflareWorkersText: String,
    cfTestStatus: String?,
    onSelectStudioMode: (StudioMode) -> Unit,
    onSelectModestyMode: (ModestyMode) -> Unit,
    onSelectImageEngine: (com.example.data.ImageEngineBackend) -> Unit,
    onCloudflareWorkersChange: (String) -> Unit,
    onTestCloudflareWorkers: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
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
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Mode & Info Update",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "Tutup")
                    }
                }

                // Studio Mode A/B/C
                Text(
                    text = "Mode Produksi Studio (Opsi A / B / C)",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                StudioMode.entries.forEach { mode ->
                    val selected = mode == studioMode
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectStudioMode(mode) }
                            .testTag("mode_option_${mode.name.lowercase()}"),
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (selected) {
                                        Icon(
                                            Icons.Outlined.CheckCircle,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Text(
                                        text = "${mode.code} • ${mode.label}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                StudioPillBadge(text = mode.requirement, isAccent = mode == StudioMode.MODE_B_AI_IMAGE)
                            }
                            Text(
                                text = mode.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Image Generator Backend (3 options)
                Text(
                    text = "Engine Generator Gambar (3 Pilihan)",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                com.example.data.ImageEngineBackend.entries.forEach { eng ->
                    val selected = eng == imageEngine
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectImageEngine(eng) }
                            .testTag("image_engine_${eng.name.lowercase()}"),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            if (selected) 1.5.dp else 1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(eng.label, style = MaterialTheme.typography.titleSmall)
                                StudioPillBadge(text = eng.badge, isAccent = eng == com.example.data.ImageEngineBackend.CLOUDFLARE_WORKER)
                            }
                            Text(eng.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                // Cloudflare Workers AI 10-Account Pool (Direct API & Token OR optional Custom Worker URL)
                val savedCfEntries = remember(cloudflareWorkersText) {
                    com.example.data.CloudflareImageClient.parseWorkerEntries(cloudflareWorkersText.lines())
                }
                var cfApiTokenInput by remember { mutableStateOf("") }
                var cfAccountIdInput by remember { mutableStateOf("") }
                var cfCustomUrlInput by remember { mutableStateOf("") }
                var cfLocalError by remember { mutableStateOf<String?>(null) }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "⚡ Cloudflare Workers AI (FLUX.1)",
                                style = MaterialTheme.typography.titleSmall
                            )
                            StudioPillBadge(
                                text = "${savedCfEntries.size}/10 Akun",
                                isAccent = savedCfEntries.isNotEmpty()
                            )
                        }
                        Text(
                            text = "Direkomendasikan di Android: langsung pakai Account ID (32 karakter) + API Token (tanpa perlu Worker & anti blokir workers.dev).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        androidx.compose.material3.OutlinedTextField(
                            value = cfApiTokenInput,
                            onValueChange = { cfApiTokenInput = it; cfLocalError = null },
                            label = { Text("Cloudflare API Token (Workers AI)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("cf_token_input"),
                            shape = RoundedCornerShape(10.dp)
                        )
                        androidx.compose.material3.OutlinedTextField(
                            value = cfAccountIdInput,
                            onValueChange = { cfAccountIdInput = it; cfLocalError = null },
                            label = { Text("Cloudflare Account ID (32 karakter hex)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("cf_account_id_input"),
                            shape = RoundedCornerShape(10.dp)
                        )
                        androidx.compose.material3.OutlinedTextField(
                            value = cfCustomUrlInput,
                            onValueChange = { cfCustomUrlInput = it; cfLocalError = null },
                            label = { Text("URL Worker Custom (opsional)") },
                            placeholder = { Text("https://worker.domainanda.com") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("cf_custom_url_input"),
                            shape = RoundedCornerShape(10.dp)
                        )
                        if (cfLocalError != null) {
                            Text(
                                text = "⚠️ $cfLocalError",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            androidx.compose.material3.OutlinedButton(
                                onClick = onTestCloudflareWorkers,
                                modifier = Modifier.weight(1f).testTag("test_cf_worker_button"),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("⚡ Tes Semua", style = MaterialTheme.typography.labelMedium)
                            }
                            androidx.compose.material3.Button(
                                onClick = {
                                    if (savedCfEntries.size >= 10) {
                                        cfLocalError = "Maksimal 10 akun Cloudflare tersimpan."
                                        return@Button
                                    }
                                    val res = com.example.data.CloudflareImageClient.formatAccountLine(
                                        accountId = cfAccountIdInput,
                                        apiToken = cfApiTokenInput,
                                        customWorkerUrl = cfCustomUrlInput
                                    )
                                    res.onSuccess { line ->
                                        val updated = (savedCfEntries.map { it.rawLine } + line)
                                            .distinct()
                                            .take(10)
                                            .joinToString("\n")
                                        onCloudflareWorkersChange(updated)
                                        cfApiTokenInput = ""
                                        cfAccountIdInput = ""
                                        cfCustomUrlInput = ""
                                        cfLocalError = null
                                    }.onFailure { err ->
                                        cfLocalError = err.message
                                    }
                                },
                                modifier = Modifier.weight(1.2f).testTag("add_cf_account_button"),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("+ Simpan Akun", style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        if (!cfTestStatus.isNullOrBlank()) {
                            Text(
                                text = cfTestStatus,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        if (savedCfEntries.isNotEmpty()) {
                            savedCfEntries.forEachIndexed { idx, entry ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Akun #${idx + 1} • ${entry.displayTitle}",
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                            Text(
                                                text = "Token: ${entry.maskedToken}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        androidx.compose.material3.TextButton(
                                            onClick = {
                                                val updated = savedCfEntries
                                                    .filterIndexed { i, _ -> i != idx }
                                                    .joinToString("\n") { it.rawLine }
                                                onCloudflareWorkersChange(updated)
                                            }
                                        ) {
                                            Text("Hapus", color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Modesty / Faceless toggle
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Preferensi Visual Muslim / Wajah",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                ModestyMode.entries.forEach { m ->
                    val selected = m == modestyMode
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectModestyMode(m) }
                            .testTag("modesty_option_${m.name.lowercase()}"),
                        color = if (selected) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = m.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = m.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // API key note for Android vs Web
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Info,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Catatan: Android memakai Firebase AI Logic + App Check otomatis. Untuk rotasi 10 Gemini API Key pribadi, template kode Cloudflare Worker, PWA Install App & ekspor video .webm, gunakan versi Web Statis.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Version history
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Riwayat Versi (Info Update)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    StudioPillBadge(text = APP_VERSION, isAccent = true)
                }

                StudioV2Catalog.changelog.forEach { entry ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = entry.version,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = entry.date,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = entry.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
