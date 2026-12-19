package dev.qtremors.arcile.core.ui.theme

import androidx.compose.ui.graphics.Color

/** Light or dark. Pure black is a separate switch on top of dark; stored "OLED" reads as dark plus pure black. */
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class AccentColor(val color: Color?) {
    DYNAMIC(null), // Handled by Material3 dynamic colors

    // Row 1
    RED(AccentRed),
    PINK(AccentPink),
    PURPLE(AccentPurple),
    DEEP_PURPLE(AccentDeepPurple),

    // Row 2
    CYAN(AccentCyan),
    LIGHT_BLUE(AccentLightBlue),
    BLUE(AccentBlue),
    INDIGO(AccentIndigo),

    // Row 3
    TEAL(AccentTeal),
    GREEN(AccentGreen),
    LIGHT_GREEN(AccentLightGreen),
    LIME(AccentLime),

    // Row 4
    DEEP_ORANGE(AccentDeepOrange),
    ORANGE(AccentOrange),
    AMBER(AccentAmber),
    YELLOW(AccentYellow),

    // Row 5
    BROWN(AccentBrown),
    BLUE_GREY(AccentBlueGrey),
    GREY(AccentGrey),
    BLACK(AccentBlack),

    MONOCHROME(null), // Handled as a true neutral scheme

    /** Any color the user picks, kept in [UiPreferences.customAccentColorHex]. */
    CUSTOM(null)
}



/** NONE is the default theme (wallpaper, Material accents or monochrome); CUSTOM is a saved theme. */
enum class ThemePreset {
    NONE,
    CATPPUCCIN,
    DRACULA,
    TOKYO_NIGHT,
    ROSE_PINE,
    GRUVBOX,
    SOLARIZED,
    EVERFOREST,
    CUSTOM
}
