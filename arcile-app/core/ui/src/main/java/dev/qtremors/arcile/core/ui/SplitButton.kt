package dev.qtremors.arcile.core.ui

import androidx.compose.material3.LoadingIndicator
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconButtonShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShapeDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Height and minimum width of filled actions in a top app bar, matching the search field's buttons. */
val TopBarActionSize: Dp = 48.dp

/**
 * The now-playing button the app provides for top bars. A bar shows it only where it opts in
 * (Home, Browse, the file categories, Recent files); it draws nothing when no audio is loaded.
 */
val LocalTopBarNowPlaying = androidx.compose.runtime.staticCompositionLocalOf<(@Composable () -> Unit)?> { null }

/**
 * Padding a text button puts around its label (16 dp in Material 3 1.5.0, measured on device).
 * A text button at the end of a padded row is shifted out by this much
 * (`Modifier.offset(x = TextButtonLabelInset)`) so its label, not its ripple, sits on the row's edge.
 */
val TextButtonLabelInset: Dp = 16.dp

/** Space after a top app bar's last action; with the bar's 4 dp inset it ends 12 dp from the edge. */
val TopBarActionsEndPadding: Dp = 8.dp

/** A connected group of icon actions: round outer ends, small inner corners that morph on press. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SplitButtonGroup(
    actions: List<ToolbarAction>,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    height: Dp = 48.dp,
    minWidth: Dp = 48.dp,
    iconSize: Dp = 24.dp,
    trailingContent: (@Composable () -> Unit)? = null
) {
    val haptics = rememberArcileHaptics()
    val single = IconButtonDefaults.shapes()
    val leading = IconButtonShapes(
        shape = ButtonGroupDefaults.connectedLeadingButtonShape,
        pressedShape = ButtonGroupDefaults.connectedLeadingButtonPressShape
    )
    val middle = IconButtonShapes(
        shape = ShapeDefaults.Small,
        pressedShape = ButtonGroupDefaults.connectedMiddleButtonPressShape
    )
    val trailing = IconButtonShapes(
        shape = ButtonGroupDefaults.connectedTrailingButtonShape,
        pressedShape = ButtonGroupDefaults.connectedTrailingButtonPressShape
    )
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
    ) {
        val lastIndex = if (trailingContent == null) actions.lastIndex else actions.size
        actions.forEachIndexed { index, action ->
            FilledIconButton(
                onClick = {
                    haptics.tap()
                    action.onClick()
                },
                enabled = action.enabled && !action.loading,
                shapes = when {
                    lastIndex == 0 -> single
                    index == 0 -> leading
                    index == lastIndex -> trailing
                    else -> middle
                },
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = action.containerColor ?: containerColor,
                    contentColor = action.tint ?: contentColor
                ),
                modifier = Modifier.height(height).widthIn(min = minWidth)
            ) {
                if (action.loading) {
                    LoadingIndicator(modifier = Modifier.size(iconSize))
                } else {
                    Icon(action.icon, action.contentDescription, modifier = Modifier.size(iconSize))
                }
            }
        }
        if (trailingContent != null) {
            Box(modifier = Modifier.height(height).widthIn(min = minWidth)) {
                trailingContent()
            }
        }
    }
}

/**
 * The actions of a top app bar: [actions] as one connected group at [TopBarActionSize], then an
 * optional [trailing] button (an overflow menu), ending 12 dp from the screen edge like the
 * search bar. Every top bar uses this, so its buttons share one size and shape.
 */
@Composable
fun TopBarActionGroup(
    actions: List<ToolbarAction>,
    modifier: Modifier = Modifier,
    showNowPlaying: Boolean = false,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.padding(end = TopBarActionsEndPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (showNowPlaying) LocalTopBarNowPlaying.current?.invoke()
        if (actions.isNotEmpty()) {
            SplitButtonGroup(actions = actions, height = TopBarActionSize, minWidth = TopBarActionSize)
        }
        trailing?.invoke()
    }
}
