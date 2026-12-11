package dev.qtremors.arcile.core.ui.metadata

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.ui.R

@Composable
fun MediaMetadataSections(
    fileRows: List<MediaMetadataDetailRow>,
    metadata: VisualMediaMetadata?,
    sectionTitle: String,
    cameraTitle: String,
    locationTitle: String
) {
    if (fileRows.isEmpty() && !imageHasExif(metadata)) return
    MediaMetadataSectionHeader(title = sectionTitle)
    fileRows.forEach { row ->
        MediaMetadataRow(label = row.label, value = row.value)
    }
    descriptiveMetadataRows(metadata).forEach { MediaMetadataRow(it.label, it.value) }

    val cameraRows = cameraMetadataRows(metadata)
    if (cameraRows.isNotEmpty()) {
        Spacer(modifier = Modifier.height(16.dp))
        MediaMetadataSectionHeader(title = cameraTitle)
        cameraRows.forEach { MediaMetadataRow(it.label, it.value) }
    }

    val locationRows = locationMetadataRows(metadata)
    if (locationRows.isNotEmpty()) {
        Spacer(modifier = Modifier.height(16.dp))
        MediaMetadataSectionHeader(title = locationTitle)
        locationRows.forEach { MediaMetadataRow(it.label, it.value) }
    }
}

@Composable
fun descriptiveMetadataRows(metadata: VisualMediaMetadata?): List<MediaMetadataDetailRow> {
    if (metadata == null) return emptyList()
    return listOfNotNull(
        metadata.description?.let { MediaMetadataDetailRow(stringResource(R.string.image_gallery_metadata_description), it) },
        metadata.userComment?.let { MediaMetadataDetailRow(stringResource(R.string.image_gallery_metadata_comment), it) },
        metadata.artist?.let { MediaMetadataDetailRow(stringResource(R.string.image_gallery_metadata_artist), it) },
        metadata.copyright?.let { MediaMetadataDetailRow(stringResource(R.string.image_gallery_metadata_copyright), it) }
    )
}

@Composable
fun cameraMetadataRows(metadata: VisualMediaMetadata?): List<MediaMetadataDetailRow> {
    if (metadata == null) return emptyList()
    val device = listOfNotNull(metadata.cameraMaker, metadata.cameraModel)
        .joinToString(" ")
        .takeIf(String::isNotEmpty)
    return listOfNotNull(
        device?.let { MediaMetadataDetailRow(stringResource(R.string.metadata_device), it) },
        metadata.lensModel?.let { MediaMetadataDetailRow(stringResource(R.string.metadata_lens), it) },
        metadata.exposureTime?.let { MediaMetadataDetailRow(stringResource(R.string.metadata_exposure_time), it) },
        metadata.fNumber?.let {
            MediaMetadataDetailRow(stringResource(R.string.metadata_aperture), stringResource(R.string.metadata_aperture_value, it.toString()))
        },
        metadata.iso?.let { MediaMetadataDetailRow(stringResource(R.string.metadata_iso), it.toString()) },
        metadata.focalLength?.let {
            MediaMetadataDetailRow(stringResource(R.string.metadata_focal_length), stringResource(R.string.metadata_focal_length_value, it.toString()))
        },
        metadata.whiteBalance?.let { MediaMetadataDetailRow(stringResource(R.string.metadata_white_balance), it) },
        metadata.flash?.let { MediaMetadataDetailRow(stringResource(R.string.metadata_flash), it) }
    )
}

@Composable
fun locationMetadataRows(metadata: VisualMediaMetadata?): List<MediaMetadataDetailRow> {
    val latitude = metadata?.latitude ?: return emptyList()
    val longitude = metadata.longitude ?: return emptyList()
    return listOfNotNull(
        MediaMetadataDetailRow(stringResource(R.string.metadata_coordinates), "${formatCoordinate(latitude)}, ${formatCoordinate(longitude)}"),
        metadata.altitude?.let {
            MediaMetadataDetailRow(stringResource(R.string.metadata_altitude), stringResource(R.string.metadata_altitude_value, it.toString()))
        }
    )
}

@Composable
fun MediaMetadataSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(vertical = 8.dp)
    )
}

@Composable
fun MediaMetadataRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.4f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(0.6f)
        )
    }
}
