package dev.qtremors.arcile.feature.browser.ui

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import dev.qtremors.arcile.core.storage.domain.FileViewMode
import dev.qtremors.arcile.feature.browser.BrowserScrollPosition
import dev.qtremors.arcile.feature.browser.BrowserUiState
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BrowserScrollEffects(
    state: BrowserUiState,
    scroll: BrowserScrollBindings,
    resumeRestoreTick: Int,
    topAppBarState: TopAppBarState
) {
    val displayedFiles = state.displayState.visibleFiles
    val pendingRevealIndex = remember(
        scroll.pendingRevealFilePath,
        scroll.pendingRevealReady,
        displayedFiles
    ) {
        scroll.pendingRevealFilePath
            ?.takeIf { scroll.pendingRevealReady }
            ?.let { revealPath -> displayedFiles.indexOfFirst { it.reference == revealPath } }
            ?.takeIf { it >= 0 }
    }
    val requestedFocusIndex = remember(scroll.requestedFocusPath, displayedFiles) {
        scroll.requestedFocusPath
            ?.let { focusPath -> displayedFiles.indexOfFirst { it.reference == focusPath } }
            ?.takeIf { it >= 0 }
    }
    var restoredScrollKey by remember { mutableStateOf<String?>(null) }
    var restoredResumeTick by remember { mutableIntStateOf(-1) }
    LaunchedEffect(
        scroll.positionKey,
        resumeRestoreTick,
        state.isLoading,
        displayedFiles.size,
        state.displayState.visibleListRows.size,
        state.displayState.visibleGridRows.size
    ) {
        if (!state.isLoading && scroll.requestedFocusPath == null) {
            val shouldRestore = restoredScrollKey != scroll.positionKey ||
                restoredResumeTick != resumeRestoreTick
            if (shouldRestore) {
                val savedPosition = scroll.savedPositionProvider(scroll.positionKey)
                if (savedPosition != null && displayedFiles.isNotEmpty()) {
                    scroll.restorePosition(state, savedPosition)
                } else if (displayedFiles.isNotEmpty()) {
                    // Only the view on screen: a lazy state that isn't laid out waits for its first
                    // layout before scrolling, which would stall this effect and the top bar below.
                    if (state.browserViewMode == FileViewMode.GRID) {
                        scroll.gridState.scrollToItem(0)
                    } else {
                        scroll.listState.scrollToItem(0)
                    }
                }
                // The top bar is shared across folders, so it follows the list being shown: open at
                // the top of a folder, collapsed when coming back to one scrolled down.
                val opensAtTop = savedPosition == null || savedPosition.isAtTop() || displayedFiles.isEmpty()
                if (opensAtTop) {
                    topAppBarState.heightOffset = 0f
                    topAppBarState.contentOffset = 0f
                } else if (topAppBarState.heightOffsetLimit != -Float.MAX_VALUE) {
                    // The limit is only known once the bar has been laid out.
                    topAppBarState.heightOffset = topAppBarState.heightOffsetLimit
                }
            }
            restoredScrollKey = scroll.positionKey
            restoredResumeTick = resumeRestoreTick
        }
    }
    LaunchedEffect(
        scroll.requestedFocusPath,
        requestedFocusIndex,
        state.browserViewMode,
        state.isLoading
    ) {
        val focusPath = scroll.requestedFocusPath
        val index = requestedFocusIndex
        if (!state.isLoading && focusPath != null && index != null) {
            if (state.browserViewMode == FileViewMode.GRID) {
                scroll.gridState.scrollToItem(index)
            } else {
                scroll.listState.scrollToItem(index)
            }
            scroll.onSavePosition(
                scroll.positionKey,
                BrowserScrollPosition(index, 0, index, 0)
            )
            restoredScrollKey = scroll.positionKey
            restoredResumeTick = resumeRestoreTick
            scroll.onFocusRevealed(focusPath)
        }
    }
    LaunchedEffect(
        scroll.pendingRevealFilePath,
        scroll.pendingRevealReady,
        displayedFiles.size,
        state.browserViewMode
    ) {
        val revealPath = scroll.pendingRevealFilePath
        val index = pendingRevealIndex
        if (scroll.pendingRevealReady && !revealPath.isNullOrBlank() && index != null) {
            val grid = state.browserViewMode == FileViewMode.GRID
            // Wait for the first layout: a row still fully on screen, like the one just tapped, stays put
            // instead of jumping to the top.
            snapshotFlow { scroll.hasLaidOut(grid) }.first { it }
            if (!scroll.isFullyShown(grid, revealPath)) {
                if (grid) scroll.gridState.scrollToItem(index) else scroll.listState.scrollToItem(index)
                scroll.onSavePosition(
                    scroll.positionKey,
                    BrowserScrollPosition(index, 0, index, 0)
                )
            }
            scroll.onConsumePendingReveal(revealPath)
            restoredScrollKey = scroll.positionKey
        }
    }
    LaunchedEffect(
        scroll.positionKey,
        state.displayState.visibleListRows.size,
        state.displayState.visibleGridRows.size,
        restoredScrollKey,
        scroll.listState,
        scroll.gridState
    ) {
        snapshotFlow {
            BrowserScrollCapture(
                hasRows = state.displayState.visibleListRows.isNotEmpty() ||
                    state.displayState.visibleGridRows.isNotEmpty(),
                isScrollInProgress = scroll.listState.isScrollInProgress ||
                    scroll.gridState.isScrollInProgress,
                position = BrowserScrollPosition(
                    listIndex = scroll.listState.firstVisibleItemIndex,
                    listOffset = scroll.listState.firstVisibleItemScrollOffset,
                    gridIndex = scroll.gridState.firstVisibleItemIndex,
                    gridOffset = scroll.gridState.firstVisibleItemScrollOffset
                )
            )
        }.distinctUntilChanged().collect { capture ->
            if (capture.hasRows && restoredScrollKey == scroll.positionKey) {
                if (
                    (!capture.isScrollInProgress && !capture.position.isAtTop()) ||
                    (capture.isScrollInProgress && capture.position.isAtTop())
                ) {
                    scroll.onSavePosition(scroll.positionKey, capture.position)
                } else {
                    scroll.savedPositionProvider(scroll.positionKey)
                        ?.takeUnless { it.isAtTop() }
                        ?.let { scroll.restorePosition(state, it) }
                }
            }
        }
    }
}

