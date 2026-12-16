package dev.qtremors.arcile.feature.onlyfiles

import dev.qtremors.arcile.core.ui.theme.expressiveSegmentedShapes
import dev.qtremors.arcile.core.ui.withTapHaptic
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import dev.qtremors.arcile.core.vault.domain.VaultHealthMode
import dev.qtremors.arcile.core.vault.domain.VaultHealthSeverity
import dev.qtremors.arcile.core.runtime.runCatchingCancellable
import dev.qtremors.arcile.core.storage.domain.FileOpenAsType

import androidx.compose.ui.platform.LocalContext

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import dev.qtremors.arcile.core.ui.dialogs.AlertDialog
import dev.qtremors.arcile.core.ui.dialogs.DeleteConfirmationDialog
import dev.qtremors.arcile.core.storage.domain.DeleteDecision
import dev.qtremors.arcile.core.storage.domain.DeleteDestination
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.core.net.toUri
import dev.qtremors.arcile.core.vault.domain.VaultExternalGrant
import dev.qtremors.arcile.core.vault.domain.VaultHealthReport
import dev.qtremors.arcile.core.vault.domain.VaultNodeMetadata
import dev.qtremors.arcile.core.vault.domain.VaultSeekableReader
import dev.qtremors.arcile.core.ui.metadata.VisualMediaMetadata
import dev.qtremors.arcile.core.vault.domain.VaultSortDirection
import dev.qtremors.arcile.core.vault.domain.VaultSortField
import dev.qtremors.arcile.core.ui.FileViewOptionsSheet
import dev.qtremors.arcile.core.storage.domain.FileListingPreferences
import dev.qtremors.arcile.core.storage.domain.FileSortOption
import dev.qtremors.arcile.core.storage.domain.FileViewMode
import dev.qtremors.arcile.core.vault.domain.VaultViewOptions
import dev.qtremors.arcile.core.ui.asString
import dev.qtremors.arcile.core.ui.theme.ExpressiveShapes
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.res.pluralStringResource
import dev.qtremors.arcile.core.ui.dialogs.PropertiesDialog
import dev.qtremors.arcile.core.ui.R as UiR
import dev.qtremors.arcile.core.presentation.PropertiesUiModel
import dev.qtremors.arcile.core.storage.domain.PropertiesAccessStatus
import dev.qtremors.arcile.core.vault.domain.VaultNodeRef
import dev.qtremors.arcile.core.vault.domain.VaultFolderTotals
import androidx.compose.material3.ButtonDefaults

@Composable
internal fun VaultDeleteConfirmation(
    nodes: List<VaultNodeMetadata>,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val folderCount = nodes.count(VaultNodeMetadata::isDirectory)
    DeleteConfirmationDialog(
        selectedCount = nodes.size,
        isPermanentDeleteChecked = true,
        isPermanentDeleteToggleEnabled = false,
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        onTogglePermanentDelete = {},
        decision = DeleteDecision(
            destination = DeleteDestination.Permanent,
            selectedCount = nodes.size,
            totalBytes = nodes.sumOf(VaultNodeMetadata::sizeBytes),
            fileCount = nodes.size - folderCount,
            folderCount = folderCount,
            irreversible = true
        ),
        showPermanentDeleteToggle = false
    )
}

