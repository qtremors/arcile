package dev.qtremors.arcile.feature.storagecleaner.ui

import dev.qtremors.arcile.core.ui.TopBarActionGroup
import dev.qtremors.arcile.core.ui.ToolbarAction
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import dev.qtremors.arcile.core.storage.domain.CleanerRiskLevel
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Tune
import dev.qtremors.arcile.core.ui.dialogs.AlertDialog
import dev.qtremors.arcile.core.ui.EmptyState
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import dev.qtremors.arcile.core.ui.theme.ExpressiveShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SelectAll
import dev.qtremors.arcile.core.presentation.formatFileSize
import dev.qtremors.arcile.core.storage.domain.CleanerCandidate
import dev.qtremors.arcile.core.storage.domain.CleanerGroup
import dev.qtremors.arcile.core.storage.domain.CleanerGroupType
import dev.qtremors.arcile.core.storage.domain.CleanerSectionRule
import dev.qtremors.arcile.core.storage.domain.StorageCleanerRules
import dev.qtremors.arcile.core.storage.domain.StorageCleanerScanProgress
import dev.qtremors.arcile.core.ui.ArcilePullRefreshIndicator
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.withTapHaptic
import androidx.compose.material3.IconButtonDefaults
import dev.qtremors.arcile.core.ui.ArcileLargeTopAppBar
import androidx.compose.material3.TopAppBarDefaults
import dev.qtremors.arcile.core.ui.arcileTopAppBarNestedScroll
import dev.qtremors.arcile.core.ui.arcileTopAppBarScrollBehavior
import androidx.compose.material3.ButtonDefaults

