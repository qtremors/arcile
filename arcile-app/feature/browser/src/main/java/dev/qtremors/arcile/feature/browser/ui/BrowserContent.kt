package dev.qtremors.arcile.feature.browser.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.storage.domain.FileListingPreferences
import dev.qtremors.arcile.core.storage.domain.FileViewMode
import dev.qtremors.arcile.core.storage.domain.FileModel
import dev.qtremors.arcile.core.storage.domain.StorageKind
import dev.qtremors.arcile.core.presentation.filterAndSortFiles
import dev.qtremors.arcile.feature.browser.BrowserUiState
import dev.qtremors.arcile.core.ui.image.ArchiveEntryThumbnailData
import dev.qtremors.arcile.core.ui.ArcilePullRefreshIndicator
import dev.qtremors.arcile.core.ui.ArcileSwipeDirection
import dev.qtremors.arcile.core.ui.Breadcrumbs
import dev.qtremors.arcile.core.ui.EmptyState
import dev.qtremors.arcile.core.ui.EmptyStateVariant
import dev.qtremors.arcile.core.ui.FolderTabsRow
import dev.qtremors.arcile.core.ui.arcileHorizontalSwipe
import dev.qtremors.arcile.core.ui.lists.FileGridRows
import dev.qtremors.arcile.core.ui.lists.pinchToResizeGrid
import dev.qtremors.arcile.core.ui.lists.FileGrid
import dev.qtremors.arcile.core.ui.lists.FileItemPresentation
import dev.qtremors.arcile.core.ui.lists.FileListRows
import dev.qtremors.arcile.core.ui.lists.FileList
import dev.qtremors.arcile.core.ui.lists.VolumeRootList
import dev.qtremors.arcile.core.ui.rememberDateOnlyFormatter
import dev.qtremors.arcile.core.ui.scrollbar.ArcileFastScrollbar
import dev.qtremors.arcile.core.ui.scrollbar.LazyGridScrollbarState
import dev.qtremors.arcile.core.ui.scrollbar.LazyListScrollbarState
import dev.qtremors.arcile.core.ui.theme.spacing
import java.util.Date

