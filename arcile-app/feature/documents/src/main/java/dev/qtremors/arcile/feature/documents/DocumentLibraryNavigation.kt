package dev.qtremors.arcile.feature.documents

import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.LaunchedEffect
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import dev.qtremors.arcile.core.storage.domain.FileModel
import dev.qtremors.arcile.core.ui.ArcileFeedbackEvent
import dev.qtremors.arcile.core.ui.clipboardStoredFeedback
import dev.qtremors.arcile.core.storage.domain.ClipboardOperation
import dev.qtremors.arcile.navigation.AppRoutes
import dev.qtremors.arcile.core.ui.category.CategoryLibraryFileActionCallbacks
import kotlinx.coroutines.launch
import dev.qtremors.arcile.core.ui.navigation.depthComposable

fun NavGraphBuilder.registerDocumentLibraryRoute(
    onNavigateBack: () -> Unit,
    onOpenFile: (FileModel, List<FileModel>) -> Unit,
    onOpenWith: (FileModel) -> Unit,
    onOpenAs: (FileModel, dev.qtremors.arcile.core.storage.domain.FileOpenAsType) -> Unit = { _, _ -> },
    onSendToOnlyFiles: (List<String>) -> Unit = {},
    onShare: suspend (List<FileModel>) -> Boolean,
    onFeedback: (ArcileFeedbackEvent) -> Unit
) {
    depthComposable<AppRoutes.DocumentLibrary> {
        val viewModel = hiltViewModel<DocumentLibraryViewModel>()
        val state by viewModel.state.collectAsStateWithLifecycle()
        val scope = rememberCoroutineScope()
        LaunchedEffect(viewModel, onFeedback) {
            viewModel.feedbackEvents.collect(onFeedback)
        }
        LifecycleResumeEffect(viewModel) {
            viewModel.onResumed()
            onPauseOrDispose { }
        }
        DocumentLibraryScreen(
            state = state,
            onNavigateBack = onNavigateBack,
            onQueryChange = viewModel::updateQuery,
            onSearchFiltersChange = viewModel::updateSearchFilters,
            onTabChange = viewModel::selectTab,
            onPresentationChange = viewModel::updatePresentation,
            onDefaultPageChange = viewModel::updateDefaultPage,
            onGroupingChange = viewModel::updateGrouping,
            onShowFileDetailsChange = viewModel::updateShowFileDetails,
            onRefresh = viewModel::load,
            onClearFolderFilter = viewModel::clearFolderFilter,
            onToggleSelection = viewModel::toggleSelection,
            onSelectPaths = viewModel::selectPaths,
            onClearSelection = viewModel::clearSelection,
            onSelectAll = viewModel::selectAll,
            onInvertSelection = viewModel::invertSelection,
            onOpenFile = { onOpenFile(it, state.files) },
            onOpenFolder = viewModel::openFolder,
            onShareSelection = {
                val selected = state.allFiles.filter { it.reference in state.selectedPaths }
                scope.launch {
                    if (onShare(selected)) viewModel.clearSelection()
                }
            },
            onOpenSelectionWith = {
                state.allFiles.singleOrNull { it.reference in state.selectedPaths }?.let(onOpenWith)
            },
            onOpenSelectionAs = { type ->
                state.allFiles.singleOrNull { it.reference in state.selectedPaths }?.let { onOpenAs(it, type) }
            },
            onSendSelectionToOnlyFiles = { onSendToOnlyFiles(state.selectedPaths.toList()) },
            onClearError = viewModel::clearError,
            onFeedback = onFeedback,
            fileActions = CategoryLibraryFileActionCallbacks(
                state = state.fileActions,
                onCopy = {
                    viewModel.copySelection().takeIf { it > 0 }?.let { count ->
                        onFeedback(clipboardStoredFeedback(ClipboardOperation.COPY, count))
                    }
                },
                onCut = {
                    viewModel.cutSelection().takeIf { it > 0 }?.let { count ->
                        onFeedback(clipboardStoredFeedback(ClipboardOperation.CUT, count))
                    }
                },
                onDelete = viewModel::requestDelete,
                onConfirmDelete = viewModel::confirmDelete,
                onDismissDelete = viewModel::dismissDelete,
                onTogglePermanentDelete = viewModel::togglePermanentDelete,
                onToggleShred = viewModel::toggleShred,
                onRename = viewModel::renameSelected,
                onCreateZip = viewModel::createZip,
                onOpenProperties = viewModel::openProperties,
                onDismissProperties = viewModel::dismissProperties,
                onPasteToFolder = viewModel::pasteToFolder,
                onCancelClipboard = viewModel::cancelClipboard,
                onRemoveFromClipboard = viewModel::removeFromClipboard,
                onClearActiveOperation = viewModel::clearActiveOperation,
                onClearError = viewModel::clearActionError,
                onResolvePasteConflicts = viewModel::resolvePasteConflicts,
                onDismissPasteConflictDialog = viewModel::dismissPasteConflictDialog
            )
        )
    }
}
