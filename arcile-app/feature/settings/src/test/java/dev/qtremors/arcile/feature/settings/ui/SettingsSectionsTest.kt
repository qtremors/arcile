package dev.qtremors.arcile.feature.settings.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.ui.theme.FileDetailVisibility
import dev.qtremors.arcile.core.ui.theme.UiPreferences
import dev.qtremors.arcile.core.ui.theme.ThemePreset
import dev.qtremors.arcile.core.ui.testing.ArcileTestTheme
import dev.qtremors.arcile.core.storage.domain.AppStartPage
import dev.qtremors.arcile.core.storage.domain.FileOpenBehavior
import dev.qtremors.arcile.core.storage.domain.FileOpenPreferences
import dev.qtremors.arcile.core.storage.domain.StorageKind
import dev.qtremors.arcile.core.storage.domain.StorageVolume
import dev.qtremors.arcile.feature.settings.PreferencesBackupUiState
import dev.qtremors.arcile.feature.settings.SettingsPreferences
import dev.qtremors.arcile.core.ui.settings.AppStartPageSelector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertIsNotSelected
import dev.qtremors.arcile.core.ui.theme.ThemeMode
import org.junit.Rule
import org.junit.Test
import dev.qtremors.arcile.core.ui.theme.CustomTheme
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SettingsSectionsTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `thumbnail row forwards inverse preference`() {
        var requestedValue: Boolean? = null
        composeRule.setContent {
            ArcileTestTheme {
                SettingsSwitchRow(
                    title = "Thumbnails",
                    description = "Show previews",
                    checked = true,
                    switchTag = "thumbnail_switch",
                    rowTag = "thumbnail_setting_row",
                    onCheckedChange = { requestedValue = it }
                )
            }
        }

        composeRule.onNodeWithTag("thumbnail_switch").performClick()

        assertEquals(false, requestedValue)
    }

    @Test
    fun `browser tabs row forwards preference`() {
        var requestedValue: Boolean? = null
        composeRule.setContent {
            ArcileTestTheme {
                SettingsSwitchRow(
                    title = "Browser tabs",
                    description = "Show tabs",
                    checked = false,
                    switchTag = "browser_tabs_switch",
                    rowTag = "browser_tabs_setting_row",
                    onCheckedChange = { requestedValue = it }
                )
            }
        }

        composeRule.onNodeWithTag("browser_tabs_switch").performClick()

        assertEquals(true, requestedValue)
    }

    @Test
    fun `start page selector forwards selected page`() {
        var selectedPage: AppStartPage? = null
        composeRule.setContent {
            ArcileTestTheme {
                AppStartPageSelector(
                    currentPage = AppStartPage.HOME,
                    onPageSelected = { selectedPage = it }
                )
            }
        }

        composeRule.onNodeWithTag("app_start_page_browser").performClick()

        assertEquals(AppStartPage.BROWSER, selectedPage)
    }

    @Test
    fun `start page choices expand to take available horizontal space`() {
        composeRule.setContent {
            ArcileTestTheme {
                Box(Modifier.width(360.dp)) {
                    AppStartPageSelector(
                        currentPage = AppStartPage.HOME,
                        onPageSelected = {}
                    )
                }
            }
        }

        val homeWidth = composeRule.onNodeWithTag("app_start_page_home").fetchSemanticsNode().size.width
        val browserWidth = composeRule.onNodeWithTag("app_start_page_browser").fetchSemanticsNode().size.width

        assertEquals(homeWidth, browserWidth)
        assertTrue(homeWidth > 0)
    }

    @Test
    fun `enabling double line filenames disables marquee`() {
        val updatedTheme = UiPreferences(
            doubleLineFilenames = false,
            marqueeFilenames = true
        ).withDoubleLineFilenames(true)

        assertTrue(updatedTheme.doubleLineFilenames)
        assertFalse(updatedTheme.marqueeFilenames)
    }

    @Test
    fun `enabling marquee filenames disables double line mode`() {
        val updatedTheme = UiPreferences(
            doubleLineFilenames = true,
            marqueeFilenames = false
        ).withMarqueeFilenames(true)

        assertTrue(updatedTheme.marqueeFilenames)
        assertFalse(updatedTheme.doubleLineFilenames)
    }

    @Test
    fun `filename display mode derives and maps accurately`() {
        val single = UiPreferences(doubleLineFilenames = false, marqueeFilenames = false)
        assertEquals(FilenameDisplayMode.SINGLE_LINE, single.filenameDisplayMode)

        val twoLines = single.withFilenameDisplayMode(FilenameDisplayMode.TWO_LINES)
        assertEquals(FilenameDisplayMode.TWO_LINES, twoLines.filenameDisplayMode)
        assertTrue(twoLines.doubleLineFilenames)
        assertFalse(twoLines.marqueeFilenames)

        val autoScroll = twoLines.withFilenameDisplayMode(FilenameDisplayMode.AUTO_SCROLL)
        assertEquals(FilenameDisplayMode.AUTO_SCROLL, autoScroll.filenameDisplayMode)
        assertFalse(autoScroll.doubleLineFilenames)
        assertTrue(autoScroll.marqueeFilenames)

        val backToSingle = autoScroll.withFilenameDisplayMode(FilenameDisplayMode.SINGLE_LINE)
        assertEquals(FilenameDisplayMode.SINGLE_LINE, backToSingle.filenameDisplayMode)
        assertFalse(backToSingle.doubleLineFilenames)
        assertFalse(backToSingle.marqueeFilenames)
    }

    @Test
    fun `landscape dual pane setting updates independently`() {
        val original = UiPreferences(marqueeFilenames = true)
        val updated = original.withLandscapeDualPane(true)

        assertTrue(updated.landscapeDualPaneEnabled)
        assertTrue(updated.marqueeFilenames)
    }

    @Test
    fun `folder icon settings update independently`() {
        val original = UiPreferences(marqueeFilenames = true)
        val special = original.withSpecialFolderIcons(true)
        val appOnly = original.withAppFolderIcons(true)
        val both = special.withAppFolderIcons(true)

        assertFalse(original.specialFolderIconsEnabled)
        assertFalse(original.appFolderIconsEnabled)
        assertTrue(special.specialFolderIconsEnabled)
        assertFalse(special.appFolderIconsEnabled)
        assertFalse(appOnly.specialFolderIconsEnabled)
        assertTrue(appOnly.appFolderIconsEnabled)
        assertTrue(both.specialFolderIconsEnabled && both.appFolderIconsEnabled)
        assertFalse(both.withSpecialFolderIcons(false).specialFolderIconsEnabled)
        assertTrue(both.withSpecialFolderIcons(false).appFolderIconsEnabled)
        assertTrue(special.marqueeFilenames)
    }

    @Test
    fun `plain folder icons clear special and app while those combine`() {
        val both = UiPreferences()
            .withFolderIconChoice(FolderIconChoice.SPECIAL, true)
            .withFolderIconChoice(FolderIconChoice.APP, true)

        assertTrue(UiPreferences().isFolderIconChoiceSelected(FolderIconChoice.PLAIN))
        assertFalse(both.isFolderIconChoiceSelected(FolderIconChoice.PLAIN))
        assertTrue(both.isFolderIconChoiceSelected(FolderIconChoice.SPECIAL))
        assertTrue(both.isFolderIconChoiceSelected(FolderIconChoice.APP))
        val plain = both.withFolderIconChoice(FolderIconChoice.PLAIN, true)
        assertTrue(plain.isFolderIconChoiceSelected(FolderIconChoice.PLAIN))
        assertFalse(plain.specialFolderIconsEnabled || plain.appFolderIconsEnabled)
        assertEquals(plain, plain.withFolderIconChoice(FolderIconChoice.PLAIN, false))
    }

    @Test
    fun `file detail buttons toggle one detail each`() {
        val details = FileDetailVisibility()
            .with(FileDetailChoice.COUNT, false)
            .with(FileDetailChoice.TIME, false)

        assertEquals(FileDetailVisibility(itemCount = false, time = false), details)
        assertTrue(details.isSelected(FileDetailChoice.SIZE))
        assertFalse(details.isSelected(FileDetailChoice.COUNT))
        assertFalse(
            FileDetailChoice.entries.fold(details) { acc, choice -> acc.with(choice, false) }.let { it.showsStats || it.showsTimestamp }
        )
    }

    @Test
    fun `busy external cache cannot launch a second clear`() {
        var clearCount = 0
        composeRule.setContent {
            ArcileTestTheme {
                SettingsStorageSection(
                    cache = SettingsExternalCacheState(fileCount = 3, isBusy = true),
                    onClearExternalCache = { clearCount += 1 }
                )
            }
        }

        composeRule.onNodeWithTag("external_cache_setting_row")
            .assertIsNotEnabled()
            .performClick()

        assertEquals(0, clearCount)
    }

    @Test
    fun `idle external cache launches one clear`() {
        var clearCount = 0
        composeRule.setContent {
            ArcileTestTheme {
                SettingsStorageSection(
                    cache = SettingsExternalCacheState(fileCount = 3, isBusy = false),
                    onClearExternalCache = { clearCount += 1 }
                )
            }
        }

        composeRule.onNodeWithTag("external_cache_setting_row").performClick()

        assertEquals(1, clearCount)
    }

    @Test
    fun `empty external cache has no clear action`() {
        var clearCount = 0
        composeRule.setContent {
            ArcileTestTheme {
                SettingsStorageSection(
                    cache = SettingsExternalCacheState(fileCount = 0, isBusy = false),
                    onClearExternalCache = { clearCount += 1 }
                )
            }
        }

        composeRule.onNodeWithText("No temporary files to clear").assertExists()
        composeRule.onNodeWithTag("external_cache_setting_row").assertIsNotEnabled()
        assertEquals(0, clearCount)
    }

    @Test
    fun `storage section waits for volume discovery`() {
        composeRule.setContent {
            ArcileTestTheme {
                SettingsStorageSection(
                    cache = SettingsExternalCacheState(),
                    onClearExternalCache = {}
                )
            }
        }

        composeRule.onNodeWithTag("storage_volumes_loading").assertExists()
    }

    @Test
    fun `storage section displays volumes and handles classification`() {
        val volume = StorageVolume(
            id = "sd-card-1",
            storageKey = "sd-card-1",
            path = "/storage/0000-0000",
            name = "SD Card",
            totalBytes = 1000L,
            freeBytes = 500L,
            isPrimary = false,
            isRemovable = true,
            kind = StorageKind.EXTERNAL_UNCLASSIFIED
        )
        var classifiedKey: String? = null
        var classifiedKind: StorageKind? = null
        var classificationCount = 0
        composeRule.setContent {
            ArcileTestTheme {
                SettingsStorageSection(
                    volumes = listOf(volume),
                    cache = SettingsExternalCacheState(fileCount = 0, isBusy = false),
                    onSetVolumeClassification = { key, kind ->
                        classifiedKey = key
                        classifiedKind = kind
                        classificationCount++
                    },
                    onClearExternalCache = {}
                )
            }
        }

        composeRule.onNodeWithText("SD Card").assertExists()
        composeRule.onNodeWithText("Classify as SD").performClick()
        assertEquals("sd-card-1", classifiedKey)
        assertEquals(StorageKind.SD_CARD, classifiedKind)
        assertEquals(1, classificationCount)
    }

    @Test
    fun `filename display selector updates mode`() {
        var selectedMode: FilenameDisplayMode? = null
        composeRule.setContent {
            ArcileTestTheme {
                FilenameDisplaySelector(
                    currentMode = FilenameDisplayMode.SINGLE_LINE,
                    onModeSelected = { selectedMode = it }
                )
            }
        }

        composeRule.onNodeWithText("Two lines").performClick()
        assertEquals(FilenameDisplayMode.TWO_LINES, selectedMode)
    }

    @Test
    fun `filename choices remain visible in narrow space`() {
        composeRule.setContent {
            ArcileTestTheme {
                Box(Modifier.width(160.dp)) {
                    FilenameDisplaySelector(
                        currentMode = FilenameDisplayMode.SINGLE_LINE,
                        onModeSelected = {}
                    )
                }
            }
        }

        composeRule.onNodeWithText("Auto-scroll").assertIsDisplayed()
    }

    @Test
    fun `built in themes apply a theme and open its options under it`() {
        var prefs by mutableStateOf(UiPreferences())
        composeRule.setContent {
            ArcileTestTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    BuiltInThemes(uiPreferences = prefs, onThemeChange = { prefs = it })
                }
            }
        }

        composeRule.onAllNodesWithTag("theme_options_panel").assertCountEquals(0)
        composeRule.onNodeWithTag("theme_option_preset_DRACULA").performClick()
        assertEquals(ThemePreset.DRACULA, prefs.themePreset)

        composeRule.onNodeWithTag("theme_accent_green").performScrollTo().performClick()
        assertEquals("green", prefs.themeAccents[ThemePreset.DRACULA])
        // Dracula has one dark style, so there is nothing to choose.
        composeRule.onAllNodesWithTag("theme_dark_style_choices").assertCountEquals(0)

        // Default is the first tile and takes the theme back, with no panel of its own.
        composeRule.onNodeWithTag("theme_option_preset_NONE").performScrollTo().performClick()
        assertEquals(ThemePreset.NONE, prefs.themePreset)
        composeRule.onAllNodesWithTag("theme_options_panel").assertCountEquals(0)
    }

    @Test
    fun `your themes apply one and duplicate another without switching`() {
        val ocean = CustomTheme("custom-2", "Ocean", "#00BCD4", "#121212")
        var prefs by mutableStateOf(UiPreferences(customThemes = listOf(ocean), themePreset = ThemePreset.GRUVBOX))
        composeRule.setContent {
            ArcileTestTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    YourThemes(uiPreferences = prefs, onThemeChange = { prefs = it })
                }
            }
        }

        composeRule.onNodeWithTag("theme_option_custom_custom-2").performTouchInput { longClick() }
        composeRule.onNodeWithText("Duplicate").performClick()
        assertEquals(ThemePreset.GRUVBOX, prefs.themePreset)
        assertEquals(listOf("Ocean", "Ocean copy"), prefs.customThemes.map { it.name })

        composeRule.onNodeWithTag("theme_option_custom_custom-2").performClick()
        assertEquals(ThemePreset.CUSTOM, prefs.themePreset)
        assertEquals("#00BCD4", prefs.customPrimaryColorHex)
    }

    @Test
    fun `a new theme starts from current colors, a photo or scratch`() {
        composeRule.setContent {
            ArcileTestTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    YourThemes(uiPreferences = UiPreferences(), onThemeChange = {})
                }
            }
        }

        composeRule.onNodeWithTag("custom_theme_new").performClick()
        composeRule.onNodeWithTag("custom_theme_from_current").assertIsDisplayed()
        composeRule.onNodeWithTag("custom_theme_from_photo").assertIsDisplayed()
        composeRule.onNodeWithTag("custom_theme_from_scratch").assertIsDisplayed()
    }

    @Test
    fun `filename choices expand to take available horizontal space`() {
        composeRule.setContent {
            ArcileTestTheme {
                Box(Modifier.width(360.dp)) {
                    FilenameDisplaySelector(
                        currentMode = FilenameDisplayMode.SINGLE_LINE,
                        onModeSelected = {}
                    )
                }
            }
        }

        val singleLineWidth = composeRule.onNodeWithText("Single line").fetchSemanticsNode().size.width
        val twoLinesWidth = composeRule.onNodeWithText("Two lines").fetchSemanticsNode().size.width
        val autoScrollWidth = composeRule.onNodeWithText("Auto-scroll").fetchSemanticsNode().size.width

        assertEquals(singleLineWidth, twoLinesWidth)
        assertEquals(twoLinesWidth, autoScrollWidth)
        assertTrue(singleLineWidth > 0)
    }

    @Test
    fun `file opening page exposes a text extension choice`() {
        var request: Pair<String, FileOpenBehavior>? = null
        composeRule.setContent {
            ArcileTestTheme {
                ScrollingFileOpeningPage(
                    behaviors = emptyMap(),
                    onBehaviorChange = { key, behavior -> request = key to behavior },
                    onBehaviorRemove = {}
                )
            }
        }

        composeRule.onNodeWithTag("file_open_group_documents").performScrollTo().performClick()
        revealExtension("documents", "css")
        composeRule.onNodeWithTag("file_extension_css").performClick()

        assertEquals(FileOpenPreferences.extensionKey("css") to FileOpenBehavior.EXTERNAL, request)
    }

    @Test
    fun `file opening page includes installed plugin extensions`() {
        var request: Pair<String, FileOpenBehavior>? = null
        composeRule.setContent {
            ArcileTestTheme {
                ScrollingFileOpeningPage(
                    behaviors = emptyMap(),
                    pluginExtensions = setOf("stl"),
                    onBehaviorChange = { key, behavior -> request = key to behavior },
                    onBehaviorRemove = {}
                )
            }
        }

        composeRule.onNodeWithTag("file_open_group_other").performScrollTo().performClick()
        revealExtension("other", "stl")
        composeRule.onNodeWithTag("file_extension_stl").performClick()

        assertEquals(FileOpenPreferences.extensionKey("stl") to FileOpenBehavior.EXTERNAL, request)
    }

    @Test
    fun `custom extension action sends files to another app`() {
        var request: Pair<String, FileOpenBehavior>? = null
        composeRule.setContent {
            ArcileTestTheme {
                ScrollingFileOpeningPage(
                    behaviors = emptyMap(),
                    onBehaviorChange = { key, behavior -> request = key to behavior },
                    onBehaviorRemove = {}
                )
            }
        }

        composeRule.onNodeWithTag("file_open_group_other").performScrollTo().performClick()
        composeRule.onNodeWithTag("custom_file_extension").performScrollTo().performTextInput(".stl")
        composeRule.onNodeWithContentDescription("Add extension").performScrollTo().performClick()

        assertEquals(FileOpenPreferences.extensionKey("stl") to FileOpenBehavior.EXTERNAL, request)
    }

    @Test
    fun `user added extension can be removed from the page`() {
        var removedKey: String? = null
        val behaviors = mutableStateMapOf(
            FileOpenPreferences.extensionKey("stl") to FileOpenBehavior.EXTERNAL
        )
        composeRule.setContent {
            ArcileTestTheme {
                ScrollingFileOpeningPage(
                    behaviors = behaviors,
                    onBehaviorChange = { _, _ -> },
                    onBehaviorRemove = {
                        removedKey = it
                        behaviors.remove(it)
                    }
                )
            }
        }

        composeRule.onNodeWithTag("file_open_group_other").performScrollTo().performClick()
        composeRule.onNodeWithTag("remove_file_extension_stl").assertDoesNotExist()
        composeRule.onNodeWithTag("file_extension_stl").performScrollTo().performTouchInput { longClick() }
        composeRule.onNodeWithTag("remove_file_extension_stl").performScrollTo().performClick()

        assertEquals(FileOpenPreferences.extensionKey("stl"), removedKey)
        composeRule.onNodeWithTag("remove_file_extension_stl").assertDoesNotExist()
    }

    @Test
    fun `user added extension hold reveals and hides delete`() {
        val behaviors = mutableStateMapOf(
            FileOpenPreferences.extensionKey("stl") to FileOpenBehavior.EXTERNAL
        )
        composeRule.setContent {
            ArcileTestTheme {
                ScrollingFileOpeningPage(
                    behaviors = behaviors,
                    onBehaviorChange = { _, _ -> },
                    onBehaviorRemove = { behaviors.remove(it) }
                )
            }
        }

        composeRule.onNodeWithTag("file_open_group_other").performScrollTo().performClick()
        composeRule.onNodeWithTag("remove_file_extension_stl").assertDoesNotExist()

        composeRule.onNodeWithTag("file_extension_stl").performScrollTo().performTouchInput { longClick() }
        composeRule.onNodeWithTag("remove_file_extension_stl").assertIsDisplayed()

        composeRule.onNodeWithTag("file_extension_stl").performTouchInput { longClick() }
        composeRule.onNodeWithTag("remove_file_extension_stl").assertDoesNotExist()
    }

    @Test
    fun `long extension choice stays visible without a menu`() {
        var request: Pair<String, FileOpenBehavior>? = null
        composeRule.setContent {
            ArcileTestTheme {
                ScrollingFileOpeningPage(
                    behaviors = emptyMap(),
                    pluginExtensions = setOf(
                        "proprietaryformat", "anotherlongextension", "verylongfileextension"
                    ),
                    onBehaviorChange = { key, behavior -> request = key to behavior },
                    onBehaviorRemove = {}
                )
            }
        }

        composeRule.onNodeWithTag("file_open_group_other").performScrollTo().performClick()
        revealExtension("other", "verylongfileextension")
        composeRule.onNodeWithTag("file_extension_verylongfileextension").performClick()
        assertEquals(
            FileOpenPreferences.extensionKey("verylongfileextension") to FileOpenBehavior.EXTERNAL,
            request
        )
    }

    /** The page scrolls inside the settings pane's list; tests give it a scrolling parent the same way. */
    @Composable
    private fun ScrollingFileOpeningPage(
        behaviors: Map<String, FileOpenBehavior>,
        pluginExtensions: Set<String> = emptySet(),
        onBehaviorChange: (String, FileOpenBehavior) -> Unit,
        onBehaviorRemove: (String) -> Unit
    ) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            SettingsFileOpeningPage(behaviors, pluginExtensions, onBehaviorChange, onBehaviorRemove)
        }
    }

    private fun revealExtension(group: String, extension: String) {
        val choice = composeRule.onNodeWithTag("file_extension_$extension")
        choice.performScrollTo()
        choice.assertIsDisplayed()
    }

    @Test
    fun `settings landing opens a section page and returns`() {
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

        composeRule.onNodeWithText("File name display").assertDoesNotExist()
        composeRule.onNodeWithText("Theme, file names, and feedback").performClick()
        composeRule.onNodeWithText("File name display").assertExists()
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.onNodeWithText("Theme, file names, and feedback").assertExists()
    }

    @Test
    fun `theme mode picks oled in one tap and asks about pure black only under system`() {
        var preferences by mutableStateOf(UiPreferences(themeMode = ThemeMode.LIGHT))
        composeRule.setContent {
            ArcileTestTheme {
                dev.qtremors.arcile.core.ui.settings.ThemeModeSelector(
                    uiPreferences = preferences,
                    onChange = { preferences = it }
                )
            }
        }

        composeRule.onNodeWithTag("pure_black_setting_row").assertDoesNotExist()
        composeRule.onNodeWithTag("theme_mode_oled").performClick()
        assertEquals(ThemeMode.DARK, preferences.themeMode)
        assertEquals(true, preferences.pureBlack)
        composeRule.onNodeWithTag("theme_mode_oled").assertIsSelected()
        composeRule.onNodeWithTag("theme_mode_dark").assertIsNotSelected()

        composeRule.onNodeWithTag("theme_mode_dark").performClick()
        assertEquals(false, preferences.pureBlack)

        composeRule.onNodeWithTag("theme_mode_system").performClick()
        composeRule.onNodeWithTag("pure_black_switch").performClick()
        assertEquals(ThemeMode.SYSTEM, preferences.themeMode)
        assertEquals(true, preferences.pureBlack)
    }
}
