package dev.qtremors.arcile.feature.settings.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.ui.EmptyState
import dev.qtremors.arcile.core.ui.EmptyStateVariant
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.theme.expressiveSegmentedShapes
import dev.qtremors.arcile.core.ui.withTapHaptic
import java.text.Normalizer
import java.util.Locale

/** Where a search result goes: a setting on one of the pages here, or a screen of its own. */
internal sealed interface SettingsSearchTarget {
    /** [anchor] is the setting's tag on [page]; null opens the page at the top. */
    data class Setting(val page: SettingsPage, val anchor: String?) : SettingsSearchTarget
    data object Plugins : SettingsSearchTarget
    data object About : SettingsSearchTarget
}

/** A setting as the index knows it: the strings its row shows, plus other words people use for it. */
internal class SettingsSearchEntry(
    @StringRes val title: Int,
    @StringRes val description: Int?,
    @StringRes val keywords: Int?,
    val target: SettingsSearchTarget
)

/** An entry with its strings read, ready to match. */
internal data class SettingsSearchItem(
    val title: String,
    val description: String?,
    val keywords: String,
    val place: String,
    val target: SettingsSearchTarget
)

private fun setting(
    @StringRes title: Int,
    @StringRes description: Int?,
    page: SettingsPage,
    anchor: String?,
    @StringRes keywords: Int? = null
) = SettingsSearchEntry(title, description, keywords, SettingsSearchTarget.Setting(page, anchor))

/**
 * Every setting, in page order. Adding a setting to a page means adding it here too, with the tag
 * its row carries; the anchors test checks each tag is one the pages use.
 */
