package dev.qtremors.arcile.feature.storagecleaner.ui

import dev.qtremors.arcile.core.ui.TextButtonLabelInset
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import dev.qtremors.arcile.core.presentation.formatFileSize
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.theme.bodyLargeMedium
import dev.qtremors.arcile.core.ui.theme.expressiveSegmentedShapes
import dev.qtremors.arcile.core.ui.withTapHaptic
import dev.qtremors.arcile.feature.storagecleaner.CleanerThumbnailCacheState

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun CleanerThumbnailCacheCard(
    state: CleanerThumbnailCacheState,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    SegmentedListItem(
        shapes = expressiveSegmentedShapes(0, 1),
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        modifier = modifier.fillMaxWidth(),
        leadingContent = {
            CleanerBadge(icon = Icons.Default.Image, color = MaterialTheme.colorScheme.primary)
        },
        supportingContent = {
            Text(
                text = when {
                    state.isLoading -> stringResource(R.string.settings_thumbnail_cache_calculating)
                    state.isClearing -> stringResource(R.string.settings_thumbnail_cache_clearing)
                    // Thumbnails are decoded on the device, so the disk cache usually stays empty; then
                    // total and memory are the same number and one is enough.
                    state.stats.diskBytes <= 0L -> stringResource(
                        R.string.settings_thumbnail_cache_memory_only,
                        formatFileSize(LocalContext.current, state.stats.memoryBytes).replace(' ', '\u00A0')
                    )
                    else -> {
                        val context = LocalContext.current
                        pluralStringResource(
                            R.plurals.settings_thumbnail_cache_stats,
                            state.stats.loadedCount,
                            // Non-breaking spaces keep "0 B" from splitting across lines.
                            formatFileSize(context, state.stats.totalBytes).replace(' ', '\u00A0'),
                            formatFileSize(context, state.stats.memoryBytes).replace(' ', '\u00A0'),
                            formatFileSize(context, state.stats.diskBytes).replace(' ', '\u00A0'),
                            state.stats.loadedCount,
                            state.stats.failedCount,
                            state.stats.inFlightCount
                        )
                    }
                }
            )
        },
        trailingContent = {
            TextButton(
                // The trailing slot already leaves 16 dp; this keeps the label there, not 32 dp in.
                modifier = Modifier.offset(x = TextButtonLabelInset),
                onClick = withTapHaptic(onClear),
                // Nothing cached, nothing to clear.
                enabled = !state.isLoading && !state.isClearing && state.stats.totalBytes > 0L,
                shapes = ButtonDefaults.shapes()
            ) {
                Text(stringResource(R.string.settings_clear_thumbnail_cache))
            }
        },
        content = {
            Text(
                text = stringResource(R.string.settings_thumbnail_cache),
                style = MaterialTheme.typography.bodyLargeMedium
            )
        }
    )
}
