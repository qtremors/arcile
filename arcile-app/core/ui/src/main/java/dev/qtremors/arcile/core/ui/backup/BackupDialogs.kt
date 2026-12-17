package dev.qtremors.arcile.core.ui.backup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.SettingsBackupRestore
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.withTapHaptic
import dev.qtremors.arcile.core.ui.theme.ExpressiveShapes
import dev.qtremors.arcile.core.ui.theme.expressiveSegmentedShapes

/*
 * The backup dialogs Settings and onboarding share. Each screen owns its state; these only draw it.
 * Success lists only what needs attention: a row per part that all read "Exported" said nothing.
 */

/** What a restore will do, part by part, before anything is overwritten. */
@Composable
fun BackupRestorePreviewDialog(
    items: List<PreferencesBackupItem>,
    onRestore: () -> Unit,
    onCancel: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCancel,
        icon = { Icon(Icons.Default.SettingsBackupRestore, contentDescription = null) },
        title = { Text(stringResource(R.string.settings_backup_restore_preview_title)) },
        text = {
            // Only a part that will be reset is flagged: a "Will restore" pill on every row
            // squeezed the labels onto two lines and said nothing.
            val resets = items.any { it.status == PreferencesBackupItemStatus.WillReset }
            BackupRows(
                description = if (resets) stringResource(R.string.settings_backup_restore_preview_description) else null,
                rows = items.map { item ->
                    BackupRow(
                        label = item.label,
                        detail = if (item.status == PreferencesBackupItemStatus.WillReset) {
                            stringResource(R.string.settings_backup_status_reset)
                        } else {
                            null
                        }
                    )
                }
            )
        },
        confirmButton = { BackupPrimaryButton(stringResource(R.string.settings_backup_restore), onRestore) },
        dismissButton = { BackupTextButton(stringResource(R.string.cancel), onCancel) }
    )
}

@Composable
fun BackupRestoredDialog(
    failures: List<PreferencesBackupFailure>,
    onRestart: () -> Unit,
    onLater: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onLater,
        icon = { Icon(Icons.Default.CheckCircle, contentDescription = null) },
        title = { Text(stringResource(R.string.settings_backup_restore_complete_title)) },
        text = {
            BackupRows(
                description = stringResource(R.string.settings_backup_restore_complete_description),
                rows = failures.toRows()
            )
        },
        confirmButton = { BackupPrimaryButton(stringResource(R.string.restart_now), onRestart) },
        dismissButton = { BackupTextButton(stringResource(R.string.later), onLater) }
    )
}

@Composable
fun BackupExportedDialog(
    fileName: String?,
    failures: List<PreferencesBackupFailure>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.CheckCircle, contentDescription = null) },
        title = { Text(stringResource(R.string.settings_backup_export_complete_title)) },
        text = when {
            failures.isNotEmpty() -> {
                {
                    BackupRows(
                        description = stringResource(R.string.settings_backup_export_partial_description),
                        rows = failures.toRows()
                    )
                }
            }
            fileName != null -> {
                { Text(fileName, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.fillMaxWidth()) }
            }
            else -> null
        },
        confirmButton = { BackupTextButton(stringResource(R.string.ok), onDismiss) }
    )
}

@Composable
fun BackupFailedDialog(
    message: String,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.WarningAmber, contentDescription = null) },
        title = { Text(stringResource(R.string.settings_backup_failed_title)) },
        text = { Text(message, modifier = Modifier.fillMaxWidth()) },
        confirmButton = { BackupTextButton(stringResource(R.string.ok), onDismiss) }
    )
}

private data class BackupRow(val label: String, val detail: String?, val failed: Boolean = false)

private fun List<PreferencesBackupFailure>.toRows() = map { BackupRow(it.label, it.message, failed = true) }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BackupRows(description: String?, rows: List<BackupRow>) {
    // Full width, like the other confirmation dialogs: short text let the dialog shrink to fit it.
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (description != null) Text(description, style = MaterialTheme.typography.bodyMedium)
        if (rows.isEmpty()) return@Column
        Column(
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            modifier = Modifier
                .heightIn(max = 360.dp)
                .verticalScroll(rememberScrollState())
        ) {
            rows.forEachIndexed { index, row ->
                SegmentedListItem(
                    shapes = expressiveSegmentedShapes(index, rows.size),
                    colors = if (row.failed) {
                        ListItemDefaults.segmentedColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                            supportingContentColor = MaterialTheme.colorScheme.onErrorContainer
                        )
                    } else {
                        ListItemDefaults.segmentedColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    supportingContent = if (row.failed && row.detail != null) {
                        { Text(row.detail) }
                    } else {
                        null
                    },
                    trailingContent = if (!row.failed && row.detail != null) {
                        { BackupStatusPill(row.detail) }
                    } else {
                        null
                    },
                    content = { Text(row.label) }
                )
            }
        }
    }
}

@Composable
private fun BackupStatusPill(label: String) {
    Surface(
        shape = ExpressiveShapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun BackupPrimaryButton(text: String, onClick: () -> Unit) {
    FilledTonalButton(
        onClick = withTapHaptic(onClick),
        shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium)
    ) {
        Text(text)
    }
}

@Composable
private fun BackupTextButton(text: String, onClick: () -> Unit) {
    TextButton(
        onClick = withTapHaptic(onClick),
        shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium)
    ) {
        Text(text)
    }
}
