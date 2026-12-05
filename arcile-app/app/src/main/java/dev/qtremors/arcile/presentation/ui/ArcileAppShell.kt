package dev.qtremors.arcile.presentation.ui

import android.net.Uri
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import dev.qtremors.arcile.core.ui.showArcileFeedback
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import dev.qtremors.arcile.AppLaunchContext
import dev.qtremors.arcile.AppLaunchMode
import dev.qtremors.arcile.navigation.AppRoutes
import androidx.compose.ui.res.stringResource
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.theme.UiPreferences
import androidx.compose.ui.platform.LocalContext
import dev.qtremors.arcile.core.ui.ArcileSnackbarHost
import dev.qtremors.arcile.core.ui.ArcileFeedbackEvent
import dev.qtremors.arcile.core.ui.ArcileFeedbackSeverity
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import dev.qtremors.arcile.core.storage.domain.FileOpenBehavior
import dev.qtremors.arcile.core.storage.domain.AppStartPage
import dev.qtremors.arcile.core.storage.domain.ActivityLogPage
import dev.qtremors.arcile.core.ui.LocalKeepAppBarsCollapsed
import dev.qtremors.arcile.feature.audio.AudioFeatureEntryPoint
import androidx.compose.material3.ButtonDefaults

private val FeedbackAboveActionsPadding = 88.dp

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun ArcileAppShell(
    appLaunchContext: AppLaunchContext,
    currentUiPreferences: UiPreferences,
    onThemeChange: (UiPreferences) -> Unit,
    onOpenFile: (String) -> Unit,
    onOpenFileWith: (String) -> Unit,
    onRecordFileOpened: (String) -> Unit,
    onRecordPageVisited: (ActivityLogPage, String?) -> Unit,
    keepAppBarsCollapsed: Boolean,
    fileOpenBehaviors: Map<String, FileOpenBehavior>,
    appStartPage: AppStartPage?,
    onAppStartPageChange: (AppStartPage) -> Unit,
    onRestartApp: () -> Unit
) {
    val navController = key(appLaunchContext.navigationSessionId) {
        rememberNavController()
    }
    var isColdLaunchResetting by remember(appLaunchContext.navigationSessionId) {
        mutableStateOf(appLaunchContext.mode == AppLaunchMode.ColdLauncher)
    }
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    // Match by serializer, not class name: R8 renames classes, but serial names are fixed at compile time.
    val audioLibraryIsCurrent = navBackStackEntry?.destination?.hasRoute<AppRoutes.AudioLibrary>() == true
    val feedbackOwnerId = navBackStackEntry?.id
    val context = LocalContext.current

    LaunchedEffect(navBackStackEntry?.id) {
        navBackStackEntry?.toActivityPageVisit()?.let { visit ->
            onRecordPageVisited(visit.page, visit.detail)
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val feedbackEvents = remember { MutableSharedFlow<OwnedFeedbackEvent>(extraBufferCapacity = 16) }
    val activeFeedbackOwnerId by rememberUpdatedState(feedbackOwnerId)
    val emitOwnedFeedback = remember(feedbackOwnerId) {
        { event: ArcileFeedbackEvent ->
            feedbackEvents.tryEmit(OwnedFeedbackEvent(feedbackOwnerId, event))
            Unit
        }
    }
    var currentFeedbackSeverity by remember { mutableStateOf(ArcileFeedbackSeverity.Info) }

    LaunchedEffect(feedbackEvents, context) {
        feedbackEvents.collect { owned ->
            val event = owned.event
            if (!owned.belongsTo(activeFeedbackOwnerId)) {
                event.onDismiss?.invoke()
                return@collect
            }
            currentFeedbackSeverity = event.severity
            snackbarHostState.showArcileFeedback(context, event)
        }
    }

    LaunchedEffect(feedbackOwnerId) {
        snackbarHostState.currentSnackbarData?.dismiss()
    }

    val coldLaunchPage = resolveColdLaunchPage(
        mode = appLaunchContext.mode,
        isColdLaunchResetting = isColdLaunchResetting,
        appStartPage = appStartPage
    )
    LaunchedEffect(appLaunchContext.navigationSessionId, coldLaunchPage) {
        if (coldLaunchPage != null) {
            navController.resetToColdLaunchPage(coldLaunchPage)
            isColdLaunchResetting = false
        }
    }

    CompositionLocalProvider(LocalKeepAppBarsCollapsed provides keepAppBarsCollapsed) {
        androidx.compose.animation.SharedTransitionLayout {
            CompositionLocalProvider(
                AudioFeatureEntryPoint.LocalSharedTransitionScope provides this@SharedTransitionLayout
            ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Scaffold(
                    bottomBar = {
                        if (!audioLibraryIsCurrent) {
                            AudioFeatureEntryPoint.MiniPlayer(this@SharedTransitionLayout)
                        }
                    },
                    snackbarHost = {
                        ArcileSnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier.padding(bottom = FeedbackAboveActionsPadding),
                            severityFor = { currentFeedbackSeverity }
                        )
                    },
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0)
                ) { padding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                    ) {
                        AppNavigationGraph(
                            navController = navController,
                            currentUiPreferences = currentUiPreferences,
                            onThemeChange = onThemeChange,
                            onOpenFile = onOpenFile,
                            onOpenFileWith = onOpenFileWith,
                            onRecordFileOpened = onRecordFileOpened,
                            onRecordPageVisited = onRecordPageVisited,
                            fileOpenBehaviors = fileOpenBehaviors,
                            appStartPage = appStartPage ?: AppStartPage.HOME,
                            onAppStartPageChange = onAppStartPageChange,
                            onRestartApp = onRestartApp,
                            enableStartupUpdateCheck = appLaunchContext.mode == AppLaunchMode.ColdLauncher &&
                                !isColdLaunchResetting,
                            onFeedback = emitOwnedFeedback
                        )
                        if (isColdLaunchResetting) {
                            Surface(
                                modifier = Modifier.fillMaxSize(),
                                color = MaterialTheme.colorScheme.background,
                                content = {}
                            )
                        }
                    }
                }
                AudioFeatureEntryPoint.ExpandedPlayer(this@SharedTransitionLayout)
            }
            }
        }
    }
}

