package dev.qtremors.arcile.feature.trash

import dev.qtremors.arcile.core.ui.arcileTopAppBarNestedScroll
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import dev.qtremors.arcile.core.ui.theme.spacing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import dev.qtremors.arcile.core.ui.ToolbarAction
import dev.qtremors.arcile.core.ui.withTapHaptic
import dev.qtremors.arcile.core.ui.SplitButtonGroup
import dev.qtremors.arcile.core.ui.ArcileFeedbackEvent
import dev.qtremors.arcile.core.ui.ArcileFeedbackSeverity
import dev.qtremors.arcile.core.ui.rememberArcileHaptics
import dev.qtremors.arcile.core.ui.theme.ExpressiveShapes
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import dev.qtremors.arcile.core.ui.SearchTopBar
import androidx.compose.material.icons.filled.Search
import androidx.compose.foundation.layout.height


import kotlinx.coroutines.delay
import androidx.compose.material3.ExtendedFloatingActionButton
import dev.qtremors.arcile.core.ui.ArcileLargeTopAppBar
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import dev.qtremors.arcile.feature.trash.TrashState
import dev.qtremors.arcile.core.ui.ArcilePullRefreshIndicator
import dev.qtremors.arcile.feature.trash.ui.EmptyTrashDialog

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.res.stringResource
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.presentation.UiText
import androidx.compose.material3.IconButtonDefaults

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun TrashScreen(
    state: TrashState,
    navigationActions: TrashNavigationActions,
    selectionActions: TrashSelectionActions,
    fileActions: TrashFileActions,
    restoreActions: TrashRestoreActions,
    deleteActions: TrashDeleteActions,
    presentationActions: TrashPresentationActions,
    feedbackActions: TrashFeedbackActions
) {
    val onNavigateBack = navigationActions.navigateBack
    val onToggleSelection = selectionActions.toggle
    val onClearSelection = selectionActions.clear
    val onSelectAll = selectionActions.selectAll
    val onOpenProperties = selectionActions.openProperties
    val onDismissProperties = selectionActions.dismissProperties
    val onOpenFile = fileActions.open
    val onOpenFileWith = fileActions.openWith
    val onShareSelected = fileActions.shareSelected
    val onRestoreSelected = restoreActions.restoreSelected
    val onRestoreItem = restoreActions.restoreItem
    val onDismissDestinationPicker = restoreActions.dismissDestinationPicker
    val onRestoreToDestination = restoreActions.restoreToDestination
    val onUndoLastRestore = restoreActions.undoLastRestore
    val onClearPendingRestoreUndo = restoreActions.clearPendingUndo
    val onEmptyTrash = deleteActions.emptyTrash
    val onPermanentlyDeleteSelected = deleteActions.permanentlyDeleteSelected
    val onDismissPermanentDelete = deleteActions.dismissPermanentDelete
    val onSearchQueryChange = presentationActions.searchQueryChange
    val onClearSearch = presentationActions.clearSearch
    val onSortChange = presentationActions.sortChange
    val onFilterChange = presentationActions.filterChange
    val onRefresh = presentationActions.refresh
    val onClearError = feedbackActions.clearError
    val onClearSnackbarMessage = feedbackActions.clearSnackbarMessage
    val onFeedback = feedbackActions.feedback
    val haptics = rememberArcileHaptics()
    val isSelectionMode = state.selectedFiles.isNotEmpty()
    var showLoading by remember { mutableStateOf(false) }
    LaunchedEffect(state.isLoading) {
        if (state.isLoading) {
            delay(150)
            showLoading = true
        } else {
            showLoading = false
        }
    }

    var showEmptyTrashConfirmation by rememberSaveable { mutableStateOf(false) }
    var pendingRestoreItemId by rememberSaveable { mutableStateOf<String?>(null) }
    var showSearchBar by rememberSaveable { mutableStateOf(state.searchQuery.isNotBlank()) }

    LaunchedEffect(state.feedbackError) {
        state.feedbackError?.let { errorMsg ->
            haptics.error()
            onFeedback(ArcileFeedbackEvent(errorMsg, ArcileFeedbackSeverity.Error))
            onClearError()
        }
    }
    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let { message ->
            onFeedback(
                ArcileFeedbackEvent(
                    message = message,
                    severity = ArcileFeedbackSeverity.Success,
                    actionLabel = state.pendingRestoreUndoItems.takeIf { it.isNotEmpty() }?.let {
                        UiText.StringResource(R.string.undo)
                    },
                    onAction = state.pendingRestoreUndoItems.takeIf { it.isNotEmpty() }?.let {
                        { onUndoLastRestore() }
                    },
                    onDismiss = state.pendingRestoreUndoItems.takeIf { it.isNotEmpty() }?.let {
                        { onClearPendingRestoreUndo() }
                    }
                )
            )
            onClearSnackbarMessage()
        }
    }

    var backProgress by remember { mutableFloatStateOf(0f) }
    var isBackPredicting by remember { mutableStateOf(false) }

    PredictiveBackHandler(enabled = isSelectionMode || showSearchBar) { progressFlow ->
        isBackPredicting = true
        try {
            progressFlow.collect { backEvent ->
                backProgress = backEvent.progress
            }
            if (isSelectionMode) {
                onClearSelection()
            } else {
                showSearchBar = false
                onClearSearch()
            }
        } catch (e: Exception) {
            // Cancelled
        } finally {
            isBackPredicting = false
            backProgress = 0f
        }
    }


    val bottomContentPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
        (if (isSelectionMode) MaterialTheme.spacing.toolbarBottomGap else MaterialTheme.spacing.screenGutter)
    var showSortDialog by rememberSaveable { mutableStateOf(false) }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier.arcileTopAppBarNestedScroll(scrollBehavior),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {},
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        if (isBackPredicting) {
                            translationY = -backProgress * size.height
                            alpha = 1f - backProgress
                        }
                    }
            ) {
                if (showSearchBar) {
                    SearchTopBar(
                        query = state.searchQuery,
                        onQueryChange = onSearchQueryChange,
                        onClose = {
                            showSearchBar = false
                            onClearSearch()
                        },
                        placeholder = stringResource(R.string.search_trash_placeholder)
                    )
                } else {
                    ArcileLargeTopAppBar(
                        title = {
                            Text(
                                text = if (isSelectionMode) {
                                    // "2 selected • 232 kB", as in the browser.
                                    val count = androidx.compose.ui.res.pluralStringResource(R.plurals.selected_count, state.selectedFiles.size, state.selectedFiles.size)
                                    val bytes = state.trashFiles.filter { it.id in state.selectedFiles }.sumOf { it.fileModel.size }
                                    "$count • ${dev.qtremors.arcile.core.presentation.formatFileSize(androidx.compose.ui.platform.LocalContext.current, bytes)}"
                                } else stringResource(R.string.trash_bin),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        scrollBehavior = dev.qtremors.arcile.core.ui.arcileTopAppBarScrollBehavior(scrollBehavior, forceCompact = isSelectionMode),
                        navigationIcon = {
                            if (isSelectionMode) {
                                IconButton(
                                    onClick = withTapHaptic(onClearSelection),
                                    shapes = IconButtonDefaults.shapes()
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.clear_selection))
                                }
                            } else {
                                IconButton(
                                    onClick = withTapHaptic(onNavigateBack),
                                    shapes = IconButtonDefaults.shapes()
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                                }
                            }
                        },
                        actions = {
                            // Nothing to search or sort in an empty Trash.
                            if (!isSelectionMode && state.trashFiles.isNotEmpty()) {
                                val topActions = listOf(
                                    dev.qtremors.arcile.core.ui.ToolbarAction(
                                        icon = Icons.Default.Search,
                                        contentDescription = stringResource(R.string.action_search),
                                        onClick = { showSearchBar = true }
                                    ),
                                    dev.qtremors.arcile.core.ui.ToolbarAction(
                                        icon = Icons.AutoMirrored.Filled.Sort,
                                        contentDescription = stringResource(R.string.action_sort),
                                        onClick = { showSortDialog = true }
                                    )
                                )
                                dev.qtremors.arcile.core.ui.SplitButtonGroup(
                                    actions = topActions,
                                    height = dev.qtremors.arcile.core.ui.TopBarActionSize,
                                    minWidth = dev.qtremors.arcile.core.ui.TopBarActionSize,
                                    modifier = Modifier.padding(end = dev.qtremors.arcile.core.ui.TopBarActionsEndPadding)
                                )
                            }
                        },
                        // Selection keeps the page's bar, as in the browser; the selected rows carry the color.
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color.Transparent,
                            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            titleContentColor = MaterialTheme.colorScheme.onSurface,
                            navigationIconContentColor = MaterialTheme.colorScheme.onSurface
                        )
                    )
                }
            }
        },
        bottomBar = {},
        floatingActionButton = {
            if (!isSelectionMode && state.trashFiles.isNotEmpty() && !showSearchBar) {
                ExtendedFloatingActionButton(
                    modifier = Modifier.navigationBarsPadding(),
                    text = { Text(stringResource(R.string.empty_trash)) },
                    icon = { Icon(Icons.Default.DeleteSweep, contentDescription = null) },
                    onClick = withTapHaptic { showEmptyTrashConfirmation = true },
                    shape = ExpressiveShapes.large,
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    expanded = true
                )
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = padding.calculateTopPadding())
            ) {
            if (!showSearchBar && state.trashFiles.isNotEmpty()) {
                TrashFilterRow(
                    selected = state.filter,
                    onFilterChange = onFilterChange
                )
            }

            if (onRefresh != null) {
                val pullRefreshState = rememberPullToRefreshState()
                PullToRefreshBox(
                    isRefreshing = state.isLoading,
                    onRefresh = onRefresh,
                    state = pullRefreshState,
                    modifier = Modifier.weight(1f),
                    indicator = {
                        ArcilePullRefreshIndicator(
                            isRefreshing = state.isLoading,
                            state = pullRefreshState
                        )
                    }
                ) {
                    TrashBody(
                        state = state,
                        showLoading = showLoading,
                        showSearchBar = showSearchBar,
                        bottomContentPadding = bottomContentPadding,
                        onToggleSelection = onToggleSelection,
                        onOpenFile = onOpenFile,
                        onRequestRestore = { pendingRestoreItemId = it }
                    )
                }
            } else {
                Box(modifier = Modifier.weight(1f)) {
                    TrashBody(
                        state = state,
                        showLoading = showLoading,
                        showSearchBar = showSearchBar,
                        bottomContentPadding = bottomContentPadding,
                        onToggleSelection = onToggleSelection,
                        onOpenFile = onOpenFile,
                        onRequestRestore = { pendingRestoreItemId = it }
                    )
                }
            }
            }

            TrashSelectionToolbar(
                isVisible = isSelectionMode,
                isBackPredicting = isBackPredicting,
                backProgress = backProgress,
                contentPadding = padding,
                selectedItems = state.trashFiles
                    .filter { it.id in state.selectedFiles }
                    .map { it.fileModel },
                actions = TrashSelectionToolbarActions(
                    selectAll = onSelectAll,
                    restore = onRestoreSelected,
                    deletePermanently = deleteActions.requestPermanentDelete,
                    open = onOpenFile,
                    openWith = onOpenFileWith,
                    share = onShareSelected,
                    openProperties = onOpenProperties
                )
            )
        }

        if (showEmptyTrashConfirmation) {
            EmptyTrashDialog(
                items = state.trashFiles,
                onDismissRequest = { showEmptyTrashConfirmation = false },
                onConfirm = {
                    showEmptyTrashConfirmation = false
                    onEmptyTrash()
                }
            )
        }

        state.trashFiles.firstOrNull { it.id == pendingRestoreItemId }?.let { item ->
            RestoreItemDialog(
                item = item,
                onDismiss = { pendingRestoreItemId = null },
                onConfirm = {
                    pendingRestoreItemId = null
                    onRestoreItem(item.id)
                }
            )
        }

        if (state.showPermanentDeleteConfirmation) {
            val selected = state.trashFiles.filter { it.id in state.selectedFiles }
            dev.qtremors.arcile.core.ui.dialogs.DeleteConfirmationDialog(
                selectedCount = selected.size,
                isPermanentDeleteChecked = true,
                isPermanentDeleteToggleEnabled = false,
                onConfirm = onPermanentlyDeleteSelected,
                onDismiss = onDismissPermanentDelete,
                onTogglePermanentDelete = {},
                // Real files, folders and size; nothing to switch, since it's already in Trash.
                decision = dev.qtremors.arcile.core.storage.domain.DeleteDecision(
                    destination = dev.qtremors.arcile.core.storage.domain.DeleteDestination.Permanent,
                    selectedCount = selected.size,
                    totalBytes = selected.sumOf { it.fileModel.size },
                    fileCount = selected.count { !it.fileModel.isDirectory },
                    folderCount = selected.count { it.fileModel.isDirectory },
                    irreversible = true
                ),
                showPermanentDeleteToggle = false,
                wording = dev.qtremors.arcile.core.ui.dialogs.DeleteDialogWording(
                    description = stringResource(R.string.trash_delete_permanently_description)
                )
            )
        }

        if (state.showDestinationPicker) {
            RestoreDestinationDialog(
                state = state,
                onDismiss = onDismissDestinationPicker,
                onRestore = onRestoreToDestination
            )
        }

        if (showSortDialog) {
            TrashSortDialog(
                selected = state.sortOption,
                onDismiss = { showSortDialog = false },
                onSelect = {
                    onSortChange(it)
                    showSortDialog = false
                }
            )
        }

        if (state.isPropertiesVisible) {
            TrashPropertiesDialog(
                properties = state.properties,
                onDismiss = onDismissProperties
            )
        }
    }
}

