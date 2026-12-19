package dev.qtremors.arcile.core.ui
import androidx.compose.foundation.layout.size
import dev.qtremors.arcile.core.ui.R
import androidx.compose.ui.res.stringResource

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.FlipToBack
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.foundation.layout.padding
import dev.qtremors.arcile.core.ui.TopBarAction
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.Alignment

import androidx.compose.ui.semantics.contentDescription


data class ArcileTopBarOptions(
    val showBackArrow: Boolean = false,
    val showSettingsIcon: Boolean = false,
    val showSearchAction: Boolean = true,
    val showSortAction: Boolean = true,
    val showGridViewAction: Boolean = false,
    val showNewFolderAction: Boolean = true,
    val showPinAction: Boolean = false,
    val showSettingsMenuAction: Boolean = false,
    val showAboutAction: Boolean = false,
    val showHiddenFilesAction: Boolean = false,
    val areHiddenFilesShown: Boolean = false,
    val isGridView: Boolean = false,
    val showNowPlaying: Boolean = false
)

data class ArcileTopBarActions(
    val onClearSelection: () -> Unit,
    val onSearchClick: () -> Unit,
    val onSortClick: () -> Unit,
    val onActionSelected: (TopBarAction) -> Unit,
    val onBackClick: () -> Unit = {},
    val onSettingsClick: () -> Unit = {}
)

