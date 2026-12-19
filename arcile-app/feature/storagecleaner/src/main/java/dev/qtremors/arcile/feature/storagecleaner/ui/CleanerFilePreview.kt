package dev.qtremors.arcile.feature.storagecleaner.ui

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import dev.qtremors.arcile.core.storage.domain.CleanerCandidate
import dev.qtremors.arcile.core.storage.domain.FileModel
import dev.qtremors.arcile.core.ui.image.ThumbnailKey
import dev.qtremors.arcile.core.ui.image.ThumbnailType
import dev.qtremors.arcile.core.ui.getFileIconVector
import java.io.File

import dev.qtremors.arcile.core.ui.theme.ArcileSurfaces

@Composable
internal fun CleanerFilePreview(
    file: CleanerCandidate,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp
) {
    val fileModel = remember(file) { file.toFileModel() }
    val thumbnailKey = remember(fileModel) { ThumbnailKey.from(fileModel) }
    val requestData = remember(fileModel, thumbnailKey) { thumbnailRequestData(fileModel, thumbnailKey) }

    Box(
        modifier = modifier
            .size(size)
            .background(ArcileSurfaces.placeholder, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (requestData != null) {
            SubcomposeAsyncImage(
                model = requestData,
                contentDescription = file.name,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape),
                contentScale = ContentScale.Crop,
                // Video frames take a moment; the type icon keeps the circle from looking empty.
                loading = {
                    CleanerPreviewFallback(
                        fileModel = fileModel,
                        modifier = Modifier.fillMaxSize()
                    )
                },
                error = {
                    CleanerPreviewFallback(
                        fileModel = fileModel,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            )
        } else {
            CleanerPreviewFallback(
                fileModel = fileModel,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun CleanerPreviewFallback(
    fileModel: FileModel,
    modifier: Modifier
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Icon(
            imageVector = getFileIconVector(
                fileModel,
                dev.qtremors.arcile.core.ui.theme.LocalSpecialFolderIconsEnabled.current
            ),
            contentDescription = fileModel.name,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

private fun CleanerCandidate.toFileModel(): FileModel {
    val extension = name.substringAfterLast('.', "").lowercase()
    return FileModel(
        name = name,
        reference = absolutePath,
        size = size,
        lastModified = lastModified,
        isDirectory = isDirectory,
        extension = extension,
        isHidden = name.startsWith(".")
    )
}

private fun thumbnailRequestData(file: FileModel, key: ThumbnailKey): Any? =
    when (key.type) {
        ThumbnailType.Audio,
        ThumbnailType.Video,
        ThumbnailType.Pdf,
        ThumbnailType.Apk -> key
        ThumbnailType.Image -> file.nodeRef.contentUri?.takeIf { it.isNotBlank() }?.let(Uri::parse)
            ?: File(file.reference)
        ThumbnailType.Unsupported -> null
    }

internal fun packageNameFromPath(path: String): String? =
    path.split('/', '\\')
        .dropLast(1)
        .firstOrNull { packageSegmentRegex.matches(it) }

private val packageSegmentRegex = Regex("[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*){1,}")