@Composable
internal fun VaultViewOptionsSheet(
    options: VaultViewOptions,
    applyToSubfolders: Boolean,
    gridContentWidth: Dp?,
    onDismiss: () -> Unit,
    onApply: (VaultViewOptions, Boolean) -> Unit
) {
    val ascending = options.sortDirection == VaultSortDirection.ASCENDING
    val sortOption = when (options.sortField) {
        VaultSortField.NAME, VaultSortField.TYPE -> if (ascending) FileSortOption.NAME_ASC else FileSortOption.NAME_DESC
        VaultSortField.MODIFIED -> if (ascending) FileSortOption.DATE_OLDEST else FileSortOption.DATE_NEWEST
        VaultSortField.SIZE -> if (ascending) FileSortOption.SIZE_SMALLEST else FileSortOption.SIZE_LARGEST
        VaultSortField.FILE_COUNT -> if (ascending) FileSortOption.FILE_COUNT_LOWEST else FileSortOption.FILE_COUNT_HIGHEST
    }
    FileViewOptionsSheet(
        title = stringResource(UiR.string.sort_folder_title),
        selectedPreferences = FileListingPreferences(
            sortOption = sortOption,
            viewMode = if (options.grid) FileViewMode.GRID else FileViewMode.LIST,
            listZoom = options.listZoom,
            gridMinCellSize = options.gridMinCellSize,
            showThumbnails = options.showThumbnails,
            foldersFirst = options.foldersFirst
        ),
        showApplyToSubfolders = true,
        initialApplyToSubfolders = applyToSubfolders,
        showFoldersFirst = true,
        gridContentWidth = gridContentWidth,
        onDismiss = onDismiss,
        onApply = { listing, inherit ->
            val (field, direction) = when (listing.sortOption) {
                FileSortOption.NAME_ASC -> VaultSortField.NAME to VaultSortDirection.ASCENDING
                FileSortOption.NAME_DESC -> VaultSortField.NAME to VaultSortDirection.DESCENDING
                FileSortOption.DATE_NEWEST -> VaultSortField.MODIFIED to VaultSortDirection.DESCENDING
                FileSortOption.DATE_OLDEST -> VaultSortField.MODIFIED to VaultSortDirection.ASCENDING
                FileSortOption.SIZE_LARGEST -> VaultSortField.SIZE to VaultSortDirection.DESCENDING
                FileSortOption.SIZE_SMALLEST -> VaultSortField.SIZE to VaultSortDirection.ASCENDING
                FileSortOption.FILE_COUNT_HIGHEST -> VaultSortField.FILE_COUNT to VaultSortDirection.DESCENDING
                FileSortOption.FILE_COUNT_LOWEST -> VaultSortField.FILE_COUNT to VaultSortDirection.ASCENDING
            }
            onApply(options.copy(
                grid = listing.viewMode == FileViewMode.GRID,
                sortField = field,
                sortDirection = direction,
                listZoom = listing.listZoom,
                gridMinCellSize = listing.gridMinCellSize,
                showThumbnails = listing.showThumbnails,
                foldersFirst = listing.foldersFirst
            ), inherit)
        }
    )
}

@Composable
internal fun VaultPropertiesDialog(
    nodes: List<VaultNodeMetadata>,
    location: String,
    loadSelectionTotals: suspend (List<VaultNodeRef>) -> Result<VaultFolderTotals>,
    openReader: (VaultNodeRef) -> Result<VaultSeekableReader>,
    onDismiss: () -> Unit
) {
    val single = nodes.singleOrNull()
    val hasFolders = nodes.any(VaultNodeMetadata::isDirectory)
    var totals by remember(nodes) { mutableStateOf<VaultFolderTotals?>(null) }
    var isLoading by remember(nodes) { mutableStateOf(hasFolders) }
    var imageMetadata by remember(single) { mutableStateOf<VisualMediaMetadata?>(null) }
    LaunchedEffect(nodes) {
        if (hasFolders) {
            totals = loadSelectionTotals(nodes.map(VaultNodeMetadata::ref)).getOrNull()
            isLoading = false
        }
        if (single?.isViewableImage() == true) imageMetadata = readVaultImageMetadata(single, openReader)
    }
    val title = single?.name ?: pluralStringResource(UiR.plurals.clipboard_item_count, nodes.size, nodes.size)
    val folderTotals = totals
    val properties = remember(nodes, location, title, folderTotals) {
        val folderCount = nodes.count(VaultNodeMetadata::isDirectory)
        val modified = nodes.map(VaultNodeMetadata::modifiedAtMillis).filter { it > 0L }
        PropertiesUiModel(
            title = title,
            pathSummary = location,
            itemCount = nodes.size,
            fileCount = folderTotals?.fileCount?.coerceAtMost(Int.MAX_VALUE.toLong())?.toInt() ?: nodes.size - folderCount,
            folderCount = folderTotals?.folderCount?.let { if (single?.isDirectory == true) it - 1 else it }
                ?: folderCount,
            totalBytes = folderTotals?.totalBytes ?: nodes.sumOf(VaultNodeMetadata::sizeBytes),
            newestModifiedAt = modified.maxOrNull(),
            oldestModifiedAt = modified.minOrNull(),
            mimeTypeSummary = single?.mimeType,
            extensionSummary = nodes.map(VaultNodeMetadata::extension).filter(String::isNotBlank)
                .distinct().joinToString(", ").ifBlank { null },
            hiddenCount = nodes.count { it.name.startsWith('.') },
            accessStatus = if (folderCount == 0 || folderTotals != null) PropertiesAccessStatus.Full
                else PropertiesAccessStatus.Partial,
            folderFileCount = folderTotals?.fileCount,
            folderTotalBytes = folderTotals?.totalBytes,
            isSingleItem = single != null,
            isDirectory = single?.isDirectory
        )
    }
    PropertiesDialog(
        properties = properties.takeUnless { isLoading },
        isLoading = isLoading,
        onDismiss = onDismiss,
        readLocalImageMetadata = false,
        sourceImageMetadata = imageMetadata
    )
}

/**
 * Health check result. The icon and title answer "is everything fine?" at a glance; each problem
 * gets its own row with a severity icon, and recovery becomes the main action when it is needed.
 */
