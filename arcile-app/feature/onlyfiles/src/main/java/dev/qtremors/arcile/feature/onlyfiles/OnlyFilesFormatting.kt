package dev.qtremors.arcile.feature.onlyfiles

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.outlined.Description
import dev.qtremors.arcile.core.presentation.formatFileSize
import dev.qtremors.arcile.core.storage.domain.BuiltInFileOpen
import dev.qtremors.arcile.core.storage.domain.FileCategories
import dev.qtremors.arcile.core.storage.domain.FileOpenBehavior
import dev.qtremors.arcile.core.storage.domain.FileOpenPreferences
import dev.qtremors.arcile.core.vault.domain.VaultNodeMetadata

internal fun VaultNodeMetadata.builtInOpen(): BuiltInFileOpen =
    if (isDirectory) BuiltInFileOpen.EXTERNAL else BuiltInFileOpen.resolve(
        name, extension, mimeType ?: "image/avif".takeIf { extension.equals("avif", ignoreCase = true) }
    )

internal fun VaultNodeMetadata.isViewableImage(): Boolean = builtInOpen() == BuiltInFileOpen.IMAGE
internal fun VaultNodeMetadata.isViewableVideo(): Boolean = builtInOpen() == BuiltInFileOpen.VIDEO
internal fun VaultNodeMetadata.isViewableText(): Boolean = builtInOpen() == BuiltInFileOpen.TEXT

/** Images, video frames and embedded audio artwork; files without art fall back to their type icon. */
internal fun VaultNodeMetadata.hasThumbnail(): Boolean =
    when (builtInOpen()) { BuiltInFileOpen.IMAGE, BuiltInFileOpen.VIDEO, BuiltInFileOpen.AUDIO -> true; else -> false }

private fun VaultNodeMetadata.category() = FileCategories.getCategoryForFile(extension, mimeType)

internal fun VaultNodeMetadata.prefersExternalOpen(behaviors: Map<String, FileOpenBehavior>): Boolean =
    !isDirectory && ref.capabilities.canOpenWith &&
        FileOpenPreferences.effectiveBehavior(
            behaviors = behaviors,
            extension = FileOpenPreferences.extensionForPath(name, extension),
            category = category()
        ) == FileOpenBehavior.EXTERNAL

internal fun formatBytes(context: Context, bytes: Long): String = formatFileSize(context, bytes)
