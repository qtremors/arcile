package dev.qtremors.arcile.feature.storagecleaner.ui

import dev.qtremors.arcile.core.ui.TopBarActionGroup
import dev.qtremors.arcile.core.ui.ToolbarAction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.presentation.UiText
import dev.qtremors.arcile.core.storage.domain.CleanerGroupType
import dev.qtremors.arcile.core.ui.ArcileFeedbackEvent
import dev.qtremors.arcile.core.ui.ArcileFeedbackSeverity
import dev.qtremors.arcile.core.ui.ArcilePullRefreshIndicator
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.rememberArcileHaptics
import dev.qtremors.arcile.core.ui.withTapHaptic
import dev.qtremors.arcile.core.ui.theme.spacing
import dev.qtremors.arcile.feature.storagecleaner.StorageCleanerState
import androidx.compose.material3.IconButtonDefaults
import dev.qtremors.arcile.core.ui.ArcileLargeTopAppBar
import dev.qtremors.arcile.core.ui.arcileTopAppBarNestedScroll
import dev.qtremors.arcile.core.ui.arcileTopAppBarScrollBehavior
import dev.qtremors.arcile.core.ui.ReadableLazyColumn

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StorageCleanerScreen(
    state: StorageCleanerState,
    onNavigateBack: () -> Unit,
    onRefresh: () -> Unit,
    onOpenGroup: (CleanerGroupType) -> Unit = {},
    selectedGroup: CleanerGroupType? = null,
    onClearThumbnailCache: () -> Unit = {},
    onUndoClean: (List<String>) -> Unit = {},
    onClearMessages: () -> Unit,
    onUnignorePath: (String) -> Unit = {},
    onFeedback: (ArcileFeedbackEvent) -> Unit = {}
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val haptics = rememberArcileHaptics()
    var showIgnoredItems by rememberSaveable { mutableStateOf(false) }
    // The scan card shows progress once scanning starts; the spinner sat on its text.
    val isOverviewPullRefreshing = state.isPullToRefreshing && !state.isScanning &&
        state.scanningGroups == CleanerGroupType.entries.toSet()

    LaunchedEffect(state.successMessage) {
        state.successMessage?.let { message ->
            haptics.success()
            onFeedback(
                ArcileFeedbackEvent(
                    message = message.feedbackText(),
                    severity = ArcileFeedbackSeverity.Success,
                    actionLabel = message.undoTrashIds.takeIf { it.isNotEmpty() }?.let {
                        UiText.StringResource(R.string.undo)
                    },
                    onAction = message.undoTrashIds.takeIf { it.isNotEmpty() }?.let { ids ->
                        { onUndoClean(ids) }
                    }
                )
            )
            onClearMessages()
        }
    }
    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let { message ->
            onFeedback(
                ArcileFeedbackEvent(
                    message = message.takeIf { it.isNotBlank() }?.let(UiText::Dynamic)
                        ?: UiText.StringResource(R.string.clean_failed),
                    severity = ArcileFeedbackSeverity.Error
                )
            )
            onClearMessages()
        }
    }

    Scaffold(
        modifier = Modifier.arcileTopAppBarNestedScroll(scrollBehavior),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ArcileLargeTopAppBar(
                title = { Text(stringResource(R.string.storage_cleaner_title)) },
                navigationIcon = {
                    IconButton(
                        onClick = withTapHaptic(onNavigateBack),
                        shapes = IconButtonDefaults.shapes()
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                actions = {
                    TopBarActionGroup(
                        actions = listOf(
                            ToolbarAction(
                                // It opens the ignored list, not settings.
                                icon = Icons.Default.VisibilityOff,
                                contentDescription = stringResource(R.string.cleaner_ignored_items),
                                onClick = { showIgnoredItems = true }
                            )
                        )
                    )
                },
                scrollBehavior = arcileTopAppBarScrollBehavior(scrollBehavior)
            )
        }
    ) { padding ->
        val pullRefreshState = rememberPullToRefreshState()
        PullToRefreshBox(
            isRefreshing = isOverviewPullRefreshing,
            onRefresh = {
                if (!state.isScanning && !state.isCleaning) onRefresh()
            },
            state = pullRefreshState,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding()),
            indicator = {
                ArcilePullRefreshIndicator(
                    isRefreshing = isOverviewPullRefreshing,
                    state = pullRefreshState
                )
            }
        ) {
            ReadableLazyColumn(
                minHorizontalPadding = 0.dp,
                topPadding = 12.dp,
                bottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
                    MaterialTheme.spacing.screenGutter,
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
            ) {
                if (state.isScanning) {
                    item {
                        CleanerScanStatus(
                            progress = state.scanProgress,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
                if (state.isPartial) {
                    item {
                        Text(
                            text = stringResource(R.string.cleaner_partial_results),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
                item {
                    CleanerThumbnailCacheCard(
                        state = state.thumbnailCache,
                        onClear = onClearThumbnailCache,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                    )
                }
                itemsIndexed(CleanerGroupType.entries, key = { _, type -> type.name }) { index, type ->
                    CleanerCategoryCard(
                        group = state.group(type),
                        index = index,
                        count = CleanerGroupType.entries.size,
                        modifier = Modifier.padding(horizontal = 16.dp),
                        isScanning = type in state.scanningGroups,
                        // The scan card above carries the numbers; cards only say they're scanning.
                        scanProgress = null,
                        isLoaded = type in state.loadedGroups,
                        isRestoring = state.isRestoringCache,
                        isStale = type in state.staleGroups,
                        selected = type == selectedGroup,
                        onClick = { onOpenGroup(type) }
                    )
                }
            }
        }
    }

    if (showIgnoredItems) {
        IgnoredItemsDialog(
            ignoredPaths = state.rules.ignoredPaths,
            onUnignorePath = onUnignorePath,
            onDismiss = { showIgnoredItems = false }
        )
    }
}