private data class BrowserContentKey(
    val isSearch: Boolean,
    val path: String,
    val category: String?,
    val isRoot: Boolean
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun BrowserContent(
    state: BrowserUiState,
    displayedFiles: List<FileModel>,
    currentPresentation: FileListingPreferences,
    showSearchBar: Boolean,
    showLoading: Boolean,
    isRefreshing: Boolean,
    bottomContentPadding: androidx.compose.ui.unit.Dp,
    scaffoldPadding: PaddingValues,
    layoutDirection: LayoutDirection,
    listState: LazyListState,
    gridState: LazyGridState,
    highlightedPath: String?,
    navigationIntents: BrowserNavigationIntents,
    selectionIntents: BrowserSelectionIntents,
    searchIntents: BrowserSearchIntents,
    onShowSearchBarChange: (Boolean) -> Unit,
    onSwitchCategoryFolderTab: (Int) -> Unit,
    onWorkspaceSwipe: (Int) -> Unit,
    onGridSizeChange: (Float) -> Unit,
    onGridSizeFinalized: (Float) -> Unit,
    onRequestArchivePassword: () -> Unit = {}
) {
    val categoryFolderTabs = state.displayState.categoryFolderTabs
    val selectedCategoryFolderTabIndex = state.displayState.selectedCategoryFolderTabIndex
    val searchHasCompleted = showSearchBar &&
        (state.browserSearchQuery.isNotEmpty() || state.activeSearchFilters.hasActiveFilters) &&
        !state.isSearching
    val targetKey = BrowserContentKey(
        isSearch = searchHasCompleted,
        path = state.currentPath,
        category = state.activeCategoryName,
        isRoot = state.isVolumeRootScreen
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = scaffoldPadding.calculateTopPadding())
    ) {
        if (!targetKey.isSearch && !(showSearchBar && state.isSearching)) {
            if (state.archiveContext != null) {
                ArchiveBreadcrumbs(
                    archiveName = state.archiveContext.archiveName,
                    archivePath = state.archiveContext.archivePath,
                    entryPrefix = state.archiveContext.entryPrefix,
                    onArchiveRootClick = { navigationIntents.onNavigateTo(state.archiveContext.archivePath) },
                    onEntryClick = {
                        navigationIntents.onNavigateTo(
                            ArchiveEntryThumbnailData.virtualPath(state.archiveContext.archivePath, it)
                        )
                    }
                )
            } else if (!state.isVolumeRootScreen && !state.isCategoryScreen) {
                Breadcrumbs(
                    currentPath = state.currentPath,
                    storageVolumes = state.storageVolumes,
                    isRootStorageScope = state.isRootStorageScope,
                    onPathSegmentClick = { path -> navigationIntents.onNavigateTo(path) }
                )
            }

            val currentVolume = state.displayState.currentVolume
            if (currentVolume?.kind == StorageKind.OTG || currentVolume?.kind == StorageKind.EXTERNAL_UNCLASSIFIED) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    androidx.compose.material3.Text(
                        text = if (currentVolume.kind == StorageKind.OTG) {
                            stringResource(R.string.browsing_temp_usb)
                        } else {
                            stringResource(R.string.browsing_unclassified)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            if (state.isCategoryScreen) {
                FolderTabsRow(
                    tabs = categoryFolderTabs,
                    selectedPath = state.selectedFolderTabPath,
                    onSelectTab = navigationIntents.onSelectFolderTab
                )
            }
        }

        val pullRefreshState = rememberPullToRefreshState()
        val categoryFolderSwipeEnabled = state.isCategoryScreen &&
            categoryFolderTabs.size > 1 &&
            !targetKey.isSearch &&
            !showSearchBar
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = navigationIntents.onRefresh,
            state = pullRefreshState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .then(
                    if (categoryFolderSwipeEnabled) {
                        Modifier.arcileHorizontalSwipe(minimumDistance = 96.dp) { direction ->
                            when (direction) {
                                ArcileSwipeDirection.Left -> onSwitchCategoryFolderTab(1)
                                ArcileSwipeDirection.Right -> onSwitchCategoryFolderTab(-1)
                                ArcileSwipeDirection.Up,
                                ArcileSwipeDirection.Down -> Unit
                            }
                        }
                    } else {
                        Modifier.browserWorkspaceSwipe(onWorkspaceSwipe)
                    }
                ),
            indicator = {
                ArcilePullRefreshIndicator(
                    isRefreshing = isRefreshing,
                    state = pullRefreshState
                )
            }
        ) {
            when {
                targetKey.isSearch -> {
                    BrowserSearchResults(
                        state = state,
                        currentPresentation = currentPresentation,
                        navigationIntents = navigationIntents,
                        selectionIntents = selectionIntents,
                        searchIntents = searchIntents,
                        onShowSearchBarChange = onShowSearchBarChange
                    )
                }
                showSearchBar && state.isSearching -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        LoadingIndicator()
                    }
                }
                else -> {
                    BrowserListingContent(
                        state = state,
                        displayedFiles = displayedFiles,
                        currentPresentation = currentPresentation,
                        showLoading = showLoading,
                        isRefreshing = isRefreshing,
                        bottomContentPadding = bottomContentPadding,
                        scaffoldPadding = scaffoldPadding,
                        layoutDirection = layoutDirection,
                        listState = listState,
                        gridState = gridState,
                        highlightedPath = highlightedPath,
                        navigationIntents = navigationIntents,
                        selectionIntents = selectionIntents,
                        onGridSizeChange = onGridSizeChange,
                        onGridSizeFinalized = onGridSizeFinalized,
                        onRequestArchivePassword = onRequestArchivePassword
                    )
                }
            }
        }
    }
}

/** The archive is the root crumb and each entry folder inside it follows, the same as a folder path. */
@Composable
private fun ArchiveBreadcrumbs(
    archiveName: String,
    archivePath: String,
    entryPrefix: String?,
    onArchiveRootClick: () -> Unit,
    onEntryClick: (String) -> Unit
) {
    val segments = remember(entryPrefix) {
        val names = entryPrefix
            ?.trim('/')
            ?.split('/')
            ?.filter { it.isNotBlank() }
            .orEmpty()
        names.runningReduce { running, segment -> "$running/$segment" }
            .mapIndexed { index, prefix -> names[index] to prefix }
    }
    Breadcrumbs(
        rootLabel = archiveName,
        rootKey = archivePath,
        segments = segments,
        onSegmentClick = { key ->
            if (key == archivePath) onArchiveRootClick() else onEntryClick(key)
        }
    )
}

