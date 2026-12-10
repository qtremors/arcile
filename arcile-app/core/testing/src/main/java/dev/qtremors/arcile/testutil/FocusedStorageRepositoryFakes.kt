package dev.qtremors.arcile.testutil

import dev.qtremors.arcile.core.operation.BulkFileOperationProgress
import dev.qtremors.arcile.core.storage.domain.ArchiveCompressionLevel
import dev.qtremors.arcile.core.storage.domain.ArchiveEntryModel
import dev.qtremors.arcile.core.storage.domain.ArchiveFormat
import dev.qtremors.arcile.core.storage.domain.ArchiveNameEncoding
import dev.qtremors.arcile.core.storage.domain.ArchiveRepository
import dev.qtremors.arcile.core.storage.domain.ArchiveSummary
import dev.qtremors.arcile.core.storage.domain.BatchMutationResult
import dev.qtremors.arcile.core.storage.domain.CategoryStorage
import dev.qtremors.arcile.core.storage.domain.ClipboardRepository
import dev.qtremors.arcile.core.storage.domain.ClipboardState
import dev.qtremors.arcile.core.storage.domain.ConflictResolution
import dev.qtremors.arcile.core.storage.domain.FileBrowserRepository
import dev.qtremors.arcile.core.storage.domain.FileConflict
import dev.qtremors.arcile.core.storage.domain.FileModel
import dev.qtremors.arcile.core.storage.domain.FileMutationRepository
import dev.qtremors.arcile.core.storage.domain.FolderStatUpdate
import dev.qtremors.arcile.core.storage.domain.FolderStats
import dev.qtremors.arcile.core.storage.domain.ListingPage
import dev.qtremors.arcile.core.storage.domain.PropertiesAccessStatus
import dev.qtremors.arcile.core.storage.domain.SearchFilters
import dev.qtremors.arcile.core.storage.domain.SearchRepository
import dev.qtremors.arcile.core.storage.domain.SelectionProperties
import dev.qtremors.arcile.core.storage.domain.StorageAnalyticsRepository
import dev.qtremors.arcile.core.storage.domain.StorageInfo
import dev.qtremors.arcile.core.storage.domain.StorageMutationResult
import dev.qtremors.arcile.core.storage.domain.StorageNodePath
import dev.qtremors.arcile.core.storage.domain.StorageScope
import dev.qtremors.arcile.core.storage.domain.StorageVolume
import dev.qtremors.arcile.core.storage.domain.TrashMetadata
import dev.qtremors.arcile.core.storage.domain.TrashStorageUsage
import dev.qtremors.arcile.core.storage.domain.VolumeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import java.io.File

class FakeFileBrowserRepository(
    initialFilesByPath: Map<String, List<FileModel>> = emptyMap()
) : FileBrowserRepository {
    private val folderStatUpdates = MutableSharedFlow<FolderStatUpdate>(replay = 1, extraBufferCapacity = 16)

    var filesByPath: Map<String, List<FileModel>> = initialFilesByPath
    var cachedFolderStats: Map<String, FolderStats> = emptyMap()
    var listFilesResultProvider: (suspend (String) -> Result<List<FileModel>>)? = null
    var listFilePagesProvider: ((String, Int) -> Flow<ListingPage>)? = null
    var selectionPropertiesResultProvider: (suspend (List<String>) -> Result<SelectionProperties>)? = null

    val queuedFolderStatsRequests = mutableListOf<List<String>>()

    fun emitFolderStatUpdate(update: FolderStatUpdate) {
        folderStatUpdates.tryEmit(update)
    }

    override suspend fun listFiles(path: String): Result<List<FileModel>> =
        listFilesResultProvider?.invoke(path) ?: Result.success(filesByPath[path].orEmpty())

    override fun listFilePages(path: String, pageSize: Int): Flow<ListingPage> =
        listFilePagesProvider?.invoke(path, pageSize) ?: flow {
            val nodePath = StorageNodePath.of(path)
            listFiles(path).fold(
                onSuccess = { files -> emit(ListingPage(nodePath, files, pageIndex = 0, isComplete = true)) },
                onFailure = { error -> emit(ListingPage.failed(nodePath, error)) }
            )
        }

    override suspend fun getCachedFolderStats(paths: Collection<String>): Map<String, FolderStats> =
        paths.mapNotNull { path -> cachedFolderStats[path]?.let { path to it } }.toMap()

    override fun queueFolderStats(paths: List<String>) {
        queuedFolderStatsRequests += paths
    }

    override fun observeFolderStatUpdates(): Flow<FolderStatUpdate> = folderStatUpdates

    override suspend fun getSelectionProperties(paths: List<String>): Result<SelectionProperties> =
        selectionPropertiesResultProvider?.invoke(paths) ?: Result.success(defaultSelectionProperties(paths))
}

