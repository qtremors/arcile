package dev.qtremors.arcile.core.ui.theme

const val DefaultCustomAccentHex = "#6750A4"

data class UiPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** Black pages and near-black cards whenever the theme is dark; custom themes keep their own. */
    val pureBlack: Boolean = false,
    val accentColor: AccentColor = AccentColor.DYNAMIC,
    /** The default theme's own accent, used when [accentColor] is [AccentColor.CUSTOM]. */
    val customAccentColorHex: String = DefaultCustomAccentHex,
    val harmonizeColors: Boolean = true,
    val vibrationsEnabled: Boolean = true,
    val doubleLineFilenames: Boolean = false,
    val marqueeFilenames: Boolean = false,
    val landscapeDualPaneEnabled: Boolean = false,
    /** What the second browser pane opens on launch; [secondPaneFolder] is used for [SecondPaneStart.FOLDER]. */
    val secondPaneStart: SecondPaneStart = SecondPaneStart.INTERNAL_STORAGE,
    val secondPaneFolder: String? = null,
    /** Dedicated icons for well-known storage folders such as DCIM, Download, and Recordings. */
    val specialFolderIconsEnabled: Boolean = false,
    /** Icons of the app a folder belongs to, such as WhatsApp or the default camera app. */
    val appFolderIconsEnabled: Boolean = false,
    val fileDetails: FileDetailVisibility = FileDetailVisibility(),
    val themePreset: ThemePreset = ThemePreset.NONE,
    val customPrimaryColorHex: String = "#BD93F9",
    val customBackgroundColorHex: String = "#282A36",
    /** Saved custom themes; the applied one's colors are the two fields above. */
    val customThemes: List<CustomTheme> = emptyList(),
    val activeCustomThemeId: String? = null,
    /** Each named theme's chosen dark style, such as Catppuccin's Mocha; missing means its first. */
    val themeDarkStyles: Map<ThemePreset, String> = emptyMap(),
    /** Each named theme's chosen accent, such as Catppuccin's mauve; missing means its default. */
    val themeAccents: Map<ThemePreset, String> = emptyMap()
)

enum class SecondPaneStart {
    INTERNAL_STORAGE,
    /** The folder the first pane shows when the second pane comes into view. */
    SAME_FOLDER,
    FOLDER;

    companion object {
        fun fromName(name: String?): SecondPaneStart = entries.firstOrNull { it.name == name } ?: INTERNAL_STORAGE
    }
}
