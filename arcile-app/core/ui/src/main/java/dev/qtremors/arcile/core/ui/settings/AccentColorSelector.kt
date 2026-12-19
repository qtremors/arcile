package dev.qtremors.arcile.core.ui.settings

// ============================================================================
// IMPORTS
// ============================================================================

import dev.qtremors.arcile.core.ui.TextButtonLabelInset
import androidx.compose.foundation.layout.offset
import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.theme.AccentColor
import dev.qtremors.arcile.core.ui.theme.ExpressiveShapes
import dev.qtremors.arcile.core.ui.theme.arcileCombinedClickable
import dev.qtremors.arcile.core.ui.theme.buildMonochromeScheme
import dev.qtremors.arcile.core.ui.theme.buildScheme
import dev.qtremors.arcile.core.ui.theme.sheet
import dev.qtremors.arcile.core.ui.theme.ArcileMotion
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.IconButtonDefaults
import dev.qtremors.arcile.core.ui.ArcileModalSheet
import androidx.compose.material.icons.filled.Colorize
import dev.qtremors.arcile.core.ui.theme.DefaultCustomAccentHex
import dev.qtremors.arcile.core.ui.theme.parseHexColorOrNull
import dev.qtremors.arcile.core.ui.theme.readableOn

// ============================================================================
// ACCENT COLOR DATA HELPERS
// ============================================================================

/**
 * Helper function to retrieve all displayable accent colors in order.
 */
fun displayedAccentColors(): List<AccentColor> =
    buildList {
        add(AccentColor.DYNAMIC)
        add(AccentColor.MONOCHROME)
        AccentColor.entries
            .filter { it != AccentColor.DYNAMIC && it != AccentColor.MONOCHROME && it != AccentColor.CUSTOM }
            .distinctBy { it.color?.value ?: it.name.hashCode().toULong() }
            .forEach(::add)
    }

/**
 * Returns a user-friendly display name for each [AccentColor] variant.
 */
@StringRes
fun accentLabelRes(accent: AccentColor): Int = when (accent) {
    AccentColor.DYNAMIC -> R.string.accent_dynamic
    AccentColor.RED -> R.string.color_red
    AccentColor.PINK -> R.string.color_pink
    AccentColor.PURPLE -> R.string.color_purple
    AccentColor.DEEP_PURPLE -> R.string.color_deep_purple
    AccentColor.CYAN -> R.string.color_cyan
    AccentColor.LIGHT_BLUE -> R.string.color_light_blue
    AccentColor.BLUE -> R.string.color_blue
    AccentColor.INDIGO -> R.string.color_indigo
    AccentColor.TEAL -> R.string.color_teal
    AccentColor.GREEN -> R.string.color_green
    AccentColor.LIGHT_GREEN -> R.string.color_light_green
    AccentColor.LIME -> R.string.color_lime
    AccentColor.DEEP_ORANGE -> R.string.color_deep_orange
    AccentColor.ORANGE -> R.string.color_orange
    AccentColor.AMBER -> R.string.color_amber
    AccentColor.YELLOW -> R.string.color_yellow
    AccentColor.BROWN -> R.string.color_brown
    AccentColor.BLUE_GREY -> R.string.color_blue_grey
    AccentColor.GREY -> R.string.color_grey
    AccentColor.BLACK -> R.string.color_black
    AccentColor.MONOCHROME -> R.string.accent_monochrome
    AccentColor.CUSTOM -> R.string.accent_custom
}

/**
 * Resolves the primary visual display color for an [AccentColor] swatch.
 */
@Composable
internal fun getAccentDisplayColor(accent: AccentColor): Color {
    val isDark = isSystemInDarkTheme()
    return when (accent) {
        AccentColor.DYNAMIC -> MaterialTheme.colorScheme.primary
        AccentColor.MONOCHROME -> if (isDark) Color.White else Color.Black
        else -> accent.color ?: Color.Gray
    }
}

/**
 * Resolves the full Material 3 ColorScheme matching Arcile's exact theme engine resolution.
 */
@Composable
internal fun resolvePreviewColorScheme(
    accent: AccentColor,
    currentAccent: AccentColor?
): ColorScheme {
    val currentScheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val isDark = isSystemInDarkTheme()

    // If previewing the active accent, use active MaterialTheme.colorScheme directly for 100% fidelity
    if (accent == currentAccent) {
        return currentScheme
    }

    return remember(accent, isDark) {
        when {
            accent == AccentColor.MONOCHROME -> buildMonochromeScheme(isDark = isDark)
            accent == AccentColor.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }
            accent != AccentColor.DYNAMIC -> {
                val primaryColor = accent.color ?: Color(0xFF2196F3)
                buildScheme(primary = primaryColor, isDark = isDark)
            }
            else -> currentScheme
        }
    }
}

// ============================================================================
// MAIN SETTINGS ROW SELECTOR
// ============================================================================