@Composable
private fun BrowserSearchResults(
    state: BrowserUiState,
    currentPresentation: FileListingPreferences,
    navigationIntents: BrowserNavigationIntents,
    selectionIntents: BrowserSelectionIntents,
    searchIntents: BrowserSearchIntents,
    onShowSearchBarChange: (Boolean) -> Unit
) {
    val sortedSearchResults = remember(
        state.searchResults,
        currentPresentation.sortOption,
        currentPresentation.foldersFirst
    ) {
        filterAndSortFiles(
            files = state.searchResults,
            query = "",
            sortOption = currentPresentation.sortOption,
            foldersFirst = currentPresentation.foldersFirst
        )
    }
    if (sortedSearchResults.isEmpty()) {
        EmptyState(
            variant = EmptyStateVariant.Search,
            title = stringResource(R.string.no_results_found),
            description = if (state.browserSearchQuery.isBlank()) {
                stringResource(R.string.no_results_for_filters)
            } else {
                stringResource(R.string.no_results_description, state.browserSearchQuery)
            },
            modifier = Modifier.fillMaxSize()
        )
    } else {
        val formatter = rememberDateOnlyFormatter()
        val searchListState = rememberLazyListState()
        val searchGridState = rememberLazyGridState()
        val bottomPadding = WindowInsets.navigationBars
            .asPaddingValues()
            .calculateBottomPadding() + if (state.selectedFiles.isNotEmpty()) {
            MaterialTheme.spacing.toolbarBottomGap
        } else {
            MaterialTheme.spacing.screenGutter
        }
        val openSearchResult: (String) -> Unit = { path ->
            onShowSearchBarChange(false)
            searchIntents.onClearSearch()
            navigationIntents.onOpenFile(path)
        }
        val locationLabel: ((FileModel) -> String?)? = if (state.archiveContext == null) {
            { file -> searchResultLocation(file.absolutePath, state.currentPath, state.storageVolumes) }
        } else {
            null
        }
        val navigateToSearchResult: (String) -> Unit = { path ->
            onShowSearchBarChange(false)
            searchIntents.onClearSearch()
            navigationIntents.onNavigateTo(path)
        }
        Box(modifier = Modifier.fillMaxSize()) {
            if (currentPresentation.viewMode == FileViewMode.GRID) {
                FileGrid(
                    files = sortedSearchResults,
                    selectedFiles = state.selectedFiles,
                    onNavigateTo = navigateToSearchResult,
                    onOpenFile = openSearchResult,
                    onToggleSelection = selectionIntents.onToggleSelection,
                    onSelectMultiple = selectionIntents.onSelectMultiple,
                    gridState = searchGridState,
                    folderStatsByPath = state.folderStatsByPath,
                    minCellSize = currentPresentation.gridMinCellSize.dp,
                    presentation = FileItemPresentation(
                        showThumbnails = currentPresentation.showThumbnails,
                        openFileFromThumbnailInSelectionMode = state.archiveContext == null,
                        locationLabel = locationLabel
                    ),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        top = 8.dp,
                        end = 16.dp,
                        bottom = bottomPadding
                    )
                )
            } else {
                FileList(
                    files = sortedSearchResults,
                    selectedFiles = state.selectedFiles,
                    onNavigateTo = navigateToSearchResult,
                    onOpenFile = openSearchResult,
                    onToggleSelection = selectionIntents.onToggleSelection,
                    onSelectMultiple = selectionIntents.onSelectMultiple,
                    listState = searchListState,
                    folderStatsByPath = state.folderStatsByPath,
                    presentation = FileItemPresentation(
                        zoom = currentPresentation.listZoom,
                        showThumbnails = currentPresentation.showThumbnails,
                        openFileFromThumbnailInSelectionMode = state.archiveContext == null,
                        locationLabel = locationLabel
                    ),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 8.dp, bottom = bottomPadding)
                )
            }
            ArcileFastScrollbar(
                scrollbarState = if (currentPresentation.viewMode == FileViewMode.GRID) {
                    LazyGridScrollbarState(searchGridState)
                } else {
                    LazyListScrollbarState(searchListState)
                },
                labelForIndex = { index -> sortedSearchResults.getOrNull(index)?.let { formatter.format(Date(it.lastModified)) }.orEmpty() },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight(),
                enabled = state.browserScrollbarEnabled
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BrowserListingContent(
    state: BrowserUiState,
    displayedFiles: List<FileModel>,
    currentPresentation: FileListingPreferences,
    showLoading: Boolean,
    isRefreshing: Boolean,
    bottomContentPadding: androidx.compose.ui.unit.Dp,
    scaffoldPadding: PaddingValues,
    layoutDirection: LayoutDirection,
    listState: LazyListState,
    gridState: LazyGridState,
    highlightedPath: String?,
    navigationIntents: BrowserNavigationIntents,
    selectionIntents: BrowserSelectionIntents,
    onGridSizeChange: (Float) -> Unit,
    onGridSizeFinalized: (Float) -> Unit,
    onRequestArchivePassword: () -> Unit
) {
    val currentGridCellSize = rememberUpdatedState(currentPresentation.gridMinCellSize)
    val currentGridSizeChange = rememberUpdatedState(onGridSizeChange)
    val currentGridSizeFinalized = rememberUpdatedState(onGridSizeFinalized)
    if (showLoading && state.files.isEmpty() && !isRefreshing) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            LoadingIndicator()
        }
    } else if (state.isVolumeRootScreen) {
        VolumeRootList(
            volumes = state.storageVolumes,
            onNavigateTo = { path -> navigationIntents.onNavigateTo(path) },
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = 8.dp,
                bottom = bottomContentPadding,
                start = scaffoldPadding.calculateLeftPadding(layoutDirection),
                end = scaffoldPadding.calculateRightPadding(layoutDirection)
            )
        )
    } else if (displayedFiles.isEmpty() && !state.isLoading && state.archiveContext?.locked == true) {
        EmptyState(
            variant = EmptyStateVariant.Archive,
            title = stringResource(R.string.archive_locked_title),
            description = stringResource(R.string.archive_password_description),
            action = {
                Button(onClick = onRequestArchivePassword, shapes = ButtonDefaults.shapes()) {
                    Text(stringResource(R.string.archive_enter_password))
                }
            },
            modifier = Modifier.fillMaxSize()
        )
    } else if (displayedFiles.isEmpty() && !state.isLoading && state.archiveContext?.unreadable == true) {
        EmptyState(
            variant = EmptyStateVariant.Archive,
            title = stringResource(R.string.archive_unreadable_title),
            description = stringResource(R.string.archive_unreadable_description),
            // As in the viewers: another app may read what this one can't. A nested archive is a
            // private staged copy, so it has nothing to hand over.
            action = state.archiveContext.takeIf { it.nestedInPath == null }?.let { archive ->
                {
                    Button(
                        onClick = dev.qtremors.arcile.core.ui.withTapHaptic {
                            selectionIntents.onOpenSelectedWith(archive.archivePath)
                        },
                        shapes = ButtonDefaults.shapes()
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.viewer_open_with))
                    }
                }
            },
            modifier = Modifier.fillMaxSize()
        )
    } else if (displayedFiles.isEmpty() && !state.isLoading && state.archiveContext != null) {
        // An archive can't take new files, so the folder state's + hint would mislead.
        EmptyState(variant = EmptyStateVariant.Archive, modifier = Modifier.fillMaxSize())
    } else if (displayedFiles.isEmpty() && !state.isLoading) {
        EmptyState(
            variant = EmptyStateVariant.Folder,
            title = stringResource(R.string.empty_directory),
            description = when {
                state.isCategoryScreen && state.selectedFolderTabPath != null ->
                    stringResource(R.string.empty_folder_tab_description)
                // The + button gives way to Paste while something is copied.
                state.clipboardState != null -> stringResource(R.string.empty_directory_paste_description)
                else -> stringResource(R.string.empty_directory_description)
            },
            modifier = Modifier.fillMaxSize()
        )
    } else if (state.browserViewMode == FileViewMode.GRID) {
        Box(modifier = Modifier.fillMaxSize()) {
            // A new folder, or rows arriving for an empty one, gets a fresh list: old rows vanish instead of
            // fading out and the new page lands without fading in from blank.
            key(state.currentPath, state.displayState.visibleGridRows.isEmpty()) {
                FileGridRows(
                    rows = state.displayState.visibleGridRows,
                    selectedFiles = state.selectedFiles,
                    highlightedPath = highlightedPath,
                    onNavigateTo = { file -> navigationIntents.onNavigateTo(file.reference) },
                    onOpenFile = navigationIntents.onOpenFile,
                    onToggleSelection = selectionIntents.onToggleSelection,
                    onSelectMultiple = selectionIntents.onSelectMultiple,
                    presentation = FileItemPresentation(
                        showThumbnails = currentPresentation.showThumbnails,
                        thumbnailLoadingPaused = state.activeFileOperation?.terminalStatus == null &&
                            state.activeFileOperation != null,
                        openFileFromThumbnailInSelectionMode = state.archiveContext == null
                    ),
                    modifier = Modifier
                        .fillMaxSize()
                        .pinchToResizeGrid(
                            currentCellSize = currentGridCellSize,
                            onSizeChanged = currentGridSizeChange,
                            onSizeFinalized = currentGridSizeFinalized,
                            horizontalPaddingDp = 32f
                        ),
                    gridState = gridState,
                    minCellSize = currentPresentation.gridMinCellSize.dp,
                    // The page's 16 dp gutter, so tiles line up with the title and breadcrumbs.
                    contentPadding = PaddingValues(
                        top = 8.dp,
                        bottom = bottomContentPadding,
                        start = 16.dp,
                        end = 16.dp
                    )
                )
            }
            val formatter = rememberDateOnlyFormatter()
            ArcileFastScrollbar(
                scrollbarState = LazyGridScrollbarState(gridState),
                labelForIndex = { index -> state.displayState.visibleFiles.getOrNull(index)?.let { formatter.format(Date(it.lastModified)) }.orEmpty() },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight(),
                contentPadding = PaddingValues(bottom = bottomContentPadding),
                enabled = state.browserScrollbarEnabled
            )
        }
    } else {
        Box(modifier = Modifier.fillMaxSize()) {
            // A new folder, or rows arriving for an empty one, gets a fresh list: old rows vanish instead of
            // fading out and the new page lands without fading in from blank.
            key(state.currentPath, state.displayState.visibleListRows.isEmpty()) {
                FileListRows(
                    rows = state.displayState.visibleListRows,
                    selectedFiles = state.selectedFiles,
                    highlightedPath = highlightedPath,
                    onNavigateTo = { file -> navigationIntents.onNavigateTo(file.reference) },
                    onOpenFile = navigationIntents.onOpenFile,
                    onToggleSelection = selectionIntents.onToggleSelection,
                    onSelectMultiple = selectionIntents.onSelectMultiple,
                    presentation = FileItemPresentation(
                        zoom = state.browserListZoom,
                        showThumbnails = currentPresentation.showThumbnails,
                        thumbnailLoadingPaused = state.activeFileOperation?.terminalStatus == null &&
                            state.activeFileOperation != null,
                        openFileFromThumbnailInSelectionMode = state.archiveContext == null
                    ),
                    modifier = Modifier.fillMaxSize(),
                    listState = listState,
                    contentPadding = PaddingValues(
                        top = 8.dp,
                        bottom = bottomContentPadding
                    )
                )
            }
            val formatter = rememberDateOnlyFormatter()
            ArcileFastScrollbar(
                scrollbarState = LazyListScrollbarState(listState),
                labelForIndex = { index -> state.displayState.visibleFiles.getOrNull(index)?.let { formatter.format(Date(it.lastModified)) }.orEmpty() },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight(),
                contentPadding = PaddingValues(bottom = bottomContentPadding),
                enabled = state.browserScrollbarEnabled
            )
        }
    }
}

internal fun Modifier.browserWorkspaceSwipe(onSwipe: (Int) -> Unit): Modifier =
    arcileHorizontalSwipe { direction ->
        when (direction) {
            ArcileSwipeDirection.Left -> onSwipe(1)
            ArcileSwipeDirection.Right -> onSwipe(-1)
            ArcileSwipeDirection.Up,
            ArcileSwipeDirection.Down -> Unit
        }
    }