class FakeFileMutationRepository : FileMutationRepository {
    var createDirectoryResultProvider: (suspend (String, String) -> Result<FileModel>)? = null
    var createFileResultProvider: (suspend (String, String) -> Result<FileModel>)? = null
    var createSyntheticFileResultProvider: (suspend (String, String, Long, ((BulkFileOperationProgress) -> Unit)?) -> Result<FileModel>)? = null
    var deleteFileResultProvider: (suspend (String) -> Result<Unit>)? = null
    var deletePermanentlyResult: Result<Unit> = Result.failure(NotImplementedError())
    var deletePermanentlyDetailedResultProvider: (suspend (List<String>) -> Result<BatchMutationResult>)? = null
    var shredResult: Result<Unit> = Result.success(Unit)
    var shredDetailedResultProvider: (suspend (List<String>) -> Result<BatchMutationResult>)? = null
    var renameFileResultProvider: (suspend (String, String) -> Result<FileModel>)? = null
    var batchRenameFilesResultProvider: (suspend (List<Pair<String, String>>) -> Result<List<Pair<String, String>>>)? = null

    val createDirectoryRequests = mutableListOf<Pair<String, String>>()
    val createFileRequests = mutableListOf<Pair<String, String>>()
    val createSyntheticFileRequests = mutableListOf<CreateSyntheticFileRequest>()
    val deleteFileRequests = mutableListOf<String>()
    val deletePermanentlyRequests = mutableListOf<List<String>>()
    val shredRequests = mutableListOf<List<String>>()
    val renameRequests = mutableListOf<Pair<String, String>>()
    val batchRenameRequests = mutableListOf<List<Pair<String, String>>>()

    data class CreateSyntheticFileRequest(val parentPath: String, val name: String, val size: Long)

    override suspend fun createDirectory(parentPath: String, name: String): Result<FileModel> {
        createDirectoryRequests += parentPath to name
        return createDirectoryResultProvider?.invoke(parentPath, name)
            ?: Result.success(testFile(name, "$parentPath/$name", isDirectory = true))
    }

    override suspend fun createFile(parentPath: String, name: String): Result<FileModel> {
        createFileRequests += parentPath to name
        return createFileResultProvider?.invoke(parentPath, name)
            ?: Result.success(testFile(name, "$parentPath/$name"))
    }

    override suspend fun createSyntheticFile(
        parentPath: String,
        name: String,
        size: Long,
        onProgress: ((BulkFileOperationProgress) -> Unit)?
    ): Result<FileModel> {
        createSyntheticFileRequests += CreateSyntheticFileRequest(parentPath, name, size)
        return createSyntheticFileResultProvider?.invoke(parentPath, name, size, onProgress)
            ?: Result.success(testFile(name, "$parentPath/$name", size = size))
    }

    override suspend fun deleteFile(path: String): Result<Unit> {
        deleteFileRequests += path
        return deleteFileResultProvider?.invoke(path) ?: Result.failure(NotImplementedError())
    }

    override suspend fun deletePermanently(paths: List<String>): Result<Unit> {
        deletePermanentlyRequests += paths
        return deletePermanentlyDetailedResultProvider?.invoke(paths)
            ?.fold(
                onSuccess = { it.requireCompleteSuccess("Permanent delete") },
                onFailure = { Result.failure(it) }
            )
            ?: deletePermanentlyResult
    }

    override suspend fun deletePermanentlyDetailed(paths: List<String>): Result<BatchMutationResult> {
        deletePermanentlyRequests += paths
        return deletePermanentlyDetailedResultProvider?.invoke(paths)
            ?: deletePermanentlyResult.map { BatchMutationResult(succeededPaths = paths) }
    }

    override suspend fun shred(paths: List<String>): Result<Unit> {
        shredRequests += paths
        return shredDetailedResultProvider?.invoke(paths)
            ?.fold(
                onSuccess = { it.requireCompleteSuccess("Secure shred") },
                onFailure = { Result.failure(it) }
            )
            ?: shredResult
    }

