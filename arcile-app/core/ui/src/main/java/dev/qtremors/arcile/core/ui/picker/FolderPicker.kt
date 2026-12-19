package dev.qtremors.arcile.core.ui.picker

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import dev.qtremors.arcile.core.presentation.formatFileSize
import dev.qtremors.arcile.core.storage.domain.FileModel
import dev.qtremors.arcile.core.storage.domain.FileMutationRepository
import dev.qtremors.arcile.core.storage.domain.SaveDestinationDirectory
import dev.qtremors.arcile.core.storage.domain.StorageVolume
import dev.qtremors.arcile.core.ui.ArcileLargeTopAppBar
import dev.qtremors.arcile.core.ui.Breadcrumbs
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.arcileTopAppBarNestedScroll
import dev.qtremors.arcile.core.ui.arcileTopAppBarScrollBehavior
import dev.qtremors.arcile.core.ui.dialogs.CreateFolderDialog
import dev.qtremors.arcile.core.ui.lists.StorageLocationRow
import dev.qtremors.arcile.core.ui.showArcileToast
import dev.qtremors.arcile.core.ui.withTapHaptic
import kotlinx.coroutines.launch

/** What a folder picker shows: the open folder (null at the storage list) and what is in it. */
data class FolderPickerState(
    val current: SaveDestinationDirectory? = null,
    val entries: List<FileModel> = emptyList(),
    val volumes: List<StorageVolume> = emptyList(),
    val isLoading: Boolean = false,
    /** Non-null when the picker selects files rather than a folder. */
    val selectedPaths: Set<String>? = null
)

/** A storage root reads as its volume ("Internal Storage"), not its last path segment ("0"). */
private fun FolderPickerState.displayName(path: String, name: String): String =
    volumes.firstOrNull { it.path == path }?.name ?: name

class FolderPickerActions(
    val onOpen: (String) -> Unit,
    val onUp: () -> Unit,
    val onChoose: () -> Unit,
    val onDismiss: () -> Unit,
    val onToggleFile: (String) -> Unit = {}
)

/** An extra top bar action, such as "Set as default", that acts on the open folder. */
class FolderPickerSecondaryAction(val label: String, val onClick: (String) -> Unit)

