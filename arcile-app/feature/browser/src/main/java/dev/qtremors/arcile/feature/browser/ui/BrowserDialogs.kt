package dev.qtremors.arcile.feature.browser.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.storage.domain.FileListingPreferences
import dev.qtremors.arcile.core.storage.domain.storageParentPath
import dev.qtremors.arcile.core.storage.domain.storagePathName
import dev.qtremors.arcile.core.storage.domain.storagePathNameWithoutExtension
import dev.qtremors.arcile.feature.browser.BrowserUiState
import dev.qtremors.arcile.core.ui.PasteConflictDialog
import dev.qtremors.arcile.core.ui.SearchFiltersSheet
import dev.qtremors.arcile.core.ui.FileViewOptionsSheet
import dev.qtremors.arcile.core.ui.dialogs.ClipboardContentsDialog
import dev.qtremors.arcile.core.ui.dialogs.CreateSyntheticFileDialog
import dev.qtremors.arcile.core.ui.dialogs.CreateFileDialog
import dev.qtremors.arcile.core.ui.dialogs.CreateFolderDialog
import dev.qtremors.arcile.core.ui.dialogs.DeleteConfirmationDialog
import dev.qtremors.arcile.core.ui.dialogs.PropertiesDialog
import dev.qtremors.arcile.core.ui.dialogs.BatchRenameDialog
import dev.qtremors.arcile.core.ui.dialogs.RenameDialog
import dev.qtremors.arcile.core.storage.domain.storagePathName

