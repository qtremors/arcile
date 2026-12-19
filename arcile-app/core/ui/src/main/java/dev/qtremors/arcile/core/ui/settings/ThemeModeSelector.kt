package dev.qtremors.arcile.core.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.InvertColors
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.SettingsSuggest
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.ui.ArcileToggleRow
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.rememberArcileHaptics
import dev.qtremors.arcile.core.ui.theme.ThemeMode
import dev.qtremors.arcile.core.ui.theme.UiPreferences
import dev.qtremors.arcile.core.ui.theme.resolveColorScheme

/** The four ways the app can look: by the system, light, dark, or dark on pure black. */
private enum class ModeChoice(val tag: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark"),
    OLED("oled");

    fun isSelected(preferences: UiPreferences): Boolean = when (this) {
        SYSTEM -> preferences.themeMode == ThemeMode.SYSTEM
        LIGHT -> preferences.themeMode == ThemeMode.LIGHT
        DARK -> preferences.themeMode == ThemeMode.DARK && !preferences.pureBlack
        OLED -> preferences.themeMode == ThemeMode.DARK && preferences.pureBlack
    }

    /** System and Light keep pure black for later; Dark and OLED are dark without and with it. */
    fun applyTo(preferences: UiPreferences): UiPreferences = when (this) {
        SYSTEM -> preferences.copy(themeMode = ThemeMode.SYSTEM)
        LIGHT -> preferences.copy(themeMode = ThemeMode.LIGHT)
        DARK -> preferences.copy(themeMode = ThemeMode.DARK, pureBlack = false)
        OLED -> preferences.copy(themeMode = ThemeMode.DARK, pureBlack = true)
    }
}

/**
 * Theme mode as four tiles, each painted in what that mode gives with the current theme. Pure
 * black is its own tile; under System a switch decides it for when the system turns dark.
 */
@Composable
fun ThemeModeSelector(
    uiPreferences: UiPreferences,
    onChange: (UiPreferences) -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    // Dark styles and custom backgrounds differ by mode, so each tile asks the theme itself.
    val schemes = remember(uiPreferences, systemDark, context) {
        fun scheme(mode: ThemeMode, pureBlack: Boolean) =
            resolveColorScheme(context, uiPreferences.copy(themeMode = mode, pureBlack = pureBlack), systemDark)
        val light = scheme(ThemeMode.LIGHT, false)
        mapOf(
            ModeChoice.SYSTEM to listOf(light, scheme(ThemeMode.DARK, uiPreferences.pureBlack)),
            ModeChoice.LIGHT to listOf(light),
            ModeChoice.DARK to listOf(scheme(ThemeMode.DARK, false)),
            ModeChoice.OLED to listOf(scheme(ThemeMode.DARK, true))
        )
    }

    Column(modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp)) {
        SettingsChoiceHeader(
            title = stringResource(R.string.theme_mode),
            icon = Icons.Default.Contrast
        )
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ModeChoice.entries.forEach { choice ->
                val (label, icon) = when (choice) {
                    ModeChoice.SYSTEM -> stringResource(R.string.theme_system) to Icons.Default.SettingsSuggest
                    ModeChoice.LIGHT -> stringResource(R.string.theme_light) to Icons.Default.LightMode
                    ModeChoice.DARK -> stringResource(R.string.theme_dark) to Icons.Default.DarkMode
                    ModeChoice.OLED -> stringResource(R.string.theme_oled) to Icons.Default.InvertColors
                }
                ModeTile(
                    label = label,
                    icon = icon,
                    schemes = schemes.getValue(choice),
                    selected = choice.isSelected(uiPreferences),
                    onClick = { onChange(choice.applyTo(uiPreferences)) },
                    modifier = Modifier.weight(1f).testTag("theme_mode_${choice.tag}")
                )
            }
        }
        // Dark and OLED already say it; only System leaves it open.
        AnimatedVisibility(
            visible = uiPreferences.themeMode == ThemeMode.SYSTEM,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            ArcileToggleRow(
                title = stringResource(R.string.settings_pure_black),
                description = stringResource(R.string.settings_pure_black_system_description),
                checked = uiPreferences.pureBlack,
                onCheckedChange = { onChange(uiPreferences.copy(pureBlack = it)) },
                icon = Icons.Default.InvertColors,
                containerColor = Color.Transparent,
                modifier = Modifier.padding(top = 8.dp).testTag("pure_black_setting_row"),
                switchModifier = Modifier.testTag("pure_black_switch")
            )
        }
        if (uiPreferences.themeMode != ThemeMode.SYSTEM) Spacer(Modifier.height(12.dp))
    }
}

private val TileShape = RoundedCornerShape(20.dp)
private val PageShape = RoundedCornerShape(16.dp)

/** A small page in [schemes]' colors (two, split corner to corner, for System) with its name under it. */
@Composable
private fun ModeTile(
    label: String,
    icon: ImageVector,
    schemes: List<ColorScheme>,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberArcileHaptics()
    val ring by animateColorAsState(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent, label = "modeRing")
    val labelColor by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "modeLabel"
    )
    val hairline = MaterialTheme.colorScheme.outlineVariant
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .clip(TileShape)
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = {
                    if (!selected) haptics.selectionChanged()
                    onClick()
                }
            )
            .padding(bottom = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(76.dp)
                .border(2.dp, ring, TileShape)
                .padding(4.dp)
                .clip(PageShape)
                .border(1.dp, hairline, PageShape)
        ) {
            Canvas(Modifier.fillMaxSize()) {
                if (schemes.size == 1) {
                    drawModePage(schemes[0])
                } else {
                    val lightHalf = Path().apply {
                        moveTo(0f, 0f); lineTo(size.width, 0f); lineTo(0f, size.height); close()
                    }
                    val darkHalf = Path().apply {
                        moveTo(size.width, 0f); lineTo(size.width, size.height); lineTo(0f, size.height); close()
                    }
                    clipPath(lightHalf) { drawModePage(schemes[0]) }
                    clipPath(darkHalf) { drawModePage(schemes[1]) }
                }
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp)
        ) {
            Icon(icon, contentDescription = null, tint = labelColor, modifier = Modifier.size(16.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** The page, a card on it with an accent dot and a line of text: enough to see the mode's colors. */
private fun DrawScope.drawModePage(scheme: ColorScheme) {
    drawRect(scheme.background)
    val unit = size.height / 10f
    val card = Size(size.width - unit * 2.4f, unit * 4.2f)
    val cardTop = Offset(unit * 1.2f, size.height - card.height - unit * 1.2f)
    drawRoundRect(scheme.surfaceContainer, cardTop, card, CornerRadius(unit * 1.4f))
    val dot = unit * 1.1f
    drawCircle(scheme.primary, dot, Offset(cardTop.x + unit * 1.1f + dot, cardTop.y + card.height / 2f))
    val lineStart = cardTop.x + unit * 1.1f + dot * 2 + unit
    drawRoundRect(
        scheme.onSurfaceVariant.copy(alpha = 0.6f),
        Offset(lineStart, cardTop.y + card.height / 2f - unit * 0.4f),
        Size((cardTop.x + card.width - unit * 1.2f - lineStart).coerceAtLeast(0f), unit * 0.8f),
        CornerRadius(unit * 0.4f)
    )
    // A title bar line, so the page reads as a page.
    drawRoundRect(
        scheme.onSurface.copy(alpha = 0.7f),
        Offset(unit * 1.4f, unit * 1.4f),
        Size(size.width * 0.42f, unit * 0.9f),
        CornerRadius(unit * 0.45f)
    )
}
