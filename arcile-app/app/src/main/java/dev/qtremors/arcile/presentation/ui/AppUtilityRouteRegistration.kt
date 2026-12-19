package dev.qtremors.arcile.presentation.ui

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import dev.qtremors.arcile.core.storage.domain.FileOpenBehavior
import dev.qtremors.arcile.core.ui.ArcileFeedbackEvent
import dev.qtremors.arcile.core.ui.theme.UiPreferences
import dev.qtremors.arcile.feature.activitylog.registerActivityLogRoute
import dev.qtremors.arcile.feature.plugins.registerPluginsRoute
import dev.qtremors.arcile.feature.onlyfiles.registerOnlyFilesRoute
import dev.qtremors.arcile.feature.quickaccess.registerQuickAccessRoute
import dev.qtremors.arcile.feature.settings.SettingsDestination
import dev.qtremors.arcile.feature.settings.registerSettingsRoute
import dev.qtremors.arcile.feature.storagecleaner.registerStorageCleanerRoute
import dev.qtremors.arcile.feature.storageusage.registerStorageManagementRoute
import dev.qtremors.arcile.navigation.AppRoutes
import dev.qtremors.arcile.core.ui.video.GlobalVideoPlaybackSessions
import dev.qtremors.arcile.core.ui.navigation.depthComposable

internal fun NavGraphBuilder.registerUtilityRoutes(
    navController: NavHostController,
    actions: AppNavigationActions,
    transitions: AppNavigationTransitions,
    currentUiPreferences: UiPreferences,
    getFileOpenBehaviors: () -> Map<String, FileOpenBehavior>,
    onThemeChange: (UiPreferences) -> Unit,
    onRestartApp: () -> Unit,
    onFeedback: (ArcileFeedbackEvent) -> Unit
) {
    depthComposable<AppRoutes.Tools>(
        enterTransition = transitions.utilityEnter,
        exitTransition = transitions.utilityExit,
        popEnterTransition = transitions.utilityPopEnter,
        popExitTransition = transitions.utilityPopExit
    ) {
        ToolsRoute(
            onNavigateBack = { navController.popBackStack() },
            onNavigateToCleaner = { navController.navigate(AppRoutes.StorageCleaner) },
            onNavigateToTrash = {
                navController.navigate(AppRoutes.Trash) {
                    popUpTo<AppRoutes.Main> { saveState = true }
                    launchSingleTop = true
                }
            },
            onNavigateToActivity = { navController.navigate(AppRoutes.ActivityLog) },
            onNavigateToOnlyFiles = { navController.navigate(AppRoutes.OnlyFiles()) }
        )
    }
    registerOnlyFilesRoute(
        getFileOpenBehaviors = getFileOpenBehaviors,
        enterTransition = transitions.utilityEnter,
        exitTransition = transitions.utilityExit,
        popEnterTransition = transitions.utilityPopEnter,
        popExitTransition = transitions.utilityPopExit,
        onNavigateBack = { navController.popBackStack() },
        findPlugin = actions::findVaultPlugin,
        onOpenOperationDestination = { path ->
            if (path == null) navController.navigate(AppRoutes.Trash)
            else actions.navigateToBrowser(AppRoutes.Main(initialPage = BROWSER_PAGE, path = path, restorePersistentLocation = false))
        },
        onPlayVideo = { session ->
            navController.navigate(AppRoutes.VideoViewer(GlobalVideoPlaybackSessions.register(session)))
        },
        packageInstaller = { grant, dismiss ->
            AppApkInstallerDialog(
                target = AppFileOpenResolution.InstallApk(
                    path = grant.displayName, contentUri = grant.contentUri, displayName = grant.displayName
                ),
                onDismiss = dismiss,
                cleanupWhenDisposed = true
            )
        }
    )
    registerActivityLogRoute(
        enterTransition = transitions.utilityEnter,
        exitTransition = transitions.utilityExit,
        popEnterTransition = transitions.utilityPopEnter,
        popExitTransition = transitions.utilityPopExit,
        onNavigateBack = { navController.popBackStack() }
    )
    registerStorageCleanerRoute(
        navController = navController,
        enterTransition = transitions.utilityEnter,
        exitTransition = transitions.utilityExit,
        popEnterTransition = transitions.utilityPopEnter,
        popExitTransition = transitions.utilityPopExit,
        onNavigateBack = { navController.popBackStack() },
        onDestination = actions.destinationMappers.storageCleaner::map,
        onFeedback = onFeedback
    )
    registerSettingsRoute(
        enterTransition = transitions.utilityEnter,
        exitTransition = transitions.utilityExit,
        popEnterTransition = transitions.utilityPopEnter,
        popExitTransition = transitions.utilityPopExit,
        currentUiPreferences = currentUiPreferences,
        onThemeChange = onThemeChange,
        onNavigateBack = { navController.popBackStack() },
        onDestination = { destination ->
            when (destination) {
                SettingsDestination.StorageManagement -> {
                    navController.navigate(AppRoutes.StorageManagement)
                }
                SettingsDestination.Plugins -> navController.navigate(AppRoutes.Plugins)
                SettingsDestination.About -> navController.navigate(AppRoutes.About)
            }
        },
        onRestartApp = onRestartApp
    )
    registerPluginsRoute(
        enterTransition = transitions.utilityEnter,
        exitTransition = transitions.utilityExit,
        popEnterTransition = transitions.utilityPopEnter,
        popExitTransition = transitions.utilityPopExit,
        onNavigateBack = { navController.popBackStack() },
        onInstallUpdate = actions::openPath
    )
    registerStorageManagementRoute(
        enterTransition = transitions.utilityEnter,
        exitTransition = transitions.utilityExit,
        popEnterTransition = transitions.utilityPopEnter,
        popExitTransition = transitions.utilityPopExit,
        onNavigateBack = { navController.popBackStack() }
    )
    depthComposable<AppRoutes.About>(
        enterTransition = transitions.utilityEnter,
        exitTransition = transitions.utilityExit,
        popEnterTransition = transitions.utilityPopEnter,
        popExitTransition = transitions.utilityPopExit
    ) {
        AboutScreen(
            onNavigateBack = { navController.popBackStack() },
            onNavigateToLicenses = { navController.navigate(AppRoutes.Licenses) },
            onInstallUpdate = actions::openPath,
            onFeedback = onFeedback
        )
    }
    depthComposable<AppRoutes.Licenses>(
        enterTransition = transitions.utilityEnter,
        exitTransition = transitions.utilityExit,
        popEnterTransition = transitions.utilityPopEnter,
        popExitTransition = transitions.utilityPopExit
    ) {
        LicensesScreen(onNavigateBack = { navController.popBackStack() })
    }
    registerQuickAccessRoute(
        enterTransition = transitions.utilityEnter,
        exitTransition = transitions.utilityExit,
        popEnterTransition = transitions.utilityPopEnter,
        popExitTransition = transitions.utilityPopExit,
        onNavigateBack = { navController.popBackStack() },
        onDestination = actions.destinationMappers.quickAccess::map
    )
}
