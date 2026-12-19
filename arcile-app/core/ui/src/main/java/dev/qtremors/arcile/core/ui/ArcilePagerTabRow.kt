package dev.qtremors.arcile.core.ui

import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import dev.qtremors.arcile.core.ui.theme.ArcileMotion
import kotlinx.coroutines.launch

/**
 * Tabs over a [androidx.compose.foundation.pager.HorizontalPager]. A tap selects at once and
 * springs the pager to its page; a swipe turns it. The indicator is Material's own, which moves
 * on the theme's expressive spring.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArcilePagerTabRow(
    pagerState: PagerState,
    titles: List<String>,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val pageSpring = ArcileMotion.rememberSpatialSpring<Float>()
    // The page being headed for, so the tab answers the tap rather than the halfway point.
    val selected = pagerState.targetPage
    PrimaryTabRow(selectedTabIndex = selected, modifier = modifier) {
        titles.forEachIndexed { index, title ->
            ExpressiveTab(
                selected = selected == index,
                onClick = { scope.launch { pagerState.animateScrollToPage(index, animationSpec = pageSpring) } },
                index = index,
                selectedIndex = selected,
                text = { Text(title) }
            )
        }
    }
}
