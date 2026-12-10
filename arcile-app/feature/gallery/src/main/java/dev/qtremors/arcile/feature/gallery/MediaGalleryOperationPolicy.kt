package dev.qtremors.arcile.feature.gallery

import dev.qtremors.arcile.core.operation.BulkFileOperationType

internal val galleryTrackedOperationTypes = setOf(
    BulkFileOperationType.MOVE,
    BulkFileOperationType.COPY,
    BulkFileOperationType.CREATE_ARCHIVE,
    BulkFileOperationType.BATCH_RENAME
)

internal val galleryClipboardOperationTypes = setOf(
    BulkFileOperationType.MOVE,
    BulkFileOperationType.COPY
)
