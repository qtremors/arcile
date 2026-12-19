package dev.qtremors.arcile.feature.settings.ui

import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.SaveAlt
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.unit.Dp
import dev.qtremors.arcile.core.ui.ArcileAdaptiveContainer
import dev.qtremors.arcile.core.ui.ListPaneWidth
import dev.qtremors.arcile.core.ui.isExpandedLayoutWidth
import dev.qtremors.arcile.core.ui.ReadableLazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import dev.qtremors.arcile.core.ui.ArcileLargeTopAppBar
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import dev.qtremors.arcile.core.ui.SearchTopBar
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.ui.ArcileScreenScaffold
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.arcileTopAppBarNestedScroll
import dev.qtremors.arcile.core.ui.arcileTopAppBarScrollBehavior
import dev.qtremors.arcile.core.ui.theme.expressiveSegmentedShapes
import dev.qtremors.arcile.core.ui.theme.spacing
import dev.qtremors.arcile.core.ui.withTapHaptic
import androidx.compose.material3.IconButtonDefaults

internal enum class SettingsPage(val title: Int) {
    APPEARANCE(R.string.section_appearance),
    BROWSING(R.string.section_browsing),
    FILE_OPENING(R.string.settings_file_opening_title),
    PRIVACY(R.string.section_activity_privacy),
    STORAGE(R.string.section_storage),
    BACKUP(R.string.section_setup)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SettingsScreen(
    pluginExtensions: Set<String>,
    state: SettingsScreenState,
    navigationActions: SettingsNavigationActions,
    preferenceActions: SettingsPreferenceActions,
    backupActions: SettingsBackupActions,
    storageActions: SettingsStorageActions
) {
    var pageName by rememberSaveable { mutableStateOf<String?>(null) }
    val page = SettingsPage.entries.firstOrNull { it.name == pageName }
    // The setting a search result opened the page on; opening a page any other way clears it.
    var highlight by rememberSaveable { mutableStateOf<String?>(null) }
    val openPage: (SettingsPage) -> Unit = {
        highlight = null
        pageName = it.name
    }
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val searchItems = rememberSettingsSearchItems()
    val results = remember(query, searchItems) { searchSettings(query, searchItems) }
    val closeSearch = {
        searching = false
        query = ""
    }
    val keyboard = LocalSoftwareKeyboardController.current
    val openResult: (SettingsSearchTarget) -> Unit = { target ->
        keyboard?.hide()
        when (target) {
            is SettingsSearchTarget.Setting -> {
                highlight = target.anchor
                pageName = target.page.name
            }
            SettingsSearchTarget.Plugins -> navigationActions.navigateToPlugins()
            SettingsSearchTarget.About -> navigationActions.navigateToAbout()
        }
    }
    val search = SettingsSearchBar(
        active = searching,
        query = query,
        onQueryChange = { query = it },
        onOpen = { searching = true },
        onClose = closeSearch
    )
    val homeItems: LazyListScope.(SettingsPage?) -> Unit = { selected ->
        if (searching && query.isNotBlank()) {
            settingsSearchResults(results, openResult)
        } else {
            settingsHomeItems(
                state = state,
                pluginExtensions = pluginExtensions,
                navigationActions = navigationActions,
                preferenceActions = preferenceActions,
                selectedPage = selected,
                onOpenPage = openPage
            )
        }
    }

    ArcileAdaptiveContainer { containerWidth ->
        if (isExpandedLayoutWidth(containerWidth)) {
            val detailPage = page ?: SettingsPage.APPEARANCE
            Row(modifier = Modifier.fillMaxSize()) {
                BackHandler(enabled = searching, onBack = closeSearch)
                SettingsPane(
                    title = stringResource(R.string.settings_title),
                    onBack = navigationActions.navigateBack,
                    itemSpacing = 16.dp,
                    search = search,
                    modifier = Modifier.width(ListPaneWidth)
                ) {
                    homeItems(detailPage)
                }
                key(detailPage) {
                    SettingsPane(
                        title = stringResource(detailPage.title),
                        onBack = null,
                        itemSpacing = 24.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        item {
                            SettingsPageContent(
                                highlight = highlight,
                                page = detailPage,
                                state = state,
                                pluginExtensions = pluginExtensions,
                                preferenceActions = preferenceActions,
                                backupActions = backupActions,
                                storageActions = storageActions
                            )
                        }
                    }
                }
            }
        } else {
            // A page opened from search goes back to the results; the results back to Settings.
            BackHandler(enabled = page != null) { pageName = null }
            BackHandler(enabled = page == null && searching, onBack = closeSearch)
            key(page) {
                SettingsPane(
                    title = stringResource(page?.title ?: R.string.settings_title),
                    onBack = {
                        if (page == null) navigationActions.navigateBack() else pageName = null
                    },
                    itemSpacing = if (page == null) 16.dp else 24.dp,
                    search = search.takeIf { page == null }
                ) {
                    if (page == null) {
                        homeItems(null)
                    } else {
                        item {
                            SettingsPageContent(
                                highlight = highlight,
                                page = page,
                                state = state,
                                pluginExtensions = pluginExtensions,
                                preferenceActions = preferenceActions,
                                backupActions = backupActions,
                                storageActions = storageActions
                            )
                        }
                    }
                }
            }
        }
    }
}

/** One settings column: a large top bar that collapses on scroll over a centered list. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SettingsPane(
    title: String,
    onBack: (() -> Unit)?,
    itemSpacing: Dp,
    modifier: Modifier = Modifier,
    search: SettingsSearchBar? = null,
    content: LazyListScope.() -> Unit
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    ArcileScreenScaffold(
        modifier = modifier.arcileTopAppBarNestedScroll(scrollBehavior),
        topBar = {
            if (search?.active == true) {
                SearchTopBar(
                    query = search.query,
                    onQueryChange = search.onQueryChange,
                    onClose = search.onClose,
                    placeholder = stringResource(R.string.settings_search)
                )
            } else ArcileLargeTopAppBar(
                title = {
                    Text(
                        title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                scrollBehavior = arcileTopAppBarScrollBehavior(scrollBehavior),
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = withTapHaptic(onBack), shapes = IconButtonDefaults.shapes()) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.back)
                            )
                        }
                    }
                },
                actions = {
                    if (search != null) {
                        IconButton(
                            onClick = withTapHaptic(search.onOpen),
                            shapes = IconButtonDefaults.shapes(),
                            modifier = Modifier.testTag("settings_search_button")
                        ) {
                            Icon(Icons.Default.Search, contentDescription = stringResource(R.string.settings_search))
                        }
                    }
                }
            )
        }
    ) { padding ->
        ReadableLazyColumn(
            modifier = Modifier.padding(top = padding.calculateTopPadding()),
            minHorizontalPadding = 16.dp,
            topPadding = 16.dp,
            bottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
                MaterialTheme.spacing.screenGutter,
            verticalArrangement = Arrangement.spacedBy(itemSpacing),
            content = content
        )
    }
}

private fun LazyListScope.settingsHomeItems(
    state: SettingsScreenState,
    pluginExtensions: Set<String>,
    navigationActions: SettingsNavigationActions,
    preferenceActions: SettingsPreferenceActions,
    selectedPage: SettingsPage?,
    onOpenPage: (SettingsPage) -> Unit
) {
    item {
        SettingsDestinationGroup {
            SettingsDestinationRow(
                title = stringResource(R.string.section_appearance),
                description = stringResource(R.string.settings_appearance_summary),
                icon = Icons.Default.Palette,
                index = 0,
                count = 3,
                selected = selectedPage == SettingsPage.APPEARANCE,
                onClick = { onOpenPage(SettingsPage.APPEARANCE) }
            )
            SettingsDestinationRow(
                title = stringResource(R.string.section_browsing),
                description = stringResource(R.string.settings_browsing_summary),
                icon = Icons.Default.FolderOpen,
                index = 1,
                count = 3,
                selected = selectedPage == SettingsPage.BROWSING,
                onClick = { onOpenPage(SettingsPage.BROWSING) }
            )
            SettingsDestinationRow(
                title = stringResource(R.string.settings_file_opening_title),
                description = stringResource(R.string.settings_file_opening_summary),
                icon = Icons.AutoMirrored.Filled.OpenInNew,
                index = 2,
                count = 3,
                selected = selectedPage == SettingsPage.FILE_OPENING,
                onClick = { onOpenPage(SettingsPage.FILE_OPENING) }
            )
        }
    }
    item {
        SettingsDestinationGroup {
            SettingsDestinationRow(
                title = stringResource(R.string.section_activity_privacy),
                description = stringResource(R.string.settings_privacy_summary),
                icon = Icons.Default.History,
                index = 0,
                count = 3,
                selected = selectedPage == SettingsPage.PRIVACY,
                onClick = { onOpenPage(SettingsPage.PRIVACY) }
            )
            SettingsDestinationRow(
                title = stringResource(R.string.section_storage),
                description = stringResource(R.string.settings_storage_summary),
                icon = Icons.Default.Storage,
                index = 1,
                count = 3,
                selected = selectedPage == SettingsPage.STORAGE,
                onClick = { onOpenPage(SettingsPage.STORAGE) }
            )
            SettingsDestinationRow(
                title = stringResource(R.string.section_setup),
                description = stringResource(R.string.settings_backup_summary),
                icon = Icons.Default.SaveAlt,
                index = 2,
                count = 3,
                selected = selectedPage == SettingsPage.BACKUP,
                onClick = { onOpenPage(SettingsPage.BACKUP) }
            )
        }
    }
    item {
        SettingsDestinationGroup {
            SettingsDestinationRow(
                title = stringResource(R.string.plugins_title),
                description = stringResource(R.string.plugins_settings_description),
                icon = Icons.Default.Extension,
                index = 0,
                count = 2,
                onClick = navigationActions.navigateToPlugins
            )
            SettingsDestinationRow(
                title = stringResource(R.string.about_headline),
                description = stringResource(R.string.about_description),
                icon = Icons.Default.Info,
                index = 1,
                count = 2,
                onClick = navigationActions.navigateToAbout
            )
        }
    }
}

/** The search field's state, handed to the pane that shows Settings' page list. */
internal class SettingsSearchBar(
    val active: Boolean,
    val query: String,
    val onQueryChange: (String) -> Unit,
    val onOpen: () -> Unit,
    val onClose: () -> Unit
)

@Composable
private fun SettingsPageContent(
    highlight: String?,
    page: SettingsPage,
    state: SettingsScreenState,
    pluginExtensions: Set<String>,
    preferenceActions: SettingsPreferenceActions,
    backupActions: SettingsBackupActions,
    storageActions: SettingsStorageActions
) = CompositionLocalProvider(LocalSettingsHighlight provides highlight) {
    when (page) {
        SettingsPage.APPEARANCE -> SettingsAppearanceSection(
            theme = state.theme,
            preferences = state.preferences,
            actions = preferenceActions,
            showHeading = false
        )
        SettingsPage.BROWSING -> SettingsBrowsingSection(
            theme = state.theme,
            preferences = state.preferences,
            actions = preferenceActions,
            showHeading = false
        )
        SettingsPage.FILE_OPENING -> SettingsFileOpeningPage(
            behaviors = state.preferences.fileOpenBehaviors,
            pluginExtensions = pluginExtensions,
            onBehaviorChange = preferenceActions.fileOpenBehaviorChange,
            onBehaviorRemove = preferenceActions.fileOpenBehaviorRemove
        )
        SettingsPage.PRIVACY -> SettingsActivityPrivacySection(
            recordingEnabled = state.preferences.activityRecordingEnabled,
            onRecordingChange = preferenceActions.activityRecordingChange,
            showHeading = false
        )
        SettingsPage.STORAGE -> SettingsStorageSection(
            volumes = state.storageVolumes,
            cache = state.externalCache,
            onSetVolumeClassification = storageActions.setVolumeClassification,
            onResetVolumeClassification = storageActions.resetVolumeClassification,
            onClearExternalCache = storageActions.clearExternalCache,
            showHeading = false
        )
        SettingsPage.BACKUP -> SettingsBackupSection(
            state = state.backup,
            onExport = backupActions.requestExport,
            onRestore = backupActions.requestRestore,
            showHeading = false
        )
    }
}

@Composable
private fun SettingsDestinationGroup(content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
        content()
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SettingsDestinationRow(
    title: String,
    description: String,
    icon: ImageVector,
    index: Int,
    count: Int,
    selected: Boolean = false,
    onClick: () -> Unit
) {
    SettingsNavigationRow(
        title = title,
        description = description,
        icon = icon,
        index = index,
        count = count,
        selected = selected,
        onClick = onClick
    )
}

/** A row that opens another page or sheet: tinted icon badge, title, summary and a chevron. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SettingsNavigationRow(
    title: String,
    description: String,
    icon: ImageVector,
    index: Int,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false
) {
    SegmentedListItem(
        selected = selected,
        onClick = withTapHaptic(onClick),
        shapes = expressiveSegmentedShapes(index = index, count = count),
        content = { Text(title) },
        supportingContent = { Text(description) },
        leadingContent = {
            Box(Modifier.fillMaxHeight(), contentAlignment = Alignment.Center) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
                    }
                }
            }
        },
        trailingContent = {
            Box(Modifier.fillMaxHeight(), contentAlignment = Alignment.Center) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer
        ),
        modifier = modifier.height(IntrinsicSize.Min)
    )
}
