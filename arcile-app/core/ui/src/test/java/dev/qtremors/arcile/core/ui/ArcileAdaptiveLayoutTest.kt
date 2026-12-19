package dev.qtremors.arcile.core.ui

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArcileAdaptiveLayoutTest {

    @Test
    fun phoneWidthKeepsMinimumInset() {
        assertEquals(16.dp, readableHorizontalInset(containerWidth = 411.dp, minInset = 16.dp))
    }

    @Test
    fun wideContainerCentersReadableColumn() {
        assertEquals(240.dp, readableHorizontalInset(containerWidth = 1200.dp, minInset = 16.dp))
    }

    @Test
    fun zeroMinimumStillCentersOnWideContainers() {
        assertEquals(0.dp, readableHorizontalInset(containerWidth = 600.dp, minInset = 0.dp))
        assertEquals(40.dp, readableHorizontalInset(containerWidth = 800.dp, minInset = 0.dp))
    }

    @Test
    fun wideContentCentersAtItsOwnMaximum() {
        assertEquals(220.dp, readableHorizontalInset(1280.dp, 0.dp, WideContentMaxWidth))
    }

    @Test
    fun expandedLayoutStartsAtExpandedWindowClass() {
        assertFalse(isExpandedLayoutWidth(839.dp))
        assertTrue(isExpandedLayoutWidth(840.dp))
    }
}
