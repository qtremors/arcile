package dev.qtremors.arcile.feature.quickaccess

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.qtremors.arcile.core.storage.domain.PinnedFileDetails
import dev.qtremors.arcile.core.storage.domain.QuickAccessItem
import dev.qtremors.arcile.core.storage.domain.QuickAccessType
import dev.qtremors.arcile.feature.quickaccess.QuickAccessState
import dev.qtremors.arcile.feature.quickaccess.QuickAccessScreen
import dev.qtremors.arcile.feature.quickaccess.QuickAccessActions
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class QuickAccessScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun quickAccessScreen_rendersSections() {
        val items = listOf(
            QuickAccessItem("1", "Downloads", "/downloads", QuickAccessType.STANDARD, isPinned = true),
            QuickAccessItem("2", "WhatsApp", "/storage/emulated/0/Android/media/com.whatsapp/WhatsApp/Media", QuickAccessType.STANDARD, isPinned = true),
            QuickAccessItem("3", "Work", "/work", QuickAccessType.CUSTOM, isPinned = true),
            QuickAccessItem("4", "Android Data", "uri://data", QuickAccessType.SAF_TREE, isPinned = true)
        )

        composeTestRule.setContent {
            QuickAccessScreen(
                state = QuickAccessState(items = items, isLoading = false),
                actions = testActions()
            )
        }

        // Folders is the first tab; every folder shortcut sits there under its kind.
        composeTestRule.onNodeWithText("Folders").assertIsDisplayed()
        composeTestRule.onNodeWithText("Files").assertIsDisplayed()
        composeTestRule.onNodeWithText("Home Screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("Custom Folders").assertIsDisplayed()

        // Verify labels are displayed
        composeTestRule.onNodeWithText("Downloads").assertIsDisplayed()
        composeTestRule.onNodeWithText("WhatsApp").assertIsDisplayed()
        composeTestRule.onNodeWithText("Work").assertIsDisplayed()
        composeTestRule.onNodeWithText("Android Data").assertIsDisplayed()
    }

    @Test
    fun quickAccessScreen_clickItem_triggersNavigation() {
        var navigatedPath = ""
        val items = listOf(
            QuickAccessItem("1", "Downloads", "/downloads", QuickAccessType.STANDARD, isPinned = true)
        )

        composeTestRule.setContent {
            QuickAccessScreen(
                state = QuickAccessState(items = items, isLoading = false),
                actions = testActions(navigateToPath = { navigatedPath = it })
            )
        }

        // Click on the item (label or whole area)
        composeTestRule.onNodeWithText("Downloads").performClick()

        // Verify navigation callback was triggered
        assert(navigatedPath == "/downloads")
    }

    @Test
    fun quickAccessScreen_toggleShowOnHome_triggersToggleCallback() {
        var toggledItem: QuickAccessItem? = null
        val item = QuickAccessItem("1", "Downloads", "/downloads", QuickAccessType.STANDARD, isPinned = true)

        composeTestRule.setContent {
            QuickAccessScreen(
                state = QuickAccessState(items = listOf(item), isLoading = false),
                actions = testActions(togglePin = { toggledItem = it })
            )
        }

        composeTestRule.onNodeWithContentDescription("Downloads Show on Home").performClick()

        assert(toggledItem == item)
    }

    @Test
    fun quickAccessScreen_moveControl_persistsImmediately() {
        var movedItemId = ""
        var movedDirection = 0
        val items = listOf(
            QuickAccessItem("1", "Downloads", "/downloads", QuickAccessType.STANDARD, isPinned = true),
            QuickAccessItem("2", "Music", "/music", QuickAccessType.STANDARD, isPinned = true)
        )

        composeTestRule.setContent {
            QuickAccessScreen(
                state = QuickAccessState(items = items, isLoading = false),
                actions = testActions(
                    movePinnedItem = { id, direction ->
                        movedItemId = id
                        movedDirection = direction
                    }
                )
            )
        }

        // Reordering lives on the Home Screen tab, in Home's order.
        composeTestRule.onNodeWithText("Home Screen").performClick()
        composeTestRule.onNodeWithContentDescription("Move Downloads down").performClick()

        assert(movedItemId == "1")
        assert(movedDirection == 1)
    }

    @Test
    fun quickAccessScreen_filesTab_showsDetailsAndMarksMissingFiles() {
        val items = listOf(
            QuickAccessItem("f1", "notes.txt", "/storage/emulated/0/Documents/notes.txt", QuickAccessType.FILE, isPinned = false),
            QuickAccessItem("f2", "gone.pdf", "/storage/emulated/0/Documents/gone.pdf", QuickAccessType.FILE, isPinned = false)
        )

        composeTestRule.setContent {
            QuickAccessScreen(
                state = QuickAccessState(
                    items = items,
                    isLoading = false,
                    fileDetails = mapOf(
                        "/storage/emulated/0/Documents/notes.txt" to PinnedFileDetails(size = 78, lastModified = 0L),
                        "/storage/emulated/0/Documents/gone.pdf" to null
                    )
                ),
                actions = testActions()
            )
        }

        composeTestRule.onNodeWithText("Files").performClick()
        composeTestRule.onNodeWithText("notes.txt").assertIsDisplayed()
        composeTestRule.onNodeWithText("Documents", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Not found").assertIsDisplayed()
    }
}

private fun testActions(
    navigateToPath: (String) -> Unit = {},
    togglePin: (QuickAccessItem) -> Unit = {},
    movePinnedItem: (String, Int) -> Unit = { _, _ -> }
) = QuickAccessActions(
    navigateBack = {},
    navigateToPath = navigateToPath,
    openFile = {},
    navigateToSaf = {},
    navigateToRestrictedFolder = {},
    togglePin = togglePin,
    removeItem = {},
    addCustomFolder = { _, _ -> },
    chooseFolder = {},
    addFilesShortcut = {},
    addAndroidDataShortcut = {},
    addAndroidObbShortcut = {},
    movePinnedItem = movePinnedItem
)
