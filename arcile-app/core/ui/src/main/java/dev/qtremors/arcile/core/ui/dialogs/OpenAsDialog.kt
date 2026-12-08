package dev.qtremors.arcile.core.ui.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import dev.qtremors.arcile.core.storage.domain.FileOpenAsType
import dev.qtremors.arcile.core.ui.ArcileChoiceRow
import dev.qtremors.arcile.core.ui.R

@Composable
fun OpenAsDialog(
    onSelect: (FileOpenAsType) -> Unit,
    onDismiss: () -> Unit
) {
    val types = FileOpenAsType.entries
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.open_as_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
            ) {
                types.forEachIndexed { index, type ->
                    ArcileChoiceRow(
                        title = stringResource(type.labelResource()),
                        selected = false,
                        onClick = { onSelect(type) },
                        icon = type.icon(),
                        index = index,
                        count = types.size,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.cancel)) }
        }
    )
}

private fun FileOpenAsType.labelResource(): Int = when (this) {
    FileOpenAsType.IMAGE -> R.string.open_as_image
    FileOpenAsType.VIDEO -> R.string.open_as_video
    FileOpenAsType.AUDIO -> R.string.open_as_audio
    FileOpenAsType.DOCUMENT -> R.string.open_as_document
    FileOpenAsType.ARCHIVE -> R.string.open_as_archive
    FileOpenAsType.TEXT -> R.string.open_as_text
    FileOpenAsType.OTHER -> R.string.open_as_other
}

private fun FileOpenAsType.icon(): ImageVector = when (this) {
    FileOpenAsType.IMAGE -> Icons.Default.Image
    FileOpenAsType.VIDEO -> Icons.Default.Movie
    FileOpenAsType.AUDIO -> Icons.Default.MusicNote
    FileOpenAsType.DOCUMENT -> Icons.Default.Description
    FileOpenAsType.ARCHIVE -> Icons.Default.FolderZip
    FileOpenAsType.TEXT -> Icons.Default.TextFields
    FileOpenAsType.OTHER -> Icons.AutoMirrored.Filled.InsertDriveFile
}
