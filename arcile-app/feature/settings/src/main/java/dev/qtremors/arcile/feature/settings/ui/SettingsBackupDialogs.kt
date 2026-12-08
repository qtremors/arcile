package dev.qtremors.arcile.feature.settings.ui

import dev.qtremors.arcile.core.ui.withTapHaptic
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import dev.qtremors.arcile.core.ui.dialogs.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.asString
import dev.qtremors.arcile.core.ui.backup.PreferencesBackupFailure
import dev.qtremors.arcile.core.ui.backup.PreferencesBackupItem
import dev.qtremors.arcile.core.ui.backup.PreferencesBackupItemStatus
import dev.qtremors.arcile.core.ui.backup.PreferencesBackupOperationResult
import dev.qtremors.arcile.feature.settings.PreferencesBackupUiState
import dev.qtremors.arcile.core.ui.theme.ExpressiveShapes
import dev.qtremors.arcile.core.ui.theme.expressiveSegmentedShapes
import androidx.compose.material3.ButtonDefaults

@Composable
internal fun SettingsBackupDialogs(
    state: PreferencesBackupUiState,
    onApplyRestore: (Uri) -> Unit,
    onClear: () -> Unit,
    onRestart: () -> Unit
) {
    when (state) {
        PreferencesBackupUiState.Idle,
        PreferencesBackupUiState.Busy -> Unit
        is PreferencesBackupUiState.RestorePreview -> AlertDialog(
            onDismissRequest = onClear,
            title = { Text(stringResource(R.string.settings_backup_restore_preview_title)) },
            text = {
                BackupItemList(
                    description = stringResource(R.string.settings_backup_restore_preview_description),
                    items = state.preview.items
                )
            },
            confirmButton = {
                DialogButton(
                    text = stringResource(R.string.settings_backup_restore),
                    onClick = { onApplyRestore(state.uri) }
                )
            },
            dismissButton = {
                DialogButton(text = stringResource(R.string.cancel), onClick = onClear)
            }
        )
        is PreferencesBackupUiState.Exported -> AlertDialog(
            onDismissRequest = onClear,
            title = { Text(stringResource(R.string.settings_backup_export_complete_title)) },
            text = {
                BackupResultList(
                    description = androidx.compose.ui.res.pluralStringResource(
                        R.plurals.settings_backup_export_complete_description,
                        state.result.successCount,
                        state.result.successCount
                    ),
                    result = state.result
                )
            },
            confirmButton = {
                DialogButton(text = stringResource(R.string.ok), onClick = onClear)
            }
        )
        is PreferencesBackupUiState.Restored -> AlertDialog(
            onDismissRequest = onClear,
            title = { Text(stringResource(R.string.settings_backup_restore_complete_title)) },
            text = {
                BackupResultList(
                    description = androidx.compose.ui.res.pluralStringResource(
                        R.plurals.settings_backup_restore_complete_description,
                        state.result.successCount,
                        state.result.successCount
                    ),
                    result = state.result
                )
            },
            confirmButton = {
                DialogButton(text = stringResource(R.string.restart_now), onClick = onRestart)
            },
            dismissButton = {
                DialogButton(text = stringResource(R.string.later), onClick = onClear)
            }
        )
        is PreferencesBackupUiState.Failed -> AlertDialog(
            onDismissRequest = onClear,
            title = { Text(stringResource(R.string.settings_backup_failed_title)) },
            text = { Text(state.message.asString(LocalContext.current)) },
            confirmButton = {
                DialogButton(text = stringResource(R.string.ok), onClick = onClear)
            }
        )
    }
}

@Composable
private fun DialogButton(text: String, onClick: () -> Unit) {
    TextButton(
        onClick = withTapHaptic(onClick),
        shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium)
    ) {
        Text(text)
    }
}

@Composable
private fun BackupItemList(
    description: String,
    items: List<PreferencesBackupItem>
) {
    BackupResultGroup(description = description, items = items, failures = emptyList())
}

@Composable
private fun BackupResultList(
    description: String,
    result: PreferencesBackupOperationResult
) {
    BackupResultGroup(description = description, items = result.items, failures = result.failures)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BackupResultGroup(
    description: String,
    items: List<PreferencesBackupItem>,
    failures: List<PreferencesBackupFailure>
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(description, style = MaterialTheme.typography.bodyMedium)
        val count = items.size + failures.size
        Column(
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            modifier = Modifier
                .heightIn(max = 360.dp)
                .verticalScroll(rememberScrollState())
        ) {
            items.forEachIndexed { index, item ->
                SegmentedListItem(
                    shapes = expressiveSegmentedShapes(index, count),
                    colors = ListItemDefaults.segmentedColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    supportingContent = { Text(stringResource(item.status.labelRes())) },
                    content = { Text(item.label) }
                )
            }
            failures.forEachIndexed { index, failure ->
                SegmentedListItem(
                    shapes = expressiveSegmentedShapes(items.size + index, count),
                    colors = ListItemDefaults.segmentedColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        supportingContentColor = MaterialTheme.colorScheme.onErrorContainer
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    supportingContent = { Text(failure.message) },
                    content = { Text(failure.label) }
                )
            }
        }
    }
}

private fun PreferencesBackupItemStatus.labelRes(): Int = when (this) {
    PreferencesBackupItemStatus.Exported -> R.string.settings_backup_status_exported
    PreferencesBackupItemStatus.WillRestore -> R.string.settings_backup_status_will_restore
    PreferencesBackupItemStatus.WillReset -> R.string.settings_backup_status_will_reset
    PreferencesBackupItemStatus.Restored -> R.string.settings_backup_status_restored
    PreferencesBackupItemStatus.Reset -> R.string.settings_backup_status_reset
}
