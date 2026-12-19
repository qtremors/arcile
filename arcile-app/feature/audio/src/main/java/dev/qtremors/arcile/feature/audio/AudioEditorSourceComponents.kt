package dev.qtremors.arcile.feature.audio

import dev.qtremors.arcile.core.ui.theme.expressiveSegmentedShapes
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Surface
import dev.qtremors.arcile.core.ui.withTapHaptic
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.max
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator


@Composable
internal fun AudioEditorSourceCard(
    source: AudioEditorSource,
    waveform: AudioWaveform?,
    waveformLoading: Boolean,
    index: Int,
    count: Int,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit
) {
    val artwork = remember(source.metadata.artwork) {
        source.metadata.artwork?.let { bytes ->
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        }
    }
    Surface(
        shape = expressiveSegmentedShapes(index, count).shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (artwork != null) {
                        Image(
                            bitmap = artwork,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Text("${index + 1}", fontWeight = FontWeight.Bold)
                    }
                }
                Column(modifier = Modifier.weight(1f).padding(horizontal = 10.dp)) {
                    Text(
                        source.metadata.title ?: source.name,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        listOfNotNull(source.metadata.artist, formatEditorTime(source.durationMs))
                            .joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = withTapHaptic(onMoveUp), enabled = index > 0, modifier = Modifier.size(38.dp), shapes = IconButtonDefaults.shapes()) {
                    Icon(
                        Icons.Default.ArrowUpward,
                        stringResource(R.string.audio_editor_move_up),
                        Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = withTapHaptic(onMoveDown),
                    enabled = index < count - 1,
                    modifier = Modifier.size(38.dp),
                    shapes = IconButtonDefaults.shapes()
                ) {
                    Icon(
                        Icons.Default.ArrowDownward,
                        stringResource(R.string.audio_editor_move_down),
                        Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = withTapHaptic(onRemove), modifier = Modifier.size(38.dp), shapes = IconButtonDefaults.shapes()) {
                    Icon(
                        Icons.Default.DeleteOutline,
                        stringResource(R.string.audio_editor_remove_audio),
                        Modifier.size(20.dp)
                    )
                }
            }
            Box(
                modifier = Modifier.fillMaxWidth().height(54.dp),
                contentAlignment = Alignment.Center
            ) {
                if (waveformLoading) {
                    LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
                } else {
                    MiniWaveform(waveform)
                }
            }
        }
    }
}

@Composable
private fun MiniWaveform(waveform: AudioWaveform?) {
    val color = MaterialTheme.colorScheme.primary
    Canvas(Modifier.fillMaxSize()) {
        val peaks = waveform?.peaks ?: return@Canvas
        val bars = (size.width / 4.dp.toPx()).toInt().coerceAtLeast(1)
        repeat(bars) { bar ->
            val start = bar * peaks.size / bars
            val end = ((bar + 1) * peaks.size / bars).coerceAtLeast(start + 1)
                .coerceAtMost(peaks.size)
            var peak = 0f
            for (index in start until end) peak = max(peak, peaks[index])
            val height = max(2.dp.toPx(), peak * size.height * 0.46f)
            val x = (bar + 0.5f) * size.width / bars
            drawLine(
                color,
                Offset(x, size.height / 2 - height),
                Offset(x, size.height / 2 + height),
                2.dp.toPx(),
                StrokeCap.Round
            )
        }
    }
}

@Composable
internal fun ExportProgress(state: AudioEditorState, onCancelExport: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (state.progress != null) {
            LinearWavyProgressIndicator(
                progress = { state.progress / 100f },
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        Text(
            if (state.isPreservingMetadata) {
                stringResource(R.string.audio_editor_copying_metadata)
            } else if (state.progress != null) {
                stringResource(R.string.audio_editor_export_percent, state.progress)
            } else {
                stringResource(R.string.audio_editor_exporting)
            }
        )
        FilledTonalButton(onClick = withTapHaptic(onCancelExport), modifier = Modifier.fillMaxWidth(), shapes = ButtonDefaults.shapes()) {
            Text(stringResource(R.string.audio_editor_cancel_export))
        }
    }
}

@Composable
internal fun CompletionCard(outputPath: String, warnings: List<String>) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = if (warnings.isEmpty()) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.tertiaryContainer
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (warnings.isEmpty()) Icons.Default.CheckCircle else Icons.Default.WarningAmber,
                    contentDescription = null
                )
                Text(stringResource(R.string.audio_editor_complete), fontWeight = FontWeight.SemiBold)
            }
            Text(outputPath, style = MaterialTheme.typography.bodySmall)
            warnings.forEach { warning ->
                Text(stringResource(R.string.audio_editor_warning_item, warning), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
internal fun AudioEditorMessage(title: String, message: String, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(Icons.Default.AudioFile, null, Modifier.size(48.dp))
            Text(title, style = MaterialTheme.typography.titleLarge)
            Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}


@Composable
internal fun metadataRows(source: AudioEditorSource): List<Pair<String, String>> = buildList {
    add(stringResource(R.string.audio_editor_info_name) to source.name)
    source.metadata.title?.let { add(stringResource(R.string.audio_editor_info_title) to it) }
    source.metadata.artist?.let { add(stringResource(R.string.audio_editor_info_artist) to it) }
    source.metadata.album?.let { add(stringResource(R.string.audio_editor_info_album) to it) }
    source.metadata.albumArtist?.let {
        add(stringResource(R.string.audio_editor_info_album_artist) to it)
    }
    source.metadata.genre?.let { add(stringResource(R.string.audio_editor_info_genre) to it) }
    source.metadata.year?.let { add(stringResource(R.string.audio_editor_info_year) to it) }
    add(
        stringResource(R.string.audio_editor_info_duration) to
            formatEditorTime(source.durationMs)
    )
    source.metadata.bitrate?.toLongOrNull()?.let { bitrate ->
        add(
            stringResource(R.string.audio_editor_info_bitrate) to
                stringResource(R.string.audio_bitrate_value, (bitrate / 1_000).toInt())
        )
    }
    source.metadata.mimeType?.let {
        add(stringResource(R.string.audio_editor_info_format) to it)
    }
    add(stringResource(R.string.audio_editor_info_size) to dev.qtremors.arcile.core.presentation.formatFileSize(androidx.compose.ui.platform.LocalContext.current, source.sizeBytes))
    add(stringResource(R.string.audio_editor_info_location) to source.path)
}