    override suspend fun shredDetailed(paths: List<String>): Result<BatchMutationResult> {
        shredRequests += paths
        return shredDetailedResultProvider?.invoke(paths)
            ?: shredResult.map { BatchMutationResult(succeededPaths = paths) }
    }

    override suspend fun renameFile(path: String, newName: String): Result<FileModel> {
        renameRequests += path to newName
        return renameFileResultProvider?.invoke(path, newName) ?: Result.failure(NotImplementedError())
    }

    override suspend fun batchRenameFiles(
        renames: List<Pair<String, String>>,
        onProgress: (dev.qtremors.arcile.core.storage.domain.FileOperationProgress) -> Unit
    ): Result<List<Pair<String, String>>> {
        batchRenameRequests += renames
        return batchRenameFilesResultProvider?.invoke(renames)
            ?: Result.success(
                renames.map { (path, name) ->
                    path to siblingPath(path, name)
                }
            )
    }

    private fun siblingPath(path: String, name: String): String {
        val separator = maxOf(path.lastIndexOf('/'), path.lastIndexOf('\\'))
        return if (separator < 0) name else path.substring(0, separator + 1) + name
    }
}

class FakeClipboardRepository : ClipboardRepository {
    private val _clipboardState = MutableStateFlow<ClipboardState?>(null)
    override val clipboardState: StateFlow<ClipboardState?> = _clipboardState.asStateFlow()

    override fun setClipboardState(state: ClipboardState?) {
        _clipboardState.value = state
    }

    override fun clearClipboardState(sessionId: String): Boolean {
        if (_clipboardState.value?.sessionId != sessionId) return false
        _clipboardState.value = null
        return true
    }

    var detectTransferConflictsResultProvider: (suspend (List<String>, String) -> Result<List<FileConflict>>)? = null
    var copyFilesResultProvider: (suspend (List<String>, String, Map<String, ConflictResolution>, ((BulkFileOperationProgress) -> Unit)?) -> Result<Unit>)? = null
    var moveFilesResultProvider: (suspend (List<String>, String, Map<String, ConflictResolution>, ((BulkFileOperationProgress) -> Unit)?) -> Result<Unit>)? = null

    val copyConflictRequests = mutableListOf<CopyConflictRequest>()
    val copyRequests = mutableListOf<TransferRequest>()
    val moveRequests = mutableListOf<TransferRequest>()

    data class CopyConflictRequest(val sourcePaths: List<String>, val destinationPath: String)
    data class TransferRequest(
        val sourcePaths: List<String>,
        val destinationPath: String,
        val resolutions: Map<String, ConflictResolution>
    )

    override suspend fun detectTransferConflicts(sourcePaths: List<String>, destinationPath: String): Result<List<FileConflict>> {
        copyConflictRequests += CopyConflictRequest(sourcePaths, destinationPath)
        return detectTransferConflictsResultProvider?.invoke(sourcePaths, destinationPath) ?: Result.success(emptyList())
    }

    override suspend fun copyFiles(
        sourcePaths: List<String>,
        destinationPath: String,
        resolutions: Map<String, ConflictResolution>,
        onProgress: ((BulkFileOperationProgress) -> Unit)?
    ): Result<Unit> {
        copyRequests += TransferRequest(sourcePaths, destinationPath, resolutions)
        return copyFilesResultProvider?.invoke(sourcePaths, destinationPath, resolutions, onProgress) ?: Result.success(Unit)
    }

    override suspend fun moveFiles(
        sourcePaths: List<String>,
        destinationPath: String,
        resolutions: Map<String, ConflictResolution>,
        onProgress: ((BulkFileOperationProgress) -> Unit)?
    ): Result<Unit> {
        moveRequests += TransferRequest(sourcePaths, destinationPath, resolutions)
        return moveFilesResultProvider?.invoke(sourcePaths, destinationPath, resolutions, onProgress) ?: Result.success(Unit)
    }
}

