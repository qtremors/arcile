package dev.qtremors.arcile.core.ui.lists


import dev.qtremors.arcile.core.ui.R
import androidx.compose.ui.res.stringResource

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.storage.domain.StorageKind
import dev.qtremors.arcile.core.storage.domain.StorageVolume
import dev.qtremors.arcile.core.presentation.formatFileSize
import dev.qtremors.arcile.core.ui.theme.expressiveSegmentedShapes
import dev.qtremors.arcile.core.ui.withTapHaptic

@Composable
fun VolumeRootList(
    volumes: List<StorageVolume>,
    onNavigateTo: (String) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: androidx.compose.foundation.layout.PaddingValues = androidx.compose.foundation.layout.PaddingValues(0.dp)
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
    ) {
        itemsIndexed(volumes, key = { _, volume -> volume.id }) { index, volume ->
            VolumeItemRow(
                volume = volume,
                onClick = { onNavigateTo(volume.path) },
                index = index,
                count = volumes.size,
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .animateItem()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun VolumeItemRow(
    volume: StorageVolume,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    index: Int = 0,
    count: Int = 1
) {
    val usedBytes = volume.totalBytes - volume.freeBytes
    val context = androidx.compose.ui.platform.LocalContext.current
    val subtitle = stringResource(R.string.volume_usage, formatFileSize(context, usedBytes), formatFileSize(context, volume.totalBytes))

    val icon = when (volume.kind) {
        StorageKind.INTERNAL -> Icons.Default.Storage
        StorageKind.SD_CARD -> Icons.Default.SdStorage
        StorageKind.OTG, StorageKind.EXTERNAL_UNCLASSIFIED -> Icons.Default.Usb
    }

    val badgeText = when (volume.kind) {
        StorageKind.SD_CARD -> stringResource(R.string.storage_kind_sd)
        StorageKind.OTG -> stringResource(R.string.storage_kind_temporary_usb)
        StorageKind.EXTERNAL_UNCLASSIFIED -> stringResource(R.string.storage_kind_unclassified_external)
        else -> null
    }

    SegmentedListItem(
        onClick = withTapHaptic(onClick),
        shapes = expressiveSegmentedShapes(index = index, count = count),
        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        leadingContent = {
            Icon(
                imageVector = icon,
                contentDescription = stringResource(R.string.desc_volume_icon),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp)
            )
        },
        content = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text(volume.name, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                if (badgeText != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = CircleShape
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        },
        supportingContent = {
            Text(subtitle)
        },
        modifier = modifier
    )
}
