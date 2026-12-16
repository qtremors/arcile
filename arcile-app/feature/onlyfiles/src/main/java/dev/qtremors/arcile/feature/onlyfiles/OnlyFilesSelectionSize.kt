package dev.qtremors.arcile.feature.onlyfiles

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import dev.qtremors.arcile.core.vault.domain.VaultNodeMetadata

/**
 * The size of a selection or clipboard, counting what is inside folders. A folder node's own size is
 * zero, so summing nodes alone showed "0 B" for a folder. Null while folders are still being counted
 * or when they can't be (a locked source vault), so the caller shows no size rather than a wrong one.
 */
@Composable
internal fun rememberVaultSelectionBytes(nodes: List<VaultNodeMetadata>, viewModel: OnlyFilesViewModel): Long? {
    val direct = nodes.takeIf { list -> list.none(VaultNodeMetadata::isDirectory) }?.sumOf(VaultNodeMetadata::sizeBytes)
    val counted by produceState<Long?>(initialValue = direct, nodes) {
        value = direct ?: viewModel.selectionTotals(nodes.map(VaultNodeMetadata::ref)).getOrNull()?.totalBytes
    }
    return direct ?: counted
}
