package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ProductionProject
import com.example.data.ProjectStatus
import com.example.data.StudioV2Catalog

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductionDashboardCard(
    projects: List<ProductionProject>,
    activityCount: Int,
    onContinueProject: (ProductionProject) -> Unit,
    onMarkEpisodeDone: (String, Int) -> Unit,
    onUpdateStatus: (String, ProjectStatus) -> Unit,
    onAddManualProject: (String, String, Int, String) -> Unit,
    onDeleteProject: (String) -> Unit,
    onNewIdeaShortcut: () -> Unit
) {
    var statusFilter by remember { mutableStateOf("ALL") }
    var showAddDialog by remember { mutableStateOf(false) }

    val totalDoneEps = remember(projects) { projects.sumOf { it.completedEpisodes.distinct().size } }
    val totalTargetEps = remember(projects) { projects.sumOf { it.totalEpisodes } }
    val totalMissingEps = (totalTargetEps - totalDoneEps).coerceAtLeast(0)

    val filtered = remember(projects, statusFilter) {
        if (statusFilter == "ALL") projects
        else projects.filter { it.status.name == statusFilter }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Dashboard,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Dashboard Produksi & Monitoring",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Pantau progres serial, episode terlewat, & lanjutkan cepat.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // KPI Summary Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DashboardKpiBox(label = "Proyek", value = "${projects.size}", modifier = Modifier.weight(1f))
                DashboardKpiBox(label = "Ep Selesai", value = "$totalDoneEps/$totalTargetEps", modifier = Modifier.weight(1f))
                DashboardKpiBox(label = "Terlewat", value = "$totalMissingEps", modifier = Modifier.weight(1f), highlight = totalMissingEps > 0)
                DashboardKpiBox(label = "Aktivitas", value = "$activityCount", modifier = Modifier.weight(1f))
            }

            // Quick Actions
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("dashboard_add_project_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Catat Proyek", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onNewIdeaShortcut,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("dashboard_new_idea_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("+ Ide Baru", maxLines = 1)
                }
            }

            // Filter Status Chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val filterItems = listOf(
                    "ALL" to "Semua (${projects.size})",
                    ProjectStatus.IN_PROGRESS.name to "Berjalan",
                    ProjectStatus.COMPLETED.name to "Selesai",
                    ProjectStatus.PAUSED.name to "Jeda",
                    ProjectStatus.IDEA.name to "Ide"
                )
                items(filterItems) { (key, lbl) ->
                    val active = statusFilter == key
                    FilterChip(
                        selected = active,
                        onClick = { statusFilter = key },
                        leadingIcon = if (active) {
                            { Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                        } else null,
                        label = { Text(lbl, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }

            if (filtered.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Belum ada proyek di kategori ini. Buat Series Bible / Storyboard di tab Video, atau tekan \"Catat Proyek\" untuk memantau progres secara manual.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    filtered.forEach { proj ->
                        ProjectMonitorItem(
                            project = proj,
                            onContinue = { onContinueProject(proj) },
                            onMarkNextDone = {
                                proj.nextMissingEpisode?.let { ep -> onMarkEpisodeDone(proj.id, ep) }
                            },
                            onCycleStatus = {
                                val next = when (proj.status) {
                                    ProjectStatus.IDEA -> ProjectStatus.IN_PROGRESS
                                    ProjectStatus.IN_PROGRESS -> ProjectStatus.PAUSED
                                    ProjectStatus.PAUSED -> ProjectStatus.COMPLETED
                                    ProjectStatus.COMPLETED -> ProjectStatus.IN_PROGRESS
                                }
                                onUpdateStatus(proj.id, next)
                            },
                            onDelete = { onDeleteProject(proj.id) }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var epCountText by remember { mutableStateOf("10") }
        var notes by remember { mutableStateOf("") }
        var selectedGenre by remember { mutableStateOf(StudioV2Catalog.videoGenres.first().name) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Catat Proyek Produksi Baru") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Judul Proyek / Serial") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = epCountText,
                        onValueChange = { epCountText = it.filter { c -> c.isDigit() }.take(3) },
                        label = { Text("Target Episode (1–100)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(StudioV2Catalog.videoGenres.take(16), key = { it.id }) { g ->
                            FilterChip(
                                selected = selectedGenre == g.name,
                                onClick = { selectedGenre = g.name },
                                label = { Text("${g.icon} ${g.name.substringBefore(" ")}", maxLines = 1) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Catatan singkat / ide lanjut") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = title.trim()
                        if (clean.isNotEmpty()) {
                            onAddManualProject(clean, selectedGenre, epCountText.toIntOrNull()?.coerceIn(1, 100) ?: 10, notes.trim())
                            showAddDialog = false
                        }
                    }
                ) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun DashboardKpiBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false
) {
    Surface(
        modifier = modifier,
        color = if (highlight) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (highlight) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ProjectMonitorItem(
    project: ProductionProject,
    onContinue: () -> Unit,
    onMarkNextDone: () -> Unit,
    onCycleStatus: () -> Unit,
    onDelete: () -> Unit
) {
    val nextEp = project.nextMissingEpisode
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(project.genreIcon, style = MaterialTheme.typography.titleMedium)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = project.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${project.genre} • ${project.formatLabel}${if (project.updatedAt.isNotBlank()) " • ${project.updatedAt}" else ""}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    modifier = Modifier.clickable { onCycleStatus() },
                    color = if (project.status == ProjectStatus.COMPLETED) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "${project.status.icon} ${project.status.label}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (project.status == ProjectStatus.COMPLETED) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${project.completedEpisodes.distinct().size} / ${project.totalEpisodes} Episode (${project.progressPercent}%)",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (nextEp != null) "Terlewat: Ep $nextEp" else "✓ Lengkap!",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (nextEp != null) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                    )
                }
                LinearProgressIndicator(
                    progress = { project.progressPercent / 100f },
                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50))
                )
            }

            if (project.notes.isNotBlank()) {
                Text(
                    text = project.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onContinue,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (nextEp != null) "Lanjut Ep $nextEp" else "Buka", maxLines = 1)
                }
                if (nextEp != null) {
                    OutlinedButton(
                        onClick = onMarkNextDone,
                        modifier = Modifier.height(48.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Outlined.Check, contentDescription = "Tandai selesai", modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Ep $nextEp ✓", maxLines = 1)
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Hapus proyek", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
