package dev.qtremors.arcile.core.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import com.materialkolor.hct.Hct
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb

/** The colors a custom theme starts from, and falls back to when a stored value is unreadable. */
object CustomThemeDefaults {
    val Accent = Color(0xFFBD93F9)
    val Background = Color(0xFF282A36)
}

/** Contrast the readout asks for: body text, and accents such as icons, switches and bars. */
const val MinTextContrast = 4.5f
const val MinAccentContrast = 3f

/**
 * A full scheme from just an accent and a page background.
 *
 * [dark] follows the theme mode: the background as picked when it matches, otherwise its other-
 * brightness version from [counterpartBackground]. Every surface
 * tone is the background stepped toward its text color, so cards and rows keep the background's
 * own hue instead of the accent's. Built by the same code as the named themes, so the two never
 * drift apart; the accent is kept exactly as picked, and the editor warns when it is faint.
 */
fun customColorScheme(
    accent: Color,
    background: Color,
    dark: Boolean = background.isDarkBackground()
): ColorScheme {
    val native = background.isDarkBackground() == dark
    val page = if (native) background else counterpartBackground(background, dark)
    // The exact accent on its own page; on the other version it may need deepening to show.
    val shownAccent = if (native) accent else ensureContrast(accent, page, MinAccentContrast)
    val text = if (dark) Color(0xFFEDEDF0) else Color(0xFF1B1B1F)
    return paletteColorScheme(
        page = page,
        container = mix(page, text, 0.05f),
        text = text,
        subtext = mix(page, text, 0.72f),
        outline = mix(page, text, 0.42f),
        error = null,
        accent = shownAccent,
        tertiary = null,
        onAccent = onAccent(shownAccent)
    )
}

/**
 * The same background for the other brightness: its hue, a little of its color, and the depth of
 * a dark page or the paleness of a light one. Mint on black gets a faintly mint paper page.
 */
fun counterpartBackground(background: Color, dark: Boolean): Color {
    val hct = Hct.fromInt(background.toArgb())
    val chroma = hct.chroma.coerceAtMost(if (dark) 10.0 else 8.0)
    return Color(Hct.from(hct.hue, chroma, if (dark) 9.0 else 97.0).toInt())
}

/**
 * Content on the accent: a deep or pale shade of it, like Material's own tones, rather than flat
 * black or white (a light accent gave switches a black thumb). Falls back to black or white when
 * the shade loses noticeably more contrast.
 */
private fun onAccent(accent: Color): Color {
    val readable = readableOn(accent)
    val shade = mix(accent, readable, 0.82f)
    // Within a tenth of what black or white itself manages: mid-tone accents only reach about 4.5.
    return if (contrastRatio(shade, accent) >= contrastRatio(readable, accent) * 0.9f) shade else readable
}

/** Whether light text reads better than dark text on this color. */
fun Color.isDarkBackground(): Boolean = contrastRatio(Color.White, this) >= contrastRatio(Color.Black, this)

/** Black or white, whichever reads better on this color. */
fun readableOn(color: Color): Color = if (color.isDarkBackground()) Color.White else Color.Black

/** WCAG contrast ratio, from 1 (none) to 21 (black on white). */
fun contrastRatio(a: Color, b: Color): Float {
    val la = a.luminance()
    val lb = b.luminance()
    return (maxOf(la, lb) + 0.05f) / (minOf(la, lb) + 0.05f)
}

/**
 * "#RRGGBB" or "RRGGBB" (and the same with alpha) to a color; null for anything else, including
 * an empty field. The old parser let an empty string through to the platform, which threw an
 * exception it didn't catch and closed the app as the field was cleared.
 */
fun parseHexColorOrNull(input: String): Color? {
    val digits = input.trim().removePrefix("#")
    if (digits.length != 6 && digits.length != 8) return null
    if (!digits.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) return null
    val value = digits.toLong(16)
    return if (digits.length == 6) Color(0xFF000000 or value) else Color(value)
}

/** "#RRGGBB", upper case, alpha dropped. */
fun Color.toHexString(): String = "#%06X".format(toArgb() and 0xFFFFFF)
