package dev.qtremors.arcile.feature.gallery

import dev.qtremors.arcile.core.ui.withTapHaptic
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.storage.domain.FileModel
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.metadata.MediaMetadataDetailLabels
import dev.qtremors.arcile.core.ui.metadata.MediaMetadataDetailRow
import dev.qtremors.arcile.core.ui.metadata.MediaMetadataSections
import dev.qtremors.arcile.core.ui.metadata.ImageMetadataUpdate
import dev.qtremors.arcile.core.ui.metadata.buildMediaMetadataDetailRows
import dev.qtremors.arcile.core.ui.metadata.imageHasExif
import androidx.compose.material3.IconButtonDefaults

internal typealias MetadataDetailLabels = MediaMetadataDetailLabels
internal typealias MetadataDetailRow = MediaMetadataDetailRow

internal fun buildMetadataDetailRows(
    file: FileModel,
    metadata: GalleryFileMetadata?,
    labels: MetadataDetailLabels,
    context: android.content.Context,
    dateText: String? = formatViewerDateTime(file.lastModified),
    fileSizeFormatter: ((Long) -> String)? = null
): List<MetadataDetailRow> = buildMediaMetadataDetailRows(
    title = file.name,
    reference = file.reference,
    size = file.size,
    lastModifiedText = dateText,
    mimeType = file.mimeType,
    extension = file.extension,
    metadata = metadata,
    labels = labels,
    isUriReference = false,
    context = context,
    fileSizeFormatter = fileSizeFormatter
).let { rows ->
    val uri = file.nodeRef.contentUri?.takeIf { it.isNotBlank() } ?: return@let rows
    val pathIndex = rows.indexOfFirst { it.label == labels.path }.takeIf { it >= 0 } ?: rows.size
    rows.toMutableList().apply {
        add(pathIndex, MetadataDetailRow(labels.uri, uri))
    }
}

@Composable
internal fun MetadataSheet(
    file: FileModel,
    metadata: GalleryFileMetadata?,
    isSaving: Boolean,
    metadataRevision: Long,
    onSaveMetadata: (ImageMetadataUpdate) -> Unit,
    onEraseMetadata: () -> Unit,
    onDismiss: () -> Unit
) {
    var isEditing by rememberSaveable(file.reference) { mutableStateOf(false) }
    var revisionAtEditStart by rememberSaveable(file.reference) { mutableLongStateOf(metadataRevision) }
    val canEdit = metadata?.isEditable == true

    LaunchedEffect(metadataRevision) {
        if (metadataRevision > revisionAtEditStart) {
            isEditing = false
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = withTapHaptic(onDismiss),
                    shapes = IconButtonDefaults.shapes()
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.action_close),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = stringResource(R.string.viewer_metadata_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )

                val hasExif = remember(metadata) { imageHasExif(metadata) }

                if (!isEditing && canEdit) {
                    IconButton(
                        onClick = withTapHaptic {
                            revisionAtEditStart = metadataRevision
                            isEditing = true
                        },
                        shapes = IconButtonDefaults.shapes()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = stringResource(R.string.image_gallery_metadata_edit),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                if (!isEditing && hasExif && canEdit) {
                    IconButton(
                        onClick = withTapHaptic(onEraseMetadata),
                        shapes = IconButtonDefaults.shapes()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = stringResource(R.string.image_gallery_metadata_erase),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            if (isEditing) {
                MetadataEditor(
                    metadata = metadata,
                    isSaving = isSaving,
                    onCancel = { isEditing = false },
                    onSave = onSaveMetadata,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            } else {
                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 24.dp)
                ) {
                    item {
                        val labels = MetadataDetailLabels(
                            title = stringResource(R.string.viewer_metadata_label_title),
                            date = stringResource(R.string.viewer_metadata_label_date),
                            dateTaken = stringResource(R.string.viewer_metadata_label_date_taken),
                            resolution = stringResource(R.string.viewer_metadata_label_resolution),
                            size = stringResource(R.string.viewer_metadata_label_size),
                            uri = stringResource(R.string.viewer_metadata_label_uri),
                            path = stringResource(R.string.viewer_metadata_label_path),
                            mimeType = stringResource(R.string.viewer_metadata_label_mime_type),
                            extension = stringResource(R.string.viewer_metadata_label_extension),
                            aspectRatio = stringResource(R.string.viewer_metadata_label_aspect_ratio)
                        )
                        val formattedDateTaken = metadata?.dateTaken?.let { dt ->
                            val parts = dt.trim().split(' ')
                            val datePart = parts.firstOrNull() ?: ""
                            val timePart = parts.getOrNull(1) ?: ""
                            if (datePart.isBlank()) {
                                dt
                            } else {
                                val formattedDate = datePart.replace(':', '-')
                                if (timePart.isNotBlank()) "$formattedDate $timePart" else formattedDate
                            }
                        }
                        val displayMetadata = metadata?.copy(dateTaken = formattedDateTaken)
                        val context = androidx.compose.ui.platform.LocalContext.current
                        MediaMetadataSections(
                            fileRows = buildMetadataDetailRows(file, displayMetadata, labels, context = context),
                            metadata = displayMetadata,
                            sectionTitle = stringResource(R.string.viewer_metadata_file_information),
                            cameraTitle = stringResource(R.string.image_gallery_metadata_camera_exif),
                            locationTitle = stringResource(R.string.viewer_metadata_location)
                        )
                    }

                    if (!canEdit) {
                        item {
                            Text(
                                text = stringResource(R.string.image_gallery_metadata_read_only),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 16.dp)
                            )
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(32.dp))
                    }
                }
            }
        }
    }
}
