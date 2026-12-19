package dev.qtremors.arcile.core.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color

/**
 * One brightness variant of a named theme, in its official colors: the page, the card tone, text,
 * secondary text, outlines, the error color and its named accents. Everything else in a scheme is
 * derived from these, so adding a theme means listing its tokens and nothing more.
 */
class ThemeFlavor(
    val id: String,
    val name: String,
    val page: Color,
    val container: Color,
    val text: Color,
    val subtext: Color,
    val outline: Color,
    val error: Color,
    /** In the order the accent row shows them. Every flavor of a family has the same names. */
    val accents: Map<String, Color>
) {
    val isDark: Boolean get() = page.isDarkBackground()
}

class ThemeFamily(
    val preset: ThemePreset,
    val name: String,
    val light: ThemeFlavor,
    /** The first is the default; a family with several lets the person pick one. */
    val darks: List<ThemeFlavor>,
    val defaultAccent: String,
    /** A second color for tertiary roles; the default accent stands in when this one is picked. */
    val tertiaryAccent: String,
    /** Which of the theme's own colors each file category and status uses. */
    val roles: ThemeColorRoles
) {
    val accentIds: List<String> get() = darks.first().accents.keys.toList()

    fun dark(id: String?): ThemeFlavor = darks.firstOrNull { it.id == id } ?: darks.first()

    fun flavor(dark: Boolean, darkId: String?): ThemeFlavor = if (dark) dark(darkId) else light

    fun accentIdOrDefault(id: String?): String = id?.takeIf { it in accentIds } ?: defaultAccent

    /** Category colors from the theme's own palette, as readable on its page as the accents. */
    fun categoryColors(dark: Boolean, darkId: String?): CategoryColors {
        val flavor = flavor(dark, darkId)
        return CategoryColors(
            images = flavor.accentColor(roles.images),
            videos = flavor.accentColor(roles.videos),
            audio = flavor.accentColor(roles.audio),
            docs = flavor.accentColor(roles.docs),
            archives = flavor.accentColor(roles.archives),
            apks = flavor.accentColor(roles.apks)
        )
    }

    fun semanticColors(dark: Boolean, darkId: String?, scheme: ColorScheme): SemanticColors {
        val flavor = flavor(dark, darkId)
        val success = flavor.accentColor(roles.success)
        val warning = flavor.accentColor(roles.warning)
        return themedSemanticColors(success, warning, flavor.container, flavor.page, scheme)
    }

    fun colorScheme(dark: Boolean, darkId: String?, accentId: String?): ColorScheme {
        val flavor = flavor(dark, darkId)
        val accent = accentIdOrDefault(accentId)
        val tertiary = if (accent == tertiaryAccent) defaultAccent else tertiaryAccent
        return paletteColorScheme(
            page = flavor.page,
            container = flavor.container,
            text = flavor.text,
            subtext = flavor.subtext,
            outline = flavor.outline,
            error = flavor.error,
            accent = flavor.accentColor(accent),
            tertiary = flavor.accentColor(tertiary)
        )
    }
}

/** The palette color each category and status takes, by accent name. */
class ThemeColorRoles(
    val images: String,
    val videos: String,
    val audio: String,
    val docs: String,
    val archives: String,
    val apks: String,
    val success: String,
    val warning: String
)

/** Status colors from two of a palette's colors, with containers and content colors that read. */
fun themedSemanticColors(success: Color, warning: Color, container: Color, page: Color, scheme: ColorScheme): SemanticColors {
    val dark = page.isDarkBackground()
    fun on(color: Color) = listOf(page, scheme.onSurface).firstOrNull { contrastRatio(it, color) >= MinTextContrast }
        ?: readableOn(color)
    return SemanticColors(
        success = success,
        onSuccess = on(success),
        successContainer = mix(container, success, if (dark) 0.3f else 0.22f),
        warning = warning,
        onWarning = on(warning),
        warningContainer = mix(container, warning, if (dark) 0.3f else 0.22f),
        operationProgress = scheme.primary,
        hiddenBadge = scheme.outline
    )
}

/**
 * An accent as the theme shows it: the official color, unless it is too faint on this flavor's
 * page to see as an icon or a filled control, as several light flavors' accents are (their
 * palettes were made for text on a page, not for buttons). Those are deepened just enough.
 */
fun ThemeFlavor.accentColor(id: String): Color {
    val official = accents[id] ?: accents.values.first()
    return ensureContrast(official, page, MinAccentContrast)
}

/**
 * A full scheme from a palette's few tokens. Text and secondary text are nudged only as far as it
 * takes to read on every card tone, so a palette made for code editors still reads as an app.
 * [adjustAccent] is false for custom themes, where the person's exact accent is kept.
 */
