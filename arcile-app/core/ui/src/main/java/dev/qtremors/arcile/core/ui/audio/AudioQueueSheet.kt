package dev.qtremors.arcile.core.ui.audio

import dev.qtremors.arcile.core.ui.TextButtonLabelInset
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.storage.domain.AudioTrack
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.SegmentedListItem
import dev.qtremors.arcile.core.ui.theme.expressiveSegmentedShapes
import dev.qtremors.arcile.core.ui.withTapHaptic

import dev.qtremors.arcile.core.ui.R
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButtonDefaults
import dev.qtremors.arcile.core.ui.ArcileDropdownMenu
import dev.qtremors.arcile.core.ui.ArcileDropdownMenuItem
import dev.qtremors.arcile.core.ui.ArcileModalSheet
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AudioQueueSheet(
    queue: List<AudioTrack>,
    currentMediaId: String?,
    shuffleEnabled: Boolean,
    onTrackClick: (String) -> Unit,
    onMoveTrack: (String, Int) -> Unit,
    onRemoveTrack: (String) -> Unit,
    onClearQueue: () -> Unit,
    onDismiss: () -> Unit,
    artwork: @Composable (AudioTrack, Modifier) -> Unit,
    onSaveQueue: (() -> Unit)? = null
) {
    ArcileModalSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
        ),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        AudioQueuePanel(
            queue = queue,
            currentMediaId = currentMediaId,
            shuffleEnabled = shuffleEnabled,
            onTrackClick = onTrackClick,
            onMoveTrack = onMoveTrack,
            onRemoveTrack = onRemoveTrack,
            onClearQueue = onClearQueue,
            artwork = artwork,
            onSaveQueue = onSaveQueue,
            modifier = Modifier.navigationBarsPadding()
        )
    }
}

/** The queue list itself: inside the queue sheet on phones, docked beside Now Playing on large screens. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AudioQueuePanel(
    queue: List<AudioTrack>,
    currentMediaId: String?,
    shuffleEnabled: Boolean,
    onTrackClick: (String) -> Unit,
    onMoveTrack: (String, Int) -> Unit,
    onRemoveTrack: (String) -> Unit,
    onClearQueue: () -> Unit,
    artwork: @Composable (AudioTrack, Modifier) -> Unit,
    modifier: Modifier = Modifier,
    onSaveQueue: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                stringResource(R.string.audio_queue),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                androidx.compose.ui.res.pluralStringResource(R.plurals.audio_queue_count, queue.size, queue.size),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().offset(x = TextButtonLabelInset),
            horizontalArrangement = Arrangement.End
        ) {
            if (onSaveQueue != null) TextButton(onClick = onSaveQueue, enabled = queue.isNotEmpty(), shapes = ButtonDefaults.shapes()) {
                Text(stringResource(R.string.audio_save_queue))
            }
            TextButton(onClick = onClearQueue, enabled = queue.isNotEmpty(), shapes = ButtonDefaults.shapes()) {
                Text(stringResource(R.string.audio_clear_queue))
            }
        }
        if (queue.isEmpty()) {
            Text(
                stringResource(R.string.audio_queue_empty),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 24.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            val currentIndex = queue.indexOfFirst {
                it.file.reference == currentMediaId
            }
            val listState = androidx.compose.foundation.lazy.rememberLazyListState(
                initialFirstVisibleItemIndex = (currentIndex - 1).coerceAtLeast(0)
            )
            androidx.compose.runtime.LaunchedEffect(currentIndex) {
                if (currentIndex in queue.indices) {
                    listState.animateScrollToItem((currentIndex - 1).coerceAtLeast(0))
                }
            }
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
            ) {
                itemsIndexed(
                    items = queue,
                    key = { _, track -> track.file.reference }
                ) { index, track ->
                    var menuExpanded by remember(track.file.reference) { mutableStateOf(false) }
                    val isCurrent = index == currentIndex
                    val onTrackTap = withTapHaptic { onTrackClick(track.file.reference) }
                    SegmentedListItem(
                        selected = isCurrent,
                        onClick = onTrackTap,
                        shapes = expressiveSegmentedShapes(index = index, count = queue.size),
                        colors = ListItemDefaults.segmentedColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedSupportingContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedTrailingContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        leadingContent = { artwork(track, Modifier.size(52.dp)) },
                        supportingContent = {
                            Text(
                                track.artist ?: stringResource(R.string.audio_unknown_artist),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        content = {
                            Text(
                                track.displayTitle,
                                fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        trailingContent = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isCurrent) {
                                Icon(Icons.Default.Equalizer, contentDescription = null)
                            }
                            Box {
                                IconButton(onClick = { menuExpanded = true }, shapes = IconButtonDefaults.shapes()) {
                                    Icon(
                                        Icons.Default.MoreVert,
                                        contentDescription = stringResource(R.string.audio_queue_item_options)
                                    )
                                }
                                ArcileDropdownMenu(
                                    expanded = menuExpanded,
                                    onDismissRequest = { menuExpanded = false },
                                    items = listOf(
                                        {
                                            ArcileDropdownMenuItem(
                                                text = stringResource(R.string.audio_move_up),
                                                enabled = !shuffleEnabled && index > 0,
                                                onClick = {
                                                    menuExpanded = false
                                                    onMoveTrack(track.file.reference, -1)
                                                }
                                            )
                                        },
                                        {
                                            ArcileDropdownMenuItem(
                                                text = stringResource(R.string.audio_move_down),
                                                enabled = !shuffleEnabled && index < queue.lastIndex,
                                                onClick = {
                                                    menuExpanded = false
                                                    onMoveTrack(track.file.reference, 1)
                                                }
                                            )
                                        },
                                        {
                                            ArcileDropdownMenuItem(
                                                text = stringResource(R.string.audio_remove_from_queue),
                                                onClick = {
                                                    menuExpanded = false
                                                    onRemoveTrack(track.file.reference)
                                                }
                                            )
                                        }
                                    )
                                )
                            }
                        }
                        }
                    )
                }
            }
        }
    }
}
