package dev.qtremors.arcile.feature.onboarding.ui

import androidx.compose.runtime.Composable
import dev.qtremors.arcile.core.ui.backup.BackupFailedDialog
import dev.qtremors.arcile.core.ui.backup.BackupRestorePreviewDialog
import dev.qtremors.arcile.core.ui.backup.BackupRestoredDialog
import dev.qtremors.arcile.feature.onboarding.OnboardingRestoreState

@Composable
internal fun OnboardingRestoreDialog(
    state: OnboardingRestoreState,
    onApplyRestoreBackup: () -> Unit,
    onDismissRestoreBackup: () -> Unit,
    onRestartApp: () -> Unit
) {
    when (state) {
        OnboardingRestoreState.Idle,
        OnboardingRestoreState.Busy -> Unit
        is OnboardingRestoreState.Preview -> BackupRestorePreviewDialog(
            items = state.items,
            onRestore = onApplyRestoreBackup,
            onCancel = onDismissRestoreBackup
        )
        is OnboardingRestoreState.Restored -> BackupRestoredDialog(
            failures = state.failures,
            onRestart = onRestartApp,
            onLater = onDismissRestoreBackup
        )
        is OnboardingRestoreState.Failed -> BackupFailedDialog(
            message = state.message,
            onDismiss = onDismissRestoreBackup
        )
    }
}
