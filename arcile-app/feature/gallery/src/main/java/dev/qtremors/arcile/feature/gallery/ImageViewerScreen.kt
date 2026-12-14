package dev.qtremors.arcile.feature.gallery

import dev.qtremors.arcile.core.ui.metadata.formatViewerDateTime
import dev.qtremors.arcile.core.ui.isExpandedWindow
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material3.FilledTonalButton
import dev.qtremors.arcile.core.ui.viewer.ZoomableImageViewer
import dev.qtremors.arcile.core.ui.viewer.ImageViewerBottomChrome
import dev.qtremors.arcile.core.ui.viewer.ImageViewerChromeActions
import dev.qtremors.arcile.core.ui.viewer.ImageViewerTopChrome

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.storage.domain.FileModel
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.dialogs.DeleteConfirmationDialog
import dev.qtremors.arcile.core.ui.rememberArcileHaptics
import dev.qtremors.arcile.core.ui.theme.LocalMarqueeFilenames
import dev.qtremors.arcile.core.ui.theme.ExpressiveShapes
import dev.qtremors.arcile.core.ui.viewer.ViewerActionHost
import dev.qtremors.arcile.core.ui.viewer.ViewerSourceScope
import dev.qtremors.arcile.core.ui.viewer.rememberViewerActionController
import dev.qtremors.arcile.core.ui.viewer.ViewerFileAction
import dev.qtremors.arcile.core.ui.image.ArchiveEntryThumbnailData
import dev.qtremors.arcile.core.ui.theme.ArcileMotion

internal enum class ViewerBackAction {
    DismissDelete,
    DismissMetadata,
    ExitViewer
}

