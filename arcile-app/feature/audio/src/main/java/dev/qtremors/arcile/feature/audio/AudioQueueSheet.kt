package dev.qtremors.arcile.feature.audio

import dev.qtremors.arcile.core.ui.dialogs.DialogConfirmButton
import dev.qtremors.arcile.core.ui.dialogs.DialogDismissButton
import dev.qtremors.arcile.core.ui.audio.AudioTextField
import dev.qtremors.arcile.core.ui.dialogs.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.res.stringResource
import dev.qtremors.arcile.core.storage.domain.AudioTrack

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AudioQueueSheet(
    queue: List<AudioTrack>,
    currentMediaId: String?,
    shuffleEnabled: Boolean,
    onTrackClick: (String) -> Unit,
    onMoveTrack: (String, Int) -> Unit,
    onRemoveTrack: (String) -> Unit,
    onClearQueue: () -> Unit,
    onSaveQueue: (String, List<String>) -> Unit,
    onDismiss: () -> Unit,
    docked: Boolean = false,
    modifier: Modifier = Modifier
) {
    var showSaveDialog by remember { mutableStateOf(false) }
    if (docked) {
        dev.qtremors.arcile.core.ui.audio.AudioQueuePanel(
            queue, currentMediaId, shuffleEnabled, onTrackClick, onMoveTrack, onRemoveTrack, onClearQueue,
            artwork = { track, artworkModifier -> AudioArtwork(track, artworkModifier) },
            modifier = modifier,
            onSaveQueue = { showSaveDialog = true }
        )
    } else {
        dev.qtremors.arcile.core.ui.audio.AudioQueueSheet(
            queue, currentMediaId, shuffleEnabled, onTrackClick, onMoveTrack, onRemoveTrack, onClearQueue, onDismiss,
            artwork = { track, artworkModifier -> AudioArtwork(track, artworkModifier) },
            onSaveQueue = { showSaveDialog = true }
        )
    }
    if (showSaveDialog) {
        var name by rememberSaveable { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text(stringResource(R.string.audio_save_queue)) },
            text = {
                AudioTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.audio_playlist_name)) },
                    singleLine = true
                )
            },
            confirmButton = {
                DialogConfirmButton(
                    text = stringResource(R.string.audio_save),
                    onClick = {
                        onSaveQueue(name.trim(), queue.map { it.file.reference })
                        showSaveDialog = false
                    },
                    enabled = name.isNotBlank()
                )
            },
            dismissButton = { DialogDismissButton(onClick = { showSaveDialog = false }) }
        )
    }
}