fun paletteColorScheme(
    page: Color,
    container: Color,
    text: Color,
    subtext: Color,
    outline: Color,
    error: Color?,
    accent: Color,
    tertiary: Color?,
    onAccent: Color? = null
): ColorScheme {
    val dark = page.isDarkBackground()
    val toward = if (dark) Color.Black else Color.White
    val high = mix(container, text, if (dark) 0.07f else 0.05f)
    val highest = mix(container, text, if (dark) 0.14f else 0.10f)
    // The card tone furthest from the page is where text is hardest to read.
    val hardest = if (contrastRatio(text, highest) < contrastRatio(text, container)) highest else container
    val body = ensureContrast(text, hardest, MinTextContrast)
    val secondaryText = ensureContrast(subtext, high, MinTextContrast, toward = body)
    val base = buildScheme(accent, dark)
    val tert = tertiary ?: base.tertiary
    val err = error ?: base.error
    fun onColor(color: Color): Color = listOf(page, body, readableOn(color))
        .firstOrNull { contrastRatio(it, color) >= MinTextContrast } ?: readableOn(color)
    val primaryContainer = mix(container, accent, if (dark) 0.32f else 0.22f)
    val secondaryContainer = mix(container, accent, if (dark) 0.18f else 0.12f)
    val tertiaryContainer = mix(container, tert, if (dark) 0.25f else 0.18f)
    val errorContainer = mix(container, err, if (dark) 0.30f else 0.20f)
    val secondary = mix(accent, secondaryText, 0.45f)
    return base.copy(
        primary = accent,
        onPrimary = onAccent ?: onColor(accent),
        primaryContainer = primaryContainer,
        onPrimaryContainer = onColor(primaryContainer),
        inversePrimary = mix(accent, page, 0.35f),
        secondary = secondary,
        onSecondary = onColor(secondary),
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onColor(secondaryContainer),
        tertiary = tert,
        onTertiary = onColor(tert),
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onColor(tertiaryContainer),
        error = err,
        onError = onColor(err),
        errorContainer = errorContainer,
        onErrorContainer = onColor(errorContainer),
        background = page,
        onBackground = body,
        surface = page,
        onSurface = body,
        surfaceVariant = high,
        onSurfaceVariant = secondaryText,
        surfaceTint = accent,
        inverseSurface = body,
        inverseOnSurface = page,
        outline = outline,
        outlineVariant = mix(container, outline, 0.35f),
        surfaceBright = if (dark) mix(container, body, 0.10f) else mix(page, Color.White, 0.7f),
        surfaceDim = if (dark) mix(page, Color.Black, 0.2f) else mix(container, body, 0.06f),
        surfaceContainerLowest = mix(page, toward, if (dark) 0.35f else 0.7f),
        surfaceContainerLow = mix(page, container, 0.5f),
        surfaceContainer = container,
        surfaceContainerHigh = high,
        surfaceContainerHighest = highest
    )
}

/**
 * Pure black for any dark scheme: the page goes black and every card tone keeps its hue at about
 * half its lightness, so rows still stand apart from the page and a theme still looks like itself.
 */
fun ColorScheme.toPureBlack(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceDim = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = mix(Color.Black, surfaceContainerLow, 0.45f),
    surfaceContainer = mix(Color.Black, surfaceContainer, 0.55f),
    surfaceContainerHigh = mix(Color.Black, surfaceContainerHigh, 0.6f),
    surfaceContainerHighest = mix(Color.Black, surfaceContainerHighest, 0.65f),
    surfaceVariant = mix(Color.Black, surfaceVariant, 0.6f),
    inverseOnSurface = Color.Black
)

/** [color] moved toward [toward] in small steps until it reaches [min] contrast on [against]. */
fun ensureContrast(
    color: Color,
    against: Color,
    min: Float,
    toward: Color = readableOn(against)
): Color {
    if (contrastRatio(color, against) >= min) return color
    var amount = 0f
    while (amount < 1f) {
        amount += 0.04f
        val moved = mix(color, toward, amount.coerceAtMost(1f))
        if (contrastRatio(moved, against) >= min) return moved
    }
    return if (contrastRatio(toward, against) >= min) toward else readableOn(against)
}

/**
 * [from] blended toward [to] by [amount], channel by channel in sRGB, as a tint laid over a
 * color. Compose's own lerp works in Oklab, where a few percent away from black is still black,
 * so every near-black card tone vanished into its page.
 */
fun mix(from: Color, to: Color, amount: Float): Color {
    val t = amount.coerceIn(0f, 1f)
    return Color(
        red = from.red + (to.red - from.red) * t,
        green = from.green + (to.green - from.green) * t,
        blue = from.blue + (to.blue - from.blue) * t,
        alpha = from.alpha + (to.alpha - from.alpha) * t
    )
}
