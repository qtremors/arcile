package dev.qtremors.arcile.core.ui.dialogs

import dev.qtremors.arcile.core.ui.withTapHaptic
import dev.qtremors.arcile.core.ui.ArcileToggleRow
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.storage.domain.DeleteDecision
import dev.qtremors.arcile.core.storage.domain.DeleteDestination
import dev.qtremors.arcile.core.ui.theme.ExpressiveShapes
import dev.qtremors.arcile.core.presentation.formatFileSize
import androidx.compose.material3.ButtonDefaults

/** Replaces the dialog's own title, line and button text; null keeps that part. */
data class DeleteDialogWording(
    val title: String? = null,
    val description: String? = null,
    val confirmLabel: String? = null
)

/** Caller content under the summary, such as the files going and a consent row that gates confirm. */
class DeleteDialogDetails(
    val confirmEnabled: Boolean = true,
    val content: @Composable () -> Unit
)

@Composable
fun DeleteConfirmationDialog(
    selectedCount: Int,
    isPermanentDeleteChecked: Boolean,
    isPermanentDeleteToggleEnabled: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    onTogglePermanentDelete: () -> Unit,
    decision: DeleteDecision? = null,
    isShredChecked: Boolean = false,
    onToggleShred: (() -> Unit)? = null,
    showPermanentDeleteToggle: Boolean = true,
    /** Wording for callers such as Trash, where "skips the Trash Bin" isn't true. */
    wording: DeleteDialogWording? = null,
    details: DeleteDialogDetails? = null
) {
    val descriptionOverride = wording?.description
    val titleOverride = wording?.title
    val confirmLabelOverride = wording?.confirmLabel
    val haptics = dev.qtremors.arcile.core.ui.rememberArcileHaptics()
    val permanentlyDeleteLabel = stringResource(R.string.permanently_delete_checkbox)
    val resolvedDecision = decision ?: DeleteDecision(
        destination = if (isPermanentDeleteChecked) DeleteDestination.Permanent else DeleteDestination.Trash,
        selectedCount = selectedCount,
        totalBytes = 0L,
        fileCount = selectedCount,
        folderCount = 0,
        irreversible = isPermanentDeleteChecked
    )
    val irreversible = resolvedDecision.irreversible || isPermanentDeleteChecked
    val effectiveDestination = when {
        resolvedDecision.destination == DeleteDestination.MixedBlocked -> DeleteDestination.MixedBlocked
        isPermanentDeleteChecked -> DeleteDestination.Permanent
        else -> resolvedDecision.destination
    }
    val destinationLabel = titleOverride ?: when (effectiveDestination) {
        DeleteDestination.Trash -> stringResource(R.string.delete_destination_trash)
        DeleteDestination.Permanent -> stringResource(R.string.delete_destination_permanent)
        DeleteDestination.AndroidSystemConfirmation -> stringResource(R.string.delete_destination_android)
        DeleteDestination.MixedBlocked -> stringResource(R.string.delete_destination_mixed)
    }
    val description = descriptionOverride ?: when (effectiveDestination) {
        DeleteDestination.Trash -> stringResource(R.string.delete_decision_trash_description)
        DeleteDestination.Permanent -> stringResource(R.string.delete_decision_permanent_description)
        DeleteDestination.AndroidSystemConfirmation -> stringResource(R.string.delete_decision_android_description)
        DeleteDestination.MixedBlocked -> stringResource(R.string.delete_decision_mixed_description)
    }
    // What goes: the files and folders inside the selection, as folder rows count them, then the size.
    val filesLabel = androidx.compose.ui.res.pluralStringResource(
        R.plurals.folder_stats_files, resolvedDecision.fileCount, resolvedDecision.fileCount
    )
    val foldersLabel = androidx.compose.ui.res.pluralStringResource(
        R.plurals.delete_decision_folders, resolvedDecision.folderCount, resolvedDecision.folderCount
    )
    val summary = listOfNotNull(
        filesLabel.takeIf { resolvedDecision.fileCount > 0 },
        foldersLabel.takeIf { resolvedDecision.folderCount > 0 },
        formatFileSize(androidx.compose.ui.platform.LocalContext.current, resolvedDecision.totalBytes)
            .takeIf { resolvedDecision.totalBytes > 0 }
    ).joinToString(" • ")

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = when (effectiveDestination) {
                    DeleteDestination.Trash -> Icons.Outlined.Delete
                    DeleteDestination.Permanent -> Icons.Outlined.DeleteForever
                    DeleteDestination.AndroidSystemConfirmation -> Icons.Outlined.Security
                    DeleteDestination.MixedBlocked -> Icons.Outlined.DeleteSweep
                },
                contentDescription = null,
                tint = if (irreversible) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = destinationLabel,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = description,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ) {
                    Text(
                        text = summary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium
                    )
                }

                if (irreversible) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.delete_irreversible_warning),
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                details?.content?.invoke()

                if (showPermanentDeleteToggle && resolvedDecision.destination != DeleteDestination.MixedBlocked) {
                    val showShred = isPermanentDeleteChecked && onToggleShred != null
                    val rowCount = if (showShred) 2 else 1
                    Column(
                        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ArcileToggleRow(
                            title = permanentlyDeleteLabel,
                            checked = isPermanentDeleteChecked,
                            onCheckedChange = { onTogglePermanentDelete() },
                            enabled = isPermanentDeleteToggleEnabled,
                            index = 0,
                            count = rowCount,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            switchModifier = Modifier.testTag("permanent_delete_switch")
                        )
                        if (showShred) {
                            ArcileToggleRow(
                                title = stringResource(R.string.shred_permanently_checkbox),
                                description = stringResource(R.string.shred_permanently_checkbox_description),
                                checked = isShredChecked,
                                onCheckedChange = { onToggleShred?.invoke() },
                                index = 1,
                                count = rowCount,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (resolvedDecision.destination != DeleteDestination.MixedBlocked) {
                val confirmClick = {
                    if (irreversible) haptics.destructiveConfirm() else haptics.selectionChanged()
                    onConfirm()
                }
                Button(
                    onClick = confirmClick,
                    enabled = details?.confirmEnabled ?: true,
                    shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium),
                    colors = if (irreversible) {
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        )
                    } else {
                        ButtonDefaults.buttonColors()
                    }
                ) {
                    Icon(
                        imageVector = if (isPermanentDeleteChecked) Icons.Outlined.DeleteForever else Icons.Outlined.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        confirmLabelOverride ?: if (resolvedDecision.destination == DeleteDestination.Trash && !isPermanentDeleteChecked)
                            stringResource(R.string.move_to_trash)
                        else
                            stringResource(R.string.delete)
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = withTapHaptic(onDismiss),
                shapes = ButtonDefaults.shapes()
            ) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}
