package dev.qtremors.arcile.feature.videoplayer

import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Surface
import dev.qtremors.arcile.core.ui.withTapHaptic
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.GestureDetector
import android.view.MotionEvent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.RepeatModeUtil
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.security.SecureWindowEffect
import dev.qtremors.arcile.core.ui.video.VideoPlaybackSession
import kotlin.math.max
import kotlin.math.min
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButtonDefaults

@Composable
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@androidx.annotation.OptIn(UnstableApi::class)
internal fun GlobalVideoPlayer(
    mediaItems: List<MediaItem>,
    modifier: Modifier = Modifier,
    startIndex: Int = 0,
    dataSourceFactory: DataSource.Factory? = null,
    autoPlay: Boolean = true,
    allowBackgroundPlayback: Boolean = true,
    resizeMode: Int = AspectRatioFrameLayout.RESIZE_MODE_FIT,
    onMediaItemChanged: (Int) -> Unit = {},
    onCloseRequested: () -> Unit = {}
) {
    require(mediaItems.isNotEmpty())
    require(startIndex in mediaItems.indices)
    val context = LocalContext.current
    val playerDescription = stringResource(R.string.video_player_content_description_generic)
    val replayLabel = stringResource(R.string.video_player_replay)
    val retryLabel = stringResource(R.string.video_player_retry)
    val playbackFailedLabel = stringResource(R.string.video_player_playback_failed)
    val seekForwardLabel = stringResource(R.string.video_player_seek_forward)
    val seekBackwardLabel = stringResource(R.string.video_player_seek_backward)
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val active = shouldKeepVideoPlayerActive(
        allowBackgroundPlayback = allowBackgroundPlayback,
        lifecycleStarted = lifecycle.isAtLeast(Lifecycle.State.STARTED)
    )
    var savedIndex by rememberSaveable(mediaItems) { mutableIntStateOf(startIndex) }
    var savedPosition by rememberSaveable(mediaItems) { mutableLongStateOf(0L) }
    var resumeWhenReady by rememberSaveable(mediaItems) { mutableStateOf(autoPlay) }
    var playbackError by remember(mediaItems) { mutableStateOf<PlaybackException?>(null) }
    var playbackState by remember(mediaItems) { mutableIntStateOf(Player.STATE_IDLE) }
    var isPlaying by remember(mediaItems) { mutableStateOf(false) }
    var seekFeedback by remember { mutableStateOf<String?>(null) }
    val backgroundPlayer = rememberVideoBackgroundPlayer(
        enabled = allowBackgroundPlayback,
        onCloseRequested = onCloseRequested
    )

    Box(modifier.background(Color.Black), contentAlignment = Alignment.Center) {
        if (active) {
            val localPlayer = remember(mediaItems, dataSourceFactory, active, allowBackgroundPlayback) {
                if (allowBackgroundPlayback) return@remember null
                val builder = ExoPlayer.Builder(context)
                    .setAudioAttributes(videoPlaybackAudioAttributes(), true)
                    .setHandleAudioBecomingNoisy(true)
                if (dataSourceFactory != null) {
                    builder.setMediaSourceFactory(DefaultMediaSourceFactory(context).setDataSourceFactory(dataSourceFactory))
                }
                builder.build().apply {
                    setMediaItems(mediaItems, savedIndex.coerceIn(mediaItems.indices), savedPosition)
                    prepare()
                    playWhenReady = resumeWhenReady
                }
            }
            val player = backgroundPlayer ?: localPlayer
            if (player == null) {
                LoadingIndicator(color = Color.White)
                return@Box
            }
            LaunchedEffect(player, mediaItems, startIndex, allowBackgroundPlayback) {
                if (!allowBackgroundPlayback) return@LaunchedEffect
                val currentUri = player.currentMediaItem?.localConfiguration?.uri
                val existingIndex = mediaItems.indexOfFirst {
                    it.localConfiguration?.uri == currentUri
                }
                if (existingIndex >= 0) {
                    savedIndex = existingIndex
                    onMediaItemChanged(existingIndex)
                    return@LaunchedEffect
                }
                player.setMediaItems(
                    mediaItems,
                    savedIndex.coerceIn(mediaItems.indices),
                    savedPosition
                )
                player.prepare()
                player.playWhenReady = resumeWhenReady
            }
            DisposableEffect(player) {
                val listener = object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) { playbackError = error }
                    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                        onMediaItemChanged(player.currentMediaItemIndex.coerceAtLeast(0))
                    }
                    override fun onPlaybackStateChanged(state: Int) {
                        playbackState = state
                        if (state == Player.STATE_READY) playbackError = null
                    }
                    override fun onIsPlayingChanged(playing: Boolean) {
                        isPlaying = playing
                    }
                }
                player.addListener(listener)
                playbackState = player.playbackState
                isPlaying = player.isPlaying
                onMediaItemChanged(player.currentMediaItemIndex.coerceAtLeast(0))
                onDispose {
                    savedIndex = player.currentMediaItemIndex.coerceAtLeast(0)
                    savedPosition = player.currentPosition.coerceAtLeast(0L)
                    resumeWhenReady = player.playWhenReady
                    player.removeListener(listener)
                    if (!allowBackgroundPlayback) player.release()
                }
            }
            AndroidView(
                factory = { viewContext ->
                    PlayerView(viewContext).apply {
                        this.player = player
                        useController = true
                        controllerAutoShow = true
                        controllerHideOnTouch = true
                        setShowPreviousButton(true)
                        setShowNextButton(true)
                        setRepeatToggleModes(RepeatModeUtil.REPEAT_TOGGLE_MODE_ONE or RepeatModeUtil.REPEAT_TOGGLE_MODE_ALL)
                        this.resizeMode = resizeMode
                        contentDescription = playerDescription
                        val detector = GestureDetector(viewContext, object : GestureDetector.SimpleOnGestureListener() {
                            override fun onDown(event: MotionEvent): Boolean = true
                            override fun onDoubleTap(event: MotionEvent): Boolean {
                                val forward = event.x >= width / 2f
                                val delta = if (forward) DOUBLE_TAP_SEEK_MILLIS else -DOUBLE_TAP_SEEK_MILLIS
                                val duration = player.duration.takeIf { it != C.TIME_UNSET } ?: Long.MAX_VALUE
                                player.seekTo(min(duration, max(0L, player.currentPosition + delta)))
                                seekFeedback = if (forward) seekForwardLabel else seekBackwardLabel
                                return true
                            }
                        })
                        setOnTouchListener { touchedView, event ->
                            detector.onTouchEvent(event)
                            if (event.actionMasked == MotionEvent.ACTION_UP) touchedView.performClick()
                            false
                        }
                    }
                },
                update = {
                    it.player = player
                    it.resizeMode = resizeMode
                },
                modifier = Modifier.fillMaxSize()
            )
            if (playbackState == Player.STATE_BUFFERING) {
                LoadingIndicator(color = Color.White)
            }
            VideoViewerWindowEffects(
                keepScreenOn = isPlaying || playbackState == Player.STATE_BUFFERING,
                immersive = false
            )
            if (playbackState == Player.STATE_ENDED) {
                FilledTonalButton(
                    onClick = withTapHaptic {
                        player.seekTo(player.currentMediaItemIndex.coerceAtLeast(0), 0L)
                        player.play()
                    },
                    shapes = ButtonDefaults.shapes(),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = Color.Black.copy(alpha = 0.62f),
                        contentColor = Color.White
                    )
                ) {
                    Icon(Icons.Default.Replay, contentDescription = null)
                    Text(replayLabel, modifier = Modifier.padding(start = 8.dp))
                }
            }
            // ExoPlayer messages are internal codes ("Source error"); people get one plain title.
            playbackError?.let { _ ->
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = Color.Black.copy(alpha = 0.8f),
                    contentColor = Color.White,
                    modifier = Modifier.padding(horizontal = 24.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            playbackFailedLabel,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        TextButton(
                            onClick = withTapHaptic {
                                playbackError = null
                                player.prepare()
                                player.play()
                            },
                            shapes = ButtonDefaults.shapes(),
                            colors = ButtonDefaults.textButtonColors(contentColor = Color.White)
                        ) { Text(retryLabel) }
                    }
                }
            }
        }
        seekFeedback?.let { feedback ->
            Surface(
                shape = MaterialTheme.shapes.large,
                color = Color.Black.copy(alpha = 0.65f),
                contentColor = Color.White,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive }
            ) {
                Text(
                    feedback,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
            DisposableEffect(feedback) {
                val callback = Runnable { seekFeedback = null }
                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(callback, 700L)
                onDispose { android.os.Handler(android.os.Looper.getMainLooper()).removeCallbacks(callback) }
            }
        }
    }
}