@Composable
internal fun HealthDialog(
    report: VaultHealthReport,
    busy: Boolean,
    onDismiss: () -> Unit,
    onRecover: () -> Unit,
    onCleanUp: () -> Unit
) {
    val needsRecovery = report.issues.any { it.code == "pending_transaction" }
    val canCleanUp = !needsRecovery && report.orphanObjectIds.isNotEmpty()
    val healthy = report.isHealthy
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                if (healthy) Icons.Default.CheckCircle else Icons.Default.Warning,
                contentDescription = null,
                tint = if (healthy) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            )
        },
        title = { Text(stringResource(if (healthy) R.string.onlyfiles_health_title_ok else R.string.onlyfiles_health_title_problems)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // A quick check only finds files; only a full check can promise they open.
                Text(stringResource(when {
                    !healthy -> R.string.onlyfiles_health_problems
                    report.mode == VaultHealthMode.FULL -> R.string.onlyfiles_health_ok
                    else -> R.string.onlyfiles_health_ok_quick
                }))
                if (report.issues.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                        val shown = report.issues.take(MAX_SHOWN_ISSUES)
                        shown.forEachIndexed { index, issue ->
                            HealthIssueRow(
                                issue.severity,
                                vaultHealthIssueText(issue, report.orphanObjectIds.size).asString(),
                                index, shown.size
                            )
                        }
                    }
                }
                Text(
                    // Listed issues already say what is wrong; quick checks read no data blocks.
                    if (report.mode == VaultHealthMode.FULL) {
                        stringResource(R.string.onlyfiles_health_counts_full, report.checkedObjects, report.checkedChunks)
                    } else {
                        pluralStringResource(
                            R.plurals.onlyfiles_health_counts_quick,
                            report.checkedObjects.toInt(), report.checkedObjects
                        )
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            if (needsRecovery) Button(onClick = withTapHaptic(onRecover), enabled = !busy, shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium)) {
                Text(stringResource(R.string.onlyfiles_recover_transaction))
            } else if (canCleanUp) Button(onClick = withTapHaptic(onCleanUp), enabled = !busy, shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium)) {
                Text(stringResource(R.string.onlyfiles_health_clean_up))
            } else TextButton(onClick = withTapHaptic(onDismiss), shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium)) {
                Text(stringResource(R.string.onlyfiles_close))
            }
        },
        dismissButton = {
            if (needsRecovery || canCleanUp) TextButton(onClick = withTapHaptic(onDismiss), enabled = !busy, shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium)) {
                Text(stringResource(R.string.onlyfiles_close))
            }
        }
    )
}

@Composable
private fun HealthIssueRow(severity: VaultHealthSeverity, text: String, index: Int, count: Int) {
    val (icon, tint) = when (severity) {
        VaultHealthSeverity.ERROR -> Icons.Default.Error to MaterialTheme.colorScheme.error
        VaultHealthSeverity.WARNING -> Icons.Default.Warning to MaterialTheme.colorScheme.tertiary
        VaultHealthSeverity.INFO -> Icons.Default.Info to MaterialTheme.colorScheme.primary
    }
    val shape = expressiveSegmentedShapes(index, count).shape
    val severityLabel = stringResource(vaultHealthSeverityLabel(severity))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .semantics(mergeDescendants = true) { contentDescription = "$severityLabel: $text" }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

private const val MAX_SHOWN_ISSUES = 8

@Composable
internal fun VaultMoveToTrashDialog(onDismiss: () -> Unit, onMove: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(UiR.string.delete_destination_trash)) },
        text = { Text(stringResource(R.string.onlyfiles_move_to_main_trash_message)) },
        confirmButton = {
            Button(
                onClick = withTapHaptic(onMove),
                shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium)) { Text(stringResource(R.string.onlyfiles_move_to_main_trash_confirm)) }
        },
        dismissButton = {
            TextButton(
                onClick = withTapHaptic(onDismiss),
                shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium)) { Text(stringResource(R.string.onlyfiles_cancel)) }
        }
    )
}

@Composable
internal fun BoundaryTransferDialog(
    move: Boolean,
    onDismiss: () -> Unit,
    onChooseDestination: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (move) R.string.onlyfiles_move_out_title else R.string.onlyfiles_export_title)) },
        text = {
            Text(stringResource(if (move) R.string.onlyfiles_move_out_warning else R.string.onlyfiles_export_warning))
        },
        confirmButton = {
            Button(
                onClick = withTapHaptic(onChooseDestination),
                shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium)
            ) {
                Text(stringResource(R.string.onlyfiles_choose_destination))
            }
        },
        dismissButton = {
            TextButton(
                onClick = withTapHaptic(onDismiss),
                shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium)) { Text(stringResource(R.string.onlyfiles_cancel)) }
        }
    )
}

