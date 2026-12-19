package dev.qtremors.arcile.feature.browser.ui

import androidx.compose.runtime.Composable
import dev.qtremors.arcile.core.storage.domain.ArchiveCompressionLevel
import dev.qtremors.arcile.core.storage.domain.ArchiveFormat
import dev.qtremors.arcile.core.ui.archive.ArchiveExtractionChoice
import dev.qtremors.arcile.feature.browser.ArchiveExtractionTarget

@Composable
internal fun CreateArchiveDialog(
    defaultName: String, selectedCount: Int, destinationPath: String, existingNames: Set<String>,
    onDismiss: () -> Unit, onConfirm: (String, ArchiveFormat, ArchiveCompressionLevel, String?) -> Unit
) = dev.qtremors.arcile.core.ui.archive.CreateArchiveDialog(
    defaultName, selectedCount, destinationPath, existingNames, onDismiss, onConfirm
)

@Composable
internal fun ExtractArchiveDialog(
    archiveName: String,
    defaultDestinationPath: String,
    onDismiss: () -> Unit,
    onConfirm: (ArchiveExtractionTarget, String?) -> Unit,
    /** Only a chosen folder: for an archive opened from inside another one. */
    folderOnly: Boolean = false
) = dev.qtremors.arcile.core.ui.archive.ExtractArchiveDialog(
    archiveName, defaultDestinationPath, onDismiss,
    choices = if (folderOnly) listOf(ArchiveExtractionChoice.CUSTOM_FOLDER) else ArchiveExtractionChoice.entries,
    onConfirm = { target, path -> onConfirm(ArchiveExtractionTarget.valueOf(target.name), path) }
)
