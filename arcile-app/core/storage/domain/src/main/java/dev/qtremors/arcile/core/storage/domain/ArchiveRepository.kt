package dev.qtremors.arcile.core.storage.domain

interface ArchiveRepository {
    suspend fun listArchiveEntries(archivePath: String): Result<List<ArchiveEntryModel>> =
        unsupportedCapability(StorageCapability.ARCHIVE_LIST)

    suspend fun listArchiveEntries(
        archivePath: String,
        password: String?
    ): Result<List<ArchiveEntryModel>> = listArchiveEntries(archivePath)

    suspend fun listArchiveEntries(
        archivePath: String,
        password: String?,
        nameEncoding: ArchiveNameEncoding = ArchiveNameEncoding.UTF_8
    ): Result<List<ArchiveEntryModel>> = listArchiveEntries(archivePath, password)

    suspend fun getArchiveMetadata(archivePath: String): Result<ArchiveSummary> =
        unsupportedCapability(StorageCapability.ARCHIVE_METADATA)

    suspend fun getArchiveMetadata(
        archivePath: String,
        password: String?
    ): Result<ArchiveSummary> = getArchiveMetadata(archivePath)

    suspend fun getArchiveMetadata(
        archivePath: String,
        password: String?,
        nameEncoding: ArchiveNameEncoding = ArchiveNameEncoding.UTF_8
    ): Result<ArchiveSummary> = getArchiveMetadata(archivePath, password)

    suspend fun extractArchive(
        archivePath: String,
        destinationPath: String,
        entryPrefix: String? = null,
        password: String? = null,
        nameEncoding: ArchiveNameEncoding = ArchiveNameEncoding.UTF_8,
        resolutions: Map<String, ConflictResolution> = emptyMap(),
        onProgress: ((FileOperationProgress) -> Unit)? = null
    ): Result<Unit> = unsupportedCapability(StorageCapability.ARCHIVE_EXTRACT)

    /** Copies one file entry to [targetPath], an app-private path the caller owns, so it can be viewed. */
    suspend fun copyArchiveEntry(
        archivePath: String,
        entryPath: String,
        targetPath: String,
        password: String? = null,
        nameEncoding: ArchiveNameEncoding = ArchiveNameEncoding.UTF_8
    ): Result<Unit> = unsupportedCapability(StorageCapability.ARCHIVE_EXTRACT)

    suspend fun detectArchiveConflicts(
        archivePath: String,
        destinationPath: String,
        entryPrefix: String? = null,
        password: String? = null,
        nameEncoding: ArchiveNameEncoding = ArchiveNameEncoding.UTF_8
    ): Result<List<FileConflict>> =
        unsupportedCapability(StorageCapability.ARCHIVE_CONFLICT_DETECTION)

    suspend fun createArchive(
        sourcePaths: List<String>,
        destinationArchivePath: String,
        format: ArchiveFormat = ArchiveFormat.ZIP,
        password: String? = null,
        nameEncoding: ArchiveNameEncoding = ArchiveNameEncoding.UTF_8,
        compressionLevel: ArchiveCompressionLevel = ArchiveCompressionLevel.STORE,
        onProgress: ((FileOperationProgress) -> Unit)? = null
    ): Result<Unit> = unsupportedCapability(StorageCapability.ARCHIVE_CREATE)
}
