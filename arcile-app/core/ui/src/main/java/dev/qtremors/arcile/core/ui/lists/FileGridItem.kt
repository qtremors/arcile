package dev.qtremors.arcile.core.ui.lists

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.collectAsState
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import dev.qtremors.arcile.core.storage.domain.FileCategories
import dev.qtremors.arcile.core.storage.domain.FileModel
import dev.qtremors.arcile.core.storage.domain.FileViewMode
import dev.qtremors.arcile.core.storage.domain.FolderStats
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.getFileIconVector
import dev.qtremors.arcile.core.ui.image.ArchiveEntryThumbnailData
import dev.qtremors.arcile.core.ui.image.ThumbnailPolicy
import dev.qtremors.arcile.core.ui.image.ThumbnailTargetSize
import dev.qtremors.arcile.core.ui.image.buildThumbnailImageRequest
import dev.qtremors.arcile.core.ui.rememberDateTimeFormatter
import dev.qtremors.arcile.core.ui.theme.ArcileMotion
import dev.qtremors.arcile.core.ui.theme.LocalDoubleLineFilenames
import dev.qtremors.arcile.core.ui.theme.LocalSpecialFolderIconsEnabled
import dev.qtremors.arcile.core.ui.theme.LocalFileDetailVisibility
import dev.qtremors.arcile.core.ui.theme.LocalMarqueeFilenames
import dev.qtremors.arcile.core.ui.theme.LocalReducedMotionEnabled
import dev.qtremors.arcile.core.ui.fileNameSemantics
import dev.qtremors.arcile.core.ui.withFileNameBreaks

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FileGridItem(
    file: FileModel,
    formattedDate: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    isInSelectionMode: Boolean = false,
    presentation: FileItemPresentation = FileItemPresentation(),
    folderStats: FolderStats? = null,
    onOpenDirectly: () -> Unit = {},
    onToggleSelectionDirectly: () -> Unit = {}
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val formatter = rememberDateTimeFormatter()
    val row = remember(file, formattedDate, folderStats, context) {
        file.toFileRowUiModel(
            formatter = formatter,
            folderStats = folderStats,
            thumbnailSizePx = ThumbnailTargetSize.fromBounds(160),
            context = context
        ).copy(formattedDate = formattedDate)
    }
    FileGridItem(
        row = row,
        isSelected = isSelected,
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier,
        isInSelectionMode = isInSelectionMode,
        presentation = presentation,
        onOpenDirectly = onOpenDirectly,
        onToggleSelectionDirectly = onToggleSelectionDirectly
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FileGridItem(
    row: FileRowUiModel,
    isSelected: Boolean,
    isHighlighted: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    isInSelectionMode: Boolean = false,
    presentation: FileItemPresentation = FileItemPresentation(),
    itemIndex: Int = 0,
    visibleRange: () -> IntRange? = NoVisibleRange,
    thumbnailPolicy: ThumbnailPolicy = remember { ThumbnailPolicy() },
    onOpenDirectly: () -> Unit = {},
    onToggleSelectionDirectly: () -> Unit = {}
) {
    val file = row.file
    val context = LocalContext.current
    val openImageDescription = stringResource(
        if (FileCategories.getCategoryForFile(file.extension, file.mimeType) == FileCategories.Images) {
            R.string.open_image
        } else {
            R.string.open_file
        }
    )
    val doubleLineEnabled = LocalDoubleLineFilenames.current
    val marqueeEnabled = LocalMarqueeFilenames.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val reducedMotion = LocalReducedMotionEnabled.current
    val scale by animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) 0.95f else 1f,
        animationSpec = ArcileMotion.rememberPressSpring(),
        label = "gridItemScale"
    )
    val subtitleText = presentation.subtitle(file, row)
    val details = LocalFileDetailVisibility.current
    val visibleSubtitle = presentation.subtitle(file, row, details)
    // A grid cell has room for the date or the time, not both; the date says more.
    val visibleTimestamp = row.displayTimestamp(if (details.date) details.copy(time = false) else details)
    val itemShape = if (isSelected || isHighlighted) MaterialTheme.shapes.large else MaterialTheme.shapes.extraLarge
    val shouldOpenThumbnailInSelection = presentation.openFileFromThumbnailInSelectionMode &&
        isInSelectionMode &&
        !file.isDirectory

    Surface(
        modifier = modifier
            .then(
                if (isHighlighted) Modifier.testTag("highlighted_file_${file.reference}")
                else Modifier
            )
            .fillMaxWidth().graphicsLayer { scaleX = scale; scaleY = scale }
            .alpha(if (row.isHidden) 0.5f else 1f)
            .fileItemSemantics(
                file = file,
                isSelected = isSelected,
                formattedDate = row.formattedDate,
                folderStatsText = subtitleText.takeIf { file.isDirectory },
                isInSelectionMode = isInSelectionMode,
                fileSizeText = subtitleText.takeUnless { file.isDirectory },
                onClick = onClick,
                onLongClick = onLongClick,
                onOpenDirectly = onOpenDirectly,
                onToggleSelectionDirectly = onToggleSelectionDirectly
            )
            .clip(itemShape)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
                onLongClick = onLongClick
            ),
        shape = itemShape,
        color = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer
            } else if (isHighlighted) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            FileGridPreview(
                row = row,
                presentation = presentation,
                itemIndex = itemIndex,
                visibleRange = visibleRange,
                thumbnailPolicy = thumbnailPolicy,
                isSelected = isSelected,
                shouldOpenDirectly = shouldOpenThumbnailInSelection,
                openImageDescription = openImageDescription,
                onOpenDirectly = onOpenDirectly
            )
            if (presentation.showDetails) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = file.name.withFileNameBreaks(),
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = if (doubleLineEnabled && !marqueeEnabled) 2 else 1,
                        overflow = if (marqueeEnabled) TextOverflow.Clip else TextOverflow.Ellipsis,
                        modifier = Modifier.fileNameSemantics(file.name).then(if (marqueeEnabled) Modifier.basicMarquee() else Modifier)
                    )
                    val lines = gridDetailLines(
                        subtitle = visibleSubtitle,
                        timestamp = visibleTimestamp,
                        subtitleSlot = presentation.contextLabel != null || presentation.locationLabel != null || details.showsStats,
                        timestampSlot = details.showsTimestamp
                    )
                    for (detail in lines) {
                        Text(
                            text = detail,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FileGridPreview(
    row: FileRowUiModel,
    presentation: FileItemPresentation,
    itemIndex: Int,
    visibleRange: () -> IntRange?,
    thumbnailPolicy: ThumbnailPolicy,
    isSelected: Boolean,
    shouldOpenDirectly: Boolean,
    openImageDescription: String,
    onOpenDirectly: () -> Unit
) {
    val file = row.file
    val context = LocalContext.current
    Box(
        modifier = Modifier.fillMaxWidth().aspectRatio(1f).then(
            if (shouldOpenDirectly) {
                Modifier.semantics { contentDescription = openImageDescription }.clickable(onClick = onOpenDirectly)
            } else {
                Modifier
            }
        )
    ) {
        val suppliedData = presentation.thumbnailData?.invoke(file, row.thumbnailSizePx)
        val policy = if (suppliedData is dev.qtremors.arcile.core.storage.domain.SensitiveThumbnailRequest) {
            ThumbnailPolicy.Sensitive
        } else thumbnailPolicy
        val shouldLoadThumbnail = rememberShouldLoadThumbnail(
            row = row,
            viewMode = FileViewMode.GRID,
            presentation = presentation,
            itemIndex = itemIndex,
            visibleRange = visibleRange,
            thumbnailPolicy = policy
        )
        if (shouldLoadThumbnail) {
            val archiveData = ArchiveEntryThumbnailData.fromVirtualPath(
                path = file.reference,
                sizeBytes = file.size,
                lastModifiedMillis = file.lastModified
            )
            val cacheKey = (suppliedData as? dev.qtremors.arcile.core.storage.domain.SensitiveThumbnailRequest)?.memoryCacheKey
                ?: archiveData?.cacheKey ?: row.thumbnailKey.variantKey(row.thumbnailSizePx).cacheKey
            val data = suppliedData ?: row.thumbnailRequestData(archiveData)
            val request = remember(data, cacheKey, row.thumbnailSizePx) {
                buildThumbnailImageRequest(context, data, cacheKey, row.thumbnailSizePx)
            }
            val painter = rememberAsyncImagePainter(
                model = request,
                onLoading = { policy.recordInFlight(row.thumbnailKey, row.thumbnailSizePx) },
                onSuccess = {
                    policy.clearFailure(row.thumbnailKey)
                    policy.recordLoaded(row.thumbnailKey, row.thumbnailSizePx)
                },
                onError = { policy.recordFailure(row.thumbnailKey, row.thumbnailSizePx) }
            )
            val painterState by painter.state.collectAsState()
            if (painterState is AsyncImagePainter.State.Empty ||
                painterState is AsyncImagePainter.State.Loading ||
                painterState is AsyncImagePainter.State.Error
            ) {
                GridFileIcon(file, Modifier.fillMaxSize())
            }
            Image(
                painter = painter,
                contentDescription = null,
                modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                contentScale = ContentScale.Crop
            )
        } else {
            GridFileIcon(file)
        }
        if (isSelected) {
            Surface(
                shape = androidx.compose.foundation.shape.CircleShape,
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = stringResource(R.string.item_selected_label),
                    modifier = Modifier.fillMaxSize().padding(5.dp)
                )
            }
        }
    }
}

@Composable
private fun GridFileIcon(
    file: FileModel,
    modifier: Modifier = Modifier.fillMaxSize()
) {
    val specialFolderIcons = LocalSpecialFolderIconsEnabled.current
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        val folderAppIcon = if (file.isDirectory) {
            dev.qtremors.arcile.core.ui.rememberFolderAppIcon(file.name, file.reference)
        } else null

        if (folderAppIcon != null) {
            Image(
                bitmap = folderAppIcon.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )
        } else {
            Icon(
                imageVector = getFileIconVector(file, specialFolderIcons),
                contentDescription = null,
                tint = if (file.isDirectory) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(48.dp)
            )
        }
    }
}

/**
 * Detail lines for a grid card: visible details first, then blank lines for slots this item leaves
 * empty (a file has no item count), so every card in the grid keeps the same height.
 */
internal fun gridDetailLines(
    subtitle: String,
    timestamp: String,
    subtitleSlot: Boolean,
    timestampSlot: Boolean
): List<String> {
    val slots = listOf(subtitle.takeIf { subtitleSlot }, timestamp.takeIf { timestampSlot }).filterNotNull()
    val visible = slots.filter(String::isNotEmpty)
    return visible + List(slots.size - visible.size) { "" }
}
