package dev.qtremors.arcile.feature.videoplayer

import android.content.Context
import android.util.TypedValue
import android.view.accessibility.CaptioningManager
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.text.Cue
import androidx.media3.common.text.CueGroup
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.SubtitleView
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Room for the thumbnail strip, seek bar and buttons under the picture. */
private val SubtitleControlsClearance = androidx.compose.ui.unit.Dp(200f)

/** The share of the visible picture's shorter side a subtitle line takes, as Media3's default. */
private const val SUBTITLE_TEXT_FRACTION = 0.0533f

/**
 * The part of the screen the video covers after [resizeMode] and the pinch zoom, clipped to the
 * screen. Subtitles sit on this, so zooming in neither pushes them off screen nor blows them up.
 */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
internal fun videoVisibleBounds(
    containerWidth: Float,
    containerHeight: Float,
    videoAspect: Float,
    resizeMode: Int,
    zoomScale: Float = 1f,
    zoomOffsetX: Float = 0f,
    zoomOffsetY: Float = 0f,
    bottomInset: Float = 0f
): Rect? {
    if (containerWidth <= 0f || containerHeight <= 0f) return null
    val containerAspect = containerWidth / containerHeight
    val (width, height) = when {
        videoAspect <= 0f || resizeMode == AspectRatioFrameLayout.RESIZE_MODE_FILL ->
            containerWidth to containerHeight
        resizeMode == AspectRatioFrameLayout.RESIZE_MODE_ZOOM ->
            if (videoAspect > containerAspect) containerHeight * videoAspect to containerHeight
            else containerWidth to containerWidth / videoAspect
        else ->
            if (videoAspect > containerAspect) containerWidth to containerWidth / videoAspect
            else containerHeight * videoAspect to containerHeight
    }
    // The pinch zoom scales about the centre, then pans.
    val centerX = containerWidth / 2f + zoomOffsetX
    val centerY = containerHeight / 2f + zoomOffsetY
    val halfWidth = width * zoomScale / 2f
    val halfHeight = height * zoomScale / 2f
    val left = max(0f, centerX - halfWidth)
    val top = max(0f, centerY - halfHeight)
    val right = min(containerWidth, centerX + halfWidth)
    // Above the player controls while they show, so a full-screen picture's lines stay clear.
    val bottom = min(containerHeight - bottomInset, centerY + halfHeight)
    if (right <= left || bottom <= top) return null
    return Rect(left, top, right, bottom)
}

/**
 * The playing video's subtitles, drawn over the part of the picture on screen. The player view's
 * own subtitles live inside the video frame, so Zoom and pinch zoom would crop and enlarge them;
 * the host hides those and shows this instead.
 */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
internal fun VideoSubtitleOverlay(
    player: Player,
    resizeMode: Int,
    zoomScale: Float,
    zoomOffsetX: Float,
    zoomOffsetY: Float,
    controlsVisible: Boolean,
    modifier: Modifier = Modifier
) {
    val bottomInset by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (controlsVisible) SubtitleControlsClearance else androidx.compose.ui.unit.Dp(0f),
        animationSpec = dev.qtremors.arcile.core.ui.theme.ArcileMotion.spatialSpring(),
        label = "subtitleBottomInset"
    )
    var cues by remember(player) { mutableStateOf(player.textCuesOrEmpty()) }
    var videoSize by remember(player) { mutableStateOf(player.videoSize) }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onCues(cueGroup: CueGroup) {
                cues = cueGroup.cues
            }

            override fun onVideoSizeChanged(size: VideoSize) {
                videoSize = size
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    if (cues.isEmpty()) return

    BoxWithConstraints(modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val aspect = if (videoSize.height > 0) {
            videoSize.width * videoSize.pixelWidthHeightRatio / videoSize.height
        } else {
            0f
        }
        val bounds = with(density) {
            videoVisibleBounds(
                containerWidth = maxWidth.toPx(),
                containerHeight = maxHeight.toPx(),
                videoAspect = aspect,
                resizeMode = resizeMode,
                zoomScale = zoomScale,
                zoomOffsetX = zoomOffsetX,
                zoomOffsetY = zoomOffsetY,
                bottomInset = bottomInset.toPx()
            )
        } ?: return@BoxWithConstraints
        val context = androidx.compose.ui.platform.LocalContext.current
        val fontScale = remember(context) { captionFontScale(context) }
        val textSizePx = min(bounds.width, bounds.height) * SUBTITLE_TEXT_FRACTION * fontScale
        AndroidView(
            factory = { context -> SubtitleView(context).apply { setUserDefaultStyle() } },
            update = { view ->
                view.setFixedTextSize(TypedValue.COMPLEX_UNIT_PX, textSizePx)
                view.setCues(cues)
            },
            modifier = Modifier
                .offset { IntOffset(bounds.left.roundToInt(), bounds.top.roundToInt()) }
                .size(with(density) { bounds.width.toDp() }, with(density) { bounds.height.toDp() })
        )
    }
}

private fun Player.textCuesOrEmpty(): List<Cue> =
    if (isCommandAvailable(Player.COMMAND_GET_TEXT)) currentCues.cues else emptyList()

/** The caption size the person picked in Android's caption settings, 1 when unset. */
internal fun captionFontScale(context: Context): Float {
    val manager = context.getSystemService(Context.CAPTIONING_SERVICE) as? CaptioningManager
    return manager?.takeIf { it.isEnabled }?.fontScale ?: 1f
}
