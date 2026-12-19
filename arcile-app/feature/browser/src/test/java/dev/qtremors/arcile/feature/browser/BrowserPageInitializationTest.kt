package dev.qtremors.arcile.feature.browser

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowserPageInitializationTest {
    @Test
    fun `unfocused pane beside the focused one loads`() {
        assertTrue(
            shouldInitializeBrowserPage(isOnScreen = true, renderContent = true, requestedWhileComposed = false)
        )
    }

    @Test
    fun `off screen idle page waits`() {
        assertFalse(
            shouldInitializeBrowserPage(isOnScreen = false, renderContent = true, requestedWhileComposed = false)
        )
    }

    @Test
    fun `request made while composed loads off screen`() {
        assertTrue(
            shouldInitializeBrowserPage(isOnScreen = false, renderContent = true, requestedWhileComposed = true)
        )
    }

    @Test
    fun `headless page loads`() {
        assertTrue(
            shouldInitializeBrowserPage(isOnScreen = false, renderContent = false, requestedWhileComposed = false)
        )
    }
}
