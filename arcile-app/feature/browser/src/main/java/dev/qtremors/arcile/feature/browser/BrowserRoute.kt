package dev.qtremors.arcile.feature.browser

import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.material3.TopAppBarState
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.graphicsLayer
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.qtremors.arcile.core.storage.domain.ArchiveFormat
import dev.qtremors.arcile.core.ui.externalfile.ExternalFileAccessHelper
import dev.qtremors.arcile.core.ui.image.ArchiveEntryThumbnailData
import dev.qtremors.arcile.core.storage.domain.AppStartPage
import dev.qtremors.arcile.core.storage.domain.FileModel
import dev.qtremors.arcile.core.storage.domain.FileOpenAsType
import dev.qtremors.arcile.core.storage.domain.storagePathName
import dev.qtremors.arcile.feature.browser.ui.BrowserScreen
import dev.qtremors.arcile.feature.browser.ui.BrowserArchiveIntents
import dev.qtremors.arcile.feature.browser.ui.BrowserClipboardIntents
import dev.qtremors.arcile.feature.browser.ui.BrowserIntents
import dev.qtremors.arcile.feature.browser.ui.BrowserInitializationSurface
import dev.qtremors.arcile.feature.browser.ui.BrowserMutationIntents
import dev.qtremors.arcile.feature.browser.ui.BrowserNavigationIntents
import dev.qtremors.arcile.feature.browser.ui.BrowserOperationIntents
import dev.qtremors.arcile.feature.browser.ui.BrowserScrollBindings
import dev.qtremors.arcile.feature.browser.ui.BrowserSearchIntents
import dev.qtremors.arcile.feature.browser.ui.BrowserSelectionIntents
import dev.qtremors.arcile.core.ui.ArcileFeedbackEvent
import dev.qtremors.arcile.core.ui.NativeStorageAuthorizationEffect
import kotlinx.coroutines.launch

sealed interface BrowserEntry {
    data object PrimaryStorage : BrowserEntry
    data class Root(val restorePersistentLocation: Boolean) : BrowserEntry
    data class Path(
        val path: String,
        val seedInitialPathHistory: Boolean = true,
        val isRootStorageScope: Boolean = false
    ) : BrowserEntry
    data class Category(
        val name: String,
        val volumeId: String? = null
    ) : BrowserEntry
    data class Archive(
        val path: String,
        val entryPrefix: String? = null,
        val isRootStorageScope: Boolean = false,
        /** False when opened on its own screen: Back from its root then leaves that screen. */
        val seedHistory: Boolean = true
    ) : BrowserEntry
}

data class BrowserEntryRequest(
    val id: Long,
    val entry: BrowserEntry,
    val focusPath: String? = null,
    val resetWorkspace: Boolean = false,
    val preferSavedLocation: Boolean = false
)

data class BrowserRouteStatus(
    val hasActiveLocation: Boolean = false,
    val isCategoryScreen: Boolean = false,
    val title: String = "",
    val entry: BrowserEntry = BrowserEntry.Root(restorePersistentLocation = false),
    val isReady: Boolean = true
)

sealed interface BrowserDestination {
    data object ExitToHome : BrowserDestination
    data object ExitToPreviousRoute : BrowserDestination
    data class OpenFile(
        val path: String,
        val surroundingFiles: List<FileModel>
    ) : BrowserDestination
    data class OpenFileWith(val path: String) : BrowserDestination
    data class OpenFileAs(val path: String, val type: FileOpenAsType) : BrowserDestination
    data class SendToOnlyFiles(val paths: List<String>) : BrowserDestination
}

data class BrowserWorkspaceOptions(
    val tabsEnabled: Boolean = false,
    val onTabsEnabledChange: ((Boolean) -> Unit)? = null,
    val sharedTopAppBarState: TopAppBarState? = null,
    val onContentSwipe: (Int) -> Unit = {},
    val onAppBarSwipe: (Int) -> Unit = {},
    /** On screen without input focus, like the unfocused pane of two side by side. */
    val isOnScreen: Boolean = false
)

/** Whether a browser page loads now or waits until it is shown. */
internal fun shouldInitializeBrowserPage(
    isOnScreen: Boolean,
    renderContent: Boolean,
    requestedWhileComposed: Boolean
): Boolean = isOnScreen || !renderContent || requestedWhileComposed

