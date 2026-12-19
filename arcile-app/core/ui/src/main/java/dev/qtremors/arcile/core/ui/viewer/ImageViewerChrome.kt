package dev.qtremors.arcile.core.ui.viewer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.compose.material.icons.filled.Image
import androidx.compose.foundation.layout.size
import coil3.compose.AsyncImage
import coil3.request.crossfade
import coil3.request.ImageRequest
import dev.qtremors.arcile.core.storage.domain.FileModel
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.SplitButtonGroup
import dev.qtremors.arcile.core.ui.ToolbarAction
import dev.qtremors.arcile.core.ui.rememberArcileHaptics
import dev.qtremors.arcile.core.ui.theme.arcileCombinedClickable
import kotlinx.coroutines.launch
import dev.qtremors.arcile.core.ui.viewer.ViewerFileAction
import dev.qtremors.arcile.core.ui.viewer.ViewerOverflowMenu
import dev.qtremors.arcile.core.ui.image.buildThumbnailImageRequest
import dev.qtremors.arcile.core.ui.theme.ArcileMotion

data class ImageViewerChromeActions(
    val onPageSelected: suspend (Int) -> Unit,
    val onToggleFavorite: (String) -> Unit,
    val onRotate: (String) -> Unit,
    val onDelete: (String) -> Unit,
    val onToggleSelection: (String) -> Unit,
    val onShowMetadata: (String) -> Unit
)

private val LandscapeThumbnailStripWidth = 56.dp
private val LandscapeChromeEndPadding = 80.dp

@Composable
fun ImageViewerTopChrome(
    visible: Boolean,
    currentFile: FileModel?,
    positionText: String,
    dateText: String,
    resolutionText: String,
    sizeText: String,
    marqueeEnabled: Boolean,
    modifier: Modifier = Modifier,
    /** In landscape, leaves room at the end for a thumbnail strip down the side. */
    reserveStripSpace: Boolean = true,
    onBack: (() -> Unit)? = null
) {
    val haptics = rememberArcileHaptics()
    val windowSize = LocalWindowInfo.current.containerSize
    val isLandscape = windowSize.width > windowSize.height
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = ArcileMotion.spring(stiffness = Spring.StiffnessLow)),
        exit = fadeOut(animationSpec = ArcileMotion.spring(stiffness = Spring.StiffnessLow)),
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                // Safe drawing, not the status bar, so a viewer that keeps the bars hidden still
                // clears the camera cutout.
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.End))
                .padding(
                    start = 16.dp,
                    end = if (isLandscape && reserveStripSpace) LandscapeChromeEndPadding else 16.dp,
                    top = 12.dp,
                    bottom = 12.dp
                )
        ) {
            if (currentFile != null) {
                // Back sits inside the header pill; the video player shares this header.
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 4.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.Black.copy(alpha = 0.5f))
                        .padding(start = if (onBack != null) 4.dp else 16.dp, end = 16.dp, top = if (onBack != null) 0.dp else 8.dp, bottom = if (onBack != null) 0.dp else 8.dp)
                ) {
                if (onBack != null) {
                    IconButton(
                        onClick = {
                            haptics.selectionChanged()
                            onBack()
                        },
                        shapes = IconButtonDefaults.shapes()
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back), tint = Color.White)
                    }
                }
                Column(
                    horizontalAlignment = Alignment.Start,
                    modifier = Modifier.weight(1f)
                ) {
                    val titleText = currentFile.name
                    Text(
                        text = if (titleText.isBlank()) positionText else "$positionText \u2022 $titleText",
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = if (marqueeEnabled) TextOverflow.Clip else TextOverflow.Ellipsis,
                        modifier = if (marqueeEnabled) Modifier.basicMarquee() else Modifier
                    )
                    if (dateText.isNotEmpty() || resolutionText.isNotEmpty() || sizeText.isNotEmpty()) {
                        Text(
                            text = listOf(resolutionText, sizeText, dateText)
                                .filter { it.isNotBlank() }
                                .joinToString(" \u2022 "),
                            color = Color.White.copy(alpha = 0.7f),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = if (marqueeEnabled) TextOverflow.Clip else TextOverflow.Ellipsis,
                            modifier = if (marqueeEnabled) Modifier.basicMarquee() else Modifier
                        )
                    }
                }
                }
            }
        }
    }
}