/**
 * Main inline accent color selector row for Settings.
 * Displays horizontal quick swatches with long-press or tap to open full sheet. With
 * [onCustomAccent], a last swatch opens [CustomAccentSheet] for any color.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AccentColorSelector(
    currentAccent: AccentColor?,
    onAccentSelected: (AccentColor) -> Unit,
    customAccentHex: String = DefaultCustomAccentHex,
    onCustomAccent: ((String) -> Unit)? = null
) {
    var showPicker by remember { mutableStateOf(false) }
    var showCustom by remember { mutableStateOf(false) }
    val allAccents = remember { displayedAccentColors() }
    val customColor = parseHexColorOrNull(customAccentHex) ?: Color.Gray

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        // Section Header Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.ColorLens, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(
                text = stringResource(R.string.accent_color),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f)
            )

            // A labelled button, not a second palette icon beside the leading one, opens every color.
            val seeAllDescription = stringResource(R.string.select_accent_color)
            TextButton(
                onClick = { showPicker = true },
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.semantics { contentDescription = seeAllDescription }
            ) {
                Text(stringResource(R.string.see_all))
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Horizontal Quick Selection Swatches
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(allAccents, key = { it.name }) { accent ->
                val isSelected = currentAccent == accent
                val displayColor = getAccentDisplayColor(accent)
                InlineAccentSwatch(
                    displayColor = displayColor,
                    isSelected = isSelected,
                    label = stringResource(accentLabelRes(accent)),
                    onClick = { onAccentSelected(accent) },
                    onLongClick = { showPicker = true }
                ) {
                    when (accent) {
                        AccentColor.DYNAMIC -> {
                            Icon(
                                Icons.Default.ColorLens,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        AccentColor.MONOCHROME -> {
                            Icon(
                                Icons.Default.Contrast,
                                contentDescription = null,
                                tint = if (isSystemInDarkTheme()) Color.Black else Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        else -> SelectedCheck(visible = isSelected, background = displayColor)
                    }
                }
            }
            if (onCustomAccent != null) {
                item(key = AccentColor.CUSTOM.name) {
                    // Always opens the sheet: the color is the point, and Done applies it.
                    InlineAccentSwatch(
                        displayColor = customColor,
                        isSelected = currentAccent == AccentColor.CUSTOM,
                        label = stringResource(R.string.accent_custom),
                        onClick = { showCustom = true },
                        onLongClick = { showCustom = true }
                    ) {
                        Icon(
                            Icons.Default.Colorize,
                            contentDescription = null,
                            tint = readableOn(customColor),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        // Bottom sheet with smooth drag handle & swipe dismissal support
        if (showPicker) {
            AccentColorPickerSheet(
                currentAccent = currentAccent,
                onAccentSelected = { accent ->
                    onAccentSelected(accent)
                },
                onDismiss = { showPicker = false },
                onCustomRequested = onCustomAccent?.let {
                    {
                        showPicker = false
                        showCustom = true
                    }
                }
            )
        }
        if (showCustom && onCustomAccent != null) {
            CustomAccentSheet(
                initialColor = customColor,
                onApply = onCustomAccent,
                onDismiss = { showCustom = false }
            )
        }
    }
}

/** One quick swatch: it morphs to a squarer shape and grows a little when selected. */
@Composable
private fun InlineAccentSwatch(
    displayColor: Color,
    isSelected: Boolean,
    label: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    content: @Composable () -> Unit
) {
    // Expressive morphing corner radius
    val animatedCornerRadius by animateDpAsState(
        targetValue = if (isSelected) 14.dp else 26.dp,
        animationSpec = ArcileMotion.spring(dampingRatio = 0.7f, stiffness = 400f),
        label = "inlineCornerRadius"
    )

    // Expressive scale on selection
    val animatedScale by animateFloatAsState(
        targetValue = if (isSelected) 1.08f else 1f,
        animationSpec = ArcileMotion.spring(dampingRatio = 0.7f, stiffness = 400f),
        label = "inlineScale"
    )

    // Soft contrast ring without harsh white borders
    val isDark = isSystemInDarkTheme()
    val animatedBorderColor by animateColorAsState(
        targetValue = if (isSelected) {
            if (isDark) {
                if (displayColor.luminance() > 0.6f) Color.Black.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.4f)
            } else {
                if (displayColor.luminance() > 0.6f) Color.Black.copy(alpha = 0.6f) else displayColor
            }
        } else {
            displayColor.copy(alpha = 0.15f)
        },
        animationSpec = ArcileMotion.spring(stiffness = 300f),
        label = "inlineBorder"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .scale(animatedScale)
            .size(52.dp)
            .clip(RoundedCornerShape(animatedCornerRadius))
            .background(displayColor)
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = animatedBorderColor,
                shape = RoundedCornerShape(animatedCornerRadius)
            )
            .arcileCombinedClickable(onClick = onClick, onLongClick = onLongClick)
            .semantics {
                selected = isSelected
                contentDescription = label
            }
    ) {
        content()
    }
}

@Composable
private fun SelectedCheck(visible: Boolean, background: Color) {
    androidx.compose.animation.AnimatedVisibility(
        visible = visible,
        enter = scaleIn() + fadeIn(),
        exit = scaleOut() + fadeOut()
    ) {
        val iconTint = if (background.luminance() > 0.5f) Color.Black else Color.White
        Icon(
            Icons.Default.Check,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(24.dp)
        )
    }
}
