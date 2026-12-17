package dev.qtremors.arcile.core.ui.theme

data class UiPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** Black pages and near-black cards whenever the theme is dark; custom themes keep their own. */
    val pureBlack: Boolean = false,
    val accentColor: AccentColor = AccentColor.DYNAMIC,
    val harmonizeColors: Boolean = true,
    val vibrationsEnabled: Boolean = true,
    val doubleLineFilenames: Boolean = false,
    val marqueeFilenames: Boolean = false,
    val landscapeDualPaneEnabled: Boolean = false,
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
