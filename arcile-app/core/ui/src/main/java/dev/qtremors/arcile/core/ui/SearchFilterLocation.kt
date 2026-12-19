package dev.qtremors.arcile.core.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.EntryPointAccessors
import dev.qtremors.arcile.core.storage.domain.StorageVolume
import dev.qtremors.arcile.core.ui.picker.FolderPickerDialog
import dev.qtremors.arcile.core.ui.picker.FolderPickerEntryPoint
import dev.qtremors.arcile.core.ui.theme.expressiveSegmentedShapes
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** The mounted storage volumes, for choices that name them; empty where storage can't be reached. */
@Composable
internal fun rememberStorageVolumes(): State<List<StorageVolume>> {
    val context = LocalContext.current
    val inspection = LocalInspectionMode.current
    val volumes: Flow<List<StorageVolume>> = remember(context, inspection) {
        if (inspection) return@remember flowOf(emptyList())
        runCatching {
            EntryPointAccessors.fromApplication(context.applicationContext, FolderPickerEntryPoint::class.java)
                .volumeRepository()
                .observeStorageVolumes()
        }.getOrElse { flowOf(emptyList()) }
    }
    return volumes.collectAsStateWithLifecycle(emptyList())
}

/** Last part of a path, which names the folder well enough in a row or a chip. */
internal fun folderDisplayName(path: String): String =
    path.trimEnd('/', '\\').substringAfterLast('/').ifBlank { path }

/**
 * Limits a search to one folder, chosen in the shared folder picker rather than typed as a path.
 * [path] is blank for no limit.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SearchFolderRow(
    path: String,
    onPathChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var picking by remember { mutableStateOf(false) }
    SegmentedListItem(
        onClick = { picking = true },
        shapes = expressiveSegmentedShapes(index = 0, count = 1),
        leadingContent = {
            Box(Modifier.fillMaxHeight(), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
        },
        content = { Text(stringResource(R.string.filter_folder), style = rowTitleStyle()) },
        supportingContent = {
            Text(
                text = if (path.isBlank()) stringResource(R.string.filter_folder_any) else folderDisplayName(path),
                style = rowSupportingStyle(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        trailingContent = if (path.isBlank()) null else {
            {
                IconButton(
                    onClick = { onPathChange("") },
                    shapes = IconButtonDefaults.shapes(),
                    modifier = Modifier.testTag("search_filter_folder_clear")
                ) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.filter_folder_clear))
                }
            }
        },
        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = modifier.height(IntrinsicSize.Min).testTag("search_filter_folder")
    )
    if (picking) {
        FolderPickerDialog(
            confirmLabel = stringResource(R.string.filter_folder_pick),
            initialPath = path.ifBlank { null },
            onChoose = { folder ->
                onPathChange(folder.path)
                picking = false
            },
            onDismiss = { picking = false }
        )
    }
}
