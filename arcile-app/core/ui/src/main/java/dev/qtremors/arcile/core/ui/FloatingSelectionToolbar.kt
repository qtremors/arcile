package dev.qtremors.arcile.core.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import dev.qtremors.arcile.core.ui.theme.ArcileMotion
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import dev.qtremors.arcile.core.ui.theme.spacing

data class ToolbarAction(
    val icon: ImageVector,
    val contentDescription: String,
    val tint: Color? = null,
    val containerColor: Color? = null,
    val enabled: Boolean = true,
    /** Shows a loading indicator in place of the icon; the button is disabled meanwhile. */
    val loading: Boolean = false,
    val onClick: () -> Unit
)

@Composable
fun fileSelectionToolbarActions(
    onCopy: (() -> Unit)?,
    onCut: (() -> Unit)?,
    onDelete: (() -> Unit)?,
    onRename: (() -> Unit)?
): List<ToolbarAction> = buildList {
    if (onCopy != null) add(ToolbarAction(Icons.Default.ContentCopy, stringResource(R.string.action_copy), onClick = onCopy))
    if (onCut != null) add(ToolbarAction(Icons.Default.ContentCut, stringResource(R.string.action_cut), onClick = onCut))
    if (onDelete != null) add(ToolbarAction(
        Icons.Default.Delete, stringResource(R.string.action_delete_selected),
        tint = MaterialTheme.colorScheme.error, onClick = onDelete
    ))
    if (onRename != null) add(ToolbarAction(Icons.Default.Edit, stringResource(R.string.action_rename), onClick = onRename))
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FloatingSelectionOverflowButton(onClick: () -> Unit) {
    val haptics = rememberArcileHaptics()
    // Vibrant (tertiary) rather than standard (primary container): selected rows use the primary
    // container too, and the button vanished over a fully selected list.
    FloatingToolbarDefaults.VibrantFloatingActionButton(
        onClick = {
            haptics.tap()
            onClick()
        }
    ) {
        Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.action_more_options))
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FloatingSelectionToolbar(
    isVisible: Boolean,
    modifier: Modifier = Modifier,
    actions: List<ToolbarAction>,
    startContent: (@Composable () -> Unit)? = null,
    moreContent: (@Composable () -> Unit)? = null
) {
    AnimatedVisibility(
        visible = isVisible,
        enter = slideInVertically(
            initialOffsetY = { it * 2 },
            animationSpec = ArcileMotion.rememberSpatialSpring()
        ) + fadeIn(
            animationSpec = ArcileMotion.rememberTween(durationMillis = ArcileMotion.Medium2)
        ),
        exit = slideOutVertically(
            targetOffsetY = { it * 2 },
            animationSpec = ArcileMotion.rememberSpatialSpring()
        ) + fadeOut(
            animationSpec = ArcileMotion.rememberTween(durationMillis = ArcileMotion.Short3)
        ),
        modifier = modifier
            .navigationBarsPadding()
            .padding(horizontal = MaterialTheme.spacing.screenGutter, vertical = MaterialTheme.spacing.screenGutter)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (startContent != null) Arrangement.SpaceBetween else Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            startContent?.invoke()
            SelectionToolbar(actions, moreContent)
        }
    }
}

/**
 * The selection toolbar itself: the actions in a floating toolbar with the more button docked
 * at its end. Shared by every file selection, floating or in a category's bottom bar.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SelectionToolbar(
    actions: List<ToolbarAction>,
    moreContent: (@Composable () -> Unit)? = null
) {
    if (moreContent != null) {
        HorizontalFloatingToolbar(
            expanded = true,
            floatingActionButton = moreContent
        ) { ToolbarActionButtons(actions) }
    } else if (actions.isNotEmpty()) {
        HorizontalFloatingToolbar(expanded = true) { ToolbarActionButtons(actions) }
    }
}

@Composable
private fun ToolbarActionButtons(actions: List<ToolbarAction>) {
    val haptics = rememberArcileHaptics()
    actions.forEach { action ->
        val onClick = {
            haptics.tap()
            action.onClick()
        }
        val content: @Composable () -> Unit = {
            Icon(action.icon, contentDescription = action.contentDescription)
        }
        val contentColor = action.tint ?: LocalContentColor.current
        if (action.containerColor != null) {
            FilledIconButton(
                onClick = onClick,
                shapes = IconButtonDefaults.shapes(),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = action.containerColor,
                    contentColor = contentColor
                ),
                content = content
            )
        } else {
            IconButton(
                onClick = onClick,
                shapes = IconButtonDefaults.shapes(),
                colors = IconButtonDefaults.iconButtonColors(contentColor = contentColor),
                content = content
            )
        }
    }
}
