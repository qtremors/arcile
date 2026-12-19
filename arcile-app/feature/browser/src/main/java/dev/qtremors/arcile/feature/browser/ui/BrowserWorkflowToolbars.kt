package dev.qtremors.arcile.feature.browser.ui

import dev.qtremors.arcile.core.ui.withTapHaptic
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.storage.domain.ArchiveFormat
import dev.qtremors.arcile.core.storage.domain.FileOpenAsType
import dev.qtremors.arcile.core.storage.domain.storagePathName
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.presentation
import dev.qtremors.arcile.feature.browser.BrowserUiState
import dev.qtremors.arcile.core.ui.FloatingSelectionToolbar
import dev.qtremors.arcile.core.ui.FileSelectionMenuActions
import dev.qtremors.arcile.core.ui.FileSelectionMoreMenu
import dev.qtremors.arcile.core.ui.fileSelectionToolbarActions
import dev.qtremors.arcile.core.ui.ToolbarAction
import dev.qtremors.arcile.core.ui.theme.ExpressiveShapes
import androidx.compose.material3.ButtonDefaults

@Composable
internal fun BrowserRecoveryToolbar(
    state: BrowserUiState,
    operationIntents: BrowserOperationIntents
) {
    val recovery = state.activeRecoveryOperation ?: return
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        shadowElevation = 2.dp,
        modifier = Modifier
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .widthIn(max = 560.dp)
            .fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(20.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.file_operation_recovery_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = recoverySummary(state),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.86f),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val onDismissClick = { operationIntents.onDismissRecoveredOperation(recovery.operationId) }
                TextButton(
                    onClick = withTapHaptic(onDismissClick),
                    shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium)
                ) {
                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.file_operation_recovery_dismiss))
                }
                val onCleanupClick = { operationIntents.onCleanupRecoveredOperation(recovery.operationId) }
                OutlinedButton(
                    onClick = withTapHaptic(onCleanupClick),
                    shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium)
                ) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.file_operation_recovery_cleanup))
                }
                val onRetryClick = { operationIntents.onRetryRecoveredOperation(recovery.operationId) }
                Button(
                    onClick = withTapHaptic(onRetryClick),
                    shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.file_operation_recovery_retry))
                }
            }
        }
    }
}

@Composable
private fun recoverySummary(state: BrowserUiState): String {
    val recovery = state.activeRecoveryOperation ?: return ""
    val operationName = stringResource(recovery.type.presentation.inProgressLabel)
    val current = recovery.currentPath?.let(::storagePathName)?.takeIf(String::isNotBlank)
    val progress = androidx.compose.ui.res.pluralStringResource(
        R.plurals.transfer_progress_items,
        recovery.totalItems,
        recovery.completedItems,
        recovery.totalItems
    )
    return listOfNotNull(
        stringResource(R.string.file_operation_recovery_body, operationName, progress),
        current?.let { stringResource(R.string.file_operation_recovery_current_file, it) }
    ).joinToString(" ")
}

@Composable
internal fun BrowserSelectionToolbar(
    state: BrowserUiState,
    dialogVisibility: BrowserDialogVisibility,
    selectionIntents: BrowserSelectionIntents,
    mutationIntents: BrowserMutationIntents,
    clipboardIntents: BrowserClipboardIntents
) {
    val isArchiveSelection = state.archiveContext != null
    val selectedArchive = state.selectedFiles.singleOrNull()?.let(ArchiveFormat::isSupported) == true
    val mainActions = if (isArchiveSelection) {
        listOf(ToolbarAction(
            icon = Icons.Default.Unarchive,
            contentDescription = stringResource(R.string.archive_extract_archive),
            onClick = { dialogVisibility.showExtractArchiveDialog = true }
        ))
    } else {
        fileSelectionToolbarActions(
            onCopy = clipboardIntents.onCopySelected,
            onCut = clipboardIntents.onCutSelected,
            onDelete = mutationIntents.onRequestDeleteSelected,
            onRename = { dialogVisibility.showRenameDialog = true }.takeIf { state.selectedFiles.isNotEmpty() }
        )
    }

    val selectedPath = state.selectedFiles.singleOrNull()
    val selectedFile = selectedPath?.let { path ->
        state.displayState.visibleFiles.firstOrNull { it.reference == path }
    }
    val singleFile = !isArchiveSelection && selectedPath != null && selectedFile?.isDirectory == false
    FloatingSelectionToolbar(
        isVisible = true,
        actions = mainActions,
        moreContent = {
            FileSelectionMoreMenu(
                FileSelectionMenuActions(
                    openWith = selectedPath?.takeIf { singleFile }?.let { { selectionIntents.onOpenSelectedWith(it) } },
                    openAs = selectedPath?.takeIf { singleFile }?.let { path ->
                        { type: FileOpenAsType -> selectionIntents.onOpenSelectedAs(path, type) }
                    },
                    extractHere = { dialogVisibility.showExtractArchiveDialog = true }.takeIf { selectedArchive },
                    createArchive = { dialogVisibility.showCreateArchiveDialog = true }.takeUnless { isArchiveSelection },
                    toggleQuickAccessPin = selectedFile?.takeIf { !isArchiveSelection && it.absolutePath.startsWith('/') }?.let { file ->
                        { selectionIntents.onToggleQuickAccessPin(file.absolutePath, file.name, file.isDirectory) }
                    },
                    pinnedToQuickAccess = selectedFile?.absolutePath in selectionIntents.quickAccessTargets,
                    sendToOnlyFiles = { selectionIntents.onSendToOnlyFiles(state.selectedFiles.toList()) }.takeIf {
                        !isArchiveSelection && state.selectedFiles.isNotEmpty() &&
                            state.selectedFiles.all { it.startsWith('/') }
                    },
                    share = selectionIntents.onShareSelected.takeUnless { isArchiveSelection },
                    properties = selectionIntents.onOpenProperties
                )
            )
        }
    )
}
