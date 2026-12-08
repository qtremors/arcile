package dev.qtremors.arcile.feature.gallery

import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import dev.qtremors.arcile.core.storage.domain.FileModel

@OptIn(ExperimentalMaterial3Api::class)

internal data class ViewerFileContext(
    val files: List<FileModel>,
    val initialPage: Int
)


internal fun viewerFileContextForInitialPath(
    initialPath: String,
    displayedFiles: List<FileModel>,
    allFiles: List<FileModel>
): ViewerFileContext {
    val displayedIndex = displayedFiles.indexOfFirst { it.reference == initialPath }
    if (displayedIndex >= 0) {
        return ViewerFileContext(displayedFiles, displayedIndex)
    }

    val allIndex = allFiles.indexOfFirst { it.reference == initialPath }
    if (allIndex >= 0) {
        return ViewerFileContext(allFiles, allIndex)
    }

    return ViewerFileContext(listOf(fileModelFromPath(initialPath)), 0)
}

internal fun viewerInitialPageForSession(
    initialPath: String,
    viewerSessionInitialPath: String?,
    viewerCurrentPath: String?,
    viewerContext: ViewerFileContext
): Int {
    val restoredPath = viewerCurrentPath.takeIf { viewerSessionInitialPath == initialPath }
    return restoredPath
        ?.let { path -> viewerContext.files.indexOfFirst { it.reference == path } }
        ?.takeIf { it >= 0 }
        ?: viewerContext.initialPage
}

internal fun viewerPageAfterDatasetChange(
    currentPath: String?,
    currentPage: Int,
    files: List<FileModel>
): Int {
    if (files.isEmpty()) return 0
    val currentPathIndex = files.indexOfFirst { it.reference == currentPath }
    return currentPathIndex.takeIf { it >= 0 } ?: currentPage.coerceIn(files.indices)
}

private const val MAX_VIEWER_METADATA_ENTRIES = 64

internal fun <K, V> MutableMap<K, V>.putBoundedViewerEntry(
    key: K,
    value: V
) {
    if (key !in this && size >= MAX_VIEWER_METADATA_ENTRIES) keys.firstOrNull()?.let(::remove)
    this[key] = value
}
