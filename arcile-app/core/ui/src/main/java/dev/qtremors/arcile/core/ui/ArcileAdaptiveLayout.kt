package dev.qtremors.arcile.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Width at which a page gets a second pane (the Material expanded window class). */
val ExpandedLayoutMinWidth: Dp = 840.dp

/** Widest a single column of rows grows on large screens before it centers. */
val ReadableContentMaxWidth: Dp = 720.dp

/** Widest a page of cards and grids, such as Home, grows before it centers. */
val WideContentMaxWidth: Dp = 840.dp

/** Width of the list pane when a page shows list and detail side by side. */
val ListPaneWidth: Dp = 360.dp

/**
 * Side inset that centers a column of at most [maxWidth] inside [containerWidth],
 * never smaller than [minInset]. Use it as horizontal content padding so the whole
 * width still scrolls.
 */
fun readableHorizontalInset(
    containerWidth: Dp,
    minInset: Dp,
    maxWidth: Dp = ReadableContentMaxWidth
): Dp = maxOf(minInset, (containerWidth - maxWidth) / 2)

/** Whether a container of [width] is wide enough for list and detail side by side. */
fun isExpandedLayoutWidth(width: Dp): Boolean = width >= ExpandedLayoutMinWidth

/**
 * Measures the space a page gets and hands its width to [content], so the page can
 * center its column or split into panes without reading the whole window size.
 */
@Composable
fun ArcileAdaptiveContainer(
    modifier: Modifier = Modifier,
    content: @Composable (containerWidth: Dp) -> Unit
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        content(maxWidth)
    }
}

/**
 * A full-width [LazyColumn] whose rows center at [ReadableContentMaxWidth] on large screens.
 * The side space stays part of the list, so it scrolls from anywhere.
 */
@Composable
fun ReadableLazyColumn(
    modifier: Modifier = Modifier,
    minHorizontalPadding: Dp,
    topPadding: Dp,
    bottomPadding: Dp,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    state: LazyListState = rememberLazyListState(),
    maxContentWidth: Dp = ReadableContentMaxWidth,
    content: LazyListScope.() -> Unit
) {
    ArcileAdaptiveContainer(modifier = modifier) { containerWidth ->
        val inset = readableHorizontalInset(containerWidth, minHorizontalPadding, maxContentWidth)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = state,
            contentPadding = PaddingValues(
                start = inset,
                end = inset,
                top = topPadding,
                bottom = bottomPadding
            ),
            verticalArrangement = verticalArrangement,
            content = content
        )
    }
}