internal val SettingsSearchIndex: List<SettingsSearchEntry> = listOf(
    setting(R.string.theme_mode, null, SettingsPage.APPEARANCE, SettingsAnchors.THEME_MODE, R.string.settings_search_keywords_theme_mode),
    setting(R.string.settings_pure_black, R.string.settings_pure_black_description, SettingsPage.APPEARANCE, SettingsAnchors.THEME_MODE, R.string.settings_search_keywords_pure_black),
    setting(R.string.accent_color, null, SettingsPage.APPEARANCE, SettingsAnchors.ACCENT, R.string.settings_search_keywords_accent),
    setting(R.string.settings_theme_preset, null, SettingsPage.APPEARANCE, SettingsAnchors.THEMES, R.string.settings_search_keywords_themes),
    setting(R.string.theme_section_yours, null, SettingsPage.APPEARANCE, SettingsAnchors.YOUR_THEMES, R.string.settings_search_keywords_your_themes),
    setting(R.string.settings_harmonize_colors, R.string.settings_harmonize_colors_description, SettingsPage.APPEARANCE, "harmonize_colors_setting_row"),
    setting(R.string.settings_filename_display, null, SettingsPage.APPEARANCE, SettingsAnchors.FILENAME_DISPLAY, R.string.settings_search_keywords_filename_display),
    setting(R.string.settings_vibrations, null, SettingsPage.APPEARANCE, "vibrations_setting_row", R.string.settings_search_keywords_vibrations),
    setting(R.string.settings_app_start_page, null, SettingsPage.BROWSING, SettingsAnchors.START_PAGE, R.string.settings_search_keywords_start_page),
    setting(R.string.settings_remember_last_folder, R.string.settings_remember_last_folder_description, SettingsPage.BROWSING, "remember_last_folder_setting_row"),
    setting(R.string.settings_home_recent_carousel_limit, null, SettingsPage.BROWSING, SettingsAnchors.RECENT_ON_HOME),
    setting(R.string.settings_now_playing_top_bar, R.string.settings_now_playing_top_bar_description, SettingsPage.BROWSING, "now_playing_top_bar_setting_row", R.string.settings_search_keywords_now_playing),
    setting(R.string.settings_show_thumbnails, R.string.settings_show_thumbnails_description, SettingsPage.BROWSING, "thumbnail_setting_row", R.string.settings_search_keywords_thumbnails),
    setting(R.string.settings_show_hidden_files, R.string.settings_show_hidden_files_description, SettingsPage.BROWSING, "hidden_files_setting_row"),
    setting(R.string.settings_folder_icon_style, R.string.settings_folder_icon_style_description, SettingsPage.BROWSING, SettingsAnchors.FOLDER_ICONS),
    setting(R.string.settings_file_details, R.string.settings_file_details_description, SettingsPage.BROWSING, SettingsAnchors.FILE_DETAILS, R.string.settings_search_keywords_file_details),
    setting(R.string.settings_browser_tabs, R.string.settings_browser_tabs_description, SettingsPage.BROWSING, "browser_tabs_setting_row"),
    setting(R.string.settings_expandable_app_bars, R.string.settings_expandable_app_bars_description, SettingsPage.BROWSING, "expandable_app_bars_setting_row"),
    setting(R.string.settings_landscape_dual_pane, R.string.settings_landscape_dual_pane_description, SettingsPage.BROWSING, "landscape_dual_pane_setting_row", R.string.settings_search_keywords_dual_pane),
    setting(R.string.settings_second_pane, null, SettingsPage.BROWSING, SettingsAnchors.SECOND_PANE, R.string.settings_search_keywords_second_pane),
    setting(R.string.settings_browser_scrollbar, R.string.settings_browser_scrollbar_description, SettingsPage.BROWSING, "browser_scrollbar_setting_row", R.string.settings_search_keywords_browser_scrollbar),
    setting(R.string.settings_gallery_scrollbar, R.string.settings_gallery_scrollbar_description, SettingsPage.BROWSING, "gallery_scrollbar_setting_row", R.string.settings_search_keywords_gallery_scrollbar),
    setting(R.string.settings_file_opening_title, R.string.settings_file_opening_explanation, SettingsPage.FILE_OPENING, null, R.string.settings_search_keywords_file_opening),
    setting(R.string.settings_file_opening_other, R.string.settings_file_opening_custom_description, SettingsPage.FILE_OPENING, null, R.string.settings_search_keywords_extensions),
    setting(R.string.settings_record_activity, R.string.settings_record_activity_description, SettingsPage.PRIVACY, "record_activity_setting_row", R.string.settings_search_keywords_activity),
    setting(R.string.storage_management_title, null, SettingsPage.STORAGE, null, R.string.settings_search_keywords_storage),
    setting(R.string.clear_external_access_cache, null, SettingsPage.STORAGE, "external_cache_setting_row"),
    setting(R.string.settings_backup_export, R.string.settings_backup_export_description, SettingsPage.BACKUP, null),
    setting(R.string.settings_backup_restore, R.string.settings_backup_restore_description, SettingsPage.BACKUP, null),
    SettingsSearchEntry(R.string.plugins_title, R.string.plugins_settings_description, null, SettingsSearchTarget.Plugins),
    SettingsSearchEntry(R.string.about_headline, R.string.about_description, R.string.settings_search_keywords_about, SettingsSearchTarget.About)
)

/** Tags for settings that are whole cards rather than one row with a tag of its own. */
internal object SettingsAnchors {
    const val THEME_MODE = "theme_mode_card"
    const val ACCENT = "accent_color_card"
    const val THEMES = "themes_card"
    const val YOUR_THEMES = "your_themes_card"
    const val FILENAME_DISPLAY = "filename_display_card"
    const val RECENT_ON_HOME = "home_recent_carousel_limit_setting"
    const val FOLDER_ICONS = "folder_icon_style_card"
    const val FILE_DETAILS = "file_details_card"
    const val START_PAGE = "app_start_page_card"
    const val SECOND_PANE = "second_pane_card"
}

/**
 * Settings matching [query]: every word has to appear in the name, description, other words or
 * page. Names that start with the query come first, then names containing it, then the rest, each
 * in page order. Accents and case are ignored, so "rose" finds "Rosé".
 */
