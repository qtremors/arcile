package dev.qtremors.arcile.core.ui.lists

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import dev.qtremors.arcile.core.ui.image.ThumbnailType
import dev.qtremors.arcile.core.ui.image.PdfPageThumbnailAlignment
import dev.qtremors.arcile.core.ui.image.pdfPageThumbnail
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import dev.qtremors.arcile.core.ui.theme.ArcileSurfaces

@Composable
fun FileItemRow(
    file: FileModel,
    formattedDate: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    isInSelectionMode: Boolean = false,
    onOpenDirectly: () -> Unit = {},
    onToggleSelectionDirectly: () -> Unit = {},
    presentation: FileItemPresentation = FileItemPresentation(),
    folderStats: FolderStats? = null
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val formatter = rememberDateTimeFormatter()
    val row = remember(file, formattedDate, folderStats, context) {
        file.toFileRowUiModel(
            formatter = formatter,
            folderStats = folderStats,
            thumbnailSizePx = ThumbnailTargetSize.fromBounds(128),
            context = context
        ).copy(formattedDate = formattedDate)
    }
    FileItemRow(
        row = row,
        isSelected = isSelected,
        onClick = onClick,
        onLongClick = onLongClick,
        isInSelectionMode = isInSelectionMode,
        onOpenDirectly = onOpenDirectly,
        onToggleSelectionDirectly = onToggleSelectionDirectly,
        modifier = modifier,
        presentation = presentation
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FileItemRow(
    row: FileRowUiModel,
    isSelected: Boolean,
    isHighlighted: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    isInSelectionMode: Boolean = false,
    onOpenDirectly: () -> Unit = {},
    onToggleSelectionDirectly: () -> Unit = {},
    presentation: FileItemPresentation = FileItemPresentation(),
    itemIndex: Int = 0,
    visibleRange: () -> IntRange? = NoVisibleRange,
    thumbnailPolicy: ThumbnailPolicy = remember { ThumbnailPolicy() }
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
    val animatedHorizontalPadding by animateDpAsState(
        targetValue = if (isSelected) 8.dp else 0.dp,
        animationSpec = ArcileMotion.rememberSpring(stiffness = Spring.StiffnessMediumLow),
        label = "listItemHPadding"
    )
    val animatedVerticalPadding by animateDpAsState(
        targetValue = if (isSelected) 4.dp else 0.dp,
        animationSpec = ArcileMotion.rememberSpring(stiffness = Spring.StiffnessMediumLow),
        label = "listItemVPadding"
    )
    val animatedScale by animateFloatAsState(targetValue = presentation.zoom, label = "listZoom")
    val iconSize = (48.dp * animatedScale).coerceIn(40.dp, 64.dp)
    val contentPadding = (16.dp * animatedScale).coerceIn(12.dp, 20.dp)
    val titleStyle = MaterialTheme.typography.titleMedium.scaled(animatedScale)
        .copy(fontWeight = FontWeight.Medium)
    val supportStyle = MaterialTheme.typography.bodySmall.scaled(animatedScale)
        .copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val subtitleText = presentation.subtitle(file, row)
    val details = LocalFileDetailVisibility.current
    val visibleSubtitle = presentation.subtitle(file, row, details)
    val visibleTimestamp = row.displayTimestamp(details)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val reducedMotion = LocalReducedMotionEnabled.current
    val scale by animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) 0.98f else 1f,
        animationSpec = ArcileMotion.rememberPressSpring(),
        label = "fileItemScale"
    )
    val itemShape = if (isSelected || isHighlighted) MaterialTheme.shapes.large else MaterialTheme.shapes.extraLarge
    val shouldOpenThumbnailInSelection =
        presentation.openFileFromThumbnailInSelectionMode &&
            isInSelectionMode &&
            !file.isDirectory

    Surface(
        shape = itemShape,
        color = when {
            isSelected -> MaterialTheme.colorScheme.primaryContainer
            isHighlighted -> MaterialTheme.colorScheme.secondaryContainer
            else -> Color.Transparent
        },
        modifier = modifier
            .then(
                if (isHighlighted) Modifier.testTag("highlighted_file_${file.reference}")
                else Modifier
            )
            .padding(
                horizontal = animatedHorizontalPadding.coerceAtLeast(0.dp),
                vertical = animatedVerticalPadding.coerceAtLeast(0.dp)
            )
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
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
            )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth()
                .padding(horizontal = contentPadding, vertical = contentPadding * 0.75f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FileListThumbnail(
                row = row,
                isSelected = isSelected,
                presentation = presentation,
                itemIndex = itemIndex,
                visibleRange = visibleRange,
                thumbnailPolicy = thumbnailPolicy,
                iconSize = iconSize,
                shouldOpenDirectly = shouldOpenThumbnailInSelection,
                openImageDescription = openImageDescription,
                onOpenDirectly = onOpenDirectly
            )
            if (presentation.showDetails) {
                Spacer(modifier = Modifier.width(contentPadding))
                FileRowText(
                    name = file.name,
                    subtitle = visibleSubtitle,
                    timestamp = visibleTimestamp,
                    titleStyle = titleStyle,
                    supportStyle = supportStyle,
                    nameMaxLines = if (doubleLineEnabled && !marqueeEnabled) 2 else 1,
                    marquee = marqueeEnabled,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/**
 * Lays out the name and whichever details are visible so the row stays balanced:
 * a subtitle goes under the name with the timestamp at its end; a timestamp alone sits
 * beside the name on the same centered line; with nothing visible the name is centered alone.
 */
@Composable
internal fun FileRowText(
    name: String,
    subtitle: String,
    timestamp: String,
    titleStyle: TextStyle,
    supportStyle: TextStyle,
    nameMaxLines: Int,
    marquee: Boolean,
    modifier: Modifier = Modifier
) {
    val timestampBesideName = subtitle.isEmpty() && timestamp.isNotEmpty()
    Column(modifier = modifier, verticalArrangement = Arrangement.Center) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = name,
                maxLines = nameMaxLines,
                overflow = if (marquee) TextOverflow.Clip else TextOverflow.Ellipsis,
                style = titleStyle,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f).then(if (marquee) Modifier.basicMarquee() else Modifier)
            )
            if (timestampBesideName) {
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = timestamp,
                    style = supportStyle,
                    maxLines = 1,
                    textAlign = TextAlign.End,
                    modifier = Modifier.testTag(FILE_ROW_INLINE_TIMESTAMP_TAG)
                )
            }
        }
        if (subtitle.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = subtitle,
                    style = supportStyle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (timestamp.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = timestamp,
                        style = supportStyle,
                        maxLines = 1,
                        textAlign = TextAlign.End
                    )
                }
            }
        }
    }
}

