package dev.qtremors.arcile.feature.onboarding.ui

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import dev.qtremors.arcile.core.ui.theme.ArcileMotion
import dev.qtremors.arcile.core.ui.theme.UiPreferences
import dev.qtremors.arcile.feature.onboarding.OnboardingRestoreState
import dev.qtremors.arcile.feature.onboarding.OnboardingStep
import dev.qtremors.arcile.feature.onboarding.OnboardingUiState
import kotlin.math.absoluteValue

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun OnboardingScreen(
    state: OnboardingUiState,
    currentUiPreferences: UiPreferences,
    onThemeChange: (UiPreferences) -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit,
    onStepSelected: (OnboardingStep) -> Unit,
    onOpenStoragePermissionSettings: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    showOlderAndroidWarning: Boolean = false,
    restoreState: OnboardingRestoreState = OnboardingRestoreState.Idle,
    onChooseRestoreBackup: () -> Unit = {},
    onApplyRestoreBackup: () -> Unit = {},
    onDismissRestoreBackup: () -> Unit = {},
    onRestartApp: () -> Unit = {}
) {
    val steps = remember {
        arrayOf(
            OnboardingStep.WelcomeAndFeatures,
            OnboardingStep.SetupPermissions
        )
    }
    val pagerState = rememberPagerState(pageCount = { steps.size })

    // Sync Pager -> ViewModel
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect { page ->
            if (state.step != OnboardingStep.Done && state.step != steps[page]) {
                onStepSelected(steps[page])
            }
        }
    }

    // Sync ViewModel -> Pager
    LaunchedEffect(state.step) {
        val targetStep = if (state.step == OnboardingStep.Done) {
            OnboardingStep.SetupPermissions
        } else {
            state.step
        }
        val targetPage = steps.indexOf(targetStep)
        if (pagerState.currentPage != targetPage) {
            pagerState.animateScrollToPage(
                page = targetPage,
                animationSpec = ArcileMotion.tween(durationMillis = 420)
            )
        }
    }

    PredictiveBackHandler(enabled = pagerState.currentPage > 0) { progressFlow ->
        var completed = false
        try {
            progressFlow.collect { backEvent ->
                pagerState.scrollToPage(page = 0, pageOffsetFraction = 1f - backEvent.progress)
            }
            completed = true
            onBack()
        } finally {
            if (!completed) {
                pagerState.animateScrollToPage(1)
            }
        }
    }

    val isPermissionOrDonePage = state.step == OnboardingStep.SetupPermissions ||
                                 state.step == OnboardingStep.Done
                                 
    // Allow swiping unless they are blocked on a permission step
    val canSwipe = !isPermissionOrDonePage || state.canContinue

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            OnboardingHeader(
                state = state,
                stepsCount = steps.size,
                currentPage = pagerState.currentPage,
                onBack = onBack
            )
        },
        bottomBar = {
            OnboardingBottomBar(
                state = state,
                onNext = onNext
            )
        }
    ) { padding ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            userScrollEnabled = canSwipe,
            beyondViewportPageCount = 1
        ) { page ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                            .absoluteValue
                            .coerceIn(0f, 1f)
                        alpha = 1f - (pageOffset * 0.18f)
                        val scale = 1f - (pageOffset * 0.03f)
                        scaleX = scale
                        scaleY = scale
                    }
            ) {
                when (steps[page]) {
                    OnboardingStep.WelcomeAndFeatures -> OnboardingWelcomeAndFeatures()
                    OnboardingStep.SetupPermissions -> OnboardingSetupPermissions(
                        state = state,
                        currentUiPreferences = currentUiPreferences,
                        onThemeChange = onThemeChange,
                        restoreState = restoreState,
                        onChooseRestoreBackup = onChooseRestoreBackup,
                        onOpenStoragePermissionSettings = onOpenStoragePermissionSettings,
                        onRequestNotificationPermission = onRequestNotificationPermission,
                        showOlderAndroidWarning = showOlderAndroidWarning
                    )
                    OnboardingStep.Done -> Unit
                }
            }
        }
    }

    OnboardingRestoreDialog(
        state = restoreState,
        onApplyRestoreBackup = onApplyRestoreBackup,
        onDismissRestoreBackup = onDismissRestoreBackup,
        onRestartApp = onRestartApp
    )
}
