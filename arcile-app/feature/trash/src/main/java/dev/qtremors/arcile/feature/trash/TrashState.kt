package dev.qtremors.arcile.feature.trash

import dev.qtremors.arcile.core.storage.domain.storagePathWithinVolume
import dev.qtremors.arcile.core.presentation.UiText
import dev.qtremors.arcile.core.storage.domain.StorageAuthorizationRequirement
import dev.qtremors.arcile.core.storage.domain.StorageVolume
import dev.qtremors.arcile.core.storage.domain.TrashMetadata
import dev.qtremors.arcile.core.storage.domain.TrashRestoreStatus
import dev.qtremors.arcile.core.storage.domain.storageParentPath
import dev.qtremors.arcile.core.storage.domain.RestoredTrashItem

internal enum class TrashAuthorizationAction { RESTORE, RESTORE_TO_DESTINATION, EMPTY, DELETE }

internal enum class TrashSortOption {
    DELETED_NEWEST,
    DELETED_OLDEST,
    NAME_ASC,
    NAME_DESC,
    SIZE_LARGEST,
    SIZE_SMALLEST,
    TYPE,
    ORIGINAL_FOLDER
}

internal enum class TrashFilter { ALL, CAN_RESTORE, NEEDS_DESTINATION, RECOVERED }

/** What Properties shows for the selected trash items; the dialog words it. */
internal data class TrashPropertiesUiModel(
    val items: List<TrashMetadata>
) {
    val single: TrashMetadata? get() = items.singleOrNull()
    val totalSizeBytes: Long get() = items.sumOf { it.fileModel.size }
    val fileCount: Int get() = items.count { !it.fileModel.isDirectory }
    val folderCount: Int get() = items.count { it.fileModel.isDirectory }
    val needFolderCount: Int get() = items.count {
        it.restoreStatus == TrashRestoreStatus.DESTINATION_REQUIRED || it.restoreStatus == TrashRestoreStatus.RECOVERED_ITEM
    }
}

internal data class TrashState(
    val trashFiles: List<TrashMetadata> = emptyList(),
    val visibleTrashFiles: List<TrashMetadata> = emptyList(),
    val selectedFiles: Set<String> = emptySet(),
    val isLoading: Boolean = true,
    val error: UiText? = null,
    val searchError: UiText? = null,
    val snackbarMessage: UiText? = null,
    val showDestinationPicker: Boolean = false,
    val selectedTrashIdsForDestination: List<String> = emptyList(),
    val pendingAuthorizationAction: TrashAuthorizationAction? = null,
    val pendingAuthorization: StorageAuthorizationRequirement? = null,
    val pendingDestinationPath: String? = null,
    val pendingRestoreIds: List<String> = emptyList(),
    val pendingRestoreUndoItems: List<RestoredTrashItem> = emptyList(),
    val availableVolumes: List<StorageVolume> = emptyList(),
    val searchQuery: String = "",
    val searchResults: List<TrashMetadata> = emptyList(),
    val isSearching: Boolean = false,
    val showPermanentDeleteConfirmation: Boolean = false,
    val sortOption: TrashSortOption = TrashSortOption.DELETED_NEWEST,
    val filter: TrashFilter = TrashFilter.ALL,
    val isPropertiesVisible: Boolean = false,
    val properties: TrashPropertiesUiModel? = null
) {
    val feedbackError: UiText? get() = searchError ?: error
}

internal fun searchMatches(
    items: List<TrashMetadata>,
    query: String
): List<TrashMetadata> {
    val normalizedQuery = query.trim()
    return if (normalizedQuery.isBlank()) {
        emptyList()
    } else {
        // The row shows where each item came from, so that folder is searchable too.
        items.filter {
            it.fileModel.name.contains(normalizedQuery, ignoreCase = true) ||
                // Within the volume, as the row shows it, so "0" or "storage" doesn't match everything.
                storageParentPath(it.originalPath)?.let(::storagePathWithinVolume)
                    ?.contains(normalizedQuery, ignoreCase = true) == true
        }
    }
}

internal fun applyTrashPresentation(
    items: List<TrashMetadata>,
    filter: TrashFilter,
    sortOption: TrashSortOption
): List<TrashMetadata> {
    val filtered = when (filter) {
        TrashFilter.ALL -> items
        TrashFilter.CAN_RESTORE -> items.filter {
            it.restoreStatus == TrashRestoreStatus.ORIGINAL_AVAILABLE ||
                it.restoreStatus == TrashRestoreStatus.ORIGINAL_CONFLICT_RENAME
        }
        TrashFilter.NEEDS_DESTINATION ->
            items.filter { it.restoreStatus == TrashRestoreStatus.DESTINATION_REQUIRED }
        TrashFilter.RECOVERED ->
            items.filter { it.restoreStatus == TrashRestoreStatus.RECOVERED_ITEM }
    }
    val comparator = when (sortOption) {
        TrashSortOption.DELETED_NEWEST -> compareByDescending<TrashMetadata> { it.deletionTime }
        TrashSortOption.DELETED_OLDEST -> compareBy<TrashMetadata> { it.deletionTime }
        TrashSortOption.NAME_ASC -> compareBy { it.fileModel.name.lowercase() }
        TrashSortOption.NAME_DESC -> compareByDescending { it.fileModel.name.lowercase() }
        TrashSortOption.SIZE_LARGEST -> compareByDescending { it.fileModel.size }
        TrashSortOption.SIZE_SMALLEST -> compareBy { it.fileModel.size }
        TrashSortOption.TYPE -> compareBy<TrashMetadata> { !it.fileModel.isDirectory }
            .thenBy { it.fileModel.extension.lowercase() }
            .thenBy { it.fileModel.name.lowercase() }
        TrashSortOption.ORIGINAL_FOLDER ->
            compareBy<TrashMetadata> { storageParentPath(it.originalPath).orEmpty() }
                .thenBy { it.fileModel.name.lowercase() }
    }
    return filtered.sortedWith(comparator)
}

internal fun List<TrashMetadata>.toPropertiesModel(): TrashPropertiesUiModel = TrashPropertiesUiModel(this)
