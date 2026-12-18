package dev.qtremors.arcile.feature.settings.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.qtremors.arcile.core.ui.theme.ExpressiveShapes
import dev.qtremors.arcile.core.ui.theme.LocalReducedMotionEnabled
import kotlinx.coroutines.delay

/** The setting a search result opened its page on, until the page closes. */
internal val LocalSettingsHighlight = compositionLocalOf<String?> { null }

/**
 * Marks a setting so search can find it on its page: tagged [id], and when a search result opened
 * this page on it, scrolled into view with a short pulse in [shape], the row's own outline.
 */
@OptIn(ExperimentalFoundationApi::class)
internal fun Modifier.settingsAnchor(id: String, shape: Shape = ExpressiveShapes.large): Modifier = composed {
    if (LocalSettingsHighlight.current != id) return@composed Modifier.testTag(id)
    val requester = remember { BringIntoViewRequester() }
    val glow = remember { Animatable(0f) }
    val reduceMotion = LocalReducedMotionEnabled.current
    val color = MaterialTheme.colorScheme.primary
    var rowSize by remember { mutableStateOf(IntSize.Zero) }
    // Room above and below, so the row lands clear of the screen edge and the gesture bar.
    val margin = with(LocalDensity.current) { 96.dp.toPx() }
    LaunchedEffect(Unit) {
        // Two frames for the page to lay out, so there is a place to scroll to.
        withFrameNanos {}
        withFrameNanos {}
        requester.bringIntoView(Rect(0f, -margin, rowSize.width.toFloat(), rowSize.height + margin))
        // Long enough to find on a busy page: two pulses, a hold, then a slow fade.
        if (reduceMotion) {
            glow.snapTo(1f)
            delay(2500)
            glow.snapTo(0f)
        } else {
            repeat(2) {
                glow.animateTo(1f, tween(350))
                glow.animateTo(0.5f, tween(350))
            }
            glow.animateTo(1f, tween(350))
            delay(1200)
            glow.animateTo(0f, tween(800))
        }
    }
    Modifier
        .testTag(id)
        .onSizeChanged { rowSize = it }
        .bringIntoViewRequester(requester)
        .drawWithContent {
            drawContent()
            val strength = glow.value
            if (strength > 0f) {
                val outline = shape.createOutline(size, layoutDirection, this)
                drawOutline(outline, color.copy(alpha = 0.14f * strength))
                drawOutline(outline, color.copy(alpha = strength), style = Stroke(width = 2.dp.toPx()))
            }
        }
}
