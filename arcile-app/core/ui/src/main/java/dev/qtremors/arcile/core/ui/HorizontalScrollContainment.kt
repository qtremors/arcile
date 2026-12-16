package dev.qtremors.arcile.core.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity

/**
 * Keeps a sideways-scrolling row's leftover drag and fling to itself. Without it, swiping past the
 * end of a row on Home turns the surrounding pager and drops the person into Browse. Vertical scroll
 * still passes through. Put it before the row's own scroll modifier so it sits above the scrollable.
 */
fun Modifier.containHorizontalScroll(): Modifier = nestedScroll(HorizontalScrollContainment)

private object HorizontalScrollContainment : NestedScrollConnection {
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
        Offset(available.x, 0f)

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity =
        Velocity(available.x, 0f)
}
