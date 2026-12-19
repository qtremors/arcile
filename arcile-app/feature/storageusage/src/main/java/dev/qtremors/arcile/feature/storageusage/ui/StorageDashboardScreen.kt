package dev.qtremors.arcile.feature.storageusage.ui

import dev.qtremors.arcile.core.ui.TopBarActionGroup
import dev.qtremors.arcile.core.ui.ArcileDropdownMenu
import dev.qtremors.arcile.core.ui.ArcileDropdownMenuItem
import dev.qtremors.arcile.core.ui.ArcilePagerTabRow
import dev.qtremors.arcile.core.ui.TopBarOverflowButton
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.automirrored.filled.LabelOff
import dev.qtremors.arcile.core.ui.ToolbarAction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import dev.qtremors.arcile.core.ui.ArcileLargeTopAppBar
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.activity.compose.BackHandler
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import dev.qtremors.arcile.core.ui.theme.ArcileMotion
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.presentation.formatFileSize
import dev.qtremors.arcile.core.storage.domain.CategoryStorage
import dev.qtremors.arcile.core.storage.domain.RootStorageUsage
import dev.qtremors.arcile.core.storage.domain.StorageUsageNode
import dev.qtremors.arcile.core.storage.domain.StorageVolume
import dev.qtremors.arcile.core.storage.domain.isIndexed
import dev.qtremors.arcile.core.ui.EmptyState
import dev.qtremors.arcile.core.ui.EmptyStateVariant
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.arcileTopAppBarNestedScroll
import dev.qtremors.arcile.core.ui.arcileTopAppBarScrollBehavior
import dev.qtremors.arcile.core.ui.storage.MultiColorStorageBar
import dev.qtremors.arcile.core.ui.theme.LocalCategoryColors
import dev.qtremors.arcile.core.ui.theme.expressiveSegmentedShapes
import dev.qtremors.arcile.core.ui.theme.getCategoryColor
import dev.qtremors.arcile.core.ui.theme.spacing
import dev.qtremors.arcile.core.ui.theme.titleLargeBold
import dev.qtremors.arcile.core.ui.theme.titleMediumBold
import dev.qtremors.arcile.core.ui.theme.titleSmallSemiBold
import dev.qtremors.arcile.core.ui.withTapHaptic
import dev.qtremors.arcile.feature.storageusage.StorageOverviewState
import dev.qtremors.arcile.feature.storageusage.StorageUsageUiState
import kotlinx.coroutines.delay
import dev.qtremors.arcile.core.ui.ReadableLazyColumn

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun StorageDashboardScreen(
    state: StorageOverviewState,
    usageState: StorageUsageUiState,
    selectedVolumeId: String? = null,
    explicitScope: Boolean = false,
    onNavigateBack: () -> Unit,
    onCategoryClick: (String, String?) -> Unit,
    onOpenPath: (String) -> Unit,
    onOpenFile: (String) -> Unit,
    onOpenTrash: () -> Unit,
    onLoadUsage: (String?) -> Unit,
    onSelectUsageNode: (StorageUsageNode) -> Unit,
    onDrillIntoUsageNode: (StorageUsageNode) -> Unit,
    onUsageBreadcrumbClick: (Int) -> Unit,
    onResetUsageOverview: () -> Unit,
    onRefreshUsage: () -> Unit,
    showSegmentLabels: Boolean = true,
    onShowSegmentLabelsChange: (Boolean) -> Unit = {}
) {

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val allVolumes = state.allStorageVolumes
    val selectedVolume = selectedVolumeId?.let { requestedId ->
        allVolumes.firstOrNull { it.id == requestedId }
    }
    val isTemporarySelection = selectedVolume != null && !selectedVolume.kind.isIndexed
    val indexedVolumes = state.indexedVolumes
    val singleIndexedVolumeId = indexedVolumes.singleOrNull()?.id
    val volumes = if (selectedVolumeId != null) {
        if (isTemporarySelection) emptyList() else state.storageInfo?.volumes?.filter { it.id == selectedVolumeId }.orEmpty()
    } else {
        indexedVolumes
    }
    val categoryStorages = if (selectedVolumeId != null) {
        if (isTemporarySelection) {
            emptyList()
        } else {
            state.categoryStoragesByVolume[selectedVolumeId]
                ?: if (selectedVolumeId == singleIndexedVolumeId) state.sortedCategoryStorages else emptyList()
        }
    } else {
        state.sortedCategoryStorages
    }
    val totalBytes = volumes.sumOf { it.totalBytes }
    val freeBytes = volumes.sumOf { it.freeBytes }
    val trashBytes = if (selectedVolumeId != null) {
        state.trashStorageUsage.byVolumeId[selectedVolumeId]
            ?: if (selectedVolumeId == singleIndexedVolumeId) state.trashStorageUsage.totalBytes else 0L
    } else {
        state.trashStorageUsage.totalBytes
    }
    val hasTemporaryMountedVolumes = state.allStorageVolumes.any { !it.kind.isIndexed }
    val rootStorageUsage = state.storageInfo?.rootStorageUsage.takeIf { selectedVolumeId == null }

    val categoryColors = LocalCategoryColors.current
    val unassignedColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)

    var showLoading by remember { mutableStateOf(false) }
    // Summary and Usage Map side by side: tap a tab or swipe between them.
    val pagerState = rememberPagerState { 2 }
    // The page being headed for, so the bar's actions follow a tap at once. Read only where it's
    // used: read here, a switch would rebuild the whole screen, map included, mid-slide.
    val isMapShown: () -> Boolean = { explicitScope || pagerState.targetPage == 1 }
    val currentOnLoadUsage by rememberUpdatedState(onLoadUsage)

    LaunchedEffect(state.isLoading, state.isCalculatingStorage) {
        if (state.isLoading || state.isCalculatingStorage) {
            delay(150)
            showLoading = true
        } else {
            showLoading = false
        }
    }
    LaunchedEffect(pagerState, selectedVolumeId, explicitScope) {
        snapshotFlow { isMapShown() }.collect { shown ->
            if (shown) currentOnLoadUsage(selectedVolumeId)
        }
    }

    val displayCategories = categoryStorages
        .map { cat ->
            val icon = when (cat.name) {
                "Images" -> Icons.Default.Image
                "Videos" -> Icons.Default.VideoFile
                "Audio" -> Icons.Default.AudioFile
                "Docs" -> Icons.Default.Description
                "Archives" -> Icons.Default.FolderZip
                "APKs" -> Icons.Default.Android
                else -> Icons.Default.Description
            }
            val color = getCategoryColor(cat.name, categoryColors, unassignedColor)
            Triple(cat, icon, color)
        }

    Scaffold(
        modifier = Modifier.arcileTopAppBarNestedScroll(scrollBehavior),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ArcileLargeTopAppBar(
                title = { Text(stringResource(R.string.storage_dashboard_title)) },
                navigationIcon = {
                    IconButton(
                        onClick = withTapHaptic(onNavigateBack),
                        shapes = IconButtonDefaults.shapes()
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    // The map's actions stay built and fade with the page: adding and removing
                    // them on every switch cost a dropped frame. Hidden, they do nothing and
                    // aren't announced.
                    val mapShown = isMapShown()
                    val actionsAlpha by animateFloatAsState(
                        targetValue = if (mapShown) 1f else 0f,
                        animationSpec = ArcileMotion.spring(stiffness = Spring.StiffnessMediumLow),
                        label = "dashboardActionsAlpha"
                    )
                    var showMenu by remember { mutableStateOf(false) }
                    LaunchedEffect(mapShown) { if (!mapShown) showMenu = false }
                    TopBarActionGroup(
                        modifier = Modifier
                            .graphicsLayer { alpha = actionsAlpha }
                            .then(if (mapShown) Modifier else Modifier.clearAndSetSemantics {}),
                        actions = listOf(
                            ToolbarAction(
                                icon = Icons.Default.Refresh,
                                contentDescription = stringResource(R.string.refresh),
                                onClick = { if (isMapShown()) onRefreshUsage() }
                            )
                        ),
                        trailing = {
                            Box {
                                TopBarOverflowButton(
                                    checked = showMenu,
                                    onCheckedChange = { if (isMapShown()) showMenu = it }
                                )
                                ArcileDropdownMenu(
                                    expanded = showMenu,
                                    onDismissRequest = { showMenu = false },
                                    items = listOf {
                                        ArcileDropdownMenuItem(
                                            text = stringResource(R.string.storage_usage_map_show_labels),
                                            isSelected = showSegmentLabels,
                                            leadingIcon = {
                                                Icon(
                                                    if (showSegmentLabels) Icons.AutoMirrored.Filled.Label
                                                    else Icons.AutoMirrored.Filled.LabelOff,
                                                    contentDescription = null
                                                )
                                            },
                                            onClick = {
                                                showMenu = false
                                                onShowSegmentLabelsChange(!showSegmentLabels)
                                            }
                                        )
                                    }
                                )
                            }
                        }
                    )
                },
                scrollBehavior = arcileTopAppBarScrollBehavior(scrollBehavior)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding())
        ) {
            val summaryPage: @Composable () -> Unit = {
                Box(modifier = Modifier.fillMaxSize()) {
                    StorageSummaryTab(
                        state = state,
                        selectedVolume = selectedVolume,
                        selectedVolumeId = selectedVolumeId,
                        isTemporarySelection = isTemporarySelection,
                        hasTemporaryMountedVolumes = hasTemporaryMountedVolumes,
                        volumes = volumes,
                        categoryStorages = categoryStorages,
                        displayCategories = displayCategories,
                        totalBytes = totalBytes,
                        freeBytes = freeBytes,
                        trashBytes = trashBytes,
                        rootStorageUsage = rootStorageUsage,
                        singleIndexedVolumeId = singleIndexedVolumeId,
                        unassignedColor = unassignedColor,
                        onCategoryClick = onCategoryClick,
                        onOpenTrash = onOpenTrash,
                        onOpenRootStorage = { onOpenPath("/") }
                    )

                    if (showLoading && volumes.isEmpty() && categoryStorages.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            LoadingIndicator()
                        }
                    }
                }
            }
            val usageMapPage: @Composable () -> Unit = {
                // Back climbs out of an opened folder before it leaves the dashboard, like Browse.
                val crumbs = usageState.breadcrumbs.size
                ScopedBackHandler(enabled = { crumbs > 1 && isMapShown() }) {
                    if (crumbs == 2) onResetUsageOverview() else onUsageBreadcrumbClick(crumbs - 2)
                }
                StorageUsageMap(
                    state = usageState,
                    onSelectNode = onSelectUsageNode,
                    onDrillInto = onDrillIntoUsageNode,
                    onBreadcrumbClick = onUsageBreadcrumbClick,
                    onResetToOverview = onResetUsageOverview,
                    onOpenPath = onOpenPath,
                    onOpenFile = onOpenFile,
                    onRefresh = onRefreshUsage,
                    showSegmentLabels = showSegmentLabels,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 12.dp)
                )
            }

            if (explicitScope) {
                Box(modifier = Modifier.weight(1f)) { usageMapPage() }
            } else {
                ArcilePagerTabRow(
                    pagerState = pagerState,
                    titles = listOf(
                        stringResource(R.string.storage_dashboard_summary_tab),
                        stringResource(R.string.storage_dashboard_usage_map_tab)
                    )
                )
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.weight(1f),
                    // Both pages stay built, so a switch only moves them: building the map mid-way
                    // would cost the frames the spring is drawn in.
                    beyondViewportPageCount = 1,
                    verticalAlignment = Alignment.Top
                ) { page ->
                    if (page == 0) summaryPage() else usageMapPage()
                }
            }
        }
    }
}

