package dev.qtremors.arcile.core.ui.archive

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import dev.qtremors.arcile.core.ui.theme.spacing
import java.io.File
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.archive.ArchiveViewerState
import dev.qtremors.arcile.core.operation.OperationCompletionStatus
import dev.qtremors.arcile.core.ui.asString
import dev.qtremors.arcile.core.storage.domain.ArchiveFormat
import dev.qtremors.arcile.core.ui.EmptyState
import dev.qtremors.arcile.core.ui.EmptyStateVariant
import dev.qtremors.arcile.core.ui.rememberArcileHaptics
import dev.qtremors.arcile.core.ui.ArcileScreenScaffold
import dev.qtremors.arcile.core.ui.ArcileSnackbarHost
import dev.qtremors.arcile.core.presentation.formatFileSize
import dev.qtremors.arcile.core.storage.domain.FileModel
import dev.qtremors.arcile.core.ui.viewer.ViewerFileAction
import dev.qtremors.arcile.core.ui.viewer.ViewerOverflowMenu
import dev.qtremors.arcile.core.ui.theme.ArcileSurfaces
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.TopAppBarDefaults
import dev.qtremors.arcile.core.ui.arcileTopAppBarNestedScroll
import dev.qtremors.arcile.core.ui.arcileTopAppBarScrollBehavior

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

