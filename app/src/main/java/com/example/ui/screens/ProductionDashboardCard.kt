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
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductionDashboardCard(
    projects: List<ProductionProject>,
    activityCount: Int,
    onContinueProject: (ProductionProject) -> Unit,
    onMarkEpisodeDone: (String, Int) -> Unit,
    onUpdateStatus: (String, ProjectStatus) -> Unit,
    onToggleChecklistItem: (String, String) -> Unit,
    onAddManualProject: (String, String, Int, String, String, String?) -> Unit,
    onDeleteProject: (String) -> Unit,
    onNewIdeaShortcut: () -> Unit
) {
    var statusFilter by remember { mutableStateOf("ALL") }
    var dashboardTab by remember { mutableStateOf("LIST") } // LIST, CHART, CALENDAR
    var showAddDialog by remember { mutableStateOf(false) }
    var addParentId by remember { mutableStateOf<String?>(null) }

    val totalDoneEps = remember(projects) { projects.sumOf { it.completedEpisodes.distinct().size } }
    val totalTargetEps = remember(projects) { projects.sumOf { it.totalEpisodes } }
    val totalMissingEps = (totalTargetEps - totalDoneEps).coerceAtLeast(0)
    val avgActualPct = remember(projects) {
        if (projects.isEmpty()) 0 else projects.map { it.actualProgressPercent }.average().toInt()
    }

    val mainProjects = remember(projects, statusFilter) {
        projects.filter { p ->
            p.parentProjectId == null && (statusFilter == "ALL" || p.status.name == statusFilter)
        }
    }
    val subProjectsMap = remember(projects) {
        projects.filter { it.parentProjectId != null }.groupBy { it.parentProjectId!! }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Dashboard Produksi Pro v2.12",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Proyek Utama & Sub, Checklist %, Grafik, & Kalender Planner.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // KPI Summary Strip
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DashboardKpiBox(label = "Proyek", value = "${projects.size}", modifier = Modifier.weight(1f))
                DashboardKpiBox(label = "Aktual", value = "$avgActualPct%", modifier = Modifier.weight(1f))
                DashboardKpiBox(label = "Terlewat", value = "$totalMissingEps", modifier = Modifier.weight(1f), highlight = totalMissingEps > 0)
                DashboardKpiBox(label = "Aktivitas", value = "$activityCount", modifier = Modifier.weight(1f))
            }

            // Dashboard View Switcher: Daftar / Grafik / Kalender
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    Triple("LIST", "Daftar (${mainProjects.size})", Icons.Outlined.Checklist),
                    Triple("CHART", "Grafik", Icons.Outlined.Dashboard),
                    Triple("CALENDAR", "Kalender", Icons.Outlined.CalendarMonth)
                ).forEach { (key, lbl, ic) ->
                    val active = dashboardTab == key
                    FilterChip(
                        selected = active,
                        onClick = { dashboardTab = key },
                        leadingIcon = { Icon(ic, contentDescription = null, modifier = Modifier.size(15.dp)) },
                        label = { Text(lbl, maxLines = 1, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.weight(1f),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }

            // Quick Actions
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { addParentId = null; showAddDialog = true },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("dashboard_add_project_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Proyek Utama", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onNewIdeaShortcut,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("dashboard_new_idea_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("+ Ide Baru", maxLines = 1)
                }
            }

            when (dashboardTab) {
                "CHART" -> DashboardAnalyticsSection(projects = projects)
                "CALENDAR" -> ProjectCalendarPlannerCard(
                    projects = projects,
                    onContinueProject = onContinueProject
                )
                else -> {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val filterItems = listOf(
                            "ALL" to "Semua (${projects.count { it.parentProjectId == null }})",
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

                    if (mainProjects.isEmpty()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Belum ada proyek utama di kategori ini. Buat Series Bible/Storyboard di tab Visual, atau tekan \"Proyek Utama\" untuk mulai memantau.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            mainProjects.forEach { proj ->
                                val subs = subProjectsMap[proj.id].orEmpty()
                                ProjectMonitorItem(
                                    project = proj,
                                    subProjects = subs,
                                    isSub = false,
                                    onContinue = { onContinueProject(proj) },
                                    onContinueSub = onContinueProject,
                                    onMarkNextDone = { ep -> onMarkEpisodeDone(proj.id, ep) },
                                    onMarkSubDone = onMarkEpisodeDone,
                                    onToggleChecklist = { itemId -> onToggleChecklistItem(proj.id, itemId) },
                                    onToggleSubChecklist = onToggleChecklistItem,
                                    onCycleStatus = { onUpdateStatus(proj.id, nextStatus(proj.status)) },
                                    onCycleSubStatus = { sub -> onUpdateStatus(sub.id, nextStatus(sub.status)) },
                                    onAddSubProject = { addParentId = proj.id; showAddDialog = true },
                                    onDelete = { onDeleteProject(proj.id) },
                                    onDeleteSub = onDeleteProject
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        val defaultDate = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
        var title by remember { mutableStateOf("") }
        var epCountText by remember { mutableStateOf(if (addParentId == null) "10" else "1") }
        var targetDate by remember { mutableStateOf(defaultDate) }
        var notes by remember { mutableStateOf("") }
        var selectedGenre by remember { mutableStateOf(StudioV2Catalog.videoGenres.first().name) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(if (addParentId == null) "Tambah Proyek Utama" else "Tambah Sub-Proyek") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(if (addParentId == null) "Judul Proyek Utama" else "Judul Sub-Proyek (mis. Trailer / Ep Khusus)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = epCountText,
                            onValueChange = { epCountText = it.filter { c -> c.isDigit() }.take(3) },
                            label = { Text("Episode") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = targetDate,
                            onValueChange = { targetDate = it.take(10) },
                            label = { Text("Target (YYYY-MM-DD)") },
                            singleLine = true,
                            modifier = Modifier.weight(1.4f)
                        )
                    }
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
                        label = { Text("Catatan singkat") },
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
                            onAddManualProject(
                                clean,
                                selectedGenre,
                                epCountText.toIntOrNull()?.coerceIn(1, 100) ?: 1,
                                notes.trim(),
                                targetDate.trim(),
                                addParentId
                            )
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

private fun nextStatus(s: ProjectStatus): ProjectStatus = when (s) {
    ProjectStatus.IDEA -> ProjectStatus.IN_PROGRESS
    ProjectStatus.IN_PROGRESS -> ProjectStatus.PAUSED
    ProjectStatus.PAUSED -> ProjectStatus.COMPLETED
    ProjectStatus.COMPLETED -> ProjectStatus.IN_PROGRESS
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
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProjectMonitorItem(
    project: ProductionProject,
    subProjects: List<ProductionProject> = emptyList(),
    isSub: Boolean = false,
    onContinue: () -> Unit,
    onContinueSub: (ProductionProject) -> Unit = {},
    onMarkNextDone: (Int) -> Unit,
    onMarkSubDone: (String, Int) -> Unit = { _, _ -> },
    onToggleChecklist: (String) -> Unit,
    onToggleSubChecklist: (String, String) -> Unit = { _, _ -> },
    onCycleStatus: () -> Unit,
    onCycleSubStatus: (ProductionProject) -> Unit = {},
    onAddSubProject: () -> Unit = {},
    onDelete: () -> Unit,
    onDeleteSub: (String) -> Unit = {}
) {
    val nextEp = project.nextMissingEpisode
    var showChecklist by remember { mutableStateOf(false) }
    var showSubs by remember { mutableStateOf(true) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = if (isSub) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(if (isSub) 12.dp else 14.dp),
        border = BorderStroke(1.dp, if (isSub) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(if (isSub) 10.dp else 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                            text = if (isSub) "↳ ${project.title}" else project.title,
                            style = if (isSub) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = buildString {
                                append(project.genre)
                                if (project.targetDate.isNotBlank()) append(" • 📅 ${project.targetDate}")
                            },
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

            // Progress Bar (Actual % = Ep + Checklist)
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = "Ep ${project.completedEpisodes.distinct().size}/${project.totalEpisodes} • Checklist ${project.checklist.count { it.done }}/${project.checklist.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Aktual ${project.actualProgressPercent}%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                LinearProgressIndicator(
                    progress = { project.actualProgressPercent / 100f },
                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50))
                )
            }

            // Toggleable Checklist per Tahap Produksi
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showChecklist = !showChecklist }
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Checklist Progres (${project.checklistPercent}%)",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Icon(
                    imageVector = if (showChecklist) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = "Buka checklist",
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            if (showChecklist) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    project.checklist.forEach { item ->
                        FilterChip(
                            selected = item.done,
                            onClick = { onToggleChecklist(item.id) },
                            leadingIcon = if (item.done) {
                                { Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                            } else null,
                            label = { Text(item.label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }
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
                        onClick = { onMarkNextDone(nextEp) },
                        modifier = Modifier.height(48.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Ep $nextEp ✓", maxLines = 1)
                    }
                }
                if (!isSub) {
                    OutlinedButton(
                        onClick = onAddSubProject,
                        modifier = Modifier.height(48.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("+ Sub", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Hapus proyek", tint = MaterialTheme.colorScheme.error)
                }
            }

            // Sub-Projects Nested Hierarchy
            if (!isSub && subProjects.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showSubs = !showSubs }
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Sub-Proyek (${subProjects.size})",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Icon(
                        imageVector = if (showSubs) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = "Tampilkan sub-proyek",
                        modifier = Modifier.size(16.dp)
                    )
                }
                if (showSubs) {
                    Column(
                        modifier = Modifier.padding(start = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        subProjects.forEach { sub ->
                            ProjectMonitorItem(
                                project = sub,
                                isSub = true,
                                onContinue = { onContinueSub(sub) },
                                onMarkNextDone = { ep -> onMarkSubDone(sub.id, ep) },
                                onToggleChecklist = { itemId -> onToggleSubChecklist(sub.id, itemId) },
                                onCycleStatus = { onCycleSubStatus(sub) },
                                onDelete = { onDeleteSub(sub.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}
