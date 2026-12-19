package dev.qtremors.arcile.core.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridScope
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.qtremors.arcile.core.ui.theme.ExpressiveShapes
import dev.qtremors.arcile.core.ui.theme.sheet

/** Width of a supporting pane (details, now playing) beside the main content. */
val SupportingPaneWidth: Dp = 360.dp

/** Widest a sheet grows when it opens as a dialog on a large screen. */
val SheetDialogMaxWidth: Dp = 560.dp

/**
 * Canonical list-detail layout. With room for both, the list keeps [listPaneWidth] and the
 * detail fills the rest. Without it, only one pane shows: the detail when [detailOpen].
 */
@Composable
fun ArcileListDetailLayout(
    detailOpen: Boolean,
    modifier: Modifier = Modifier,
    listPaneWidth: Dp = ListPaneWidth,
    list: @Composable (isSplit: Boolean) -> Unit,
    detail: @Composable (isSplit: Boolean) -> Unit
) {
    ArcileAdaptiveContainer(modifier = modifier) { containerWidth ->
        if (isExpandedLayoutWidth(containerWidth)) {
            Row {
                Box(modifier = Modifier.width(listPaneWidth).fillMaxHeight()) { list(true) }
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) { detail(true) }
            }
        } else if (detailOpen) {
            detail(false)
        } else {
            list(false)
        }
    }
}

/**
 * Canonical supporting-pane layout. With room, [supporting] sits beside [main] while
 * [supportingVisible]. Without room, only [main] shows and the caller keeps its compact
 * presentation (a sheet or a separate page) for the supporting content.
 */
@Composable
fun ArcileSupportingPaneLayout(
    supportingVisible: Boolean,
    modifier: Modifier = Modifier,
    supportingPaneWidth: Dp = SupportingPaneWidth,
    main: @Composable (isSplit: Boolean) -> Unit,
    supporting: @Composable () -> Unit
) {
    ArcileAdaptiveContainer(modifier = modifier) { containerWidth ->
        val split = isExpandedLayoutWidth(containerWidth)
        if (split && supportingVisible) {
            Row {
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) { main(true) }
                Box(modifier = Modifier.width(supportingPaneWidth).fillMaxHeight()) { supporting() }
            }
        } else {
            main(split)
        }
    }
}

/** Widest a two-column feed grows before it centers. */
val FeedMaxWidth: Dp = 1200.dp

/**
 * Canonical feed layout: one column on phones, two side by side on large screens, filled in
 * order into whichever column is shorter. Sections that must span both use
 * `StaggeredGridItemSpan.FullLine`.
 */
@Composable
fun ArcileAdaptiveFeed(
    modifier: Modifier = Modifier,
    minHorizontalPadding: Dp,
    topPadding: Dp,
    bottomPadding: Dp,
    verticalSpacing: Dp,
    columnSpacing: Dp = 16.dp,
    content: LazyStaggeredGridScope.(columns: Int) -> Unit
) {
    ArcileAdaptiveContainer(modifier = modifier) { containerWidth ->
        val columns = if (isExpandedLayoutWidth(containerWidth)) 2 else 1
        val maxWidth = if (columns > 1) FeedMaxWidth else ReadableContentMaxWidth
        val inset = readableHorizontalInset(containerWidth, minHorizontalPadding, maxWidth)
        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Fixed(columns),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = inset,
                end = inset,
                top = topPadding,
                bottom = bottomPadding
            ),
            verticalItemSpacing = verticalSpacing,
            horizontalArrangement = Arrangement.spacedBy(columnSpacing)
        ) {
            content(columns)
        }
    }
}

/** Whether the current window is wide enough for large-screen presentation. */
@Composable
fun isExpandedWindow(): Boolean {
    val windowInfo = LocalWindowInfo.current
    val widthDp = with(LocalDensity.current) { windowInfo.containerSize.width.toDp() }
    return isExpandedLayoutWidth(widthDp)
}

/**
 * A modal sheet that fits the screen: a bottom sheet on phones, a centered dialog on large
 * screens, where a full-width bottom sheet would leave content far from where it was opened.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArcileModalSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(),
    shape: Shape = ExpressiveShapes.sheet,
    containerColor: Color = BottomSheetDefaults.ContainerColor,
    dragHandle: @Composable (() -> Unit)? = { BottomSheetDefaults.DragHandle() },
    content: @Composable ColumnScope.() -> Unit
) {
    if (isExpandedWindow()) {
        val windowHeight = with(LocalDensity.current) {
            LocalWindowInfo.current.containerSize.height.toDp()
        }
        Dialog(
            onDismissRequest = onDismissRequest,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = containerColor,
                modifier = modifier
                    .padding(24.dp)
                    .widthIn(max = SheetDialogMaxWidth)
                    .fillMaxWidth()
                    .heightIn(max = windowHeight * 0.85f)
            ) {
                CompositionLocalProvider(LocalCompactRows provides true) {
                    Column(
                        modifier = Modifier.padding(top = 24.dp, bottom = 16.dp),
                        horizontalAlignment = Alignment.Start,
                        content = content
                    )
                }
            }
        }
    } else {
        ModalBottomSheet(
            onDismissRequest = onDismissRequest,
            modifier = modifier,
            sheetState = sheetState,
            shape = shape,
            containerColor = containerColor,
            dragHandle = dragHandle
        ) {
            CompositionLocalProvider(LocalCompactRows provides true) {
                Column(content = content)
            }
        }
    }
}
