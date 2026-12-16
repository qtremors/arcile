package dev.qtremors.arcile.core.storage.data.manager

import dev.qtremors.arcile.core.operation.BulkFileOperationProgress
import dev.qtremors.arcile.core.storage.domain.StorageNodeRef
import dev.qtremors.arcile.core.storage.domain.TrashMetadata
import dev.qtremors.arcile.core.storage.domain.TrashStorageUsage
import kotlinx.serialization.Serializable
import dev.qtremors.arcile.core.storage.data.runCatchingPreservingCancellation
import java.io.File
import dev.qtremors.arcile.core.storage.domain.RestoredTrashItem

interface TrashManager {
    suspend fun moveToTrash(
        paths: List<String>,
        onProgress: ((BulkFileOperationProgress) -> Unit)? = null
    ): Result<Unit>

    suspend fun moveToTrashTargets(
        targets: List<TrashTarget>,
        onProgress: ((BulkFileOperationProgress) -> Unit)? = null
    ): Result<Unit>
    suspend fun acceptExternalItem(
        displayName: String,
        writePayload: suspend (String) -> Unit,
        afterPublished: suspend () -> Unit
    ): Result<Unit> = Result.failure(UnsupportedOperationException("Trash does not accept exported items"))

    suspend fun restoreFromTrash(trashIds: List<String>, destinationPath: String?): Result<Unit>
    suspend fun restoreWithResults(trashIds: List<String>, destinationPath: String?): Result<List<RestoredTrashItem>> =
        restoreFromTrash(trashIds, destinationPath).map { emptyList() }
    suspend fun undoRestore(items: List<RestoredTrashItem>): Result<Unit> =
        Result.failure(UnsupportedOperationException("Verified restore undo is unavailable"))
    suspend fun emptyTrash(): Result<Unit>
    suspend fun getTrashFiles(): Result<List<TrashMetadata>>
    suspend fun getTrashStorageUsage(): Result<TrashStorageUsage>
    suspend fun deletePermanentlyFromTrash(trashIds: List<String>): Result<Unit>
}

data class TrashTarget(
    val path: String,
    val nodeRef: StorageNodeRef? = null
) {
    val contentUri: String?
        get() = nodeRef?.contentUri?.takeIf { it.isNotBlank() }
}

@Serializable
data class TrashMetadataEntity(
    val schemaVersion: Int = 1,
    val id: String,
    val originalPath: String,
    val deletionTime: Long,
    val sourceVolumeId: String? = null,
    val sourceStorageKind: String? = null,
    val displayName: String? = null,
    /** A folder's total size when it was trashed, so the list needn't walk it on every load. */
    val sizeBytes: Long? = null
)

/** Bytes under [file], not following links, so a link loop or a link out of the folder can't count. */
internal fun trashTreeBytes(file: File): Long = runCatchingPreservingCancellation {
    if (!file.isDirectory) file.length()
    else java.nio.file.Files.walk(file.toPath()).use { paths ->
        paths.filter { java.nio.file.Files.isRegularFile(it, java.nio.file.LinkOption.NOFOLLOW_LINKS) }
            .mapToLong { runCatchingPreservingCancellation { java.nio.file.Files.size(it) }.getOrDefault(0L) }
            .sum()
    }
}.getOrDefault(0L)