private val cleanerPathListSaver = Saver<List<String>, ArrayList<String>>(
    save = { ArrayList(it) },
    restore = { it.toList() }
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun CleanerDetailsScreen(
    group: CleanerGroup,
    isCleaning: Boolean,
    isLoaded: Boolean = true,
    isScanning: Boolean = false,
    isPullToRefreshing: Boolean = false,
    scanProgress: StorageCleanerScanProgress? = null,
    onRefresh: () -> Unit = {},
    onNavigateBack: (() -> Unit)?,
    selectedFiles: Set<String>,
    onSelectedFilesChange: (Set<String>) -> Unit,
    onRequestClean: (Set<String>) -> Unit,
    onOpenFile: (String) -> Unit = {},
    onOpenContainingFolder: (String) -> Unit = {},
    rules: StorageCleanerRules = StorageCleanerRules(),
    onUpdateSectionRule: (CleanerGroupType, CleanerSectionRule) -> Unit = { _, _ -> },
    onResetSectionRule: (CleanerGroupType) -> Unit = {},
    onIgnorePath: (String) -> Unit = {}
) {
    var showRiskInfo by rememberSaveable(group.type.name) { mutableStateOf(false) }
    var showSectionSettings by rememberSaveable(group.type.name) { mutableStateOf(false) }
    var comparePaths by rememberSaveable(group.type.name, stateSaver = cleanerPathListSaver) {
        mutableStateOf<List<String>>(emptyList())
    }
    val compareFiles = remember(comparePaths, group.candidates) {
        val candidatesByPath = group.candidates.associateBy(CleanerCandidate::absolutePath)
        comparePaths.mapNotNull(candidatesByPath::get).takeIf { it.size >= 2 }
    }

    val isInSelectionMode = selectedFiles.isNotEmpty()
    val selectablePaths = remember(group) { selectAllPaths(group) }
    val allSelectableSelected = selectablePaths.isNotEmpty() && selectedFiles.containsAll(selectablePaths)

    val topBarScrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.arcileTopAppBarNestedScroll(topBarScrollBehavior),
        topBar = {
            ArcileLargeTopAppBar(
                title = {
                    if (isInSelectionMode) {
                        Text(pluralStringResource(R.plurals.selected_count, selectedFiles.size, selectedFiles.size))
                    } else {
                        Text(cleanerTitle(group.type))
                    }
                },
                navigationIcon = {
                    // Beside the cleaner list the page has nothing to go back to; only selection closes.
                    if (isInSelectionMode || onNavigateBack != null) IconButton(
                        onClick = withTapHaptic {
                            if (isInSelectionMode) {
                                onSelectedFilesChange(emptySet())
                            } else {
                                onNavigateBack?.invoke()
                            }
                        },
                        shapes = IconButtonDefaults.shapes()
                    ) {
                        Icon(
                            if (isInSelectionMode) Icons.Default.Close else Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(
                                if (isInSelectionMode) R.string.clear_selection else R.string.back
                            )
                        )
                    }
                },
                actions = {
                    val deleteDesc = stringResource(R.string.cleaner_delete_selected)
                    val selectAllDesc = stringResource(
                        if (allSelectableSelected) R.string.clear_selection else R.string.cleaner_select_all
                    )
                    val settingsDesc = stringResource(R.string.cleaner_section_settings_title, cleanerTitle(group.type))
                    val riskDesc = stringResource(R.string.cleaner_risk_info_title)
                    val toggleSelectAll = {
                        if (allSelectableSelected) {
                            onSelectedFilesChange(selectedFiles - selectablePaths)
                        } else {
                            onSelectedFilesChange(selectedFiles + selectablePaths)
                        }
                    }
                    val selectAllAction = ToolbarAction(
                        icon = Icons.Default.SelectAll,
                        contentDescription = selectAllDesc,
                        containerColor = if (allSelectableSelected) MaterialTheme.colorScheme.primaryContainer else null,
                        tint = if (allSelectableSelected) MaterialTheme.colorScheme.onPrimaryContainer else null,
                        // Nothing found, or only files that are never picked in bulk.
                        enabled = selectablePaths.isNotEmpty(),
                        onClick = toggleSelectAll
                    )
                    TopBarActionGroup(
                        actions = if (isInSelectionMode) {
                            listOf(
                                ToolbarAction(
                                    icon = Icons.Default.Delete,
                                    contentDescription = deleteDesc,
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    enabled = isLoaded && !isCleaning && !isScanning,
                                    onClick = { onRequestClean(selectedFiles) }
                                ),
                                selectAllAction
                            )
                        } else {
                            listOf(
                                selectAllAction,
                                ToolbarAction(Icons.Default.Tune, settingsDesc, onClick = { showSectionSettings = true }),
                                ToolbarAction(Icons.Default.Info, riskDesc, onClick = { showRiskInfo = true })
                            )
                        }
                    )
                },
                scrollBehavior = arcileTopAppBarScrollBehavior(topBarScrollBehavior, forceCompact = isInSelectionMode),
                // Plain in selection too, like the Trash Bin; the count and the toolbar mark the mode.
                colors = TopAppBarDefaults.topAppBarColors()
            )
        }
    ) { padding ->
        val pullRefreshState = rememberPullToRefreshState()
        // Once the scan card shows progress the spinner steps aside; it sat on the card's text.
        val showPullIndicator = isPullToRefreshing && !isScanning
        PullToRefreshBox(
            isRefreshing = showPullIndicator,
            onRefresh = {
                if (!isScanning && !isCleaning) onRefresh()
            },
            state = pullRefreshState,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            indicator = {
                ArcilePullRefreshIndicator(
                    isRefreshing = showPullIndicator,
                    state = pullRefreshState
                )
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
            ) {
            if (isScanning) {
                CleanerScanStatus(
                    progress = scanProgress,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            }
            CleanerDetailStorageMap(group.candidates, selectedFiles)

            if (group.candidates.isEmpty() && !isScanning) {
                LazyColumn(modifier = Modifier.weight(1f)) {
                    item {
                        EmptyState(
                            modifier = Modifier.fillParentMaxSize(),
                            icon = cleanerIcon(group.type),
                            title = stringResource(R.string.cleaner_empty),
                            description = cleanerDescription(group.type)
                        )
                    }
                }
            } else if (group.type == CleanerGroupType.Duplicates) {
                val duplicateGroups = remember(group.candidates) { duplicateSets(group.candidates) }
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(duplicateGroups, key = { it.first().absolutePath }) { filesInGroup ->
                        DuplicateGroupCard(
                            filesInGroup = filesInGroup,
                            selectedFiles = selectedFiles,
                            onSelectedFilesChange = onSelectedFilesChange,
                            onOpenFile = onOpenFile,
                            onOpenContainingFolder = onOpenContainingFolder,
                            onCompare = {
                                comparePaths = filesInGroup.map(CleanerCandidate::absolutePath)
                            },
                            onIgnoreFile = { path ->
                                onSelectedFilesChange(selectedFiles - path)
                                onIgnorePath(path)
                            }
                        )
                    }
                }
            } else if (group.type == CleanerGroupType.FilenameVersions) {
                val versionFamilies = remember(group.candidates) { versionFamilies(group.candidates) }
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(versionFamilies, key = { it.first().filenameVersionMetadata?.familyKey ?: it.first().absolutePath }) { filesInFamily ->
                        FilenameVersionFamilyCard(
                            filesInFamily = filesInFamily,
                            selectedFiles = selectedFiles,
                            onSelectedFilesChange = onSelectedFilesChange,
                            onOpenFile = onOpenFile,
                            onOpenContainingFolder = onOpenContainingFolder,
                            onIgnoreFile = { path ->
                                onSelectedFilesChange(selectedFiles - path)
                                onIgnorePath(path)
                            }
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
                ) {
                    items(
                        count = group.candidates.size,
                        key = { group.candidates[it].absolutePath }
                    ) { index ->
                        val file = group.candidates[index]
                        CleanerCandidateRow(
                            file = file,
                            selected = file.absolutePath in selectedFiles,
                            index = index,
                            count = group.candidates.size,
                            isInSelectionMode = isInSelectionMode,
                            onToggle = {
                                onSelectedFilesChange(if (file.absolutePath in selectedFiles) {
                                    selectedFiles - file.absolutePath
                                } else {
                                    selectedFiles + file.absolutePath
                                })
                            },
                            onOpenFile = onOpenFile,
                            onOpenContainingFolder = onOpenContainingFolder,
                            onIgnoreFile = { path ->
                                onSelectedFilesChange(selectedFiles - path)
                                onIgnorePath(path)
                            }
                        )
                    }
                }
            }

            }
        }
    }

    if (showRiskInfo) {
        AlertDialog(
            onDismissRequest = { showRiskInfo = false },
            icon = { Icon(Icons.Default.Info, contentDescription = null) },
            title = { Text(stringResource(R.string.cleaner_risk_info_title)) },
            text = { CleanerRiskLegend() },
            confirmButton = {
                val dismissClick = { showRiskInfo = false }
                TextButton(
                    onClick = withTapHaptic(dismissClick),
                    shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium)
                ) {
                    Text(stringResource(R.string.ok))
                }
            }
        )
    }

    if (showSectionSettings) {
        CleanerSectionSettingsDialog(
            type = group.type,
            rule = rules.section(group.type),
            onSave = { rule ->
                onUpdateSectionRule(group.type, rule)
                showSectionSettings = false
            },
            onReset = {
                onResetSectionRule(group.type)
                showSectionSettings = false
            },
            onDismiss = { showSectionSettings = false }
        )
    }

    compareFiles?.let { files ->
        DuplicateCompareSheet(
            files = files,
            selectedFiles = selectedFiles,
            onSelectedFilesChange = onSelectedFilesChange,
            onRequestClean = { paths ->
                comparePaths = emptyList()
                onRequestClean(paths)
            },
            onOpenFile = onOpenFile,
            onOpenContainingFolder = onOpenContainingFolder,
            onIgnoreFile = { path ->
                onSelectedFilesChange(selectedFiles - path)
                onIgnorePath(path)
            },
            onDismiss = { comparePaths = emptyList() }
        )
    }
}

