package dev.qtremors.arcile.feature.onboarding

import dev.qtremors.arcile.core.ui.backup.PreferencesBackupFailure
import dev.qtremors.arcile.core.ui.backup.PreferencesBackupItem
import dev.qtremors.arcile.core.ui.backup.PreferencesBackupOperationResult
import dev.qtremors.arcile.core.ui.backup.PreferencesBackupPreview

internal sealed interface OnboardingBackupState {
    data object Idle : OnboardingBackupState
    data object Busy : OnboardingBackupState
    data class Preview(val value: PreferencesBackupPreview) : OnboardingBackupState
    data class Restored(val value: PreferencesBackupOperationResult) : OnboardingBackupState
    data class Failed(val message: String?) : OnboardingBackupState
}

internal sealed interface OnboardingRestoreState {
    data object Idle : OnboardingRestoreState
    data object Busy : OnboardingRestoreState
    data class Preview(val items: List<PreferencesBackupItem>) : OnboardingRestoreState
    data class Restored(val failures: List<PreferencesBackupFailure>) : OnboardingRestoreState
    data class Failed(val message: String) : OnboardingRestoreState
}
