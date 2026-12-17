package dev.qtremors.arcile.core.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * The named themes, in gallery order, from each project's own published palette:
 * Catppuccin palette.json, the Dracula spec (Dracula and Alucard), folke/tokyonight.nvim (Day from
 * its generated extras), rose-pine-palette, gruvbox, Solarized and sainnhe/everforest (medium).
 *
 * Theme and flavor names are the projects' own and aren't translated. To add a theme, add a
 * [ThemePreset] entry and a family here; the gallery, accents, dark styles, pure black, backups
 * and previews pick it up.
 */
object ThemeCatalog {

    val families: List<ThemeFamily> by lazy {
        listOf(catppuccin, dracula, tokyoNight, rosePine, gruvbox, solarized, everforest)
    }

    fun family(preset: ThemePreset): ThemeFamily? = families.firstOrNull { it.preset == preset }

    private fun hex(value: Long) = Color(0xFF000000 or value)

    private val catppuccin by lazy {
        fun flavor(
            id: String, name: String, accents: List<Long>,
            text: Long, subtext: Long, overlay0: Long, surface0: Long, base: Long, crust: Long, light: Boolean
        ) = ThemeFlavor(
            id = id,
            name = name,
            page = hex(base),
            // Dark flavors lift cards to surface0; Latte sinks them to crust.
            container = hex(if (light) crust else surface0),
            text = hex(text),
            subtext = hex(subtext),
            outline = hex(overlay0),
            error = hex(accents[4]),
            accents = CatppuccinAccents.zip(accents.map(::hex)).toMap()
        )
        ThemeFamily(
            preset = ThemePreset.CATPPUCCIN,
            name = "Catppuccin",
            light = flavor(
                "latte", "Latte",
                listOf(0xdc8a78, 0xdd7878, 0xea76cb, 0x8839ef, 0xd20f39, 0xe64553, 0xfe640b,
                    0xdf8e1d, 0x40a02b, 0x179299, 0x04a5e5, 0x209fb5, 0x1e66f5, 0x7287fd),
                text = 0x4c4f69, subtext = 0x5c5f77, overlay0 = 0x9ca0b0, surface0 = 0xccd0da,
                base = 0xeff1f5, crust = 0xdce0e8, light = true
            ),
            darks = listOf(
                flavor(
                    "mocha", "Mocha",
                    listOf(0xf5e0dc, 0xf2cdcd, 0xf5c2e7, 0xcba6f7, 0xf38ba8, 0xeba0ac, 0xfab387,
                        0xf9e2af, 0xa6e3a1, 0x94e2d5, 0x89dceb, 0x74c7ec, 0x89b4fa, 0xb4befe),
                    text = 0xcdd6f4, subtext = 0xa6adc8, overlay0 = 0x6c7086, surface0 = 0x313244,
                    base = 0x1e1e2e, crust = 0x11111b, light = false
                ),
                flavor(
                    "macchiato", "Macchiato",
                    listOf(0xf4dbd6, 0xf0c6c6, 0xf5bde6, 0xc6a0f6, 0xed8796, 0xee99a0, 0xf5a97f,
                        0xeed49f, 0xa6da95, 0x8bd5ca, 0x91d7e3, 0x7dc4e4, 0x8aadf4, 0xb7bdf8),
                    text = 0xcad3f5, subtext = 0xa5adcb, overlay0 = 0x6e738d, surface0 = 0x363a4f,
                    base = 0x24273a, crust = 0x181926, light = false
                ),
                flavor(
                    "frappe", "Frappé",
                    listOf(0xf2d5cf, 0xeebebe, 0xf4b8e4, 0xca9ee6, 0xe78284, 0xea999c, 0xef9f76,
                        0xe5c890, 0xa6d189, 0x81c8be, 0x99d1db, 0x85c1dc, 0x8caaee, 0xbabbf1),
                    text = 0xc6d0f5, subtext = 0xa5adce, overlay0 = 0x737994, surface0 = 0x414559,
                    base = 0x303446, crust = 0x232634, light = false
                )
            ),
            defaultAccent = "mauve",
            tertiaryAccent = "pink",
            roles = ThemeColorRoles("green", "red", "peach", "blue", "mauve", "teal", success = "green", warning = "yellow")
        )
    }

    private val CatppuccinAccents = listOf(
        "rosewater", "flamingo", "pink", "mauve", "red", "maroon", "peach",
        "yellow", "green", "teal", "sky", "sapphire", "blue", "lavender"
    )