class FakeSearchRepository(
    initialFilesByCategory: Map<String, List<FileModel>> = emptyMap()
) : SearchRepository {
    var filesByCategory: Map<String, List<FileModel>> = initialFilesByCategory
    var filesByCategoryResultProvider: (suspend (StorageScope, String) -> Result<List<FileModel>>)? = null
    var searchFilesResultProvider: (suspend (String, StorageScope, SearchFilters?) -> Result<List<FileModel>>)? = null

    val requestedFilesByCategory = mutableListOf<Pair<StorageScope, String>>()
    val searchRequests = mutableListOf<SearchRequest>()

    data class SearchRequest(val query: String, val scope: StorageScope, val filters: SearchFilters?)

    override suspend fun getFilesByCategory(scope: StorageScope, categoryName: String): Result<List<FileModel>> {
        requestedFilesByCategory += scope to categoryName
        return filesByCategoryResultProvider?.invoke(scope, categoryName)
            ?: Result.success(filesByCategory[categoryName].orEmpty())
    }

    override suspend fun searchFiles(query: String, scope: StorageScope, filters: SearchFilters?): Result<List<FileModel>> {
        searchRequests += SearchRequest(query, scope, filters)
        return searchFilesResultProvider?.invoke(query, scope, filters) ?: Result.success(emptyList())
    }
}

