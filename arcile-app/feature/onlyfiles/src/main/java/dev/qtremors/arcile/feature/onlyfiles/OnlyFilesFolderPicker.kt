package dev.qtremors.arcile.feature.onlyfiles

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import dev.qtremors.arcile.core.storage.domain.FileModel
import dev.qtremors.arcile.core.storage.domain.SaveDestinationDirectory
import dev.qtremors.arcile.core.storage.domain.StorageVolume
import dev.qtremors.arcile.core.ui.picker.FolderPicker
import dev.qtremors.arcile.core.ui.picker.FolderPickerActions
import dev.qtremors.arcile.core.ui.picker.FolderPickerState

internal enum class VaultFolderPickerMode { CREATE, ATTACH }

internal data class VaultFolderPickerState(
    val mode: VaultFolderPickerMode,
    val current: SaveDestinationDirectory? = null,
    val entries: List<SaveDestinationDirectory> = emptyList(),
    val isLoading: Boolean = false,
    val volumes: List<StorageVolume> = emptyList(),
    /** The open folder is a vault, so Add existing can take it. */
    val holdsVault: Boolean = false
) {
    val canChoose: Boolean
        get() = !isLoading && current?.canSave == true && (mode == VaultFolderPickerMode.CREATE || holdsVault)
}

@Composable
internal fun VaultFolderPickerDialog(
    state: VaultFolderPickerState,
    onOpen: (String) -> Unit,
    onUp: () -> Unit,
    onChoose: () -> Unit,
    onDismiss: () -> Unit
) {
    val files = remember(state.entries) { state.entries.map { FileModel(it.name, it.path, isDirectory = true) } }
    FolderPicker(
        state = FolderPickerState(state.current, files, state.volumes, state.isLoading),
        confirmLabel = stringResource(
            if (state.mode == VaultFolderPickerMode.CREATE) R.string.onlyfiles_use_this_folder
            else R.string.onlyfiles_add_this_vault
        ),
        canChoose = state.canChoose,
        actions = FolderPickerActions(onOpen = onOpen, onUp = onUp, onChoose = onChoose, onDismiss = onDismiss),
        // An existing vault is attached as it is; only a new one may need a new folder.
        allowNewFolder = state.mode == VaultFolderPickerMode.CREATE
    )
}
