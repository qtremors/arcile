@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package dev.qtremors.arcile.feature.settings.ui

import androidx.compose.material.icons.filled.Gradient
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.storage.domain.SharedFilePreferences
import dev.qtremors.arcile.core.ui.ArcileListSurface
import dev.qtremors.arcile.core.ui.settings.SettingsSectionHeader
import dev.qtremors.arcile.core.ui.ArcileSlider
import dev.qtremors.arcile.core.ui.ArcileToggleRow
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.rememberArcileHaptics
import dev.qtremors.arcile.core.ui.settings.AccentColorSelector
import dev.qtremors.arcile.core.ui.settings.SettingsChoiceHeader
import dev.qtremors.arcile.core.ui.settings.SettingsConnectedChoices
import dev.qtremors.arcile.core.ui.settings.ThemeModeSelector
import dev.qtremors.arcile.core.ui.theme.AccentColor
import dev.qtremors.arcile.core.ui.theme.ThemePreset
import dev.qtremors.arcile.core.ui.theme.UiPreferences
import dev.qtremors.arcile.core.ui.theme.expressiveSegmentedShapes

internal enum class FilenameDisplayMode {
    SINGLE_LINE,
    TWO_LINES,
    AUTO_SCROLL
}

internal val UiPreferences.filenameDisplayMode: FilenameDisplayMode
    get() = when {
        doubleLineFilenames -> FilenameDisplayMode.TWO_LINES
        marqueeFilenames -> FilenameDisplayMode.AUTO_SCROLL
        else -> FilenameDisplayMode.SINGLE_LINE
    }

internal fun UiPreferences.withFilenameDisplayMode(mode: FilenameDisplayMode): UiPreferences = when (mode) {
    FilenameDisplayMode.SINGLE_LINE -> copy(doubleLineFilenames = false, marqueeFilenames = false)
    FilenameDisplayMode.TWO_LINES -> copy(doubleLineFilenames = true, marqueeFilenames = false)
    FilenameDisplayMode.AUTO_SCROLL -> copy(marqueeFilenames = true, doubleLineFilenames = false)
}

@Composable
internal fun FilenameDisplaySelector(
    currentMode: FilenameDisplayMode,
    onModeSelected: (FilenameDisplayMode) -> Unit
) {
    val haptics = rememberArcileHaptics()
    val labels = mapOf(
        FilenameDisplayMode.SINGLE_LINE to stringResource(R.string.filename_display_single),
        FilenameDisplayMode.TWO_LINES to stringResource(R.string.filename_display_double),
        FilenameDisplayMode.AUTO_SCROLL to stringResource(R.string.filename_display_scroll)
    )
    val modes = FilenameDisplayMode.entries
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
        SettingsChoiceHeader(
            title = stringResource(R.string.settings_filename_display),
            icon = Icons.Default.TextFields
        )
        SettingsConnectedChoices(
            options = modes.map(labels::getValue),
            isSelected = { modes[it] == currentMode },
            onSelectionChanged = { index, checked ->
                if (checked) {
                    haptics.toggleMenu()
                    onModeSelected(modes[index])
                }
            },
            dynamicExpand = true,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp)
        )
    }
}