@Composable
private fun CleanerDetailStorageMap(
    candidates: List<CleanerCandidate>,
    selectedFiles: Set<String>
) {
    val total = candidates.sumOf(CleanerCandidate::size).coerceAtLeast(0L)
    val selected = candidates
        .filter { it.absolutePath in selectedFiles }
        .sumOf(CleanerCandidate::size)
        .coerceIn(0L, total)
    // Marker files and empty folders weigh nothing: a bar of "0 B of 0 B" says nothing.
    if (total == 0L) {
        Spacer(modifier = Modifier.height(12.dp))
        return
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                stringResource(R.string.cleaner_detail_storage_map),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.weight(1f)
            )
            val context = LocalContext.current
            Text(
                stringResource(
                    R.string.cleaner_detail_storage_selected,
                    formatFileSize(context, selected),
                    formatFileSize(context, total)
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(CircleShape),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (selected > 0L && total > 0L) {
                Box(
                    Modifier
                        .weight(selected.toFloat() / total.toFloat())
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.error)
                )
            }
            Box(
                Modifier
                    .weight(
                        if (total > 0L) {
                            ((total - selected).toFloat() / total.toFloat()).coerceAtLeast(0.01f)
                        } else {
                            1f
                        }
                    )
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            )
        }
    }
}

/** Each risk as the list shows it, with one line on what puts a file there. */
@Composable
private fun CleanerRiskLegend() {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        listOf(
            CleanerRiskLevel.Low to R.string.cleaner_risk_low_info,
            CleanerRiskLevel.Review to R.string.cleaner_risk_review_info,
            CleanerRiskLevel.High to R.string.cleaner_risk_high_info
        ).forEach { (level, info) ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CleanerRiskChip(level)
                Text(
                    text = stringResource(info),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
