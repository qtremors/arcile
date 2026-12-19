package dev.qtremors.arcile.feature.browser.ui

import dev.qtremors.arcile.core.storage.domain.StorageVolume
import dev.qtremors.arcile.core.storage.domain.storageParentPath
import dev.qtremors.arcile.core.storage.domain.storagePathName

/**
 * The folder a search result sits in, relative to the searched folder ("Ops/Target"), so results
 * with the same name can be told apart. A result directly in the searched folder gets that
 * folder's name, or its storage's name at a storage root.
 */
internal fun searchResultLocation(path: String, searchRoot: String, volumes: List<StorageVolume>): String? {
    val parent = storageParentPath(path)?.trimEnd('/') ?: return null
    val root = searchRoot.trimEnd('/')
    val folderName = { folder: String ->
        volumes.firstOrNull { it.path.trimEnd('/') == folder }?.name ?: storagePathName(folder)
    }
    if (root.isNotEmpty() && parent.startsWith("$root/")) return parent.removePrefix("$root/")
    if (root.isNotEmpty() && parent == root) return folderName(parent)
    val volume = volumes.firstOrNull { parent == it.path.trimEnd('/') || parent.startsWith(it.path.trimEnd('/') + "/") }
        ?: return parent
    return parent.removePrefix(volume.path.trimEnd('/')).trim('/').ifEmpty { volume.name }
}
