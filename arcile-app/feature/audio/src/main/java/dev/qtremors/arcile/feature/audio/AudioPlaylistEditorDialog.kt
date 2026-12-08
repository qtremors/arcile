@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package dev.qtremors.arcile.feature.audio

import dev.qtremors.arcile.core.ui.theme.expressiveSegmentedShapes
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.ListItemDefaults
import dev.qtremors.arcile.core.ui.rememberArcileHaptics
import dev.qtremors.arcile.core.ui.withTapHaptic
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import dev.qtremors.arcile.core.ui.dialogs.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.storage.domain.AudioTrack
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButtonDefaults

@Composable
internal fun AudioPlaylistEditorDialog(
    playlist: AudioPlaylist,
    tracks: List<AudioTrack>,
    onSave: (List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val ordered = remember(playlist.id) {
        mutableStateListOf<String>().apply { addAll(playlist.trackPaths) }
    }
    val byId = remember(tracks) { tracks.associateBy { it.file.reference } }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.audio_edit_playlist, playlist.name)) },
        text = {
            if (ordered.isEmpty()) {
                Text(stringResource(R.string.audio_empty_playlist_edit))
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
                ) {
                    itemsIndexed(ordered, key = { _, id -> id }) { index, id ->
                        val haptics = rememberArcileHaptics()
                        SegmentedListItem(
                            shapes = expressiveSegmentedShapes(index, ordered.size),
                            colors = ListItemDefaults.segmentedColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                            ),
                            modifier = Modifier.animateItem(),
                            supportingContent = byId[id]?.artist?.let { artist ->
                                { Text(artist, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            },
                            trailingContent = {
                                Row {
                                    IconButton(
                                        onClick = {
                                            if (index > 0) {
                                                haptics.selectionChanged()
                                                val previous = ordered[index - 1]
                                                ordered[index - 1] = id
                                                ordered[index] = previous
                                            }
                                        },
                                        enabled = index > 0,
                                        shapes = IconButtonDefaults.shapes()
                                    ) {
                                        Icon(Icons.Default.ArrowUpward, contentDescription = stringResource(R.string.audio_move_up))
                                    }
                                    IconButton(
                                        onClick = {
                                            if (index < ordered.lastIndex) {
                                                haptics.selectionChanged()
                                                val next = ordered[index + 1]
                                                ordered[index + 1] = id
                                                ordered[index] = next
                                            }
                                        },
                                        enabled = index < ordered.lastIndex,
                                        shapes = IconButtonDefaults.shapes()
                                    ) {
                                        Icon(Icons.Default.ArrowDownward, contentDescription = stringResource(R.string.audio_move_down))
                                    }
                                    IconButton(
                                        onClick = withTapHaptic { ordered.removeAt(index) },
                                        shapes = IconButtonDefaults.shapes()
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.audio_remove_from_playlist))
                                    }
                                }
                            },
                            content = {
                                Text(
                                    byId[id]?.displayTitle ?: stringResource(R.string.audio_unavailable_song),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            FilledTonalButton(onClick = withTapHaptic { onSave(ordered.toList()) }, shapes = ButtonDefaults.shapes()) {
                Text(stringResource(R.string.audio_save))
            }
        },
        dismissButton = {
            TextButton(onClick = withTapHaptic(onDismiss), shapes = ButtonDefaults.shapes()) {
                Text(stringResource(dev.qtremors.arcile.core.ui.R.string.cancel))
            }
        }
    )
}
