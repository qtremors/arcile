package dev.qtremors.arcile.feature.videoplayer

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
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
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.ClosedCaptionOff
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.storage.domain.FileModel
import dev.qtremors.arcile.core.storage.domain.SensitiveThumbnailRequest
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.SplitButtonGroup
import dev.qtremors.arcile.core.ui.ToolbarAction
import dev.qtremors.arcile.core.ui.image.ThumbnailKey
import dev.qtremors.arcile.core.ui.image.buildThumbnailImageRequest
import dev.qtremors.arcile.core.ui.rememberArcileHaptics
import dev.qtremors.arcile.core.ui.withTapHaptic
import kotlinx.coroutines.launch
import dev.qtremors.arcile.core.ui.viewer.ViewerFileAction
import dev.qtremors.arcile.core.ui.viewer.ViewerOverflowExtraAction
import dev.qtremors.arcile.core.ui.viewer.ViewerOverflowMenu
import dev.qtremors.arcile.core.ui.theme.ArcileMotion
import androidx.compose.material3.IconButtonDefaults

internal data class VideoViewerChromeActions(
    val onPageSelected: suspend (Int) -> Unit,
    val onToggleFavorite: (String) -> Unit,
    val onDelete: (String) -> Unit,
    val onToggleSelection: (String) -> Unit,
    val onShowMetadata: (String) -> Unit,
    val onOpenWith: (FileModel) -> Unit,
    val onShare: (FileModel) -> Unit,
    val onPlayPauseToggle: () -> Unit,
    val onSeek: (Long) -> Unit,
    val onScrubStateChange: (Boolean) -> Unit,
    val onResizeModeToggle: () -> Unit,
    val onToggleThumbnails: () -> Unit = {},
    val onToggleSubtitles: () -> Unit = {}
)

private val LandscapeThumbnailStripWidth = 56.dp
private val LandscapeChromeEndPadding = 80.dp