internal const val FILE_ROW_INLINE_TIMESTAMP_TAG = "file_row_inline_timestamp"

@Composable
private fun FileListThumbnail(
    row: FileRowUiModel,
    isSelected: Boolean,
    presentation: FileItemPresentation,
    itemIndex: Int,
    visibleRange: () -> IntRange?,
    thumbnailPolicy: ThumbnailPolicy,
    iconSize: androidx.compose.ui.unit.Dp,
    shouldOpenDirectly: Boolean,
    openImageDescription: String,
    onOpenDirectly: () -> Unit
) {
    val file = row.file
    val context = LocalContext.current
    Box(
        modifier = Modifier.size(iconSize)
            .background(ArcileSurfaces.placeholder, CircleShape)
            .then(
                if (shouldOpenDirectly) {
                    Modifier.semantics { contentDescription = openImageDescription }
                        .clickable(onClick = onOpenDirectly)
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        val suppliedData = presentation.thumbnailData?.invoke(file, row.thumbnailSizePx)
        val policy = if (suppliedData is dev.qtremors.arcile.core.storage.domain.SensitiveThumbnailRequest) {
            ThumbnailPolicy.Sensitive
        } else thumbnailPolicy
        val shouldLoadThumbnail = rememberShouldLoadThumbnail(
            row = row,
            viewMode = FileViewMode.LIST,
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
                ListFileIcon(file, iconSize * 0.5f)
            }
            if (row.thumbnailKey.type == ThumbnailType.Pdf) {
                if (painterState is AsyncImagePainter.State.Success) {
                    Image(
                        painter = painter,
                        contentDescription = null,
                        modifier = Modifier.pdfPageThumbnail(),
                        contentScale = ContentScale.Crop,
                        alignment = PdfPageThumbnailAlignment
                    )
                }
            } else {
                Image(
                    painter = painter,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            }
        } else {
            ListFileIcon(file, iconSize * 0.5f)
        }
        if (isSelected) FileSelectedBadge(Modifier.align(Alignment.BottomEnd))
    }
}

/** The check on a selected row's icon, shared by file rows and category rows. */
@Composable
internal fun FileSelectedBadge(modifier: Modifier = Modifier) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = modifier.size(22.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Check,
            contentDescription = stringResource(R.string.item_selected_label),
            modifier = Modifier.fillMaxSize().padding(4.dp)
        )
    }
}

@Composable
private fun ListFileIcon(file: FileModel, iconSize: androidx.compose.ui.unit.Dp) {
    val specialFolderIcons = LocalSpecialFolderIconsEnabled.current
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val folderAppIcon = if (file.isDirectory) {
            dev.qtremors.arcile.core.ui.rememberFolderAppIcon(file.name, file.reference)
        } else null

        if (folderAppIcon != null) {
            Image(
                bitmap = folderAppIcon.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize().clip(CircleShape),
                contentScale = ContentScale.Fit
            )
        } else {
            Icon(
                imageVector = getFileIconVector(file, specialFolderIcons),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}
