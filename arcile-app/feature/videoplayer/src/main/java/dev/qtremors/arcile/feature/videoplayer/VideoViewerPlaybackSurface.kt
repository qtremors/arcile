package dev.qtremors.arcile.feature.videoplayer

import dev.qtremors.arcile.core.ui.isExpandedWindow
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.AnimatedVisibility
import android.net.Uri
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import dev.qtremors.arcile.core.storage.domain.FileModel
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.dialogs.DeleteConfirmationDialog
import dev.qtremors.arcile.core.ui.metadata.MediaMetadataDetailLabels
import dev.qtremors.arcile.core.ui.metadata.MediaMetadataSections
import dev.qtremors.arcile.core.presentation.formatFileSize
import dev.qtremors.arcile.core.ui.rememberArcileHaptics
import dev.qtremors.arcile.core.ui.theme.LocalMarqueeFilenames
import dev.qtremors.arcile.core.ui.video.VideoPlaybackSession
import dev.qtremors.arcile.core.ui.viewer.ViewerActionHost
import dev.qtremors.arcile.core.ui.viewer.ViewerActionPolicy
import dev.qtremors.arcile.core.ui.viewer.ViewerFileAction
import dev.qtremors.arcile.core.ui.viewer.ViewerSourceScope
import dev.qtremors.arcile.core.ui.viewer.rememberViewerActionController
import dev.qtremors.arcile.core.ui.image.ArchiveEntryThumbnailData
import dev.qtremors.arcile.core.ui.video.VideoPlaybackItem
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import java.io.File
import kotlin.math.max
import kotlin.math.min
import androidx.compose.foundation.pager.PagerState
import dev.qtremors.arcile.core.ui.theme.ArcileMotion

/** Video details beside the player on large screens. */
private val VideoDetailsPaneWidth = 400.dp

/** Fit, Zoom and Stretch, in the fit button's order; a function, as lint only accepts Media3's opt-in there. */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
private fun videoResizeMode(index: Int): Int = when (index) {
    1 -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
    2 -> AspectRatioFrameLayout.RESIZE_MODE_FILL
    else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
}