    private val dracula by lazy {
        // The spec gives a background and a selection color; cards sit halfway between them.
        fun flavor(id: String, name: String, background: Long, selection: Long, foreground: Long, comment: Long, accents: List<Long>) =
            ThemeFlavor(
                id = id,
                name = name,
                page = hex(background),
                container = mix(hex(background), hex(selection), 0.5f),
                text = hex(foreground),
                subtext = mix(hex(foreground), hex(background), 0.25f),
                outline = hex(comment),
                error = hex(accents[5]),
                accents = DraculaAccents.zip(accents.map(::hex)).toMap()
            )
        ThemeFamily(
            preset = ThemePreset.DRACULA,
            name = "Dracula",
            light = flavor(
                "alucard", "Alucard", 0xfffbeb, 0xcfcfde, 0x1f1f1f, 0x6c664b,
                listOf(0x644ac9, 0xa3144d, 0x036a96, 0x14710a, 0xa34d14, 0xcb3a2a, 0x846e15)
            ),
            darks = listOf(
                flavor(
                    "dracula", "Dracula", 0x282a36, 0x44475a, 0xf8f8f2, 0x6272a4,
                    listOf(0xbd93f9, 0xff79c6, 0x8be9fd, 0x50fa7b, 0xffb86c, 0xff5555, 0xf1fa8c)
                )
            ),
            defaultAccent = "purple",
            tertiaryAccent = "pink",
            roles = ThemeColorRoles("green", "red", "orange", "cyan", "purple", "pink", success = "green", warning = "yellow")
        )
    }

    private val DraculaAccents = listOf("purple", "pink", "cyan", "green", "orange", "red", "yellow")

    private val tokyoNight by lazy {
        // Cards sit halfway to fg_gutter, which lands on Moon's own bg_highlight.
        fun flavor(id: String, name: String, bg: Long, card: Color, fg: Long, fgDark: Long, comment: Long, accents: List<Long>) =
            ThemeFlavor(
                id = id,
                name = name,
                page = hex(bg),
                container = card,
                text = hex(fg),
                subtext = hex(fgDark),
                outline = hex(comment),
                error = hex(accents[6]),
                accents = TokyoNightAccents.zip(accents.map(::hex)).toMap()
            )
        val stormAccents = listOf<Long>(0x7aa2f7, 0x7dcfff, 0x1abc9c, 0x9ece6a, 0xe0af68, 0xff9e64, 0xf7768e, 0xbb9af7, 0x9d7cd8)
        val gutter = hex(0x3b4261)
        ThemeFamily(
            preset = ThemePreset.TOKYO_NIGHT,
            name = "Tokyo Night",
            light = flavor(
                "day", "Day", 0xe1e2e7, hex(0xd0d5e3), 0x3760bf, 0x6172b0, 0x848cb5,
                listOf(0x2e7de9, 0x007197, 0x118c74, 0x587539, 0x8c6c3e, 0xb15c00, 0xf52a65, 0x9854f1, 0x7847bd)
            ),
            darks = listOf(
                flavor("night", "Night", 0x1a1b26, mix(hex(0x1a1b26), gutter, 0.5f), 0xc0caf5, 0xa9b1d6, 0x565f89, stormAccents),
                flavor("storm", "Storm", 0x24283b, mix(hex(0x24283b), gutter, 0.5f), 0xc0caf5, 0xa9b1d6, 0x565f89, stormAccents),
                flavor(
                    "moon", "Moon", 0x222436, mix(hex(0x222436), gutter, 0.5f), 0xc8d3f5, 0x828bb8, 0x636da6,
                    listOf(0x82aaff, 0x86e1fc, 0x4fd6be, 0xc3e88d, 0xffc777, 0xff966c, 0xff757f, 0xc099ff, 0xfca7ea)
                )
            ),
            defaultAccent = "blue",
            tertiaryAccent = "magenta",
            roles = ThemeColorRoles("green", "red", "orange", "blue", "magenta", "teal", success = "green", warning = "yellow")
        )
    }

    private val TokyoNightAccents = listOf("blue", "cyan", "teal", "green", "yellow", "orange", "red", "magenta", "purple")

    private val rosePine by lazy {
        fun flavor(id: String, name: String, base: Long, overlay: Long, text: Long, subtle: Long, muted: Long, accents: List<Long>) =
            ThemeFlavor(
                id = id,
                name = name,
                page = hex(base),
                // Overlay, not surface: surface is almost the base itself in the dark flavors.
                container = hex(overlay),
                text = hex(text),
                subtext = hex(subtle),
                outline = hex(muted),
                error = hex(accents[4]),
                accents = RosePineAccents.zip(accents.map(::hex)).toMap()
            )
        ThemeFamily(
            preset = ThemePreset.ROSE_PINE,
            name = "Rosé Pine",
            light = flavor(
                "dawn", "Dawn", 0xfaf4ed, 0xf2e9e1, 0x575279, 0x797593, 0x9893a5,
                listOf(0x907aa9, 0x56949f, 0x286983, 0xd7827e, 0xb4637a, 0xea9d34)
            ),
            darks = listOf(
                flavor(
                    "main", "Main", 0x191724, 0x26233a, 0xe0def4, 0x908caa, 0x6e6a86,
                    listOf(0xc4a7e7, 0x9ccfd8, 0x31748f, 0xebbcba, 0xeb6f92, 0xf6c177)
                ),
                flavor(
                    "moon", "Moon", 0x232136, 0x393552, 0xe0def4, 0x908caa, 0x6e6a86,
                    listOf(0xc4a7e7, 0x9ccfd8, 0x3e8fb0, 0xea9a97, 0xeb6f92, 0xf6c177)
                )
            ),
            defaultAccent = "iris",
            tertiaryAccent = "rose",
            roles = ThemeColorRoles("pine", "love", "gold", "foam", "iris", "rose", success = "pine", warning = "gold")
        )
    }

