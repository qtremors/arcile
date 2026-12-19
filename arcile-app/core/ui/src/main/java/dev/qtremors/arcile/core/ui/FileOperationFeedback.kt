package dev.qtremors.arcile.core.ui

import dev.qtremors.arcile.core.operation.BulkFileOperationRequest
import dev.qtremors.arcile.core.operation.BulkFileOperationType
import dev.qtremors.arcile.core.operation.OperationCompletionStatus
import dev.qtremors.arcile.core.presentation.OperationPresentationMapper
import dev.qtremors.arcile.core.presentation.UiText
import dev.qtremors.arcile.core.storage.domain.ClipboardOperation
import dev.qtremors.arcile.core.storage.domain.ConflictResolution

fun clipboardStoredFeedback(
    operation: ClipboardOperation,
    itemCount: Int
): ArcileFeedbackEvent = ArcileFeedbackEvent(
    message = UiText.PluralResource(
        resId = when (operation) {
            ClipboardOperation.COPY -> R.plurals.clipboard_copied_items
            ClipboardOperation.CUT -> R.plurals.clipboard_cut_items
        },
        quantity = itemCount,
        args = listOf(itemCount)
    ),
    severity = ArcileFeedbackSeverity.Info
)

fun fileOperationFeedback(
    request: BulkFileOperationRequest,
    status: OperationCompletionStatus,
    error: UiText? = null
): ArcileFeedbackEvent = ArcileFeedbackEvent(
    message = when (status) {
        OperationCompletionStatus.SUCCESS -> completedFileOperationMessage(request)
        OperationCompletionStatus.FAILED ->
            error ?: UiText.StringResource(R.string.error_file_operation_failed)
        OperationCompletionStatus.CANCELLED ->
            UiText.StringResource(R.string.file_operation_cancelled)
    },
    severity = when (status) {
        OperationCompletionStatus.SUCCESS -> ArcileFeedbackSeverity.Success
        OperationCompletionStatus.FAILED -> ArcileFeedbackSeverity.Error
        OperationCompletionStatus.CANCELLED -> ArcileFeedbackSeverity.Info
    }
)

fun completedFileOperationMessage(request: BulkFileOperationRequest): UiText {
    val count = OperationPresentationMapper.itemCount(request)
    // Skipped conflicts were never copied or moved, so the count says so instead of claiming them.
    val skipped = request.sourcePaths.count { request.resolutions[it] == ConflictResolution.SKIP }
    if (skipped > 0 && (request.type == BulkFileOperationType.COPY || request.type == BulkFileOperationType.MOVE)) {
        val done = count - skipped
        return when {
            done <= 0 -> UiText.PluralResource(R.plurals.file_operation_skipped_items, skipped, listOf(skipped))
            request.type == BulkFileOperationType.COPY ->
                UiText.PluralResource(R.plurals.file_operation_copied_items_skipped, done, listOf(done, skipped))
            else -> UiText.PluralResource(R.plurals.file_operation_moved_items_skipped, done, listOf(done, skipped))
        }
    }
    // An extraction's conflicts are files inside the archive, keyed by where they would have gone.
    val skippedEntries = request.resolutions.values.count { it == ConflictResolution.SKIP }
    if (request.type == BulkFileOperationType.EXTRACT_ARCHIVE && skippedEntries > 0) {
        return UiText.PluralResource(R.plurals.file_operation_extracted_skipped, skippedEntries, listOf(skippedEntries))
    }
    val pluralRes = request.type.presentation.completedMessage
    return UiText.PluralResource(pluralRes, count, listOf(count))
}
