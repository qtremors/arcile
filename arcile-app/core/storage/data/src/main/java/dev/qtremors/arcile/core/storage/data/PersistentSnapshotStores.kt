package dev.qtremors.arcile.core.storage.data

import dev.qtremors.arcile.core.storage.data.db.RecentFilesSnapshotDao
import dev.qtremors.arcile.core.storage.data.db.RecentFilesSnapshotEntity
import dev.qtremors.arcile.core.storage.data.db.StorageCleanerSnapshotDao
import dev.qtremors.arcile.core.storage.data.db.StorageCleanerSnapshotEntity
import dev.qtremors.arcile.core.storage.data.db.StorageUsageSnapshotDao
import dev.qtremors.arcile.core.storage.data.db.StorageUsageSnapshotEntity
import dev.qtremors.arcile.core.storage.domain.FileModel
import dev.qtremors.arcile.core.storage.domain.CachedStorageCleanerResult
import dev.qtremors.arcile.core.storage.domain.CleanerGroupType
import dev.qtremors.arcile.core.storage.domain.StorageCleanerResult
import dev.qtremors.arcile.core.storage.domain.StorageCleanerRules
import dev.qtremors.arcile.core.storage.domain.StorageCleanerScanLimits
import dev.qtremors.arcile.core.storage.domain.StorageScope
import dev.qtremors.arcile.core.storage.domain.StorageUsageNode
import dev.qtremors.arcile.core.storage.domain.StorageUsageScanLimits
import dev.qtremors.arcile.core.runtime.di.ArcileDispatchers
import java.io.File
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Singleton
class RecentFilesSnapshotStore @Inject constructor(
    private val dao: RecentFilesSnapshotDao,
    private val dispatchers: ArcileDispatchers = ArcileDispatchers.Standard
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun get(
        scope: StorageScope,
        limit: Int,
        minTimestamp: Long,
        allowPreviousWindow: Boolean = false
    ): List<FileModel>? = withContext(dispatchers.io) {
        val entity = dao.get(key(scope, limit, minTimestamp))
            ?: (if (allowPreviousWindow) dao.latest(prefix(scope, limit)) else null)
            ?: return@withContext null
        runCatchingPreservingCancellation {
            json.decodeFromString<List<CachedFileModel>>(entity.payloadJson).map { it.toDomain() }
                .let { files ->
                    if (allowPreviousWindow) files.filter { it.lastModified >= minTimestamp }.take(limit) else files
                }
        }.getOrNull()
    }

    suspend fun put(scope: StorageScope, limit: Int, minTimestamp: Long, files: List<FileModel>) = withContext(dispatchers.io) {
        val cachedAt = System.currentTimeMillis()
        dao.upsertAndPrune(
            RecentFilesSnapshotEntity(
                key = key(scope, limit, minTimestamp),
                payloadJson = json.encodeToString(files.map { CachedFileModel.from(it) }),
                cachedAt = cachedAt
            ),
            prefix(scope, limit),
            cachedAt - RECENT_SNAPSHOT_RETENTION_MS
        )
    }

    suspend fun clear() = withContext(dispatchers.io) {
        dao.clear()
    }

    private fun key(scope: StorageScope, limit: Int, minTimestamp: Long): String =
        "${prefix(scope, limit)}${minTimestamp.normalizedRecentWindow()}"

    private fun prefix(scope: StorageScope, limit: Int): String =
        "recent:${scope.cacheKey()}:$limit:"
}

private fun Long.normalizedRecentWindow(): Long =
    if (this <= 0L) 0L else this / RECENT_WINDOW_BUCKET_MS

private const val RECENT_WINDOW_BUCKET_MS = 24L * 60L * 60L * 1000L
private const val RECENT_SNAPSHOT_RETENTION_MS = 8L * RECENT_WINDOW_BUCKET_MS

