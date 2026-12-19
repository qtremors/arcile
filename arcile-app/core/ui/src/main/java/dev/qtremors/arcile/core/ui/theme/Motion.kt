package dev.qtremors.arcile.core.ui.theme

import androidx.compose.animation.core.AnimationConstants
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.composed
import androidx.compose.ui.semantics.Role


val LocalReducedMotionEnabled = staticCompositionLocalOf { false }

object ArcileMotion {
    /**
     * Mirrors Reduce Motion for specs built outside composition (transition lambdas, coroutines).
     * ArcileTheme sets it from the same system setting as [LocalReducedMotionEnabled].
     */
    @Volatile
    var reducedMotion: Boolean = false
        internal set

    private const val REDUCED_STIFFNESS = 10_000f

    /** Drop-in for Compose's `spring`; settles almost at once under Reduce Motion. */
    fun <T> spring(
        dampingRatio: Float = Spring.DampingRatioNoBouncy,
        stiffness: Float = Spring.StiffnessMedium,
        visibilityThreshold: T? = null
    ): SpringSpec<T> = if (reducedMotion) {
        androidx.compose.animation.core.spring(Spring.DampingRatioNoBouncy, REDUCED_STIFFNESS, visibilityThreshold)
    } else {
        androidx.compose.animation.core.spring(dampingRatio, stiffness, visibilityThreshold)
    }

    /** Drop-in for Compose's `tween`; takes no time under Reduce Motion. Not for infinite animations. */
    fun <T> tween(
        durationMillis: Int = AnimationConstants.DefaultDurationMillis,
        delayMillis: Int = 0,
        easing: Easing = FastOutSlowInEasing
    ): TweenSpec<T> = if (reducedMotion) {
        androidx.compose.animation.core.tween(0, 0, easing)
    } else {
        androidx.compose.animation.core.tween(durationMillis, delayMillis, easing)
    }

    // Easing curves
    val Emphasized: Easing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)
    val EmphasizedDecelerate: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val EmphasizedAccelerate: Easing = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)
    val Standard: Easing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)
    val StandardDecelerate: Easing = CubicBezierEasing(0.0f, 0.0f, 0.2f, 1.0f)
    val StandardAccelerate: Easing = CubicBezierEasing(0.3f, 0.0f, 1.0f, 1.0f)
    val Decelerate: Easing = CubicBezierEasing(0.0f, 0.0f, 0.2f, 1.0f)
    val Accelerate: Easing = CubicBezierEasing(0.3f, 0.0f, 1.0f, 1.0f)

    // Durations
    const val Short1 = 100
    const val Short2 = 150
    const val Short3 = 200
    const val Medium1 = 250
    const val Medium2 = 300
    const val Medium3 = 350
    const val Medium4 = 400
    const val Long1 = 450
    const val Long2 = 500
    const val Long3 = 550
    const val Long4 = 600

    // Spatial motion (pages, layout, positions, settling after a gesture): lands without wobble.
    const val SpatialDamping = 0.9f
    const val SpatialStiffness = 500f

    // Touch feedback (press scale): a small bounce, quick enough to finish while the finger is down.
    const val PressDamping = 0.7f
    const val PressStiffness = 1000f

    fun <T> spatialSpring(): FiniteAnimationSpec<T> =
        spring(dampingRatio = SpatialDamping, stiffness = SpatialStiffness)

    fun <T> pressSpring(): FiniteAnimationSpec<T> =
        spring(dampingRatio = PressDamping, stiffness = PressStiffness)

    @Composable
    fun <T> rememberSpatialSpring(): FiniteAnimationSpec<T> =
        rememberSpring(dampingRatio = SpatialDamping, stiffness = SpatialStiffness)

    @Composable
    fun <T> rememberPressSpring(): FiniteAnimationSpec<T> =
        rememberSpring(dampingRatio = PressDamping, stiffness = PressStiffness)

    @Composable
    fun <T> rememberTween(
        durationMillis: Int,
        easing: Easing = Standard
    ): TweenSpec<T> {
        val reducedMotion = LocalReducedMotionEnabled.current
        return remember(durationMillis, easing, reducedMotion) {
            if (reducedMotion) {
                tween(durationMillis = 0, easing = easing)
            } else {
                tween(durationMillis = durationMillis, easing = easing)
            }
        }
    }

    @Composable
    fun <T> rememberSpring(
        dampingRatio: Float = SpatialDamping,
        stiffness: Float = androidx.compose.animation.core.Spring.StiffnessMedium
    ): FiniteAnimationSpec<T> {
        val reducedMotion = LocalReducedMotionEnabled.current
        return remember(dampingRatio, stiffness, reducedMotion) {
            if (reducedMotion) {
                tween(durationMillis = 0)
            } else {
                spring(dampingRatio = dampingRatio, stiffness = stiffness)
            }
        }
    }
}

/**
 * Click and long-press for custom surfaces no official component covers (tabs and tiles with a
 * long-press menu): the standard ripple plus the app's haptics, without the old press squash.
 * Shape the element with [androidx.compose.ui.draw.clip] first so the ripple follows it.
 */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.arcileCombinedClickable(
    enabled: Boolean = true,
    role: Role? = Role.Button,
    onClickLabel: String? = null,
    onLongClickLabel: String? = null,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit
): Modifier = composed {
    val haptics = dev.qtremors.arcile.core.ui.rememberArcileHaptics()
    combinedClickable(
        enabled = enabled,
        role = role,
        onClickLabel = onClickLabel,
        onLongClickLabel = onLongClickLabel,
        hapticFeedbackEnabled = false,
        onClick = {
            haptics.tap()
            onClick()
        },
        onLongClick = onLongClick?.let {
            {
                haptics.selectionStart()
                it()
            }
        }
    )
}