@Composable
internal fun SettingsAppearanceSection(
    theme: UiPreferences,
    preferences: dev.qtremors.arcile.feature.settings.SettingsPreferences,
    actions: SettingsPreferenceActions,
    showHeading: Boolean = true
) {
    Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
        if (showHeading) SettingsSectionHeader(text = stringResource(R.string.section_appearance))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SettingsSectionHeader(text = stringResource(R.string.settings_appearance_theme_section))
            // The base every theme sits on (mode and pure black), the result, the default theme's
            // accents, then the themes and your own.
            ArcileListSurface(modifier = Modifier.settingsAnchor(SettingsAnchors.THEME_MODE)) {
                ThemeModeSelector(uiPreferences = theme, onChange = actions.themeChange)
            }
            ArcileListSurface {
                ThemePreviewCard(uiPreferences = theme)
            }
            ArcileListSurface(modifier = Modifier.settingsAnchor(SettingsAnchors.ACCENT)) {
                // Picking an accent here means the default theme in that color.
                AccentColorSelector(
                    currentAccent = theme.accentColor.takeIf { theme.themePreset == ThemePreset.NONE },
                    onAccentSelected = { actions.themeChange(theme.copy(themePreset = ThemePreset.NONE, accentColor = it)) },
                    customAccentHex = theme.customAccentColorHex,
                    onCustomAccent = { hex ->
                        actions.themeChange(
                            theme.copy(themePreset = ThemePreset.NONE, accentColor = AccentColor.CUSTOM, customAccentColorHex = hex)
                        )
                    }
                )
            }
            ArcileListSurface(modifier = Modifier.settingsAnchor(SettingsAnchors.THEMES)) {
                BuiltInThemes(uiPreferences = theme, onThemeChange = actions.themeChange)
            }
            ArcileListSurface(modifier = Modifier.settingsAnchor(SettingsAnchors.YOUR_THEMES)) {
                YourThemes(uiPreferences = theme, onThemeChange = actions.themeChange)
            }
            SettingsSwitchRow(
                title = stringResource(R.string.settings_harmonize_colors),
                description = stringResource(R.string.settings_harmonize_colors_description),
                checked = theme.harmonizeColors,
                switchTag = "harmonize_colors_switch",
                rowTag = "harmonize_colors_setting_row",
                leadingIcon = Icons.Default.Gradient,
                onCheckedChange = { checked ->
                    actions.themeChange(theme.copy(harmonizeColors = checked))
                }
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SettingsSectionHeader(text = stringResource(R.string.settings_appearance_names_section))
            ArcileListSurface(modifier = Modifier.settingsAnchor(SettingsAnchors.FILENAME_DISPLAY)) {
                FilenameDisplaySelector(
                    currentMode = theme.filenameDisplayMode,
                    onModeSelected = { actions.themeChange(theme.withFilenameDisplayMode(it)) }
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SettingsSectionHeader(text = stringResource(R.string.settings_appearance_feedback_section))
            SettingsSwitchRow(
                title = stringResource(R.string.settings_vibrations),
                checked = theme.vibrationsEnabled,
                switchTag = "vibrations_switch",
                rowTag = "vibrations_setting_row",
                leadingIcon = Icons.Default.Vibration,
                onCheckedChange = { checked ->
                    actions.themeChange(theme.copy(vibrationsEnabled = checked))
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SettingsSwitchRow(
    index: Int = 0,
    count: Int = 1,
    title: String,
    description: String? = null,
    checked: Boolean,
    switchTag: String,
    rowTag: String,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    ArcileToggleRow(
        title = title,
        checked = checked,
        onCheckedChange = onCheckedChange,
        // Tagged as an anchor so search can scroll to it and outline it in its own segment shape.
        modifier = Modifier.settingsAnchor(rowTag, expressiveSegmentedShapes(index, count).shape),
        description = description,
        icon = leadingIcon,
        index = index,
        count = count,
        enabled = enabled,
        switchModifier = Modifier.testTag(switchTag)
    )
}

internal fun UiPreferences.withDoubleLineFilenames(enabled: Boolean): UiPreferences = copy(
    doubleLineFilenames = enabled,
    marqueeFilenames = if (enabled) false else marqueeFilenames
)

internal fun UiPreferences.withMarqueeFilenames(enabled: Boolean): UiPreferences = copy(
    marqueeFilenames = enabled,
    doubleLineFilenames = if (enabled) false else doubleLineFilenames
)

internal fun UiPreferences.withLandscapeDualPane(enabled: Boolean): UiPreferences = copy(
    landscapeDualPaneEnabled = enabled
)

internal fun UiPreferences.withSpecialFolderIcons(enabled: Boolean): UiPreferences = copy(
    specialFolderIconsEnabled = enabled
)

internal fun UiPreferences.withAppFolderIcons(enabled: Boolean): UiPreferences = copy(
    appFolderIconsEnabled = enabled
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun HomeRecentCarouselLimit(
    index: Int,
    count: Int,
    value: Int,
    onValueChange: (Int) -> Unit
) {
    SegmentedListItem(
        shapes = expressiveSegmentedShapes(index = index, count = count),
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        modifier = Modifier.settingsAnchor(SettingsAnchors.RECENT_ON_HOME, expressiveSegmentedShapes(index, count).shape),
        leadingContent = {
            Icon(Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        },
        content = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.settings_home_recent_carousel_limit))
                Text(
                    text = if (value == 0) {
                        stringResource(R.string.settings_home_recent_carousel_hidden)
                    } else {
                        pluralStringResource(R.plurals.settings_home_recent_carousel_count, value, value)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ArcileSlider(
                    value = value.toFloat(),
                    onValueChange = { changed ->
                        val rounded = changed.toInt()
                        if (rounded != value) {
                            onValueChange(rounded)
                        }
                    },
                    valueRange = SharedFilePreferences.MIN_HOME_RECENT_CAROUSEL_LIMIT.toFloat()..
                        SharedFilePreferences.MAX_HOME_RECENT_CAROUSEL_LIMIT.toFloat(),
                    steps = SharedFilePreferences.MAX_HOME_RECENT_CAROUSEL_LIMIT - 1,
                    modifier = Modifier.testTag("home_recent_carousel_limit_slider")
                )
            }
        }
    )
}