data class ArcileTopBarMenuAction(
    val label: String,
    val icon: ImageVector,
    val selected: Boolean = false,
    /** Group 1 items, such as a choice between options, go in the menu's second group. */
    val group: Int = 0,
    val onClick: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ArcileTopBar(
    title: String,
    selectionCount: Int = 0,
    selectedSize: String? = null,
    scrollBehavior: androidx.compose.material3.TopAppBarScrollBehavior? = null,
    expandable: Boolean = true,
    options: ArcileTopBarOptions = ArcileTopBarOptions(),
    menuActions: List<ArcileTopBarMenuAction> = emptyList(),
    overflowContent: (@Composable (Boolean, () -> Unit) -> Unit)? = null,
    actions: ArcileTopBarActions
) {
    val showBackArrow = options.showBackArrow
    val showSettingsIcon = options.showSettingsIcon
    val showSearchAction = options.showSearchAction
    val showSortAction = options.showSortAction
    val showGridViewAction = options.showGridViewAction
    val showNewFolderAction = options.showNewFolderAction
    val showPinAction = options.showPinAction
    val showSettingsMenuAction = options.showSettingsMenuAction
    val showAboutAction = options.showAboutAction
    val showHiddenFilesAction = options.showHiddenFilesAction
    val areHiddenFilesShown = options.areHiddenFilesShown
    val isGridView = options.isGridView
    val onBackClick = actions.onBackClick
    val onSettingsClick = actions.onSettingsClick
    val onClearSelection = actions.onClearSelection
    val onSearchClick = actions.onSearchClick
    val onSortClick = actions.onSortClick
    val onActionSelected = actions.onActionSelected
    var showMenu by remember { mutableStateOf(false) }

    val containerColor = if (selectionCount > 0) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surface
    }

    ArcileLargeTopAppBar(
        scrollBehavior = dev.qtremors.arcile.core.ui.arcileTopAppBarScrollBehavior(scrollBehavior, forceCompact = selectionCount > 0 || !expandable),
        title = {
            val selectionLabel = if (selectionCount > 0) {
                androidx.compose.ui.res.pluralStringResource(
                    R.plurals.selected_count,
                    selectionCount,
                    selectionCount
                )
            } else {
                title
            }
            Text(
                text = if (selectionCount > 0 && selectedSize != null) {
                    "$selectionLabel • $selectedSize"
                } else {
                    selectionLabel
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        navigationIcon = {
            if (selectionCount > 0) {
                IconButton(onClick = withTapHaptic { onClearSelection() }, shapes = IconButtonDefaults.shapes()) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.clear_selection))
                }
            } else if (showBackArrow) {
                IconButton(onClick = withTapHaptic { onBackClick() }, shapes = IconButtonDefaults.shapes()) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                }
            }
        },
        actions = {
            if (selectionCount > 0) {
                // The same filled group as the browsing actions, so the bar keeps its shape in selection.
                val selectAllDesc = stringResource(R.string.select_all)
                val invertDesc = stringResource(R.string.invert_selection)
                val selectionActions = remember(selectAllDesc, invertDesc, onActionSelected) {
                    listOf(
                        ToolbarAction(
                            icon = Icons.Default.SelectAll,
                            contentDescription = selectAllDesc,
                            onClick = { onActionSelected(TopBarAction.SelectAll) }
                        ),
                        ToolbarAction(
                            icon = Icons.Default.FlipToBack,
                            contentDescription = invertDesc,
                            onClick = { onActionSelected(TopBarAction.InvertSelection) }
                        )
                    )
                }
                SplitButtonGroup(
                    actions = selectionActions,
                    height = TopBarActionSize,
                    minWidth = TopBarActionSize,
                    modifier = androidx.compose.ui.Modifier.padding(end = 8.dp)
                )
            } else {
                // With the bar's own 4 dp inset, the last action ends 12 dp from the edge, like search.
                Row(
                    modifier = androidx.compose.ui.Modifier.padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)
                ) {
                    val searchDesc = stringResource(R.string.action_search)
                    val sortDesc = stringResource(R.string.action_sort)
                    val settingsDesc = stringResource(R.string.settings_title)
                    val topActions = remember(showSettingsIcon, showSearchAction, showSortAction, settingsDesc, searchDesc, sortDesc) {
                        mutableListOf<ToolbarAction>().apply {
                            if (showSettingsIcon) {
                                add(ToolbarAction(
                                    icon = Icons.Default.Settings,
                                    contentDescription = settingsDesc,
                                    onClick = onSettingsClick
                                ))
                            }
                            if (showSearchAction) {
                                add(ToolbarAction(
                                    icon = Icons.Default.Search,
                                    contentDescription = searchDesc,
                                    onClick = onSearchClick
                                ))
                            }
                            if (showSortAction) {
                                add(ToolbarAction(
                                    icon = Icons.AutoMirrored.Filled.Sort,
                                    contentDescription = sortDesc,
                                    onClick = onSortClick
                                ))
                            }
                        }
                    }


                    if (options.showNowPlaying) LocalTopBarNowPlaying.current?.invoke()
                    if (topActions.isNotEmpty()) {
                        SplitButtonGroup(actions = topActions, height = TopBarActionSize, minWidth = TopBarActionSize)
                    }

                    Box {
                        TopBarOverflowButton(checked = showMenu, onCheckedChange = { showMenu = it })
                        val renderedMenuActions = remember(
                            showNewFolderAction,
                            showPinAction,
                            showSettingsMenuAction,
                            showAboutAction,
                            showHiddenFilesAction,
                            areHiddenFilesShown,
                            showGridViewAction,
                            isGridView,
                            menuActions
                        ) {
                            mutableListOf<@Composable () -> Unit>().apply {
                                menuActions.filter { it.group == 0 }.forEach { menuAction ->
                                    add {
                                        ArcileDropdownMenuItem(
                                            text = { Text(menuAction.label) },
                                            isSelected = menuAction.selected,
                                            leadingIcon = {
                                                Icon(menuAction.icon, contentDescription = null)
                                            },
                                            onClick = {
                                                showMenu = false
                                                menuAction.onClick()
                                            }
                                        )
                                    }
                                }
                                if (showNewFolderAction) {
                                    add {
                                        ArcileDropdownMenuItem(
                                            text = { Text(stringResource(R.string.new_folder)) },
                                            leadingIcon = { Icon(Icons.Default.CreateNewFolder, contentDescription = null) },
                                            onClick = {
                                                showMenu = false
                                                onActionSelected(TopBarAction.NewFolder)
                                            }
                                        )
                                    }
                                }
                                if (showPinAction) {
                                    add {
                                        ArcileDropdownMenuItem(
                                            text = { Text(stringResource(R.string.pin_to_quick_access)) },
                                            leadingIcon = { Icon(Icons.Default.PushPin, contentDescription = null) },
                                            onClick = {
                                                showMenu = false
                                                onActionSelected(TopBarAction.PinToQuickAccess)
                                            }
                                        )
                                    }
                                }
                                if (showSettingsMenuAction && !showSettingsIcon) {
                                    add {
                                        ArcileDropdownMenuItem(
                                            text = { Text(stringResource(R.string.settings_title)) },
                                            leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null) },
                                            onClick = {
                                                showMenu = false
                                                onActionSelected(TopBarAction.Settings)
                                            }
                                        )
                                    }
                                }
                                if (showAboutAction) {
                                    add {
                                        ArcileDropdownMenuItem(
                                            text = { Text(stringResource(R.string.about_title)) },
                                            leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
                                            onClick = {
                                                showMenu = false
                                                onActionSelected(TopBarAction.About)
                                            }
                                        )
                                    }
                                }
                                if (showHiddenFilesAction) {
                                    add {
                                        HiddenFilesMenuItem(areHiddenFilesShown) {
                                            showMenu = false
                                            onActionSelected(TopBarAction.ToggleHiddenFiles)
                                        }
                                    }
                                }
                                if (showGridViewAction) {
                                    add {
                                        ArcileDropdownMenuItem(
                                            text = { Text(if (isGridView) stringResource(R.string.list_view) else stringResource(R.string.grid_view)) },
                                            leadingIcon = {
                                                Icon(
                                                    if (isGridView) Icons.AutoMirrored.Filled.ViewList else Icons.Default.GridView,
                                                    contentDescription = null
                                                )
                                            },
                                            onClick = {
                                                showMenu = false
                                                onActionSelected(TopBarAction.GridView)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        if (overflowContent != null) {
                            overflowContent(showMenu) { showMenu = false }
                        } else {
                            val secondaryMenuActions = menuActions.filter { it.group != 0 }.map { menuAction ->
                                @Composable {
                                    ArcileDropdownMenuItem(
                                        text = { Text(menuAction.label) },
                                        isSelected = menuAction.selected,
                                        leadingIcon = { Icon(menuAction.icon, contentDescription = null) },
                                        onClick = {
                                            showMenu = false
                                            menuAction.onClick()
                                        }
                                    )
                                }
                            }
                            ArcileDropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false },
                                items = renderedMenuActions,
                                secondaryItems = secondaryMenuActions
                            )
                        }
                    }
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = containerColor,
            titleContentColor = MaterialTheme.colorScheme.onSurface
        )
    )
}

/** The ⋮ that opens a top bar's menu; anchor the menu to the same parent so it drops from here. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TopBarOverflowButton(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val haptics = rememberArcileHaptics()
    FilledTonalIconToggleButton(
        checked = checked,
        onCheckedChange = {
            haptics.toggleMenu()
            onCheckedChange(it)
        },
        shapes = IconButtonDefaults.toggleableShapes(),
        modifier = androidx.compose.ui.Modifier.size(TopBarActionSize)
    ) {
        Icon(
            imageVector = Icons.Default.MoreVert,
            contentDescription = stringResource(R.string.action_more_options)
        )
    }
}

@Composable
fun HiddenFilesMenuItem(shown: Boolean, onClick: () -> Unit) {
    ArcileDropdownMenuItem(
        text = { Text(stringResource(R.string.settings_show_hidden_files)) },
        isSelected = shown,
        leadingIcon = {
            Icon(if (shown) Icons.Default.Visibility else Icons.Default.VisibilityOff, contentDescription = null)
        },
        onClick = onClick
    )
}
