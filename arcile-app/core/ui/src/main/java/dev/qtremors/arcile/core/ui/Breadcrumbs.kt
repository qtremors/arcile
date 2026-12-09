package dev.qtremors.arcile.core.ui
import dev.qtremors.arcile.core.ui.R
import androidx.compose.ui.res.stringResource

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun Breadcrumbs(
    currentPath: String,
    storageVolumes: List<dev.qtremors.arcile.core.storage.domain.StorageVolume>,
    isRootStorageScope: Boolean = false,
    onPathSegmentClick: (String) -> Unit
) {
    val currentVolume = remember(currentPath, storageVolumes, isRootStorageScope) {
        if (isRootStorageScope) null else storageVolumes.find { volume ->
            currentPath == volume.path || currentPath.startsWith(volume.path + java.io.File.separator)
        }
    }

    val volumeRootPath = when {
        isRootStorageScope -> "/"
        else -> currentVolume?.path.orEmpty()
    }
    val volumeName = when {
        isRootStorageScope -> stringResource(R.string.root_storage)
        else -> currentVolume?.name ?: stringResource(R.string.quick_access_section_storage)
    }

    // strip the storage root prefix to get relative segments
    val relativePath = if (volumeRootPath.isNotEmpty() && currentPath.startsWith(volumeRootPath)) {
        currentPath.removePrefix(volumeRootPath)
    } else {
        currentPath
    }

    val segments = relativePath.split("/").filter { it.isNotEmpty() }
    val segmentPaths = remember(segments, volumeRootPath) {
        var builtPath = volumeRootPath
        segments.map { segment ->
            builtPath += if (builtPath.endsWith("/")) segment else "/$segment"
            segment to builtPath
        }
    }

    Breadcrumbs(
        rootLabel = volumeName,
        rootKey = volumeRootPath,
        segments = segmentPaths,
        onSegmentClick = onPathSegmentClick
    )
}

@Composable
fun Breadcrumbs(
    rootLabel: String,
    rootKey: String,
    segments: List<Pair<String, String>>,
    onSegmentClick: (String) -> Unit
) {
    val listState = rememberLazyListState()
    LaunchedEffect(rootKey, segments) {
        listState.scrollToItem(segments.size + 1)
    }

    LazyRow(
        state = listState,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        // Segments carry 12 dp of their own padding, so the first label lands on the 16 dp gutter.
        contentPadding = PaddingValues(start = 4.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        item(key = "volume:$rootKey") {
            val isAtRoot = segments.isEmpty() && rootKey.isNotEmpty()
            BreadcrumbSegment(
                label = rootLabel,
                current = isAtRoot || rootKey.isEmpty(),
                onClick = { onSegmentClick(rootKey) }
            )
        }

        itemsIndexed(
            items = segments,
            key = { _, item -> item.second }
        ) { index, (segment, segmentPath) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.action_navigate_to),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                )
                BreadcrumbSegment(
                    label = segment,
                    current = index == segments.lastIndex,
                    onClick = { onSegmentClick(segmentPath) }
                )
            }
        }

        item(key = "end-spacer") {
            Spacer(modifier = Modifier.width(16.dp))
        }
    }
}

/** The current folder is plain text; every ancestor is a compact text button. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BreadcrumbSegment(label: String, current: Boolean, onClick: () -> Unit) {
    if (current) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
    } else {
        TextButton(
            onClick = withTapHaptic(onClick),
            shapes = ButtonDefaults.shapes(),
            contentPadding = PaddingValues(horizontal = 12.dp),
            colors = ButtonDefaults.textButtonColors(
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        }
    }
}