@Composable
fun ImageViewerBottomChrome(
    visible: Boolean,
    files: List<FileModel>,
    currentPage: Int,
    currentFile: FileModel?,
    favoriteFiles: Set<String>,
    selectedFiles: Set<String>,
    selectionModeEnabled: Boolean,
    readOnly: Boolean,
    viewerActions: Set<ViewerFileAction>,
    onViewerAction: (ViewerFileAction) -> Unit,
    actions: ImageViewerChromeActions,
    modifier: Modifier = Modifier,
    showFavorite: Boolean = !readOnly,
    showDelete: Boolean = !readOnly,
    thumbnailData: ((FileModel, Int) -> Any?)? = null
) {
    val coroutineScope = rememberCoroutineScope()
    val haptics = rememberArcileHaptics()
    val windowSize = LocalWindowInfo.current.containerSize
    val isLandscape = windowSize.width > windowSize.height

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = ArcileMotion.spring(stiffness = Spring.StiffnessLow)),
        exit = fadeOut(animationSpec = ArcileMotion.spring(stiffness = Spring.StiffnessLow)),
        modifier = if (isLandscape) modifier.fillMaxSize() else modifier.fillMaxWidth()
    ) {
        Box(
            modifier = if (isLandscape) Modifier.fillMaxSize() else Modifier.fillMaxWidth()
        ) {
        val lazyListState = rememberLazyListState()
        var previousThumbnailPage by remember(files) { mutableStateOf<Int?>(null) }
        LaunchedEffect(currentPage) {
            if (files.isNotEmpty() && currentPage in files.indices) {
                when (viewerThumbnailScrollAction(previousThumbnailPage, currentPage)) {
                    ViewerThumbnailScrollAction.Jump -> lazyListState.scrollToItem(currentPage)
                    ViewerThumbnailScrollAction.Animate -> lazyListState.animateScrollToItem(currentPage)
                    ViewerThumbnailScrollAction.None -> Unit
                }
                previousThumbnailPage = currentPage
            }
        }
        if (isLandscape) {
            BoxWithConstraints(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.End))
                    .padding(end = 12.dp)
                    .width(LandscapeThumbnailStripWidth)
            ) {
                val thumbnailSidePadding = ((maxHeight - 54.dp) / 2).coerceAtLeast(16.dp)
                LazyColumn(
                    state = lazyListState,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.5f)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                    contentPadding = PaddingValues(vertical = thumbnailSidePadding)
                ) {
                    itemsIndexed(files, key = { _, file -> file.reference }) { index, file ->
                        ImageViewerStripThumbnail(
                            file = file,
                            selected = currentPage == index,
                            thumbnailData = thumbnailData,
                            onClick = { coroutineScope.launch { actions.onPageSelected(index) } }
                        )
                    }
                }
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .then(
                    if (isLandscape) {
                        Modifier
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.End))
                            .padding(end = LandscapeChromeEndPadding)
                    } else {
                        Modifier
                    }
                )
        ) {
            if (!isLandscape) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .padding(vertical = 8.dp)
            ) {
                val thumbnailWidth = 28.dp
                val thumbnailSidePadding = ((maxWidth - thumbnailWidth) / 2).coerceAtLeast(16.dp)
                LazyRow(
                    state = lazyListState,
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                    contentPadding = PaddingValues(horizontal = thumbnailSidePadding)
                ) {
                    itemsIndexed(
                        items = files,
                        key = { _, file -> file.reference }
                    ) { index, file ->
                        ImageViewerStripThumbnail(
                            file = file,
                            selected = currentPage == index,
                            thumbnailData = thumbnailData,
                            onClick = { coroutineScope.launch { actions.onPageSelected(index) } }
                        )
                    }
                }
            }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val isFavorite = currentFile != null && currentFile.reference in favoriteFiles
                val favoriteDescription = stringResource(R.string.action_favorite)
                val rotateDescription = stringResource(R.string.action_rotate)
                val deleteDescription = stringResource(R.string.action_delete_selected)
                val isSelected = currentFile != null && currentFile.reference in selectedFiles
                val selectionDescription = stringResource(
                    if (isSelected) R.string.deselect_image else R.string.select_image
                )
                val deleteTint = MaterialTheme.colorScheme.error
                val toolbarActions = remember(
                    currentFile,
                    isFavorite,
                    favoriteDescription,
                    rotateDescription,
                    deleteDescription,
                    isSelected,
                    selectionDescription,
                    selectionModeEnabled,
                    showFavorite,
                    showDelete,
                    deleteTint,
                    actions
                ) {
                    buildList {
                        if (selectionModeEnabled) {
                            add(
                                ToolbarAction(
                                    icon = if (isSelected) {
                                        Icons.Default.CheckCircle
                                    } else {
                                        Icons.Default.RadioButtonUnchecked
                                    },
                                    contentDescription = selectionDescription,
                                    tint = Color.White,
                                    onClick = {
                                        currentFile?.let {
                                            haptics.selectionChanged()
                                            actions.onToggleSelection(it.reference)
                                        }
                                    }
                                )
                            )
                        }
                        if (showFavorite) {
                            add(
                                ToolbarAction(
                                    icon = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = favoriteDescription,
                                    tint = if (isFavorite) Color.Red else Color.White,
                                    onClick = {
                                        currentFile?.let {
                                            haptics.selectionChanged()
                                            actions.onToggleFavorite(it.reference)
                                        }
                                    }
                                )
                            )
                        }
                        add(
                            ToolbarAction(
                                icon = Icons.AutoMirrored.Filled.RotateRight,
                                contentDescription = rotateDescription,
                                tint = Color.White,
                                onClick = {
                                    currentFile?.let {
                                        haptics.selectionChanged()
                                        actions.onRotate(it.reference)
                                    }
                                }
                            )
                        )
                        if (showDelete) {
                            add(
                                ToolbarAction(
                                    icon = Icons.Default.Delete,
                                    contentDescription = deleteDescription,
                                    tint = deleteTint,
                                    onClick = {
                                        currentFile?.let {
                                            haptics.selectionStart()
                                            actions.onDelete(it.reference)
                                        }
                                    }
                                )
                            )
                        }
                    }
                }

                SplitButtonGroup(
                    actions = toolbarActions,
                    containerColor = Color.Black.copy(alpha = 0.5f),
                    contentColor = Color.White,
                    height = 48.dp,
                    minWidth = 48.dp,
                    iconSize = 24.dp
                )

                ViewerOverflowMenu(
                    currentFile = currentFile,
                    allowedActions = viewerActions,
                    onAction = onViewerAction,
                    deleteInMenu = !showDelete,
                    onShowMetadata = if (!readOnly && currentFile != null) {
                        { actions.onShowMetadata(currentFile.reference) }
                    } else {
                        null
                    }
                )
            }
        }
        }
    }
}