@Composable
internal fun BrowserDialogs(
    state: BrowserUiState,
    currentPresentation: FileListingPreferences,
    dialogVisibility: BrowserDialogVisibility,
    selectionIntents: BrowserSelectionIntents,
    mutationIntents: BrowserMutationIntents,
    searchIntents: BrowserSearchIntents,
    clipboardIntents: BrowserClipboardIntents,
    archiveIntents: BrowserArchiveIntents,
    gridContentWidth: Dp? = null,
    batchRenameHistory: List<String> = emptyList()
) {
    if (state.isSearchFilterMenuVisible) {
        SearchFiltersSheet(
            currentFilters = state.activeSearchFilters,
            onApplyFilters = { searchIntents.onSearchFiltersChange(it) },
            onDismiss = { searchIntents.onToggleSearchFilterMenu(false) },
            showCategoryFilter = !state.isCategoryScreen
        )
    }

    if (dialogVisibility.showCreateFolderDialog) {
        CreateFolderDialog(
            onDismiss = { dialogVisibility.showCreateFolderDialog = false },
            onConfirm = { name ->
                mutationIntents.onCreateFolder(name)
                dialogVisibility.showCreateFolderDialog = false
            },
            existingNames = state.displayState.existingNames,
            destinationPath = state.currentPath
        )
    }

    if (state.showTrashConfirmation || state.showPermanentDeleteConfirmation) {
        DeleteConfirmationDialog(
            selectedCount = state.selectedFiles.size,
            isPermanentDeleteChecked = state.isPermanentDeleteChecked,
            isPermanentDeleteToggleEnabled = state.isPermanentDeleteToggleEnabled,
            onConfirm = mutationIntents.onConfirmDelete,
            onDismiss = mutationIntents.onDismissDeleteConfirmation,
            onTogglePermanentDelete = mutationIntents.onTogglePermanentDelete,
            decision = state.deleteDecision,
            isShredChecked = state.isShredChecked,
            onToggleShred = mutationIntents.onToggleShred
        )
    }

    if (state.showMixedDeleteExplanation) {
        DeleteConfirmationDialog(
            selectedCount = state.selectedFiles.size,
            isPermanentDeleteChecked = true,
            isPermanentDeleteToggleEnabled = false,
            onConfirm = {},
            onDismiss = mutationIntents.onDismissDeleteConfirmation,
            onTogglePermanentDelete = {},
            decision = state.deleteDecision
        )
    }

    if (dialogVisibility.showCreateFileDialog) {
        CreateFileDialog(
            onDismiss = { dialogVisibility.showCreateFileDialog = false },
            onConfirm = { fileName ->
                dialogVisibility.showCreateFileDialog = false
                mutationIntents.onCreateFile(fileName)
            },
            existingNames = state.displayState.existingNames,
            destinationPath = state.currentPath
        )
    }

    if (dialogVisibility.showCreateSyntheticFileDialog) {
        CreateSyntheticFileDialog(
            onDismiss = { dialogVisibility.showCreateSyntheticFileDialog = false },
            onConfirm = { fileName, size ->
                dialogVisibility.showCreateSyntheticFileDialog = false
                mutationIntents.onCreateSyntheticFile(fileName, size)
            }
        )
    }

    if (dialogVisibility.showCreateArchiveDialog && state.selectedFiles.isNotEmpty()) {
        val defaultName = remember(state.selectedFiles) {
            state.selectedFiles.singleOrNull()
                ?.let(::storagePathNameWithoutExtension)
                ?.ifBlank { "Archive" }
                ?: "Archive"
        }
        CreateArchiveDialog(
            defaultName = defaultName,
            selectedCount = state.selectedFiles.size,
            destinationPath = state.currentPath,
            existingNames = state.displayState.existingNames,
            onDismiss = { dialogVisibility.showCreateArchiveDialog = false },
            onConfirm = { name, format, compressionLevel, password ->
                dialogVisibility.showCreateArchiveDialog = false
                archiveIntents.onCreateArchiveFromSelection(name, format, compressionLevel, password)
            }
        )
    }

    if (dialogVisibility.showExtractArchiveDialog && (state.selectedFiles.size == 1 || state.archiveContext != null)) {
        val archivePath = state.archiveContext?.archivePath ?: state.selectedFiles.first()
        val nestedInPath = state.archiveContext?.nestedInPath
        val parentPath = storageParentPath(nestedInPath ?: archivePath).orEmpty()
        ExtractArchiveDialog(
            archiveName = storagePathName(archivePath),
            defaultDestinationPath = parentPath,
            // A nested archive is a private copy: its own folder isn't somewhere the user can reach.
            folderOnly = nestedInPath != null,
            onDismiss = { dialogVisibility.showExtractArchiveDialog = false },
            onConfirm = { target, customDestination ->
                dialogVisibility.showExtractArchiveDialog = false
                when {
                    state.archiveContext != null && state.selectedFiles.isNotEmpty() ->
                        archiveIntents.onExtractSelectedArchiveEntries(target, customDestination)
                    state.archiveContext?.entryPrefix != null ->
                        archiveIntents.onExtractCurrentArchiveFolder(target, customDestination)
                    else -> archiveIntents.onExtractArchive(target, customDestination)
                }
            }
        )
    }

    state.archiveContext?.takeIf { it.passwordRequired }?.let { archive ->
        ArchivePasswordPromptDialog(
            archiveName = archive.archiveName,
            onDismiss = archiveIntents.onDismissArchivePassword,
            onConfirm = archiveIntents.onSubmitArchivePassword,
            // Asked again while a password is set: the one tried didn't open it.
            wrongPassword = archive.password != null
        )
    }

    if (dialogVisibility.showRenameDialog && state.selectedFiles.size == 1) {
        val selectedPath = state.selectedFiles.first()
        val currentName = storagePathName(selectedPath)
        RenameDialog(
            currentName = currentName,
            isDirectory = state.files.firstOrNull { it.reference == selectedPath }?.isDirectory == true,
            onDismiss = {
                dialogVisibility.showRenameDialog = false
            },
            onConfirm = { newName ->
                mutationIntents.onRenameFile(selectedPath, newName)
                dialogVisibility.showRenameDialog = false
            },
            existingNames = state.displayState.existingNames
        )
    }

    if (dialogVisibility.showRenameDialog && state.selectedFiles.size > 1) {
        val selectedModels = state.files
            .filter { file -> state.selectedFiles.contains(file.reference) }
        BatchRenameDialog(
            files = selectedModels,
            onDismiss = {
                dialogVisibility.showRenameDialog = false
            },
            onConfirm = { renames ->
                mutationIntents.onBatchRenameFiles(renames)
                dialogVisibility.showRenameDialog = false
            },
            existingFolderNames = state.displayState.existingNames,
            searchHistory = batchRenameHistory,
            onSaveFindQuery = mutationIntents.onSaveBatchRenameFindQuery,
            onRemoveHistoryItem = mutationIntents.onRemoveBatchRenameHistoryItem
        )
    }

    if (dialogVisibility.showSortDialog) {
        FileViewOptionsSheet(
            title = stringResource(R.string.sort_folder_title),
            selectedPreferences = currentPresentation,
            showApplyToSubfolders = !state.isCategoryScreen,
            showFoldersFirst = true,
            initialApplyToSubfolders = state.browserPresentationAppliesToSubfolders,
            gridContentWidth = gridContentWidth,
            gridHorizontalPadding = 32.dp,
            gridItemSpacing = 16.dp,
            onDismiss = { dialogVisibility.showSortDialog = false },
            onApply = { presentation, applyToSubfolders ->
                searchIntents.onPresentationChange(presentation, applyToSubfolders)
                dialogVisibility.showSortDialog = false
            }
        )
    }

    if (state.showConflictDialog && state.pasteConflicts.isNotEmpty()) {
        PasteConflictDialog(
            conflicts = state.pasteConflicts,
            onResolve = clipboardIntents.onResolvingConflicts,
            onDismiss = clipboardIntents.onDismissConflictDialog,
            cancelLabel = if (state.pendingArchiveExtraction != null) R.string.action_cancel_extraction else R.string.action_cancel_paste
        )
    }

    if (state.isPropertiesVisible) {
        PropertiesDialog(
            properties = state.properties,
            isLoading = state.isPropertiesLoading,
            onDismiss = {
                selectionIntents.onDismissProperties()
            }
        )
    }

    if (dialogVisibility.showClipboardContents && state.clipboardState != null) {
        ClipboardContentsDialog(
            state = state.clipboardState,
            onRemoveItem = clipboardIntents.onRemoveFromClipboard,
            onDismiss = { dialogVisibility.showClipboardContents = false }
        )
    }
}