@Composable
internal fun VideoViewerTopChrome(
    visible: Boolean,
    currentFile: FileModel?,
    positionText: String,
    dateText: String,
    resolutionText: String,
    sizeText: String,
    marqueeEnabled: Boolean,
    showThumbnails: Boolean,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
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
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.End))
                .padding(
                    start = 16.dp,
                    end = if (isLandscape && showThumbnails) {
                        LandscapeChromeEndPadding
                    } else {
                        16.dp
                    },
                    top = 12.dp,
                    bottom = 12.dp
                )
        ) {
            FilledIconButton(
                onClick = withTapHaptic(onNavigateBack),
                modifier = Modifier.align(Alignment.TopStart),
                shapes = IconButtonDefaults.shapes(),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = Color.Black.copy(alpha = 0.5f),
                    contentColor = Color.White
                )
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    tint = Color.White
                )
            }
            if (currentFile != null) {
                Column(
                    horizontalAlignment = Alignment.Start,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(start = 56.dp, end = 4.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.Black.copy(alpha = 0.5f))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    val titleText = currentFile.name
                    Text(
                        text = if (titleText.isBlank()) positionText else "$positionText • $titleText",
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
                                .joinToString(" • "),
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

// ──────────────────────────────────────────────────────────────
// Bottom Chrome – matches ImageViewerBottomChrome layout:
// thumbnail carousel + seek bar + SplitButtonGroup + overflow
// ──────────────────────────────────────────────────────────────
@Composable
internal fun VideoViewerBottomChrome(
    visible: Boolean,
    files: List<FileModel>,
    currentPage: Int,
    currentFile: FileModel?,
    favoriteFiles: Set<String>,
    selectedFiles: Set<String>,
    selectionModeEnabled: Boolean,
    readOnly: Boolean,
    isPlaying: Boolean,
    playbackPosition: Long,
    playbackDuration: Long,
    canOpenWith: Boolean,
    canShare: Boolean,
    viewerActions: Set<ViewerFileAction>,
    onViewerAction: (ViewerFileAction) -> Unit,
    resizeModeIndex: Int,
    actions: VideoViewerChromeActions,
    modifier: Modifier = Modifier,
    showThumbnails: Boolean = true,
    thumbnailData: ((FileModel, Int) -> SensitiveThumbnailRequest?)? = null,
    canShowMetadata: Boolean = !readOnly,
    subtitles: VideoSubtitleTracks = VideoSubtitleTracks.None,
    onMenuExpandedChange: (Boolean) -> Unit = {}
) {
    val coroutineScope = rememberCoroutineScope()
    val haptics = rememberArcileHaptics()
    val context = LocalContext.current
    val windowSize = LocalWindowInfo.current.containerSize
    val isLandscape = windowSize.width > windowSize.height
    val thumbnailEntries = remember(context, files, showThumbnails, thumbnailData) {
        if (!showThumbnails) return@remember emptyMap()
        buildMap {
            for (file in files) {
                val data: Any
                val cacheKey: String
                if (thumbnailData == null) {
                    val key = ThumbnailKey.from(file)
                    data = key
                    cacheKey = key.variantKey(VIDEO_STRIP_THUMBNAIL_SIZE_PX).cacheKey
                } else {
                    val request = thumbnailData(file, VIDEO_STRIP_THUMBNAIL_SIZE_PX) ?: continue
                    data = request
                    cacheKey = request.memoryCacheKey
                }
                put(
                    file.reference,
                    VideoStripThumbnailEntry(
                        cacheKey = cacheKey,
                        request = buildThumbnailImageRequest(
                            context = context,
                            data = data,
                            cacheKey = cacheKey,
                            sizePx = VIDEO_STRIP_THUMBNAIL_SIZE_PX,
                            useMemoryCachePlaceholder = true
                        )
                    )
                )
            }
        }
    }
    val thumbnailPainterCache = remember(thumbnailData) { VideoStripLoadedValueCache<Painter>() }
    val thumbnailListState = rememberLazyListState()
    var previousThumbnailPage by remember(files) { mutableStateOf<Int?>(null) }
    var thumbnailStripWasVisible by remember { mutableStateOf(false) }

    LaunchedEffect(visible, showThumbnails, currentPage, files) {
        if (!visible || !showThumbnails) {
            thumbnailStripWasVisible = false
            return@LaunchedEffect
        }
        if (files.isNotEmpty() && currentPage in files.indices) {
            val scrollAction = if (thumbnailStripWasVisible) {
                viewerThumbnailScrollAction(previousThumbnailPage, currentPage)
            } else {
                ViewerThumbnailScrollAction.Jump
            }
            when (scrollAction) {
                ViewerThumbnailScrollAction.Jump -> thumbnailListState.scrollToItem(currentPage)
                ViewerThumbnailScrollAction.Animate -> thumbnailListState.animateScrollToItem(currentPage)
                ViewerThumbnailScrollAction.None -> Unit
            }
            previousThumbnailPage = currentPage
            thumbnailStripWasVisible = true
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = ArcileMotion.spring(stiffness = Spring.StiffnessLow)),
        exit = fadeOut(animationSpec = ArcileMotion.spring(stiffness = Spring.StiffnessLow)),
        modifier = if (isLandscape) modifier.fillMaxSize() else modifier.fillMaxWidth()
    ) {
        Box(
            modifier = if (isLandscape) Modifier.fillMaxSize() else Modifier.fillMaxWidth()
        ) {
        if (isLandscape && showThumbnails) {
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
                    state = thumbnailListState,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.5f)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                    contentPadding = PaddingValues(vertical = thumbnailSidePadding)
                ) {
                    itemsIndexed(files, key = { _, file -> file.reference }) { index, file ->
                        VideoViewerStripThumbnail(
                            file = file,
                            selected = currentPage == index,
                            entry = thumbnailEntries[file.reference],
                            painterCache = thumbnailPainterCache,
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
                    if (isLandscape && showThumbnails) {
                        Modifier
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.End))
                            .padding(end = LandscapeChromeEndPadding)
                    } else {
                        Modifier
                    }
                )
        ) {
            // 1. Thumbnail carousel – identical to image viewer
            if (showThumbnails && !isLandscape) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.5f))
                        .padding(vertical = 8.dp)
                ) {
                    val thumbnailWidth = 28.dp
                    val thumbnailSidePadding = ((maxWidth - thumbnailWidth) / 2).coerceAtLeast(16.dp)
                    LazyRow(
                        state = thumbnailListState,
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                        contentPadding = PaddingValues(horizontal = thumbnailSidePadding)
                    ) {
                        itemsIndexed(
                            items = files,
                            key = { _, file -> file.reference }
                        ) { index, file ->
                            VideoViewerStripThumbnail(
                                file = file,
                                selected = currentPage == index,
                                entry = thumbnailEntries[file.reference],
                                painterCache = thumbnailPainterCache,
                                onClick = { coroutineScope.launch { actions.onPageSelected(index) } }
                            )
                        }
                    }
                }
            }

            // 2. Playback seek bar (video-specific addition)
            if (currentFile != null) {
                var isSeeking by remember(currentFile.reference) { mutableStateOf(false) }
                var sliderValue by remember(currentFile.reference) { mutableFloatStateOf(0f) }
                var showRemainingTime by remember(currentFile.reference) { mutableStateOf(false) }
                val seekState = videoSeekState(playbackPosition, playbackDuration)

                DisposableEffect(currentFile.reference, actions) {
                    onDispose { actions.onScrubStateChange(false) }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val displayedPosition = if (isSeeking) {
                        videoScrubTargetPosition(sliderValue, playbackDuration)
                    } else {
                        playbackPosition
                    }
                    val currentText = formatPlaybackTime(displayedPosition)
                    val totalText = videoPlaybackEndTimeText(
                        position = displayedPosition,
                        duration = playbackDuration,
                        showRemaining = showRemainingTime
                    )
                    val timerToggleDescription = stringResource(
                        if (showRemainingTime) {
                            R.string.video_player_show_total_time
                        } else {
                            R.string.video_player_show_remaining_time
                        }
                    )

                    Text(
                        text = currentText,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )

                    FastVideoScrubSlider(
                        value = if (isSeeking) sliderValue else seekState.progress,
                        enabled = seekState.canSeek,
                        onScrubStart = {
                            isSeeking = true
                            actions.onScrubStateChange(true)
                        },
                        onScrub = { progress ->
                            sliderValue = progress
                            actions.onSeek(videoScrubTargetPosition(progress, playbackDuration))
                        },
                        onScrubEnd = { progress ->
                            sliderValue = progress
                            val targetPosition = videoScrubTargetPosition(progress, playbackDuration)
                            actions.onSeek(targetPosition)
                            isSeeking = false
                            actions.onScrubStateChange(false)
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color.White,
                            inactiveTrackColor = Color.White.copy(alpha = 0.24f),
                            disabledThumbColor = Color.White,
                            disabledActiveTrackColor = Color.White,
                            disabledInactiveTrackColor = Color.White.copy(alpha = 0.24f)
                        ),
                        modifier = Modifier.weight(1f)
                    )

                    TextButton(
                        onClick = withTapHaptic { showRemainingTime = !showRemainingTime },
                        enabled = seekState.canSeek,
                        shapes = ButtonDefaults.shapes(),
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = Color.White.copy(alpha = 0.85f),
                            disabledContentColor = Color.White.copy(alpha = 0.85f)
                        ),
                        contentPadding = PaddingValues(horizontal = 6.dp),
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .semantics { contentDescription = timerToggleDescription }
                    ) {
                        Text(
                            text = totalText,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            // 3. Action buttons row – matches image viewer layout:
            //    SplitButtonGroup (left) + overflow CircleShape button (right)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val isFavorite = currentFile != null && currentFile.reference in favoriteFiles
                val favoriteDescription = stringResource(R.string.action_favorite)
                val deleteDescription = stringResource(R.string.action_delete_selected)
                val isSelected = currentFile != null && currentFile.reference in selectedFiles
                val selectionDescription = stringResource(
                    if (isSelected) R.string.deselect_video else R.string.select_video
                )
                val deleteTint = MaterialTheme.colorScheme.error
                val playDescription = stringResource(R.string.video_player_play)
                val pauseDescription = stringResource(R.string.video_player_pause)
                val resizeDescription = stringResource(
                    when (resizeModeIndex) {
                        0 -> R.string.video_player_resize_fit
                        1 -> R.string.video_player_resize_zoom
                        else -> R.string.video_player_resize_fill
                    }
                )
                val nextResizeDescription = stringResource(
                    when (nextVideoResizeModeIndex(resizeModeIndex)) {
                        0 -> R.string.video_player_resize_fit
                        1 -> R.string.video_player_resize_zoom
                        else -> R.string.video_player_resize_fill
                    }
                )
                val toolbarActions = remember(
                    currentFile,
                    isFavorite,
                    favoriteDescription,
                    deleteDescription,
                    isSelected,
                    selectionDescription,
                    selectionModeEnabled,
                    readOnly,
                    deleteTint,
                    isPlaying,
                    playDescription,
                    pauseDescription,
                    resizeDescription,
                    nextResizeDescription,
                    context,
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
                        // Play/Pause action in the split button group
                        add(
                            ToolbarAction(
                                icon = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) pauseDescription else playDescription,
                                tint = Color.White,
                                onClick = {
                                    haptics.selectionChanged()
                                    actions.onPlayPauseToggle()
                                }
                            )
                        )
                        // Fit/Resize screen action in main buttons
                        add(
                            ToolbarAction(
                                icon = Icons.Default.AspectRatio,
                                contentDescription = resizeDescription,
                                tint = Color.White,
                                onClick = {
                                    haptics.selectionChanged()
                                    actions.onResizeModeToggle()
                                    Toast.makeText(
                                        context,
                                        nextResizeDescription,
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            )
                        )
                        if (!readOnly) {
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
                        if (!readOnly) {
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
                    onExpandedChange = onMenuExpandedChange,
                    onShowMetadata = if (canShowMetadata && currentFile != null) {
                        { actions.onShowMetadata(currentFile.reference) }
                    } else {
                        null
                    },
                    extraActions = listOfNotNull(
                        ViewerOverflowExtraAction(
                            label = stringResource(
                                if (subtitles.enabled) {
                                    R.string.video_player_hide_subtitles
                                } else {
                                    R.string.video_player_show_subtitles
                                }
                            ),
                            icon = if (subtitles.enabled) Icons.Default.ClosedCaptionOff else Icons.Default.ClosedCaption,
                            onClick = actions.onToggleSubtitles
                        ).takeIf { subtitles.available },
                        ViewerOverflowExtraAction(
                            label = stringResource(
                                if (showThumbnails) {
                                    R.string.video_player_hide_thumbnails
                                } else {
                                    R.string.video_player_show_thumbnails
                                }
                            ),
                            icon = Icons.Default.VideoLibrary,
                            onClick = actions.onToggleThumbnails
                        )
                    )
                )
            }
        }
        }
    }
}
