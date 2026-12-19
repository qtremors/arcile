package dev.qtremors.arcile.feature.gallery

import dev.qtremors.arcile.core.runtime.runCatchingCancellable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.qtremors.arcile.core.operation.BulkFileOperationCoordinator
import dev.qtremors.arcile.core.operation.BulkFileOperationEvent
import dev.qtremors.arcile.core.operation.BulkFileOperationType
import dev.qtremors.arcile.core.presentation.UiText
import dev.qtremors.arcile.core.storage.domain.ArchivePathResolver
import dev.qtremors.arcile.core.storage.domain.GalleryPreferences
import dev.qtremors.arcile.core.storage.domain.GalleryPreferencesStore
import dev.qtremors.arcile.core.storage.domain.ClipboardRepository
import dev.qtremors.arcile.core.storage.domain.ConflictResolution
import dev.qtremors.arcile.core.storage.domain.FileBrowserRepository
import dev.qtremors.arcile.core.storage.domain.FileCategories
import dev.qtremors.arcile.core.storage.domain.FileListingPreferences
import dev.qtremors.arcile.core.storage.domain.FileModel
import dev.qtremors.arcile.core.storage.domain.FileMutationRepository
import dev.qtremors.arcile.core.storage.domain.CategoryLibraryPage
import dev.qtremors.arcile.core.storage.domain.CategoryGrouping
import dev.qtremors.arcile.core.storage.domain.VolumeRepository
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.ArcileFeedbackEvent
import kotlinx.collections.immutable.toPersistentList
import kotlinx.collections.immutable.toPersistentMap
import kotlinx.collections.immutable.toPersistentSet
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import java.util.UUID

