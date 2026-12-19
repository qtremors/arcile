package dev.qtremors.arcile.feature.onboarding.ui

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import dev.qtremors.arcile.feature.onboarding.OnboardingStep
import dev.qtremors.arcile.feature.onboarding.OnboardingUiState
import dev.qtremors.arcile.core.ui.backup.PreferencesBackupItem
import dev.qtremors.arcile.core.ui.backup.PreferencesBackupItemStatus
import dev.qtremors.arcile.feature.onboarding.OnboardingRestoreState
import dev.qtremors.arcile.feature.onboarding.ui.OnboardingScreen
import dev.qtremors.arcile.core.ui.testing.ArcileTestTheme
import dev.qtremors.arcile.core.ui.theme.UiPreferences
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class OnboardingScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `first launch shows merged info page without skip or restore header`() {
        composeRule.setContent {
            ArcileTestTheme {
                OnboardingScreen(
                    state = OnboardingUiState(),
                    currentUiPreferences = UiPreferences(),
                    onThemeChange = {},
                    onNext = {},
                    onBack = {},
                    onStepSelected = {},
                    onOpenStoragePermissionSettings = {},
                    onRequestNotificationPermission = {}
                )
            }
        }
        
        composeRule.onNodeWithText("Welcome to Arcile").assertExists()
        composeRule.onNodeWithText("All Your Storage").assertExists()
        composeRule.onNodeWithText("OnlyFiles Vaults").assertExists()
        composeRule.onNodeWithText("Offline by Design").assertExists()
        composeRule.onNodeWithText("Continue").assertIsEnabled()
        composeRule.onNodeWithText("Restore").assertDoesNotExist()
        composeRule.onNodeWithText("Skip").assertDoesNotExist()
        composeRule.onAllNodesWithTag("onboardingStepIndicator").assertCountEquals(2)
    }

    @Test
    fun `restore preview shows backed up preference groups`() {
        composeRule.setContent {
            ArcileTestTheme {
                OnboardingScreen(
                    state = OnboardingUiState(step = OnboardingStep.SetupPermissions),
                    currentUiPreferences = UiPreferences(),
                    onThemeChange = {},
                    onNext = {},
                    onBack = {},
                    onStepSelected = {},
                    onOpenStoragePermissionSettings = {},
                    onRequestNotificationPermission = {},
                    restoreState = OnboardingRestoreState.Preview(
                        items = listOf(
                            PreferencesBackupItem("theme", "Theme and appearance", PreferencesBackupItemStatus.WillRestore),
                            PreferencesBackupItem("utility_prefs", "Home tools", PreferencesBackupItemStatus.WillReset)
                        )
                    )
                )
            }
        }

        composeRule.onNodeWithText("Restore This Backup?").assertExists()
        composeRule.onNodeWithText("Theme and appearance").assertExists()
        composeRule.onNodeWithText("Home tools").assertExists()
        // Only the part that goes back to default is flagged.
        composeRule.onAllNodesWithText("Reset").assertCountEquals(1)
    }

    @Test
    fun `setup page asks for storage access until it is granted`() {
        var storageRequests = 0
        composeRule.setContent {
            ArcileTestTheme {
                OnboardingScreen(
                    state = OnboardingUiState(
                        step = OnboardingStep.SetupPermissions,
                        notificationPermissionRequired = true
                    ),
                    currentUiPreferences = UiPreferences(),
                    onThemeChange = {},
                    onNext = {},
                    onBack = {},
                    onStepSelected = {},
                    onOpenStoragePermissionSettings = { storageRequests++ },
                    onRequestNotificationPermission = {}
                )
            }
        }

        composeRule.onNodeWithText("Storage").assertExists()
        composeRule.onNodeWithText("Required to manage files").assertExists()
        composeRule.onNodeWithText("Notifications").assertExists()
        composeRule.onNodeWithText("Progress of long file operations").assertExists()
        composeRule.onNodeWithText("Restore backup").assertExists()
        composeRule.onNodeWithText("Theme mode").assertExists()
        composeRule.onNodeWithText("Accent color").assertExists()
        composeRule.onAllNodesWithText("Allow").assertCountEquals(2)
        composeRule.onNodeWithContentDescription("Back").assertExists()
        composeRule.onNodeWithText("Skip").assertDoesNotExist()
        // No dead Finish: the main button asks for the access it waits on.
        composeRule.onNodeWithText("Finish").assertDoesNotExist()
        composeRule.onNodeWithText("Allow storage access").performClick()
        assertEquals(1, storageRequests)
    }

    @Test
    fun `storage permission step enables finish after permission is granted`() {
        composeRule.setContent {
            ArcileTestTheme {
                OnboardingScreen(
                    state = OnboardingUiState(
                        step = OnboardingStep.SetupPermissions,
                        hasStoragePermission = true,
                        notificationPermissionRequired = true
                    ),
                    currentUiPreferences = UiPreferences(),
                    onThemeChange = {},
                    onNext = {},
                    onBack = {},
                    onStepSelected = {},
                    onOpenStoragePermissionSettings = {},
                    onRequestNotificationPermission = {}
                )
            }
        }

        composeRule.onNodeWithText("Allowed").assertExists()
        composeRule.onAllNodesWithText("Allow").assertCountEquals(1)
        composeRule.onNodeWithText("Allow storage access").assertDoesNotExist()
        composeRule.onNodeWithText("Finish").assertIsEnabled()
    }
}
