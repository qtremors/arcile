package dev.qtremors.arcile.core.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeCatalogTest {

    /** Every named theme, flavor and accent, with and without pure black. */
    private fun everyScheme(): List<Pair<String, ColorScheme>> = ThemeCatalog.families.flatMap { family ->
        (listOf(family.light) + family.darks).flatMap { flavor ->
            family.accentIds.flatMap { accent ->
                val scheme = family.colorScheme(flavor.isDark, flavor.id, accent)
                val name = "${family.name} ${flavor.name} $accent"
                listOfNotNull(
                    name to scheme,
                    if (flavor.isDark) "$name pure black" to scheme.toPureBlack() else null
                )
            }
        }
    }

    private fun assertContrast(name: String, role: String, fg: Color, bg: Color, min: Float) {
        val ratio = contrastRatio(fg, bg)
        assertTrue("$name: $role is %.2f:1, below %.1f:1".format(ratio, min), ratio >= min)
    }

    @Test
    fun `every theme ships a light flavor and at least one dark one`() {
        ThemeCatalog.families.forEach { family ->
            assertTrue(family.name, !family.light.isDark)
            assertTrue(family.name, family.darks.isNotEmpty() && family.darks.all { it.isDark })
            assertTrue(family.name, family.defaultAccent in family.accentIds)
            assertTrue(family.name, family.tertiaryAccent in family.accentIds)
        }
    }

    @Test
    fun `every flavor names the same accents in the same order`() {
        ThemeCatalog.families.forEach { family ->
            (listOf(family.light) + family.darks).forEach { flavor ->
                assertEquals("${family.name} ${flavor.name}", family.accentIds, flavor.accents.keys.toList())
            }
        }
    }

    @Test
    fun `every preset but default and custom has a family`() {
        val named = ThemePreset.entries - ThemePreset.NONE - ThemePreset.CUSTOM
        assertEquals(named.toSet(), ThemeCatalog.families.map { it.preset }.toSet())
    }

    @Test
    fun `text reads on the page and every card tone`() {
        everyScheme().forEach { (name, s) ->
            listOf(
                "page" to s.surface,
                "card" to s.surfaceContainer,
                "high card" to s.surfaceContainerHigh,
                "menu" to s.surfaceContainerHighest
            ).forEach { (where, bg) ->
                assertContrast(name, "text on $where", s.onSurface, bg, MinTextContrast)
            }
            assertContrast(name, "secondary text on card", s.onSurfaceVariant, s.surfaceContainer, MinTextContrast)
            assertContrast(name, "secondary text on high card", s.onSurfaceVariant, s.surfaceContainerHigh, MinTextContrast)
        }
    }

    @Test
    fun `accents stand out and their content reads`() {
        everyScheme().forEach { (name, s) ->
            assertContrast(name, "accent on page", s.primary, s.surface, MinAccentContrast)
            assertContrast(name, "on accent", s.onPrimary, s.primary, MinTextContrast)
            assertContrast(name, "on primary container", s.onPrimaryContainer, s.primaryContainer, MinTextContrast)
            assertContrast(name, "on secondary container", s.onSecondaryContainer, s.secondaryContainer, MinTextContrast)
            assertContrast(name, "on tertiary container", s.onTertiaryContainer, s.tertiaryContainer, MinTextContrast)
            assertContrast(name, "on error", s.onError, s.error, MinTextContrast)
        }
    }

    @Test
    fun `category and status colors come from each theme and stand out`() {
        ThemeCatalog.families.forEach { family ->
            (listOf(family.light) + family.darks).forEach { flavor ->
                val name = "${family.name} ${flavor.name}"
                val scheme = family.colorScheme(flavor.isDark, flavor.id, null)
                val c = family.categoryColors(flavor.isDark, flavor.id)
                val all = listOf(c.images, c.videos, c.audio, c.docs, c.archives, c.apks)
                assertEquals("$name: six different category colors", 6, all.distinct().size)
                all.forEach { assertContrast(name, "category", it, scheme.surface, MinAccentContrast) }
                val status = family.semanticColors(flavor.isDark, flavor.id, scheme)
                assertContrast(name, "success", status.success, scheme.surface, MinAccentContrast)
                assertContrast(name, "on success", status.onSuccess, status.success, MinTextContrast)
                assertContrast(name, "on warning", status.onWarning, status.warning, MinTextContrast)
            }
        }
    }

    @Test
    fun `a photo gives a theme of its own brightness with an accent that shows`() {
        val night = IntArray(400) { if (it < 340) 0xFF101826.toInt() else 0xFFE0A030.toInt() }
        val night_ = photoThemeColors(night)!!
        assertTrue(night_.background.isDarkBackground())
        assertContrast("night photo", "accent", night_.accent, night_.background, MinAccentContrast)
        // The photo's main color leads, as Android picks wallpaper colors: navy gives a blue accent.
        assertTrue(night_.accent.blue > night_.accent.red)

        val roses = IntArray(400) { 0xFFC2185B.toInt() }
        val roses_ = photoThemeColors(roses)!!
        assertTrue(roses_.accent.red > roses_.accent.green && roses_.accent.red > roses_.accent.blue)

        val beach = IntArray(400) { if (it < 300) 0xFFF2E6C8.toInt() else 0xFF2A7FB8.toInt() }
        val beach_ = photoThemeColors(beach)!!
        assertTrue(!beach_.background.isDarkBackground())
        assertContrast("beach photo", "accent", beach_.accent, beach_.background, MinAccentContrast)

        assertEquals(null, photoThemeColors(IntArray(0)))
    }

    @Test
    fun `official colors are kept where they already read`() {
        val mocha = ThemeCatalog.family(ThemePreset.CATPPUCCIN)!!.colorScheme(dark = true, darkId = "mocha", accentId = "mauve")
        assertEquals(Color(0xFF1E1E2E), mocha.surface)
        assertEquals(Color(0xFF313244), mocha.surfaceContainer)
        assertEquals(Color(0xFFCDD6F4), mocha.onSurface)
        assertEquals(Color(0xFFCBA6F7), mocha.primary)
        val dracula = ThemeCatalog.family(ThemePreset.DRACULA)!!.colorScheme(dark = true, darkId = null, accentId = null)
        assertEquals(Color(0xFF282A36), dracula.surface)
        assertEquals(Color(0xFFBD93F9), dracula.primary)
        val alucard = ThemeCatalog.family(ThemePreset.DRACULA)!!.colorScheme(dark = false, darkId = null, accentId = null)
        assertEquals(Color(0xFFFFFBEB), alucard.surface)
        assertEquals(Color(0xFF644AC9), alucard.primary)
    }

    @Test
    fun `faint light accents are deepened without changing hue family`() {
        val latte = ThemeCatalog.family(ThemePreset.CATPPUCCIN)!!.light
        val yellow = latte.accentColor("yellow")
        assertTrue(contrastRatio(yellow, latte.page) >= MinAccentContrast)
        assertTrue("stays warm", yellow.red > yellow.blue)
    }

    @Test
    fun `pure black keeps each theme's hue in its cards`() {
        val mocha = ThemeCatalog.family(ThemePreset.CATPPUCCIN)!!.colorScheme(true, "mocha", null).toPureBlack()
        assertEquals(Color.Black, mocha.surface)
        assertTrue("cards stay apart from the page", contrastRatio(mocha.surfaceContainer, Color.Black) > 1.1f)
        assertTrue("cards keep Mocha's blue", mocha.surfaceContainer.blue > mocha.surfaceContainer.red)
    }

    @Test
    fun `unknown dark styles and accents fall back to the defaults`() {
        val family = ThemeCatalog.family(ThemePreset.TOKYO_NIGHT)!!
        assertEquals("night", family.dark("gone").id)
        assertEquals("blue", family.accentIdOrDefault("gone"))
    }

    @Test
    fun `theme maps round trip and drop unknown themes`() {
        val map = mapOf(ThemePreset.CATPPUCCIN to "mocha", ThemePreset.TOKYO_NIGHT to "storm")
        assertEquals(map, ThemePresetMapCodec.decode(ThemePresetMapCodec.encode(map)))
        assertEquals(map, ThemePresetMapCodec.decode(ThemePresetMapCodec.encode(map) + ";NOPE=x;broken"))
        assertTrue(ThemePresetMapCodec.decode(null).isEmpty())
    }
}
