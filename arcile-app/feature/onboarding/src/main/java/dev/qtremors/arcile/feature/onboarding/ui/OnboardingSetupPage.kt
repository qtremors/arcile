package dev.qtremors.arcile.feature.onboarding.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.settings.AccentColorSelector
import dev.qtremors.arcile.core.ui.settings.SettingsSection
import dev.qtremors.arcile.core.ui.settings.ThemeModeSelector
import dev.qtremors.arcile.core.ui.theme.ExpressiveShapes
import dev.qtremors.arcile.core.ui.theme.AccentColor
import dev.qtremors.arcile.core.ui.theme.UiPreferences
import dev.qtremors.arcile.core.ui.theme.expressiveSegmentedShapes
import dev.qtremors.arcile.core.ui.withTapHaptic
import dev.qtremors.arcile.feature.onboarding.OnboardingRestoreState
import dev.qtremors.arcile.feature.onboarding.OnboardingUiState

@Composable
internal fun OnboardingSetupPermissions(
    state: OnboardingUiState,
    currentUiPreferences: UiPreferences,
    onThemeChange: (UiPreferences) -> Unit,
    restoreState: OnboardingRestoreState,
    onChooseRestoreBackup: () -> Unit,
    onOpenStoragePermissionSettings: () -> Unit,
    onRequestNotificationPermission: () -> Unit
) {
    OnboardingPage(
        title = stringResource(R.string.onboarding_configure_title),
        description = stringResource(R.string.onboarding_configure_description)
    ) {
        SettingsSection(title = stringResource(R.string.section_appearance)) {
            Surface(
                shape = expressiveSegmentedShapes(index = 0, count = 2).shape,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                ThemeModeSelector(uiPreferences = currentUiPreferences, onChange = onThemeChange)
            }
            Surface(
                shape = expressiveSegmentedShapes(index = 1, count = 2).shape,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                AccentColorSelector(
                    currentAccent = currentUiPreferences.accentColor,
                    onAccentSelected = { onThemeChange(currentUiPreferences.copy(accentColor = it)) },
                    customAccentHex = currentUiPreferences.customAccentColorHex,
                    onCustomAccent = { hex ->
                        onThemeChange(currentUiPreferences.copy(accentColor = AccentColor.CUSTOM, customAccentColorHex = hex))
                    }
                )
            }
        }

        // Access sits low, in thumb reach and next to the button that waits on it.
        val accessCount = if (state.notificationPermissionRequired) 2 else 1
        SettingsSection(title = stringResource(R.string.onboarding_section_access)) {
            OnboardingRow(
                index = 0,
                count = accessCount,
                icon = Icons.Default.Storage,
                title = stringResource(R.string.onboarding_storage_title),
                supporting = stringResource(R.string.onboarding_storage_description)
            ) {
                AccessAction(granted = state.hasStoragePermission, onAllow = onOpenStoragePermissionSettings)
            }
            if (state.notificationPermissionRequired) {
                OnboardingRow(
                    index = 1,
                    count = accessCount,
                    icon = Icons.Default.Notifications,
                    title = stringResource(R.string.onboarding_notifications_title),
                    supporting = stringResource(R.string.onboarding_notifications_description)
                ) {
                    AccessAction(granted = state.hasNotificationPermission, onAllow = onRequestNotificationPermission)
                }
            }
        }

        SettingsSection(title = stringResource(R.string.section_setup)) {
            RestoreBackupRow(busy = restoreState == OnboardingRestoreState.Busy, onClick = onChooseRestoreBackup)
        }
    }
}

/** Allow until granted, then a status in its place. */
@Composable
private fun AccessAction(granted: Boolean, onAllow: () -> Unit) {
    if (granted) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                Text(stringResource(R.string.onboarding_permission_granted), style = MaterialTheme.typography.labelLarge)
            }
        }
    } else {
        FilledTonalButton(
            onClick = withTapHaptic(onAllow),
            shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium),
            contentPadding = PaddingValues(horizontal = 16.dp)
        ) {
            Text(stringResource(R.string.onboarding_permission_grant))
        }
    }
}

/** The same row Settings uses to restore, so a returning user finds it where they expect. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RestoreBackupRow(busy: Boolean, onClick: () -> Unit) {
    SegmentedListItem(
        onClick = withTapHaptic(onClick),
        enabled = !busy,
        shapes = expressiveSegmentedShapes(index = 0, count = 1),
        content = { Text(stringResource(R.string.settings_backup_restore)) },
        supportingContent = { Text(stringResource(R.string.onboarding_restore_description)) },
        leadingContent = {
            Box(Modifier.fillMaxHeight(), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.FileDownload, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
        },
        trailingContent = if (busy) {
            {
                Box(Modifier.fillMaxHeight(), contentAlignment = Alignment.Center) {
                    LoadingIndicator(Modifier.padding(2.dp))
                }
            }
        } else {
            null
        },
        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    )
}
