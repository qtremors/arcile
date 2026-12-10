package dev.qtremors.arcile.core.ui

import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import dev.qtremors.arcile.core.operation.BulkFileOperationType

/**
 * Everything a screen shows for one kind of file operation: the progress pill, the notification,
 * the recovery banner and the completion message all read from here. A new operation type only
 * needs a branch below (the compiler asks for it) and an executor in the operation service.
 */
data class FileOperationPresentation(
    val icon: ImageVector,
    /** Tints the pill icon in the error color. */
    val isDestructive: Boolean,
    /** "Copying files"; the notification title and the recovery banner's operation name. */
    @StringRes val inProgressLabel: Int,
    /** "Copied %d items"; the message when the operation finishes. */
    @PluralsRes val completedMessage: Int,
    /** True when the pill names the work ("Creating archive") instead of counting items. */
    val pillUsesLabel: Boolean
)

val BulkFileOperationType.presentation: FileOperationPresentation
    get() = when (this) {
        BulkFileOperationType.COPY -> FileOperationPresentation(
            Icons.Default.ContentCopy, false,
            R.string.file_operation_copying_files, R.plurals.file_operation_copied_items, false
        )
        BulkFileOperationType.MOVE -> FileOperationPresentation(
            Icons.Default.ContentCut, false,
            R.string.file_operation_moving_files, R.plurals.file_operation_moved_items, false
        )
        BulkFileOperationType.TRASH -> FileOperationPresentation(
            Icons.Default.Delete, true,
            R.string.file_operation_moving_files_to_trash, R.plurals.file_operation_trashed_items, false
        )
        BulkFileOperationType.DELETE -> FileOperationPresentation(
            Icons.Default.Delete, true,
            R.string.file_operation_deleting_files, R.plurals.file_operation_deleted_items, false
        )
        BulkFileOperationType.SHRED -> FileOperationPresentation(
            Icons.Default.Delete, true,
            R.string.file_operation_shredding_files, R.plurals.file_operation_shredded_items, false
        )
        BulkFileOperationType.CREATE_SYNTHETIC -> FileOperationPresentation(
            Icons.Default.Extension, false,
            R.string.file_operation_creating_synthetic_file, R.plurals.file_operation_created_items, false
        )
        BulkFileOperationType.EXTRACT_ARCHIVE -> FileOperationPresentation(
            Icons.Default.Unarchive, false,
            R.string.file_operation_extracting_archive, R.plurals.file_operation_extracted_items, true
        )
        BulkFileOperationType.CREATE_ARCHIVE -> FileOperationPresentation(
            Icons.Default.FolderZip, false,
            R.string.file_operation_creating_archive, R.plurals.file_operation_archived_items, true
        )
        BulkFileOperationType.SAVE_TO_ARCILE_IMPORT -> FileOperationPresentation(
            Icons.Default.ContentPaste, false,
            R.string.save_to_arcile_title, R.plurals.file_operation_copied_items, true
        )
        BulkFileOperationType.BATCH_RENAME -> FileOperationPresentation(
            Icons.Default.DriveFileRenameOutline, false,
            R.string.file_operation_renaming_files, R.plurals.file_operation_renamed_items, false
        )
    }

/** Pill icon for the running operation, or for the clipboard while it waits to be pasted. */
fun fileOperationPillIcon(type: BulkFileOperationType?, isCut: Boolean): ImageVector =
    type?.presentation?.icon ?: if (isCut) Icons.Default.ContentCut else Icons.Default.ContentCopy

@Composable
fun fileOperationPillIconTint(type: BulkFileOperationType?): Color =
    if (type?.presentation?.isDestructive == true) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary

/** Pill title: the operation's name when it has one ("Creating archive"), else [countTitle]. */
@Composable
fun fileOperationPillTitle(type: BulkFileOperationType?, countTitle: @Composable () -> String): String {
    val presentation = type?.presentation
    return if (presentation?.pillUsesLabel == true) stringResource(presentation.inProgressLabel) else countTitle()
}
