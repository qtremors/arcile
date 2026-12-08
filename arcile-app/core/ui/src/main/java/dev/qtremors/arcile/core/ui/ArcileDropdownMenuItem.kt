package dev.qtremors.arcile.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorPosition
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.MenuGroupShapes
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.ui.theme.ArcileSurfaces

/** Index and count of the item inside its menu group, so each item takes its segment's shape. */
internal class MenuItemPosition(val index: Int, val count: Int)

internal val LocalMenuItemPosition = compositionLocalOf<MenuItemPosition?> { null }

@Composable
fun ArcileDropdownMenuItem(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    enabled: Boolean = true,
    isSelected: Boolean? = null,
    contentPadding: PaddingValues = MenuDefaults.DropdownMenuSelectableItemContentPadding,
    shape: Shape? = null
) {
    ArcileDropdownMenuItem(
        text = {
            Text(
                text = text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        onClick = onClick,
        modifier = modifier,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        enabled = enabled,
        isSelected = isSelected,
        contentPadding = contentPadding,
        shape = shape
    )
}

/**
 * A menu row. Pass [isSelected] only for choices that can be on or off; plain actions leave it
 * null so screen readers don't announce a selection state for them.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ArcileDropdownMenuItem(
    text: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    enabled: Boolean = true,
    isSelected: Boolean? = null,
    contentPadding: PaddingValues = MenuDefaults.DropdownMenuSelectableItemContentPadding,
    shape: Shape? = null
) {
    val haptics = rememberArcileHaptics()
    val position = LocalMenuItemPosition.current
    val shapes = when {
        shape != null -> MenuDefaults.itemShapes(shape = shape, selectedShape = shape)
        position != null -> MenuDefaults.itemShape(position.index, position.count)
        else -> MenuDefaults.itemShapes()
    }
    val click = {
        haptics.tap()
        onClick()
    }
    val selected = isSelected == true
    DropdownMenuItem(
        onClick = click,
        text = text,
        shape = if (selected) shapes.selectedShape else shapes.shape,
        modifier = modifier
            .then(
                if (selected) {
                    Modifier.background(ArcileSurfaces.menuItemSelected, shapes.selectedShape)
                } else {
                    Modifier
                }
            )
            .then(if (isSelected != null) Modifier.semantics { this.selected = selected } else Modifier),
        leadingIcon = leadingIcon,
        trailingContent = trailingIcon,
        enabled = enabled,
        colors = if (selected) {
            MenuDefaults.itemColors(
                textColor = MaterialTheme.colorScheme.onTertiaryContainer,
                leadingIconColor = MaterialTheme.colorScheme.onTertiaryContainer,
                trailingIconColor = MaterialTheme.colorScheme.onTertiaryContainer
            )
        } else {
            MenuDefaults.itemColors()
        },
        contentPadding = contentPadding
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ArcileDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset(0.dp, 4.dp),
    quickActions: List<ArcileMenuQuickAction> = emptyList(),
    items: List<@Composable () -> Unit>
) {
    DropdownMenuPopup(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        popupPositionProvider = MenuDefaults.rememberDropdownMenuPopupPositionProvider(MenuAnchorPosition.Below, offset)
    ) {
        val groupCount = if (quickActions.isEmpty()) 1 else 2
        ArcileMenuGroups(modifier = modifier) {
            ArcileMenuGroup(MenuDefaults.groupShape(0, groupCount), items)
            if (quickActions.isNotEmpty()) {
                Spacer(Modifier.height(MenuDefaults.GroupSpacing))
                DropdownMenuGroup(
                    shapes = MenuDefaults.groupShape(1, groupCount),
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = ArcileSurfaces.menuItem
                ) { ArcileMenuQuickActionRow(quickActions) }
            }
        }
    }
}

/** Width limits and scrolling shared by every Arcile menu; the popup itself does not scroll. */
@Composable
internal fun ArcileMenuGroups(
    modifier: Modifier = Modifier,
    minWidth: Dp = 160.dp,
    maxWidth: Dp = 280.dp,
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .width(IntrinsicSize.Max)
            .widthIn(min = minWidth, max = maxWidth)
            .verticalScroll(rememberScrollState())
    ) { content() }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ArcileMenuGroup(
    shapes: MenuGroupShapes,
    items: List<@Composable () -> Unit>
) {
    DropdownMenuGroup(
        shapes = shapes,
        modifier = Modifier.fillMaxWidth(),
        containerColor = ArcileSurfaces.menuItem
    ) {
        items.forEachIndexed { index, item ->
            CompositionLocalProvider(LocalMenuItemPosition provides MenuItemPosition(index, items.size)) {
                item()
            }
        }
    }
}

/** An icon-only action shown in a menu's bottom row, the way browsers place their most used actions. */
data class ArcileMenuQuickAction(
    val icon: ImageVector,
    val label: String,
    val selected: Boolean = false,
    val onClick: () -> Unit
)

@Composable
private fun ArcileMenuQuickActionRow(actions: List<ArcileMenuQuickAction>) {
    val haptics = rememberArcileHaptics()
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        actions.forEach { action ->
            IconToggleButton(
                checked = action.selected,
                onCheckedChange = {
                    haptics.selectionChanged()
                    action.onClick()
                },
                shapes = IconButtonDefaults.toggleableShapes(),
                colors = IconButtonDefaults.iconToggleButtonColors(
                    checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                modifier = Modifier.semantics { contentDescription = action.label }
            ) {
                Icon(action.icon, contentDescription = null)
            }
        }
    }
}