/**
 * The one way Arcile asks for a location: full screen, with Browse's breadcrumbs, a New folder
 * action and a floating confirm. Moving between folders keeps the list on screen with a thin
 * progress bar until the next folder is ready, so the picker never flashes or changes size.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FolderPicker(
    state: FolderPickerState,
    confirmLabel: String,
    canChoose: Boolean,
    actions: FolderPickerActions,
    rootTitle: String = stringResource(R.string.folder_picker_title),
    allowNewFolder: Boolean = true,
    secondaryAction: FolderPickerSecondaryAction? = null
) {
    val current = state.current
    val atRoots = current == null
    var creatingFolder by rememberSaveable { mutableStateOf(false) }
    Dialog(
        onDismissRequest = if (atRoots) actions.onDismiss else actions.onUp,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            // Each folder opens with the bar expanded, as a newly opened folder does in Browse.
            val topBarScrollBehavior = key(current?.path) { TopAppBarDefaults.exitUntilCollapsedScrollBehavior() }
            Column(Modifier.fillMaxSize().systemBarsPadding().arcileTopAppBarNestedScroll(topBarScrollBehavior)) {
                ArcileLargeTopAppBar(
                    // At the storage list the floating cancel already closes the picker.
                    navigationIcon = {
                        if (!atRoots) IconButton(onClick = withTapHaptic(actions.onUp), shapes = IconButtonDefaults.shapes()) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                        }
                    },
                    title = { Text(current?.let { state.displayName(it.path, it.name) } ?: rootTitle, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    actions = {
                        val writable = current?.canSave == true && !state.isLoading
                        if (secondaryAction != null && current != null) {
                            TextButton(
                                onClick = withTapHaptic { secondaryAction.onClick(current.path) },
                                enabled = writable,
                                shapes = ButtonDefaults.shapes()
                            ) { Text(secondaryAction.label) }
                        }
                        if (allowNewFolder && state.selectedPaths == null && current != null) {
                            IconButton(
                                onClick = withTapHaptic { creatingFolder = true },
                                enabled = writable,
                                shapes = IconButtonDefaults.shapes()
                            ) { Icon(Icons.Outlined.CreateNewFolder, stringResource(R.string.new_folder)) }
                        }
                    },
                    windowInsets = WindowInsets(0),
                    scrollBehavior = arcileTopAppBarScrollBehavior(topBarScrollBehavior)
                )
                if (current != null) {
                    Breadcrumbs(currentPath = current.path, storageVolumes = state.volumes) { path ->
                        if (path != current.path && !state.isLoading) actions.onOpen(path)
                    }
                }
                // Space is reserved so the list below never moves when loading starts or stops.
                Box(Modifier.fillMaxWidth().height(WavyProgressIndicatorDefaults.LinearContainerHeight)) {
                    if (state.isLoading && state.entries.isNotEmpty()) LinearWavyProgressIndicator(Modifier.fillMaxWidth())
                }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    FolderPickerList(state, actions)
                    FolderPickerConfirmBar(
                        selectedCount = state.selectedPaths?.size ?: 0,
                        canChoose = canChoose && !state.isLoading,
                        confirmLabel = confirmLabel,
                        onChoose = actions.onChoose,
                        onDismiss = actions.onDismiss,
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp)
                    )
                }
            }
        }
        if (creatingFolder && current != null) {
            NewFolderDialog(
                parent = current,
                existingNames = remember(state.entries) { state.entries.mapTo(HashSet()) { it.name } },
                onCreated = { path -> creatingFolder = false; actions.onOpen(path) },
                onDismiss = { creatingFolder = false }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FolderPickerList(state: FolderPickerState, actions: FolderPickerActions) {
    val atRoots = state.current == null
    Box(Modifier.fillMaxSize()) {
        when {
            state.entries.isEmpty() && state.isLoading -> LoadingIndicator(Modifier.align(Alignment.Center))
            state.entries.isEmpty() -> Text(
                stringResource(
                    when {
                        atRoots -> R.string.folder_picker_no_storage
                        // A folder picker lists only folders, so files here would not count.
                        state.selectedPaths == null -> R.string.folder_picker_no_folders
                        else -> R.string.folder_picker_empty
                    }
                ),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.Center).padding(24.dp)
            )
            else -> key(state.current?.path) {
                val context = LocalContext.current
                LazyColumn(
                    Modifier.fillMaxSize(),
                    // Room for the floating actions so the last row can scroll clear of them.
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 104.dp)
                ) {
                    items(state.entries, key = FileModel::reference) { file ->
                        // A storage shows how much room it has; a folder needs only its name.
                        val free = if (atRoots) {
                            state.volumes.firstOrNull { it.path == file.reference }?.let {
                                stringResource(R.string.storage_amount_free, formatFileSize(context, it.freeBytes))
                            }
                        } else null
                        StorageLocationRow(
                            name = state.displayName(file.reference, file.name),
                            isDirectory = file.isDirectory,
                            path = free,
                            isVolume = atRoots,
                            selected = state.selectedPaths?.let { file.reference in it }.takeUnless { file.isDirectory },
                            onClick = withTapHaptic {
                                if (state.isLoading) return@withTapHaptic
                                if (file.isDirectory) actions.onOpen(file.reference) else actions.onToggleFile(file.reference)
                            }
                        )
                    }
                }
            }
        }
    }
}

/** Floating cancel and confirm controls in the same pill style as Arcile's selection toolbars. */
@Composable
private fun FolderPickerConfirmBar(
    selectedCount: Int,
    canChoose: Boolean,
    confirmLabel: String,
    onChoose: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        FilledTonalButton(
            onClick = withTapHaptic(onDismiss),
            shapes = ButtonDefaults.shapes(),
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface
            ),
            elevation = ButtonDefaults.filledTonalButtonElevation(defaultElevation = 3.dp),
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier.size(56.dp)
        ) {
            Icon(Icons.Default.Close, stringResource(R.string.cancel))
        }
        Button(
            onClick = withTapHaptic(onChoose),
            enabled = canChoose,
            shapes = ButtonDefaults.shapes(),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp, disabledElevation = 0.dp),
            contentPadding = PaddingValues(horizontal = 24.dp),
            modifier = Modifier.height(56.dp).animateContentSize()
        ) {
            Icon(Icons.Default.Check, contentDescription = null)
            Spacer(Modifier.width(10.dp))
            Text(
                if (selectedCount > 0) "$confirmLabel • $selectedCount" else confirmLabel,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1
            )
        }
    }
}

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface FolderPickerMutationEntryPoint {
    fun fileMutationRepository(): FileMutationRepository
}

/** Creates the folder itself so every picker offers New folder without any wiring by its caller. */
@Composable
private fun NewFolderDialog(
    parent: SaveDestinationDirectory,
    existingNames: Set<String>,
    onCreated: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val createFailed = stringResource(R.string.error_create_folder_failed)
    val mutations = remember(context) {
        EntryPointAccessors.fromApplication(context.applicationContext, FolderPickerMutationEntryPoint::class.java)
            .fileMutationRepository()
    }
    CreateFolderDialog(
        onDismiss = onDismiss,
        existingNames = existingNames,
        onConfirm = { name ->
            scope.launch {
                mutations.createDirectory(parent.path, name).fold(
                    onSuccess = { onCreated(it.reference) },
                    onFailure = {
                        onDismiss()
                        context.showArcileToast(createFailed)
                    }
                )
            }
        }
    )
}
