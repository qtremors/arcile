package dev.qtremors.arcile.feature.storageusage

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.toRoute
import dev.qtremors.arcile.feature.storageusage.ui.StorageDashboardScreen
import dev.qtremors.arcile.feature.storageusage.ui.StorageManagementScreen
import dev.qtremors.arcile.navigation.AppRoutes
import dev.qtremors.arcile.core.ui.navigation.depthComposable

sealed interface StorageDashboardDestination {
    data class Category(val name: String, val volumeId: String?) : StorageDashboardDestination
    data class Path(val path: String) : StorageDashboardDestination
    data class File(val path: String) : StorageDashboardDestination
    data object Trash : StorageDashboardDestination
}

fun NavGraphBuilder.registerStorageDashboardRoute(
    enterTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition,
    exitTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition,
    popEnterTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition,
    popExitTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition,
    onNavigateBack: () -> Unit,
    onDestination: (StorageDashboardDestination) -> Unit
) {
    depthComposable<AppRoutes.StorageDashboard>(
        enterTransition = enterTransition,
        exitTransition = exitTransition,
        popEnterTransition = popEnterTransition,
        popExitTransition = popExitTransition
    ) { backStackEntry ->
        val route = backStackEntry.toRoute<AppRoutes.StorageDashboard>()
        val selectedVolumeId = route.volumeId?.takeIf(String::isNotBlank)
        val overviewViewModel = hiltViewModel<StorageOverviewViewModel>()
        val usageViewModel = hiltViewModel<StorageUsageViewModel>()
        val overviewState by overviewViewModel.state.collectAsStateWithLifecycle()
        val usageState by usageViewModel.state.collectAsStateWithLifecycle()
        val showSegmentLabels by usageViewModel.showSegmentLabels.collectAsStateWithLifecycle()

        LaunchedEffect(selectedVolumeId) {
            overviewViewModel.load(selectedVolumeId)
        }
        StorageDashboardScreen(
            state = overviewState,
            usageState = usageState,
            selectedVolumeId = selectedVolumeId,
            onNavigateBack = onNavigateBack,
            onCategoryClick = { category, volumeId ->
                onDestination(StorageDashboardDestination.Category(category, volumeId))
            },
            onOpenPath = { onDestination(StorageDashboardDestination.Path(it)) },
            onOpenFile = { onDestination(StorageDashboardDestination.File(it)) },
            onOpenTrash = { onDestination(StorageDashboardDestination.Trash) },
            onLoadUsage = usageViewModel::load,
            onSelectUsageNode = usageViewModel::selectNode,
            onDrillIntoUsageNode = usageViewModel::drillInto,
            onUsageBreadcrumbClick = usageViewModel::navigateToBreadcrumb,
            onResetUsageOverview = usageViewModel::resetToOverview,
            onRefreshUsage = { usageViewModel.refresh() },
            showSegmentLabels = showSegmentLabels,
            onShowSegmentLabelsChange = usageViewModel::setShowSegmentLabels
        )

    }
}

fun NavGraphBuilder.registerStorageManagementRoute(
    enterTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition,
    exitTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition,
    popEnterTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition,
    popExitTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition,
    onNavigateBack: () -> Unit
) {
    depthComposable<AppRoutes.StorageManagement>(
        enterTransition = enterTransition,
        exitTransition = exitTransition,
        popEnterTransition = popEnterTransition,
        popExitTransition = popExitTransition
    ) {
        val viewModel = hiltViewModel<StorageOverviewViewModel>()
        val state by viewModel.state.collectAsStateWithLifecycle()
        LaunchedEffect(Unit) { viewModel.load(null) }
        StorageManagementScreen(
            state = state,
            onNavigateBack = onNavigateBack,
            onSetVolumeClassification = viewModel::setVolumeClassification,
            onResetVolumeClassification = viewModel::resetVolumeClassification
        )
    }
}
