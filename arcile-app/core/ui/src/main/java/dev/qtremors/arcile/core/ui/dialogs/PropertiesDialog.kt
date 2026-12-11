package dev.qtremors.arcile.core.ui.dialogs

import dev.qtremors.arcile.core.ui.withTapHaptic
import dev.qtremors.arcile.core.runtime.runCatchingCancellable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import dev.qtremors.arcile.core.ui.theme.ExpressiveShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.storage.domain.PropertiesAccessStatus
import dev.qtremors.arcile.core.presentation.PropertiesUiModel
import dev.qtremors.arcile.core.ui.metadata.VisualMediaMetadata
import dev.qtremors.arcile.core.ui.metadata.MediaMetadataSectionHeader
import dev.qtremors.arcile.core.ui.metadata.cameraMetadataRows
import dev.qtremors.arcile.core.ui.metadata.locationMetadataRows
import dev.qtremors.arcile.core.ui.metadata.SharedImageMetadataReader
import dev.qtremors.arcile.core.ui.metadata.formatMediaResolution
import dev.qtremors.arcile.core.presentation.formatFileSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Date
import androidx.compose.material3.ButtonDefaults

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PropertiesDialog(
    properties: PropertiesUiModel?,
    isLoading: Boolean,
    onDismiss: () -> Unit,
    readLocalImageMetadata: Boolean = true,
    sourceImageMetadata: VisualMediaMetadata? = null
) {
    val context = LocalContext.current
    var localImageMetadata by remember(properties?.pathSummary, properties?.isSingleItem) {
        mutableStateOf<VisualMediaMetadata?>(null)
    }
    val shouldLoadImageMetadata = readLocalImageMetadata && properties?.isSingleImageProperty() == true

    LaunchedEffect(properties?.pathSummary, shouldLoadImageMetadata) {
        localImageMetadata = null
        val model = properties ?: return@LaunchedEffect
        if (!shouldLoadImageMetadata) return@LaunchedEffect
        localImageMetadata = withContext(Dispatchers.IO) {
            runCatchingCancellable {
                SharedImageMetadataReader.readMetadata(
                    context = context,
                    reference = model.pathSummary,
                    mimeType = model.mimeTypeSummary
                )
            }.getOrNull()
        }
    }
    val imageMetadata = sourceImageMetadata ?: localImageMetadata

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 560.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Column(
                modifier = Modifier.padding(start = 18.dp, top = 18.dp, end = 18.dp, bottom = 10.dp)
            ) {
                Text(
                    text = stringResource(R.string.properties_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (isLoading && properties == null) {
                    val loadingLabel = stringResource(R.string.properties_loading)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        LoadingIndicator(
                            modifier = Modifier.semantics { contentDescription = loadingLabel }
                        )
                    }
                } else {
                    val model = properties ?: return@Column
                    val isPartialTotal = model.accessStatus != PropertiesAccessStatus.Full
                    val formattedSize = if (isPartialTotal) {
                        stringResource(R.string.properties_size_partial, formatFileSize(context, model.totalBytes))
                    } else {
                        formatFileSize(context, model.totalBytes)
                    }
                    val dateTimeFormatter = dev.qtremors.arcile.core.ui.rememberDateTimeFormatter()
                    val modifiedText = model.newestModifiedAt?.let { dateTimeFormatter.format(Date(it)) }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 460.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        MediaMetadataSectionHeader(title = stringResource(R.string.viewer_metadata_file_information))
                        PropertiesRow(stringResource(R.string.properties_name), model.title)
                        PropertiesRow(
                            stringResource(R.string.properties_location),
                            // Location is the folder for every selection; the name sits in the row above.
                            if (model.isSingleItem) java.io.File(model.pathSummary).parent ?: model.pathSummary else model.pathSummary
                        )
                        modifiedText?.let { PropertiesRow(stringResource(R.string.properties_modified), it) }
                        imageMetadata?.dateTaken
                            ?.let { dev.qtremors.arcile.core.ui.metadata.formatMediaDate(it) { millis -> dateTimeFormatter.format(Date(millis)) } }
                            ?.let { PropertiesRow(stringResource(R.string.viewer_metadata_label_date_taken), it) }
                        imageMetadata?.let { metadata ->
                            formatMediaResolution(metadata.width, metadata.height)?.let {
                                PropertiesRow(stringResource(R.string.viewer_metadata_label_resolution), it)
                            }
                        }
                        val folderFileCount = model.folderFileCount
                        val folderTotalBytes = model.folderTotalBytes
                        if (model.isSingleItem && model.isDirectory == true && folderFileCount != null && folderTotalBytes != null) {
                            val fileCount = folderFileCount.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                            val folderCount = model.folderCount
                            PropertiesRow(
                                stringResource(R.string.properties_contains),
                                stringResource(
                                    R.string.properties_folder_contents,
                                    androidx.compose.ui.res.pluralStringResource(
                                        R.plurals.properties_file_count_value,
                                        fileCount,
                                        fileCount
                                    ),
                                    androidx.compose.ui.res.pluralStringResource(
                                        R.plurals.properties_folder_count_value,
                                        folderCount,
                                        folderCount
                                    ),
                                    if (isPartialTotal) {
                                        stringResource(R.string.properties_size_partial, formatFileSize(context, folderTotalBytes))
                                    } else {
                                        formatFileSize(context, folderTotalBytes)
                                    }
                                )
                            )
                        } else if (!model.isSingleItem) {
                            PropertiesRow(stringResource(R.string.properties_items), model.itemCount.toString())
                            PropertiesRow(stringResource(R.string.properties_files), model.fileCount.toString())
                            PropertiesRow(stringResource(R.string.properties_folders), model.folderCount.toString())
                            PropertiesRow(stringResource(R.string.properties_size), formattedSize)
                        } else {
                            PropertiesRow(stringResource(R.string.properties_size), formattedSize)
                        }
                        model.mimeTypeSummary?.let { PropertiesRow(stringResource(R.string.properties_type), it) }
                        model.extensionSummary?.let { PropertiesRow(stringResource(R.string.properties_extension), it.uppercase()) }
                        model.archiveSummary?.let { archive ->
                            PropertiesRow(stringResource(R.string.properties_archive_format), archive.format.displayName)
                            PropertiesRow(stringResource(R.string.properties_archive_entries), archive.entryCount.toString())
                            PropertiesRow(stringResource(R.string.properties_archive_files), archive.fileCount.toString())
                            PropertiesRow(stringResource(R.string.properties_archive_folders), archive.folderCount.toString())
                            PropertiesRow(stringResource(R.string.properties_uncompressed_size), formatFileSize(context, archive.totalUncompressedSize))
                            archive.compressionRatio?.let {
                                PropertiesRow(stringResource(R.string.properties_compression_ratio), stringResource(R.string.properties_percent_value, (it * 100).toInt()))
                            }
                        }
                        if (!model.isSingleItem) {
                            model.oldestModifiedAt?.let {
                                PropertiesRow(stringResource(R.string.properties_oldest_modified), dateTimeFormatter.format(Date(it)))
                            }
                        }
                        if (model.hiddenCount > 0) {
                            PropertiesRow(stringResource(R.string.properties_hidden_items), model.hiddenCount.toString())
                        }
                        if (model.accessStatus != PropertiesAccessStatus.Full) {
                            PropertiesRow(
                                stringResource(R.string.properties_access),
                                when (model.accessStatus) {
                                    PropertiesAccessStatus.Full -> stringResource(R.string.properties_access_full)
                                    PropertiesAccessStatus.Partial -> stringResource(R.string.properties_access_partial)
                                    PropertiesAccessStatus.Limited -> stringResource(R.string.properties_access_limited)
                                }
                            )
                        }

                        ImageExifSections(
                            metadata = imageMetadata,
                            cameraTitle = stringResource(R.string.image_gallery_metadata_camera_exif),
                            locationTitle = stringResource(R.string.viewer_metadata_location)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    FilledTonalButton(
                        onClick = withTapHaptic(onDismiss),
                        shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.ok))
                    }
                }
            }
        }
    }
}

