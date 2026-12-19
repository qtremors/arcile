package dev.qtremors.arcile.feature.storageusage.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.presentation.formatFileSize
import dev.qtremors.arcile.core.ui.theme.bodyLargeMedium
import dev.qtremors.arcile.core.ui.theme.bodyMediumBold
import dev.qtremors.arcile.core.ui.theme.expressiveSegmentedShapes
import dev.qtremors.arcile.core.ui.withTapHaptic

/**
 * One row of the storage summary: a tinted category badge, name, share of the volume and size.
 * Rows passed the same [count] form one connected group; [onClick] makes the row interactive.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun StorageUsageTile(
    name: String,
    sizeBytes: Long,
    totalBytes: Long,
    icon: ImageVector,
    color: Color,
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val shapes = expressiveSegmentedShapes(index, count)
    val colors = ListItemDefaults.segmentedColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    )
    val leading: @Composable () -> Unit = { StorageUsageBadge(icon = icon, color = color) }
    val supporting: @Composable () -> Unit = { Text(storageShareLabel(sizeBytes, totalBytes)) }
    val trailing: @Composable () -> Unit = {
        Text(
            text = formatFileSize(LocalContext.current, sizeBytes),
            style = MaterialTheme.typography.bodyMediumBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
    val content: @Composable () -> Unit = {
        Text(text = name, style = MaterialTheme.typography.bodyLargeMedium)
    }

    if (onClick != null) {
        SegmentedListItem(
            onClick = withTapHaptic(onClick),
            shapes = shapes,
            colors = colors,
            modifier = modifier.fillMaxWidth(),
            leadingContent = leading,
            supportingContent = supporting,
            trailingContent = trailing,
            content = content
        )
    } else {
        SegmentedListItem(
            shapes = shapes,
            colors = colors,
            modifier = modifier.fillMaxWidth(),
            leadingContent = leading,
            supportingContent = supporting,
            trailingContent = trailing,
            content = content
        )
    }
}

@Composable
private fun StorageUsageBadge(icon: ImageVector, color: Color) {
    Surface(
        shape = CircleShape,
        color = color.copy(alpha = 0.2f),
        modifier = Modifier.size(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

/** Share of the volume as "12%"; a non-empty amount under 1% reads "<1%" rather than looking empty. */
internal fun storageShareLabel(sizeBytes: Long, totalBytes: Long): String {
    if (totalBytes <= 0L || sizeBytes <= 0L) return "0%"
    val percent = (sizeBytes.toDouble() / totalBytes * 100).toInt()
    return if (percent < 1) "<1%" else "$percent%"
}
