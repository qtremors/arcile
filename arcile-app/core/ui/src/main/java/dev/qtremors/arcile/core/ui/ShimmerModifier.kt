package dev.qtremors.arcile.core.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.IntSize
import dev.qtremors.arcile.core.ui.theme.ArcileMotion

/**
 * A modifier that adds a shimmer effect to a component.
 * Useful for loading states.
 */
fun Modifier.shimmer(
    visible: Boolean = true,
    baseColor: Color = Color.Transparent,
    highlightColor: Color = Color.White.copy(alpha = 0.3f),
    durationMillis: Int = 1200
): Modifier = composed {
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = ArcileMotion.tween(600),
        label = "shimmerAlpha"
    )

    if (alpha <= 0f && !visible) return@composed this

    var size by remember { mutableStateOf(IntSize.Zero) }
    val transition = rememberInfiniteTransition(label = "shimmerTransition")
    val fraction by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerFraction"
    )

    val startOffsetX = -2 * size.width.toFloat() + (fraction * 4 * size.width.toFloat())

    background(
        brush = Brush.linearGradient(
            colors = listOf(
                baseColor,
                highlightColor.copy(alpha = highlightColor.alpha * alpha),
                baseColor,
            ),
            start = Offset(startOffsetX, 0f),
            end = Offset(startOffsetX + size.width.toFloat(), size.height.toFloat())
        )
    ).onGloballyPositioned {
        size = it.size
    }
}
