package dev.qtremors.arcile.feature.quickaccess

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import dev.qtremors.arcile.navigation.AppRoutes
import dev.qtremors.arcile.core.ui.navigation.depthComposable

sealed interface QuickAccessDestination {
    data class LocalPath(val path: String) : QuickAccessDestination
    data class ExternalFolder(val uri: String) : QuickAccessDestination
    data class LocalFile(val path: String) : QuickAccessDestination
}

fun NavGraphBuilder.registerQuickAccessRoute(
    enterTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition,
    exitTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition,
    popEnterTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition,
    popExitTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition,
    onNavigateBack: () -> Unit,
    onDestination: (QuickAccessDestination) -> Unit
) {
    depthComposable<AppRoutes.QuickAccess>(
        enterTransition = enterTransition,
        exitTransition = exitTransition,
        popEnterTransition = popEnterTransition,
        popExitTransition = popExitTransition
    ) {
        QuickAccessRoute(
            onNavigateBack = onNavigateBack,
            onDestination = onDestination
        )
    }
}
