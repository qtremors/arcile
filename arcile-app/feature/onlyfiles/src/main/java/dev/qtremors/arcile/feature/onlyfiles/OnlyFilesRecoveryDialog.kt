@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package dev.qtremors.arcile.feature.onlyfiles

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import dev.qtremors.arcile.core.ui.dialogs.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import dev.qtremors.arcile.core.ui.theme.expressiveSegmentedShapes
import dev.qtremors.arcile.core.ui.withTapHaptic
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.ui.asString
import dev.qtremors.arcile.core.vault.domain.VaultRecoveryKind
import dev.qtremors.arcile.core.vault.domain.VaultRecoveryQueue
import java.text.DateFormat
import java.util.Date
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LoadingIndicator

@Composable
internal fun OnlyFilesRecoveryDialog(
    panel: OnlyFilesRecoveryState,
    onResume: (VaultRecoveryQueue) -> Unit,
    onDiscard: (VaultRecoveryQueue) -> Unit,
    onDismiss: () -> Unit
) {
    var discard by remember { mutableStateOf<VaultRecoveryQueue?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.onlyfiles_interrupted_transfers_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (panel.loading) LoadingIndicator()
                panel.error?.let { Text(it.asString(), color = MaterialTheme.colorScheme.error) }
                if (!panel.loading && panel.error == null && panel.queues.isEmpty()) {
                    Text(stringResource(R.string.onlyfiles_recovery_empty))
                }
                if (panel.queues.isNotEmpty()) LazyColumn(
                    modifier = Modifier.heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
                ) {
                    itemsIndexed(panel.queues, key = { _, queue -> queue.id }) { index, queue ->
                        RecoveryQueueRow(
                            queue = queue,
                            index = index,
                            count = panel.queues.size,
                            enabled = !panel.loading,
                            onResume = { onResume(queue) },
                            onDiscard = { discard = queue }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = withTapHaptic(onDismiss), shapes = ButtonDefaults.shapes()) {
                Text(stringResource(R.string.onlyfiles_recovery_close))
            }
        }
    )
    discard?.let { queue ->
        AlertDialog(
            onDismissRequest = { discard = null },
            title = { Text(stringResource(R.string.onlyfiles_recovery_discard)) },
            text = { Text(stringResource(R.string.onlyfiles_recovery_discard_description)) },
            confirmButton = {
                FilledTonalButton(
                    onClick = withTapHaptic { discard = null; onDiscard(queue) },
                    shapes = ButtonDefaults.shapes(),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                ) {
                    Text(stringResource(R.string.onlyfiles_recovery_discard))
                }
            },
            dismissButton = {
                TextButton(onClick = withTapHaptic { discard = null }, shapes = ButtonDefaults.shapes()) {
                    Text(stringResource(R.string.onlyfiles_cancel))
                }
            }
        )
    }
}

/** One interrupted transfer as a connected row, with its actions at the bottom edge. */
@Composable
private fun RecoveryQueueRow(
    queue: VaultRecoveryQueue,
    index: Int,
    count: Int,
    enabled: Boolean,
    onResume: () -> Unit,
    onDiscard: () -> Unit
) {
    val title = when (queue.kind) {
        VaultRecoveryKind.IMPORT -> R.string.onlyfiles_recovery_import
        VaultRecoveryKind.EXPORT -> R.string.onlyfiles_recovery_export
        VaultRecoveryKind.PASTE -> R.string.onlyfiles_recovery_paste
        null -> R.string.onlyfiles_recovery_unreadable
    }
    val date = remember(queue.createdAtMillis) {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(queue.createdAtMillis))
    }
    Surface(
        shape = expressiveSegmentedShapes(index, count).shape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 8.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
            Text(date, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (queue.kind != null) {
                Text(
                    stringResource(R.string.onlyfiles_recovery_counts, queue.settledItems, queue.remainingItems),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            if (queue.hasUncertainItem) {
                val indices = queue.uncertainItemIndices.ifEmpty { listOf(queue.settledItems) }
                for (item in indices) {
                    Text(stringResource(R.string.onlyfiles_recovery_uncertain, item + 1), style = MaterialTheme.typography.bodyMedium)
                }
            }
            if (queue.wasMove && queue.remainingItems > 0) {
                Text(stringResource(R.string.onlyfiles_recovery_move), style = MaterialTheme.typography.bodyMedium)
            }
            if (queue.lockedSourceVaults.isNotEmpty()) {
                Text(stringResource(R.string.onlyfiles_recovery_unlock_source), style = MaterialTheme.typography.bodyMedium)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                TextButton(enabled = enabled, onClick = withTapHaptic(onDiscard), shapes = ButtonDefaults.shapes()) {
                    Text(stringResource(R.string.onlyfiles_recovery_discard))
                }
                if (queue.remainingItems > 0) {
                    FilledTonalButton(
                        enabled = enabled && queue.lockedSourceVaults.isEmpty(),
                        onClick = withTapHaptic(onResume),
                        shapes = ButtonDefaults.shapes()
                    ) {
                        Text(stringResource(if (queue.wasMove) R.string.onlyfiles_recovery_resume_copy else R.string.onlyfiles_recovery_resume))
                    }
                }
            }
        }
    }
}