/**
 * Replaces the back stack with Main on [page]. The NavHost sets the graph when the Scaffold content
 * composes, which can be after the caller's effect starts: a quick reopen has the start page ready
 * on the first frame. Reading `graph` before then throws, so this waits for the first back stack
 * entry, which exists as soon as the graph does.
 */
internal suspend fun NavHostController.resetToColdLaunchPage(page: Int) {
    currentBackStackEntryFlow.first()
    navigate(AppRoutes.Main(initialPage = page, restorePersistentLocation = true)) {
        popUpTo(graph.id) {
            inclusive = true
        }
        launchSingleTop = true
        restoreState = false
    }
}

internal fun resolveColdLaunchPage(
    mode: AppLaunchMode,
    isColdLaunchResetting: Boolean,
    appStartPage: AppStartPage?
): Int? {
    if (mode != AppLaunchMode.ColdLauncher || !isColdLaunchResetting) return null
    return when (appStartPage) {
        AppStartPage.HOME -> HOME_PAGE
        AppStartPage.BROWSER -> BROWSER_PAGE
        null -> null
    }
}

@Composable
fun PermissionRequestScreen(
    onRequestPermission: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.size(88.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Storage, contentDescription = null, modifier = Modifier.size(42.dp))
            }
        }
        Spacer(modifier = Modifier.height(28.dp))
        Text(
            text = stringResource(R.string.permission_recovery_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.storage_access_setup_description),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.PrivacyTip, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.size(12.dp))
            Text(
                text = stringResource(R.string.permission_recovery_note),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(32.dp))
        Button(
            onClick = onRequestPermission,
            modifier = Modifier.fillMaxWidth(),
            shapes = ButtonDefaults.shapes()
        ) {
            Icon(Icons.Default.Settings, contentDescription = null)
            Spacer(modifier = Modifier.size(8.dp))
            Text(stringResource(R.string.grant_permission))
        }
    }
}
