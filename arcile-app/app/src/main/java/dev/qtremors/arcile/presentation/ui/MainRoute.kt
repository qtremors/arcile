package dev.qtremors.arcile.presentation.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.automirrored.filled.MenuOpen
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.WideNavigationRail
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.material3.WideNavigationRailValue
import androidx.compose.material3.rememberWideNavigationRailState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import dev.qtremors.arcile.core.storage.domain.FileCategories
import dev.qtremors.arcile.core.storage.domain.FileModel
import dev.qtremors.arcile.core.storage.domain.AppStartPage
import dev.qtremors.arcile.core.storage.domain.ActivityLogPage
import dev.qtremors.arcile.core.storage.domain.StorageVolume
import dev.qtremors.arcile.core.storage.domain.storagePathName
import dev.qtremors.arcile.feature.browser.BrowserDestination
import dev.qtremors.arcile.feature.browser.BrowserEntry
import dev.qtremors.arcile.feature.browser.BrowserEntryRequest
import dev.qtremors.arcile.feature.browser.BrowserRoute
import dev.qtremors.arcile.feature.browser.BrowserWorkspaceOptions
import dev.qtremors.arcile.feature.home.HomeDestination
import dev.qtremors.arcile.feature.home.HomeRoute
import dev.qtremors.arcile.navigation.AppRoutes
import dev.qtremors.arcile.core.ui.ArcileFeedbackEvent
import dev.qtremors.arcile.core.ui.ArcileFeedbackSeverity
import dev.qtremors.arcile.core.presentation.UiText
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.withTapHaptic
import dev.qtremors.arcile.core.ui.theme.SecondPaneStart
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.separatingVerticalHingeBounds
import androidx.window.core.layout.WindowWidthSizeClass

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MainRoute(
    backStackEntry: NavBackStackEntry,
    mainArgs: AppRoutes.Main,
    hasPreviousRoute: Boolean,
    onHomeDestination: (HomeDestination) -> Unit,
    onBrowserDestination: (BrowserDestination) -> Unit,
    onShareBrowserFiles: suspend (List<String>, List<FileModel>) -> Boolean,
    appStartPage: AppStartPage,
    onAppStartPageChange: (AppStartPage) -> Unit,
    landscapeDualPaneEnabled: Boolean,
    secondPaneStart: SecondPaneStart,
    secondPaneFolder: String?,
    onRecordPageVisited: (ActivityLogPage, String?) -> Unit,
    onFeedback: (ArcileFeedbackEvent) -> Unit
) {
    val browserTabsViewModel = hiltViewModel<BrowserTabsViewModel>(backStackEntry)
    val restoredPinnedTabs by browserTabsViewModel.restoredTabs.collectAsStateWithLifecycle()
    val tabsEnabled by browserTabsViewModel.tabsEnabled.collectAsStateWithLifecycle()
    val storageVolumes by browserTabsViewModel.storageVolumes.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()
    val windowInfo = LocalWindowInfo.current
    val density = LocalDensity.current
    val adaptiveInfo = currentWindowAdaptiveInfoV2()
    val widthSizeClass = adaptiveInfo.windowSizeClass.windowWidthSizeClass
    val adaptation = resolveMainWorkspaceAdaptation(
        isCompactWidth = widthSizeClass == WindowWidthSizeClass.COMPACT,
        isMediumWidth = widthSizeClass == WindowWidthSizeClass.MEDIUM,
        isLandscape = windowInfo.containerSize.width > windowInfo.containerSize.height,
        isTabletop = adaptiveInfo.windowPosture.isTabletop,
        hasSeparatingVerticalHinge = adaptiveInfo.windowPosture.separatingVerticalHingeBounds.isNotEmpty(),
        landscapeDualPaneEnabled = landscapeDualPaneEnabled
    )
    val separatingHingeWidth = adaptiveInfo.windowPosture.separatingVerticalHingeBounds
        .firstOrNull()
        ?.width
        ?.let { width -> with(density) { width.toDp() } }
        ?: 0.dp
    val sharedBrowserTopAppBarState = rememberTopAppBarState()
    val dualPaneEnabled = adaptation.dualPane
    val coordinator = rememberMainShellCoordinator(
        backStackEntry = backStackEntry,
        mainArgs = mainArgs,
        coroutineScope = coroutineScope,
        dualPaneEnabled = dualPaneEnabled
    )
    val primaryTabs = rememberBrowserTabsCoordinator(
        browserPage = BROWSER_PAGE,
        backStackEntry = backStackEntry,
        requestedEntry = mainArgs.initialBrowserEntry(requestId = 0L),
        persistedPinnedTabs = restoredPinnedTabs,
        onPersistentTabsChanged = browserTabsViewModel::persistPinnedTabs
    )
    val secondaryTabs = rememberBrowserTabsCoordinator(
        browserPage = SECONDARY_BROWSER_PAGE,
        backStackEntry = backStackEntry,
        requestedEntry = null,
        defaultEntry = secondPaneEntry(secondPaneStart, secondPaneFolder),
        persistedPinnedTabs = restoredPinnedTabs,
        onPersistentTabsChanged = browserTabsViewModel::persistPinnedTabs
    )
    LaunchedEffect(restoredPinnedTabs) {
        restoredPinnedTabs?.let { tabs ->
            primaryTabs.restorePersistentTabs(tabs)
            secondaryTabs.restorePersistentTabs(tabs)
        }
    }
    var focusedBrowserPage by rememberSaveable {
        mutableIntStateOf(BROWSER_PAGE)
    }
    var lastSinglePaneBrowserPage by rememberSaveable {
        mutableIntStateOf(BROWSER_PAGE)
    }
    var dualPaneBrowserWasVisible by rememberSaveable {
        mutableStateOf(false)
    }
    LaunchedEffect(coordinator.pagerState, dualPaneEnabled) {
        snapshotFlow { coordinator.pagerState.settledPage }.collect { page ->
            onRecordPageVisited(
                if (page == HOME_PAGE) ActivityLogPage.HOME else ActivityLogPage.BROWSER,
                null
            )
            if (dualPaneEnabled) {
                dualPaneBrowserWasVisible = page == BROWSER_PAGE
            } else if (page in BROWSER_PAGE..SECONDARY_BROWSER_PAGE) {
                lastSinglePaneBrowserPage = page
            }
        }
    }
    // "Same folder" means the folder the first pane shows when the second one comes into view,
    // such as on turning the phone, not the one it showed at launch. Once per session.
    var secondPaneFollowedFirst by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(secondPaneStart, dualPaneEnabled) {
        if (secondPaneStart != SecondPaneStart.SAME_FOLDER || secondPaneFollowedFirst) return@LaunchedEffect
        snapshotFlow {
            val page = coordinator.pagerState.settledPage
            page == SECONDARY_BROWSER_PAGE || (dualPaneEnabled && page == BROWSER_PAGE)
        }.first { it }
        secondPaneFollowedFirst = true
        primaryTabs.browserStatuses[primaryTabs.activeBrowserTabId]?.entry
            ?.takeIf { it !is BrowserEntry.Root }
            ?.let(secondaryTabs::requestBrowser)
    }
    LaunchedEffect(dualPaneEnabled) {
        if (dualPaneEnabled) {
            focusedBrowserPage = lastSinglePaneBrowserPage
            if (coordinator.pagerState.currentPage != HOME_PAGE) {
                coordinator.pagerState.scrollToPage(BROWSER_PAGE)
            }
        } else if (
            dualPaneBrowserWasVisible &&
            coordinator.pagerState.currentPage == BROWSER_PAGE
        ) {
            coordinator.pagerState.scrollToPage(focusedBrowserPage)
        }
    }
    val showBrowserPageRequests = backStackEntry.savedStateHandle
        .getStateFlow("showBrowserPage", false)
    LaunchedEffect(coordinator, showBrowserPageRequests) {
        coordinator.coordinate(showBrowserPageRequests)
    }

    Row(modifier = Modifier.fillMaxSize()) {
        if (adaptation.persistentNavigation) {
            MainNavigationRail(
                homeSelected = coordinator.pagerState.currentPage == HOME_PAGE,
                onShowHome = coordinator::showHome,
                onShowBrowser = coordinator::showPrimaryBrowser
            )
        }
        HorizontalPager(
            state = coordinator.pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            userScrollEnabled = !adaptation.persistentNavigation &&
                coordinator.pagerState.currentPage == HOME_PAGE,
            beyondViewportPageCount = 1,
            key = { page ->
                when (page) {
                    HOME_PAGE -> "home"
                    BROWSER_PAGE -> if (dualPaneEnabled) "browser-dual" else "browser-primary"
                    else -> "browser-secondary"
                }
            }
        ) { page ->
            // Pages next to the visible one stay composed; keep focus out of them, or focus arriving
            // in the window (a dialog closing from the keyboard) lands on Home and the pager scrolls there.
            Box(
                modifier = Modifier
                    .focusProperties {
                        onEnter = {
                            val visible = coordinator.pagerState.layoutInfo.visiblePagesInfo
                            if (visible.none { it.index == page }) cancelFocusChange()
                        }
                    }
                    .focusGroup()
            ) {
            when (page) {
            HOME_PAGE -> HomeRoute(
                appStartPage = appStartPage,
                onAppStartPageChange = onAppStartPageChange,
                onDestination = { destination ->
                    when (destination) {
                        HomeDestination.BrowseRoot -> {
                            primaryTabs.requestBrowser(
                                BrowserEntry.Root(restorePersistentLocation = true)
                            )
                            coordinator.showPrimaryBrowser()
                        }
                        is HomeDestination.BrowsePath -> {
                            primaryTabs.requestBrowser(
                                BrowserEntry.Path(
                                    path = destination.path,
                                    isRootStorageScope = destination.path.normalizedBrowserPath() == "/"
                                )
                            )
                            coordinator.showPrimaryBrowser()
                        }
                        is HomeDestination.BrowseCategory -> onHomeDestination(destination)
                        else -> onHomeDestination(destination)
                    }
                }
            )
            BROWSER_PAGE -> if (dualPaneEnabled) {
                val browserSpreadVisible = coordinator.pagerState.currentPage == BROWSER_PAGE
                Row(modifier = Modifier.fillMaxSize()) {
                    BrowserWorkspacePage(
                        browserPage = BROWSER_PAGE,
                        coordinator = primaryTabs,
                        isPageDisplayed = browserSpreadVisible,
                        isInputActive = browserSpreadVisible && focusedBrowserPage == BROWSER_PAGE,
                        hasPreviousRoute = hasPreviousRoute,
                        onPaneFocus = { focusedBrowserPage = BROWSER_PAGE },
                        onExitToHome = coordinator::showHome,
                        onExitToPreviousRoute = { tabId ->
                            if (tabId == PRIMARY_BROWSER_TAB_ID && hasPreviousRoute) {
                                onBrowserDestination(BrowserDestination.ExitToPreviousRoute)
                            } else {
                                coordinator.showHome()
                            }
                        },
                        onBrowserDestination = onBrowserDestination,
                        onShareBrowserFiles = onShareBrowserFiles,
                        appStartPage = appStartPage,
                        onAppStartPageChange = onAppStartPageChange,
                        tabsEnabled = tabsEnabled,
                        onTabsEnabledChange = browserTabsViewModel::setTabsEnabled,
                        storageVolumes = storageVolumes,
                        onFeedback = onFeedback,
                        sharedTopAppBarState = sharedBrowserTopAppBarState,
                        onWorkspaceSwipe = { direction ->
                            coordinator.showRelativeTo(BROWSER_PAGE, direction)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    if (separatingHingeWidth > 0.dp) {
                        Spacer(
                            modifier = Modifier
                                .width(separatingHingeWidth)
                                .fillMaxHeight()
                        )
                    } else {
                        VerticalDivider(modifier = Modifier.fillMaxHeight())
                    }
                    BrowserWorkspacePage(
                        browserPage = SECONDARY_BROWSER_PAGE,
                        coordinator = secondaryTabs,
                        isPageDisplayed = browserSpreadVisible,
                        isInputActive = browserSpreadVisible &&
                            focusedBrowserPage == SECONDARY_BROWSER_PAGE,
                        hasPreviousRoute = false,
                        onPaneFocus = { focusedBrowserPage = SECONDARY_BROWSER_PAGE },
                        onExitToHome = { focusedBrowserPage = BROWSER_PAGE },
                        onExitToPreviousRoute = { focusedBrowserPage = BROWSER_PAGE },
                        onBrowserDestination = onBrowserDestination,
                        onShareBrowserFiles = onShareBrowserFiles,
                        appStartPage = appStartPage,
                        onAppStartPageChange = onAppStartPageChange,
                        tabsEnabled = tabsEnabled,
                        onTabsEnabledChange = browserTabsViewModel::setTabsEnabled,
                        storageVolumes = storageVolumes,
                        onFeedback = onFeedback,
                        sharedTopAppBarState = sharedBrowserTopAppBarState,
                        onWorkspaceSwipe = { direction ->
                            coordinator.showRelativeTo(BROWSER_PAGE, direction)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            } else BrowserWorkspacePage(
                browserPage = BROWSER_PAGE,
                coordinator = primaryTabs,
                isPageDisplayed = coordinator.pagerState.currentPage == BROWSER_PAGE,
                isInputActive = coordinator.pagerState.currentPage == BROWSER_PAGE,
                hasPreviousRoute = hasPreviousRoute,
                onPaneFocus = {},
                onExitToHome = coordinator::showHome,
                onExitToPreviousRoute = { tabId ->
                    if (tabId == PRIMARY_BROWSER_TAB_ID && hasPreviousRoute) {
                        onBrowserDestination(BrowserDestination.ExitToPreviousRoute)
                    } else {
                        coordinator.showHome()
                    }
                },
                onBrowserDestination = onBrowserDestination,
                onShareBrowserFiles = onShareBrowserFiles,
                appStartPage = appStartPage,
                onAppStartPageChange = onAppStartPageChange,
                tabsEnabled = tabsEnabled,
                onTabsEnabledChange = browserTabsViewModel::setTabsEnabled,
                storageVolumes = storageVolumes,
                onFeedback = onFeedback,
                sharedTopAppBarState = sharedBrowserTopAppBarState,
                onWorkspaceSwipe = { direction ->
                    coordinator.showRelativeTo(BROWSER_PAGE, direction)
                }
            )
            SECONDARY_BROWSER_PAGE -> BrowserWorkspacePage(
                browserPage = SECONDARY_BROWSER_PAGE,
                coordinator = secondaryTabs,
                isPageDisplayed = coordinator.pagerState.currentPage == SECONDARY_BROWSER_PAGE,
                isInputActive = coordinator.pagerState.currentPage == SECONDARY_BROWSER_PAGE,
                hasPreviousRoute = false,
                onPaneFocus = {},
                onExitToHome = coordinator::showPrimaryBrowser,
                onExitToPreviousRoute = { coordinator.showPrimaryBrowser() },
                onBrowserDestination = onBrowserDestination,
                onShareBrowserFiles = onShareBrowserFiles,
                appStartPage = appStartPage,
                onAppStartPageChange = onAppStartPageChange,
                tabsEnabled = tabsEnabled,
                onTabsEnabledChange = browserTabsViewModel::setTabsEnabled,
                storageVolumes = storageVolumes,
                onFeedback = onFeedback,
                sharedTopAppBarState = sharedBrowserTopAppBarState,
                onWorkspaceSwipe = { direction ->
                    coordinator.showRelativeTo(SECONDARY_BROWSER_PAGE, direction)
                }
            )
            }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MainNavigationRail(
    homeSelected: Boolean,
    onShowHome: () -> Unit,
    onShowBrowser: () -> Unit
) {
    val railState = rememberWideNavigationRailState()
    val scope = rememberCoroutineScope()
    val expanded = railState.targetValue == WideNavigationRailValue.Expanded
    val toggleLabel = stringResource(
        if (expanded) R.string.navigation_rail_collapse else R.string.navigation_rail_expand
    )
    WideNavigationRail(
        state = railState,
        arrangement = Arrangement.Center,
        header = {
            IconButton(
                onClick = withTapHaptic { scope.launch { railState.toggle() } },
                shapes = IconButtonDefaults.shapes(),
                modifier = Modifier.padding(start = 24.dp)
            ) {
                Icon(
                    imageVector = if (expanded) Icons.AutoMirrored.Filled.MenuOpen else Icons.Default.Menu,
                    contentDescription = toggleLabel
                )
            }
        }
    ) {
        WideNavigationRailItem(
            railExpanded = expanded,
            selected = homeSelected,
            onClick = withTapHaptic(onShowHome),
            icon = {
                Icon(
                    imageVector = if (homeSelected) Icons.Filled.Home else Icons.Outlined.Home,
                    contentDescription = null
                )
            },
            label = { Text(stringResource(R.string.home_title)) }
        )
        WideNavigationRailItem(
            railExpanded = expanded,
            selected = !homeSelected,
            onClick = withTapHaptic(onShowBrowser),
            icon = {
                Icon(
                    imageVector = if (!homeSelected) Icons.Filled.Folder else Icons.Outlined.Folder,
                    contentDescription = null
                )
            },
            label = { Text(stringResource(R.string.browse_title)) }
        )
    }
}

internal data class MainWorkspaceAdaptation(
    val persistentNavigation: Boolean,
    val dualPane: Boolean
)

internal fun resolveMainWorkspaceAdaptation(
    isCompactWidth: Boolean,
    isMediumWidth: Boolean,
    isLandscape: Boolean,
    isTabletop: Boolean,
    hasSeparatingVerticalHinge: Boolean,
    landscapeDualPaneEnabled: Boolean
): MainWorkspaceAdaptation {
    val persistentNavigation = !isCompactWidth
    val isExpandedOrLarger = !isCompactWidth && !isMediumWidth
    val dualPane = !isTabletop && (
        hasSeparatingVerticalHinge ||
            isExpandedOrLarger ||
            (landscapeDualPaneEnabled && isLandscape)
        )
    return MainWorkspaceAdaptation(persistentNavigation, dualPane)
}

@Composable
private fun BrowserWorkspacePage(
    browserPage: Int,
    coordinator: BrowserTabsCoordinator,
    isPageDisplayed: Boolean,
    isInputActive: Boolean,
    hasPreviousRoute: Boolean,
    onPaneFocus: () -> Unit,
    onExitToHome: () -> Unit,
    onExitToPreviousRoute: (Int) -> Unit,
    onBrowserDestination: (BrowserDestination) -> Unit,
    onShareBrowserFiles: suspend (List<String>, List<FileModel>) -> Boolean,
    appStartPage: AppStartPage,
    onAppStartPageChange: (AppStartPage) -> Unit,
    tabsEnabled: Boolean,
    onTabsEnabledChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    storageVolumes: List<StorageVolume> = emptyList(),
    onFeedback: (ArcileFeedbackEvent) -> Unit,
    sharedTopAppBarState: TopAppBarState,
    onWorkspaceSwipe: (Int) -> Unit
) {
    val showTabLimitFeedback = {
        onFeedback(
            ArcileFeedbackEvent(
                message = UiText.PluralResource(
                    R.plurals.browser_tab_limit_reached,
                    MAX_BROWSER_TABS,
                    listOf(MAX_BROWSER_TABS)
                ),
                severity = ArcileFeedbackSeverity.Info
            )
        )
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(browserPage) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    if (event.changes.any { change -> change.pressed && !change.previousPressed }) {
                        onPaneFocus()
                    }
                }
            }
        }
    ) {
        coordinator.tabs.forEach { tab ->
            val isActiveTab = tab.id == coordinator.activeBrowserTabId
            if (isActiveTab || isPageDisplayed) key(tab.id) {
                BrowserRoute(
                    viewModelKey = browserViewModelKey(browserPage, tab.id),
                    entryRequest = coordinator.browserEntryRequests[tab.id],
                    isVisible = isActiveTab && isInputActive,
                    hasPreviousRoute = isActiveTab &&
                        tab.id == PRIMARY_BROWSER_TAB_ID &&
                        hasPreviousRoute,
                    onStatusChange = { coordinator.updateBrowserStatus(tab.id, it) },
                    onDestination = { destination ->
                        when (destination) {
                            BrowserDestination.ExitToHome -> onExitToHome()
                            BrowserDestination.ExitToPreviousRoute -> onExitToPreviousRoute(tab.id)
                            else -> onBrowserDestination(destination)
                        }
                    },
                    onShareSelected = onShareBrowserFiles,
                    appStartPage = appStartPage,
                    onAppStartPageChange = onAppStartPageChange,
                    onFeedback = onFeedback,
                    workspaceTabs = {
                        if (tabsEnabled) {
                            val fallbackTitle = stringResource(R.string.browse_title)
                            val rootStorageTitle = stringResource(R.string.root_storage)
                            val restoredTitles = coordinator.browserEntryRequests.mapValues { (_, request) ->
                                browserEntryTabTitle(request.entry, fallbackTitle, rootStorageTitle)
                            }
                            BrowserTabsRow(
                                tabs = coordinator.tabs,
                                activeTabId = coordinator.activeBrowserTabId,
                                titles = restoredTitles + coordinator.browserStatuses.mapValues { it.value.title },
                                isRouteVisible = isInputActive,
                                onSelectTab = coordinator::showTab,
                                onNewTab = {
                                    if (!coordinator.addTab()) showTabLimitFeedback()
                                },
                                onNewTabInternal = {
                                    if (!coordinator.addTab(BrowserEntry.PrimaryStorage)) showTabLimitFeedback()
                                },
                                onNewTabStorageVolume = { volume ->
                                    if (!coordinator.addTab(BrowserEntry.Path(volume.path, isRootStorageScope = false))) showTabLimitFeedback()
                                },
                                storageVolumes = storageVolumes,
                                onSetPinned = coordinator::setTabPinned,
                                onDuplicate = { tabId ->
                                    if (!coordinator.duplicateTab(tabId)) showTabLimitFeedback()
                                },
                                onMoveLeft = { tabId -> coordinator.moveTab(tabId, offset = -1) },
                                onMoveRight = { tabId -> coordinator.moveTab(tabId, offset = 1) },
                                onCloseOthers = coordinator::closeOtherTabs,
                                onClose = coordinator::closeTab
                            )
                        }
                    },
                    workspaceOptions = BrowserWorkspaceOptions(
                        isOnScreen = isActiveTab && isPageDisplayed,
                        tabsEnabled = tabsEnabled,
                        onTabsEnabledChange = onTabsEnabledChange,
                        sharedTopAppBarState = sharedTopAppBarState,
                        onContentSwipe = { direction ->
                            if (!tabsEnabled || !coordinator.showAdjacentTab(direction)) {
                                onWorkspaceSwipe(direction)
                            }
                        },
                        onAppBarSwipe = onWorkspaceSwipe
                    ),
                    renderContent = isActiveTab
                )
            }
        }
    }
}

/** Where the second pane starts when it has no saved location. A missing folder falls back to Internal Storage. */
internal fun secondPaneEntry(start: SecondPaneStart, folder: String?): BrowserEntry = when (start) {
    SecondPaneStart.INTERNAL_STORAGE -> BrowserEntry.PrimaryStorage
    SecondPaneStart.SAME_FOLDER -> BrowserEntry.Root(restorePersistentLocation = true)
    SecondPaneStart.FOLDER -> folder?.takeIf(String::isNotBlank)?.let { BrowserEntry.Path(path = it) }
        ?: BrowserEntry.PrimaryStorage
}

internal fun browserEntryTabTitle(
    entry: BrowserEntry,
    fallback: String,
    rootStorageTitle: String = fallback
): String = when (entry) {
    BrowserEntry.PrimaryStorage,
    is BrowserEntry.Root -> fallback
    is BrowserEntry.Path -> when {
        entry.isRootStorageScope && entry.path.normalizedBrowserPath() == "/" -> rootStorageTitle
        else -> storagePathName(entry.path).ifBlank { fallback }
    }
    is BrowserEntry.Category -> entry.name
    is BrowserEntry.Archive -> storagePathName(entry.path)
}

internal fun isGalleryCategory(categoryName: String): Boolean =
    FileCategories.Images.matches(categoryName) ||
        FileCategories.Videos.matches(categoryName)

internal fun isAudioCategory(categoryName: String): Boolean =
    FileCategories.Audio.matches(categoryName)

internal fun isDocumentCategory(categoryName: String): Boolean =
    FileCategories.Documents.matches(categoryName)

internal fun isApkCategory(categoryName: String): Boolean =
    FileCategories.APKs.matches(categoryName)

internal fun AppRoutes.Main.initialBrowserEntry(requestId: Long): BrowserEntryRequest? {
    if (initialPage != BROWSER_PAGE) return null
    val requestedArchivePath = archivePath
    val requestedPath = path
    val requestedCategory = category
    val entry = when {
        !requestedArchivePath.isNullOrEmpty() -> BrowserEntry.Archive(
            path = requestedArchivePath,
            seedHistory = seedInitialPathHistory
        )
        !requestedPath.isNullOrEmpty() -> BrowserEntry.Path(
            path = requestedPath,
            seedInitialPathHistory = seedInitialPathHistory,
            isRootStorageScope = requestedPath.normalizedBrowserPath() == "/"
        )
        !requestedCategory.isNullOrEmpty() -> BrowserEntry.Category(requestedCategory, volumeId)
        else -> BrowserEntry.Root(restorePersistentLocation)
    }
    return BrowserEntryRequest(
        id = requestId,
        entry = entry,
        focusPath = focusPath
    )
}

private fun String.normalizedBrowserPath(): String =
    replace('\\', '/').let { normalized ->
        if (normalized == "/") normalized else normalized.trimEnd('/')
    }
