package dev.qtremors.arcile.core.storage.data

import android.content.Context
import android.media.MediaScannerConnection
import android.provider.MediaStore
import dev.qtremors.arcile.core.runtime.di.ArcileDispatchers
import java.io.File
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Brings Android's media index up to date for one folder. Files copied by adb, Termux, or root
 * tools can stay unindexed (or pending) and so never reach Home, Recent files, or categories.
 * One MediaStore query per folder finds what is missing or changed; only those files are scanned.
 */
class MediaFolderReindexer(
    private val context: Context,
    private val mutationFinalizer: MutationFinalizer,
    private val dispatchers: ArcileDispatchers
) {
    suspend fun reindex(folderPath: String): Int = withContext(dispatchers.io) {
        val folder = File(folderPath)
        val files = folder.listFiles()?.filter(File::isFile).orEmpty()
        if (files.isEmpty()) return@withContext 0

        val prefix = folder.absolutePath.trimEnd('/') + "/"
        val known = HashMap<String, Pair<Long, Long>>(files.size)
        runCatchingPreservingCancellation {
            context.contentResolver.query(
                MediaStore.Files.getContentUri("external"),
                arrayOf(
                    MediaStore.Files.FileColumns.DATA,
                    MediaStore.Files.FileColumns.SIZE,
                    MediaStore.Files.FileColumns.DATE_MODIFIED
                ),
                "${MediaStore.Files.FileColumns.DATA} LIKE ? AND ${MediaStore.Files.FileColumns.DATA} NOT LIKE ?",
                arrayOf("$prefix%", "$prefix%/%"),
                null
            )?.use { cursor ->
                while (cursor.moveToNext()) {
                    val path = cursor.getString(0) ?: continue
                    known[path] = cursor.getLong(1) to cursor.getLong(2)
                }
            }
        }

        val stale = files.filter { file ->
            val indexed = known[file.absolutePath]
            indexed == null || indexed.first != file.length() || indexed.second != file.lastModified() / 1000
        }.take(MAX_FILES_PER_REFRESH).map(File::getAbsolutePath)
        if (stale.isEmpty()) return@withContext 0

        withTimeoutOrNull(SCAN_TIMEOUT_MS) { scan(stale) }
        mutationFinalizer.finalizeScanned(*stale.toTypedArray())
        stale.size
    }

    private suspend fun scan(paths: List<String>) = suspendCancellableCoroutine { continuation ->
        var remaining = paths.size
        MediaScannerConnection.scanFile(context.applicationContext, paths.toTypedArray(), null) { _, _ ->
            synchronized(this) {
                remaining -= 1
                if (remaining == 0 && continuation.isActive) continuation.resumeWith(Result.success(Unit))
            }
        }
    }

    private companion object {
        const val MAX_FILES_PER_REFRESH = 500
        const val SCAN_TIMEOUT_MS = 30_000L
    }
}