@Singleton
class StorageUsageSnapshotStore @Inject constructor(
    private val dao: StorageUsageSnapshotDao,
    private val dispatchers: ArcileDispatchers = ArcileDispatchers.Standard
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun get(rootPath: String, limits: StorageUsageScanLimits): StorageUsageNode? = withContext(dispatchers.io) {
        val entity = dao.get(key(rootPath, limits)) ?: return@withContext null
        runCatchingPreservingCancellation { json.decodeFromString<CachedStorageUsageNode>(entity.payloadJson).toDomain() }.getOrNull()
    }

    suspend fun put(rootPath: String, limits: StorageUsageScanLimits, root: StorageUsageNode) = withContext(dispatchers.io) {
        val normalizedRoot = File(rootPath).absolutePath
        dao.upsert(
            StorageUsageSnapshotEntity(
                key = key(normalizedRoot, limits),
                rootPath = normalizedRoot,
                payloadJson = json.encodeToString(CachedStorageUsageNode.from(root)),
                cachedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun invalidate(paths: Collection<String>) = withContext(dispatchers.io) {
        if (paths.isEmpty()) {
            dao.clear()
        } else {
            paths.map { File(it).absolutePath.trimEnd(File.separatorChar) }.distinct().forEach { path ->
                dao.deleteForRoot(path, "$path${File.separator}%")
            }
        }
    }

    private fun key(rootPath: String, limits: StorageUsageScanLimits): String =
        "usage:${File(rootPath).absolutePath}:${limits.maxDepth}:${limits.maxChildrenPerFolder}:" +
            "${limits.minChildShare}:${limits.maxVisitedNodes}:${limits.maxScanDurationMillis}"
}

@Singleton
class StorageCleanerSnapshotStore @Inject constructor(
    private val dao: StorageCleanerSnapshotDao,
    private val dispatchers: ArcileDispatchers = ArcileDispatchers.Standard
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun get(
        rootPaths: List<String>,
        limits: StorageCleanerScanLimits,
        rules: StorageCleanerRules,
        groupTypes: Set<CleanerGroupType> = CleanerGroupType.entries.toSet()
    ): CachedStorageCleanerResult? = withContext(dispatchers.io) {
        val entity = dao.get(key(rootPaths, limits, rules, groupTypes)) ?: return@withContext null
        // Both sides are already absolute storage paths; File() would rewrite them off-device.
        val ignoredPaths = rules.normalized().ignoredPaths.map { it.removeSuffix("/") }
        runCatchingPreservingCancellation {
            CachedStorageCleanerResult(
                // Ignored files aren't part of the key, so one ignore doesn't discard every saved scan.
                result = json.decodeFromString<CachedCleanerResult>(entity.payloadJson).toDomain()
                    .withoutCandidates { path -> ignoredPaths.any { path == it || path.startsWith("$it/") } },
                cachedAt = entity.cachedAt
            )
        }.getOrNull()
    }

    suspend fun put(
        rootPaths: List<String>,
        limits: StorageCleanerScanLimits,
        rules: StorageCleanerRules,
        groupTypes: Set<CleanerGroupType> = CleanerGroupType.entries.toSet(),
        result: StorageCleanerResult
    ) = withContext(dispatchers.io) {
        dao.upsert(
            StorageCleanerSnapshotEntity(
                key = key(rootPaths, limits, rules, groupTypes),
                rootPathsKey = rootPathsKey(rootPaths),
                payloadJson = json.encodeToString(CachedCleanerResult.from(result)),
                cachedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun clear() = withContext(dispatchers.io) {
        dao.clear()
    }

    suspend fun invalidate(paths: Collection<String>) = withContext(dispatchers.io) {
        val normalizedPaths = paths.mapTo(hashSetOf()) { File(it).absolutePath }
        if (normalizedPaths.isEmpty()) {
            dao.markAllStale()
            return@withContext
        }
        dao.getAll().forEach { entity ->
            val cached = runCatchingPreservingCancellation {
                json.decodeFromString<CachedCleanerResult>(entity.payloadJson).toDomain()
            }.getOrNull() ?: return@forEach
            val updated = cached.withoutCandidates { it in normalizedPaths }
            dao.upsert(
                entity.copy(
                    payloadJson = json.encodeToString(CachedCleanerResult.from(updated)),
                    cachedAt = 0L
                )
            )
        }
    }

    /**
     * Only the rules of the sections a result holds go into its key: changing Filename Versions
     * rules used to discard every other section's saved scan. Ignored files are applied on read.
     */
    private fun key(
        rootPaths: List<String>,
        limits: StorageCleanerScanLimits,
        rules: StorageCleanerRules,
        groupTypes: Set<CleanerGroupType>
    ): String =
        "cleaner:v3:${rootPathsKey(rootPaths)}:${groupTypes.map { it.name }.sorted().joinToString(",")}:" +
            "${limits.maxFiles}:${limits.maxDepth}:${limits.maxCandidatesPerGroup}:" +
            "${limits.largeFileThresholdBytes}:${limits.oldDownloadAgeMs}:${rules.normalized().sectionsHash(groupTypes)}"

    private fun rootPathsKey(rootPaths: List<String>): String =
        rootPaths.map { File(it).absolutePath }.distinct().sorted().joinToString("|")

    private fun StorageCleanerRules.sectionsHash(groupTypes: Set<CleanerGroupType>): String =
        Json.encodeToString(groupTypes.sortedBy { it.name }.map(::section)).sha256()
}

/** Drops matching candidates; duplicate sets and version families left with one member go too. */
private fun StorageCleanerResult.withoutCandidates(drop: (String) -> Boolean): StorageCleanerResult = copy(
    groups = groups.map { group ->
        val remaining = group.candidates.filterNot { drop(it.absolutePath) }
        group.copy(
            candidates = if (
                group.type == CleanerGroupType.Duplicates ||
                group.type == CleanerGroupType.FilenameVersions
            ) {
                remaining.groupBy {
                    it.duplicateGroupKey ?: it.filenameVersionMetadata?.familyKey ?: it.absolutePath
                }
                    .values
                    .filter { it.size > 1 }
                    .flatten()
            } else {
                remaining
            }
        )
    }
)

internal fun StorageScope.cacheKey(): String =
    when (this) {
        StorageScope.AllStorage -> "all"
        is StorageScope.Volume -> "volume:$volumeId"
        is StorageScope.Path -> "path:$volumeId:$absolutePath"
        is StorageScope.Category -> "category:${volumeId.orEmpty()}:$categoryName"
    }

private fun String.sha256(): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(toByteArray())
    return digest.joinToString("") { "%02x".format(it) }
}

