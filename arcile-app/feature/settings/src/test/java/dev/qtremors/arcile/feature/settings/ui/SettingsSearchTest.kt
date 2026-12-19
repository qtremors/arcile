package dev.qtremors.arcile.feature.settings.ui

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import dev.qtremors.arcile.core.ui.testing.ArcileTestTheme
import dev.qtremors.arcile.core.ui.theme.UiPreferences
import dev.qtremors.arcile.feature.settings.PreferencesBackupUiState
import dev.qtremors.arcile.feature.settings.SettingsPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SettingsSearchTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val page = SettingsSearchTarget.Setting(SettingsPage.APPEARANCE, null)
    private val items = listOf(
        SettingsSearchItem("Theme mode", null, "dark light night", "Appearance", page),
        SettingsSearchItem("Pure black", "Black backgrounds when dark.", "oled amoled", "Appearance", page),
        SettingsSearchItem("Themes", null, "catppuccin rosé pine", "Appearance", page),
        SettingsSearchItem("Show hidden files", "Names starting with a dot.", "", "Browsing", page)
    )

    @Test
    fun `names starting with the query come before other matches`() {
        // "dark" is a keyword of Theme mode and in Pure black's description; neither name has it.
        assertEquals(listOf("Theme mode", "Pure black"), searchSettings("dark", items).map { it.title })
        // Both names start with "theme", so they keep page order.
        assertEquals(listOf("Theme mode", "Themes"), searchSettings("theme", items).map { it.title })
        assertEquals("Pure black", searchSettings("pure", items).first().title)
    }

    @Test
    fun `every word has to match, in any field, ignoring case and accents`() {
        assertEquals(listOf("Pure black"), searchSettings("OLED black", items).map { it.title })
        assertEquals(listOf("Themes"), searchSettings("rose", items).map { it.title })
        assertEquals(listOf("Show hidden files"), searchSettings("browsing dot", items).map { it.title })
        assertTrue(searchSettings("oled hidden", items).isEmpty())
        assertTrue(searchSettings("   ", items).isEmpty())
    }

    @Test
    fun `search opens a setting on its page and back returns to the results`() {
        setSettings()

        composeRule.onNodeWithTag("settings_search_button").performClick()
        composeRule.onNode(hasSetTextAction()).performTextReplacement("oled")
        composeRule.onNodeWithTag("settings_search_result_0").assert(hasText("Pure black", substring = true))
        composeRule.onNodeWithTag("settings_search_result_0").performClick()
        composeRule.onNodeWithTag(SettingsAnchors.THEME_MODE, useUnmergedTree = true).assertExists()

        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.onNodeWithTag("settings_search_result_0").assertIsDisplayed()

        composeRule.onNode(hasSetTextAction()).performTextReplacement("zzz")
        composeRule.onNodeWithTag("settings_search_empty").assertExists()
    }

    @Test
    fun `every indexed setting is on the page it names`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        setSettings()
        composeRule.onNodeWithTag("settings_search_button").performClick()
        SettingsSearchIndex
            .mapNotNull { entry -> (entry.target as? SettingsSearchTarget.Setting)?.let { entry to it } }
            .filter { (_, target) -> target.anchor != null }
            .groupBy { (_, target) -> target.page }
            .forEach { (_, entries) ->
                // Open the page through its first setting, then look for every anchor on it.
                composeRule.onNode(hasSetTextAction()).performTextReplacement(context.getString(entries.first().first.title))
                composeRule.onNodeWithTag("settings_search_result_0").performClick()
                entries.forEach { (entry, target) ->
                    composeRule.onNodeWithTag(target.anchor!!, useUnmergedTree = true)
                        .assertExists("${context.getString(entry.title)} has no ${target.anchor} on ${target.page}")
                }
                composeRule.onNodeWithContentDescription("Back").performClick()
            }
    }

    private fun setSettings() {
        composeRule.setContent {
            ArcileTestTheme {
                SettingsScreen(
                    pluginExtensions = emptySet(),
                    state = SettingsScreenState(
                        theme = UiPreferences(),
                        preferences = SettingsPreferences(),
                        backup = PreferencesBackupUiState.Idle
                    ),
                    navigationActions = SettingsNavigationActions({}, {}, {}),
                    preferenceActions = SettingsPreferenceActions(
                        themeChange = {},
                        showThumbnailsChange = {},
                        homeRecentCarouselLimitChange = {},
                        showHiddenFilesChange = {},
                        appStartPageChange = {},
                        browserTabsEnabledChange = {},
                        rememberLastFolderChange = {},
                        expandableAppBarChange = {},
                        activityRecordingChange = {},
                        browserScrollbarEnabledChange = {},
                        galleryScrollbarEnabledChange = {},
                        fileOpenBehaviorChange = { _, _ -> },
                        fileOpenBehaviorRemove = {}
                    ),
                    backupActions = SettingsBackupActions({}, {}),
                    storageActions = SettingsStorageActions({})
                )
            }
        }
    }
}
