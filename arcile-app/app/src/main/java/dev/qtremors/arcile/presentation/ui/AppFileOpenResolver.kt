package dev.qtremors.arcile.presentation.ui

import android.webkit.MimeTypeMap
import dev.qtremors.arcile.core.storage.domain.BuiltInFileOpen
import dev.qtremors.arcile.core.storage.domain.FileCategories
import dev.qtremors.arcile.core.storage.domain.FileModel
import dev.qtremors.arcile.core.storage.domain.FileOpenBehavior
import dev.qtremors.arcile.core.storage.domain.FileOpenPreferences
import dev.qtremors.arcile.core.plugin.android.PluginFileResolution

internal class AppFileOpenResolver(
    private val pluginGateway: PluginFileResolutionGateway,
    private val fileOpenBehaviors: Map<String, FileOpenBehavior> = emptyMap(),
    private val mimeTypeForExtension: (String) -> String? = {
        if (it == "glb") "model/gltf-binary"
        else MimeTypeMap.getSingleton().getMimeTypeFromExtension(it)
    },
    private val readFileHead: suspend (String) -> ByteArray? = ::readLocalFileHead
) {
    suspend fun resolve(
        path: String,
        surroundingFiles: List<FileModel>
    ): AppFileOpenResolution {
        val knownFile = surroundingFiles.firstOrNull { it.reference == path }
        val extension = knownFile?.extension
            ?.takeIf(String::isNotBlank)
            ?.lowercase()
            ?: path.substringAfterLast('.', "").lowercase()
        val mimeType = knownFile?.mimeType?.takeIf(String::isNotBlank)
            ?: mimeTypeForExtension(extension)
        val category = FileCategories.getCategoryForFile(extension, mimeType)
        if (
            FileOpenPreferences.effectiveBehavior(
                behaviors = fileOpenBehaviors,
                extension = FileOpenPreferences.extensionForPath(path, extension),
                category = category
            ) == FileOpenBehavior.EXTERNAL
        ) {
            return AppFileOpenResolution.External(path, forceChooser = true)
        }

        return when (pluginGateway.resolve(path, mimeType, extension)) {
            PluginFileResolution.Launched -> AppFileOpenResolution.Handled
            is PluginFileResolution.Missing,
            is PluginFileResolution.Incompatible,
            is PluginFileResolution.Failed -> AppFileOpenResolution.External(
                path = path,
                forceChooser = true
            )
            PluginFileResolution.NotApplicable -> {
                val resolution = fallbackResolution(path, extension, surroundingFiles)
                // A file with no extension, such as a README or LICENSE, opens in the editor when it reads as text.
                if (
                    resolution is AppFileOpenResolution.External &&
                    extension.isEmpty() &&
                    knownFile?.isDirectory != true &&
                    readFileHead(path)?.let(::looksLikeText) == true
                ) {
                    AppFileOpenResolution.EditText(path)
                } else {
                    resolution
                }
            }
        }
    }

    private fun fallbackResolution(
        path: String,
        extension: String,
        surroundingFiles: List<FileModel>
    ): AppFileOpenResolution {
        return when (BuiltInFileOpen.resolve(path, extension)) {
            BuiltInFileOpen.PACKAGE -> AppFileOpenResolution.InstallApk(path)
            BuiltInFileOpen.ARCHIVE -> AppFileOpenResolution.BrowseArchive(path)
            BuiltInFileOpen.IMAGE -> AppFileOpenResolution.ViewImage(
                path = path,
                contextPaths = surroundingFiles.asSequence()
                    .filterNot(FileModel::isDirectory)
                    .filter {
                        FileCategories.getCategoryForFile(it.extension, it.mimeType) == FileCategories.Images
                    }
                    .map(FileModel::reference)
                    .distinct()
                    .toList()
            )
            BuiltInFileOpen.VIDEO -> AppFileOpenResolution.ViewVideo(
                path = path,
                contextPaths = surroundingFiles.asSequence()
                    .filterNot(FileModel::isDirectory)
                    .filter {
                        FileCategories.getCategoryForFile(it.extension, it.mimeType) == FileCategories.Videos
                    }
                    .map(FileModel::reference)
                    .distinct()
                    .toList()
            )
            BuiltInFileOpen.AUDIO -> AppFileOpenResolution.ViewAudio(path)
            BuiltInFileOpen.PDF -> AppFileOpenResolution.ViewPdf(path)
            BuiltInFileOpen.TEXT -> AppFileOpenResolution.EditText(path)
            BuiltInFileOpen.EXTERNAL -> AppFileOpenResolution.External(path, forceChooser = true)
        }
    }
}

private const val TEXT_SNIFF_BYTES = 4096

private suspend fun readLocalFileHead(path: String): ByteArray? =
    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        runCatching {
            val file = java.io.File(path)
            if (!file.isFile) return@runCatching null
            file.inputStream().use { input ->
                val buffer = ByteArray(TEXT_SNIFF_BYTES)
                var total = 0
                while (total < buffer.size) {
                    val read = input.read(buffer, total, buffer.size - total)
                    if (read < 0) break
                    total += read
                }
                buffer.copyOf(total)
            }
        }.getOrNull()
    }

/**
 * Whether the start of a file reads as text: valid UTF-8 with no control bytes other than tab,
 * line breaks and form feed. A multi-byte character cut off at the end of the sample still counts.
 */
internal fun looksLikeText(head: ByteArray): Boolean {
    if (head.isEmpty()) return true
    val decoder = Charsets.UTF_8.newDecoder()
        .onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
        .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT)
    val chars = java.nio.CharBuffer.allocate(head.size)
    val result = decoder.decode(java.nio.ByteBuffer.wrap(head), chars, false)
    if (result.isError) return false
    chars.flip()
    while (chars.hasRemaining()) {
        val c = chars.get()
        if (c < ' ' && c != '\t' && c != '\n' && c != '\r' && c != '\u000C') return false
        if (c == '\u007F') return false
    }
    return true
}
