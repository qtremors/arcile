package dev.qtremors.arcile.core.storage.data

import android.content.Context
import android.media.MediaScannerConnection
import dev.qtremors.arcile.core.storage.data.db.StorageNodeDao
import dev.qtremors.arcile.core.storage.data.provider.VolumeProvider
import dev.qtremors.arcile.core.storage.data.source.StorageQueryClient
import dev.qtremors.arcile.core.storage.data.util.PathSafety
import dev.qtremors.arcile.core.storage.domain.NoOpStorageMutationNotifier
import dev.qtremors.arcile.core.storage.domain.StorageMutationFinalizer
import dev.qtremors.arcile.core.storage.domain.StorageMutationNotifier

class MutationFinalizer(
    private val context: Context,
    private val storageQueryClient: StorageQueryClient,
    private val volumeProvider: VolumeProvider,
    private val folderStatsStore: FolderStatsStore,
    private val thumbnailCacheStore: ThumbnailCacheStore = NoOpThumbnailCacheStore,
    private val storageNodeDao: StorageNodeDao? = null,
    private val storageMutationNotifier: StorageMutationNotifier = NoOpStorageMutationNotifier
) : StorageMutationFinalizer {
    override suspend fun finalize(paths: Collection<String>) = finalize(*paths.toTypedArray())

    suspend fun finalize(vararg paths: String) {
        invalidate(*paths)
        scanMediaFiles(*paths)
        storageMutationNotifier.notify(paths.toList())
    }

    /** For paths Android has just scanned itself: drop cached views of them without scanning again. */
    suspend fun finalizeScanned(vararg paths: String) {
        invalidate(*paths)
        storageMutationNotifier.notify(paths.toList())
    }

    private suspend fun invalidate(vararg paths: String) {
        storageQueryClient.invalidateCache(*paths)
        volumeProvider.invalidateCache()
        folderStatsStore.invalidate(paths.flatMap(::pathWithAncestors))
        thumbnailCacheStore.invalidateSources(paths.toList())
        invalidateStorageNodes(paths.toList())
    }

    private suspend fun invalidateStorageNodes(paths: List<String>) {
        val dao = storageNodeDao ?: return
        paths.forEach { path ->
            dao.deleteTree(path, "$path/%")
            java.io.File(path).parentFile?.absolutePath?.let { parentPath ->
                dao.deleteChildren(parentPath)
            }
        }
    }

    private fun pathWithAncestors(path: String): List<String> {
        return PathSafety.pathWithAncestors(path, volumeProvider.activeStorageRoots)
    }

    private fun scanMediaFiles(vararg paths: String) {
        if (paths.isEmpty()) return
        MediaScannerConnection.scanFile(context.applicationContext, paths, null, null)
    }
}
