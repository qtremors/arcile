package dev.qtremors.arcile.core.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import dev.qtremors.arcile.core.ui.theme.expressiveSegmentedShapes

/**
 * An on/off setting as one row of a connected group: the whole row toggles, with an expressive
 * switch at the end. [index] and [count] place it in its group.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ArcileToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    icon: ImageVector? = null,
    index: Int = 0,
    count: Int = 1,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    switchModifier: Modifier = Modifier
) {
    SegmentedListItem(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        shapes = expressiveSegmentedShapes(index = index, count = count),
        leadingContent = icon?.let {
            {
                Box(Modifier.fillMaxHeight(), contentAlignment = Alignment.Center) {
                    Icon(it, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
        },
        content = { Text(title, style = rowTitleStyle()) },
        supportingContent = description?.takeIf { it.isNotBlank() }?.let { { Text(it, style = rowSupportingStyle()) } },
        trailingContent = {
            Box(Modifier.fillMaxHeight(), contentAlignment = Alignment.Center) {
                ExpressiveSwitch(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    enabled = enabled,
                    modifier = switchModifier
                )
            }
        },
        colors = ListItemDefaults.segmentedColors(
            containerColor = containerColor,
            // A row set inside a card has no container of its own in any state; the switch shows it.
            disabledContainerColor = if (containerColor == Color.Transparent) Color.Transparent else Color.Unspecified,
            selectedContainerColor = if (containerColor == Color.Transparent) Color.Transparent else Color.Unspecified
        ),
        modifier = modifier.height(IntrinsicSize.Min)
    )
}

/**
 * One option of a pick-one list as a row of a connected group, with a check on the chosen row.
 * For choices with long labels or more than a few options; short ones use [ConnectedChoiceRow].
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ArcileChoiceRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    icon: ImageVector? = null,
    index: Int = 0,
    count: Int = 1,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest
) {
    val haptics = rememberArcileHaptics()
    SegmentedListItem(
        selected = selected,
        onClick = {
            if (!selected) haptics.selectionChanged()
            onClick()
        },
        enabled = enabled,
        shapes = expressiveSegmentedShapes(index = index, count = count),
        leadingContent = icon?.let {
            {
                Box(Modifier.fillMaxHeight(), contentAlignment = Alignment.Center) {
                    Icon(it, contentDescription = null)
                }
            }
        },
        trailingContent = if (selected) {
            {
                Box(Modifier.fillMaxHeight(), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Check, contentDescription = null)
                }
            }
        } else null,
        supportingContent = description?.takeIf { it.isNotBlank() }?.let { { Text(it, style = rowSupportingStyle()) } },
        content = { Text(title, style = rowTitleStyle()) },
        colors = ListItemDefaults.segmentedColors(
            containerColor = containerColor,
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            selectedLeadingContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            selectedTrailingContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            selectedSupportingContentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        modifier = modifier.height(IntrinsicSize.Min)
    )
}