private suspend fun BrowserScrollBindings.restorePosition(
    state: BrowserUiState,
    position: BrowserScrollPosition
) {
    val listIndex = position.listIndex.coerceAtMost(
        state.displayState.visibleListRows.lastIndex.coerceAtLeast(0)
    )
    val gridIndex = position.gridIndex.coerceAtMost(
        state.displayState.visibleGridRows.lastIndex.coerceAtLeast(0)
    )
    if (state.browserViewMode == FileViewMode.GRID) {
        gridState.scrollToItem(gridIndex, position.gridOffset)
    } else {
        listState.scrollToItem(listIndex, position.listOffset)
    }
}

private data class BrowserScrollCapture(
    val hasRows: Boolean,
    val isScrollInProgress: Boolean,
    val position: BrowserScrollPosition
)

private fun BrowserScrollPosition.isAtTop(): Boolean =
    listIndex == 0 && listOffset == 0 && gridIndex == 0 && gridOffset == 0

private fun BrowserScrollBindings.hasLaidOut(grid: Boolean): Boolean =
    if (grid) gridState.layoutInfo.visibleItemsInfo.isNotEmpty() else listState.layoutInfo.visibleItemsInfo.isNotEmpty()

private fun BrowserScrollBindings.isFullyShown(grid: Boolean, key: String): Boolean = if (grid) {
    val info = gridState.layoutInfo
    info.visibleItemsInfo.firstOrNull { it.key == key }?.let { item ->
        item.offset.y >= info.viewportStartOffset && item.offset.y + item.size.height <= info.viewportEndOffset
    } ?: false
} else {
    val info = listState.layoutInfo
    info.visibleItemsInfo.firstOrNull { it.key == key }?.let { item ->
        item.offset >= info.viewportStartOffset && item.offset + item.size <= info.viewportEndOffset
    } ?: false
}
