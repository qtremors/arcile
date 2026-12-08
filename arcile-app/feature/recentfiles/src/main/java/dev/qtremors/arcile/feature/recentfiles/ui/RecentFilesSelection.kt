package dev.qtremors.arcile.feature.recentfiles.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.presentation.containingFolderPath
import dev.qtremors.arcile.core.ui.ArcileDropdownMenuItem
import dev.qtremors.arcile.core.ui.FloatingSelectionToolbar
import dev.qtremors.arcile.core.ui.ToolbarAction
import dev.qtremors.arcile.core.ui.withTapHaptic
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeFlexibleTopAppBar
import dev.qtremors.arcile.core.ui.arcileTopAppBarScrollBehavior

@Composable
internal fun RecentSelectionTopBar(
    selectedCount: Int,
    selectedSize: String? = null,
    onClearSelection: () -> Unit
) {
    // The same large bar as the list, pinned collapsed while selecting, as in the file browser.
    LargeFlexibleTopAppBar(
        scrollBehavior = arcileTopAppBarScrollBehavior(forceCompact = true),
        title = {
            Column {
                Text(androidx.compose.ui.res.pluralStringResource(R.plurals.selected_count, selectedCount, selectedCount))
                if (selectedSize != null) {
                    Text(
                        text = selectedSize,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        navigationIcon = {
            IconButton(
                onClick = withTapHaptic(onClearSelection),
                shapes = IconButtonDefaults.shapes()
            ) {
                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.clear_selection))
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            navigationIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            actionIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    )
}

@Composable
internal fun RecentSelectionToolbar(
    isVisible: Boolean,
    selectedFiles: Set<String>,
    contentPadding: PaddingValues,
    onSelectAll: () -> Unit,
    onShareSelected: () -> Unit,
    onOpenFileWith: (String) -> Unit,
    onRequestDeleteSelected: () -> Unit,
    onOpenProperties: () -> Unit,
    onOpenContainingFolder: (String) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentAlignment = Alignment.BottomCenter
    ) {
        val mainActions = listOf(
            ToolbarAction(
                icon = Icons.Default.SelectAll,
                contentDescription = stringResource(R.string.select_all),
                onClick = onSelectAll
            ),
            ToolbarAction(
                icon = Icons.Default.Share,
                contentDescription = stringResource(R.string.share),
                onClick = onShareSelected
            ),
            ToolbarAction(
                icon = Icons.Default.Delete,
                contentDescription = stringResource(R.string.delete),
                tint = MaterialTheme.colorScheme.error,
                onClick = onRequestDeleteSelected
            )
        )

        FloatingSelectionToolbar(
            isVisible = isVisible,
            actions = mainActions,
            moreContent = {
                var showMoreMenu by remember { mutableStateOf(false) }
                Box {
                    dev.qtremors.arcile.core.ui.FloatingSelectionOverflowButton { showMoreMenu = true }
                        val menuActions = remember(onOpenFileWith, onOpenProperties, selectedFiles) {
                            mutableListOf<@Composable () -> Unit>().apply {
                                if (selectedFiles.size == 1) {
                                    add {
                                        ArcileDropdownMenuItem(
                                            text = { Text(stringResource(R.string.viewer_open_with)) },
                                            leadingIcon = {
                                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null)
                                            },
                                            onClick = {
                                                showMoreMenu = false
                                                onOpenFileWith(selectedFiles.first())
                                            }
                                        )
                                    }
                                    add {
                                        ArcileDropdownMenuItem(
                                            text = { Text(stringResource(R.string.open_containing_folder)) },
                                            leadingIcon = { Icon(Icons.Default.Folder, contentDescription = null) },
                                            onClick = {
                                                showMoreMenu = false
                                                containingFolderPath(selectedFiles.first())?.let(onOpenContainingFolder)
                                            }
                                        )
                                    }
                                }
                                add {
                                    ArcileDropdownMenuItem(
                                        text = { Text(stringResource(R.string.properties_title)) },
                                        leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
                                        onClick = {
                                            showMoreMenu = false
                                            onOpenProperties()
                                        }
                                    )
                                }
                            }
                        }

                        dev.qtremors.arcile.core.ui.ArcileDropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false },
                            items = menuActions
                        )
                }
            }
        )
    }
}
