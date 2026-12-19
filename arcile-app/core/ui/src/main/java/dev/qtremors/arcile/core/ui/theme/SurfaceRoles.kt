package dev.qtremors.arcile.core.ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

private const val PLACEHOLDER_ALPHA = 0.08f

/**
 * Surface roles that keep separate layers on separate tones.
 *
 * Page: `surface`. Rows, cards and toolbars on the page: `surfaceContainer` to `surfaceContainerHigh`.
 * Menus and other overlays: [menuItem], the highest neutral tone, so they never blend into the page.
 * Placeholders take their tone from what they sit on, so an icon circle on a tinted row is tinted
 * and never matches a menu.
 */
object ArcileSurfaces {
    /** Icon circles, small badges and thumbnail backdrops while nothing is loaded. */
    val placeholder: Color
        @Composable @ReadOnlyComposable
        get() = LocalContentColor.current.copy(alpha = PLACEHOLDER_ALPHA)

    /** Unselected items in menus and the menu's quick action row. */
    val menuItem: Color
        @Composable @ReadOnlyComposable
        get() = MaterialTheme.colorScheme.surfaceContainerHighest

    /** The selected menu item. Not `primaryContainer`, which tinted cards like the storage card use. */
    val menuItemSelected: Color
        @Composable @ReadOnlyComposable
        get() = MaterialTheme.colorScheme.tertiaryContainer
}
