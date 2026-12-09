@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package dev.qtremors.arcile.core.ui.category

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.ui.ArcileDropdownMenu
import dev.qtremors.arcile.core.ui.ArcileDropdownMenuItem
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.SplitButtonGroup
import dev.qtremors.arcile.core.ui.ToolbarAction
import dev.qtremors.arcile.core.ui.rememberArcileHaptics


@Composable
internal fun CategoryLibrarySelectionActions(
    canOpenWith: Boolean,
    canRename: Boolean,
    actions: CategoryLibraryFileActionCallbacks,
    onShowRename: () -> Unit,
    onShare: () -> Unit,
    onOpenWith: () -> Unit
) {
    var showMore by rememberSaveable { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        SplitButtonGroup(
            actions = buildList {
                add(
                    ToolbarAction(
                        icon = Icons.Default.ContentCopy,
                        contentDescription = stringResource(R.string.action_copy),
                        onClick = actions.onCopy
                    )
                )
                add(
                    ToolbarAction(
                        icon = Icons.Default.ContentCut,
                        contentDescription = stringResource(R.string.action_cut),
                        onClick = actions.onCut
                    )
                )
                add(
                    ToolbarAction(
                        icon = Icons.Default.Delete,
                        contentDescription = stringResource(R.string.delete),
                        onClick = actions.onDelete
                    )
                )
                add(
                    ToolbarAction(
                        icon = Icons.Default.Share,
                        contentDescription = stringResource(R.string.share),
                        onClick = onShare
                    )
                )
            },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            height = 48.dp,
            minWidth = 48.dp,
            iconSize = 24.dp
        )
        Box {
            val haptics = rememberArcileHaptics()
            FilledIconToggleButton(
                checked = showMore,
                onCheckedChange = {
                    haptics.toggleMenu()
                    showMore = it
                },
                shapes = IconButtonDefaults.toggleableShapes(),
                colors = IconButtonDefaults.filledIconToggleButtonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    Icons.Default.MoreVert,
                    contentDescription = stringResource(R.string.action_more_options),
                    modifier = Modifier.size(24.dp)
                )
            }
            ArcileDropdownMenu(
                expanded = showMore,
                onDismissRequest = { showMore = false },
                items = buildList {
                    if (canRename) {
                        add {
                            ArcileDropdownMenuItem(
                                text = { Text(stringResource(R.string.action_rename)) },
                                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                                onClick = {
                                    showMore = false
                                    onShowRename()
                                }
                            )
                        }
                    }
                    add {
                        ArcileDropdownMenuItem(
                            text = { Text(stringResource(R.string.archive_create_menu_action)) },
                            leadingIcon = { Icon(Icons.Default.FolderZip, contentDescription = null) },
                            onClick = {
                                showMore = false
                                actions.onCreateZip()
                            }
                        )
                    }
                    if (canOpenWith) {
                        add {
                            ArcileDropdownMenuItem(
                                text = { Text(stringResource(R.string.viewer_open_with)) },
                                leadingIcon = {
                                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null)
                                },
                                onClick = {
                                    showMore = false
                                    onOpenWith()
                                }
                            )
                        }
                    }
                    add {
                        ArcileDropdownMenuItem(
                            text = { Text(stringResource(R.string.action_properties)) },
                            leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
                            onClick = {
                                showMore = false
                                actions.onOpenProperties()
                            }
                        )
                    }
                }
            )
        }
    }
}
