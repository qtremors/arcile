package dev.qtremors.arcile.core.ui.picker

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import dev.qtremors.arcile.core.storage.domain.FileModel
import dev.qtremors.arcile.core.storage.domain.SaveDestinationBrowser
import dev.qtremors.arcile.core.storage.domain.SaveDestinationDirectory
import dev.qtremors.arcile.core.storage.domain.StorageVolume
import dev.qtremors.arcile.core.storage.domain.VolumeRepository
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.showArcileToast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * A complete folder picker in one call: it loads storage and folders itself and returns the
 * chosen folder. Screens that keep picker state in a ViewModel use [FolderPicker] instead.
 */
@Composable
fun FolderPickerDialog(
    confirmLabel: String,
    onChoose: (SaveDestinationDirectory) -> Unit,
    onDismiss: () -> Unit,
    initialPath: String? = null,
    rootTitle: String = stringResource(R.string.folder_picker_title),
    secondaryAction: FolderPickerSecondaryAction? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val openFailed = stringResource(R.string.folder_picker_open_failed)
    val navigator = remember(context, scope, openFailed) {
        val dependencies = EntryPointAccessors.fromApplication(
            context.applicationContext,
            FolderPickerEntryPoint::class.java
        )
        FolderPickerNavigator(dependencies.saveDestinationBrowser(), dependencies.volumeRepository(), scope) {
            context.showArcileToast(openFailed)
        }
    }
    LaunchedEffect(navigator) { navigator.start(initialPath) }
    val state by navigator.state.collectAsStateWithLifecycle()
    FolderPicker(
        state = state,
        confirmLabel = confirmLabel,
        canChoose = state.current?.canSave == true,
        actions = FolderPickerActions(
            onOpen = navigator::open,
            onUp = { if (state.current == null) onDismiss() else navigator.up() },
            onChoose = { state.current?.takeIf { it.canSave }?.let(onChoose) },
            onDismiss = onDismiss
        ),
        rootTitle = rootTitle,
        secondaryAction = secondaryAction
    )
}

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface FolderPickerEntryPoint {
    fun saveDestinationBrowser(): SaveDestinationBrowser
    fun volumeRepository(): VolumeRepository
}

/** Walks storage through [SaveDestinationBrowser], which already hides app-private and trash folders. */
internal class FolderPickerNavigator(
    private val destinations: SaveDestinationBrowser,
    private val volumeRepository: VolumeRepository,
    private val scope: CoroutineScope,
    private val onError: (Throwable) -> Unit
) {
    private val mutableState = MutableStateFlow(FolderPickerState(isLoading = true))
    val state: StateFlow<FolderPickerState> = mutableState
    private var volumes = emptyList<StorageVolume>()
    private var request: Job? = null

    fun start(initialPath: String?) = launch {
        volumes = volumeRepository.getStorageVolumes().getOrElse { onError(it); emptyList() }
        mutableState.update { it.copy(volumes = volumes) }
        // Start where the caller suggests; if that folder is gone, start at the storage list.
        if (initialPath == null || !openDirectory(initialPath, reportErrors = false)) showRoots()
    }

    fun open(path: String) = launch { openDirectory(path, reportErrors = true) }

    fun up() {
        val current = mutableState.value.current ?: return
        launch {
            mutableState.update { it.copy(isLoading = true) }
            destinations.parent(current.path, volumes).fold(
                onSuccess = { parent -> if (parent == null) showRoots() else openDirectory(parent.path, reportErrors = true) },
                onFailure = { mutableState.update { state -> state.copy(isLoading = false) }; onError(it) }
            )
        }
    }

    private suspend fun showRoots() {
        val roots = volumes.mapNotNull { volume ->
            destinations.resolve(volume.path, volumes).getOrNull()?.let { FileModel(volume.name, it.path, isDirectory = true) }
        }
        mutableState.update { it.copy(current = null, entries = roots, isLoading = false) }
    }

    private suspend fun openDirectory(path: String, reportErrors: Boolean): Boolean {
        mutableState.update { it.copy(isLoading = true) }
        fun failed(error: Throwable?): Boolean {
            mutableState.update { it.copy(isLoading = false) }
            if (reportErrors && error != null) onError(error)
            return false
        }
        val resolved = destinations.resolve(path, volumes).getOrElse { return failed(it) } ?: return failed(null)
        currentCoroutineContext().ensureActive()
        // A volume root's folder name is a mount detail such as "0"; show the volume's name.
        val directory = volumes.firstOrNull { it.path == resolved.path }?.let { resolved.copy(name = it.name) } ?: resolved
        val entries = destinations.children(directory.path, volumes).getOrElse { return failed(it) }
        currentCoroutineContext().ensureActive()
        mutableState.update { state ->
            state.copy(
                current = directory,
                entries = entries.map { FileModel(it.name, it.path, isDirectory = true) }.sortedBy { it.name.lowercase() },
                isLoading = false
            )
        }
        return true
    }

    private fun launch(block: suspend CoroutineScope.() -> Unit) {
        request?.cancel()
        request = scope.launch(block = block)
    }
}
