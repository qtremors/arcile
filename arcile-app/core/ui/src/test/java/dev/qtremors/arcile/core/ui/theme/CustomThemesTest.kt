package dev.qtremors.arcile.core.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomThemesTest {

    private val ocean = CustomTheme("custom-2", "Ocean", "#00BCD4", "#121212")
    private val paper = CustomTheme("custom-3", "Paper", "#6750A4", "#FAF6EE")

    @Test
    fun `hex parsing reads six and eight digits and rejects the rest`() {
        assertEquals(Color(0xFF4CAF50), parseHexColorOrNull("#4CAF50"))
        assertEquals(Color(0xFF4CAF50), parseHexColorOrNull("4caf50"))
        assertEquals(Color(0x804CAF50), parseHexColorOrNull("#804CAF50"))
        // An emptied field used to reach the platform parser and close the app.
        assertNull(parseHexColorOrNull(""))
        assertNull(parseHexColorOrNull("#"))
        assertNull(parseHexColorOrNull("#4CAF5"))
        assertNull(parseHexColorOrNull("#4CAF5G"))
    }

    @Test
    fun `hex strings are upper case without alpha`() {
        assertEquals("#4CAF50", Color(0xFF4CAF50).toHexString())
    }

    @Test
    fun `contrast ratio runs from one to twenty one`() {
        assertEquals(21f, contrastRatio(Color.Black, Color.White), 0.01f)
        assertEquals(1f, contrastRatio(Color.Red, Color.Red), 0.01f)
    }

    @Test
    fun `the background decides light or dark`() {
        val dark = customColorScheme(Color(0xFF00BCD4), Color(0xFF121212))
        val light = customColorScheme(Color(0xFF00BCD4), Color(0xFFFAF6EE))

        assertTrue(contrastRatio(dark.onSurface, dark.surface) >= MinTextContrast)
        assertTrue(contrastRatio(light.onSurface, light.surface) >= MinTextContrast)
        assertTrue(Color(0xFF121212).isDarkBackground())
        assertFalse(Color(0xFFFAF6EE).isDarkBackground())
    }

    @Test
    fun `cards on a black page stay visible`() {
        // Tones used to be blended in Oklab, where a few percent above black is still black.
        val scheme = customColorScheme(Color(0xFF1BFFA6), Color.Black)
        assertTrue(contrastRatio(scheme.surfaceContainer, Color.Black) > 1.05f)
        assertTrue(contrastRatio(scheme.surfaceContainerHigh, scheme.surfaceContainer) > 1.02f)
    }

    @Test
    fun `cards keep the background's hue instead of the accent's`() {
        val scheme = customColorScheme(Color(0xFF4CAF50), Color(0xFF282A36))
        val card = scheme.surfaceContainer
        // #282A36 is blue-grey: blue stays the strongest channel, green never takes over.
        assertTrue(card.blue > card.green)
        assertEquals(Color(0xFF282A36), scheme.surface)
    }

    @Test
    fun `saving a new theme adds and applies it`() {
        val start = UiPreferences(customThemes = listOf(ocean), activeCustomThemeId = ocean.id)

        val saved = start.withSavedCustomTheme(paper, start.customThemes)

        assertEquals(listOf(ocean, paper), saved.customThemes)
        assertEquals(paper.id, saved.activeCustomThemeId)
        assertEquals(ThemePreset.CUSTOM, saved.themePreset)
        assertEquals("#FAF6EE", saved.customBackgroundColorHex)
    }

    @Test
    fun `saving an existing theme replaces it in place`() {
        val start = UiPreferences(customThemes = listOf(ocean, paper))

        val saved = start.withSavedCustomTheme(ocean.copy(name = "Deep Ocean"), start.customThemes)

        assertEquals(listOf("Deep Ocean", "Paper"), saved.customThemes.map { it.name })
    }

    @Test
    fun `deleting the applied theme applies the next one`() {
        val start = UiPreferences(customThemes = listOf(ocean, paper), activeCustomThemeId = ocean.id)
            .withAppliedCustomTheme(ocean)

        val after = start.withoutCustomTheme(ocean.id, start.customThemes)

        assertEquals(listOf(paper), after.customThemes)
        assertEquals(paper.id, after.activeCustomThemeId)
        assertEquals("#6750A4", after.customPrimaryColorHex)
    }

    @Test
    fun `deleting the last theme goes back to the default theme`() {
        val start = UiPreferences(customThemes = listOf(ocean)).withAppliedCustomTheme(ocean)

        val after = start.withoutCustomTheme(ocean.id, start.customThemes)

        assertTrue(after.customThemes.isEmpty())
        assertEquals(ThemePreset.NONE, after.themePreset)
    }

    @Test
    fun `deleting a saved theme while another theme is on changes nothing else`() {
        val start = UiPreferences(customThemes = listOf(ocean), themePreset = ThemePreset.CATPPUCCIN)

        val after = start.withoutCustomTheme(ocean.id, start.customThemes)

        assertTrue(after.customThemes.isEmpty())
        assertEquals(ThemePreset.CATPPUCCIN, after.themePreset)
    }

    @Test
    fun `duplicating saves a copy next to the original and keeps the theme in use`() {
        val start = UiPreferences(customThemes = listOf(ocean, paper), themePreset = ThemePreset.DRACULA)

        val after = start.withDuplicatedCustomTheme(ocean, "Ocean copy", start.customThemes)

        assertEquals(listOf("Ocean", "Ocean copy", "Paper"), after.customThemes.map { it.name })
        assertEquals(ocean.accentHex, after.customThemes[1].accentHex)
        assertTrue(after.customThemes.map { it.id }.distinct().size == 3)
        assertEquals(ThemePreset.DRACULA, after.themePreset)
    }

    @Test
    fun `a custom theme follows the mode with a version of its background`() {
        val mint = Color(0xFF1BFFA6)
        val asDesigned = customColorScheme(mint, Color.Black, dark = true)
        val light = customColorScheme(mint, Color.Black, dark = false)

        assertEquals(Color.Black, asDesigned.surface)
        assertEquals(mint, asDesigned.primary)
        assertFalse(light.surface.isDarkBackground())
        assertTrue(contrastRatio(light.onSurface, light.surface) >= MinTextContrast)
        // Mint is too pale for a light page as it is, so it deepens until it shows.
        assertTrue(contrastRatio(light.primary, light.surface) >= MinAccentContrast)

        val paper = customColorScheme(Color(0xFF6750A4), Color(0xFFFAF6EE), dark = true)
        assertTrue(paper.surface.isDarkBackground())
        assertTrue(contrastRatio(paper.onSurface, paper.surface) >= MinTextContrast)
        assertTrue(contrastRatio(paper.primary, paper.surface) >= MinAccentContrast)
    }

    @Test
    fun `colors from before saved themes show up as the first theme`() {
        val legacy = UiPreferences(
            themePreset = ThemePreset.CUSTOM,
            customPrimaryColorHex = "#BD93F9",
            customBackgroundColorHex = "#282A36"
        )

        val themes = legacy.savedCustomThemesOr("Theme 1")
        // Never used custom colors: nothing to show.
        assertTrue(UiPreferences().savedCustomThemesOr("Theme 1").isEmpty())

        assertEquals(1, themes.size)
        assertEquals("#BD93F9", themes.single().accentHex)
        assertEquals(themes.single().id, legacy.activeCustomThemeIdOr(themes))
    }

    @Test
    fun `new names and ids skip ones in use`() {
        val themes = listOf(ocean.copy(id = "custom-2", name = "Theme 2"))

        assertEquals("Theme 3", nextCustomThemeName(themes, "Theme"))
        assertEquals("custom-3", newCustomThemeId(themes))
    }

    @Test
    fun `the codec round trips and drops lines it can't read`() {
        val encoded = CustomThemeCodec.encode(listOf(ocean, paper.copy(name = "Pa\tper\nnew")))
        val decoded = CustomThemeCodec.decode(encoded + "\nbroken line\nx\t#ZZZZZZ\t#000000\tBad")

        assertEquals(2, decoded.size)
        assertEquals(ocean, decoded[0])
        assertEquals("Pa per new", decoded[1].name)
        assertTrue(CustomThemeCodec.decode(null).isEmpty())
    }
}