@Composable
private fun ImageViewerStripThumbnail(
    file: FileModel,
    selected: Boolean,
    thumbnailData: ((FileModel, Int) -> Any?)?,
    onClick: () -> Unit
) {
    // The current thumbnail rounds out as it grows, instead of lifting on a shadow.
    val animCorner by animateDpAsState(
        targetValue = if (selected) 12.dp else 6.dp,
        animationSpec = ArcileMotion.spatialSpring(),
        label = "thumbnailCorner"
    )
    val thumbnailShape = RoundedCornerShape(animCorner)
    val animScale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.82f,
        animationSpec = ArcileMotion.spatialSpring(),
        label = "thumbnailScale"
    )
    Box(
        modifier = Modifier
            .width(36.dp)
            .height(54.dp)
            .zIndex(if (selected) 1f else 0f)
            .graphicsLayer {
                scaleX = animScale
                scaleY = animScale
            }
            .clip(thumbnailShape)
            // A faint tile, so an image the decoder can't read still shows as a strip item.
            .background(Color.White.copy(alpha = 0.12f))
            .border(
                width = if (selected) 2.dp else 0.dp,
                color = if (selected) Color.White else Color.Transparent,
                shape = thumbnailShape
            )
            .arcileCombinedClickable(onClick = onClick)
    ) {
        val context = LocalContext.current
        val sizePx = with(androidx.compose.ui.platform.LocalDensity.current) { 54.dp.roundToPx() }
        val model = if (thumbnailData != null) {
            buildThumbnailImageRequest(context, thumbnailData(file, sizePx), file.reference, sizePx)
        } else {
            ImageRequest.Builder(context)
                .data(file.reference)
                .crossfade(false)
                .build()
        }
        var failed by remember(file.reference) { mutableStateOf(false) }
        AsyncImage(
            model = model,
            contentDescription = file.name,
            contentScale = ContentScale.Crop,
            onError = { failed = true },
            modifier = Modifier.fillMaxSize()
        )
        if (failed) {
            // The same image icon the file list shows for a file that can't be read.
            Icon(
                imageVector = Icons.Default.Image,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.7f),
                modifier = Modifier.align(Alignment.Center).size(18.dp)
            )
        }
    }
}

enum class ViewerThumbnailScrollAction {
    None,
    Jump,
    Animate
}

fun viewerThumbnailScrollAction(
    previousIndex: Int?,
    targetIndex: Int,
    maxAnimatedDistance: Int = 12
): ViewerThumbnailScrollAction {
    if (targetIndex < 0) return ViewerThumbnailScrollAction.None
    val previous = previousIndex ?: return ViewerThumbnailScrollAction.Jump
    if (previous == targetIndex) return ViewerThumbnailScrollAction.None
    return if (kotlin.math.abs(targetIndex - previous) <= maxAnimatedDistance) {
        ViewerThumbnailScrollAction.Animate
    } else {
        ViewerThumbnailScrollAction.Jump
    }
}
