package dev.qtremors.arcile.feature.trash.ui

import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.PaddingValues
import dev.qtremors.arcile.core.ui.readableHorizontalInset
import dev.qtremors.arcile.core.ui.ArcileAdaptiveContainer
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import dev.qtremors.arcile.core.presentation.formatFileSize
import dev.qtremors.arcile.core.storage.domain.FileModel
import dev.qtremors.arcile.core.storage.domain.StorageKind
import dev.qtremors.arcile.core.storage.domain.TrashMetadata
import dev.qtremors.arcile.core.storage.domain.TrashRestoreStatus
import dev.qtremors.arcile.core.storage.domain.storageParentPath
import dev.qtremors.arcile.core.storage.domain.storagePathWithinVolume
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.getFileIconVector
import dev.qtremors.arcile.core.ui.image.ThumbnailKey
import dev.qtremors.arcile.core.ui.image.ThumbnailTargetSize
import dev.qtremors.arcile.core.ui.image.ThumbnailType
import dev.qtremors.arcile.core.ui.image.buildThumbnailImageRequest
import dev.qtremors.arcile.core.ui.rememberArcileHaptics
import dev.qtremors.arcile.core.ui.theme.expressiveSegmentedShapes
import java.util.Calendar
import java.util.Date

@Composable
internal fun TrashList(
    files: List<TrashMetadata>,
    selectedFiles: Set<String>,
    onToggleSelection: (String) -> Unit,
    onOpenFile: (FileModel) -> Unit,
    onRequestRestore: (String) -> Unit,
    contentPadding: androidx.compose.foundation.layout.PaddingValues = androidx.compose.foundation.layout.PaddingValues(0.dp),
    /** Day headers only make sense when the list is in deletion order. */
    groupByDate: Boolean = true
) {
    val formatter = dev.qtremors.arcile.core.ui.rememberDateTimeFormatter()
    val todayLabel = stringResource(R.string.today)
    val yesterdayLabel = stringResource(R.string.yesterday)
    val olderLabel = stringResource(R.string.older)

    val layoutDirection = LocalLayoutDirection.current
    ArcileAdaptiveContainer { containerWidth ->
    // Centered on large screens so rows stay readable instead of stretching edge to edge.
    val inset = readableHorizontalInset(containerWidth, 0.dp)
    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            start = contentPadding.calculateStartPadding(layoutDirection) + inset,
            // Without day headers, the header's top gap keeps the first row off the filter chips.
            top = contentPadding.calculateTopPadding() + if (groupByDate) 0.dp else 12.dp,
            end = contentPadding.calculateEndPadding(layoutDirection) + inset,
            bottom = contentPadding.calculateBottomPadding()
        ),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
    ) {
        val groups = if (groupByDate) groupedTrash(files, todayLabel, yesterdayLabel, olderLabel) else listOf(null to files)
        groups.forEach { (label, groupItems) ->
            if (label != null) item(key = "trash_header_$label") {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 6.dp)
                )
            }
            itemsIndexed(
                items = groupItems,
                key = { _, item -> item.id },
                contentType = { _, item -> if (item.fileModel.isDirectory) "trash_directory" else "trash_file" }
            ) { index, trashItem ->
                TrashRow(
                    trashItem = trashItem,
                    isSelected = selectedFiles.contains(trashItem.id),
                    isSelectionMode = selectedFiles.isNotEmpty(),
                    formatter = formatter,
                    onToggleSelection = onToggleSelection,
                    onOpenFile = onOpenFile,
                    onRequestRestore = onRequestRestore,
                    index = index,
                    count = groupItems.size,
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .animateItem()
                )
            }
        }
    }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TrashRow(
    trashItem: TrashMetadata,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    formatter: java.text.DateFormat,
    onToggleSelection: (String) -> Unit,
    onOpenFile: (FileModel) -> Unit,
    onRequestRestore: (String) -> Unit,
    index: Int,
    count: Int,
    modifier: Modifier = Modifier
) {
    val haptics = rememberArcileHaptics()
    SegmentedListItem(
        selected = isSelected,
        onClick = {
            haptics.selectionChanged()
            onToggleSelection(trashItem.id)
        },
        onLongClick = {
            if (isSelectionMode) haptics.selectionChanged() else haptics.selectionStart()
            onToggleSelection(trashItem.id)
        },
        shapes = expressiveSegmentedShapes(index, count),
        // Three lines cross the list item's top-align breakpoint; centered, nothing sits high with a gap below.
        verticalAlignment = Alignment.CenterVertically,
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            selectedSupportingContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            selectedTrailingContentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        modifier = modifier.fillMaxWidth(),
        leadingContent = {
            TrashPreview(
                file = trashItem.fileModel,
                onClick = {
                    if (isSelectionMode || trashItem.fileModel.isDirectory) {
                        onToggleSelection(trashItem.id)
                    } else {
                        onOpenFile(trashItem.fileModel)
                    }
                }
            )
        },
        content = {
            Text(
                text = trashItem.fileModel.name,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleMedium
            )
        },
        supportingContent = {
            Column {
                Text(
                    text = trashItem.originalLocationLabel(),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${stringResource(R.string.deleted_at, formatter.format(Date(trashItem.deletionTime)))} • ${formatFileSize(LocalContext.current, trashItem.fileModel.size)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f) else MaterialTheme.colorScheme.secondary
                )
            }
        },
        trailingContent = {
            IconButton(onClick = { onRequestRestore(trashItem.id) }, shapes = IconButtonDefaults.shapes()) {
                Icon(
                    imageVector = Icons.Default.Restore,
                    contentDescription = stringResource(
                        R.string.trash_restore_item_action,
                        trashItem.fileModel.name
                    ),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    )
}

/** "Internal Storage • ArcileTest/Ops": the volume is named, so the folder is shown below it, not as a full path. */
@Composable
internal fun TrashMetadata.originalLocationLabel(): String {
    // Only OnlyFiles adds items without a path; unreadable records are recovered items instead.
    if (originalPath.isBlank()) return stringResource(
        if (restoreStatus == TrashRestoreStatus.RECOVERED_ITEM) R.string.trash_filter_recovered
        else R.string.trash_original_vault
    )
    val volume = when (sourceStorageKind) {
        StorageKind.INTERNAL -> stringResource(R.string.internal_storage)
        StorageKind.SD_CARD -> stringResource(R.string.sd_card)
        StorageKind.EXTERNAL_UNCLASSIFIED -> stringResource(R.string.external_unclassified)
        else -> stringResource(R.string.otg_usb)
    }
    val folder = storageParentPath(originalPath)?.let(::storagePathWithinVolume)
    return if (folder.isNullOrEmpty()) volume else stringResource(R.string.trash_original_location, volume, folder)
}

@Composable
private fun TrashPreview(
    file: FileModel,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val thumbnailKey = remember(file) { ThumbnailKey.from(file) }
    val targetSizePx = remember(density) {
        ThumbnailTargetSize.fromBounds(with(density) { TrashPreviewSize.roundToPx() })
    }
    val thumbnailRequestData: Any = when (thumbnailKey.type) {
        ThumbnailType.Image -> thumbnailKey.contentUri ?: thumbnailKey.file
        ThumbnailType.Video,
        ThumbnailType.Audio,
        ThumbnailType.Pdf,
        ThumbnailType.Apk -> thumbnailKey
        ThumbnailType.Unsupported -> thumbnailKey.file
    }
    val thumbnailRequest = remember(context, thumbnailRequestData, thumbnailKey, targetSizePx) {
        buildThumbnailImageRequest(
            context = context,
            data = thumbnailRequestData,
            cacheKey = thumbnailKey.variantKey(targetSizePx).cacheKey,
            sizePx = targetSizePx
        )
    }
    val previewDescription = stringResource(R.string.trash_open_preview, file.name)
    val previewModifier = Modifier
        .size(TrashPreviewSize)
        .clip(MaterialTheme.shapes.medium)
        .clickable(
            onClickLabel = previewDescription,
            onClick = onClick
        )
        .semantics { contentDescription = previewDescription }

    if (!file.isDirectory && thumbnailKey.type != ThumbnailType.Unsupported) {
        SubcomposeAsyncImage(
            model = thumbnailRequest,
            contentDescription = null,
            modifier = previewModifier,
            contentScale = ContentScale.Crop,
            loading = { TrashPreviewFallback(file) },
            error = { TrashPreviewFallback(file) }
        )
    } else {
        Box(
            modifier = previewModifier.background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            TrashPreviewFallback(file)
        }
    }
}

@Composable
private fun TrashPreviewFallback(file: FileModel) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = getFileIconVector(
                file,
                dev.qtremors.arcile.core.ui.theme.LocalSpecialFolderIconsEnabled.current
            ),
            contentDescription = null,
            tint = if (file.isDirectory) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.size(28.dp)
        )
    }
}

private fun groupedTrash(
    files: List<TrashMetadata>,
    todayLabel: String,
    yesterdayLabel: String,
    olderLabel: String
): List<Pair<String, List<TrashMetadata>>> {
    val todayStart = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val yesterdayStart = Calendar.getInstance().apply {
        timeInMillis = todayStart
        add(Calendar.DAY_OF_YEAR, -1)
    }.timeInMillis
    // Groups follow the list's own order, so oldest first puts Older on top.
    return files.groupBy {
        when {
            it.deletionTime >= todayStart -> todayLabel
            it.deletionTime >= yesterdayStart -> yesterdayLabel
            else -> olderLabel
        }
    }.toList()
}

private val TrashPreviewSize = 56.dp
