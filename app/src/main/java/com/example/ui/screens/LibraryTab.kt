package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ActivityLogEntry
import com.example.data.BrandKit
import com.example.data.ContentTone
import com.example.data.DakwahDraft
import com.example.data.DraftType
import com.example.data.DriveProjectFile
import com.example.data.ProductionProject
import com.example.data.ProjectStatus
import com.example.ui.LibraryUiState
import com.example.ui.components.DraftTypeBadge
import com.example.ui.components.StudioEmptyStateCard
import com.example.ui.components.StudioErrorCard
import com.example.ui.components.StudioLoadingCard
import com.example.ui.components.StudioSectionHeader
import com.example.ui.components.copyTextToClipboard
import com.example.ui.components.shareText

private enum class LibraryFilter(val label: String) {
    ALL("Semua"),
    IDEA("Ide"),
    SCRIPT("Narasi"),
    VISUAL("Visual"),
    FAVORITE("Favorit")
}

@Composable
fun LibraryTab(
    brandKit: BrandKit,
    libraryState: LibraryUiState,
    userEmail: String?,
    activityLog: List<ActivityLogEntry>,
    productionProjects: List<ProductionProject>,
    driveProjectFiles: List<DriveProjectFile> = emptyList(),
    driveSyncBusy: Boolean,
    driveSyncStatus: String?,
    onSaveBrandKit: (String, String, String, ContentTone, String) -> Unit,
    onToggleFavorite: (DakwahDraft) -> Unit,
    onDeleteDraft: (DakwahDraft) -> Unit,
    onContinueProject: (ProductionProject) -> Unit,
    onMarkProjectEpisodeDone: (String, Int) -> Unit,
    onUpdateProjectStatus: (String, ProjectStatus) -> Unit,
    onToggleProjectChecklistItem: (String, String) -> Unit = { _, _ -> },
    onAddManualProject: (String, String, Int, String, String, String?) -> Unit,
    onDeleteProject: (String) -> Unit,
    onNewIdeaShortcut: () -> Unit,
    onBackupToDrive: (List<DakwahDraft>) -> Unit,
    onRestoreFromDrive: (List<DakwahDraft>) -> Unit,
    onListDriveProjects: () -> Unit = {},
    onLoadDriveProject: (String) -> Unit = {},
    onExportBackup: (List<DakwahDraft>) -> Unit,
    onSignOut: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(LibraryFilter.ALL) }
    var showBrandEditor by remember { mutableStateOf(false) }
    var showActivityLog by remember { mutableStateOf(false) }
    var openedDraft by remember { mutableStateOf<DakwahDraft?>(null) }
    val currentDrafts = (libraryState as? LibraryUiState.Success)?.drafts.orEmpty()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // White-label Brand Kit Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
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
                            Icon(
                                imageVector = Icons.Outlined.Verified,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "BRAND KIT WHITE-LABEL",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondaryContainer
                            )
                        }
                        IconButton(onClick = onSignOut) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Logout,
                                contentDescription = "Keluar akun",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }

                    Text(
                        text = brandKit.studioName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Text(
                        text = "${brandKit.accountHandle} • ${ContentTone.fromRaw(brandKit.defaultTone).label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondaryContainer
                    )
                    if (brandKit.tagline.isNotBlank()) {
                        Text(
                            text = brandKit.tagline,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                        )
                    }

                    if (!userEmail.isNullOrBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "Google: $userEmail",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = { showBrandEditor = true },
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("edit_brand_kit_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Edit Brand",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                        Surface(
                            onClick = { onExportBackup(currentDrafts) },
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_backup_drive_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CloudUpload,
                                    contentDescription = "Backup ke Drive",
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Share JSON",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }

        // Google Drive Cloud Backup & Restore Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CloudDone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Google Drive: Folder 'Dakwah Studio AI'",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Lokasi: My Drive / Dakwah Studio AI (dakwah-studio-backup.json & file projek_*.json penuh siap dimuat & diedit ulang).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (!driveSyncStatus.isNullOrBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = driveSyncStatus,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onBackupToDrive(currentDrafts) },
                            enabled = !driveSyncBusy,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("drive_backup_now_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (driveSyncBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Simpan ke Drive", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onRestoreFromDrive(currentDrafts) },
                            enabled = !driveSyncBusy,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("drive_restore_now_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pulihkan", maxLines = 1)
                        }
                    }
                    OutlinedButton(
                        onClick = onListDriveProjects,
                        enabled = !driveSyncBusy,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("drive_list_projects_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Muat & Edit Proyek dari Drive (${driveProjectFiles.size})", maxLines = 1)
                    }
                    if (driveProjectFiles.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            driveProjectFiles.forEach { file ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = !driveSyncBusy) { onLoadDriveProject(file.id) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = file.name.removePrefix("projek_").removeSuffix(".json").replace('_', ' '),
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (file.modifiedTime.isNotBlank()) {
                                                Text(
                                                    text = "Diubah: ${file.modifiedTime}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Text(
                                            text = "Edit →",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // v2.12.0 Dashboard Produksi Pro (Main/Sub, Checklist %, Grafik, Kalender)
        item {
            ProductionDashboardCard(
                projects = productionProjects,
                activityCount = activityLog.size,
                onContinueProject = onContinueProject,
                onMarkEpisodeDone = onMarkProjectEpisodeDone,
                onUpdateStatus = onUpdateProjectStatus,
                onToggleChecklistItem = onToggleProjectChecklistItem,
                onAddManualProject = onAddManualProject,
                onDeleteProject = onDeleteProject,
                onNewIdeaShortcut = onNewIdeaShortcut
            )
        }

        // Collapsible Production Activity Log Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showActivityLog = !showActivityLog }
                            .padding(vertical = 4.dp)
                            .testTag("toggle_activity_log_button"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Riwayat Aktivitas Produksi (${activityLog.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Icon(
                            imageVector = if (showActivityLog) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = "Tampilkan riwayat aktivitas",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (showActivityLog) {
                        Spacer(modifier = Modifier.height(8.dp))
                        if (activityLog.isEmpty()) {
                            Text(
                                text = "Belum ada aktivitas pada sesi ini. Setiap Storyboard, Series Bible, Auto-Dracin, dan simpanan draf akan tercatat otomatis di sini.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                activityLog.take(20).forEach { entry ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Text(
                                                text = entry.timestamp,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${entry.category} • ${entry.title}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (entry.detail.isNotBlank()) {
                                                    Text(
                                                        text = entry.detail,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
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
        }

        // Search & Filter Controls
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                StudioSectionHeader(
                    title = "Pustaka Draf Cloud",
                    subtitle = "Semua ide, naskah, dan prompt yang Anda simpan tersinkronisasi aman"
                )
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("library_search_input"),
                    leadingIcon = {
                        Icon(Icons.Outlined.Search, contentDescription = "Cari draf")
                    },
                    placeholder = { Text("Cari judul atau framework...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    )
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(LibraryFilter.entries) { filter ->
                        FilterChip(
                            selected = activeFilter == filter,
                            onClick = { activeFilter = filter },
                            label = { Text(filter.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }
            }
        }

        when (libraryState) {
            LibraryUiState.Loading -> {
                item {
                    StudioLoadingCard(message = "Memuat pustaka draf Anda...")
                }
            }

            is LibraryUiState.Error -> {
                item {
                    StudioErrorCard(message = libraryState.message)
                }
            }

            is LibraryUiState.Success -> {
                val filtered = libraryState.drafts.filter { draft ->
                    val typeOk = when (activeFilter) {
                        LibraryFilter.ALL -> true
                        LibraryFilter.IDEA -> draft.draftType == DraftType.IDEA.name
                        LibraryFilter.SCRIPT -> draft.draftType == DraftType.SCRIPT.name
                        LibraryFilter.VISUAL -> draft.draftType == DraftType.VISUAL_PROMPT.name
                        LibraryFilter.FAVORITE -> draft.favorite
                    }
                    val query = searchQuery.trim()
                    val queryOk = query.isEmpty() ||
                        draft.title.contains(query, ignoreCase = true) ||
                        draft.framework.contains(query, ignoreCase = true) ||
                        draft.category.contains(query, ignoreCase = true)
                    typeOk && queryOk
                }

                if (filtered.isEmpty()) {
                    item {
                        StudioEmptyStateCard(
                            icon = Icons.Outlined.BookmarkBorder,
                            title = if (libraryState.drafts.isEmpty()) "Pustaka masih kosong" else "Tidak ada hasil cocok",
                            description = if (libraryState.drafts.isEmpty()) {
                                "Simpan ide, naskah carousel, atau prompt visual dari tab Studio agar tersimpan rapi di sini."
                            } else {
                                "Coba ubah filter atau kata kunci pencarian Anda."
                            }
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { draft ->
                        SavedDraftCard(
                            draft = draft,
                            onOpen = { openedDraft = draft },
                            onToggleFavorite = { onToggleFavorite(draft) },
                            onCopy = {
                                copyTextToClipboard(context, draft.title, draft.content)
                                onShowMessage("Isi draf disalin.")
                            },
                            onDelete = { onDeleteDraft(draft) }
                        )
                    }
                }
            }
        }
    }

    if (showBrandEditor) {
        BrandKitDialog(
            initial = brandKit,
            onDismiss = { showBrandEditor = false },
            onSave = { name, handle, tagline, tone, cta ->
                onSaveBrandKit(name, handle, tagline, tone, cta)
                showBrandEditor = false
            }
        )
    }

    openedDraft?.let { draft ->
        DraftDetailDialog(
            draft = draft,
            onDismiss = { openedDraft = null },
            onCopy = {
                copyTextToClipboard(context, draft.title, draft.content)
                onShowMessage("Draf disalin ke clipboard.")
            },
            onShare = {
                shareText(context, draft.title, draft.content)
            },
            onDelete = {
                onDeleteDraft(draft)
                openedDraft = null
            }
        )
    }
}

@Composable
private fun SavedDraftCard(
    draft: DakwahDraft,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit
) {
    val draftType = DraftType.fromRaw(draft.draftType)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                    DraftTypeBadge(type = draftType)
                    if (draft.framework.isNotBlank()) {
                        Text(
                            text = draft.framework,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (draft.favorite) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Favorit",
                        tint = if (draft.favorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Text(
                text = draft.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = draft.content,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = draft.category,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                Row {
                    IconButton(onClick = onCopy) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = "Salin draf",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Hapus draf",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BrandKitDialog(
    initial: BrandKit,
    onDismiss: () -> Unit,
    onSave: (String, String, String, ContentTone, String) -> Unit
) {
    BackHandler(onBack = onDismiss)
    var studioName by remember { mutableStateOf(initial.studioName) }
    var accountHandle by remember { mutableStateOf(initial.accountHandle) }
    var tagline by remember { mutableStateOf(initial.tagline) }
    var defaultCta by remember { mutableStateOf(initial.defaultCta) }
    var selectedTone by remember { mutableStateOf(ContentTone.fromRaw(initial.defaultTone)) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(26.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Kustomisasi Brand Kit",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "Tutup")
                    }
                }
                Text(
                    text = "Ubah identitas studio ini sesuai merek Anda atau klien pembeli lisensi Anda.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = studioName,
                    onValueChange = { if (it.length <= 60) studioName = it },
                    label = { Text("Nama Studio / Channel") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = accountHandle,
                    onValueChange = { if (it.length <= 50) accountHandle = it },
                    label = { Text("Handle / Watermark") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tagline,
                    onValueChange = { if (it.length <= 120) tagline = it },
                    label = { Text("Tagline Singkat") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Gaya Bahasa Default",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ContentTone.entries) { tone ->
                        FilterChip(
                            selected = selectedTone == tone,
                            onClick = { selectedTone = tone },
                            label = { Text(tone.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = defaultCta,
                    onValueChange = { if (it.length <= 200) defaultCta = it },
                    label = { Text("CTA Penutup Default") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = {
                        if (studioName.isNotBlank()) {
                            onSave(studioName, accountHandle, tagline, selectedTone, defaultCta)
                        }
                    },
                    enabled = studioName.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_brand_kit_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Simpan Brand Kit")
                }
            }
        }
    }
}

@Composable
private fun DraftDetailDialog(
    draft: DakwahDraft,
    onDismiss: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 28.dp),
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(26.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DraftTypeBadge(type = DraftType.fromRaw(draft.draftType))
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "Tutup")
                    }
                }
                Text(
                    text = draft.title,
                    style = MaterialTheme.typography.headlineSmall
                )
                if (draft.framework.isNotBlank() || draft.category.isNotBlank()) {
                    Text(
                        text = listOf(draft.category, draft.framework).filter { it.isNotBlank() }.joinToString(" • "),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            MaterialTheme.colorScheme.surfaceContainerLow,
                            RoundedCornerShape(14.dp)
                        )
                        .padding(14.dp)
                ) {
                    Text(
                        text = draft.content,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onCopy,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.ContentCopy, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Salin")
                    }
                    OutlinedButton(
                        onClick = onShare,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.Share, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Bagikan")
                    }
                }
                Button(
                    onClick = onDelete,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Outlined.DeleteOutline, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Hapus Draf")
                }
            }
        }
    }
}
