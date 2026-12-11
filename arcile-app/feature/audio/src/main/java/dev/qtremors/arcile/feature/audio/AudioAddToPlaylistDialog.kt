@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package dev.qtremors.arcile.feature.audio

import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import dev.qtremors.arcile.core.ui.theme.expressiveSegmentedShapes
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.FilledTonalButton
import dev.qtremors.arcile.core.ui.withTapHaptic
import dev.qtremors.arcile.core.ui.audio.AudioTextField
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import dev.qtremors.arcile.core.ui.dialogs.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.material3.ButtonDefaults

@Composable
internal fun AudioAddToPlaylistDialog(
    playlists: List<AudioPlaylist>,
    onAdd: (String) -> Unit,
    onCreate: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var newName by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.audio_add_to_playlist_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (playlists.isEmpty()) {
                    Text(stringResource(R.string.audio_create_playlist_to_save),
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 240.dp),
                        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
                    ) {
                        itemsIndexed(playlists, key = { _, playlist -> playlist.id }) { index, playlist ->
                            SegmentedListItem(
                                onClick = withTapHaptic { onAdd(playlist.id) },
                                shapes = expressiveSegmentedShapes(index, playlists.size),
                                colors = ListItemDefaults.segmentedColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                                ),
                                leadingContent = { Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = null) },
                                content = { Text(playlist.name, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }
                }
                AudioTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text(stringResource(R.string.audio_playlist_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            FilledTonalButton(onClick = withTapHaptic { onCreate(newName.trim()) }, enabled = newName.isNotBlank(), shapes = ButtonDefaults.shapes()) {
                Text(stringResource(R.string.audio_create_and_add))
            }
        },
        dismissButton = { TextButton(onClick = withTapHaptic(onDismiss), shapes = ButtonDefaults.shapes()) {
            Text(stringResource(dev.qtremors.arcile.core.ui.R.string.cancel))
        } }
    )
}
