package dev.qtremors.arcile.feature.audio

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import dev.qtremors.arcile.core.storage.domain.AudioTrack
import dev.qtremors.arcile.core.ui.ArcileFeedbackEvent
import dev.qtremors.arcile.core.ui.clipboardStoredFeedback
import dev.qtremors.arcile.core.storage.domain.ClipboardOperation
import dev.qtremors.arcile.navigation.AppRoutes
import kotlinx.coroutines.launch
import dev.qtremors.arcile.core.ui.navigation.depthComposable

fun NavGraphBuilder.registerAudioLibraryRoute(
    enterTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition,
    exitTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition,
    popEnterTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition,
    popExitTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition,
    onNavigateBack: () -> Unit,
    onShareSelected: suspend (List<AudioTrack>) -> Boolean,
    onOpenPlayer: (AudioTrack, List<AudioTrack>, Boolean) -> Unit,
    onEditSelected: (List<AudioTrack>) -> Unit,
    onOpenWith: (AudioTrack) -> Unit,
    onOpenAs: (AudioTrack, dev.qtremors.arcile.core.storage.domain.FileOpenAsType) -> Unit = { _, _ -> },
    onSendToOnlyFiles: (List<String>) -> Unit = {},
    onFeedback: (ArcileFeedbackEvent) -> Unit = {}
) {
    depthComposable<AppRoutes.AudioLibrary>(
        enterTransition = enterTransition,
        exitTransition = exitTransition,
        popEnterTransition = popEnterTransition,
        popExitTransition = popExitTransition
    ) {
        val viewModel = hiltViewModel<AudioLibraryViewModel>()
        val state by viewModel.state.collectAsStateWithLifecycle()
        val playback by viewModel.playback.state.collectAsStateWithLifecycle()
        val coroutineScope = rememberCoroutineScope()
        LaunchedEffect(viewModel, onFeedback) {
            viewModel.feedbackEvents.collect(onFeedback)
        }
        val favoritesSearchLabel = stringResource(R.string.audio_favorites)
        LaunchedEffect(viewModel, favoritesSearchLabel) {
            viewModel.updateFavoriteSearchAliases(setOf(favoritesSearchLabel))
        }
        AudioLibraryScreen(
            state = state,
            playback = playback,
            tagEditor = viewModel.tagEditor,
            onNavigateBack = onNavigateBack,
            onRefresh = { viewModel.load(refresh = true) },
            onQueryChange = viewModel::updateQuery,
            onSearchFiltersChange = viewModel::updateSearchFilters,
            onSelectTab = viewModel::selectTab,
            onSelectCollection = viewModel::selectCollection,
            onSelectSongFilter = viewModel::selectSongFilter,
            onClearListeningHistory = viewModel::clearListeningHistory,
            onOpenCollection = viewModel::openCollection,
            onClearCollectionFilter = viewModel::clearCollectionFilter,
            onPresentationChange = viewModel::updateSectionPresentation,
            onCreatePlaylist = viewModel::createPlaylist,
            onCreatePlaylistFromSelection = viewModel::createPlaylistFromSelection,
            onAddSelectionToPlaylist = viewModel::addSelectionToPlaylist,
            onRenamePlaylist = viewModel::renamePlaylist,
            onDeletePlaylist = viewModel::deletePlaylist,
            onSetPlaylistTracks = viewModel::setPlaylistTracks,
            onTagEdited = viewModel::applyTagEdit,
            onGroupingChange = viewModel::updateGrouping,
            onShowFileDetailsChange = viewModel::updateShowFileDetails,
            onMusicOnlyChange = viewModel::updateMusicOnly,
            onDefaultSectionChange = viewModel::updateDefaultSection,
            onToggleFavoriteSelection = viewModel::toggleFavoriteSelection,
            onTogglePinnedFolder = viewModel::togglePinnedFolder,
            onUpdateFolderCover = viewModel::updateFolderCover,
            onToggleSelection = viewModel::toggleSelection,
            onSelectPaths = viewModel::selectPaths,
            onTogglePaths = viewModel::togglePaths,
            onSelectAll = viewModel::selectAllVisible,
            onInvertSelection = viewModel::invertSelection,
            onClearSelection = viewModel::clearSelection,
            onCopySelection = {
                viewModel.copySelection().takeIf { it > 0 }?.let { count ->
                    onFeedback(clipboardStoredFeedback(ClipboardOperation.COPY, count))
                }
            },
            onCutSelection = {
                viewModel.cutSelection().takeIf { it > 0 }?.let { count ->
                    onFeedback(clipboardStoredFeedback(ClipboardOperation.CUT, count))
                }
            },
            onRenameSelection = viewModel::renameSelected,
            onDeleteSelection = viewModel::requestDeleteSelected,
            onConfirmDelete = viewModel::confirmDeleteSelected,
            onDismissDelete = viewModel::dismissDeleteConfirmation,
            onTogglePermanentDelete = viewModel::togglePermanentDelete,
            onToggleShred = viewModel::toggleShred,
            onOpenProperties = viewModel::openPropertiesForSelection,
            onDismissProperties = viewModel::dismissProperties,
            onCreateZip = viewModel::createZipFromSelection,
            onPaste = viewModel::pasteToCurrentFolder,
            onPasteToFolder = viewModel::pasteToFolder,
            onCancelClipboard = viewModel::cancelClipboard,
            onRemoveFromClipboard = viewModel::removeFromClipboard,
            onResolvePasteConflicts = viewModel::resolvePasteConflicts,
            onDismissPasteConflictDialog = viewModel::dismissPasteConflictDialog,
            onPlay = { path ->
                val queue = state.visibleTracks.takeIf(List<AudioTrack>::isNotEmpty) ?: state.tracks
                queue.firstOrNull { it.file.reference == path }?.let {
                    onOpenPlayer(it, queue, true)
                }
            },
            onPlaySelection = { paths ->
                val selected = paths.toSet()
                val queue = state.tracks.filter { it.file.reference in selected }
                queue.firstOrNull()?.let { onOpenPlayer(it, queue, true) }
            },
            onShareSelected = { tracks, onShared ->
                coroutineScope.launch {
                    if (onShareSelected(tracks)) onShared()
                }
            },
            onEditSelected = onEditSelected,
            onOpenWith = onOpenWith,
            onOpenAs = onOpenAs,
            onSendToOnlyFiles = onSendToOnlyFiles,
            onClearError = {
                viewModel.clearError()
                viewModel.playback.clearError()
            },
            onFeedback = onFeedback
        )
    }
}