@Composable
private fun ImageExifSections(
    metadata: VisualMediaMetadata?,
    cameraTitle: String,
    locationTitle: String
) {
    val cameraRows = cameraMetadataRows(metadata)
    if (cameraRows.isNotEmpty()) {
        Spacer(modifier = Modifier.height(10.dp))
        MediaMetadataSectionHeader(title = cameraTitle)
        cameraRows.forEach { PropertiesRow(it.label, it.value) }
    }

    val locationRows = locationMetadataRows(metadata)
    if (locationRows.isNotEmpty()) {
        Spacer(modifier = Modifier.height(10.dp))
        MediaMetadataSectionHeader(title = locationTitle)
        locationRows.forEach { PropertiesRow(it.label, it.value) }
    }
}

private fun PropertiesUiModel.isSingleImageProperty(): Boolean {
    if (!isSingleItem || isDirectory == true) return false
    val mime = mimeTypeSummary?.lowercase()
    if (mime?.startsWith("image/") == true) return true
    return extensionSummary?.lowercase() in setOf("jpg", "jpeg", "png", "webp", "heic", "heif", "gif", "bmp", "avif")
}

@Composable
private fun PropertiesRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.34f)
        )
        // Values can be selected and copied, a path above all.
        androidx.compose.foundation.text.selection.SelectionContainer(modifier = Modifier.weight(0.66f)) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
