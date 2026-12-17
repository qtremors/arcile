package dev.qtremors.arcile.feature.settings.ui

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import dev.qtremors.arcile.core.ui.asString
import dev.qtremors.arcile.core.ui.backup.BackupExportedDialog
import dev.qtremors.arcile.core.ui.backup.BackupFailedDialog
import dev.qtremors.arcile.core.ui.backup.BackupRestorePreviewDialog
import dev.qtremors.arcile.core.ui.backup.BackupRestoredDialog
import dev.qtremors.arcile.feature.settings.PreferencesBackupUiState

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
        is PreferencesBackupUiState.RestorePreview -> BackupRestorePreviewDialog(
            items = state.preview.items,
            onRestore = { onApplyRestore(state.uri) },
            onCancel = onClear
        )
        is PreferencesBackupUiState.Exported -> BackupExportedDialog(
            fileName = state.result.fileName,
            failures = state.result.failures,
            onDismiss = onClear
        )
        is PreferencesBackupUiState.Restored -> BackupRestoredDialog(
            failures = state.result.failures,
            onRestart = onRestart,
            onLater = onClear
        )
        is PreferencesBackupUiState.Failed -> BackupFailedDialog(
            message = state.message.asString(LocalContext.current),
            onDismiss = onClear
        )
    }
}
