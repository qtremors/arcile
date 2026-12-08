package dev.qtremors.arcile.feature.onboarding.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.SettingsBackupRestore
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.dialogs.AlertDialog
import dev.qtremors.arcile.core.ui.theme.ExpressiveShapes
import dev.qtremors.arcile.core.ui.theme.expressiveSegmentedShapes
import dev.qtremors.arcile.core.ui.theme.spacing
import dev.qtremors.arcile.core.ui.withTapHaptic
import dev.qtremors.arcile.feature.onboarding.OnboardingRestoreFailure
import dev.qtremors.arcile.feature.onboarding.OnboardingRestoreItem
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
        is OnboardingRestoreState.Preview -> AlertDialog(
            onDismissRequest = onDismissRestoreBackup,
            icon = { Icon(Icons.Default.SettingsBackupRestore, contentDescription = null) },
            title = { Text(stringResource(R.string.settings_backup_restore_preview_title)) },
            text = {
                OnboardingRestoreItemList(
                    description = stringResource(R.string.settings_backup_restore_preview_description),
                    items = state.items,
                    failures = emptyList()
                )
            },
            confirmButton = {
                FilledTonalButton(
                    onClick = withTapHaptic(onApplyRestoreBackup),
                    shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.settings_backup_restore))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = withTapHaptic(onDismissRestoreBackup),
                    shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium)
                ) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
        is OnboardingRestoreState.Restored -> AlertDialog(
            onDismissRequest = onDismissRestoreBackup,
            icon = { Icon(Icons.Default.CheckCircle, contentDescription = null) },
            title = { Text(stringResource(R.string.settings_backup_restore_complete_title)) },
            text = {
                OnboardingRestoreItemList(
                    description = pluralStringResource(R.plurals.settings_backup_restore_complete_description, state.items.size, state.items.size),
                    items = state.items,
                    failures = state.failures
                )
            },
            confirmButton = {
                FilledTonalButton(
                    onClick = withTapHaptic(onRestartApp),
                    shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.restart_now))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = withTapHaptic(onDismissRestoreBackup),
                    shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium)
                ) {
                    Text(stringResource(R.string.later))
                }
            }
        )
        is OnboardingRestoreState.Failed -> AlertDialog(
            onDismissRequest = onDismissRestoreBackup,
            icon = { Icon(Icons.Default.WarningAmber, contentDescription = null) },
            title = { Text(stringResource(R.string.settings_backup_failed_title)) },
            text = { Text(state.message) },
            confirmButton = {
                FilledTonalButton(
                    onClick = withTapHaptic(onDismissRestoreBackup),
                    shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.ok))
                }
            }
        )
    }
}
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun OnboardingRestoreItemList(
    description: String,
    items: List<OnboardingRestoreItem>,
    failures: List<OnboardingRestoreFailure>
) {
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.space12)) {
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
                    supportingContent = { RestoreStatusPill(label = item.status) },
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