internal fun searchSettings(query: String, items: List<SettingsSearchItem>): List<SettingsSearchItem> {
    val words = query.foldForSearch().split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (words.isEmpty()) return emptyList()
    val phrase = words.joinToString(" ")
    return items
        .mapNotNull { item ->
            val title = item.title.foldForSearch()
            val everything = listOfNotNull(title, item.description?.foldForSearch(), item.keywords.foldForSearch(), item.place.foldForSearch())
                .joinToString(" ")
            if (words.any { it !in everything }) return@mapNotNull null
            val rank = when {
                title.startsWith(phrase) -> 0
                words.all { it in title } -> 1
                else -> 2
            }
            rank to item
        }
        .sortedBy { it.first }
        .map { it.second }
}

private fun String.foldForSearch(): String =
    Normalizer.normalize(lowercase(Locale.getDefault()), Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")

internal val SettingsPage.icon: ImageVector
    get() = when (this) {
        SettingsPage.APPEARANCE -> Icons.Default.Palette
        SettingsPage.BROWSING -> Icons.Default.FolderOpen
        SettingsPage.FILE_OPENING -> Icons.AutoMirrored.Filled.OpenInNew
        SettingsPage.PRIVACY -> Icons.Default.History
        SettingsPage.STORAGE -> Icons.Default.Storage
        SettingsPage.BACKUP -> Icons.Default.SaveAlt
    }

/** The index with its strings read in the app's language. */
@Composable
internal fun rememberSettingsSearchItems(): List<SettingsSearchItem> {
    // Resources, not the context: they change with the language, so the index rebuilds with it.
    val resources = androidx.compose.ui.platform.LocalResources.current
    val plugins = stringResource(R.string.plugins_title)
    val about = stringResource(R.string.about_headline)
    return androidx.compose.runtime.remember(resources) {
        SettingsSearchIndex.map { entry ->
            SettingsSearchItem(
                title = resources.getString(entry.title),
                description = entry.description?.let(resources::getString),
                keywords = entry.keywords?.let(resources::getString).orEmpty(),
                place = when (val target = entry.target) {
                    is SettingsSearchTarget.Setting -> resources.getString(target.page.title)
                    SettingsSearchTarget.Plugins -> plugins
                    SettingsSearchTarget.About -> about
                },
                target = entry.target
            )
        }
    }
}

/** Results as one connected group, each naming the page it is on; an empty state when none match. */
internal fun LazyListScope.settingsSearchResults(
    results: List<SettingsSearchItem>,
    onOpen: (SettingsSearchTarget) -> Unit
) {
    if (results.isEmpty()) {
        item {
            EmptyState(
                variant = EmptyStateVariant.Search,
                title = stringResource(R.string.settings_search_empty),
                modifier = Modifier.testTag("settings_search_empty")
            )
        }
        return
    }
    item {
        Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
            results.forEachIndexed { index, result ->
                SettingsSearchResultRow(result, index, results.size, onClick = { onOpen(result.target) })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SettingsSearchResultRow(result: SettingsSearchItem, index: Int, count: Int, onClick: () -> Unit) {
    val icon = when (val target = result.target) {
        is SettingsSearchTarget.Setting -> target.page.icon
        SettingsSearchTarget.Plugins -> Icons.Default.Extension
        SettingsSearchTarget.About -> Icons.Default.Info
    }
    SegmentedListItem(
        onClick = withTapHaptic(onClick),
        shapes = expressiveSegmentedShapes(index = index, count = count),
        overlineContent = { Text(result.place, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        content = { Text(result.title) },
        supportingContent = result.description?.let { { Text(it, maxLines = 2, overflow = TextOverflow.Ellipsis) } },
        leadingContent = {
            Box(Modifier.fillMaxHeight(), contentAlignment = Alignment.Center) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
                    }
                }
            }
        },
        trailingContent = {
            Box(Modifier.fillMaxHeight(), contentAlignment = Alignment.Center) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.height(IntrinsicSize.Min).testTag("settings_search_result_$index")
    )
}
