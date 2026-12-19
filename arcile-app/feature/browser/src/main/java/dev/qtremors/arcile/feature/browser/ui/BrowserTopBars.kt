package dev.qtremors.arcile.feature.browser.ui

import dev.qtremors.arcile.core.ui.CollapsingWorkspaceTabs
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Tab
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.storage.domain.FileViewMode
import dev.qtremors.arcile.core.storage.domain.AppStartPage
import dev.qtremors.arcile.core.storage.domain.FileModel
import dev.qtremors.arcile.feature.browser.BrowserUiState
import dev.qtremors.arcile.feature.browser.browserPathTitle
import dev.qtremors.arcile.core.ui.ArcileTopBar
import dev.qtremors.arcile.core.ui.ArcileTopBarMenuAction
import dev.qtremors.arcile.core.ui.SearchTopBar
import dev.qtremors.arcile.core.ui.TopBarAction
import dev.qtremors.arcile.core.ui.lists.ActiveFiltersRow
import dev.qtremors.arcile.core.presentation.formatFileSize

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BrowserTopBars(
    state: BrowserUiState,
    displayedFiles: List<FileModel>,
    showSearchBar: Boolean,
    onShowSearchBarChange: (Boolean) -> Unit,
    scrollBehavior: TopAppBarScrollBehavior,
    dialogVisibility: BrowserDialogVisibility,
    searchIntents: BrowserSearchIntents,
    selectionIntents: BrowserSelectionIntents,
    mutationIntents: BrowserMutationIntents,
    clipboardIntents: BrowserClipboardIntents,
    onToggleHiddenFiles: () -> Unit,
    appStartPage: AppStartPage?,
    onAppStartPageChange: (AppStartPage) -> Unit,
    onBackClick: () -> Unit,
    onSelectionChanged: () -> Unit,
    workspaceTabs: @Composable () -> Unit,
    workspaceTabsVisible: Boolean,
    workspaceTabsEnabled: Boolean,
    onWorkspaceTabsEnabledChange: ((Boolean) -> Unit)?,
    onShowPinnedSnackbar: (String) -> Unit
) {
    if (showSearchBar) {
        Column {
            // Inside a folder or an archive the search covers only that place, so the hint names it.
            val searchPlaceholder = when {
                state.isCategoryScreen ->
                    stringResource(R.string.search_category_placeholder, state.activeCategoryName.lowercase())
                state.archiveContext != null ->
                    stringResource(R.string.search_in_placeholder, state.archiveContext.archiveName)
                state.currentPath.isNotEmpty() && !state.isVolumeRootScreen -> stringResource(
                    R.string.search_in_placeholder,
                    browserPathTitle(
                        path = state.currentPath,
                        isRootStorageScope = state.isRootStorageScope,
                        volumeName = state.displayState.currentVolume
                            ?.takeIf { it.path == state.currentPath }
                            ?.name,
                        fallback = stringResource(R.string.browse_title),
                        rootStorageTitle = stringResource(R.string.root_storage)
                    )
                )
                else -> stringResource(R.string.search_placeholder)
            }
            SearchTopBar(
                query = state.browserSearchQuery,
                onQueryChange = searchIntents.onSearchQueryChange,
                onClose = {
                    onShowSearchBarChange(false)
                    searchIntents.onClearSearch()
                },
                onFilterClick = { searchIntents.onToggleSearchFilterMenu(true) },
                placeholder = searchPlaceholder,
                filtersActive = state.activeSearchFilters.hasActiveFilters
            )

            ActiveFiltersRow(
                filters = state.activeSearchFilters,
                onClearFilter = { clearedFilters -> searchIntents.onSearchFiltersChange(clearedFilters) }
            )
            CollapsingWorkspaceTabs(workspaceTabsVisible, workspaceTabs)
        }
    } else {
        Column {
            val context = androidx.compose.ui.platform.LocalContext.current
            val selectedSizeFormatted = if (state.selectedFiles.isNotEmpty()) {
                formatFileSize(context, state.selectedFilesTotalSize)
            } else {
                null
            }
            val browseTitle = stringResource(R.string.browse_title)
            val rootStorageTitle = stringResource(R.string.root_storage)
            val currentPathTitle = browserPathTitle(
                path = state.currentPath,
                isRootStorageScope = state.isRootStorageScope,
                volumeName = state.displayState.currentVolume
                    ?.takeIf { it.path == state.currentPath }
                    ?.name,
                fallback = browseTitle,
                rootStorageTitle = rootStorageTitle
            )

            val archiveListable = state.archiveContext?.let { !it.unreadable && !it.locked } ?: true
            ArcileTopBar(
                title = when {
                    state.archiveContext != null -> state.archiveContext.archiveName
                    state.isCategoryScreen -> state.activeCategoryName
                    else -> currentPathTitle
                },
                selectionCount = state.selectedFiles.size,
                selectedSize = selectedSizeFormatted,
                scrollBehavior = scrollBehavior,
                options = dev.qtremors.arcile.core.ui.ArcileTopBarOptions(
                    showNowPlaying = true,
                    showBackArrow = true,
                    // An archive that can't be listed has nothing to search or sort.
                    showSearchAction = archiveListable,
                    showSortAction = !state.isVolumeRootScreen && archiveListable,
                    showNewFolderAction = !state.isVolumeRootScreen &&
                        !state.isCategoryScreen &&
                        state.archiveContext == null,
                    showPinAction = !state.isVolumeRootScreen &&
                        !state.isCategoryScreen &&
                        state.currentPath.isNotEmpty() &&
                        state.archiveContext == null,
                    showHiddenFilesAction = state.archiveContext == null,
                    areHiddenFilesShown = state.showHiddenFiles,
                    isGridView = state.browserViewMode == FileViewMode.GRID
                ),
                menuActions = buildList {
                    if (onWorkspaceTabsEnabledChange != null) {
                        add(
                            ArcileTopBarMenuAction(
                                label = stringResource(R.string.browser_tabs),
                                icon = Icons.Default.Tab,
                                selected = workspaceTabsEnabled,
                                onClick = {
                                    onWorkspaceTabsEnabledChange(!workspaceTabsEnabled)
                                }
                            )
                        )
                    }
                    if (appStartPage != null) {
                        add(
                            ArcileTopBarMenuAction(
                                label = stringResource(R.string.start_on_home),
                                icon = Icons.Default.Home,
                                selected = appStartPage == AppStartPage.HOME,
                                group = 1,
                                onClick = { onAppStartPageChange(AppStartPage.HOME) }
                            )
                        )
                        add(
                            ArcileTopBarMenuAction(
                                label = stringResource(R.string.start_on_browse),
                                icon = Icons.Default.Folder,
                                selected = appStartPage == AppStartPage.BROWSER,
                                group = 1,
                                onClick = { onAppStartPageChange(AppStartPage.BROWSER) }
                            )
                        )
                    }
                },
                actions = dev.qtremors.arcile.core.ui.ArcileTopBarActions(
                    onBackClick = onBackClick,
                    onClearSelection = selectionIntents.onClearSelection,
                    onSearchClick = { onShowSearchBarChange(true) },
                    onSortClick = { dialogVisibility.showSortDialog = true },
                    onActionSelected = { action ->
                        when (action) {
                            TopBarAction.NewFolder -> dialogVisibility.showCreateFolderDialog = true
                            TopBarAction.PinToQuickAccess -> {
                                state.currentPath.takeIf { it.isNotEmpty() }?.let { path ->
                                    val label = currentPathTitle
                                    selectionIntents.onPinToQuickAccess(path, label)
                                    onShowPinnedSnackbar(label)
                                }
                            }
                            TopBarAction.DeleteSelected -> mutationIntents.onRequestDeleteSelected()
                            TopBarAction.Rename -> if (state.selectedFiles.size == 1) {
                                dialogVisibility.showRenameDialog = true
                            }
                            TopBarAction.Copy -> clipboardIntents.onCopySelected()
                            TopBarAction.Cut -> clipboardIntents.onCutSelected()
                            TopBarAction.Share -> selectionIntents.onShareSelected()
                            TopBarAction.SelectAll -> {
                                onSelectionChanged()
                                selectionIntents.onSelectAll(displayedFiles.map { it.reference })
                            }
                            TopBarAction.InvertSelection -> {
                                onSelectionChanged()
                                selectionIntents.onInvertSelection(displayedFiles.map { it.reference })
                            }
                            TopBarAction.Properties -> selectionIntents.onOpenProperties()
                            TopBarAction.ToggleHiddenFiles -> onToggleHiddenFiles()
                            else -> Unit
                        }
                    }
                )
            )
            CollapsingWorkspaceTabs(workspaceTabsVisible, workspaceTabs)
        }
    }
}