@Composable
fun BrowserRoute(
    entryRequest: BrowserEntryRequest?,
    isVisible: Boolean,
    hasPreviousRoute: Boolean,
    onStatusChange: (BrowserRouteStatus) -> Unit,
    onDestination: (BrowserDestination) -> Unit,
    onShareSelected: suspend (List<String>, List<FileModel>) -> Boolean,
    onFeedback: (ArcileFeedbackEvent) -> Unit,
    modifier: Modifier = Modifier,
    viewModelKey: String = "browser",
    appStartPage: AppStartPage? = null,
    onAppStartPageChange: (AppStartPage) -> Unit = {},
    workspaceTabs: @Composable () -> Unit = {},
    workspaceOptions: BrowserWorkspaceOptions = BrowserWorkspaceOptions(),
    renderContent: Boolean = true
) {
    val viewModel = hiltViewModel<BrowserViewModel>(key = viewModelKey)
    val pinViewModel = hiltViewModel<BrowserQuickAccessViewModel>()
    val quickAccessTargets by pinViewModel.pinnedTargets.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val initializationState by viewModel.initializationState.collectAsStateWithLifecycle()
    val batchRenameHistory by viewModel.batchRenameHistory.collectAsStateWithLifecycle()
    val state = uiState
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val openWithTitle = stringResource(dev.qtremors.arcile.core.ui.R.string.action_open_with)
    val listState = rememberSaveable(entryRequest?.id, saver = LazyListState.Saver) { LazyListState() }
    val gridState = rememberSaveable(entryRequest?.id, saver = LazyGridState.Saver) { LazyGridState() }
    val scrollPositionKey = state.scrollPositionKey()
    val saveCurrentScrollPosition = {
        viewModel.saveVisibleScrollPosition(scrollPositionKey, listState, gridState)
    }
    val hasActiveLocation =
        uiState.location.currentPath.isNotBlank() ||
            uiState.location.isVolumeRootScreen ||
            uiState.location.isCategoryScreen ||
            state.archiveContext != null
    var revealedFocusPath by rememberSaveable(entryRequest?.focusPath) {
        mutableStateOf<String?>(null)
    }

    if (renderContent) {
        NativeStorageAuthorizationEffect(
            requirement = state.operation.pendingAuthorization,
            onResult = viewModel::handleAuthorizationResult,
            onUnavailable = viewModel::handleAuthorizationUnavailable
        )
    }

    val statusTitle = when {
        state.archiveContext != null -> state.archiveContext.archiveName
        state.isCategoryScreen -> state.activeCategoryName
        state.currentPath.isNotBlank() -> browserPathTitle(
            path = state.currentPath,
            isRootStorageScope = state.isRootStorageScope,
            volumeName = state.displayState.currentVolume
                ?.takeIf { it.path == state.currentPath }
                ?.name,
            fallback = stringResource(dev.qtremors.arcile.core.ui.R.string.browse_title),
            rootStorageTitle = stringResource(dev.qtremors.arcile.core.ui.R.string.root_storage)
        )
        else -> stringResource(dev.qtremors.arcile.core.ui.R.string.browse_title)
    }
    val statusEntry = when {
        state.archiveContext != null -> BrowserEntry.Archive(
            path = state.archiveContext.archivePath,
            entryPrefix = state.archiveContext.entryPrefix,
            isRootStorageScope = state.isRootStorageScope
        )
        state.isCategoryScreen -> BrowserEntry.Category(
            name = state.activeCategoryName,
            volumeId = state.currentVolumeId
        )
        state.currentPath.isNotBlank() -> BrowserEntry.Path(
            path = state.currentPath,
            seedInitialPathHistory = false,
            isRootStorageScope = state.isRootStorageScope
        )
        else -> BrowserEntry.Root(restorePersistentLocation = false)
    }

    LaunchedEffect(initializationState, hasActiveLocation, statusTitle, statusEntry) {
        if (
            canPublishBrowserStatus(initializationState) &&
            viewModel.isPreparedEntryRequest(entryRequest)
        ) {
            onStatusChange(
                BrowserRouteStatus(
                    hasActiveLocation = hasActiveLocation,
                    isCategoryScreen = uiState.location.isCategoryScreen,
                    title = statusTitle,
                    entry = statusEntry,
                    isReady = initializationState == BrowserInitializationState.Ready
                )
            )
        }
    }

    // A request made while this page is already composed (Home opening a folder while the pager
    // slides over) loads right away, so the slide shows the requested folder instead of the old one.
    // Restored and idle pages still wait until they are visible; a pane on screen beside the
    // focused one counts as visible, or it would sit on its loading indicator until tapped.
    val firstSeenRequestId = remember { entryRequest?.id }
    val isOnScreen = isVisible || workspaceOptions.isOnScreen
    LaunchedEffect(isOnScreen, renderContent, entryRequest?.id) {
        val requestedWhileComposed = entryRequest != null && entryRequest.id != firstSeenRequestId
        if (shouldInitializeBrowserPage(isOnScreen, renderContent, requestedWhileComposed)) {
            viewModel.initialize(entryRequest)
        }
    }

    if (!renderContent) return

    DisposableEffect(scrollPositionKey, isVisible) {
        onDispose(saveCurrentScrollPosition)
    }

    val navigateBack: () -> Unit = {
        saveCurrentScrollPosition()
        if (!viewModel.navigateBack(allowVolumeRootFallback = !hasPreviousRoute)) {
            onDestination(
                when (browserBackFallback(hasPreviousRoute)) {
                    BrowserBackFallback.PopAppBackStack ->
                        BrowserDestination.ExitToPreviousRoute
                    BrowserBackFallback.ShowHomePager ->
                        BrowserDestination.ExitToHome
                }
            )
        }
    }
    val isAtRoot = !hasActiveLocation
    var backProgress by remember { mutableFloatStateOf(0f) }
    var isBackPredicting by remember { mutableStateOf(false) }

    BackHandler(enabled = isVisible && !isAtRoot, onBack = navigateBack)
    PredictiveBackHandler(enabled = isVisible && isAtRoot) { progressFlow ->
        isBackPredicting = true
        try {
            progressFlow.collect { backEvent -> backProgress = backEvent.progress }
            navigateBack()
        } finally {
            isBackPredicting = false
            backProgress = 0f
        }
    }

    // A file opened inside an archive that asked for a password: opened again once one is entered.
    var archiveEntryAwaitingPassword by remember { mutableStateOf<String?>(null) }
    val openArchiveEntry: (String) -> Unit = { path ->
        val nested = ArchiveFormat.isSupported(path)
        val stagingDir = ExternalFileAccessHelper.archiveEntryStagingDir(context).let { dir ->
            // Each nested archive gets its own folder, so opening a same-named file can't replace it.
            if (nested) java.io.File(dir, "nested/${path.hashCode().toUInt()}").apply { mkdirs() } else dir
        }.absolutePath
        archiveEntryAwaitingPassword = path
        viewModel.openArchiveEntry(path, stagingDir) { stagedPath ->
            archiveEntryAwaitingPassword = null
            if (nested) {
                viewModel.openNestedArchive(stagedPath)
            } else {
                context.startActivity(
                    ExternalFileAccessHelper.createStagedViewIntent(context, java.io.File(stagedPath), openWithTitle)
                )
            }
        }
    }
    LaunchedEffect(state.archiveContext?.archivePath) { archiveEntryAwaitingPassword = null }
    val archivePassword = state.archiveContext?.password
    LaunchedEffect(archivePassword) {
        val pending = archiveEntryAwaitingPassword
        if (archivePassword != null && pending != null) openArchiveEntry(pending)
    }

    val screenIntents = BrowserIntents(
        navigation = BrowserNavigationIntents(
            onNavigateBack = navigateBack,
            onNavigateTo = { path ->
                saveCurrentScrollPosition()
                if (state.isCategoryScreen && ArchiveFormat.isSupported(path)) {
                    // Archives open on their own screen from a category, so Back returns to the category.
                    onDestination(BrowserDestination.OpenFile(path = path, surroundingFiles = emptyList()))
                } else {
                    viewModel.navigateToFolder(path)
                }
            },
            onOpenFile = { path ->
                saveCurrentScrollPosition()
                if (path.startsWith(ArchiveEntryThumbnailData.VIRTUAL_PREFIX)) {
                    // A file inside an archive: copy it out to the private staging area and view that copy.
                    openArchiveEntry(path)
                } else if (ArchiveFormat.isSupported(path) && !state.isCategoryScreen) {
                    viewModel.openArchive(path)
                } else {
                    viewModel.requestOpenedFileReveal(path)
                    onDestination(
                        BrowserDestination.OpenFile(
                            path = path,
                            surroundingFiles = if (state.browserSearchQuery.isNotBlank() || state.activeSearchFilters.hasActiveFilters) {
                                state.searchResults
                            } else {
                                state.displayState.visibleFiles
                            }
                        )
                    )
                }
            },
            onRefresh = { viewModel.refresh(pullToRefresh = true) },
            onSelectFolderTab = { path ->
                saveCurrentScrollPosition()
                viewModel.selectFolderTab(path)
            },
            onToggleHiddenFiles = viewModel::toggleHiddenFiles
        ),
        selection = BrowserSelectionIntents(
            onToggleSelection = viewModel::toggleSelection,
            onSelectMultiple = viewModel::selectMultiple,
            onClearSelection = viewModel::clearSelection,
            onShareSelected = {
                scope.launch {
                    val visibleFiles = if (state.browserSearchQuery.isNotBlank() || state.activeSearchFilters.hasActiveFilters) {
                        state.searchResults
                    } else {
                        state.displayState.visibleFiles
                    }
                    if (onShareSelected(state.selectedFiles.toList(), visibleFiles)) {
                        viewModel.clearSelection()
                    }
                }
            },
            onOpenSelectedWith = { path ->
                onDestination(BrowserDestination.OpenFileWith(path))
            },
            onOpenSelectedAs = { path, type ->
                onDestination(BrowserDestination.OpenFileAs(path, type))
            },
            onSendToOnlyFiles = { paths -> onDestination(BrowserDestination.SendToOnlyFiles(paths)) },
            onOpenProperties = viewModel::openPropertiesForSelection,
            onDismissProperties = viewModel::dismissProperties,
            onInvertSelection = viewModel::invertSelection,
            onSelectAll = viewModel::selectAll,
            onPinToQuickAccess = pinViewModel::addCustomFolder,
            quickAccessTargets = quickAccessTargets,
            onToggleQuickAccessPin = pinViewModel::togglePin
        ),
        mutation = BrowserMutationIntents(
            onCreateFolder = viewModel::createFolder,
            onCreateFile = viewModel::createFile,
            onCreateSyntheticFile = viewModel::createSyntheticFile,
            onRequestDeleteSelected = viewModel::requestDeleteSelected,
            onConfirmDelete = viewModel::confirmDeleteSelected,
            onTogglePermanentDelete = viewModel::togglePermanentDelete,
            onToggleShred = viewModel::toggleShred,
            onDismissDeleteConfirmation = viewModel::dismissDeleteConfirmation,
            onRenameFile = viewModel::renameFile,
            onBatchRenameFiles = viewModel::batchRenameFiles,
            onSaveBatchRenameFindQuery = viewModel::saveBatchRenameFindQuery,
            onRemoveBatchRenameHistoryItem = viewModel::removeBatchRenameHistoryItem
        ),
        search = BrowserSearchIntents(
            onSearchQueryChange = viewModel::updateBrowserSearchQuery,
            onClearSearch = { viewModel.updateBrowserSearchQuery("") },
            onPresentationChange = viewModel::updateBrowserPresentation,
            onClearError = viewModel::clearError,
            onSearchFiltersChange = viewModel::updateSearchFilters,
            onToggleSearchFilterMenu = viewModel::toggleSearchFilterMenu
        ),
        clipboard = BrowserClipboardIntents(
            // Browse shows the paste bar at once, so no extra message repeats it.
            onCopySelected = { viewModel.copySelectedToClipboard() },
            onCutSelected = { viewModel.cutSelectedToClipboard() },
            onPasteFromClipboard = viewModel::pasteFromClipboard,
            onCancelClipboard = viewModel::cancelClipboard,
            onRemoveFromClipboard = viewModel::removeFromClipboard,
            onResolvingConflicts = viewModel::resolveConflicts,
            onDismissConflictDialog = viewModel::dismissConflictDialog
        ),
        archive = BrowserArchiveIntents(
            onExtractArchive = viewModel::extractArchive,
            onExtractSelectedArchiveEntries = viewModel::extractSelectedArchiveEntries,
            onExtractCurrentArchiveFolder = viewModel::extractCurrentArchiveFolder,
            onCreateZipFromSelection = viewModel::createZipFromSelection,
            onCreateArchiveFromSelection = viewModel::createArchiveFromSelection,
            onRequestArchivePassword = viewModel::requestArchivePassword,
            onSubmitArchivePassword = { password ->
                if (state.archiveContext?.pendingPasswordAction == ArchivePasswordAction.EXTRACT) {
                    viewModel.submitArchiveExtractionPassword(password)
                } else {
                    viewModel.submitArchivePassword(password)
                }
            },
            onDismissArchivePassword = {
                archiveEntryAwaitingPassword = null
                viewModel.dismissArchivePasswordPrompt()
            }
        ),
        operation = BrowserOperationIntents(
            onClearFileOperationStatusMessage = viewModel::clearFileOperationStatusMessage,
            onClearActiveFileOperation = viewModel::clearActiveFileOperation,
            onUndoLastTrashMove = viewModel::undoLastTrashMove,
            onClearPendingTrashUndo = viewModel::clearPendingTrashUndo,
            onUndoLastOperation = viewModel::undoLastOperation,
            onClearPendingUndo = viewModel::clearPendingUndo,
            onRetryRecoveredOperation = viewModel::retryRecoveredOperation,
            onCleanupRecoveredOperation = viewModel::cleanupRecoveredOperation,
            onDismissRecoveredOperation = viewModel::dismissRecoveredOperation
        )
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                if (isBackPredicting && isVisible) {
                    val scale = 1f - (backProgress * 0.08f)
                    scaleX = scale
                    scaleY = scale
                    translationX = backProgress * size.width
                    alpha = 1f - (backProgress * 0.4f)
                }
            }
    ) {
        if (initializationState == BrowserInitializationState.Ready) {
            BrowserScreen(
                state = state,
                intents = screenIntents,
                scroll = BrowserScrollBindings(
                    listState = listState,
                    gridState = gridState,
                    positionKey = scrollPositionKey,
                    savedPositionProvider = viewModel::savedScrollPosition,
                    onSavePosition = viewModel::saveScrollPosition,
                    highlightedPath = entryRequest?.focusPath,
                    requestedFocusPath = entryRequest?.focusPath
                        ?.takeIf { isVisible && it != revealedFocusPath },
                    onFocusRevealed = { revealedFocusPath = it },
                    pendingRevealFilePath = state.pendingRevealFilePath,
                    pendingRevealReady = state.pendingRevealReady,
                    onArmPendingReveal = viewModel::armOpenedFileReveal,
                    onConsumePendingReveal = viewModel::consumeOpenedFileReveal
                ),
                onFeedback = onFeedback,
                appStartPage = appStartPage,
                onAppStartPageChange = onAppStartPageChange,
                isRouteVisible = isVisible,
                batchRenameHistory = batchRenameHistory,
                workspaceTabs = workspaceTabs,
                workspaceTabsEnabled = workspaceOptions.tabsEnabled,
                onWorkspaceTabsEnabledChange = workspaceOptions.onTabsEnabledChange,
                sharedTopAppBarState = workspaceOptions.sharedTopAppBarState,
                onWorkspaceContentSwipe = workspaceOptions.onContentSwipe,
                onWorkspaceAppBarSwipe = workspaceOptions.onAppBarSwipe
            )
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                workspaceTabs()
                BrowserInitializationSurface(
                    state = initializationState,
                    onRetry = viewModel::retryInitialization,
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                )
            }
        }
    }
}

internal fun canPublishBrowserStatus(state: BrowserInitializationState): Boolean =
    state == BrowserInitializationState.Ready || state is BrowserInitializationState.Failed

internal fun browserPathTitle(
    path: String,
    isRootStorageScope: Boolean,
    volumeName: String?,
    fallback: String,
    rootStorageTitle: String
): String = when {
    isRootStorageScope && path.normalizeBrowserPath() == "/" -> rootStorageTitle
    !volumeName.isNullOrBlank() -> volumeName
    else -> storagePathName(path).ifBlank { fallback }
}

private fun String.normalizeBrowserPath(): String =
    replace('\\', '/').let { normalized ->
        if (normalized == "/") normalized else normalized.trimEnd('/')
    }

private fun BrowserViewModel.saveVisibleScrollPosition(
    key: String,
    listState: LazyListState,
    gridState: LazyGridState
) {
    saveScrollPosition(
        key,
        BrowserScrollPosition(
            listIndex = listState.firstVisibleItemIndex,
            listOffset = listState.firstVisibleItemScrollOffset,
            gridIndex = gridState.firstVisibleItemIndex,
            gridOffset = gridState.firstVisibleItemScrollOffset
        )
    )
}