@Composable
internal fun VaultExternalAccessDialogs(
    action: ExternalAction,
    nodes: List<VaultNodeMetadata>,
    viewModel: OnlyFilesViewModel,
    openAs: FileOpenAsType? = null,
    plugin: VaultPluginViewer? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val errorMessage = stringResource(R.string.onlyfiles_external_launch_failed)
    var compatibilityCopy by remember(action, nodes, openAs, plugin) { mutableStateOf(false) }
    val title = when {
        compatibilityCopy -> R.string.onlyfiles_compatibility_copy
        action == ExternalAction.SHARE -> R.string.onlyfiles_share
        else -> R.string.onlyfiles_open_with
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (plugin == null) stringResource(title)
            else stringResource(R.string.onlyfiles_open_in_plugin, plugin.name))
        },
        text = {
            Text(stringResource(if (compatibilityCopy) R.string.onlyfiles_compatibility_copy_warning
            else R.string.onlyfiles_external_warning))
        },
        confirmButton = {
            Button(onClick = withTapHaptic {
                onDismiss()
                val launch: (List<VaultExternalGrant>) -> Unit = { grants ->
                    runCatchingCancellable {
                        if (plugin == null) launchExternalIntent(context, action, grants, openAs)
                        else check(plugin.launch(grants.single()))
                    }.onFailure {
                        viewModel.revokeExternalAccess(grants)
                        viewModel.reportExternalLaunchFailure(errorMessage)
                    }
                }
                if (compatibilityCopy) viewModel.issuePlaintextFallbackAccess(nodes, launch)
                else viewModel.issueExternalAccess(nodes, launch)
            },
                shapes = ButtonDefaults.shapes()) {
                Text(stringResource(if (compatibilityCopy) R.string.onlyfiles_create_copy
                else R.string.onlyfiles_continue))
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!compatibilityCopy && plugin == null) {
                    TextButton(onClick = withTapHaptic { compatibilityCopy = true }, shapes = ButtonDefaults.shapes()) {
                        Text(stringResource(R.string.onlyfiles_compatibility_copy))
                    }
                }
                TextButton(onClick = withTapHaptic(onDismiss), shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.onlyfiles_cancel)) }
            }
        }
    )
}

private fun launchExternalIntent(
    context: Context,
    action: ExternalAction,
    grants: List<VaultExternalGrant>,
    openAs: FileOpenAsType?
) {
    val intent = buildVaultExternalIntent(context, action, grants, openAs)
    context.startActivity(Intent.createChooser(intent, grants.first().displayName))
}

internal fun buildVaultExternalIntent(
    context: Context,
    action: ExternalAction,
    grants: List<VaultExternalGrant>,
    openAs: FileOpenAsType? = null
): Intent {
    require(grants.isNotEmpty())
    val uris = ArrayList(grants.map { it.contentUri.toUri() })
    val intent = when {
        action == ExternalAction.OPEN_WITH -> Intent(Intent.ACTION_VIEW)
            .setDataAndType(uris.single(), openAs?.mimeType ?: grants.single().mimeType)
        grants.size == 1 -> Intent(Intent.ACTION_SEND).setType(grants.single().mimeType).putExtra(Intent.EXTRA_STREAM, uris.single())
        else -> Intent(Intent.ACTION_SEND_MULTIPLE).setType("*/*").putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
    }.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    intent.clipData = ClipData.newUri(context.contentResolver, grants.first().displayName, uris.first()).apply {
        uris.drop(1).forEach { addItem(ClipData.Item(it)) }
    }
    return intent
}

@Composable
internal fun PasswordDialog(title: String, actionLabel: String, onDismiss: () -> Unit, onSubmit: (String) -> Unit) {
    var password by remember { mutableStateOf("") }; var reveal by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss, title = { Text(title) },
        text = { PasswordField(password, { password = it }, reveal, { reveal = !reveal }) },
        confirmButton = {
            Button(
                onClick = withTapHaptic { onSubmit(password) },
                enabled = password.isNotEmpty(),
                shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium)) { Text(actionLabel) }
        },
        dismissButton = {
            TextButton(
                onClick = withTapHaptic(onDismiss),
                shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium)) { Text(stringResource(R.string.onlyfiles_cancel)) }
        }
    )
}

@Composable
internal fun OnlyFilesSecurityDisclosureDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(dev.qtremors.arcile.core.ui.R.string.onlyfiles_security_disclosure_title)) },
        text = { Text(stringResource(dev.qtremors.arcile.core.ui.R.string.onlyfiles_security_disclosure)) },
        confirmButton = { TextButton(onClick = withTapHaptic(onDismiss), shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.onlyfiles_close)) } }
    )
}
