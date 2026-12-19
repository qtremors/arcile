package dev.qtremors.arcile.feature.gallery

import dev.qtremors.arcile.core.storage.domain.FileModel
import dev.qtremors.arcile.core.storage.domain.ConflictResolution
import dev.qtremors.arcile.core.storage.domain.FileListingPreferences
import dev.qtremors.arcile.core.storage.domain.CategoryLibraryPage
import dev.qtremors.arcile.core.storage.domain.CategoryGrouping
import dev.qtremors.arcile.core.storage.domain.SearchFilters
import dev.qtremors.arcile.core.ui.ArcileFeedbackEvent

internal data class GalleryNavigationActions(
    val navigateBack: () -> Unit,
    val openFile: (String, List<FileModel>, Set<String>) -> Unit
)

internal data class GallerySelectionActions(
    val toggle: (String) -> Unit,
    val clear: () -> Unit,
    val selectAll: () -> Unit,
    val invert: () -> Unit,
    val selectMultiple: (List<String>) -> Unit,
    val share: () -> Unit,
    val openWith: () -> Unit,
    val openProperties: () -> Unit,
    val openAs: (dev.qtremors.arcile.core.storage.domain.FileOpenAsType) -> Unit = {},
    val sendToOnlyFiles: () -> Unit = {},
    val dismissProperties: () -> Unit
)

internal data class GalleryDeleteActions(
    val request: () -> Unit,
    val confirm: () -> Unit,
    val togglePermanent: () -> Unit,
    val toggleShred: () -> Unit,
    val dismiss: () -> Unit
)

internal data class GalleryContentActions(
    val refresh: () -> Unit,
    val searchQueryChange: (String) -> Unit,
    val searchFiltersChange: (SearchFilters) -> Unit,
    val clearSearch: () -> Unit,
    val selectFolder: (String?) -> Unit,
    val clearError: () -> Unit,
    val feedback: (ArcileFeedbackEvent) -> Unit
)

internal data class GalleryPresentationActions(
    val itemsChange: (FileListingPreferences) -> Unit,
    val foldersChange: (FileListingPreferences) -> Unit,
    val showFileDetailsChange: (Boolean) -> Unit,
    val aspectRatioChange: (Boolean) -> Unit,
    val sectionedChange: (Boolean) -> Unit,
    val groupingChange: (CategoryGrouping) -> Unit,
    val defaultPageChange: (CategoryLibraryPage) -> Unit,
    val togglePinnedFolder: (String) -> Unit
)

internal data class GalleryClipboardActions(
    val copySelected: () -> Unit,
    val cutSelected: () -> Unit,
    val pasteToFolder: (String) -> Unit,
    val cancel: () -> Unit,
    val remove: (String) -> Unit,
    val clearActiveOperation: () -> Unit,
    val resolveConflicts: (Map<String, ConflictResolution>) -> Unit,
    val dismissConflictDialog: () -> Unit
)

internal data class GalleryFileActions(
    val rename: (String, String) -> Unit,
    val batchRename: (List<Pair<FileModel, String>>) -> Unit,
    val createZipFromSelection: () -> Unit,
    val setFolderCover: (String, String) -> Unit
)
