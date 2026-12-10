package dev.qtremors.arcile.core.storage.data.source

import dev.qtremors.arcile.core.storage.data.runCatchingPreservingCancellation
import dev.qtremors.arcile.core.storage.domain.FileConflict
import dev.qtremors.arcile.core.storage.domain.FileModel
import java.io.File

class FileConflictDetector {
    fun detectTransferConflicts(sourcePaths: List<String>, destination: File): List<FileConflict> {
        return sourcePaths.mapNotNull { path ->
            val sourceFile = File(path)
            if (!sourceFile.exists()) return@mapNotNull null

            val targetFile = File(destination, sourceFile.name)
            if (!targetFile.exists()) return@mapNotNull null

            FileConflict(
                sourcePath = sourceFile.absolutePath,
                sourceFile = sourceFile.toFileModel(),
                existingFile = targetFile.toFileModel(),
                contentsMatch = contentsMatch(sourceFile, targetFile)
            )
        }
    }

    /**
     * Same size and date is not proof: two files written in the same second can differ.
     * Same-size files up to [MAX_COMPARE_BYTES] are compared byte for byte; larger ones stay unknown.
     */
    private fun contentsMatch(source: File, target: File): Boolean? {
        if (!source.isFile || !target.isFile) return null
        val size = source.length()
        if (size != target.length()) return false
        if (size > MAX_COMPARE_BYTES) return null
        return runCatchingPreservingCancellation {
            source.inputStream().use { a ->
                target.inputStream().use { b ->
                    val bufferA = ByteArray(BUFFER_BYTES)
                    val bufferB = ByteArray(BUFFER_BYTES)
                    var same = true
                    while (same) {
                        val read = a.readFully(bufferA)
                        if (read != b.readFully(bufferB)) {
                            same = false
                        } else if (read == 0) {
                            break
                        } else {
                            for (i in 0 until read) {
                                if (bufferA[i] != bufferB[i]) {
                                    same = false
                                    break
                                }
                            }
                        }
                    }
                    same
                }
            }
        }.getOrNull()
    }

    private fun java.io.InputStream.readFully(buffer: ByteArray): Int {
        var total = 0
        while (total < buffer.size) {
            val read = read(buffer, total, buffer.size - total)
            if (read < 0) break
            total += read
        }
        return total
    }

    private companion object {
        const val MAX_COMPARE_BYTES = 32L * 1024 * 1024
        const val BUFFER_BYTES = 64 * 1024
    }

    private fun File.toFileModel(): FileModel {
        val ext = extension
        val mime = if (ext.isNotEmpty()) {
            android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext.lowercase())
        } else null

        return FileModel(
            name = name,
            reference = absolutePath,
            size = if (isFile) length() else 0L,
            lastModified = lastModified(),
            isDirectory = isDirectory,
            extension = ext,
            isHidden = isHidden,
            mimeType = mime
        )
    }
}
