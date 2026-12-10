package dev.qtremors.arcile.core.operation

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Each kind of background file operation. Adding one: give it an executor in the operation service
 * and a branch in core:ui's `presentation`; the compiler points at both.
 *
 * [changesStorageUsage] is true when the result can move bytes between storage categories, so
 * Home and Storage refresh their totals after it finishes. A copy only adds bytes where the
 * originals already were counted, so it does not.
 */
@Serializable
enum class BulkFileOperationType(val changesStorageUsage: Boolean) {
    COPY(changesStorageUsage = false),
    MOVE(changesStorageUsage = true),
    TRASH(changesStorageUsage = true),
    DELETE(changesStorageUsage = true),
    SHRED(changesStorageUsage = true),
    @SerialName("CREATE_FAKE")
    CREATE_SYNTHETIC(changesStorageUsage = true),
    EXTRACT_ARCHIVE(changesStorageUsage = true),
    CREATE_ARCHIVE(changesStorageUsage = true),
    SAVE_TO_ARCILE_IMPORT(changesStorageUsage = true),
    /**
     * Renames each source to its entry in [BulkFileOperationRequest.renames], all or nothing.
     * A new extension can move a file to another category.
     */
    BATCH_RENAME(changesStorageUsage = true)
}
