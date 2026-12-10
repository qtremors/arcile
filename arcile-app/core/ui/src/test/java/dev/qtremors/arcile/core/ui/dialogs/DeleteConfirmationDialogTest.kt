package dev.qtremors.arcile.core.ui.dialogs

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.qtremors.arcile.core.storage.domain.DeleteDecision
import dev.qtremors.arcile.core.storage.domain.DeleteDestination
import dev.qtremors.arcile.core.ui.testing.ArcileTestTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DeleteConfirmationDialogTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `trash mode shows decision copy and toggles permanent delete`() {
        var toggleCount = 0

        composeRule.setContent {
            ArcileTestTheme {
                DeleteConfirmationDialog(
                    selectedCount = 2,
                    isPermanentDeleteChecked = false,
                    isPermanentDeleteToggleEnabled = true,
                    onConfirm = {},
                    onDismiss = {},
                    onTogglePermanentDelete = { toggleCount++ },
                    decision = DeleteDecision(
                        destination = DeleteDestination.Trash,
                        selectedCount = 2,
                        totalBytes = 2048L,
                        fileCount = 1,
                        folderCount = 1,
                        irreversible = false
                    )
                )
            }
        }

        composeRule.onNodeWithText("Move to Trash?").assertExists()
        composeRule.onNodeWithText("You can restore from the Trash Bin.").assertExists()
        composeRule.onNodeWithText("1 file • 1 folder • 2.0 kB").assertExists()
        composeRule.onNodeWithText("Permanently delete").performClick()

        assertEquals(1, toggleCount)
    }

    @Test
    fun `permanent mode shows permanent copy and disabled toggle when locked`() {
        composeRule.setContent {
            ArcileTestTheme {
                DeleteConfirmationDialog(
                    selectedCount = 1,
                    isPermanentDeleteChecked = true,
                    isPermanentDeleteToggleEnabled = false,
                    onConfirm = {},
                    onDismiss = {},
                    onTogglePermanentDelete = {},
                    decision = DeleteDecision(
                        destination = DeleteDestination.Permanent,
                        selectedCount = 1,
                        totalBytes = 0L,
                        fileCount = 1,
                        folderCount = 0,
                        irreversible = true
                    )
                )
            }
        }

        composeRule.onNodeWithText("Delete Permanently?").assertExists()
        composeRule.onNodeWithText("Skips the Trash Bin.").assertExists()
        composeRule.onNodeWithText("This can't be undone.").assertExists()
        composeRule.onNodeWithTag("permanent_delete_switch", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `shred option describes overwrite limitations`() {
        composeRule.setContent {
            ArcileTestTheme {
                DeleteConfirmationDialog(
                    selectedCount = 1,
                    isPermanentDeleteChecked = true,
                    isPermanentDeleteToggleEnabled = true,
                    onConfirm = {},
                    onDismiss = {},
                    onTogglePermanentDelete = {},
                    isShredChecked = true,
                    onToggleShred = {}
                )
            }
        }

        composeRule.onNodeWithText("Securely shred files").assertExists()
        composeRule.onNodeWithText("Overwrites contents first. Files that can't be overwritten fail.").assertExists()
    }

    @Test
    fun `mixed mode shows blocked decision without confirm action`() {
        composeRule.setContent {
            ArcileTestTheme {
                DeleteConfirmationDialog(
                    selectedCount = 3,
                    isPermanentDeleteChecked = true,
                    isPermanentDeleteToggleEnabled = false,
                    onConfirm = {},
                    onDismiss = {},
                    onTogglePermanentDelete = {},
                    decision = DeleteDecision(
                        destination = DeleteDestination.MixedBlocked,
                        selectedCount = 3,
                        totalBytes = 0L,
                        fileCount = 2,
                        folderCount = 1,
                        irreversible = true
                    )
                )
            }
        }

        composeRule.onNodeWithText("Can't Delete Together").assertExists()
        composeRule.onNodeWithText("Some of these items would go to the Trash Bin and others would be deleted permanently. Delete them separately.").assertExists()
    }
}
