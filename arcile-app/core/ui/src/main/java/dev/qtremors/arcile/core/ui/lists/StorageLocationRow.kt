package dev.qtremors.arcile.core.ui.lists

import dev.qtremors.arcile.core.ui.rowSupportingStyle
import dev.qtremors.arcile.core.ui.rowTitleStyle
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.ui.theme.ExpressiveShapes

/** A folder, file, or volume in a location picker; pass [selected] to make it a multi-select row. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun StorageLocationRow(
    name: String,
    isDirectory: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    path: String? = null,
    isVolume: Boolean = false,
    selected: Boolean? = null
) {
    val icon = when {
        isVolume -> Icons.Outlined.Storage
        isDirectory -> Icons.Outlined.Folder
        else -> Icons.AutoMirrored.Outlined.InsertDriveFile
    }
    val supporting: (@Composable () -> Unit)? = path?.let {
        { Text(it, style = rowSupportingStyle(), maxLines = 1, overflow = TextOverflow.Ellipsis) }
    }
    val shapes = ListItemDefaults.shapes(shape = ExpressiveShapes.medium)
    val colors = ListItemDefaults.segmentedColors(containerColor = Color.Transparent)
    val rowModifier = modifier.padding(horizontal = 8.dp, vertical = 2.dp)
    val content: @Composable () -> Unit = { Text(name, style = rowTitleStyle(), maxLines = 1, overflow = TextOverflow.Ellipsis) }
    val leading: @Composable () -> Unit = { Icon(icon, contentDescription = null) }
    if (selected == null) {
        SegmentedListItem(
            onClick = onClick,
            shapes = shapes,
            colors = colors,
            leadingContent = leading,
            supportingContent = supporting,
            content = content,
            modifier = rowModifier
        )
    } else {
        SegmentedListItem(
            checked = selected,
            onCheckedChange = { onClick() },
            shapes = shapes,
            colors = colors,
            leadingContent = leading,
            trailingContent = { Checkbox(checked = selected, onCheckedChange = null) },
            supportingContent = supporting,
            content = content,
            modifier = rowModifier
        )
    }
}