@HiltViewModel
internal class MediaGalleryViewModel @Inject constructor(
    private val repository: MediaGalleryRepository,
    fileBrowserRepository: FileBrowserRepository,
    fileMutationRepository: FileMutationRepository,
    clipboardRepository: ClipboardRepository,
    volumeRepository: VolumeRepository,
    private val browserPreferencesStore: GalleryPreferencesStore,
    bulkFileOperationCoordinator: BulkFileOperationCoordinator,
    archivePathResolver: ArchivePathResolver,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val _state = MutableStateFlow(
        MediaGalleryState(
            volumeId = savedStateHandle.get<String>("volumeId")?.takeIf(String::isNotBlank),
            categoryId = savedStateHandle.get<String>("categoryId")
                ?.let(FileCategories::find)
                ?.takeIf { it == FileCategories.Images || it == FileCategories.Videos }
                ?.id
                ?.value
                ?: FileCategories.Images.id.value
        )
    )
    val state: StateFlow<MediaGalleryState> = _state.asStateFlow()
    private val _feedbackEvents = MutableSharedFlow<ArcileFeedbackEvent>(extraBufferCapacity = 8)
    val feedbackEvents = _feedbackEvents.asSharedFlow()
    private val operationOwnerId = savedStateHandle.get<String>(OPERATION_OWNER_ID_KEY)
        ?: "gallery:${UUID.randomUUID()}".also { savedStateHandle[OPERATION_OWNER_ID_KEY] = it }

    private val fileActions = MediaGalleryFileActionController(
        initialState = _state.value.fileActions,
        scope = viewModelScope,
        fileBrowserRepository = fileBrowserRepository,
        fileMutationRepository = fileMutationRepository,
        clipboardRepository = clipboardRepository,
        volumeRepository = volumeRepository,
        operationCoordinator = bulkFileOperationCoordinator,
        operationOwnerId = operationOwnerId,
        archivePathResolver = archivePathResolver,
        files = { _state.value.files },
        displayedPaths = { _state.value.displayedFiles.map(FileModel::reference) },
        onStateChange = { actions -> _state.update { it.copy(fileActions = actions) } },
        onBusyChange = { busy -> _state.update { it.copy(isRefreshing = busy) } },
        onError = { error -> _state.update { it.copy(error = error) } },
        onOperationFeedback = _feedbackEvents::tryEmit,
        onPathsRemoved = { paths -> _state.update { it.withoutGalleryPaths(paths) } },
        onRefreshRequested = { loadMedia(forceRefresh = true, silent = true) }
    )
    init {
        fileActions.startObserving()
        viewModelScope.launch {
            val categoryId = state.value.categoryId
            val preferencesFlow = browserPreferencesStore.galleryPreferencesFlow(categoryId)
            applyPreferences(preferencesFlow.first())
            loadMedia(forceRefresh = false)
            preferencesFlow.drop(1).collectLatest(::applyPreferences)
        }
        viewModelScope.launch {
            repository.mutationEvents.collect { event ->
                repository.invalidate(event.paths)
                fileActions.removePaths(event.paths)
                _state.update { it.withoutGalleryPaths(event.paths) }
                loadMedia(forceRefresh = true, silent = true)
            }
        }
        viewModelScope.launch {
            bulkFileOperationCoordinator.events.collect { event ->
                if (event is BulkFileOperationEvent.Completed && event.request.type in refreshTypes) {
                    val paths = (event.request.sourcePaths + listOfNotNull(event.request.destinationPath)).distinct()
                    repository.invalidate(paths)
                    if (event.request.type != BulkFileOperationType.COPY) {
                        fileActions.removePaths(event.request.sourcePaths)
                        _state.update { it.withoutGalleryPaths(event.request.sourcePaths) }
                    }
                    loadMedia(forceRefresh = true, silent = true)
                }
            }
        }
    }

    private fun applyPreferences(preferences: GalleryPreferences) {
        _state.update { state ->
            val persistedPresentation = preferences.itemPresentation
                ?: state.presentation.copy(showThumbnails = preferences.globalShowThumbnails)
            state.copy(
                presentation = persistedPresentation.normalized(),
                showFileDetails = preferences.showFileDetails,
                isAspectRatio = preferences.aspectRatio,
                isSectioned = preferences.sectioned,
                grouping = preferences.grouping,
                defaultPage = preferences.defaultPage,
                galleryScrollbarEnabled = preferences.scrollbarEnabled,
                preferencesLoaded = true,
                folderPresentation = preferences.folderPresentation,
                favoriteFiles = preferences.favoriteFiles.toPersistentSet(),
                pinnedFolders = preferences.pinnedFolders.toPersistentSet(),
                folderCovers = preferences.folderCovers.toPersistentMap()
            ).withResolvedDisplayedFiles()
        }
    }

    fun loadMedia(forceRefresh: Boolean = true, silent: Boolean = false) {
        val volumeId = state.value.volumeId
        val categoryId = state.value.categoryId
        _state.update {
            it.copy(
                isLoading = !silent && it.files.isEmpty(),
                isRefreshing = !silent && it.files.isNotEmpty(),
                error = null
            )
        }
        viewModelScope.launch {
            runCatchingCancellable {
                repository.loadMedia(
                    volumeId = volumeId,
                    forceRefresh = forceRefresh,
                    categoryId = categoryId
                )
            }
                .onSuccess { snapshot ->
                    _state.update {
                        it.copy(
                            files = snapshot.files.toPersistentList(),
                            folders = snapshot.folders.toPersistentList(),
                            isLoading = false,
                            isRefreshing = false,
                            isSnapshotStale = snapshot.isStale,
                            aspectRatios = snapshot.aspectRatios.toPersistentMap()
                        ).withResolvedDisplayedFiles()
                    }
                    if (snapshot.isStale) loadMedia(forceRefresh = true, silent = true)
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            error = error.message?.let(UiText::Dynamic)
                                ?: UiText.StringResource(R.string.error_load_category_failed)
                        )
                    }
                }
        }
    }

    fun updateSearchQuery(query: String) =
        _state.update { it.copy(searchQuery = query).withResolvedDisplayedFiles() }

    fun updateSearchFilters(filters: dev.qtremors.arcile.core.storage.domain.SearchFilters) =
        _state.update { it.copy(searchFilters = filters).withResolvedDisplayedFiles() }

    fun selectFolder(path: String?) =
        _state.update { it.copy(selectedFolderPath = path).withResolvedDisplayedFiles() }

    fun updatePresentation(preferences: FileListingPreferences) {
        val normalized = preferences.normalized()
        _state.update { it.copy(presentation = normalized).withResolvedDisplayedFiles() }
        viewModelScope.launch {
            browserPreferencesStore.updateItemPresentation(state.value.categoryId, normalized)
        }
    }

    fun setShowFileDetails(show: Boolean) {
        _state.update { it.copy(showFileDetails = show) }
        viewModelScope.launch {
            browserPreferencesStore.updateShowFileDetails(state.value.categoryId, show)
        }
    }

    fun updateAspectRatio(enabled: Boolean) {
        viewModelScope.launch {
            browserPreferencesStore.updateAspectRatio(state.value.categoryId, enabled)
        }
    }

    fun updateSectioned(enabled: Boolean) {
        viewModelScope.launch {
            browserPreferencesStore.updateSectioned(state.value.categoryId, enabled)
        }
    }

    fun updateGrouping(grouping: CategoryGrouping) {
        viewModelScope.launch {
            browserPreferencesStore.updateGrouping(state.value.categoryId, grouping)
        }
    }

    fun updateDefaultPage(tab: CategoryLibraryPage) {
        viewModelScope.launch {
            browserPreferencesStore.updateDefaultPage(state.value.categoryId, tab)
        }
    }

    fun updateFolderPresentation(presentation: FileListingPreferences) {
        viewModelScope.launch {
            browserPreferencesStore.updateFolderPresentation(
                state.value.categoryId,
                presentation
            )
        }
    }

    fun toggleFavorite(path: String) {
        viewModelScope.launch {
            browserPreferencesStore.updateFavorite(path, path !in state.value.favoriteFiles)
        }
    }

    fun togglePinnedFolder(path: String) {
        viewModelScope.launch {
            browserPreferencesStore.updatePinnedFolder(path, path !in state.value.pinnedFolders)
        }
    }

    fun setFolderCover(folderPath: String, coverPath: String) {
        viewModelScope.launch { browserPreferencesStore.updateFolderCover(folderPath, coverPath) }
    }

    fun setViewerReturnPath(path: String) = _state.update { it.copy(viewerReturnPath = path) }
    fun clearError() = _state.update { it.copy(error = null) }

    fun toggleSelection(path: String) = fileActions.toggleSelection(path)
    fun selectMultiple(paths: List<String>) = fileActions.selectMultiple(paths)
    fun replaceSelection(paths: Collection<String>) = fileActions.replaceSelection(paths)
    fun clearSelection() = fileActions.clearSelection()
    fun selectAll() = fileActions.selectAll()
    fun invertSelection() = fileActions.invertSelection()
    fun requestDeleteSelected() = fileActions.requestDeleteSelected()
    fun confirmDeleteSelected() = fileActions.confirmDeleteSelected()
    fun dismissDeleteConfirmation() = fileActions.dismissDeleteConfirmation()
    fun togglePermanentDelete() = fileActions.togglePermanentDelete()
    fun toggleShred() = fileActions.toggleShred()
    fun openPropertiesForSelection() = fileActions.openProperties()
    fun dismissProperties() = fileActions.dismissProperties()
    fun copySelectedToClipboard(): Int = fileActions.copySelected()
    fun cutSelectedToClipboard(): Int = fileActions.cutSelected()
    fun pasteFromClipboard(path: String?) = fileActions.paste(path)
    fun resolvePasteConflicts(resolutions: Map<String, ConflictResolution>) =
        fileActions.resolveConflicts(resolutions)
    fun dismissPasteConflictDialog() = fileActions.dismissConflictDialog()
    fun cancelClipboard() = fileActions.cancelClipboard()
    fun removeFromClipboard(path: String) = fileActions.removeFromClipboard(path)
    fun clearActiveFileOperation() = fileActions.clearActiveOperation()
    fun createZipFromSelection() = fileActions.createZip()
    fun renameFile(path: String, newName: String) = fileActions.rename(path, newName)
    fun batchRenameFiles(renames: List<Pair<FileModel, String>>) = fileActions.batchRename(renames)

    override fun onCleared() {
        fileActions.stopObserving()
    }

    private companion object {
        const val OPERATION_OWNER_ID_KEY = "galleryOperationOwnerId"
        val refreshTypes = setOf(
            BulkFileOperationType.MOVE,
            BulkFileOperationType.COPY,
            BulkFileOperationType.TRASH,
            BulkFileOperationType.DELETE,
            BulkFileOperationType.SHRED,
            BulkFileOperationType.BATCH_RENAME
        )
    }
}
