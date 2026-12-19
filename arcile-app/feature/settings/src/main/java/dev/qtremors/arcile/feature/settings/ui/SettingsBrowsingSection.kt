package dev.qtremors.arcile.feature.settings.ui

import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Expand
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Height
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Tab
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ListItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.ui.ArcileListSurface
import dev.qtremors.arcile.core.ui.settings.SettingsSectionHeader
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.settings.AppStartPageSelector
import dev.qtremors.arcile.core.ui.audio.rememberAudioPlayerPreferences
import dev.qtremors.arcile.core.ui.audio.topBarButtonEnabledState
import dev.qtremors.arcile.core.ui.theme.UiPreferences
import dev.qtremors.arcile.feature.settings.SettingsPreferences

@Composable
internal fun SettingsBrowsingSection(
    theme: UiPreferences,
    preferences: SettingsPreferences,
    actions: SettingsPreferenceActions,
    showHeading: Boolean = true
) {
    Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
        if (showHeading) SettingsSectionHeader(text = stringResource(R.string.section_browsing))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SettingsSectionHeader(text = stringResource(R.string.settings_browsing_launch_section))
            ArcileListSurface(modifier = Modifier.settingsAnchor(SettingsAnchors.START_PAGE)) {
                AppStartPageSelector(
                    currentPage = preferences.appStartPage,
                    onPageSelected = actions.appStartPageChange
                )
            }
            SettingsSwitchRow(
                title = stringResource(R.string.settings_remember_last_folder),
                description = stringResource(R.string.settings_remember_last_folder_description),
                checked = preferences.rememberLastFolder,
                switchTag = "remember_last_folder_switch",
                rowTag = "remember_last_folder_setting_row",
                leadingIcon = Icons.Default.FolderOpen,
                onCheckedChange = actions.rememberLastFolderChange
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SettingsSectionHeader(text = stringResource(R.string.settings_browsing_home_section))
            Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                HomeRecentCarouselLimit(
                    index = 0,
                    count = 2,
                    value = preferences.homeRecentCarouselLimit,
                    onValueChange = actions.homeRecentCarouselLimitChange
                )
                // Audio player options are stored with the player, not in the settings store.
                val audioPreferences = rememberAudioPlayerPreferences()
                val nowPlayingInTopBar by audioPreferences.topBarButtonEnabledState()
                SettingsSwitchRow(
                    index = 1,
                    count = 2,
                    title = stringResource(R.string.settings_now_playing_top_bar),
                    description = stringResource(R.string.settings_now_playing_top_bar_description),
                    checked = nowPlayingInTopBar,
                    switchTag = "now_playing_top_bar_switch",
                    rowTag = "now_playing_top_bar_setting_row",
                    leadingIcon = Icons.Default.MusicNote,
                    onCheckedChange = { audioPreferences.topBarButtonEnabled = it }
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SettingsSectionHeader(text = stringResource(R.string.settings_browsing_files_section))
            Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                SettingsSwitchRow(
                    index = 0,
                    count = 2,
                    title = stringResource(R.string.settings_show_thumbnails),
                    description = stringResource(R.string.settings_show_thumbnails_description),
                    checked = preferences.globalPresentation.showThumbnails,
                    switchTag = "thumbnail_switch",
                    rowTag = "thumbnail_setting_row",
                    leadingIcon = Icons.Default.Image,
                    onCheckedChange = actions.showThumbnailsChange
                )
                SettingsSwitchRow(
                    index = 1,
                    count = 2,
                    title = stringResource(R.string.settings_show_hidden_files),
                    description = stringResource(R.string.settings_show_hidden_files_description),
                    checked = preferences.showHiddenFiles,
                    switchTag = "hidden_files_switch",
                    rowTag = "hidden_files_setting_row",
                    leadingIcon = Icons.Default.VisibilityOff,
                    onCheckedChange = actions.showHiddenFilesChange
                )
            }
            ArcileListSurface(modifier = Modifier.settingsAnchor(SettingsAnchors.FOLDER_ICONS)) {
                FolderIconStyleSelector(theme = theme, onThemeChange = actions.themeChange)
            }
            ArcileListSurface(modifier = Modifier.settingsAnchor(SettingsAnchors.FILE_DETAILS)) {
                FileDetailsSelector(theme = theme, onThemeChange = actions.themeChange)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SettingsSectionHeader(text = stringResource(R.string.settings_browsing_layout_section))
            Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                SettingsSwitchRow(
                    index = 0,
                    count = 3,
                    title = stringResource(R.string.settings_browser_tabs),
                    description = stringResource(R.string.settings_browser_tabs_description),
                    checked = preferences.browserTabsEnabled,
                    switchTag = "browser_tabs_switch",
                    rowTag = "browser_tabs_setting_row",
                    leadingIcon = Icons.Default.Tab,
                    onCheckedChange = { checked ->
                        actions.browserTabsEnabledChange(checked)
                    }
                )
                SettingsSwitchRow(
                    index = 1,
                    count = 3,
                    title = stringResource(R.string.settings_expandable_app_bars),
                    description = stringResource(R.string.settings_expandable_app_bars_description),
                    checked = !preferences.expandableAppBar,
                    switchTag = "expandable_app_bars_switch",
                    rowTag = "expandable_app_bars_setting_row",
                    leadingIcon = Icons.Default.Expand,
                    onCheckedChange = { keepCollapsed ->
                        actions.expandableAppBarChange(!keepCollapsed)
                    }
                )
                SettingsSwitchRow(
                    index = 2,
                    count = 3,
                    title = stringResource(R.string.settings_landscape_dual_pane),
                    description = stringResource(R.string.settings_landscape_dual_pane_description),
                    checked = theme.landscapeDualPaneEnabled,
                    switchTag = "landscape_dual_pane_switch",
                    rowTag = "landscape_dual_pane_setting_row",
                    leadingIcon = Icons.Default.ViewColumn,
                    onCheckedChange = { checked ->
                        actions.themeChange(theme.withLandscapeDualPane(checked))
                    }
                )
            }
            ArcileListSurface(modifier = Modifier.settingsAnchor(SettingsAnchors.SECOND_PANE)) {
                SecondPaneStartSelector(theme = theme, onThemeChange = actions.themeChange)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SettingsSectionHeader(text = stringResource(R.string.settings_browsing_scrolling_section))
            Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                SettingsSwitchRow(
                    index = 0,
                    count = 2,
                    title = stringResource(R.string.settings_browser_scrollbar),
                    description = stringResource(R.string.settings_browser_scrollbar_description),
                    checked = preferences.browserScrollbarEnabled,
                    switchTag = "browser_scrollbar_switch",
                    rowTag = "browser_scrollbar_setting_row",
                    leadingIcon = Icons.Default.SwapVert,
                    onCheckedChange = actions.browserScrollbarEnabledChange
                )
                SettingsSwitchRow(
                    index = 1,
                    count = 2,
                    title = stringResource(R.string.settings_gallery_scrollbar),
                    description = stringResource(R.string.settings_gallery_scrollbar_description),
                    checked = preferences.galleryScrollbarEnabled,
                    switchTag = "gallery_scrollbar_switch",
                    rowTag = "gallery_scrollbar_setting_row",
                    leadingIcon = Icons.Default.Height,
                    onCheckedChange = actions.galleryScrollbarEnabledChange
                )
            }
        }
    }
}

@Composable
internal fun SettingsActivityPrivacySection(
    recordingEnabled: Boolean,
    onRecordingChange: (Boolean) -> Unit,
    showHeading: Boolean = true
) {
    Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
        if (showHeading) SettingsSectionHeader(text = stringResource(R.string.section_activity_privacy))
        SettingsSwitchRow(
            title = stringResource(R.string.settings_record_activity),
            description = stringResource(R.string.settings_record_activity_description),
            checked = recordingEnabled,
            switchTag = "record_activity_switch",
            rowTag = "record_activity_setting_row",
            leadingIcon = Icons.Default.History,
            onCheckedChange = onRecordingChange
        )
    }
}
