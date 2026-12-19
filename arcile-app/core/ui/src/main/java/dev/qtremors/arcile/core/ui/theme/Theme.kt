package dev.qtremors.arcile.core.ui.theme

import android.content.Context
import android.app.Activity
import android.provider.Settings
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// Baseline schemes moved to Color.kt

val LocalHapticsEnabled = staticCompositionLocalOf { true }
val LocalDoubleLineFilenames = staticCompositionLocalOf { false }
val LocalMarqueeFilenames = staticCompositionLocalOf { false }
/** Dedicated vector icons for well-known storage folders; off draws every folder the same. */
val LocalSpecialFolderIconsEnabled = staticCompositionLocalOf { false }
/** Owning-app icons for folders; drawn over the special or plain icon once resolved. */
val LocalAppFolderIconsEnabled = staticCompositionLocalOf { false }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ArcileTheme(
    uiPreferences: UiPreferences,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val isSystemDark = darkTheme
    
    val effectivelyDark = uiPreferences.isEffectivelyDark(isSystemDark)
    val themeColors = remember(uiPreferences, isSystemDark, context) {
        resolveThemeColors(context, uiPreferences, isSystemDark)
    }
    val categoryColors = themeColors.categories
    val semanticColors = themeColors.semantic

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !effectivelyDark
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !effectivelyDark
        }
    }

    val currentHapticFeedback = LocalHapticFeedback.current
    val customHapticFeedback = remember(currentHapticFeedback, uiPreferences.vibrationsEnabled) {
        object : HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
                if (uiPreferences.vibrationsEnabled) {
                    currentHapticFeedback.performHapticFeedback(hapticFeedbackType)
                }
            }
        }
    }

    val reducedMotionEnabled = remember(context) {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1.0f
            ) == 0f
        } catch (e: Exception) {
            false
        }
    }
    // Specs built outside composition (transition lambdas, coroutines) read this instead of the local.
    ArcileMotion.reducedMotion = reducedMotionEnabled

    CompositionLocalProvider(
        LocalCategoryColors provides categoryColors,
        LocalSemanticColors provides semanticColors,
        LocalSpacing provides Spacing(),
        LocalHapticsEnabled provides uiPreferences.vibrationsEnabled,
        LocalDoubleLineFilenames provides uiPreferences.doubleLineFilenames,
        LocalMarqueeFilenames provides uiPreferences.marqueeFilenames,
        LocalSpecialFolderIconsEnabled provides uiPreferences.specialFolderIconsEnabled,
        LocalAppFolderIconsEnabled provides uiPreferences.appFolderIconsEnabled,
        LocalFileDetailVisibility provides uiPreferences.fileDetails,
        LocalHapticFeedback provides customHapticFeedback,
        LocalReducedMotionEnabled provides reducedMotionEnabled
    ) {
        MaterialTheme(
            // Changing themes eases every color over a moment instead of snapping, unless motion is reduced.
            colorScheme = themeColors.scheme.animated(enabled = !reducedMotionEnabled),
            // Material components (switches, buttons, menus, loading indicators) spring expressively,
            // and fall back to the calmer standard scheme under Reduce Motion.
            motionScheme = if (reducedMotionEnabled) MotionScheme.standard() else MotionScheme.expressive(),
            typography = Typography,
            shapes = ExpressiveShapes,
            content = content
        )
    }
}

/**
 * The color scheme a set of preferences produces. [ArcileTheme] applies it; the theme gallery
 * draws each theme's preview from it, so a preview is exactly what choosing it gives.
 */
fun resolveColorScheme(context: Context, uiPreferences: UiPreferences, isSystemDark: Boolean): ColorScheme {
    val dark = uiPreferences.isEffectivelyDark(isSystemDark)
    val preset = uiPreferences.themePreset
    val scheme = when (preset) {
        ThemePreset.CUSTOM -> customColorScheme(
            parseHexColorOrNull(uiPreferences.customPrimaryColorHex) ?: CustomThemeDefaults.Accent,
            parseHexColorOrNull(uiPreferences.customBackgroundColorHex) ?: CustomThemeDefaults.Background,
            dark = dark
        )
        ThemePreset.NONE -> defaultColorScheme(context, uiPreferences, dark)
        else -> ThemeCatalog.family(preset)?.colorScheme(
            dark = dark,
            darkId = uiPreferences.themeDarkStyles[preset],
            accentId = uiPreferences.themeAccents[preset]
        ) ?: defaultColorScheme(context, uiPreferences, dark)
    }
    return if (dark && uiPreferences.pureBlack) scheme.toPureBlack() else scheme
}

/** Everything a theme colors: Material's scheme, and Arcile's file categories and statuses. */
class ThemeColors(val scheme: ColorScheme, val categories: CategoryColors, val semantic: SemanticColors)

/**
 * A named theme with Harmonize on colors categories and statuses from its own palette; off, and
 * for the default and custom themes, they are Arcile's own, tinted toward the accent when on.
 */
fun resolveThemeColors(context: Context, uiPreferences: UiPreferences, isSystemDark: Boolean): ThemeColors {
    val scheme = resolveColorScheme(context, uiPreferences, isSystemDark)
    val dark = uiPreferences.isEffectivelyDark(isSystemDark)
    val family = ThemeCatalog.family(uiPreferences.themePreset)
    val darkId = uiPreferences.themeDarkStyles[uiPreferences.themePreset]
    if (family != null && uiPreferences.harmonizeColors) {
        return ThemeColors(scheme, family.categoryColors(dark, darkId), family.semanticColors(dark, darkId, scheme))
    }
    val categories = if (dark) DarkCategoryColors else LightCategoryColors
    val semantic = if (dark) DarkSemanticColors else LightSemanticColors
    return if (uiPreferences.harmonizeColors) {
        ThemeColors(scheme, categories.harmonizeWith(scheme.primary), semantic.harmonizeWith(scheme.primary))
    } else {
        ThemeColors(scheme, categories, semantic)
    }
}

private fun defaultColorScheme(context: Context, uiPreferences: UiPreferences, dark: Boolean): ColorScheme {
    val accent = uiPreferences.accentColor
    return defaultColorScheme(context, accent, dark, customAccent = parseHexColorOrNull(uiPreferences.customAccentColorHex))
}

/** The default theme in [accent]; [customAccent] is the color for [AccentColor.CUSTOM]. */
fun defaultColorScheme(context: Context, accent: AccentColor, dark: Boolean, customAccent: Color?): ColorScheme = when {
    accent == AccentColor.MONOCHROME -> buildMonochromeScheme(isDark = dark)
    accent == AccentColor.CUSTOM -> buildScheme(customAccent ?: AccentBlue, dark)
    accent == AccentColor.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    accent != AccentColor.DYNAMIC -> buildScheme(accent.color ?: AccentBlue, dark)
    dark -> DarkColorScheme
    else -> LightColorScheme
}

/** Light or dark, for every theme: a custom one shows its other-brightness version when they differ. */
fun UiPreferences.isEffectivelyDark(isSystemDark: Boolean): Boolean = when (themeMode) {
    ThemeMode.SYSTEM -> isSystemDark
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}
