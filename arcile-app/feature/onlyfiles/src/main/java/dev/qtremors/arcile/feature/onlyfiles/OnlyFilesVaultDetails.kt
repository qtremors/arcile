@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package dev.qtremors.arcile.feature.onlyfiles

import dev.qtremors.arcile.core.ui.TextButtonLabelInset
import androidx.compose.foundation.layout.offset
import dev.qtremors.arcile.core.ui.theme.expressiveSegmentedShapes
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.ListItemDefaults
import dev.qtremors.arcile.core.ui.withTapHaptic
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.ui.dialogs.AlertDialog
import dev.qtremors.arcile.core.vault.domain.VaultExternalGrant
import dev.qtremors.arcile.core.vault.domain.VaultId
import dev.qtremors.arcile.core.vault.domain.VaultStorageUsage
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import dev.qtremors.arcile.core.ui.R as UiR
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator

@Composable
internal fun VaultStorageUsageDialog(
    vault: VaultId,
    loadUsage: suspend (VaultId) -> Result<VaultStorageUsage>,
    onDismiss: () -> Unit
) {
    var result by remember(vault) { mutableStateOf<Result<VaultStorageUsage>?>(null) }
    LaunchedEffect(vault) { result = loadUsage(vault) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.onlyfiles_vault_storage_usage)) },
        text = {
            val usage = result?.getOrNull()
            when {
                usage != null -> VaultStorageUsageContent(usage)
                result == null -> LinearWavyProgressIndicator(Modifier.fillMaxWidth())
                else -> Text(stringResource(R.string.onlyfiles_vault_storage_unavailable))
            }
        },
        confirmButton = { TextButton(onClick = withTapHaptic(onDismiss), shapes = ButtonDefaults.shapes()) { Text(stringResource(UiR.string.action_close)) } }
    )
}

@Composable
private fun VaultStorageUsageContent(usage: VaultStorageUsage) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val bytes = usage.storedBytes
        val formatted = if (bytes == null) stringResource(R.string.onlyfiles_vault_storage_unavailable)
        else formatBytes(context, bytes)
        Text(
            stringResource(
                if (usage.storedBytesPartial) R.string.onlyfiles_vault_storage_at_least else R.string.onlyfiles_vault_storage_bytes,
                formatted
            ),
            style = MaterialTheme.typography.titleSmall
        )
        if (usage.folderCount > 0) {
            Text(stringResource(R.string.onlyfiles_vault_storage_folder_sizes))
            if (usage.foldersMeasured < usage.folderCount) {
                Text(
                    stringResource(R.string.onlyfiles_vault_storage_partial, usage.foldersMeasured, usage.folderCount),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            val folders = usage.largestFolders
            LazyColumn(
                Modifier.heightIn(max = 340.dp),
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
            ) {
                itemsIndexed(folders, key = { _, folder -> folder.id.value }) { index, folder ->
                    SegmentedListItem(
                        shapes = expressiveSegmentedShapes(index, folders.size),
                        colors = ListItemDefaults.segmentedColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                        ),
                        leadingContent = { Icon(Icons.Outlined.Folder, contentDescription = null) },
                        trailingContent = { Text(formatBytes(context, folder.totalBytes)) },
                        content = { Text(folder.name, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }
            }
        }
    }
}

@Composable
internal fun VaultExternalGrantsDialog(
    vault: VaultId,
    mount: Long,
    viewModel: OnlyFilesViewModel,
    onDismiss: () -> Unit
) {
    var grants by remember(vault, mount) { mutableStateOf<List<VaultExternalGrant>?>(null) }
    var revoking by remember(vault, mount) { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val formatter = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }
    LaunchedEffect(vault, mount) {
        while (isActive) {
            val refreshed = viewModel.vaultExternalGrants(vault, mount)
            if (revoking == null) grants = refreshed
            delay(2_000L)
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.onlyfiles_vault_external_access)) },
        text = {
            val active = grants
            when {
                active == null -> LinearWavyProgressIndicator(Modifier.fillMaxWidth())
                active.isEmpty() -> Text(stringResource(R.string.onlyfiles_vault_no_grants))
                else -> LazyColumn(
                    Modifier.heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
                ) {
                    itemsIndexed(active, key = { _, grant -> grant.token }) { index, grant ->
                        SegmentedListItem(
                            shapes = expressiveSegmentedShapes(index, active.size),
                            colors = ListItemDefaults.segmentedColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                            ),
                            supportingContent = {
                                Text(
                                    stringResource(
                                        R.string.onlyfiles_vault_grant_expires, formatter.format(Date(grant.expiresAtMillis))
                                    )
                                )
                            },
                            trailingContent = {
                                TextButton(
                                    // The trailing slot already leaves 16 dp; this keeps the label there, not 32 dp in.
                                    modifier = Modifier.offset(x = TextButtonLabelInset),
                                    enabled = revoking == null,
                                    onClick = withTapHaptic {
                                        revoking = grant.token
                                        scope.launch {
                                            try {
                                                viewModel.revokeVaultExternalGrant(vault, mount, grant.token)
                                                grants = viewModel.vaultExternalGrants(vault, mount)
                                            } finally {
                                                revoking = null
                                            }
                                        }
                                    },
                                    shapes = ButtonDefaults.shapes()
                                ) { Text(stringResource(R.string.onlyfiles_vault_revoke_grant)) }
                            },
                            content = { Text(grant.displayName, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = withTapHaptic(onDismiss), shapes = ButtonDefaults.shapes()) { Text(stringResource(UiR.string.action_close)) } }
    )
}
