package dev.qtremors.arcile.feature.videoplayer

import androidx.compose.ui.geometry.Rect
import androidx.media3.ui.AspectRatioFrameLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VideoSubtitleOverlayTest {
    private val phoneWidth = 1080f
    private val phoneHeight = 2460f
    private val wide = 16f / 9f

    @Test
    fun `fit keeps a wide video's subtitles on the letterboxed picture`() {
        val bounds = videoVisibleBounds(phoneWidth, phoneHeight, wide, AspectRatioFrameLayout.RESIZE_MODE_FIT)
        assertEquals(Rect(0f, 926.25f, 1080f, 1533.75f), bounds)
    }

    @Test
    fun `zoom clips the cropped picture to the screen so subtitles stay visible`() {
        val bounds = videoVisibleBounds(phoneWidth, phoneHeight, wide, AspectRatioFrameLayout.RESIZE_MODE_ZOOM)
        assertEquals(Rect(0f, 0f, 1080f, 2460f), bounds)
    }

    @Test
    fun `showing controls lifts a full-screen picture's subtitle area above them`() {
        val bounds = videoVisibleBounds(
            phoneWidth, phoneHeight, wide, AspectRatioFrameLayout.RESIZE_MODE_ZOOM,
            bottomInset = 600f
        )
        assertEquals(Rect(0f, 0f, 1080f, 1860f), bounds)
        // A letterboxed picture already ends above the controls.
        assertEquals(
            Rect(0f, 926.25f, 1080f, 1533.75f),
            videoVisibleBounds(phoneWidth, phoneHeight, wide, AspectRatioFrameLayout.RESIZE_MODE_FIT, bottomInset = 600f)
        )
    }

    @Test
    fun `stretch and an unknown size cover the whole screen`() {
        val full = Rect(0f, 0f, 1080f, 2460f)
        assertEquals(full, videoVisibleBounds(phoneWidth, phoneHeight, wide, AspectRatioFrameLayout.RESIZE_MODE_FILL))
        assertEquals(full, videoVisibleBounds(phoneWidth, phoneHeight, 0f, AspectRatioFrameLayout.RESIZE_MODE_FIT))
    }

    @Test
    fun `pinch zoom grows the picture about its centre and clips to the screen`() {
        val bounds = videoVisibleBounds(
            phoneWidth, phoneHeight, wide, AspectRatioFrameLayout.RESIZE_MODE_FIT,
            zoomScale = 2f
        )
        assertEquals(Rect(0f, 622.5f, 1080f, 1837.5f), bounds)
    }

    @Test
    fun `a picture panned off screen has no subtitle area`() {
        assertNull(
            videoVisibleBounds(
                phoneWidth, phoneHeight, wide, AspectRatioFrameLayout.RESIZE_MODE_FIT,
                zoomOffsetX = 2000f
            )
        )
        assertNull(videoVisibleBounds(0f, phoneHeight, wide, AspectRatioFrameLayout.RESIZE_MODE_FIT))
    }
}
