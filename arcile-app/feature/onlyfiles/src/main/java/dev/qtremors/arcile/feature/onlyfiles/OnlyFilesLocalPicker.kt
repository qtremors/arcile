package dev.qtremors.arcile.feature.onlyfiles

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import dev.qtremors.arcile.core.storage.domain.FileModel
import dev.qtremors.arcile.core.storage.domain.SaveDestinationDirectory
import dev.qtremors.arcile.core.storage.domain.StorageVolume
import dev.qtremors.arcile.core.ui.R as UiR
import dev.qtremors.arcile.core.ui.picker.FolderPicker
import dev.qtremors.arcile.core.ui.picker.FolderPickerActions
import dev.qtremors.arcile.core.ui.picker.FolderPickerState

internal enum class OnlyFilesLocalPickerMode {
    IMPORT_FILES, MOVE_FILES_IN, IMPORT_FOLDER, EXPORT, MOVE_OUT, BACKUP_DESTINATION, BACKUP_SOURCE;

    val selectsFiles: Boolean get() = this == IMPORT_FILES || this == MOVE_FILES_IN
}

internal data class OnlyFilesLocalPickerState(
    val mode: OnlyFilesLocalPickerMode,
    val current: SaveDestinationDirectory? = null,
    val entries: List<FileModel> = emptyList(),
    val selectedPaths: Set<String> = emptySet(),
    val isLoading: Boolean = false,
    val volumes: List<StorageVolume> = emptyList(),
    /** The open folder is a vault backup, so a restore can take it. */
    val holdsBackup: Boolean = false
) {
    val canChoose: Boolean get() = !isLoading && when (mode) {
        OnlyFilesLocalPickerMode.IMPORT_FILES, OnlyFilesLocalPickerMode.MOVE_FILES_IN -> selectedPaths.isNotEmpty()
        OnlyFilesLocalPickerMode.IMPORT_FOLDER -> current != null
        OnlyFilesLocalPickerMode.BACKUP_SOURCE -> current != null && holdsBackup
        OnlyFilesLocalPickerMode.EXPORT, OnlyFilesLocalPickerMode.MOVE_OUT,
        OnlyFilesLocalPickerMode.BACKUP_DESTINATION -> current?.canSave == true
    }
}

@Composable
internal fun OnlyFilesLocalPickerDialog(
    state: OnlyFilesLocalPickerState,
    onOpenDirectory: (String) -> Unit,
    onToggleFile: (String) -> Unit,
    onUp: () -> Unit,
    onChoose: () -> Unit,
    onDismiss: () -> Unit
) {
    val label = when (state.mode) {
        OnlyFilesLocalPickerMode.IMPORT_FILES -> R.string.onlyfiles_import_files
        OnlyFilesLocalPickerMode.MOVE_FILES_IN -> R.string.onlyfiles_move_into_vault
        OnlyFilesLocalPickerMode.IMPORT_FOLDER -> R.string.onlyfiles_import_folder
        OnlyFilesLocalPickerMode.EXPORT -> R.string.onlyfiles_export_here
        OnlyFilesLocalPickerMode.MOVE_OUT -> R.string.onlyfiles_move_here
        OnlyFilesLocalPickerMode.BACKUP_DESTINATION -> R.string.onlyfiles_choose_backup_destination
        OnlyFilesLocalPickerMode.BACKUP_SOURCE -> R.string.onlyfiles_choose_backup_source
    }
    val selectsFiles = state.mode.selectsFiles
    FolderPicker(
        state = FolderPickerState(
            current = state.current,
            entries = state.entries,
            volumes = state.volumes,
            isLoading = state.isLoading,
            selectedPaths = state.selectedPaths.takeIf { selectsFiles }
        ),
        confirmLabel = stringResource(label),
        canChoose = state.canChoose,
        actions = FolderPickerActions(
            onOpen = onOpenDirectory,
            onUp = onUp,
            onChoose = onChoose,
            onDismiss = onDismiss,
            onToggleFile = onToggleFile
        ),
        rootTitle = stringResource(if (selectsFiles) UiR.string.folder_picker_files_title else UiR.string.folder_picker_title),
        // Backups and folder imports read an existing folder; exports may want a new one.
        allowNewFolder = state.mode == OnlyFilesLocalPickerMode.EXPORT ||
            state.mode == OnlyFilesLocalPickerMode.MOVE_OUT ||
            state.mode == OnlyFilesLocalPickerMode.BACKUP_DESTINATION
    )
}

@Composable
internal fun OnlyFilesPickerDialogs(state: OnlyFilesUiState, viewModel: OnlyFilesViewModel) {
    state.folderPicker?.let { picker ->
        VaultFolderPickerDialog(
            picker,
            viewModel::openVaultFolder,
            viewModel::navigateVaultFolderUp,
            viewModel::chooseVaultFolder,
            viewModel::cancelVaultFolderPicker
        )
    }
    state.localPicker?.let { picker ->
        OnlyFilesLocalPickerDialog(
            picker,
            viewModel::openLocalPickerDirectory,
            viewModel::toggleLocalPickerFile,
            viewModel::navigateLocalPickerUp,
            viewModel::chooseLocalPicker,
            viewModel::cancelLocalPicker
        )
    }
}