/** Image details beside the photo on large screens: wide enough for two-column camera rows. */
private val ViewerDetailsPaneWidth = 400.dp

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ImageViewerScreen(
    initialPath: String,
    viewModel: ImageViewerViewModel,
    contextFiles: List<FileModel> = emptyList(),
    selectionModeEnabled: Boolean = false,
    readOnly: Boolean = false,
    onNavigateBack: () -> Unit,
    onShareFile: (FileModel) -> Unit,
    onOpenWith: (FileModel) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val marqueeEnabled = LocalMarqueeFilenames.current
    val externalFiles = remember(contextFiles) { contextFiles.distinctBy(FileModel::reference) }
    val viewerContext = remember(initialPath, externalFiles, state.displayedFiles, state.files) {
        if (externalFiles.any { it.reference == initialPath }) {
            viewerFileContextForInitialPath(initialPath, externalFiles, externalFiles)
        } else {
            viewerFileContextForInitialPath(initialPath, state.displayedFiles, state.files)
        }
    }
    val displayedFiles = viewerContext.files
    val haptics = rememberArcileHaptics()
    val isDeleteDialogVisible = state.showTrashConfirmation || state.showPermanentDeleteConfirmation || state.showMixedDeleteExplanation
    val showMetadataSheet = !readOnly && state.viewerMetadataPath != null
    // Large screens show details beside the image rather than as a page swiped up over it.
    val detailsBeside = !readOnly && isExpandedWindow()

    var backProgress by remember { mutableFloatStateOf(0f) }
    var isBackPredicting by remember { mutableStateOf(false) }
    var backActionAtStart by remember { mutableStateOf<ViewerBackAction?>(null) }

    PredictiveBackHandler(enabled = true) { progressFlow ->
        backActionAtStart = when {
            isDeleteDialogVisible -> ViewerBackAction.DismissDelete
            state.viewerMetadataPath != null -> ViewerBackAction.DismissMetadata
            else -> ViewerBackAction.ExitViewer
        }
        isBackPredicting = true
        try {
            progressFlow.collect { backEvent ->
                backProgress = backEvent.progress
            }
            when (backActionAtStart) {
                ViewerBackAction.DismissDelete -> viewModel.dismissDeleteConfirmation()
                ViewerBackAction.DismissMetadata -> viewModel.setViewerMetadataVisible(null, visible = false)
                ViewerBackAction.ExitViewer -> onNavigateBack()
                null -> Unit
            }
        } catch (e: Exception) {
            // Cancelled
        } finally {
            isBackPredicting = false
            backProgress = 0f
            backActionAtStart = null
        }
    }

    // Auto navigate back if dataset becomes empty (e.g. after deleting all files)
    LaunchedEffect(displayedFiles.size, state.isLoading) {
        if (displayedFiles.isEmpty() && !state.isLoading) {
            onNavigateBack()
        }
    }

    if (displayedFiles.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            if (state.isLoading) {
                LoadingIndicator(color = Color.White)
            } else {
                Text(
                    text = stringResource(R.string.no_results_found),
                    color = Color.White,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }
        return
    }

    val restoredPage = remember(
        initialPath,
        state.viewerSessionInitialPath,
        state.viewerCurrentPath,
        viewerContext
    ) {
        viewerInitialPageForSession(
            initialPath = initialPath,
            viewerSessionInitialPath = state.viewerSessionInitialPath,
            viewerCurrentPath = state.viewerCurrentPath,
            viewerContext = viewerContext
        )
    }
    val pagerState = rememberPagerState(
        initialPage = restoredPage,
        pageCount = { displayedFiles.size }
    )

    LaunchedEffect(initialPath, viewerContext.initialPage, displayedFiles.size) {
        if (displayedFiles.isNotEmpty() && state.viewerSessionInitialPath != initialPath) {
            viewModel.startViewerSession(initialPath)
            pagerState.scrollToPage(viewerContext.initialPage.coerceIn(0, displayedFiles.lastIndex))
        }
    }

    val displayedPaths = remember(displayedFiles) {
        displayedFiles.map(FileModel::reference)
    }
    LaunchedEffect(displayedPaths) {
        if (displayedFiles.isEmpty()) return@LaunchedEffect
        val anchoredPath = state.viewerCurrentPath ?: initialPath
        val anchoredPage = viewerPageAfterDatasetChange(
            anchoredPath,
            pagerState.currentPage,
            displayedFiles
        )
        if (pagerState.currentPage != anchoredPage) pagerState.scrollToPage(anchoredPage)
        if (displayedFiles[anchoredPage].reference != anchoredPath) {
            viewModel.setViewerCurrentPath(displayedFiles[anchoredPage].reference)
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                if (isBackPredicting && backActionAtStart == ViewerBackAction.ExitViewer) {
                    val scale = 1f - (backProgress * 0.08f)
                    scaleX = scale
                    scaleY = scale
                    translationX = backProgress * 100.dp.toPx()
                    alpha = 1f - (backProgress * 0.4f)
                }
            },
        color = Color.Black
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            var currentScale by remember { androidx.compose.runtime.mutableFloatStateOf(1f) }
            var previousPagePath by remember { mutableStateOf<String?>(null) }
            LaunchedEffect(pagerState.currentPage) {
                val pagePath = displayedFiles.getOrNull(pagerState.currentPage)?.reference
                if (previousPagePath != null && previousPagePath != pagePath) {
                    currentScale = 1f
                    viewModel.setViewerMetadataVisible(null, visible = false)
                }
                previousPagePath = pagePath
                viewModel.setViewerCurrentPath(pagePath)
            }

            val currentFileForSheet = displayedFiles.getOrNull(pagerState.currentPage)
            val currentFile = currentFileForSheet
            val viewerActionController = rememberViewerActionController(
                currentFile = currentFile,
                sourceScope = when {
                    readOnly -> ViewerSourceScope.ManagedTrash
                    currentFile?.reference?.startsWith(ArchiveEntryThumbnailData.VIRTUAL_PREFIX) == true ->
                        ViewerSourceScope.ArchiveEntry
                    currentFile?.nodeRef?.contentUri != null &&
                        currentFile.nodeRef.backendId == dev.qtremors.arcile.core.storage.domain.StorageNodeRef.LOCAL_BACKEND_ID ->
                        ViewerSourceScope.External
                    else -> ViewerSourceScope.Normal
                },
                onFileRenamed = viewModel::applyViewerRename,
                onFileDeleted = viewModel::applyViewerDelete
            )
            val metadataCache = remember { mutableStateMapOf<String, GalleryFileMetadata>() }
            LaunchedEffect(state.isRefreshing, state.viewerMetadataRevision) {
                if (state.isRefreshing || state.viewerMetadataRevision > 0L) {
                    metadataCache.clear()
                }
            }
            val currentPath = currentFile?.reference
            LaunchedEffect(currentPath, state.isRefreshing, state.viewerMetadataRevision) {
                val file = currentFile ?: return@LaunchedEffect
                if (!state.isRefreshing && metadataCache[file.reference] == null) {
                    metadataCache.putBoundedViewerEntry(
                        file.reference,
                        viewModel.readImageMetadata(file.reference, file.mimeType)
                    )
                }
            }

            val dateText = remember(currentFile) { currentFile?.let { formatViewerDateTime(it.lastModified) }.orEmpty() }
            val currentResolution = currentPath
                ?.let(metadataCache::get)
                ?.let { formatResolution(it.width, it.height) }
                .orEmpty()
            val context = androidx.compose.ui.platform.LocalContext.current
            val currentSizeText = remember(currentFile, context) {
                currentFile?.size?.takeIf { it > 0L }?.let { dev.qtremors.arcile.core.presentation.formatFileSize(context, it) }.orEmpty()
            }
            val positionText = viewerPositionLabel(pagerState.currentPage, displayedFiles.size)
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                beyondViewportPageCount = 1,
                userScrollEnabled = currentScale <= 1.05f
            ) { page ->
                val file = displayedFiles.getOrNull(page)
                if (file != null) {
                    val rotation = state.viewerRotationDegrees[file.reference] ?: 0f

                    val showEraseDialog = state.viewerEraseDialogPath == file.reference

                    val verticalPagerState = rememberPagerState(
                        initialPage = if (!readOnly && !detailsBeside && state.viewerMetadataPath == file.reference) 1 else 0,
                        pageCount = { if (readOnly || detailsBeside) 1 else 2 }
                    )

                    val isCurrentPage = pagerState.currentPage == page
                    var metadata by remember(file.reference) {
                        mutableStateOf<GalleryFileMetadata?>(metadataCache[file.reference])
                    }
                    LaunchedEffect(
                        file.reference,
                        state.isRefreshing,
                        state.viewerMetadataRevision,
                        showMetadataSheet,
                        isCurrentPage
                    ) {
                        if (
                            !state.isRefreshing &&
                            state.viewerMetadataSavingPath != file.reference &&
                            showMetadataSheet &&
                            isCurrentPage
                        ) {
                            val data = metadataCache[file.reference]
                                ?: viewModel.readImageMetadata(file.reference, file.mimeType).also {
                                    metadataCache.putBoundedViewerEntry(file.reference, it)
                                }
                            metadata = data
                        }
                    }

                    LaunchedEffect(showMetadataSheet, isCurrentPage, detailsBeside) {
                        if (isCurrentPage && !detailsBeside) {
                            val shouldShowMetadata = state.viewerMetadataPath == file.reference
                            if (shouldShowMetadata && verticalPagerState.currentPage == 0) {
                                verticalPagerState.animateScrollToPage(1, animationSpec = ArcileMotion.spring(stiffness = Spring.StiffnessLow))
                            } else if (!shouldShowMetadata && verticalPagerState.currentPage == 1) {
                                verticalPagerState.animateScrollToPage(0, animationSpec = ArcileMotion.spring(stiffness = Spring.StiffnessLow))
                            }
                        }
                    }

                    LaunchedEffect(verticalPagerState.currentPage, isCurrentPage, detailsBeside) {
                        if (isCurrentPage && !detailsBeside) {
                            viewModel.setViewerMetadataVisible(
                                path = file.reference,
                                visible = verticalPagerState.currentPage == 1
                            )
                        }
                    }

                    val metadataPanel: @Composable () -> Unit = {
                        MetadataSheet(
                            file = file,
                            metadata = metadata,
                            isSaving = state.viewerMetadataSavingPath == file.reference,
                            metadataRevision = state.viewerMetadataRevision,
                            onSaveMetadata = { update ->
                                viewModel.updateMetadata(file.reference, update)
                            },
                            onEraseMetadata = { viewModel.setViewerEraseDialogPath(file.reference) },
                            onDismiss = { viewModel.setViewerMetadataVisible(null, visible = false) }
                        )
                    }
                    Row(modifier = Modifier.fillMaxSize()) {
                    VerticalPager(
                        state = verticalPagerState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        userScrollEnabled = (verticalPagerState.currentPage == 1) || (currentScale <= 1.05f),
                        beyondViewportPageCount = 1,
                        flingBehavior = PagerDefaults.flingBehavior(
                            state = verticalPagerState,
                            snapPositionalThreshold = 0.15f
                        )
                    ) { vertPage ->
                        if (vertPage == 0) {
                            val requestData = remember(file) { imageRequestDataFor(file) }
                            ZoomableImageViewer(
                                requestData = requestData,
                                rotation = rotation,
                                onDismiss = onNavigateBack,
                                onTap = { viewModel.toggleViewerUi() },
                                onScaleChanged = { scaleVal ->
                                    if (pagerState.currentPage == page) {
                                        currentScale = scaleVal
                                    }
                                },
                                onSwipeUp = {
                                    if (!readOnly) {
                                        viewModel.setViewerMetadataVisible(file.reference, visible = true)
                                    }
                                },
                                onOpenWith = { onOpenWith(file) }
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        if (isBackPredicting && backActionAtStart == ViewerBackAction.DismissMetadata) {
                                            translationY = backProgress * size.height
                                        }
                                    }
                            ) {
                                metadataPanel()
                            }
                        }
                    }
                    AnimatedVisibility(
                        visible = detailsBeside && state.viewerMetadataPath == file.reference,
                        enter = expandHorizontally(expandFrom = Alignment.Start) + fadeIn(),
                        exit = shrinkHorizontally(shrinkTowards = Alignment.Start) + fadeOut()
                    ) {
                        Box(
                            modifier = Modifier
                                .width(ViewerDetailsPaneWidth)
                                .fillMaxHeight()
                        ) { metadataPanel() }
                    }
                    }

                    if (!readOnly && showEraseDialog) {
                        val confirmClick = {
                            haptics.destructiveConfirm()
                            viewModel.eraseMetadata(file.reference)
                        }
                        val cancelClick = {
                            haptics.selectionChanged()
                            viewModel.setViewerEraseDialogPath(null)
                        }
                        dev.qtremors.arcile.core.ui.dialogs.AlertDialog(
                            onDismissRequest = cancelClick,
                            title = { Text(stringResource(R.string.image_gallery_metadata_erase_dialog_title)) },
                            text = { Text(stringResource(R.string.image_gallery_metadata_erase_dialog_message)) },
                            confirmButton = {
                                FilledTonalButton(
                                    onClick = confirmClick,
                                    shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = MaterialTheme.colorScheme.errorContainer,
                                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(stringResource(R.string.settings_clear_thumbnail_cache))
                                }
                            },
                            dismissButton = {
                                androidx.compose.material3.TextButton(
                                    onClick = cancelClick,
                                    shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium)
                                ) {
                                    Text(stringResource(R.string.cancel))
                                }
                            }
                        )
                    }
                }
            }

            ImageViewerTopChrome(
                visible = state.viewerUiVisible && !showMetadataSheet,
                currentFile = currentFile,
                positionText = positionText,
                dateText = dateText,
                resolutionText = currentResolution,
                sizeText = currentSizeText,
                marqueeEnabled = marqueeEnabled,
                modifier = Modifier.align(Alignment.TopCenter),
                onBack = onNavigateBack
            )

            val chromeActions = remember(viewModel, pagerState) {
                ImageViewerChromeActions(
                    onPageSelected = { page -> pagerState.animateScrollToPage(page) },
                    onToggleFavorite = viewModel::toggleFavorite,
                    onRotate = viewModel::rotateViewerImage,
                    onDelete = { path ->
                        viewModel.requestDeleteCurrent(path)
                    },
                    onToggleSelection = viewModel::toggleSelection,
                    onShowMetadata = { path ->
                        viewModel.setViewerMetadataVisible(path, visible = true)
                    }
                )
            }
            ImageViewerBottomChrome(
                visible = state.viewerUiVisible && !showMetadataSheet,
                files = displayedFiles,
                currentPage = pagerState.currentPage,
                currentFile = currentFile,
                favoriteFiles = state.favoriteFiles,
                selectedFiles = state.selectedFiles,
                selectionModeEnabled = selectionModeEnabled,
                readOnly = readOnly,
                viewerActions = viewerActionController.state.allowedActions,
                onViewerAction = { action ->
                    when (action) {
                        ViewerFileAction.Share -> currentFile?.let(onShareFile)
                        ViewerFileAction.OpenWith -> currentFile?.let(onOpenWith)
                        ViewerFileAction.Properties -> currentFile?.let {
                            viewModel.setViewerMetadataVisible(it.reference, visible = true)
                        }
                        else -> viewerActionController.onAction(action)
                    }
                },
                actions = chromeActions,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
            ViewerActionHost(viewerActionController)
        }
    }

    // Reuse the exact same confirmation dialog structure as the gallery view
    if (state.showTrashConfirmation || state.showPermanentDeleteConfirmation || state.showMixedDeleteExplanation) {
        DeleteConfirmationDialog(
            selectedCount = 1,
            isPermanentDeleteChecked = state.isPermanentDeleteChecked,
            isPermanentDeleteToggleEnabled = state.isPermanentDeleteToggleEnabled,
            onConfirm = viewModel::confirmDeleteSelected,
            onDismiss = viewModel::dismissDeleteConfirmation,
            onTogglePermanentDelete = viewModel::togglePermanentDelete,
            decision = state.deleteDecision,
            isShredChecked = state.isShredChecked,
            onToggleShred = viewModel::toggleShred
        )
    }
}
