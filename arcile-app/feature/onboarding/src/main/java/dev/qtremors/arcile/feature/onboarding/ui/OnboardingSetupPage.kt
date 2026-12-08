package dev.qtremors.arcile.feature.onboarding.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SettingsBackupRestore
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.rememberArcileHaptics
import dev.qtremors.arcile.core.ui.settings.AccentColorSelector
import dev.qtremors.arcile.core.ui.settings.SettingsSection
import dev.qtremors.arcile.core.ui.settings.ThemeModeSelector
import dev.qtremors.arcile.core.ui.theme.ExpressiveShapes
import dev.qtremors.arcile.core.ui.theme.UiPreferences
import dev.qtremors.arcile.core.ui.theme.expressiveSegmentedShapes
import dev.qtremors.arcile.core.ui.theme.spacing
import dev.qtremors.arcile.core.ui.withTapHaptic
import dev.qtremors.arcile.feature.onboarding.OnboardingRestoreState
import dev.qtremors.arcile.feature.onboarding.OnboardingUiState

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun OnboardingSetupPermissions(
    state: OnboardingUiState,
    currentUiPreferences: UiPreferences,
    onThemeChange: (UiPreferences) -> Unit,
    restoreState: OnboardingRestoreState,
    onChooseRestoreBackup: () -> Unit,
    onOpenStoragePermissionSettings: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    showOlderAndroidWarning: Boolean
) {
    val haptics = rememberArcileHaptics()
    OnboardingPage(
        icon = Icons.Default.Settings,
        title = stringResource(R.string.onboarding_configure_title),
        description = stringResource(R.string.onboarding_configure_description),
        hasBodyContent = true
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        Column(
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
        ) {
            Surface(
                shape = expressiveSegmentedShapes(index = 0, count = 2).shape,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                ThemeModeSelector(
                    currentMode = currentUiPreferences.themeMode,
                    onModeSelected = { onThemeChange(currentUiPreferences.copy(themeMode = it)) }
                )
            }
            Surface(
                shape = expressiveSegmentedShapes(index = 1, count = 2).shape,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                AccentColorSelector(
                    currentAccent = currentUiPreferences.accentColor,
                    onAccentSelected = { onThemeChange(currentUiPreferences.copy(accentColor = it)) }
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))

        val openStorageClick = {
            haptics.selectionChanged()
            onOpenStoragePermissionSettings()
        }
        val openNotificationsClick = {
            haptics.selectionChanged()
            onRequestNotificationPermission()
        }
        val accessItemCount = 1 + (if (state.notificationPermissionRequired) 1 else 0)
        SettingsSection(title = stringResource(R.string.onboarding_system_access)) {
            OnboardingPermissionRow(
                index = 0,
                count = accessItemCount,
                title = stringResource(R.string.onboarding_storage_title),
                description = stringResource(R.string.onboarding_storage_description),
                icon = Icons.Default.Storage,
                granted = state.hasStoragePermission,
                grantedLabel = stringResource(R.string.onboarding_permission_granted),
                actionLabel = stringResource(R.string.onboarding_permission_grant),
                actionIsRequired = true,
                onClick = openStorageClick
            )

            if (state.notificationPermissionRequired) {
                OnboardingPermissionRow(
                    index = 1,
                    count = accessItemCount,
                    title = stringResource(R.string.onboarding_notifications_title),
                    description = stringResource(R.string.onboarding_notifications_description),
                    icon = Icons.Default.Notifications,
                    granted = state.hasNotificationPermission,
                    grantedLabel = stringResource(R.string.onboarding_permission_enabled),
                    actionLabel = stringResource(R.string.onboarding_enable_notifications),
                    onClick = openNotificationsClick
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        FilledTonalButton(
            onClick = withTapHaptic(onChooseRestoreBackup),
            enabled = restoreState != OnboardingRestoreState.Busy,
            modifier = Modifier
                .fillMaxWidth(),
            shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium)
        ) {
            Icon(Icons.Default.SettingsBackupRestore, contentDescription = null)
            Spacer(modifier = Modifier.size(MaterialTheme.spacing.small))
            Text(stringResource(R.string.onboarding_restore_backup_action))
        }

        if (showOlderAndroidWarning) {
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.WarningAmber,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.onboarding_limited_android_title),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Text(
                            text = stringResource(R.string.onboarding_limited_android_description),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun OnboardingPermissionRow(
    index: Int,
    count: Int,
    title: String,
    description: String,
    icon: ImageVector,
    granted: Boolean,
    grantedLabel: String,
    actionLabel: String,
    onClick: () -> Unit,
    actionIsRequired: Boolean = false
) {
    SegmentedListItem(
        onClick = { if (!granted) onClick() },
        shapes = expressiveSegmentedShapes(index, count),
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        content = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium
            )
        },
        supportingContent = {
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium
            )
        },
        leadingContent = {
            Box(
                modifier = Modifier.fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp))
                    }
                }
            }
        },
        trailingContent = {
            Box(
                modifier = Modifier.fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                if (granted) {
                    PermissionStatusChip(
                        label = grantedLabel,
                        icon = Icons.Default.CheckCircle,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                } else {
                    FilledTonalButton(
                        onClick = onClick,
                        shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium),
                        colors = if (actionIsRequired) {
                            ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            )
                        } else {
                            ButtonDefaults.filledTonalButtonColors()
                        },
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp)
                    ) {
                        Text(actionLabel)
                    }
                }
            }
        }
    )
}

@Composable
private fun PermissionStatusChip(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color
) {
    Surface(
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
internal fun RestoreStatusPill(label: String) {
    Surface(
        shape = ExpressiveShapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
        )
    }
}
