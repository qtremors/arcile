package dev.qtremors.arcile.presentation.ui

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.navigation.NavBackStackEntry
import dev.qtremors.arcile.core.ui.navigation.NavDepthDirection
import dev.qtremors.arcile.core.ui.theme.ArcileMotion

internal typealias AppEnterTransition =
    AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition
internal typealias AppExitTransition =
    AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition

internal data class AppNavigationTransitions(
    val rootEnter: AppEnterTransition,
    val rootExit: AppExitTransition,
    val rootPopEnter: AppEnterTransition,
    val rootPopExit: AppExitTransition,
    val detailEnter: AppEnterTransition,
    val detailExit: AppExitTransition,
    val detailPopEnter: AppEnterTransition,
    val detailPopExit: AppExitTransition,
    val utilityEnter: AppEnterTransition,
    val utilityExit: AppExitTransition,
    val utilityPopEnter: AppEnterTransition,
    val utilityPopExit: AppExitTransition
)

// The page underneath recedes instead of sliding away, so the new page reads as stacked on top.
private const val UNDERLAY_SCALE = 0.95f
private const val UTILITY_UNDERLAY_SCALE = 0.97f
private const val ENTER_FADE_DELAY = 40

// The incoming page fades in over the outgoing one; the outgoing page stays opaque so the
// window background never shows through mid-transition.
private fun pushEnter(): EnterTransition =
    slideInHorizontally(ArcileMotion.spatialSpring()) { it / 4 } +
        fadeIn(tween(ArcileMotion.Medium1, ENTER_FADE_DELAY, ArcileMotion.EmphasizedDecelerate))

private fun pushExit(): ExitTransition =
    scaleOut(tween(ArcileMotion.Medium2, easing = ArcileMotion.Emphasized), targetScale = UNDERLAY_SCALE)

private fun popEnter(): EnterTransition =
    scaleIn(ArcileMotion.spatialSpring(), initialScale = UNDERLAY_SCALE)

// Full-width slide so a predictive back gesture tracks the finger; the fade lands late so the
// page is still visible while it is being dragged.
private fun popExit(): ExitTransition =
    slideOutHorizontally(ArcileMotion.spatialSpring()) { it } +
        fadeOut(tween(ArcileMotion.Short3, ArcileMotion.Short2, ArcileMotion.StandardAccelerate))

private fun utilityEnter(): EnterTransition =
    slideInVertically(ArcileMotion.spatialSpring()) { it / 10 } +
        fadeIn(tween(ArcileMotion.Medium1, ENTER_FADE_DELAY, ArcileMotion.EmphasizedDecelerate))

private fun utilityExit(): ExitTransition =
    scaleOut(tween(ArcileMotion.Medium2, easing = ArcileMotion.Emphasized), targetScale = UTILITY_UNDERLAY_SCALE)

private fun utilityPopEnter(): EnterTransition =
    scaleIn(ArcileMotion.spatialSpring(), initialScale = UTILITY_UNDERLAY_SCALE)

// Leaves like a dismissed sheet: a short slide with an early fade left both pages readable at once.
private fun utilityPopExit(): ExitTransition =
    slideOutVertically(ArcileMotion.spatialSpring()) { it } +
        fadeOut(tween(ArcileMotion.Short3, ArcileMotion.Short2, ArcileMotion.StandardAccelerate))

// Reduce Motion: a short crossfade instead of a hard cut, with no movement or scaling.
private fun reducedEnter(): EnterTransition = fadeIn(tween(ArcileMotion.Short2))
private fun reducedExit(): ExitTransition = fadeOut(tween(ArcileMotion.Short2))

// Each spec records its direction first, so pages can tell whether they are being covered or revealed.
private inline fun <T> forward(transition: () -> T): T {
    NavDepthDirection.isPop = false
    return transition()
}

private inline fun <T> backward(transition: () -> T): T {
    NavDepthDirection.isPop = true
    return transition()
}

internal fun appNavigationTransitions(reducedMotion: Boolean): AppNavigationTransitions {
    if (reducedMotion) {
        return AppNavigationTransitions(
            rootEnter = { forward { reducedEnter() } },
            rootExit = { forward { reducedExit() } },
            rootPopEnter = { backward { reducedEnter() } },
            rootPopExit = { backward { reducedExit() } },
            detailEnter = { forward { reducedEnter() } },
            detailExit = { forward { reducedExit() } },
            detailPopEnter = { backward { reducedEnter() } },
            detailPopExit = { backward { reducedExit() } },
            utilityEnter = { forward { reducedEnter() } },
            utilityExit = { forward { reducedExit() } },
            utilityPopEnter = { backward { reducedEnter() } },
            utilityPopExit = { backward { reducedExit() } }
        )
    }
    return AppNavigationTransitions(
        rootEnter = { forward { pushEnter() } },
        rootExit = { forward { pushExit() } },
        rootPopEnter = { backward { popEnter() } },
        rootPopExit = { backward { popExit() } },
        detailEnter = { forward { pushEnter() } },
        detailExit = { forward { pushExit() } },
        detailPopEnter = { backward { popEnter() } },
        detailPopExit = { backward { popExit() } },
        utilityEnter = { forward { utilityEnter() } },
        utilityExit = { forward { utilityExit() } },
        utilityPopEnter = { backward { utilityPopEnter() } },
        utilityPopExit = { backward { utilityPopExit() } }
    )
}