@Composable
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
internal fun VideoViewerPlaybackSurface(
    session: VideoPlaybackSession,
    viewModel: VideoViewerViewModel,
    state: VideoViewerState,
    displayedFiles: List<FileModel>,
    displayedPaths: List<String>,
    pagerState: PagerState,
    showMetadataSheet: Boolean,
    isDeleteDialogVisible: Boolean,
    readOnly: Boolean,
    selectionModeEnabled: Boolean,
    marqueeEnabled: Boolean,
    isBackPredicting: Boolean,
    backActionAtStart: VideoViewerBackAction?,
    backProgress: Float,
    onNavigateBack: () -> Unit,
    onShareFile: (FileModel) -> Unit,
    onOpenWith: (FileModel) -> Unit
) {
    val dismissOffsetY = remember { Animatable(0f) }
    val coroutineScope = rememberCoroutineScope()
    var isDismissing by remember { mutableStateOf(false) }
    var controlsInteractionVersion by remember { mutableLongStateOf(0L) }
    var overflowMenuOpen by remember { mutableStateOf(false) }

    val dismissPlayer: () -> Unit = {
        if (!isDismissing) {
            isDismissing = true
            coroutineScope.launch {
                dismissOffsetY.animateTo(
                    targetValue = 2000f,
                    animationSpec = ArcileMotion.spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
                onNavigateBack()
            }
        }
    }

    val onDragDismiss: (Float) -> Unit = { dragAccumulator ->
        if (!isDismissing) {
            coroutineScope.launch {
                dismissOffsetY.snapTo(dragAccumulator)
            }
        }
    }

    val onDragDismissEnd: () -> Unit = {
        if (!isDismissing) {
            val currentOffset = dismissOffsetY.value
            if (currentOffset > 250f) {
                isDismissing = true
                coroutineScope.launch {
                    dismissOffsetY.animateTo(
                        targetValue = 2000f,
                        animationSpec = ArcileMotion.spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                    onNavigateBack()
                }
            } else {
                coroutineScope.launch {
                    dismissOffsetY.animateTo(
                        targetValue = 0f,
                        animationSpec = ArcileMotion.spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                }
            }
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                if (dismissOffsetY.value > 0f) {
                    translationY = dismissOffsetY.value
                    val progress = (dismissOffsetY.value / 1500f).coerceIn(0f, 1f)
                    alpha = 1f - (progress * 0.7f)
                } else if (isBackPredicting && backActionAtStart == VideoViewerBackAction.ExitViewer) {
                    val scale = 1f - (backProgress * 0.08f)
                    scaleX = scale
                    scaleY = scale
                    translationX = backProgress * 100.dp.toPx()
                    alpha = 1f - (backProgress * 0.4f)
                }
            },
        color = Color.Black
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        controlsInteractionVersion++
                    }
                }
        ) {
            val context = LocalContext.current
            val lifecycleOwner = LocalLifecycleOwner.current
            val playbackItemResolver = remember(session.items, session.files) {
                VideoPlaybackItemResolver(session)
            }
            val privateSession = session.securityScopeId != null
            val restoredPath = if (privateSession) null else rememberSaveable { mutableStateOf<String?>(null) }
            val restoredPosition = if (privateSession) null else rememberSaveable { mutableLongStateOf(0L) }
            fun playbackPositionFor(path: String?): Long {
                return if (privateSession) {
                    viewModel.protectedPlaybackPosition.takeIf { viewModel.protectedPlaybackPath == path } ?: 0L
                } else {
                    restoredPosition?.longValue?.takeIf { restoredPath?.value == path } ?: 0L
                }
            }
            val initialPlaybackPage = remember(session) {
                pagerState.currentPage.coerceIn(displayedFiles.indices)
            }
            val initialPlaybackItem = remember(
                playbackItemResolver,
                initialPlaybackPage
            ) {
                playbackItemResolver.resolve(
                    displayedFiles[initialPlaybackPage],
                    initialPlaybackPage
                )
            }
            val backgroundPlaybackAllowed = videoBackgroundPlaybackAllowed(session.securityScopeId)
            val backgroundPlayer = rememberVideoBackgroundPlayer(
                enabled = backgroundPlaybackAllowed,
                onCloseRequested = onNavigateBack
            )
            val localPlayer = remember(
                session.dataSourceFactory,
                backgroundPlaybackAllowed
            ) {
                if (backgroundPlaybackAllowed) return@remember null
                val builder = ExoPlayer.Builder(context)
                    .setAudioAttributes(videoPlaybackAudioAttributes(), true)
                    .setHandleAudioBecomingNoisy(true)
                session.dataSourceFactory?.let { dataSourceFactory ->
                    builder.setMediaSourceFactory(
                        DefaultMediaSourceFactory(context).setDataSourceFactory(dataSourceFactory)
                    )
                }
                builder.build().apply {
                    val initialPosition = playbackPositionFor(displayedPaths.getOrNull(initialPlaybackPage))
                    setMediaItem(initialPlaybackItem.mediaItem.withVideoTitle(initialPlaybackItem.title), initialPosition)
                    repeatMode = Player.REPEAT_MODE_ONE
                    playWhenReady = true
                    prepare()
                }
            }
            val player = backgroundPlayer ?: localPlayer
            var isPlaying by remember { mutableStateOf(false) }
            var playbackPosition by remember { mutableLongStateOf(0L) }
            var playbackDuration by remember { mutableLongStateOf(0L) }
            var playbackError by remember { mutableStateOf<PlaybackException?>(null) }
            var isBuffering by remember { mutableStateOf(true) }
            var playbackEnded by remember { mutableStateOf(false) }
            var renderedPath by remember(player) { mutableStateOf<String?>(null) }
            var transitionedPath by remember(player) {
                mutableStateOf(player?.currentMediaItem?.mediaId)
            }
            var isScrubbing by remember(player) { mutableStateOf(false) }
            var resumeAfterScrub by remember(player) { mutableStateOf(false) }
            VideoViewerWindowEffects(
                keepScreenOn = isPlaying || isBuffering,
                immersive = true,
                onBackgrounded = onNavigateBack.takeIf {
                    !backgroundPlaybackAllowed
                }
            )
            if (player == null) {
                LoadingIndicator(
                    color = Color.White,
                    modifier = Modifier.align(Alignment.Center)
                )
                return@Box
            }
            val playbackStateKey = session.sourceUpdates ?: session
            var resizeModeIndex by rememberSaveable(playbackStateKey) { mutableIntStateOf(0) }
            val playbackPositions = remember(playbackStateKey) { LinkedHashMap<String, Long>() }
            var loadedPath by remember(player) {
                mutableStateOf(
                    displayedPaths.getOrNull(initialPlaybackPage)
                        .takeUnless { backgroundPlaybackAllowed }
                )
            }

            LaunchedEffect(player, backgroundPlaybackAllowed, initialPlaybackItem, displayedPaths) {
                if (!backgroundPlaybackAllowed) return@LaunchedEffect
                val initialPath = displayedPaths.getOrNull(initialPlaybackPage)
                if (initialPath != null && player.currentMediaItem?.mediaId == initialPath) {
                    loadedPath = initialPath
                    return@LaunchedEffect
                }
                val initialPosition = playbackPositionFor(initialPath)
                transitionedPath = null
                player.setMediaItem(
                    initialPlaybackItem.mediaItem.withVideoTitle(initialPlaybackItem.title),
                    initialPosition
                )
                player.repeatMode = Player.REPEAT_MODE_ONE
                player.prepare()
                player.play()
                loadedPath = initialPath
            }

            val subtitleTracks = rememberVideoSubtitleTracks(player)
            DisposableEffect(player) {
                val playerListener = object : Player.Listener {
                    override fun onIsPlayingChanged(playing: Boolean) {
                        isPlaying = playing
                    }

                    override fun onPlaybackStateChanged(playbackState: Int) {
                        isBuffering = playbackState == Player.STATE_BUFFERING
                        playbackEnded = playbackState == Player.STATE_ENDED
                        playbackDuration = player.duration.takeIf { it != C.TIME_UNSET } ?: 0L
                        if (playbackState == Player.STATE_READY) playbackError = null
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        playbackError = error
                        isBuffering = false
                    }

                    override fun onPositionDiscontinuity(
                        oldPosition: Player.PositionInfo,
                        newPosition: Player.PositionInfo,
                        reason: Int
                    ) {
                        playbackPosition = player.currentPosition.coerceAtLeast(0L)
                    }

                    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                        transitionedPath = mediaItem?.mediaId
                        playbackPosition = player.currentPosition.coerceAtLeast(0L)
                        playbackDuration = player.duration.takeIf { it != C.TIME_UNSET } ?: 0L
                        playbackError = null
                    }

                    override fun onRenderedFirstFrame() {
                        renderedPath = videoRenderedPathForFirstFrame(
                            currentMediaId = player.currentMediaItem?.mediaId,
                            loadedPath = loadedPath,
                            transitionedPath = transitionedPath
                        ) ?: renderedPath
                    }
                }
                player.addListener(playerListener)
                isPlaying = player.isPlaying
                isBuffering = player.playbackState == Player.STATE_BUFFERING
                onDispose {
                    player.removeListener(playerListener)
                    if (!backgroundPlaybackAllowed) player.release()
                }
            }

            // Polls only while playing and visible; a paused video samples once, and seeks while
            // paused arrive through onPositionDiscontinuity, so a still frame never recomposes.
            LaunchedEffect(player, isPlaying) {
                lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                    while (true) {
                        playbackPosition = player.currentPosition.coerceAtLeast(0L)
                        loadedPath?.let { path ->
                            if (privateSession) {
                                viewModel.protectedPlaybackPath = path
                                viewModel.protectedPlaybackPosition = playbackPosition
                            } else {
                                restoredPath?.value = path
                                restoredPosition?.longValue = playbackPosition
                            }
                        }
                        playbackDuration = player.duration.takeIf { it != C.TIME_UNSET } ?: 0L
                        if (!isPlaying) break
                        kotlinx.coroutines.delay(500L)
                    }
                }
            }

            // Auto-hide controls after 3 seconds of playing inactivity
            LaunchedEffect(
                isPlaying,
                state.viewerUiVisible,
                showMetadataSheet,
                isDeleteDialogVisible,
                isScrubbing,
                controlsInteractionVersion,
                overflowMenuOpen
            ) {
                if (
                    isPlaying && state.viewerUiVisible && !showMetadataSheet &&
                    !isDeleteDialogVisible && !isScrubbing && !overflowMenuOpen
                ) {
                    kotlinx.coroutines.delay(3000L)
                    viewModel.setViewerUiVisible(false)
                }
            }

            // Large screens show details beside the video, which keeps playing.
            val detailsBeside = isExpandedWindow()
            val playbackObscured = (showMetadataSheet && !detailsBeside) ||
                isDeleteDialogVisible || session.sourceOverlayVisible
            var resumeAfterOverlay by remember(player) { mutableStateOf(false) }
            LaunchedEffect(playbackObscured, player) {
                if (playbackObscured) {
                    resumeAfterOverlay = player.playWhenReady
                    player.pause()
                } else if (resumeAfterOverlay) {
                    resumeAfterOverlay = false
                    player.play()
                }
            }

            LaunchedEffect(pagerState.settledPage, displayedPaths, player) {
                val targetPage = pagerState.settledPage.coerceIn(displayedFiles.indices)
                val targetPath = displayedPaths[targetPage]
                val previousPath = loadedPath
                if (previousPath != null && previousPath != targetPath) {
                    playbackPositions.putBounded(previousPath, player.currentPosition.coerceAtLeast(0L), 128)
                }
                if (videoPlaybackNeedsMediaSwitch(previousPath, targetPath)) {
                    val restoredPosition = playbackPositions[targetPath] ?: 0L
                    val targetItem = playbackItemResolver.resolve(
                        displayedFiles[targetPage],
                        targetPage
                    )
                    val shouldPlay = player.playWhenReady
                    playbackPosition = restoredPosition
                    playbackDuration = 0L
                    playbackError = null
                    playbackEnded = false
                    isBuffering = true
                    transitionedPath = null
                    player.setMediaItem(
                        targetItem.mediaItem.withVideoTitle(targetItem.title),
                        restoredPosition
                    )
                    player.prepare()
                    player.playWhenReady = shouldPlay
                    loadedPath = targetPath
                }
            }

            val settledPage = pagerState.settledPage.coerceIn(displayedFiles.indices)
            val currentFile = displayedFiles.getOrNull(settledPage)
            val currentPlaybackItem = remember(playbackItemResolver, currentFile, settledPage) {
                currentFile?.let { playbackItemResolver.resolve(it, settledPage) }
            }
            val isArchiveEntry = currentFile?.reference
                ?.startsWith(ArchiveEntryThumbnailData.VIRTUAL_PREFIX) == true
            val fallbackFileActionsAllowed = session.securityScopeId == null && !isArchiveEntry
            val sourceActionsAllowed = session.onSourceAction != null && !session.managedTrash
            val canOpenWith = currentPlaybackItem?.onOpenWith != null || fallbackFileActionsAllowed
            val canShare = currentPlaybackItem?.onShare != null || fallbackFileActionsAllowed
            val actionFile = currentFile?.let { file ->
                val capabilities = file.nodeRef.capabilities.copy(
                    canWrite = fallbackFileActionsAllowed && !readOnly,
                    canDelete = (fallbackFileActionsAllowed || sourceActionsAllowed) && file.nodeRef.capabilities.canDelete,
                    canTrash = fallbackFileActionsAllowed && file.nodeRef.capabilities.canTrash,
                    canArchive = (fallbackFileActionsAllowed || sourceActionsAllowed) && file.nodeRef.capabilities.canArchive,
                    canRename = (fallbackFileActionsAllowed && !readOnly || sourceActionsAllowed) && file.nodeRef.capabilities.canRename,
                    canCopy = (fallbackFileActionsAllowed || sourceActionsAllowed) && file.nodeRef.capabilities.canCopy,
                    canMove = (fallbackFileActionsAllowed && !readOnly || sourceActionsAllowed) && file.nodeRef.capabilities.canMove,
                    canShare = canShare,
                    canOpenWith = canOpenWith
                )
                file.copy(nodeRef = file.nodeRef.copy(capabilities = capabilities))
            }
            val viewerActionController = rememberViewerActionController(
                currentFile = actionFile,
                sourceScope = when {
                    session.securityScopeId != null -> ViewerSourceScope.Vault
                    readOnly -> ViewerSourceScope.ManagedTrash
                    isArchiveEntry -> ViewerSourceScope.ArchiveEntry
                    else -> ViewerSourceScope.Normal
                },
                onFileRenamed = viewModel::applyViewerRename,
                onFileDeleted = viewModel::applyViewerDelete
            )
            val openCurrentWith: () -> Unit = {
                currentPlaybackItem?.onOpenWith?.invoke() ?: viewerActionController.onAction(ViewerFileAction.OpenWith)
            }
            val metadataCache = remember { mutableStateMapOf<String, VideoFileMetadata>() }
            LaunchedEffect(state.isRefreshing) {
                if (state.isRefreshing) {
                    metadataCache.clear()
                }
            }
            val currentPath = currentFile?.reference
            val metadataSource = currentPlaybackItem?.readMetadata
            val canShowCurrentMetadata = !readOnly || metadataSource != null
            LaunchedEffect(currentPath, state.isRefreshing, readOnly, metadataSource) {
                val file = currentFile ?: return@LaunchedEffect
                if (canShowCurrentMetadata && !state.isRefreshing && metadataCache[file.reference] == null) {
                    val metadata = if (metadataSource != null) metadataSource()
                    else viewModel.readVideoMetadata(file.reference, file.mimeType)
                    if (metadata != null) metadataCache.putBounded(file.reference, metadata, 64)
                }
            }

            val dateText = remember(currentFile) {
                currentFile?.let { dev.qtremors.arcile.core.ui.metadata.formatViewerDateTime(it.lastModified) }.orEmpty()
            }
            val currentResolution = currentPath
                ?.let(metadataCache::get)
                ?.let { formatResolution(it.width, it.height) }
                .orEmpty()
            val currentSizeText = remember(currentFile, context) {
                currentFile?.size
                    ?.takeIf { it > 0L }
                    ?.let { formatFileSize(context, it) }
                    .orEmpty()
            }
            val positionText = viewerPositionLabel(settledPage, displayedFiles.size)
            var currentVideoZoomed by remember(currentPath) { mutableStateOf(false) }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                beyondViewportPageCount = 1,
                userScrollEnabled = !currentVideoZoomed
            ) { page ->
                val file = displayedFiles.getOrNull(page)
                if (file != null) {
                    val canShowMetadata = !readOnly || playbackItemResolver.resolve(file, page).readMetadata != null
                    val verticalPagerState = rememberPagerState(
                        initialPage = if (canShowMetadata && !detailsBeside && state.viewerMetadataPath == file.reference) 1 else 0,
                        pageCount = { if (canShowMetadata && !detailsBeside) 2 else 1 }
                    )

                    val isCurrentPage = settledPage == page
                    LaunchedEffect(showMetadataSheet, isCurrentPage, detailsBeside) {
                        if (isCurrentPage && !detailsBeside) {
                            val shouldShowMetadata = canShowMetadata && state.viewerMetadataPath == file.reference
                            if (shouldShowMetadata && verticalPagerState.currentPage == 0) {
                                verticalPagerState.animateScrollToPage(
                                    1,
                                    animationSpec = ArcileMotion.spring(stiffness = Spring.StiffnessLow)
                                )
                            } else if (!shouldShowMetadata && verticalPagerState.currentPage == 1) {
                                verticalPagerState.animateScrollToPage(
                                    0,
                                    animationSpec = ArcileMotion.spring(stiffness = Spring.StiffnessLow)
                                )
                            }
                        }
                    }

                    LaunchedEffect(verticalPagerState.currentPage, isCurrentPage, detailsBeside) {
                        if (isCurrentPage && !detailsBeside) {
                            viewModel.setViewerMetadataVisible(
                                path = file.reference,
                                visible = verticalPagerState.currentPage == 1
                            )
                        }
                    }

                    val metadataPanel: @Composable () -> Unit = {
                        VideoMetadataSheet(
                            file = file,
                            metadata = metadataCache[file.reference],
                            durationMs = if (isCurrentPage) playbackDuration else 0L,
                            showReference = session.securityScopeId == null,
                            onDismiss = { viewModel.setViewerMetadataVisible(null, visible = false) }
                        )
                    }
                    Row(modifier = Modifier.fillMaxSize()) {
                    VerticalPager(
                        state = verticalPagerState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        userScrollEnabled = canShowMetadata && verticalPagerState.currentPage == 1,
                        beyondViewportPageCount = 1,
                        flingBehavior = PagerDefaults.flingBehavior(
                            state = verticalPagerState,
                            snapPositionalThreshold = 0.15f
                        )
                    ) { vertPage ->
                        if (vertPage == 0) {
                            VideoPlayerItemView(
                                player = player,
                                file = file,
                                isPageFocused = isCurrentPage,
                                attachPlayerSurface = videoPlayerSurfaceCanAttach(
                                    isPageFocused = isCurrentPage,
                                    loadedPath = loadedPath,
                                    pagePath = file.reference
                                ),
                                isBuffering = isCurrentPage && isBuffering && !isScrubbing,
                                showPlaceholder = isCurrentPage && renderedPath != file.reference,
                                playbackError = playbackError.takeIf { isCurrentPage },
                                resizeMode = videoResizeMode(resizeModeIndex),
                                resizeModeIndex = resizeModeIndex,
                                controlsVisible = state.viewerUiVisible,
                                onTap = { viewModel.toggleViewerUi() },
                                onPlayPauseToggle = {
                                    if (player.isPlaying) {
                                        player.pause()
                                    } else {
                                        if (playbackEnded) player.seekTo(0L)
                                        player.play()
                                    }
                                },
                                onToggleMetadata = { visible ->
                                    if (visible) {
                                        if (canShowMetadata) viewModel.setViewerMetadataVisible(file.reference, visible = true)
                                    } else {
                                        if (state.viewerMetadataPath == file.reference) {
                                            viewModel.setViewerMetadataVisible(null, visible = false)
                                        } else {
                                            dismissPlayer()
                                        }
                                    }
                                },
                                onDragDismiss = onDragDismiss,
                                onDragDismissEnd = onDragDismissEnd,
                                onZoomStateChanged = { zoomed ->
                                    if (isCurrentPage) currentVideoZoomed = zoomed
                                },
                                onOpenWith = openCurrentWith.takeIf { canOpenWith }
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        if (isBackPredicting && backActionAtStart == VideoViewerBackAction.DismissMetadata) {
                                            translationY = backProgress * size.height
                                        }
                                    }
                            ) {
                                metadataPanel()
                            }
                        }
                    }
                    AnimatedVisibility(
                        visible = detailsBeside && canShowMetadata && state.viewerMetadataPath == file.reference,
                        enter = expandHorizontally(expandFrom = Alignment.Start) + fadeIn(),
                        exit = shrinkHorizontally(shrinkTowards = Alignment.Start) + fadeOut()
                    ) {
                        Box(
                            modifier = Modifier
                                .width(VideoDetailsPaneWidth)
                                .fillMaxHeight()
                        ) { metadataPanel() }
                    }
                    }
                }
            }

            VideoViewerTopChrome(
                visible = state.viewerUiVisible && !showMetadataSheet,
                currentFile = currentFile,
                positionText = positionText,
                dateText = dateText,
                resolutionText = currentResolution,
                sizeText = currentSizeText,
                marqueeEnabled = marqueeEnabled,
                showThumbnails = state.showThumbnails,
                onNavigateBack = onNavigateBack,
                modifier = Modifier.align(Alignment.TopCenter)
            )

            val chromeActions = remember(
                viewModel,
                pagerState,
                onOpenWith,
                onShareFile,
                player,
                currentPlaybackItem,
                fallbackFileActionsAllowed,
                playbackEnded
            ) {
                VideoViewerChromeActions(
                    onPageSelected = { page -> pagerState.animateScrollToPage(page) },
                    onToggleFavorite = viewModel::toggleFavorite,
                    onDelete = { path -> viewModel.requestDeleteCurrent(path) },
                    onToggleSelection = viewModel::toggleSelection,
                    onShowMetadata = { path -> viewModel.setViewerMetadataVisible(path, visible = true) },
                    onOpenWith = { file ->
                        currentPlaybackItem?.onOpenWith?.invoke()
                            ?: if (fallbackFileActionsAllowed) onOpenWith(file) else Unit
                    },
                    onShare = { file ->
                        currentPlaybackItem?.onShare?.invoke()
                            ?: if (fallbackFileActionsAllowed) onShareFile(file) else Unit
                    },
                    onPlayPauseToggle = {
                        if (player.isPlaying) {
                            player.pause()
                        } else {
                            if (playbackEnded) player.seekTo(0L)
                            player.play()
                        }
                    },
                    onSeek = { position ->
                        player.seekTo(position)
                    },
                    onScrubStateChange = { scrubbing ->
                        val transition = videoScrubPlaybackTransition(
                            wasScrubbing = isScrubbing,
                            resumeWhenFinished = resumeAfterScrub,
                            scrubbing = scrubbing,
                            isPlaying = player.isPlaying
                        )
                        isScrubbing = transition.isScrubbing
                        resumeAfterScrub = transition.resumeWhenFinished
                        if (transition.pausePlayback) player.pause()
                        if (transition.resumePlayback) player.play()
                        if (scrubbing && !state.viewerUiVisible) {
                            viewModel.setViewerUiVisible(true)
                        }
                    },
                    onResizeModeToggle = {
                        resizeModeIndex = nextVideoResizeModeIndex(resizeModeIndex)
                    },
                    onToggleThumbnails = {
                        viewModel.toggleThumbnails()
                    },
                    onToggleSubtitles = { player.toggleSubtitles() }
                )
            }

            val thumbnailData = remember(session) {
                session.thumbnailData ?: if (session.securityScopeId != null) {
                    { _: FileModel, _: Int -> null }
                } else null
            }
            VideoViewerBottomChrome(
                visible = state.viewerUiVisible && !showMetadataSheet,
                files = displayedFiles,
                currentPage = pagerState.currentPage.coerceIn(displayedFiles.indices),
                currentFile = currentFile,
                favoriteFiles = state.favoriteFiles,
                selectedFiles = state.selectedFiles,
                selectionModeEnabled = selectionModeEnabled,
                readOnly = readOnly,
                canShowMetadata = canShowCurrentMetadata,
                isPlaying = isPlaying,
                playbackPosition = playbackPosition,
                playbackDuration = playbackDuration,
                canOpenWith = canOpenWith,
                canShare = canShare,
                viewerActions = if (sourceActionsAllowed && actionFile != null) {
                    ViewerActionPolicy.resolveAllowedActions(ViewerSourceScope.Vault, actionFile.nodeRef.capabilities)
                } else viewerActionController.state.allowedActions,
                onViewerAction = { action ->
                    when (action) {
                        ViewerFileAction.Share -> currentPlaybackItem?.onShare?.invoke() ?: viewerActionController.onAction(action)
                        ViewerFileAction.OpenWith -> openCurrentWith()
                        ViewerFileAction.Properties -> currentFile?.takeIf { canShowCurrentMetadata }?.let {
                            viewModel.setViewerMetadataVisible(it.reference, visible = true)
                        }
                        else -> if (sourceActionsAllowed && currentFile != null) {
                            session.onSourceAction?.invoke(currentFile, action)
                        } else viewerActionController.onAction(action)
                    }
                },
                resizeModeIndex = resizeModeIndex,
                showThumbnails = state.showThumbnails,
                thumbnailData = thumbnailData,
                actions = chromeActions,
                subtitles = subtitleTracks,
                onMenuExpandedChange = { overflowMenuOpen = it },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
            ViewerActionHost(viewerActionController)
        }
    }
}
