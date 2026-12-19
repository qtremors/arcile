package dev.qtremors.arcile.core.ui.theme

/** A saved custom theme. The applied one is also copied into [UiPreferences]' custom colors. */
data class CustomTheme(
    val id: String,
    val name: String,
    val accentHex: String,
    val backgroundHex: String
)

const val CustomThemeNameMaxLength = 24

/**
 * The saved themes. When none were saved but the custom preset is in use, the applied colors
 * from before saved themes existed show up as the first theme.
 */
fun UiPreferences.savedCustomThemesOr(firstName: String): List<CustomTheme> = when {
    customThemes.isNotEmpty() -> customThemes
    themePreset == ThemePreset.CUSTOM ->
        listOf(CustomTheme(FirstCustomThemeId, firstName, customPrimaryColorHex, customBackgroundColorHex))
    else -> emptyList()
}

/** The applied theme's id; the first theme when none is marked. */
fun UiPreferences.activeCustomThemeIdOr(themes: List<CustomTheme>): String? =
    activeCustomThemeId?.takeIf { id -> themes.any { it.id == id } } ?: themes.firstOrNull()?.id

/** Saves [theme] (added, or replacing the one with its id) and applies it. */
fun UiPreferences.withSavedCustomTheme(theme: CustomTheme, current: List<CustomTheme>): UiPreferences {
    val cleaned = theme.copy(name = theme.name.cleanThemeName())
    val themes = if (current.any { it.id == theme.id }) {
        current.map { if (it.id == theme.id) cleaned else it }
    } else {
        current + cleaned
    }
    return copy(customThemes = themes).withAppliedCustomTheme(cleaned)
}

fun UiPreferences.withAppliedCustomTheme(theme: CustomTheme): UiPreferences = copy(
    themePreset = ThemePreset.CUSTOM,
    activeCustomThemeId = theme.id,
    customPrimaryColorHex = theme.accentHex,
    customBackgroundColorHex = theme.backgroundHex
)

/**
 * Deletes a saved theme. Deleting the one in use applies the next, and deleting the last one in
 * use goes back to the default theme; while another theme is on, nothing else changes.
 */
fun UiPreferences.withoutCustomTheme(id: String, current: List<CustomTheme>): UiPreferences {
    val remaining = current.filterNot { it.id == id }
    val updated = copy(customThemes = remaining)
    val wasApplied = themePreset == ThemePreset.CUSTOM && activeCustomThemeIdOr(current) == id
    return when {
        !wasApplied -> updated
        remaining.isEmpty() -> updated.copy(themePreset = ThemePreset.NONE, activeCustomThemeId = null)
        else -> updated.withAppliedCustomTheme(remaining.first())
    }
}

/** Saves a copy of [theme] next to it under [name], leaving the theme in use as it is. */
fun UiPreferences.withDuplicatedCustomTheme(theme: CustomTheme, name: String, current: List<CustomTheme>): UiPreferences {
    val copy = theme.copy(id = newCustomThemeId(current), name = name.cleanThemeName())
    val index = current.indexOfFirst { it.id == theme.id }
    val themes = if (index < 0) current + copy else current.toMutableList().apply { add(index + 1, copy) }
    return copy(customThemes = themes)
}

/** "Theme 1", "Theme 2" and so on, skipping names already taken. */
fun nextCustomThemeName(themes: List<CustomTheme>, base: String): String =
    generateSequence(themes.size + 1) { it + 1 }
        .map { "$base $it" }
        .first { name -> themes.none { it.name.equals(name, ignoreCase = true) } }

/** A new id that no saved theme uses. */
fun newCustomThemeId(themes: List<CustomTheme>): String =
    generateSequence(themes.size + 1) { it + 1 }
        .map { "custom-$it" }
        .first { id -> themes.none { it.id == id } }

private fun String.cleanThemeName(): String =
    replace(Regex("[\\t\\r\\n]"), " ").trim().take(CustomThemeNameMaxLength)

private const val FirstCustomThemeId = "custom-1"

/**
 * One theme per line: id, accent, background and name, tab separated; the name is last and
 * can't hold tabs or line breaks. Lines that don't read are dropped rather than failing the
 * whole list.
 */
object CustomThemeCodec {
    fun encode(themes: List<CustomTheme>): String = themes.joinToString("\n") { theme ->
        listOf(theme.id, theme.accentHex, theme.backgroundHex, theme.name.cleanThemeName()).joinToString("\t")
    }

    fun decode(encoded: String?): List<CustomTheme> =
        encoded.orEmpty().lineSequence().mapNotNull { line ->
            val parts = line.split('\t', limit = 4)
            if (parts.size != 4) return@mapNotNull null
            val (id, accent, background, name) = parts
            if (id.isBlank() || parseHexColorOrNull(accent) == null || parseHexColorOrNull(background) == null) {
                return@mapNotNull null
            }
            CustomTheme(id, name, accent, background)
        }.distinctBy { it.id }.toList()
}
