package dev.qtremors.arcile.feature.trash

import dev.qtremors.arcile.core.ui.withTapHaptic
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import dev.qtremors.arcile.core.ui.dialogs.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import dev.qtremors.arcile.core.ui.picker.FolderPickerDialog
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.storage.domain.isIndexed
import dev.qtremors.arcile.core.storage.domain.TrashMetadata
import dev.qtremors.arcile.core.storage.domain.TrashRestoreStatus
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.theme.ExpressiveShapes
import dev.qtremors.arcile.feature.trash.ui.originalLocationLabel
import androidx.compose.material3.ButtonDefaults

@Composable
internal fun RestoreItemDialog(
    item: TrashMetadata,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val description = when (item.restoreStatus) {
        TrashRestoreStatus.ORIGINAL_AVAILABLE ->
            stringResource(R.string.trash_restore_original_description, item.originalLocationLabel())
        TrashRestoreStatus.ORIGINAL_CONFLICT_RENAME ->
            stringResource(R.string.trash_restore_rename_description)
        // Items from OnlyFiles and recovered items never had a folder here to go back to.
        TrashRestoreStatus.DESTINATION_REQUIRED,
        TrashRestoreStatus.RECOVERED_ITEM -> stringResource(
            if (item.originalPath.isBlank()) R.string.trash_restore_choose_folder_description
            else R.string.trash_restore_destination_description
        )
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(R.string.trash_restore_item_title, item.fileModel.name))
        },
        text = { Text(description) },
        confirmButton = {
            DialogTextButton(
                text = stringResource(R.string.restore),
                onClick = onConfirm
            )
        },
        dismissButton = {
            DialogTextButton(
                text = stringResource(R.string.cancel),
                onClick = onDismiss
            )
        }
    )
}

/** Restoring an item without a usable original location asks for a folder with the shared picker. */
@Composable
internal fun RestoreDestinationDialog(
    state: TrashState,
    onDismiss: () -> Unit,
    onRestore: (List<String>, String) -> Unit
) {
    FolderPickerDialog(
        confirmLabel = stringResource(R.string.trash_restore_here),
        rootTitle = stringResource(R.string.select_restore_destination_title),
        onChoose = { folder ->
            onRestore(state.selectedTrashIdsForDestination, folder.path)
            onDismiss()
        },
        onDismiss = onDismiss
    )
}

@Composable
internal fun TrashPropertiesDialog(
    properties: TrashPropertiesUiModel?,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.properties_title)) },
        text = {
            val model = properties ?: return@AlertDialog
            val context = androidx.compose.ui.platform.LocalContext.current
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(model.title, style = MaterialTheme.typography.titleMedium)
                Column {
                    Text(
                        text = stringResource(R.string.properties_size),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = dev.qtremors.arcile.core.presentation.formatFileSize(context, model.totalSizeBytes),
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                model.rows.forEach { (label, value) ->
                    Column {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = value,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        },
        confirmButton = {
            DialogTextButton(
                text = stringResource(R.string.ok),
                onClick = onDismiss
            )
        }
    )
}

@Composable
private fun DialogTextButton(
    text: String,
    onClick: () -> Unit
) {
    TextButton(
        onClick = withTapHaptic(onClick),
        shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium)
    ) {
        Text(text)
    }
}
