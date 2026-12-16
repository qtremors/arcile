package dev.qtremors.arcile.feature.activitylog.ui

import android.text.format.DateUtils
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.HighlightOff
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import dev.qtremors.arcile.core.storage.domain.ActivityLogEntry
import dev.qtremors.arcile.core.storage.domain.isPrimaryStorageRoot
import dev.qtremors.arcile.core.storage.domain.ActivityLogPage
import dev.qtremors.arcile.core.storage.domain.ActivityLogOperationStatus
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.category.storagePathLabel
import dev.qtremors.arcile.core.ui.theme.expressiveSegmentedShapes

@Composable
internal fun ActivityLogRow(
    entry: ActivityLogEntry,
    index: Int,
    count: Int,
    modifier: Modifier = Modifier
) {
    val shapes = expressiveSegmentedShapes(index, count)
    when (entry) {
        is ActivityLogEntry.FolderOpened -> FolderOpenedRow(entry, shapes, modifier)
        is ActivityLogEntry.FileOpened -> FileOpenedRow(entry, shapes, modifier)
        is ActivityLogEntry.PageVisited -> PageVisitedRow(entry, shapes, modifier)
        is ActivityLogEntry.FileOperation -> FileOperationRow(entry, shapes, modifier)
    }
}

/** Activity rows are records, not actions: the non-interactive segmented row. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ActivityRow(
    shapes: ListItemShapes,
    modifier: Modifier,
    icon: ImageVector,
    title: String,
    supporting: String,
    supportingMaxLines: Int,
    timestampMillis: Long
) {
    SegmentedListItem(
        shapes = shapes,
        modifier = modifier,
        // A wrapped path would otherwise top-align its row and break the line of icons and times.
        verticalAlignment = Alignment.CenterVertically,
        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        leadingContent = { Icon(icon, contentDescription = null) },
        supportingContent = {
            Text(text = supporting, maxLines = supportingMaxLines, overflow = TextOverflow.Ellipsis)
        },
        trailingContent = {
            Text(activityTime(timestampMillis), style = MaterialTheme.typography.labelSmall)
        }
    ) {
        Text(title)
    }
}

@Composable
private fun FileOpenedRow(entry: ActivityLogEntry.FileOpened, shapes: ListItemShapes, modifier: Modifier) {
    ActivityRow(
        shapes = shapes,
        modifier = modifier,
        icon = Icons.AutoMirrored.Filled.InsertDriveFile,
        title = entry.path.displayName(),
        supporting = "${stringResource(R.string.activity_log_file_opened)} • ${storagePathLabel(entry.path)}",
        supportingMaxLines = 2,
        timestampMillis = entry.timestampMillis
    )
}

@Composable
private fun FolderOpenedRow(entry: ActivityLogEntry.FolderOpened, shapes: ListItemShapes, modifier: Modifier) {
    ActivityRow(
        shapes = shapes,
        modifier = modifier,
        icon = Icons.Default.FolderOpen,
        title = if (isPrimaryStorageRoot(entry.path)) {
            stringResource(R.string.internal_storage)
        } else {
            entry.path.displayName()
        },
        supporting = "${stringResource(R.string.activity_log_folder_opened)} • ${storagePathLabel(entry.path)}",
        supportingMaxLines = 2,
        timestampMillis = entry.timestampMillis
    )
}

@Composable
private fun PageVisitedRow(entry: ActivityLogEntry.PageVisited, shapes: ListItemShapes, modifier: Modifier) {
    ActivityRow(
        shapes = shapes,
        modifier = modifier,
        icon = Icons.Default.History,
        title = stringResource(entry.page.activityLogPageNameRes()),
        supporting = listOfNotNull(
            stringResource(R.string.activity_log_page_visited),
            entry.detail?.takeIf(String::isNotBlank)
        ).joinToString(" • "),
        supportingMaxLines = 2,
        timestampMillis = entry.timestampMillis
    )
}

@Composable
private fun FileOperationRow(entry: ActivityLogEntry.FileOperation, shapes: ListItemShapes, modifier: Modifier) {
    ActivityRow(
        shapes = shapes,
        modifier = modifier,
        icon = operationStatusIcon(entry.status),
        title = operationTitle(entry.operationType, entry.status),
        supporting = operationDescription(entry),
        supportingMaxLines = 3,
        timestampMillis = entry.timestampMillis
    )
}

@Composable
private fun operationTitle(type: String, status: ActivityLogOperationStatus): String =
    stringResource(
        R.string.activity_log_operation_title,
        stringResource(type.activityLogOperationNameRes()),
        stringResource(status.activityLogStatusRes())
    )

@Composable
private fun operationDescription(entry: ActivityLogEntry.FileOperation): String {
    val sourceText = pluralStringResource(
        R.plurals.activity_log_source_count,
        entry.sourceCount,
        entry.sourceCount
    )
    val destination = entry.destinationPath
    return when {
        !entry.errorMessage.isNullOrBlank() -> "$sourceText\n${entry.errorMessage}"
        !destination.isNullOrBlank() -> "$sourceText\n${storagePathLabel(destination)}"
        else -> sourceText
    }
}

@Composable
private fun activityTime(timestampMillis: Long): String {
    val now = System.currentTimeMillis()
    // Minute granularity would read "0 minutes ago" for the last minute.
    return if (now - timestampMillis in 0 until DateUtils.MINUTE_IN_MILLIS) {
        stringResource(R.string.activity_log_just_now)
    } else {
        DateUtils.getRelativeTimeSpanString(timestampMillis, now, DateUtils.MINUTE_IN_MILLIS).toString()
    }
}

private fun operationStatusIcon(status: ActivityLogOperationStatus): ImageVector = when (status) {
    ActivityLogOperationStatus.RUNNING -> Icons.Default.HourglassTop
    ActivityLogOperationStatus.COMPLETED -> Icons.Default.CheckCircle
    ActivityLogOperationStatus.FAILED -> Icons.Default.ErrorOutline
    ActivityLogOperationStatus.CANCELLED -> Icons.Default.HighlightOff
}

internal fun ActivityLogOperationStatus.activityLogStatusRes(): Int = when (this) {
    ActivityLogOperationStatus.RUNNING -> R.string.activity_log_status_running
    ActivityLogOperationStatus.COMPLETED -> R.string.activity_log_status_completed
    ActivityLogOperationStatus.FAILED -> R.string.activity_log_status_failed
    ActivityLogOperationStatus.CANCELLED -> R.string.activity_log_status_cancelled
}

internal fun String.activityLogOperationNameRes(): Int = when (this) {
    "COPY" -> R.string.activity_log_operation_copy
    "MOVE" -> R.string.activity_log_operation_move
    "TRASH" -> R.string.activity_log_operation_trash
    "DELETE" -> R.string.activity_log_operation_delete
    "SHRED" -> R.string.activity_log_operation_shred
    "CREATE_FAKE" -> R.string.activity_log_operation_create_synthetic
    "EXTRACT_ARCHIVE" -> R.string.activity_log_operation_extract_archive
    "CREATE_ARCHIVE" -> R.string.activity_log_operation_create_archive
    "CREATE_FOLDER" -> R.string.activity_log_operation_create_folder
    "CREATE_FILE" -> R.string.activity_log_operation_create_file
    "RENAME" -> R.string.activity_log_operation_rename
    "BATCH_RENAME" -> R.string.activity_log_operation_batch_rename
    "SAVE_TO_ARCILE_IMPORT" -> R.string.save_to_arcile_title
    "RESTORE" -> R.string.activity_log_operation_restore
    "EMPTY_TRASH" -> R.string.activity_log_operation_empty_trash
    else -> R.string.activity_log_operation_unknown
}

internal fun ActivityLogPage.activityLogPageNameRes(): Int = when (this) {
    ActivityLogPage.HOME -> R.string.activity_log_page_home
    ActivityLogPage.BROWSER -> R.string.activity_log_page_browser
    ActivityLogPage.CATEGORY -> R.string.activity_log_page_category
    ActivityLogPage.TOOLS -> R.string.activity_log_page_tools
    ActivityLogPage.ACTIVITY -> R.string.activity_log_page_activity
    ActivityLogPage.ONLY_FILES -> R.string.activity_log_page_only_files
    ActivityLogPage.SETTINGS -> R.string.activity_log_page_settings
    ActivityLogPage.PLUGINS -> R.string.activity_log_page_plugins
    ActivityLogPage.TRASH -> R.string.activity_log_page_trash
    ActivityLogPage.RECENT_FILES -> R.string.activity_log_page_recent_files
    ActivityLogPage.IMAGE_GALLERY -> R.string.activity_log_page_image_gallery
    ActivityLogPage.IMAGE_VIEWER -> R.string.activity_log_page_image_viewer
    ActivityLogPage.VIDEO_VIEWER -> R.string.activity_log_page_video_viewer
    ActivityLogPage.AUDIO_LIBRARY -> R.string.activity_log_page_audio_library
    ActivityLogPage.DOCUMENT_LIBRARY -> R.string.activity_log_page_document_library
    ActivityLogPage.APK_LIBRARY -> R.string.activity_log_page_apk_library
    ActivityLogPage.STORAGE_DASHBOARD -> R.string.activity_log_page_storage_dashboard
    ActivityLogPage.STORAGE_CLEANER -> R.string.activity_log_page_storage_cleaner
    ActivityLogPage.STORAGE_MANAGEMENT -> R.string.activity_log_page_storage_management
    ActivityLogPage.QUICK_ACCESS -> R.string.activity_log_page_quick_access
    ActivityLogPage.ARCHIVE_VIEWER -> R.string.activity_log_page_archive_viewer
    ActivityLogPage.ABOUT -> R.string.activity_log_page_about
    ActivityLogPage.LICENSES -> R.string.activity_log_page_licenses
}

/** The internal storage root, which would otherwise be titled "0". */

private fun String.displayName(): String =
    trimEnd('/').substringAfterLast('/').ifBlank { this }