    private val RosePineAccents = listOf("iris", "foam", "pine", "rose", "love", "gold")

    private val gruvbox by lazy {
        fun flavor(id: String, name: String, bg0: Long, bg1: Long, fg1: Long, fg4: Long, accents: List<Long>) =
            ThemeFlavor(
                id = id,
                name = name,
                page = hex(bg0),
                container = hex(bg1),
                text = hex(fg1),
                subtext = hex(fg4),
                outline = hex(0x928374),
                error = hex(accents[6]),
                accents = GruvboxAccents.zip(accents.map(::hex)).toMap()
            )
        ThemeFamily(
            preset = ThemePreset.GRUVBOX,
            name = "Gruvbox",
            light = flavor(
                "light", "Light", 0xfbf1c7, 0xebdbb2, 0x3c3836, 0x7c6f64,
                listOf(0xaf3a03, 0xb57614, 0x79740e, 0x427b58, 0x076678, 0x8f3f71, 0x9d0006)
            ),
            darks = listOf(
                flavor(
                    "dark", "Dark", 0x282828, 0x3c3836, 0xebdbb2, 0xa89984,
                    listOf(0xfe8019, 0xfabd2f, 0xb8bb26, 0x8ec07c, 0x83a598, 0xd3869b, 0xfb4934)
                )
            ),
            defaultAccent = "orange",
            tertiaryAccent = "aqua",
            roles = ThemeColorRoles("green", "red", "orange", "blue", "purple", "aqua", success = "green", warning = "yellow")
        )
    }

    private val GruvboxAccents = listOf("orange", "yellow", "green", "aqua", "blue", "purple", "red")

    private val solarized by lazy {
        // One set of accents for both: that is the point of Solarized.
        val accents = SolarizedAccents.zip(
            listOf<Long>(0x268bd2, 0x2aa198, 0x859900, 0xb58900, 0xcb4b16, 0xdc322f, 0xd33682, 0x6c71c4).map(::hex)
        ).toMap()
        ThemeFamily(
            preset = ThemePreset.SOLARIZED,
            name = "Solarized",
            light = ThemeFlavor(
                id = "light", name = "Light",
                page = hex(0xfdf6e3), container = hex(0xeee8d5),
                text = hex(0x586e75), subtext = hex(0x657b83), outline = hex(0x93a1a1),
                error = hex(0xdc322f), accents = accents
            ),
            darks = listOf(
                ThemeFlavor(
                    id = "dark", name = "Dark",
                    page = hex(0x002b36), container = hex(0x073642),
                    text = hex(0x93a1a1), subtext = hex(0x839496), outline = hex(0x586e75),
                    error = hex(0xdc322f), accents = accents
                )
            ),
            defaultAccent = "blue",
            tertiaryAccent = "magenta",
            roles = ThemeColorRoles("green", "red", "orange", "blue", "violet", "cyan", success = "green", warning = "yellow")
        )
    }

    private val SolarizedAccents = listOf("blue", "cyan", "green", "yellow", "orange", "red", "magenta", "violet")

    private val everforest by lazy {
        fun flavor(id: String, name: String, bg0: Long, bg2: Long, fg: Long, grey2: Long, grey0: Long, accents: List<Long>) =
            ThemeFlavor(
                id = id,
                name = name,
                page = hex(bg0),
                // bg1 is barely apart from bg0; bg2 is the first tone that reads as a card.
                container = hex(bg2),
                text = hex(fg),
                subtext = hex(grey2),
                outline = hex(grey0),
                error = hex(accents[4]),
                accents = EverforestAccents.zip(accents.map(::hex)).toMap()
            )
        ThemeFamily(
            preset = ThemePreset.EVERFOREST,
            name = "Everforest",
            light = flavor(
                "light", "Light", 0xfdf6e3, 0xefebd4, 0x5c6a72, 0x829181, 0xa6b0a0,
                listOf(0x8da101, 0x35a77c, 0x3a94c5, 0xdf69ba, 0xf85552, 0xf57d26, 0xdfa000)
            ),
            darks = listOf(
                flavor(
                    "dark", "Dark", 0x2d353b, 0x3d484d, 0xd3c6aa, 0x9da9a0, 0x7a8478,
                    listOf(0xa7c080, 0x83c092, 0x7fbbb3, 0xd699b6, 0xe67e80, 0xe69875, 0xdbbc7f)
                )
            ),
            defaultAccent = "green",
            tertiaryAccent = "aqua",
            roles = ThemeColorRoles("green", "red", "orange", "blue", "purple", "aqua", success = "green", warning = "yellow")
        )
    }

    private val EverforestAccents = listOf("green", "aqua", "blue", "purple", "red", "orange", "yellow")
}
