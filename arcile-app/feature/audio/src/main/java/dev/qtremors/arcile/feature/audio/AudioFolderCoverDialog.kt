@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package dev.qtremors.arcile.feature.audio

import dev.qtremors.arcile.core.ui.theme.expressiveSegmentedShapes
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.ListItemDefaults
import dev.qtremors.arcile.core.ui.withTapHaptic
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.ui.dialogs.AlertDialog
import androidx.compose.material3.ButtonDefaults

@Composable
internal fun AudioFolderCoverDialog(
    folder: AudioCollection,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.audio_choose_folder_cover)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = folder.displayTitle(stringResource(R.string.audio_favorites)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val tracks = folder.tracks
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
                ) {
                    itemsIndexed(tracks, key = { _, track -> track.file.reference }) { index, track ->
                        val selected = track.file.reference == folder.customCoverPath
                        SegmentedListItem(
                            onClick = withTapHaptic { onSelect(track.file.reference) },
                            shapes = expressiveSegmentedShapes(index, tracks.size),
                            colors = ListItemDefaults.segmentedColors(
                                containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerHighest
                            ),
                            leadingContent = { AudioArtwork(track, Modifier.size(48.dp)) },
                            trailingContent = if (selected) {
                                { Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                            } else null,
                            supportingContent = {
                                Text(
                                    track.artist ?: stringResource(R.string.audio_unknown_artist),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            content = { Text(track.displayTitle, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = withTapHaptic(onDismiss), shapes = ButtonDefaults.shapes()) {
                Text(stringResource(dev.qtremors.arcile.core.ui.R.string.cancel))
            }
        }
    )
}
