package dev.qtremors.arcile.feature.browser.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.storage.domain.ClipboardOperation
import dev.qtremors.arcile.feature.browser.BrowserUiState
import dev.qtremors.arcile.core.operation.OperationCompletionStatus
import dev.qtremors.arcile.core.ui.ClipboardToolbar
import dev.qtremors.arcile.core.ui.fileOperationPillIcon
import dev.qtremors.arcile.core.ui.fileOperationPillIconTint
import dev.qtremors.arcile.core.ui.fileOperationPillTitle
import dev.qtremors.arcile.core.ui.OperationProgressDetailsSheet
import dev.qtremors.arcile.core.storage.domain.storagePathName
import dev.qtremors.arcile.core.ui.menus.ExpandableFabMenu
import dev.qtremors.arcile.core.ui.menus.FabMenuItem
import dev.qtremors.arcile.core.ui.theme.ExpressiveShapes
import dev.qtremors.arcile.core.ui.theme.LocalSemanticColors
import dev.qtremors.arcile.core.ui.withTapHaptic
import dev.qtremors.arcile.core.presentation.formatFileSize

@Composable
internal fun BrowserCreateFab(
    state: BrowserUiState,
    showSearchBar: Boolean,
    isFabExpanded: Boolean,
    onFabExpandedChange: (Boolean) -> Unit,
    dialogVisibility: BrowserDialogVisibility
) {
    // Inside an archive the main action is extracting it, in the same place and style as creating in a folder.
    if (state.archiveContext != null) {
        val canExtract = !state.archiveContext.unreadable
        if (canExtract && state.selectedFiles.isEmpty() && !showSearchBar && state.activeFileOperation == null) {
            ExtendedFloatingActionButton(
                modifier = Modifier.navigationBarsPadding(),
                text = { Text(stringResource(R.string.archive_extract_archive)) },
                icon = { Icon(Icons.Default.Unarchive, contentDescription = null) },
                onClick = withTapHaptic { dialogVisibility.showExtractArchiveDialog = true },
                shape = ExpressiveShapes.large,
                expanded = true
            )
        }
        return
    }
    if (state.selectedFiles.isEmpty() &&
        !showSearchBar &&
        !state.isVolumeRootScreen &&
        !state.isCategoryScreen &&
        state.archiveContext == null &&
        state.clipboardState == null &&
        state.activeFileOperation == null &&
        state.activeRecoveryOperation == null
    ) {
        Box(modifier = Modifier.navigationBarsPadding()) {
            Box(modifier = Modifier.align(Alignment.BottomEnd)) {
                ExpandableFabMenu(
                    isExpanded = isFabExpanded,
                    onToggleExpand = { onFabExpandedChange(!isFabExpanded) },
                    items = listOf(
                        FabMenuItem(
                            label = stringResource(R.string.new_folder),
                            icon = Icons.Default.CreateNewFolder,
                            onClick = {
                                onFabExpandedChange(false)
                                dialogVisibility.showCreateFolderDialog = true
                            }
                        ),
                        FabMenuItem(
                            label = stringResource(R.string.new_file),
                            icon = Icons.AutoMirrored.Filled.InsertDriveFile,
                            onClick = {
                                onFabExpandedChange(false)
                                dialogVisibility.showCreateFileDialog = true
                            }
                        ),
                        FabMenuItem(
                            label = stringResource(R.string.new_synthetic_file),
                            icon = Icons.Default.Extension,
                            onClick = {
                                onFabExpandedChange(false)
                                dialogVisibility.showCreateSyntheticFileDialog = true
                            }
                        )
                    )
                )
            }
        }
    }
}

