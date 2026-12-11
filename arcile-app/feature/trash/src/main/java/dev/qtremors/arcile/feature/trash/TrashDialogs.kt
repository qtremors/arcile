package dev.qtremors.arcile.feature.trash

import dev.qtremors.arcile.core.ui.withTapHaptic
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SdCard
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Usb
import dev.qtremors.arcile.core.ui.dialogs.AlertDialog
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.storage.domain.StorageKind
import dev.qtremors.arcile.core.storage.domain.isIndexed
import dev.qtremors.arcile.core.storage.domain.TrashMetadata
import dev.qtremors.arcile.core.storage.domain.TrashRestoreStatus
import dev.qtremors.arcile.core.ui.ArcileChoiceRow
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
        TrashRestoreStatus.DESTINATION_REQUIRED,
        TrashRestoreStatus.RECOVERED_ITEM ->
            stringResource(R.string.trash_restore_destination_description)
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

@Composable
internal fun RestoreDestinationDialog(
    state: TrashState,
    onDismiss: () -> Unit,
    onRestore: (List<String>, String) -> Unit
) {
    val indexedVolumes = state.availableVolumes.filter { it.kind.isIndexed }
    if (indexedVolumes.isEmpty()) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(R.string.no_restore_destination_title)) },
            text = { Text(stringResource(R.string.no_restore_destination_description)) },
            confirmButton = {
                DialogTextButton(
                    text = stringResource(R.string.dismiss),
                    onClick = onDismiss
                )
            }
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.select_restore_destination_title)) },
        text = {
            Column {
                Text(stringResource(R.string.select_restore_destination_description))
                Spacer(modifier = Modifier.height(16.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                    itemsIndexed(indexedVolumes) { index, volume ->
                        ArcileChoiceRow(
                            title = volume.name,
                            description = volume.path,
                            icon = when (volume.kind) {
                                StorageKind.SD_CARD -> Icons.Default.SdCard
                                StorageKind.OTG -> Icons.Default.Usb
                                else -> Icons.Default.Storage
                            },
                            selected = false,
                            onClick = {
                                onRestore(state.selectedTrashIdsForDestination, volume.path)
                                onDismiss()
                            },
                            index = index,
                            count = indexedVolumes.size
                        )
                    }
                }
            }
        },
        confirmButton = {
            DialogTextButton(
                text = stringResource(R.string.cancel),
                onClick = onDismiss
            )
        }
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