class FakeStorageRepositoryBundle(
    volumes: List<StorageVolume> = emptyList(),
    initialFilesByPath: Map<String, List<FileModel>> = emptyMap(),
    initialRecentFilesByScope: Map<StorageScope, List<FileModel>> = emptyMap(),
    initialCategorySizesByScope: Map<StorageScope, List<CategoryStorage>> = emptyMap(),
    initialFilesByCategory: Map<String, List<FileModel>> = emptyMap()
) {
    val volumeRepository = FakeVolumeRepository(volumes)
    val fileBrowserRepository = FakeFileBrowserRepository(initialFilesByPath)
    val fileMutationRepository = FakeFileMutationRepository()
    val clipboardRepository = FakeClipboardRepository()
    val trashRepository = FakeTrashRepository()
    val archiveRepository = FakeArchiveRepository()
    val storageAnalyticsRepository = FakeStorageAnalyticsRepository(
        volumes = volumes,
        initialRecentFilesByScope = initialRecentFilesByScope,
        initialCategorySizesByScope = initialCategorySizesByScope
    )
    val searchRepository = FakeSearchRepository(initialFilesByCategory)

    var filesByPath: Map<String, List<FileModel>>
        get() = fileBrowserRepository.filesByPath
        set(value) {
            fileBrowserRepository.filesByPath = value
        }
    var cachedFolderStats: Map<String, FolderStats>
        get() = fileBrowserRepository.cachedFolderStats
        set(value) {
            fileBrowserRepository.cachedFolderStats = value
        }
    var recentFilesByScope: Map<StorageScope, List<FileModel>>
        get() = storageAnalyticsRepository.recentFilesByScope
        set(value) {
            storageAnalyticsRepository.recentFilesByScope = value
        }
    var categorySizesByScope: Map<StorageScope, List<CategoryStorage>>
        get() = storageAnalyticsRepository.categorySizesByScope
        set(value) {
            storageAnalyticsRepository.categorySizesByScope = value
        }
    var filesByCategory: Map<String, List<FileModel>>
        get() = searchRepository.filesByCategory
        set(value) {
            searchRepository.filesByCategory = value
        }
    var storageInfoResultProvider: (suspend (StorageScope) -> Result<StorageInfo>)?
        get() = storageAnalyticsRepository.storageInfoResultProvider
        set(value) {
            storageAnalyticsRepository.storageInfoResultProvider = value
        }
    var mountedStorageInfoResultProvider: (suspend (StorageScope) -> Result<StorageInfo>)?
        get() = storageAnalyticsRepository.mountedStorageInfoResultProvider
        set(value) {
            storageAnalyticsRepository.mountedStorageInfoResultProvider = value
        }
    var recentFilesResultProvider: (suspend (StorageScope, Int, Int, Long) -> Result<List<FileModel>>)?
        get() = storageAnalyticsRepository.recentFilesResultProvider
        set(value) {
            storageAnalyticsRepository.recentFilesResultProvider = value
        }
    var categoryStorageResultProvider: (suspend (StorageScope) -> Result<List<CategoryStorage>>)?
        get() = storageAnalyticsRepository.categoryStorageResultProvider
        set(value) {
            storageAnalyticsRepository.categoryStorageResultProvider = value
        }
    var searchFilesResultProvider: (suspend (String, StorageScope, SearchFilters?) -> Result<List<FileModel>>)?
        get() = searchRepository.searchFilesResultProvider
        set(value) {
            searchRepository.searchFilesResultProvider = value
        }
    var filesByCategoryResultProvider: (suspend (StorageScope, String) -> Result<List<FileModel>>)?
        get() = searchRepository.filesByCategoryResultProvider
        set(value) {
            searchRepository.filesByCategoryResultProvider = value
        }
    var listFilesResultProvider: (suspend (String) -> Result<List<FileModel>>)?
        get() = fileBrowserRepository.listFilesResultProvider
        set(value) {
            fileBrowserRepository.listFilesResultProvider = value
        }
    var selectionPropertiesResultProvider: (suspend (List<String>) -> Result<SelectionProperties>)?
        get() = fileBrowserRepository.selectionPropertiesResultProvider
        set(value) {
            fileBrowserRepository.selectionPropertiesResultProvider = value
        }
    var createDirectoryResultProvider: (suspend (String, String) -> Result<FileModel>)?
        get() = fileMutationRepository.createDirectoryResultProvider
        set(value) {
            fileMutationRepository.createDirectoryResultProvider = value
        }
    var createFileResultProvider: (suspend (String, String) -> Result<FileModel>)?
        get() = fileMutationRepository.createFileResultProvider
        set(value) {
            fileMutationRepository.createFileResultProvider = value
        }
    var deleteFileResultProvider: (suspend (String) -> Result<Unit>)?
        get() = fileMutationRepository.deleteFileResultProvider
        set(value) {
            fileMutationRepository.deleteFileResultProvider = value
        }
    var deletePermanentlyResult: Result<Unit>
        get() = fileMutationRepository.deletePermanentlyResult
        set(value) {
            fileMutationRepository.deletePermanentlyResult = value
        }
    var shredResult: Result<Unit>
        get() = fileMutationRepository.shredResult
        set(value) {
            fileMutationRepository.shredResult = value
        }
    var renameFileResultProvider: (suspend (String, String) -> Result<FileModel>)?
        get() = fileMutationRepository.renameFileResultProvider
        set(value) {
            fileMutationRepository.renameFileResultProvider = value
        }
    var detectTransferConflictsResultProvider: (suspend (List<String>, String) -> Result<List<FileConflict>>)?
        get() = clipboardRepository.detectTransferConflictsResultProvider
        set(value) {
            clipboardRepository.detectTransferConflictsResultProvider = value
        }
    var copyFilesResultProvider: (suspend (List<String>, String, Map<String, ConflictResolution>, ((BulkFileOperationProgress) -> Unit)?) -> Result<Unit>)?
        get() = clipboardRepository.copyFilesResultProvider
        set(value) {
            clipboardRepository.copyFilesResultProvider = value
        }
    var moveFilesResultProvider: (suspend (List<String>, String, Map<String, ConflictResolution>, ((BulkFileOperationProgress) -> Unit)?) -> Result<Unit>)?
        get() = clipboardRepository.moveFilesResultProvider
        set(value) {
            clipboardRepository.moveFilesResultProvider = value
        }
    var moveToTrashResultProvider: (suspend (List<String>, ((BulkFileOperationProgress) -> Unit)?) -> Result<Unit>)?
        get() = trashRepository.moveToTrashResultProvider
        set(value) {
            trashRepository.moveToTrashResultProvider = value
        }
    var restoreFromTrashResultProvider: (suspend (List<String>, String?) -> Result<Unit>)?
        get() = trashRepository.restoreFromTrashResultProvider
        set(value) {
            trashRepository.restoreFromTrashResultProvider = value
        }
    var restoreFromTrashMutationResultProvider: (suspend (List<String>, String?) -> StorageMutationResult)?
        get() = trashRepository.restoreFromTrashMutationResultProvider
        set(value) {
            trashRepository.restoreFromTrashMutationResultProvider = value
        }
    var emptyTrashResult: Result<Unit>
        get() = trashRepository.emptyTrashResult
        set(value) {
            trashRepository.emptyTrashResult = value
        }
    var trashFilesResult: Result<List<TrashMetadata>>
        get() = trashRepository.trashFilesResult
        set(value) {
            trashRepository.trashFilesResult = value
        }
    var trashStorageUsageResult: Result<TrashStorageUsage>
        get() = storageAnalyticsRepository.trashStorageUsageResult
        set(value) {
            storageAnalyticsRepository.trashStorageUsageResult = value
        }
    var invalidateAnalyticsCacheResult: Result<Unit>
        get() = storageAnalyticsRepository.invalidateAnalyticsCacheResult
        set(value) {
            storageAnalyticsRepository.invalidateAnalyticsCacheResult = value
        }
    var deletePermanentlyFromTrashResult: Result<Unit>
        get() = trashRepository.deletePermanentlyFromTrashResult
        set(value) {
            trashRepository.deletePermanentlyFromTrashResult = value
        }

    val requestedRecentScopes: MutableList<StorageScope>
        get() = storageAnalyticsRepository.requestedRecentScopes
    val requestedStorageInfoScopes: MutableList<StorageScope>
        get() = storageAnalyticsRepository.requestedStorageInfoScopes
    val requestedMountedStorageInfoScopes: MutableList<StorageScope>
        get() = storageAnalyticsRepository.requestedMountedStorageInfoScopes
    val requestedCategoryScopes: MutableList<StorageScope>
        get() = storageAnalyticsRepository.requestedCategoryScopes
    val invalidateAnalyticsCacheCalls: Int
        get() = storageAnalyticsRepository.invalidateAnalyticsCacheCalls
    val requestedFilesByCategory: MutableList<Pair<StorageScope, String>>
        get() = searchRepository.requestedFilesByCategory
    val searchRequests: MutableList<FakeSearchRepository.SearchRequest>
        get() = searchRepository.searchRequests
    val copyConflictRequests: MutableList<FakeClipboardRepository.CopyConflictRequest>
        get() = clipboardRepository.copyConflictRequests
    val createDirectoryRequests: MutableList<Pair<String, String>>
        get() = fileMutationRepository.createDirectoryRequests
    val createFileRequests: MutableList<Pair<String, String>>
        get() = fileMutationRepository.createFileRequests
    val deleteFileRequests: MutableList<String>
        get() = fileMutationRepository.deleteFileRequests
    val deletePermanentlyRequests: MutableList<List<String>>
        get() = fileMutationRepository.deletePermanentlyRequests
    val shredRequests: MutableList<List<String>>
        get() = fileMutationRepository.shredRequests
    val renameRequests: MutableList<Pair<String, String>>
        get() = fileMutationRepository.renameRequests
    val copyRequests: MutableList<FakeClipboardRepository.TransferRequest>
        get() = clipboardRepository.copyRequests
    val moveRequests: MutableList<FakeClipboardRepository.TransferRequest>
        get() = clipboardRepository.moveRequests
    val moveToTrashRequests: MutableList<List<String>>
        get() = trashRepository.moveToTrashRequests
    val restoreFromTrashRequests: MutableList<FakeTrashRepository.RestoreRequest>
        get() = trashRepository.restoreFromTrashRequests
    val emptyTrashCalls: MutableList<Unit>
        get() = trashRepository.emptyTrashCalls
    val deletePermanentlyFromTrashRequests: MutableList<List<String>>
        get() = trashRepository.deletePermanentlyFromTrashRequests
    val queuedFolderStatsRequests: MutableList<List<String>>
        get() = fileBrowserRepository.queuedFolderStatsRequests

    fun emitVolumes(volumes: List<StorageVolume>) {
        volumeRepository.emitVolumes(volumes)
        storageAnalyticsRepository.observedVolumes = volumes
    }

    fun currentObservedVolumes(): List<StorageVolume> = volumeRepository.currentObservedVolumes()

    fun emitFolderStatUpdate(update: FolderStatUpdate) {
        fileBrowserRepository.emitFolderStatUpdate(update)
    }
}

private fun defaultSelectionProperties(paths: List<String>): SelectionProperties =
    SelectionProperties(
        displayName = if (paths.size == 1) File(paths.first()).name else "${paths.size} items",
        pathSummary = File(paths.first()).parent.orEmpty(),
        itemCount = paths.size,
        fileCount = paths.size,
        folderCount = 0,
        totalBytes = paths.size.toLong(),
        newestModifiedAt = 1L,
        oldestModifiedAt = 1L,
        mimeTypeSummary = null,
        extensionSummary = null,
        hiddenCount = 0,
        accessStatus = PropertiesAccessStatus.Full,
        isSingleItem = paths.size == 1,
        isDirectory = false
    )