@Composable
internal fun BrowserFloatingSurfaces(
    state: BrowserUiState,
    scaffoldPadding: PaddingValues,
    isFabExpanded: Boolean,
    onFabExpandedChange: (Boolean) -> Unit,
    dialogVisibility: BrowserDialogVisibility,
    selectionIntents: BrowserSelectionIntents,
    mutationIntents: BrowserMutationIntents,
    clipboardIntents: BrowserClipboardIntents,
    operationIntents: BrowserOperationIntents,
    onOperationSucceeded: () -> Unit,
    onOperationFailed: () -> Unit
) {
    var showDetailedProgressSheet by remember { mutableStateOf(false) }
    val activeOperationIdentity = state.activeFileOperation?.let { operation ->
        listOf(operation.type, operation.startTimeMillis, operation.sourcePaths).joinToString("|")
    }

    LaunchedEffect(activeOperationIdentity) {
        showDetailedProgressSheet = false
    }

    if (isFabExpanded) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { onFabExpandedChange(false) }
                )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(scaffoldPadding),
        contentAlignment = Alignment.BottomCenter
    ) {
        if (state.selectedFiles.isNotEmpty()) {
            BrowserSelectionToolbar(
                state = state,
                dialogVisibility = dialogVisibility,
                selectionIntents = selectionIntents,
                mutationIntents = mutationIntents,
                clipboardIntents = clipboardIntents
            )
        } else if (state.activeRecoveryOperation != null) {
            BrowserRecoveryToolbar(state = state, operationIntents = operationIntents)
        } else if (state.clipboardState != null || state.activeFileOperation != null) {
            BrowserClipboardOperationToolbar(
                state = state,
                dialogVisibility = dialogVisibility,
                clipboardIntents = clipboardIntents,
                onOperationSucceeded = onOperationSucceeded,
                onOperationFailed = onOperationFailed,
                onProgressClick = { showDetailedProgressSheet = true }
            )
        }
    }

    val operation = state.activeFileOperation
    if (showDetailedProgressSheet && operation != null) {
        OperationProgressDetailsSheet(
            totalItems = operation.totalItems,
            completedItems = operation.completedItems,
            onCancel = clipboardIntents.onCancelClipboard,
            onDismissRequest = { showDetailedProgressSheet = false },
            bytesProcessed = operation.bytesProcessed,
            totalBytes = operation.totalBytes,
            startTimeMillis = operation.startTimeMillis,
            queueNames = remember(operation.sourcePaths) { operation.sourcePaths.map(::storagePathName) },
            currentQueueIndex = operation.sourcePaths.indexOfFirst { it == operation.currentPath }
        )
    }
}

@Composable
private fun BrowserClipboardOperationToolbar(
    state: BrowserUiState,
    dialogVisibility: BrowserDialogVisibility,
    clipboardIntents: BrowserClipboardIntents,
    onOperationSucceeded: () -> Unit,
    onOperationFailed: () -> Unit,
    onProgressClick: () -> Unit
) {
    val clipboard = state.clipboardState
    val activeOp = state.activeFileOperation

    LaunchedEffect(activeOp?.terminalStatus) {
        when (activeOp?.terminalStatus) {
            OperationCompletionStatus.SUCCESS -> {
                onOperationSucceeded()
            }
            OperationCompletionStatus.FAILED,
            OperationCompletionStatus.CANCELLED -> {
                onOperationFailed()
            }
            null -> Unit
        }
    }

    val rawProgress = activeOp?.let { operation ->
        val byteProgress = operation.totalBytes
            ?.takeIf { it > 0L }
            ?.let { total -> ((operation.bytesProcessed ?: 0L).toFloat() / total.toFloat()).coerceIn(0f, 1f) }
        val itemProgress = operation.totalItems
            .takeIf { it > 0 }
            ?.let { operation.completedItems.toFloat() / it.toFloat() }
            ?.coerceIn(0f, 1f)
        byteProgress ?: itemProgress
    } ?: 0f
    val displayedProgress = if (activeOp?.terminalStatus != null) 1f else rawProgress
    val successColor = LocalSemanticColors.current.success.copy(alpha = 0.25f)
    val failureColor = MaterialTheme.colorScheme.error.copy(alpha = 0.25f)
    val inProgressColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
    val progressFillColor = when (activeOp?.terminalStatus) {
        OperationCompletionStatus.SUCCESS -> successColor
        OperationCompletionStatus.FAILED,
        OperationCompletionStatus.CANCELLED -> failureColor
        null -> inProgressColor
    }

    val icon = fileOperationPillIcon(activeOp?.type, isCut = clipboard?.operation == ClipboardOperation.CUT)
    val iconTint = fileOperationPillIconTint(activeOp?.type)
    val title = fileOperationPillTitle(activeOp?.type) {
        val itemCount = activeOp?.totalItems ?: clipboard?.files?.size ?: 0
        pluralStringResource(
            if (activeOp == null) R.plurals.clipboard_items_ready_to_paste else R.plurals.clipboard_item_count,
            itemCount, itemCount
        )
    }
    val context = androidx.compose.ui.platform.LocalContext.current
    val totalBytes = activeOp?.totalBytes
    val subtitle = when {
        activeOp == null -> formatFileSize(context, clipboard?.totalSize ?: 0L)
        totalBytes != null && totalBytes > 0L ->
            formatFileSize(context, (totalBytes - (activeOp.bytesProcessed ?: 0L)).coerceAtLeast(0L))
        else -> pluralStringResource(
            R.plurals.transfer_progress_items, activeOp.totalItems, activeOp.completedItems, activeOp.totalItems
        )
    }
    ClipboardToolbar(
        title = title,
        subtitle = subtitle,
        icon = icon,
        onStatusClick = {
            if (activeOp != null) onProgressClick()
            else dialogVisibility.showClipboardContents = true
        },
        onPaste = clipboardIntents.onPasteFromClipboard.takeIf { activeOp == null },
        onCancel = clipboardIntents.onCancelClipboard.takeIf { activeOp?.terminalStatus == null },
        progress = displayedProgress.takeIf { activeOp != null },
        progressColor = progressFillColor,
        iconTint = iconTint
    )
}
