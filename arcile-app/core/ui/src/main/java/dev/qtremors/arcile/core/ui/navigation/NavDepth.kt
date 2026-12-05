package dev.qtremors.arcile.core.ui.navigation

import android.os.Build
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import dev.qtremors.arcile.core.ui.theme.ArcileMotion
import dev.qtremors.arcile.core.ui.theme.LocalReducedMotionEnabled
import kotlin.math.max

/**
 * Which way the navigation in progress runs. The app's transition specs write it before each
 * transition starts (push or pop, including a predictive back gesture), and every page reads it
 * while composing for that transition, so a plain field is enough.
 */
object NavDepthDirection {
    @Volatile
    var isPop: Boolean = false
}

private val DEPTH_CORNER = 28.dp
private val DEPTH_BLUR = 8.dp
private const val DEPTH_DIM = 0.3f
private const val VISIBLE_EPSILON = 0.005f

/**
 * Gives a page depth while another page covers or reveals it: the page underneath dims, blurs
 * (Android 12 and later) and rounds its corners, and a page dismissed by back rounds its corners
 * so it reads as a card being pulled away. At rest nothing is drawn or clipped.
 */
@Composable
fun AnimatedVisibilityScope.NavDepthPage(content: @Composable () -> Unit) {
    if (LocalReducedMotionEnabled.current) {
        content()
        return
    }
    // 1 while this page sits underneath another one: covered on push, revealed on pop.
    val underlay by transition.animateFloat(
        transitionSpec = { depthSpec(revealing = targetState == EnterExitState.Visible) },
        label = "navDepthUnderlay"
    ) { state ->
        when (state) {
            EnterExitState.Visible -> 0f
            EnterExitState.PreEnter -> if (NavDepthDirection.isPop) 1f else 0f
            EnterExitState.PostExit -> if (NavDepthDirection.isPop) 0f else 1f
        }
    }
    // 1 while this page is the one being dismissed from the top.
    val dismiss by transition.animateFloat(
        transitionSpec = { ArcileMotion.spatialSpring() },
        label = "navDepthDismiss"
    ) { state ->
        if (state == EnterExitState.PostExit && NavDepthDirection.isPop) 1f else 0f
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val corner = max(underlay, dismiss) * DEPTH_CORNER.toPx()
                if (corner > 0.5f) {
                    shape = RoundedCornerShape(corner)
                    clip = true
                } else {
                    clip = false
                }
                val blur = underlay * DEPTH_BLUR.toPx()
                renderEffect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blur > 0.5f) {
                    BlurEffect(blur, blur, TileMode.Decal)
                } else {
                    null
                }
            }
            .drawWithContent {
                drawContent()
                if (underlay > VISIBLE_EPSILON) drawRect(Color.Black.copy(alpha = DEPTH_DIM * underlay))
            }
    ) {
        content()
    }
}

// Covering matches the receding scale of a push; revealing settles with the page on a spring.
private fun depthSpec(revealing: Boolean): FiniteAnimationSpec<Float> =
    if (revealing) ArcileMotion.spatialSpring() else tween(ArcileMotion.Medium2, easing = ArcileMotion.Emphasized)

/** [composable] with [NavDepthPage] around the destination, so every page gets the same depth. */
inline fun <reified T : Any> NavGraphBuilder.depthComposable(
    noinline enterTransition: (AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition?)? = null,
    noinline exitTransition: (AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition?)? = null,
    noinline popEnterTransition: (AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition?)? =
        enterTransition,
    noinline popExitTransition: (AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition?)? =
        exitTransition,
    noinline content: @Composable AnimatedContentScope.(NavBackStackEntry) -> Unit
) {
    composable<T>(
        enterTransition = enterTransition,
        exitTransition = exitTransition,
        popEnterTransition = popEnterTransition,
        popExitTransition = popExitTransition
    ) { entry ->
        val scope = this
        NavDepthPage { scope.content(entry) }
    }
}