@Composable
fun ArchiveViewerScreen(
    state: ArchiveViewerState,
    navigationActions: ArchiveNavigationActions,
    extractionActions: ArchiveExtractionActions,
    conflictActions: ArchiveConflictActions,
    selectionActions: ArchiveSelectionActions,
    archiveFileModel: FileModel = FileModel(name = "", reference = ""),
    viewerActions: Set<ViewerFileAction> = emptySet(),
    onViewerAction: (ViewerFileAction) -> Unit = {}
) {
    val onNavigateBack = navigationActions.navigateBack
    val onNavigateUpInArchive = navigationActions.navigateUpInArchive
    val onOpenFolder = navigationActions.openFolder
    val onSearchQueryChange = navigationActions.searchQueryChange
    val onExtractAll = extractionActions.extractAll
    val onExtractCurrentFolder = extractionActions.extractCurrentFolder
    val onSubmitPassword = extractionActions.submitPassword
    val onSelectNameEncoding = extractionActions.selectNameEncoding
    val onCancelExtraction = extractionActions.cancelExtraction
    val onClearError = extractionActions.clearError
    val onClearOperationStatusMessage = extractionActions.clearOperationStatusMessage
    val onClearActiveOperation = extractionActions.clearActiveOperation
    val onSetConflictResolution = conflictActions.setResolution
    val onApplyConflictResolutionToAll = conflictActions.applyResolutionToAll
    val onConfirmConflictResolutions = conflictActions.confirmResolutions
    val onDismissConflicts = conflictActions.dismissConflicts
    val onToggleItemSelection = selectionActions.toggleItem
    val onClearSelection = selectionActions.clear
    val onExtractSelected = selectionActions.extractSelected
    val onSelectAll = selectionActions.selectAll
    val haptics = rememberArcileHaptics()
    val isInSelectionMode = state.selectedItems.isNotEmpty()
    val snackbarHostState = remember { SnackbarHostState() }
    val archiveName = state.displayName ?: remember(state.archivePath) { File(state.archivePath).name }
    var showEncodingDialog by if (state.privateSession) remember { mutableStateOf(false) }
        else rememberSaveable { mutableStateOf(false) }
    val extractionDestination = state.extractionDestination.orEmpty()
    val operationStatusMessage = state.operationStatusMessage?.let { stringResource(it.stringRes()) }
    val errorMessage = state.error?.asString()
    LaunchedEffect(errorMessage) {
        errorMessage?.let {
            haptics.error()
            onClearError()
            snackbarHostState.showSnackbar(it)
            if (state.activeOperation?.terminalStatus == OperationCompletionStatus.FAILED) {
                onClearActiveOperation()
            }
        }
    }
    LaunchedEffect(operationStatusMessage) {
        operationStatusMessage?.let { message ->
            when (state.activeOperation?.terminalStatus) {
                OperationCompletionStatus.SUCCESS -> haptics.success()
                OperationCompletionStatus.FAILED,
                OperationCompletionStatus.CANCELLED -> haptics.error()
                null -> Unit
            }
            onClearOperationStatusMessage()
            snackbarHostState.showSnackbar(message)
            onClearActiveOperation()
        }
    }
    var backProgress by remember { mutableFloatStateOf(0f) }
    var isBackPredicting by remember { mutableStateOf(false) }

    PredictiveBackHandler { progressFlow ->
        isBackPredicting = true
        try {
            progressFlow.collect { backEvent ->
                backProgress = backEvent.progress
            }
            if (isInSelectionMode) onClearSelection()
            else if (!onNavigateUpInArchive()) onNavigateBack()
        } catch (e: Exception) {
            // Cancelled
        } finally {
            isBackPredicting = false
            backProgress = 0f
        }
    }

    if (state.passwordRequired) {
        ArchivePasswordDialog(
            onDismiss = onNavigateBack,
            onConfirm = onSubmitPassword,
            nameEncoding = state.nameEncoding,
            showEncodingSelector = state.archiveFormat == ArchiveFormat.ZIP,
            onSelectNameEncoding = onSelectNameEncoding,
            privateSession = state.privateSession
        )
    }
    if (showEncodingDialog) {
        ArchiveEncodingDialog(
            selected = state.nameEncoding,
            onDismiss = { showEncodingDialog = false },
            onSelect = {
                showEncodingDialog = false
                onSelectNameEncoding(it)
            }
        )
    }
    if (state.pendingConflicts.isNotEmpty()) {
        ArchiveConflictDialog(
            state = state,
            onSetConflictResolution = onSetConflictResolution,
            onApplyConflictResolutionToAll = onApplyConflictResolutionToAll,
            onConfirm = onConfirmConflictResolutions,
            onDismiss = onDismissConflicts
        )
    }

    val topBarScrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    ArcileScreenScaffold(
        modifier = Modifier.graphicsLayer {
            if (isBackPredicting) {
                val scale = 1f - (backProgress * 0.08f)
                scaleX = scale
                scaleY = scale
                translationX = backProgress * 100.dp.toPx()
                alpha = 1f - (backProgress * 0.4f)
            }
        }.arcileTopAppBarNestedScroll(topBarScrollBehavior),
        isLoading = state.isLoading,
        snackbarHost = {
            ArcileSnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.navigationBarsPadding()
            )
        },
        topBar = {
            LargeTopAppBar(
                title = {
                    if (isInSelectionMode) {
                        Text(
                            text = androidx.compose.ui.res.pluralStringResource(R.plurals.selected_count, state.selectedItems.size, state.selectedItems.size),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Column {
                            Text(
                                text = archiveName,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            state.currentPrefix?.let {
                                Text(
                                    text = it,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (isInSelectionMode) {
                                onClearSelection()
                            } else if (!onNavigateUpInArchive()) {
                                onNavigateBack()
                            }
                        },
                        modifier = Modifier.clip(CircleShape),
                        shapes = IconButtonDefaults.shapes()
                    ) {
                        Icon(
                            imageVector = if (isInSelectionMode) Icons.Default.Close else Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(if (isInSelectionMode) R.string.clear_selection else R.string.back)
                        )
                    }
                },
                actions = {
                    if (isInSelectionMode) {
                        IconButton(
                            onClick = onSelectAll,
                            modifier = Modifier.clip(CircleShape),
                            shapes = IconButtonDefaults.shapes()
                        ) {
                            Icon(Icons.Default.SelectAll, contentDescription = stringResource(R.string.select_all))
                        }
                        IconButton(
                            onClick = { onExtractSelected(null) },
                            enabled = state.extractionEnabled,
                            modifier = Modifier.clip(CircleShape),
                            shapes = IconButtonDefaults.shapes()
                        ) {
                            Icon(Icons.Default.Unarchive, contentDescription = stringResource(R.string.archive_extract_archive))
                        }
                    } else {
                        if (state.archiveFormat == ArchiveFormat.ZIP) {
                            IconButton(
                                onClick = { showEncodingDialog = true },
                                modifier = Modifier.clip(CircleShape),
                                shapes = IconButtonDefaults.shapes()
                            ) {
                                Icon(Icons.Default.TextFields, contentDescription = state.nameEncoding.displayName)
                            }
                        }
                        if (state.currentPrefix != null) {
                            IconButton(
                                onClick = { onExtractCurrentFolder(null) },
                                enabled = state.extractionEnabled,
                                modifier = Modifier.clip(CircleShape),
                                shapes = IconButtonDefaults.shapes()
                            ) {
                                Icon(Icons.Default.Unarchive, contentDescription = stringResource(R.string.archive_extract_folder))
                            }
                        }
                        IconButton(
                            onClick = { onExtractAll(null) },
                            enabled = state.extractionEnabled,
                            modifier = Modifier.clip(CircleShape),
                            shapes = IconButtonDefaults.shapes()
                        ) {
                            Icon(Icons.Default.FolderZip, contentDescription = stringResource(R.string.archive_extract_archive))
                        }
                    }
                    ViewerOverflowMenu(
                        currentFile = archiveFileModel,
                        allowedActions = viewerActions,
                        onAction = onViewerAction,
                        buttonColor = Color.Transparent,
                        buttonContentColor = MaterialTheme.colorScheme.onSurface
                    )
                },
                scrollBehavior = arcileTopAppBarScrollBehavior(topBarScrollBehavior)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding()),
            contentPadding = PaddingValues(
                bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + MaterialTheme.spacing.screenGutter
            ),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            item {
                ArchiveContextHeader(
                    archiveName = archiveName,
                    currentPrefix = state.currentPrefix,
                    extractionDestination = extractionDestination,
                    breadcrumbs = state.breadcrumbSegments,
                    onOpenFolder = onOpenFolder,
                    searchQuery = state.searchQuery,
                    onSearchQueryChange = onSearchQueryChange,
                    nameEncoding = state.nameEncoding,
                    showEncoding = state.archiveFormat == ArchiveFormat.ZIP
                )
            }
            state.notice?.let { notice ->
                item {
                    Text(notice, Modifier.padding(horizontal = MaterialTheme.spacing.screenGutter))
                }
            }
            state.activeOperation?.let { operation ->
                item {
                    ArchiveOperationCard(
                        operation = operation,
                        onCancel = onCancelExtraction
                    )
                }
            }
            state.summary?.let { summary ->
                item {
                    ArchiveSummaryHeader(state)
                }
            }
            if (!state.isLoading && state.error == null && !state.passwordRequired && state.visibleItems.isEmpty()) {
                item {
                    EmptyState(
                        variant = EmptyStateVariant.Archive,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 72.dp)
                    )
                }
            }
            items(state.visibleItems, key = { it.path }) { item ->
                val isSelected = state.selectedItems.contains(item.path)
                val animatedHorizontalPadding by animateDpAsState(
                    targetValue = if (isSelected) 8.dp else 0.dp,
                    label = "archiveItemHPadding"
                )
                val animatedVerticalPadding by animateDpAsState(
                    targetValue = if (isSelected) 4.dp else 0.dp,
                    label = "archiveItemVPadding"
                )
                val itemShape = if (isSelected) MaterialTheme.shapes.large else MaterialTheme.shapes.extraLarge
                Surface(
                    shape = itemShape,
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = animatedHorizontalPadding.coerceAtLeast(0.dp),
                            vertical = animatedVerticalPadding.coerceAtLeast(0.dp)
                        )
                ) {
                    ListItem(
                        content = {
                            Text(item.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        },
                        supportingContent = {
                            Text(
                                if (item.isDirectory) {
                                    if (item.childCount > 0) {
                                        pluralStringResource(R.plurals.archive_entry_count, item.childCount, item.childCount)
                                    } else {
                                        stringResource(R.string.folder_label)
                                    }
                                } else {
                                    formatFileSize(androidx.compose.ui.platform.LocalContext.current, item.size)
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingContent = {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(ArcileSurfaces.placeholder, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (item.isDirectory) Icons.Default.Folder else Icons.AutoMirrored.Filled.InsertDriveFile,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                if (isSelected) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(18.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = stringResource(R.string.item_selected_label),
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(2.dp)
                                        )
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .clip(itemShape)
                            .combinedClickable(
                                onClick = {
                                    if (isInSelectionMode) {
                                        onToggleItemSelection(item.path)
                                    } else if (item.isDirectory) {
                                        onOpenFolder(item.path)
                                    }
                                },
                                onLongClick = {
                                    onToggleItemSelection(item.path)
                                }
                            )
                    )
                }
            }
        }
    }
}
