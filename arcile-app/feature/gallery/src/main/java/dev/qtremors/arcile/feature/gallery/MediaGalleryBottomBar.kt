package dev.qtremors.arcile.feature.gallery

import dev.qtremors.arcile.core.ui.withTapHaptic
import dev.qtremors.arcile.core.storage.domain.CategoryLibraryPage
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.ArcileDropdownMenuItem
import dev.qtremors.arcile.core.ui.SplitButtonGroup
import dev.qtremors.arcile.core.ui.ToolbarAction
import dev.qtremors.arcile.core.ui.CategorySelectionBar
import dev.qtremors.arcile.core.ui.FileSelectionMenuActions
import dev.qtremors.arcile.core.ui.SelectionMenuItem
import dev.qtremors.arcile.core.ui.fileSelectionToolbarActions
import dev.qtremors.arcile.core.ui.category.CategoryNavigationBar
import dev.qtremors.arcile.core.ui.category.CategoryBottomChrome
import dev.qtremors.arcile.core.ui.category.CategoryTabSpec

@Composable
internal fun BoxScope.MediaGalleryBottomBar(
    state: MediaGalleryState,
    currentTab: CategoryLibraryPage,
    isTopBarVisible: Boolean,
    isBackPredicting: Boolean,
    backProgress: Float,
    selectionActions: GallerySelectionActions,
    deleteActions: GalleryDeleteActions,
    clipboardActions: GalleryClipboardActions,
    fileActions: GalleryFileActions,
    onSelectItems: () -> Unit,
    onSelectFolders: () -> Unit,
    onShowRenameDialog: () -> Unit,
    onShowClipboardContents: () -> Unit
) {
    val isSelectionMode = state.selectedFiles.isNotEmpty()
    CategoryBottomChrome(
        visible = isTopBarVisible,
        selectionMode = isSelectionMode,
        selectionBackProgress = if (isBackPredicting) backProgress else 0f,
        normalContent = {
                GalleryNavigationOrClipboardBar(
                    state = state,
                    currentTab = currentTab,
                    clipboardActions = clipboardActions,
                    onSelectItems = onSelectItems,
                    onSelectFolders = onSelectFolders,
                    onShowClipboardContents = onShowClipboardContents
                )
        },
        selectionContent = {
                GallerySelectionActionsBar(
                    state = state,
                    selectionActions = selectionActions,
                    deleteActions = deleteActions,
                    clipboardActions = clipboardActions,
                    fileActions = fileActions,
                    onShowRenameDialog = onShowRenameDialog
                )
        },
        modifier = Modifier.align(Alignment.BottomCenter)
    )
}
@Composable
private fun GalleryNavigationOrClipboardBar(
    state: MediaGalleryState,
    currentTab: CategoryLibraryPage,
    clipboardActions: GalleryClipboardActions,
    onSelectItems: () -> Unit,
    onSelectFolders: () -> Unit,
    onShowClipboardContents: () -> Unit
) {
    val folderPastePath = state.selectedFolderPath?.takeIf(::isPasteDestinationFolderPath)
    if (state.clipboardState != null || state.activeFileOperation != null) {
        GalleryClipboardOperationToolbar(
            state = state,
            pasteDestinationPath = folderPastePath.takeIf { currentTab == CategoryLibraryPage.FOLDERS },
            onPasteToFolder = clipboardActions.pasteToFolder,
            onCancelClipboard = clipboardActions.cancel,
            onShowClipboardContents = onShowClipboardContents
        )
        return
    }

    CategoryNavigationBar(
        tabs = listOf(
            CategoryTabSpec(
                selected = currentTab == CategoryLibraryPage.ITEMS,
                label = stringResource(
                    if (state.isVideoGallery) {
                        R.string.video_gallery_tab_videos
                    } else {
                        R.string.image_gallery_tab_photos
                    }
                ),
                icon = if (state.isVideoGallery) {
                    Icons.Default.VideoLibrary
                } else {
                    Icons.Default.Image
                },
                onClick = onSelectItems
            ),
            CategoryTabSpec(
                selected = currentTab == CategoryLibraryPage.FOLDERS,
                // Inside a folder the tab names it; the top bar has no title.
                label = state.selectedFolderPath?.takeIf { currentTab == CategoryLibraryPage.FOLDERS }?.let { path ->
                    galleryFolderTitle(path, state.folders.firstOrNull { it.path == path }?.label)
                } ?: stringResource(R.string.image_gallery_tab_folders),
                icon = Icons.Default.Folder,
                onClick = onSelectFolders
            )
        )
    )
}

@Composable
private fun GallerySelectionActionsBar(
    state: MediaGalleryState,
    selectionActions: GallerySelectionActions,
    deleteActions: GalleryDeleteActions,
    clipboardActions: GalleryClipboardActions,
    fileActions: GalleryFileActions,
    onShowRenameDialog: () -> Unit
) {
    val single = state.selectedFiles.size == 1
    val coverFolder = state.selectedFolderPath?.takeIf { single && it != "__favorites__" }
    CategorySelectionBar(
        actions = fileSelectionToolbarActions(
            onCopy = clipboardActions.copySelected,
            onCut = clipboardActions.cutSelected,
            onDelete = deleteActions.request,
            onRename = onShowRenameDialog
        ),
        menu = FileSelectionMenuActions(
            openWith = selectionActions.openWith.takeIf { single },
            openAs = selectionActions.openAs.takeIf { single },
            screenItems = listOfNotNull(
                coverFolder?.let { folder ->
                    SelectionMenuItem(Icons.Default.Image, stringResource(R.string.image_gallery_set_as_cover)) {
                        fileActions.setFolderCover(folder, state.selectedFiles.first())
                        selectionActions.clear()
                    }
                }
            ),
            createArchive = fileActions.createZipFromSelection,
            sendToOnlyFiles = selectionActions.sendToOnlyFiles,
            share = selectionActions.share,
            properties = selectionActions.openProperties
        )
    )
}