@Composable
@androidx.annotation.OptIn(UnstableApi::class)
internal fun GlobalVideoViewer(
    session: VideoPlaybackSession,
    onNavigateBack: () -> Unit,
) {
    SecureWindowEffect(session.screenshotProtectionEnabled)
    val context = LocalContext.current
    val backgroundPlaybackAllowed = videoBackgroundPlaybackAllowed(session.securityScopeId)
    val exitViewer = remember(context, backgroundPlaybackAllowed, onNavigateBack) {
        {
            if (backgroundPlaybackAllowed) stopVideoBackgroundPlayback(context)
            onNavigateBack()
        }
    }
    VideoViewerWindowEffects(
        keepScreenOn = false,
        onBackgrounded = exitViewer.takeIf { !backgroundPlaybackAllowed }
    )
    var activeIndex by rememberSaveable(session) { mutableIntStateOf(session.startIndex) }
    var resizeModeIndex by rememberSaveable(session) { mutableIntStateOf(0) }
    val resizeModes = remember { intArrayOf(
        AspectRatioFrameLayout.RESIZE_MODE_FIT,
        AspectRatioFrameLayout.RESIZE_MODE_ZOOM,
        AspectRatioFrameLayout.RESIZE_MODE_FILL
    ) }
    val activeItem = session.items[activeIndex.coerceIn(session.items.indices)]
    BackHandler(onBack = exitViewer)
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        GlobalVideoPlayer(
            mediaItems = session.items.map { it.mediaItem.withVideoTitle(it.title) },
            startIndex = session.startIndex,
            modifier = Modifier.fillMaxSize(),
            dataSourceFactory = session.dataSourceFactory,
            allowBackgroundPlayback = backgroundPlaybackAllowed,
            resizeMode = resizeModes[resizeModeIndex],
            onMediaItemChanged = { activeIndex = it.coerceIn(session.items.indices) },
            onCloseRequested = exitViewer
        )
        Row(
            Modifier.fillMaxWidth().background(Color.Black.copy(alpha = 0.62f)).statusBarsPadding(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = withTapHaptic(exitViewer), shapes = IconButtonDefaults.shapes()) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back), tint = Color.White)
            }
            Text(
                activeItem.title, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            activeItem.onShare?.let { action ->
                IconButton(onClick = withTapHaptic(action), shapes = IconButtonDefaults.shapes()) { Icon(Icons.Default.Share, stringResource(R.string.share), tint = Color.White) }
            }
            activeItem.onOpenWith?.let { action ->
                IconButton(onClick = withTapHaptic(action), shapes = IconButtonDefaults.shapes()) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, stringResource(R.string.action_open_with), tint = Color.White)
                }
            }
            IconButton(onClick = withTapHaptic { resizeModeIndex = (resizeModeIndex + 1) % resizeModes.size }, shapes = IconButtonDefaults.shapes()) {
                Icon(
                    Icons.Default.AspectRatio,
                    when (resizeModeIndex) {
                        0 -> stringResource(R.string.video_resize_fit)
                        1 -> stringResource(R.string.video_resize_zoom)
                        else -> stringResource(R.string.video_resize_fill)
                    },
                    tint = Color.White
                )
            }
        }
    }
}

private const val DOUBLE_TAP_SEEK_MILLIS = 10_000L

internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