/** [BackHandler] whose condition is read in its own scope, so a change rebuilds nothing else. */
@Composable
private fun ScopedBackHandler(enabled: () -> Boolean, onBack: () -> Unit) {
    BackHandler(enabled = enabled(), onBack = onBack)
}

@Composable
private fun StorageSummaryTab(
    state: StorageOverviewState,
    selectedVolume: StorageVolume?,
    selectedVolumeId: String?,
    isTemporarySelection: Boolean,
    hasTemporaryMountedVolumes: Boolean,
    volumes: List<StorageVolume>,
    categoryStorages: List<CategoryStorage>,
    displayCategories: List<Triple<CategoryStorage, ImageVector, Color>>,
    totalBytes: Long,
    freeBytes: Long,
    trashBytes: Long,
    rootStorageUsage: RootStorageUsage?,
    singleIndexedVolumeId: String?,
    unassignedColor: Color,
    onCategoryClick: (String, String?) -> Unit,
    onOpenTrash: () -> Unit,
    onOpenRootStorage: () -> Unit
) {
    ReadableLazyColumn(
        minHorizontalPadding = 0.dp,
        topPadding = 8.dp,
        bottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + MaterialTheme.spacing.screenGutter,
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
    ) {
        if (isTemporarySelection && selectedVolume != null) {
            item { TemporaryDashboardUnavailableCard(selectedVolume) }
        }

        if (selectedVolumeId == null && hasTemporaryMountedVolumes) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = stringResource(R.string.temp_storage_notice),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }

        if (volumes.isEmpty() && rootStorageUsage == null && !state.isLoading && !state.isCalculatingStorage) {
            item {
                EmptyState(
                    variant = EmptyStateVariant.StorageAccess,
                    title = stringResource(R.string.insights_unavailable),
                    description = stringResource(R.string.no_indexed_volumes),
                    modifier = Modifier.fillParentMaxSize()
                )
            }
        } else {
            val summaryCount = volumes.size + if (rootStorageUsage != null) 1 else 0
            itemsIndexed(volumes) { index, volume ->
                val used = volume.totalBytes - volume.freeBytes
                val volumeCategoryBreakdown = state.categoryStoragesByVolume[volume.id]
                    ?: if (volume.id == singleIndexedVolumeId) state.categoryStorages else null
                val isVolumeBreakdownReady = volumeCategoryBreakdown != null
                val volumeTrashBytes = if (isVolumeBreakdownReady) {
                    state.trashStorageUsage.byVolumeId[volume.id]
                        ?: if (volume.id == singleIndexedVolumeId) state.trashStorageUsage.totalBytes else 0L
                } else {
                    0L
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = expressiveSegmentedShapes(index, summaryCount).shape,
                    color = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = volume.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        val context = LocalContext.current
                        Text(
                            text = stringResource(R.string.used_of, formatFileSize(context, used), formatFileSize(context, volume.totalBytes)),
                            style = MaterialTheme.typography.titleLargeBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        if (volume.totalBytes > 0) {
                            MultiColorStorageBar(
                                totalBytes = volume.totalBytes,
                                freeBytes = volume.freeBytes,
                                categoryStorages = volumeCategoryBreakdown.orEmpty(),
                                trashBytes = volumeTrashBytes,
                                isCalculating = state.isCalculatingStorage || !isVolumeBreakdownReady
                            )
                        }
                    }
                }
            }

            rootStorageUsage?.let { usage ->
                item {
                    RootStorageSummary(
                        usage = usage,
                        index = summaryCount - 1,
                        count = summaryCount,
                        onClick = onOpenRootStorage
                    )
                }
            }

            val visibleCategories = displayCategories.filter { (cat, _, _) ->
                cat.sizeBytes > 0 || totalBytes == 0L
            }
            val categorizedBytes = categoryStorages.sumOf { it.sizeBytes }
            val actualUsedBytes = totalBytes - freeBytes
            val otherUsedBytes = (actualUsedBytes - categorizedBytes - trashBytes).coerceAtLeast(0)
            val categoryRowCount = visibleCategories.size

            if (categoryRowCount > 0) {
                item {
                    StorageSectionHeader(stringResource(R.string.categories_title))
                }
            }

            itemsIndexed(visibleCategories) { index, (cat, icon, color) ->
                StorageUsageTile(
                    name = cat.name,
                    sizeBytes = cat.sizeBytes,
                    totalBytes = totalBytes,
                    icon = icon,
                    color = color,
                    index = index,
                    count = categoryRowCount,
                    modifier = Modifier.padding(horizontal = 16.dp),
                    onClick = { onCategoryClick(cat.name, selectedVolumeId) }
                )
            }

            // What no category holds, after the categories it would otherwise sit between.
            val otherRowCount = (if (trashBytes > 0) 1 else 0) + (if (otherUsedBytes > 0) 1 else 0)
            if (otherRowCount > 0) {
                item {
                    StorageSectionHeader(stringResource(R.string.storage_other_title))
                }
            }
            if (trashBytes > 0) {
                item {
                    StorageUsageTile(
                        name = stringResource(R.string.trash_bin),
                        sizeBytes = trashBytes,
                        totalBytes = totalBytes,
                        icon = Icons.Default.Delete,
                        color = MaterialTheme.colorScheme.error,
                        index = 0,
                        count = otherRowCount,
                        modifier = Modifier.padding(horizontal = 16.dp),
                        onClick = onOpenTrash
                    )
                }
            }
            if (otherUsedBytes > 0) {
                item {
                    StorageUsageTile(
                        name = stringResource(R.string.other_files_system),
                        sizeBytes = otherUsedBytes,
                        totalBytes = totalBytes,
                        // Not the APKs icon: this is space Arcile can't see into.
                        icon = Icons.Default.Lock,
                        color = unassignedColor,
                        index = otherRowCount - 1,
                        count = otherRowCount,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StorageSectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMediumBold,
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 6.dp)
    )
}

@Composable
private fun RootStorageSummary(
    usage: RootStorageUsage,
    index: Int,
    count: Int,
    onClick: () -> Unit
) {
    Surface(
        onClick = withTapHaptic(onClick),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = expressiveSegmentedShapes(index, count).shape,
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.AccountTree,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = stringResource(R.string.root_storage),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            val context = LocalContext.current
            Text(
                text = stringResource(
                    R.string.used_of,
                    formatFileSize(context, usage.usedBytes),
                    formatFileSize(context, usage.totalBytes)
                ),
                style = MaterialTheme.typography.titleLargeBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(12.dp))
            MultiColorStorageBar(
                totalBytes = usage.totalBytes,
                freeBytes = usage.freeBytes,
                categoryStorages = emptyList()
            )
        }
    }
}

@Composable
private fun TemporaryDashboardUnavailableCard(volume: StorageVolume) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = volume.name,
                style = MaterialTheme.typography.titleSmallSemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.temp_storage_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
