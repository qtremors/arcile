package dev.qtremors.arcile.core.ui

import dev.qtremors.arcile.core.operation.BulkFileOperationRequest
import dev.qtremors.arcile.core.operation.BulkFileOperationType
import dev.qtremors.arcile.core.operation.OperationCompletionStatus
import dev.qtremors.arcile.core.presentation.UiText
import dev.qtremors.arcile.core.storage.domain.ClipboardOperation
import dev.qtremors.arcile.core.storage.domain.ConflictResolution
import org.junit.Assert.assertEquals
import org.junit.Test

class FileOperationFeedbackTest {
    @Test
    fun `clipboard feedback describes the initiating action`() {
        assertEquals(
            UiText.PluralResource(R.plurals.clipboard_copied_items, 2, listOf(2)),
            clipboardStoredFeedback(ClipboardOperation.COPY, 2).message
        )
        assertEquals(
            UiText.PluralResource(R.plurals.clipboard_cut_items, 1, listOf(1)),
            clipboardStoredFeedback(ClipboardOperation.CUT, 1).message
        )
    }

    @Test
    fun `terminal feedback uses status appropriate severity`() {
        val request = BulkFileOperationRequest(
            operationId = "operation",
            type = BulkFileOperationType.COPY,
            sourcePaths = listOf("/source.jpg"),
            destinationPath = "/Pictures"
        )

        assertEquals(
            ArcileFeedbackSeverity.Success,
            fileOperationFeedback(request, OperationCompletionStatus.SUCCESS).severity
        )
        assertEquals(
            ArcileFeedbackSeverity.Error,
            fileOperationFeedback(request, OperationCompletionStatus.FAILED).severity
        )
        assertEquals(
            ArcileFeedbackSeverity.Info,
            fileOperationFeedback(request, OperationCompletionStatus.CANCELLED).severity
        )
    }

    @Test
    fun `completion message does not count skipped conflicts as copied`() {
        fun copy(resolutions: Map<String, ConflictResolution>) = completedFileOperationMessage(
            BulkFileOperationRequest(
                operationId = "operation",
                type = BulkFileOperationType.COPY,
                sourcePaths = listOf("/a.txt", "/b.txt", "/c.txt"),
                destinationPath = "/Target",
                resolutions = resolutions
            )
        )

        assertEquals(
            UiText.PluralResource(R.plurals.file_operation_copied_items, 3, listOf(3)),
            copy(mapOf("/a.txt" to ConflictResolution.KEEP_BOTH))
        )
        assertEquals(
            UiText.PluralResource(R.plurals.file_operation_copied_items_skipped, 2, listOf(2, 1)),
            copy(mapOf("/b.txt" to ConflictResolution.SKIP))
        )
        assertEquals(
            UiText.PluralResource(R.plurals.file_operation_skipped_items, 3, listOf(3)),
            copy(listOf("/a.txt", "/b.txt", "/c.txt").associateWith { ConflictResolution.SKIP })
        )
    }

    @Test
    fun `extraction message names skipped files instead of counting the archive`() {
        fun extract(resolutions: Map<String, ConflictResolution>) = completedFileOperationMessage(
            BulkFileOperationRequest(
                operationId = "operation",
                type = BulkFileOperationType.EXTRACT_ARCHIVE,
                sourcePaths = listOf("/a.zip"),
                destinationPath = "/Target",
                resolutions = resolutions
            )
        )

        assertEquals(
            UiText.PluralResource(R.plurals.file_operation_extracted_items, 1, listOf(1)),
            extract(mapOf("/Target/x.txt" to ConflictResolution.REPLACE))
        )
        assertEquals(
            UiText.PluralResource(R.plurals.file_operation_extracted_skipped, 2, listOf(2)),
            extract(mapOf("/Target/x.txt" to ConflictResolution.SKIP, "/Target/y.txt" to ConflictResolution.SKIP))
        )
    }
}
