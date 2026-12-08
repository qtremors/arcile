package dev.qtremors.arcile.core.ui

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
                Icon(action.icon, action.contentDescription, modifier = Modifier.size(iconSize))
            }
        }
        if (trailingContent != null) {
            Box(modifier = Modifier.height(height).widthIn(min = minWidth)) {
                trailingContent()
            }
        }
    }
}
