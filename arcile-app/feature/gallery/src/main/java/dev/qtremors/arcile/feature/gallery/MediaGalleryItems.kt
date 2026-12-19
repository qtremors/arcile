@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package dev.qtremors.arcile.feature.gallery

import dev.qtremors.arcile.core.storage.domain.FileModel
import dev.qtremors.arcile.core.storage.domain.FileCategories
import androidx.compose.foundation.layout.aspectRatio
import dev.qtremors.arcile.core.ui.withTapHaptic
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.size.Precision
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.getFileIconVector
import dev.qtremors.arcile.core.ui.image.ArchiveEntryThumbnailData
import dev.qtremors.arcile.core.ui.image.ThumbnailKey
import dev.qtremors.arcile.core.ui.image.ThumbnailPolicy
import dev.qtremors.arcile.core.ui.image.ThumbnailTargetSize
import dev.qtremors.arcile.core.ui.category.CategoryGridItem
import dev.qtremors.arcile.core.ui.category.CategoryItemInfo
import dev.qtremors.arcile.core.presentation.formatFileSize

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

@Composable
internal fun GalleryMediaItem(
    file: FileModel,
    isSelected: Boolean,
    aspectRatio: Float,
    showDetails: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSelectionMode: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    onOpenDirectly: () -> Unit = onClick
) {
    val context = LocalContext.current
    val thumbnailPolicy = remember { ThumbnailPolicy() }
    val thumbnailKey = remember(file) { ThumbnailKey.from(file) }
    val isVideo = remember(file.extension, file.mimeType) {
        FileCategories.getCategoryForFile(file.extension, file.mimeType) == FileCategories.Videos
    }

    CategoryGridItem(
        info = CategoryItemInfo(
            title = file.name,
            detailLines = listOf(formatFileSize(context, file.size))
        ),
        selected = isSelected,
        showInfo = showDetails,
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier,
        previewAspectRatio = aspectRatio
    ) {
            GalleryThumbnail(
                file = file,
                thumbnailKey = thumbnailKey,
                thumbnailPolicy = thumbnailPolicy,
                modifier = Modifier.fillMaxSize()
            )
            if (isVideo) GalleryVideoPlayBadge(Modifier.align(Alignment.Center))

            if (isSelectionMode) {
                GalleryOpenMediaAction(
                    isVideo = isVideo,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp),
                    onClick = onOpenDirectly
                )
            }
    }
}

@Composable
internal fun GalleryThumbnail(
    file: FileModel,
    thumbnailKey: ThumbnailKey,
    thumbnailPolicy: ThumbnailPolicy,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    var showPlaceholder by remember(file.reference, file.size, file.lastModified) { mutableStateOf(true) }
    val isVideo = remember(file.extension, file.mimeType) {
        FileCategories.getCategoryForFile(file.extension, file.mimeType) == FileCategories.Videos
    }
    // No fill of its own: the card's container shows while a thumbnail loads or can't be decoded.
    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val requestSizePx = remember(maxWidth, maxHeight, density) {
            with(density) {
                ThumbnailTargetSize.fromBounds(
                    widthPx = maxWidth.roundToPx(),
                    heightPx = maxHeight.roundToPx(),
                    maxPx = GALLERY_MAX_THUMBNAIL_PX
                )
            }
        }
        val archiveThumbnailData = remember(file.reference, file.size, file.lastModified) {
            ArchiveEntryThumbnailData.fromVirtualPath(
                path = file.reference,
                sizeBytes = file.size,
                lastModifiedMillis = file.lastModified
            )
        }
        val cacheKey = remember(archiveThumbnailData, thumbnailKey, requestSizePx) {
            archiveThumbnailData?.cacheKey ?: thumbnailKey.variantKey(requestSizePx).cacheKey
        }
        val requestData = remember(file, archiveThumbnailData) {
            galleryThumbnailRequestDataFor(file, archiveThumbnailData)
        }
        val request = remember(context, requestData, cacheKey, requestSizePx) {
            ImageRequest.Builder(context)
                .data(requestData)
                .size(requestSizePx)
                .precision(Precision.INEXACT)
                .memoryCacheKey(cacheKey)
                .diskCacheKey(cacheKey)
                .diskCachePolicy(CachePolicy.ENABLED)
                .memoryCachePolicy(CachePolicy.ENABLED)
                .networkCachePolicy(CachePolicy.DISABLED)
                .build()
        }
        // Video tiles carry a play badge in the same spot, so they skip the file icon.
        if (showPlaceholder && !isVideo) {
            Icon(
                imageVector = getFileIconVector(
                    file,
                    dev.qtremors.arcile.core.ui.theme.LocalSpecialFolderIconsEnabled.current
                ),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            )
        }
        AsyncImage(
            model = request,
            onLoading = {
                showPlaceholder = true
                thumbnailPolicy.recordInFlight(thumbnailKey, requestSizePx)
            },
            onSuccess = {
                showPlaceholder = false
                thumbnailPolicy.clearFailure(thumbnailKey)
                thumbnailPolicy.recordLoaded(thumbnailKey, requestSizePx)
            },
            onError = {
                showPlaceholder = true
                thumbnailPolicy.recordFailure(thumbnailKey, requestSizePx)
            },
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
    }
}

@Composable
internal fun GalleryOpenMediaAction(
    modifier: Modifier,
    onClick: () -> Unit,
    isVideo: Boolean = false,
    size: androidx.compose.ui.unit.Dp = 34.dp,
    iconSize: androidx.compose.ui.unit.Dp = 20.dp
) {
    FilledTonalIconButton(
        onClick = withTapHaptic(onClick),
        shapes = IconButtonDefaults.shapes(),
        modifier = modifier.size(size)
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
            contentDescription = stringResource(
                when {
                    isVideo -> R.string.open_video
                    else -> R.string.open_image
                }
            ),
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
private fun GalleryVideoPlayBadge(modifier: Modifier = Modifier) {
    Surface(
        shape = CircleShape,
        color = Color.Black.copy(alpha = 0.58f),
        contentColor = Color.White,
        modifier = modifier.size(42.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

