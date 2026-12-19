package dev.qtremors.arcile.presentation.ui

import dev.qtremors.arcile.core.ui.theme.SecondPaneStart
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.toRoute
import dev.qtremors.arcile.core.storage.domain.FileCategories
import dev.qtremors.arcile.core.storage.domain.AppStartPage
import dev.qtremors.arcile.core.storage.domain.ActivityLogPage
import dev.qtremors.arcile.core.ui.ArcileFeedbackEvent
import dev.qtremors.arcile.feature.browser.BrowserDestination
import dev.qtremors.arcile.feature.home.HomeDestination
import dev.qtremors.arcile.navigation.AppRoutes
import dev.qtremors.arcile.core.ui.navigation.depthComposable

internal fun NavGraphBuilder.registerMainRoute(
    navController: NavHostController,
    actions: AppNavigationActions,
    appStartPage: AppStartPage,
    onAppStartPageChange: (AppStartPage) -> Unit,
    landscapeDualPaneEnabled: Boolean,
    secondPaneStart: SecondPaneStart,
    secondPaneFolder: String?,
    onRecordPageVisited: (ActivityLogPage, String?) -> Unit,
    onFeedback: (ArcileFeedbackEvent) -> Unit
) {
    depthComposable<AppRoutes.Main> { backStackEntry ->
        MainRoute(
            backStackEntry = backStackEntry,
            mainArgs = backStackEntry.toRoute(),
            hasPreviousRoute = navController.previousBackStackEntry != null,
            onHomeDestination = { destination ->
                handleHomeDestination(destination, navController, actions)
            },
            onBrowserDestination = { destination ->
                when (destination) {
                    BrowserDestination.ExitToPreviousRoute -> navController.popBackStack()
                    is BrowserDestination.OpenFile -> actions.openBrowserFile(
                        destination.path,
                        destination.surroundingFiles
                    )
                    is BrowserDestination.OpenFileWith -> actions.openFileWith(destination.path)
                    is BrowserDestination.OpenFileAs -> actions.openFileAs(destination.path, destination.type)
                    is BrowserDestination.SendToOnlyFiles -> actions.sendToOnlyFiles(destination.paths)
                    BrowserDestination.ExitToHome -> Unit
                }
            },
            onShareBrowserFiles = actions::shareKnownFiles,
            appStartPage = appStartPage,
            onAppStartPageChange = onAppStartPageChange,
            landscapeDualPaneEnabled = landscapeDualPaneEnabled,
            secondPaneStart = secondPaneStart,
            secondPaneFolder = secondPaneFolder,
            onRecordPageVisited = onRecordPageVisited,
            onFeedback = onFeedback
        )
    }
}

private fun handleHomeDestination(
    destination: HomeDestination,
    navController: NavHostController,
    actions: AppNavigationActions
) {
    when (destination) {
        is HomeDestination.OpenFile -> actions.openPathWithContext(
            destination.path,
            destination.context
        )
        is HomeDestination.BrowseCategory -> {
            when {
                isGalleryCategory(destination.name) -> {
                    navController.navigate(
                        AppRoutes.MediaGallery(
                            categoryId = FileCategories.find(destination.name)?.id?.value
                                ?: FileCategories.Images.id.value
                        )
                    ) {
                        popUpTo<AppRoutes.Main> { saveState = true }
                        launchSingleTop = true
                    }
                }
                isAudioCategory(destination.name) -> {
                    navController.navigate(AppRoutes.AudioLibrary()) {
                        popUpTo<AppRoutes.Main> { saveState = true }
                        launchSingleTop = true
                    }
                }
                isDocumentCategory(destination.name) -> {
                    navController.navigate(AppRoutes.DocumentLibrary()) {
                        popUpTo<AppRoutes.Main> { saveState = true }
                        launchSingleTop = true
                    }
                }
                isApkCategory(destination.name) -> {
                    navController.navigate(AppRoutes.ApkLibrary()) {
                        popUpTo<AppRoutes.Main> { saveState = true }
                        launchSingleTop = true
                    }
                }
                else -> {
                    navController.navigate(
                        AppRoutes.Category(
                            id = FileCategories.find(destination.name)?.id?.value
                                ?: destination.name
                        )
                    ) {
                        launchSingleTop = true
                    }
                }
            }
        }
        HomeDestination.Settings -> navController.navigate(AppRoutes.Settings)
        HomeDestination.Tools -> navController.navigate(AppRoutes.Tools) {
            popUpTo<AppRoutes.Main> { saveState = true }
            launchSingleTop = true
        }
        HomeDestination.About -> navController.navigate(AppRoutes.About)
        HomeDestination.Trash -> navController.navigate(AppRoutes.Trash) {
            popUpTo<AppRoutes.Main> { saveState = true }
            launchSingleTop = true
        }
        HomeDestination.RecentFiles -> navController.navigate(AppRoutes.RecentFiles()) {
            popUpTo<AppRoutes.Main> { saveState = true }
            launchSingleTop = true
        }
        HomeDestination.QuickAccess -> navController.navigate(AppRoutes.QuickAccess)
        is HomeDestination.ExternalFolder -> actions.openExternalFolder(destination.uri)
        is HomeDestination.StorageDashboard -> navController.navigate(
            AppRoutes.StorageDashboard(destination.volumeId)
        ) {
            popUpTo<AppRoutes.Main> { saveState = true }
            launchSingleTop = true
        }
        HomeDestination.Cleaner -> navController.navigate(AppRoutes.StorageCleaner) {
            popUpTo<AppRoutes.Main> { saveState = true }
            launchSingleTop = true
        }
        HomeDestination.ActivityLog -> navController.navigate(AppRoutes.ActivityLog) {
            popUpTo<AppRoutes.Main> { saveState = true }
            launchSingleTop = true
        }
        HomeDestination.OnlyFiles -> navController.navigate(AppRoutes.OnlyFiles())
        is HomeDestination.ShareRecentFile -> actions.shareKnownFilesAsync(
            listOf(destination.path),
            destination.context
        )
        HomeDestination.BrowseRoot,
        is HomeDestination.BrowsePath -> Unit
    }
}
