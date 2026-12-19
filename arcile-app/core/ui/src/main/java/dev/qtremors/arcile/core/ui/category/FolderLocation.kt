package dev.qtremors.arcile.core.ui.category

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import dev.qtremors.arcile.core.storage.domain.isPrimaryStorageRoot
import dev.qtremors.arcile.core.storage.domain.normalizeStoragePath
import dev.qtremors.arcile.core.storage.domain.storagePathName
import dev.qtremors.arcile.core.storage.domain.storagePathWithinVolume
import dev.qtremors.arcile.core.ui.R
import java.util.Locale

/**
 * Applies [withParent] to every item whose name another item shares (ignoring case), so two
 * "Music" or "Source" folders can each say where they live. Unique names stay as they are.
 */
fun <T> List<T>.markSharedNames(name: (T) -> String, withParent: (T) -> T): List<T> {
    val shared = groupingBy { name(it).lowercase(Locale.ROOT) }.eachCount().filterValues { it > 1 }.keys
    return map { if (name(it).lowercase(Locale.ROOT) in shared) withParent(it) else it }
}

/** The parent folder's name; the storage root reads as Internal Storage rather than "0". */
@Composable
fun storageLocationLabel(parentPath: String): String =
    if (isPrimaryStorageRoot(parentPath)) {
        stringResource(R.string.internal_storage)
    } else {
        storagePathName(parentPath).ifBlank { parentPath }
    }

private val PrimaryStoragePrefix = Regex("""^/storage/emulated/\d+(/|$)""")

/**
 * A full path with internal storage named, "Internal Storage/ArcileTest/Ops". Other volumes keep their
 * path, since only callers that know the volume can name it.
 */
@Composable
fun storagePathLabel(path: String): String {
    if (!PrimaryStoragePrefix.containsMatchIn(normalizeStoragePath(path))) return path
    val within = storagePathWithinVolume(path)
    val volume = stringResource(R.string.internal_storage)
    return if (within.isEmpty()) volume else "$volume/$within"
}

/** "Ops • 3 documents" for a folder whose name another folder shares, otherwise the count alone. */
@Composable
fun CategoryFolderSummary.detailLine(count: String): String =
    location?.let { "${storageLocationLabel(it)} • $count" } ?: count
