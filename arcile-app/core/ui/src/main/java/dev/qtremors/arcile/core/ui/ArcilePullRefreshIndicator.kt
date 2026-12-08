package dev.qtremors.arcile.core.ui

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BoxScope.ArcilePullRefreshIndicator(
    isRefreshing: Boolean,
    state: PullToRefreshState
) {
    // One tick when the pull crosses the point where letting go refreshes.
    val haptics = rememberArcileHaptics()
    val armed = !isRefreshing && state.distanceFraction >= 1f
    val wasArmed = remember { booleanArrayOf(false) }
    LaunchedEffect(armed) {
        if (armed && !wasArmed[0]) haptics.threshold()
        wasArmed[0] = armed
    }
    PullToRefreshDefaults.LoadingIndicator(
        state = state,
        isRefreshing = isRefreshing,
        modifier = Modifier.align(Alignment.TopCenter).zIndex(1f)
    )
}
