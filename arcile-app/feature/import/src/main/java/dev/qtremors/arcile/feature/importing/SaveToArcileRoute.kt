package dev.qtremors.arcile.feature.importing

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import dev.qtremors.arcile.core.storage.domain.SaveDestinationBrowser
import dev.qtremors.arcile.core.storage.domain.StorageVolume
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.picker.FolderPickerDialog
import dev.qtremors.arcile.core.ui.picker.FolderPickerSecondaryAction
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Save to Arcile is the shared folder picker, opened at the saved default folder. */
@Composable
internal fun SaveToArcileRoute(
    loadVolumes: suspend () -> List<StorageVolume>,
    loadDefaultPath: suspend () -> String?,
    destinationBrowser: SaveDestinationBrowser,
    saveDefaultPath: suspend (String) -> Unit,
    copyTo: suspend (String) -> Result<SaveIncomingResult>,
    onCancel: () -> Unit,
    onDefaultSaved: () -> Unit,
    onFinished: (SaveIncomingResult) -> Unit,
    onFailed: (Throwable) -> Unit
) {
    val scope = rememberCoroutineScope()
    var initialPath by remember { mutableStateOf<String?>(null) }
    var ready by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        initialPath = try {
            loadDefaultPath()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            null
        }
        ready = true
    }

    // The folder may have gone or turned read-only since it was listed, so check it once more.
    fun withVerified(path: String, onDone: () -> Unit = {}, action: suspend (String) -> Unit) {
        scope.launch {
            try {
                val verified = destinationBrowser.resolve(path, loadVolumes()).getOrThrow()
                    ?: error("Save destination is unavailable")
                check(verified.canSave) { "Save destination is not writable" }
                action(verified.path)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                onFailed(error)
            } finally {
                onDone()
            }
        }
    }

    if (!ready) return
    FolderPickerDialog(
        confirmLabel = stringResource(R.string.save_to_arcile_save_here),
        initialPath = initialPath,
        rootTitle = stringResource(R.string.save_to_arcile_title),
        secondaryAction = FolderPickerSecondaryAction(stringResource(R.string.save_to_arcile_set_default)) { path ->
            withVerified(path) {
                saveDefaultPath(it)
                onDefaultSaved()
            }
        },
        onChoose = { folder ->
            if (!saving) {
                saving = true
                withVerified(folder.path, onDone = { saving = false }) { verified ->
                    copyTo(verified).onSuccess(onFinished).onFailure(onFailed)
                }
            }
        },
        onDismiss = onCancel
    )
}
