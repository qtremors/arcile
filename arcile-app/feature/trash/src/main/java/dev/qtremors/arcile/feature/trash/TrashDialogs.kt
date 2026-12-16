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
            val formatter = dev.qtremors.arcile.core.ui.rememberDateTimeFormatter()
            val single = model.single
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = single?.fileModel?.name
                        ?: androidx.compose.ui.res.pluralStringResource(R.plurals.selected_count, model.items.size, model.items.size),
                    style = MaterialTheme.typography.titleMedium
                )
                TrashPropertyRow(
                    stringResource(R.string.properties_size),
                    dev.qtremors.arcile.core.presentation.formatFileSize(context, model.totalSizeBytes)
                )
                if (single != null) {
                    TrashPropertyRow(stringResource(R.string.trash_properties_deleted_from), single.originalLocationLabel())
                    TrashPropertyRow(
                        stringResource(R.string.trash_properties_deleted),
                        formatter.format(java.util.Date(single.deletionTime))
                    )
                    TrashPropertyRow(
                        stringResource(R.string.trash_properties_restores),
                        stringResource(
                            when (single.restoreStatus) {
                                TrashRestoreStatus.ORIGINAL_AVAILABLE -> R.string.trash_properties_restores_original
                                TrashRestoreStatus.ORIGINAL_CONFLICT_RENAME -> R.string.trash_properties_restores_renamed
                                TrashRestoreStatus.DESTINATION_REQUIRED,
                                TrashRestoreStatus.RECOVERED_ITEM -> R.string.trash_properties_restores_choose
                            }
                        )
                    )
                } else {
                    TrashPropertyRow(stringResource(R.string.properties_files), model.fileCount.toString())
                    TrashPropertyRow(stringResource(R.string.properties_folders), model.folderCount.toString())
                    if (model.needFolderCount > 0) {
                        TrashPropertyRow(stringResource(R.string.trash_properties_need_folder), model.needFolderCount.toString())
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
private fun TrashPropertyRow(label: String, value: String) {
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
