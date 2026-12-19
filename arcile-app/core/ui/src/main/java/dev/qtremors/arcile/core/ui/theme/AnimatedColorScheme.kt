package dev.qtremors.arcile.core.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private const val ThemeChangeMillis = 320

/**
 * This scheme with every role easing to its new color when the theme changes, so a new theme
 * settles over the app instead of snapping onto it. [enabled] false (Reduce Motion) snaps.
 */
@Composable
fun ColorScheme.animated(enabled: Boolean): ColorScheme {
    val spec = if (enabled) tween<Color>(ThemeChangeMillis, easing = FastOutSlowInEasing) else snap()

    @Composable
    fun Color.eased(label: String): Color = animateColorAsState(this, spec, label = label).value

    return copy(
        primary = primary.eased("primary"),
        onPrimary = onPrimary.eased("onPrimary"),
        primaryContainer = primaryContainer.eased("primaryContainer"),
        onPrimaryContainer = onPrimaryContainer.eased("onPrimaryContainer"),
        inversePrimary = inversePrimary.eased("inversePrimary"),
        secondary = secondary.eased("secondary"),
        onSecondary = onSecondary.eased("onSecondary"),
        secondaryContainer = secondaryContainer.eased("secondaryContainer"),
        onSecondaryContainer = onSecondaryContainer.eased("onSecondaryContainer"),
        tertiary = tertiary.eased("tertiary"),
        onTertiary = onTertiary.eased("onTertiary"),
        tertiaryContainer = tertiaryContainer.eased("tertiaryContainer"),
        onTertiaryContainer = onTertiaryContainer.eased("onTertiaryContainer"),
        background = background.eased("background"),
        onBackground = onBackground.eased("onBackground"),
        surface = surface.eased("surface"),
        onSurface = onSurface.eased("onSurface"),
        surfaceVariant = surfaceVariant.eased("surfaceVariant"),
        onSurfaceVariant = onSurfaceVariant.eased("onSurfaceVariant"),
        surfaceTint = surfaceTint.eased("surfaceTint"),
        inverseSurface = inverseSurface.eased("inverseSurface"),
        inverseOnSurface = inverseOnSurface.eased("inverseOnSurface"),
        error = error.eased("error"),
        onError = onError.eased("onError"),
        errorContainer = errorContainer.eased("errorContainer"),
        onErrorContainer = onErrorContainer.eased("onErrorContainer"),
        outline = outline.eased("outline"),
        outlineVariant = outlineVariant.eased("outlineVariant"),
        surfaceBright = surfaceBright.eased("surfaceBright"),
        surfaceDim = surfaceDim.eased("surfaceDim"),
        surfaceContainer = surfaceContainer.eased("surfaceContainer"),
        surfaceContainerHigh = surfaceContainerHigh.eased("surfaceContainerHigh"),
        surfaceContainerHighest = surfaceContainerHighest.eased("surfaceContainerHighest"),
        surfaceContainerLow = surfaceContainerLow.eased("surfaceContainerLow"),
        surfaceContainerLowest = surfaceContainerLowest.eased("surfaceContainerLowest")
    )
}
