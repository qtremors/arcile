package dev.qtremors.arcile.feature.trash.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import dev.qtremors.arcile.core.storage.domain.DeleteDecision
import dev.qtremors.arcile.core.storage.domain.DeleteDestination
import dev.qtremors.arcile.core.storage.domain.TrashMetadata
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.dialogs.DeleteConfirmationDialog
import dev.qtremors.arcile.core.ui.dialogs.DeleteDialogWording

/** The same permanent-delete dialog as deleting a selection, worded for everything in Trash. */
@Composable
internal fun EmptyTrashDialog(
    items: List<TrashMetadata>,
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit
) {
    DeleteConfirmationDialog(
        selectedCount = items.size,
        isPermanentDeleteChecked = true,
        isPermanentDeleteToggleEnabled = false,
        onConfirm = onConfirm,
        onDismiss = onDismissRequest,
        onTogglePermanentDelete = {},
        decision = DeleteDecision(
            destination = DeleteDestination.Permanent,
            selectedCount = items.size,
            totalBytes = items.sumOf { it.fileModel.size },
            fileCount = items.count { !it.fileModel.isDirectory },
            folderCount = items.count { it.fileModel.isDirectory },
            irreversible = true
        ),
        showPermanentDeleteToggle = false,
        wording = DeleteDialogWording(
            title = stringResource(R.string.empty_trash_title),
            description = stringResource(R.string.empty_trash_description),
            confirmLabel = stringResource(R.string.empty_trash)
        )
    )
}
