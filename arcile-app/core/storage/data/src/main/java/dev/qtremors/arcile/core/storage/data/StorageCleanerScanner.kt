package dev.qtremors.arcile.core.storage.data

import dev.qtremors.arcile.core.runtime.di.ArcileDispatchers
import dev.qtremors.arcile.core.storage.domain.CachedStorageCleanerResult
import dev.qtremors.arcile.core.storage.domain.CleanerCandidate
import dev.qtremors.arcile.core.storage.domain.CleanerGroup
import dev.qtremors.arcile.core.storage.domain.CleanerGroupType
import dev.qtremors.arcile.core.storage.domain.CleanerRiskLevel
import dev.qtremors.arcile.core.storage.domain.CleanerRiskReason
import dev.qtremors.arcile.core.storage.domain.FileCategories
import dev.qtremors.arcile.core.storage.domain.StorageCleanerResult
import dev.qtremors.arcile.core.storage.domain.StorageCleanerRules
import dev.qtremors.arcile.core.storage.domain.StorageCleanerScanLimits
import dev.qtremors.arcile.core.storage.domain.StorageCleanerScanner
import dev.qtremors.arcile.core.storage.domain.StorageCleanerScanPhase
import dev.qtremors.arcile.core.storage.domain.StorageCleanerScanProgress
import dev.qtremors.arcile.core.storage.domain.StorageCleanerScanUpdate
import dev.qtremors.arcile.core.storage.domain.FilenameVersionMetadata
import dev.qtremors.arcile.core.vault.domain.OnlyFilesVaultFormat
import java.io.File
import java.io.RandomAccessFile
import java.security.MessageDigest
import java.util.Locale
import java.util.PriorityQueue
import javax.inject.Inject
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

class DefaultStorageCleanerScanner(
    private val dispatchers: ArcileDispatchers,
    private val snapshotStore: StorageCleanerSnapshotStore? = null,
    private val apkPackageResolver: (String) -> Pair<String, Long>? = { CleanerApkVersionReader.extractApkPackageInfo(it) }
) : StorageCleanerScanner {

    @Inject
    constructor(
        dispatchers: ArcileDispatchers,
        snapshotStore: StorageCleanerSnapshotStore
    ) : this(dispatchers, snapshotStore, { CleanerApkVersionReader.extractApkPackageInfo(it) })
    override suspend fun cachedScan(
        rootPaths: List<String>,
        limits: StorageCleanerScanLimits,
        rules: StorageCleanerRules
    ): StorageCleanerResult? =
        cachedScanWithMetadata(rootPaths, limits, rules)?.result

    override suspend fun cachedScanWithMetadata(
        rootPaths: List<String>,
        limits: StorageCleanerScanLimits,
        rules: StorageCleanerRules
    ): CachedStorageCleanerResult? =
        cachedScanForGroups(rootPaths, CleanerGroupType.entries.toSet(), limits, rules)

    override suspend fun cachedScanForGroups(
        rootPaths: List<String>,
        groupTypes: Set<CleanerGroupType>,
        limits: StorageCleanerScanLimits,
        rules: StorageCleanerRules
    ): CachedStorageCleanerResult? = withContext(dispatchers.storage) {
        val store = snapshotStore ?: return@withContext null
        val allGroups = CleanerGroupType.entries.toSet()
        val cached = (
            store.get(rootPaths, limits, rules, groupTypes)
                ?: if (groupTypes != allGroups) store.get(rootPaths, limits, rules, allGroups) else null
            ) ?: return@withContext null
        cached.copy(
            result = cached.result.copy(
                groups = cached.result.groups.filter { it.type in groupTypes }
            ).withoutStaleCandidates()
        )
    }

    override suspend fun protectedCleanerPaths(paths: Collection<String>): Set<String> =
        withContext(dispatchers.storage) {
            OnlyFilesVaultFormat.pathsInsideVault(paths)
        }

    override suspend fun scan(
        rootPaths: List<String>,
        now: Long,
        limits: StorageCleanerScanLimits,
        rules: StorageCleanerRules
    ): StorageCleanerResult = withContext(dispatchers.storage) {
        performScan(
            rootPaths = rootPaths,
            now = now,
            limits = limits,
            rules = rules,
            requestedGroups = CleanerGroupType.entries.toSet(),
            onUpdate = {}
        )
    }

    override fun scanUpdates(
        rootPaths: List<String>,
        now: Long,
        limits: StorageCleanerScanLimits,
        rules: StorageCleanerRules
    ): Flow<StorageCleanerScanUpdate> =
        scanGroupUpdates(rootPaths, CleanerGroupType.entries.toSet(), now, limits, rules)

    override fun scanGroupUpdates(
        rootPaths: List<String>,
        groupTypes: Set<CleanerGroupType>,
        now: Long,
        limits: StorageCleanerScanLimits,
        rules: StorageCleanerRules
    ): Flow<StorageCleanerScanUpdate> = flow {
        val requestedGroups = groupTypes.ifEmpty { CleanerGroupType.entries.toSet() }
        val result = performScan(rootPaths, now, limits, rules, requestedGroups) { update -> emit(update) }
        emit(
            StorageCleanerScanUpdate(
                progress = StorageCleanerScanProgress(
                    phase = StorageCleanerScanPhase.Complete,
                    scannedFiles = result.scannedFiles,
                    progressFraction = 1f,
                    estimatedRemainingMillis = 0L,
                    completedGroups = requestedGroups
                ),
                result = result
            )
        )
    }.flowOn(dispatchers.storage)

    override suspend fun invalidateStorageCleaner(paths: Collection<String>) {
        snapshotStore?.invalidate(paths)
    }

    private suspend fun performScan(
        rootPaths: List<String>,
        now: Long,
        limits: StorageCleanerScanLimits,
        rules: StorageCleanerRules,
        requestedGroups: Set<CleanerGroupType>,
        onUpdate: suspend (StorageCleanerScanUpdate) -> Unit
    ): StorageCleanerResult {
        val normalizedRules = rules.normalized()
        val requestedActiveGroups = requestedGroups.filterTo(linkedSetOf()) {
            normalizedRules.section(it).enabled
        }
        if (requestedActiveGroups.isEmpty()) {
            val emptyResult = currentResult(emptyMap(), requestedGroups, scannedFiles = 0, isPartial = false)
            snapshotStore?.put(rootPaths, limits, rules, requestedGroups, emptyResult)
            return emptyResult
        }
        val expensiveGroups = setOf(CleanerGroupType.Duplicates, CleanerGroupType.FilenameVersions)
        val lightweightGroups = CleanerGroupType.entries.toSet() - expensiveGroups
        val workGroups = when {
            requestedGroups.any { it in expensiveGroups } -> requestedGroups
            else -> lightweightGroups
        }
        val activeGroups = workGroups.filterTo(linkedSetOf()) { normalizedRules.section(it).enabled }
        val classificationGroups = activeGroups - CleanerGroupType.Duplicates - CleanerGroupType.FilenameVersions
        val needsDuplicates = CleanerGroupType.Duplicates in activeGroups
        val needsFilenameVersions = CleanerGroupType.FilenameVersions in activeGroups
        val duplicateFiles = if (needsDuplicates) ArrayList<CleanerFileSnapshot>() else null
        val versionFiles = if (needsFilenameVersions) ArrayList<CleanerFileSnapshot>() else null
        val accumulators = activeGroups.associateWith { CandidateAccumulator(limits.maxCandidatesPerGroup) }
        val largeFileThreshold = normalizedRules.section(CleanerGroupType.LargeFiles)
            .largeFileThresholdBytes ?: limits.largeFileThresholdBytes
        val oldDownloadAgeMs = normalizedRules.section(CleanerGroupType.OldDownloads)
            .oldDownloadAgeMs ?: limits.oldDownloadAgeMs
        val startedAtNanos = System.nanoTime()
        var lastProgressNanos = startedAtNanos
        var monotonicInventoryProgress = 0f

        val walkResult = walk(
            rootPaths = rootPaths,
            limits = limits,
            ignoredPaths = normalizedRules.ignoredPaths,
            includeDownloadClassification = CleanerGroupType.OldDownloads in activeGroups
        ) { snapshot, scannedFiles, visitedEntries, pendingEntries ->
            if (!isPathIgnored(snapshot.absolutePath, normalizedRules.ignoredPaths)) {
                if (!snapshot.isDirectory) {
                    duplicateFiles?.add(snapshot)
                    // Section exclusions apply before families form, as every other section's do.
                    if (normalizedRules.includes(CleanerGroupType.FilenameVersions, snapshot)) {
                        versionFiles?.add(snapshot)
                    }
                }
                val matchingGroups = matchingGroups(
                    file = snapshot,
                    requestedGroups = classificationGroups,
                    rules = normalizedRules,
                    now = now,
                    largeFileThreshold = largeFileThreshold,
                    oldDownloadAgeMs = oldDownloadAgeMs
                )
                if (matchingGroups.isNotEmpty()) {
                    val risk = classifyRisk(snapshot)
                    val candidate = snapshot.toCandidate(matchingGroups, risk)
                    matchingGroups.forEach { accumulators.getValue(it).add(candidate) }
                }
            }

            val currentNanos = System.nanoTime()
            if (scannedFiles % PROGRESS_FILE_INTERVAL == 0 ||
                currentNanos - lastProgressNanos >= PROGRESS_TIME_INTERVAL_NANOS
            ) {
                val observedFraction = visitedEntries.toFloat() /
                    (visitedEntries + pendingEntries).coerceAtLeast(1).toFloat()
                monotonicInventoryProgress = maxOf(monotonicInventoryProgress, observedFraction)
                val progress = monotonicInventoryProgress.coerceIn(0f, 0.98f) *
                    if (needsDuplicates) INVENTORY_DUPLICATE_WEIGHT else INVENTORY_ONLY_WEIGHT
                onUpdate(
                    StorageCleanerScanUpdate(
                        progress = progress(
                            phase = StorageCleanerScanPhase.Discovering,
                            scannedFiles = scannedFiles,
                            fraction = progress,
                            startedAtNanos = startedAtNanos
                        ),
                        result = currentResult(accumulators, requestedGroups, scannedFiles, isPartial = false)
                    )
                )
                lastProgressNanos = currentNanos
            }
        }

        val completedWithoutDuplicates = (activeGroups - CleanerGroupType.Duplicates).intersect(requestedGroups)
        if (needsFilenameVersions) {
            CleanerVersionFamilyDetector.findFilenameVersionFamilies(versionFiles.orEmpty(), apkPackageResolver).forEach { family ->
                family.members.forEachIndexed { index, member ->
                    val risk = classifyRisk(member.snapshot).copy(level = CleanerRiskLevel.Review)
                    accumulators.getValue(CleanerGroupType.FilenameVersions).add(
                        member.snapshot.toCandidate(
                            groups = setOf(CleanerGroupType.FilenameVersions),
                            risk = risk,
                            filenameVersionMetadata = FilenameVersionMetadata(
                                familyKey = family.key,
                                displayStem = family.displayStem,
                                evidenceType = family.evidenceType,
                                isLikelyNewest = member.isLikelyNewest,
                                newestFirstIndex = index
                            )
                        )
                    )
                }
            }
        }
        if (needsDuplicates) {
            onUpdate(
                StorageCleanerScanUpdate(
                    progress = progress(
                        phase = StorageCleanerScanPhase.CheckingDuplicates,
                        scannedFiles = walkResult.scannedFiles,
                        fraction = INVENTORY_DUPLICATE_WEIGHT,
                        startedAtNanos = startedAtNanos,
                        completedGroups = completedWithoutDuplicates
                    ),
                    result = currentResult(
                        accumulators,
                        requestedGroups,
                        walkResult.scannedFiles,
                        walkResult.isPartial
                    )
                )
            )
            val duplicateGroupKeys = findDuplicateGroupKeys(duplicateFiles.orEmpty()) { duplicateFraction ->
                val overallFraction = INVENTORY_DUPLICATE_WEIGHT +
                    (1f - INVENTORY_DUPLICATE_WEIGHT) * duplicateFraction.coerceIn(0f, 0.98f)
                onUpdate(
                    StorageCleanerScanUpdate(
                        progress = progress(
                            phase = StorageCleanerScanPhase.CheckingDuplicates,
                            scannedFiles = walkResult.scannedFiles,
                            fraction = overallFraction,
                            startedAtNanos = startedAtNanos,
                            completedGroups = completedWithoutDuplicates
                        ),
                        result = currentResult(
                            accumulators,
                            requestedGroups,
                            walkResult.scannedFiles,
                            walkResult.isPartial
                        )
                    )
                )
            }
            val duplicateCandidates = duplicateFiles.orEmpty().mapNotNull { file ->
                val duplicateKey = duplicateGroupKeys[file.absolutePath] ?: return@mapNotNull null
                if (!normalizedRules.includes(CleanerGroupType.Duplicates, file)) return@mapNotNull null
                file.toCandidate(
                    groups = setOf(CleanerGroupType.Duplicates),
                    risk = classifyRisk(file),
                    duplicateGroupKey = duplicateKey
                )
            }.groupBy { it.duplicateGroupKey }
                .values
                .filter { it.size > 1 }
                .sortedByDescending { group -> group.first().size }
            var remainingCandidates = limits.maxCandidatesPerGroup
            duplicateCandidates.forEach { duplicateGroup ->
                if (remainingCandidates < 2) return@forEach
                val candidatesToAdd = duplicateGroup.take(remainingCandidates)
                if (candidatesToAdd.size < 2) return@forEach
                candidatesToAdd.forEach(accumulators.getValue(CleanerGroupType.Duplicates)::add)
                remainingCandidates -= candidatesToAdd.size
            }
        }

        val result = currentResult(
            accumulators = accumulators,
            requestedGroups = requestedGroups,
            scannedFiles = walkResult.scannedFiles,
            isPartial = walkResult.isPartial
        )
        snapshotStore?.put(rootPaths, limits, rules, requestedGroups, result)
        val cachedWorkResult = currentResult(
            accumulators = accumulators,
            requestedGroups = workGroups,
            scannedFiles = walkResult.scannedFiles,
            isPartial = walkResult.isPartial
        )
        cachedWorkResult.groups.forEach { group ->
            snapshotStore?.put(
                rootPaths = rootPaths,
                limits = limits,
                rules = rules,
                groupTypes = setOf(group.type),
                result = cachedWorkResult.copy(groups = listOf(group))
            )
        }
        return result
    }

    private fun matchingGroups(
        file: CleanerFileSnapshot,
        requestedGroups: Set<CleanerGroupType>,
        rules: StorageCleanerRules,
        now: Long,
        largeFileThreshold: Long,
        oldDownloadAgeMs: Long
    ): Set<CleanerGroupType> = buildSet {
        if (file.isDirectory) {
            if (CleanerGroupType.EmptyFolders in requestedGroups) add(CleanerGroupType.EmptyFolders)
        } else if (isMarkerFile(file)) {
            if (CleanerGroupType.MarkerFiles in requestedGroups) add(CleanerGroupType.MarkerFiles)
        } else {
            if (CleanerGroupType.LargeFiles in requestedGroups && file.size >= largeFileThreshold) {
                add(CleanerGroupType.LargeFiles)
            }
            if (CleanerGroupType.OldDownloads in requestedGroups &&
                file.isInDownloads && now - file.lastModified >= oldDownloadAgeMs
            ) {
                add(CleanerGroupType.OldDownloads)
            }
            if (CleanerGroupType.Apks in requestedGroups && file.extension == "apk") add(CleanerGroupType.Apks)
            if (CleanerGroupType.Videos in requestedGroups && file.extension in videoExtensions) add(CleanerGroupType.Videos)
            if (CleanerGroupType.Junk in requestedGroups && isJunk(file)) add(CleanerGroupType.Junk)
        }
    }.filterTo(linkedSetOf()) { rules.includes(it, file) }

    private fun currentResult(
        accumulators: Map<CleanerGroupType, CandidateAccumulator>,
        requestedGroups: Set<CleanerGroupType>,
        scannedFiles: Int,
        isPartial: Boolean
    ): StorageCleanerResult = StorageCleanerResult(
        groups = CleanerGroupType.entries
            .filter { it in requestedGroups }
            .map { type -> CleanerGroup(type, accumulators[type]?.sorted().orEmpty()) },
        scannedFiles = scannedFiles,
        isPartial = isPartial
    )

    private fun progress(
        phase: StorageCleanerScanPhase,
        scannedFiles: Int,
        fraction: Float,
        startedAtNanos: Long,
        completedGroups: Set<CleanerGroupType> = emptySet()
    ): StorageCleanerScanProgress {
        val elapsedMillis = (System.nanoTime() - startedAtNanos) / 1_000_000L
        val etaMillis = if (elapsedMillis >= MIN_ETA_ELAPSED_MILLIS && fraction >= MIN_ETA_PROGRESS) {
            (elapsedMillis * (1f - fraction) / fraction).toLong().coerceAtLeast(0L)
        } else {
            null
        }
        return StorageCleanerScanProgress(
            phase = phase,
            scannedFiles = scannedFiles,
            progressFraction = fraction.coerceIn(0f, 1f),
            estimatedRemainingMillis = etaMillis,
            completedGroups = completedGroups
        )
    }

    private suspend fun findDuplicateGroupKeys(
        files: List<CleanerFileSnapshot>,
        onProgress: suspend (Float) -> Unit
    ): Map<String, String> {
        val duplicates = linkedMapOf<String, String>()
        val sameSizeGroups = HashMap<Long, MutableList<CleanerFileSnapshot>>()
        files.forEach { file ->
            if (file.size > 0L) sameSizeGroups.getOrPut(file.size) { ArrayList() }.add(file)
        }
        val possibleDuplicates = sameSizeGroups.values.filter { it.size > 1 }
        val sampleTotal = possibleDuplicates.sumOf { it.size }.coerceAtLeast(1)
        var sampled = 0
        val sampleMatches = ArrayList<List<CleanerFileSnapshot>>()

        possibleDuplicates.forEach { sameSizeFiles ->
            currentCoroutineContext().ensureActive()
            val hashes = HashMap<String, MutableList<CleanerFileSnapshot>>()
            sameSizeFiles.forEach { file ->
                sampleHash(File(file.absolutePath), file.size)?.let { hash ->
                    hashes.getOrPut(hash) { ArrayList() }.add(file)
                }
                sampled++
                if (sampled % HASH_PROGRESS_INTERVAL == 0) {
                    onProgress(SAMPLE_HASH_WEIGHT * sampled / sampleTotal.toFloat())
                }
            }
            hashes.values.filterTo(sampleMatches) { it.size > 1 }
        }

        val fullTotalBytes = sampleMatches.sumOf { group -> group.sumOf { it.size } }.coerceAtLeast(1L)
        var fullyHashedBytes = 0L
        sampleMatches.forEach { sampledFiles ->
            currentCoroutineContext().ensureActive()
            val hashes = HashMap<String, MutableList<CleanerFileSnapshot>>()
            sampledFiles.forEach { file ->
                fullHash(File(file.absolutePath)) { hashedBytes ->
                    fullyHashedBytes += hashedBytes
                    onProgress(
                        SAMPLE_HASH_WEIGHT +
                            (1f - SAMPLE_HASH_WEIGHT) * fullyHashedBytes / fullTotalBytes.toFloat()
                    )
                }?.let { hash ->
                    hashes.getOrPut(hash) { ArrayList() }.add(file)
                }
            }
            hashes.forEach { (hash, matchingFiles) ->
                if (matchingFiles.size > 1) {
                    val groupKey = "${matchingFiles.first().size}:$hash"
                    matchingFiles.forEach { duplicates[it.absolutePath] = groupKey }
                }
            }
        }
        onProgress(1f)
        return duplicates
    }

    private fun StorageCleanerRules.includes(type: CleanerGroupType, file: CleanerFileSnapshot): Boolean {
        val rule = section(type)
        if (!rule.enabled) return false
        if (rule.ignoredNamePatterns.isEmpty() && rule.ignoredPathPatterns.isEmpty()) return true
        val nameAllowed = rule.ignoredNamePatterns.isEmpty() || run {
            val lowerName = file.name.lowercase(Locale.ROOT)
            rule.ignoredNamePatterns.none { patternMatches(it, lowerName) }
        }
        val pathAllowed = rule.ignoredPathPatterns.isEmpty() || run {
            val lowerPath = file.absolutePath.lowercase(Locale.ROOT)
            rule.ignoredPathPatterns.none { patternMatches(it, lowerPath) }
        }
        return nameAllowed && pathAllowed
    }

    private fun patternMatches(pattern: String, lowerValue: String): Boolean {
        val lowerPattern = pattern.lowercase(Locale.ROOT)
        if ('*' !in lowerPattern && '?' !in lowerPattern) return lowerValue.contains(lowerPattern)
        val regex = buildString {
            append("^")
            lowerPattern.forEach { char ->
                when (char) {
                    '*' -> append(".*")
                    '?' -> append(".")
                    else -> append(Regex.escape(char.toString()))
                }
            }
            append("$")
        }.toRegex()
        return regex.matches(lowerValue)
    }

    private fun sampleHash(file: File, size: Long): String? = runCatchingPreservingCancellation {
        val digest = MessageDigest.getInstance("SHA-256")
        if (size <= SAMPLE_WINDOW_BYTES * 3L) {
            file.inputStream().use { input -> input.copyTo(DigestOutputStreamAdapter(digest)) }
        } else {
            RandomAccessFile(file, "r").use { input ->
                val buffer = ByteArray(SAMPLE_WINDOW_BYTES)
                updateDigestAt(input, digest, 0L, buffer)
                updateDigestAt(input, digest, (size / 2L - SAMPLE_WINDOW_BYTES / 2L).coerceAtLeast(0L), buffer)
                updateDigestAt(input, digest, (size - SAMPLE_WINDOW_BYTES).coerceAtLeast(0L), buffer)
            }
        }
        digest.digest().toHex()
    }.getOrNull()

    private fun updateDigestAt(
        input: RandomAccessFile,
        digest: MessageDigest,
        offset: Long,
        buffer: ByteArray
    ) {
        input.seek(offset)
        val read = input.read(buffer)
        if (read > 0) digest.update(buffer, 0, read)
    }

    private suspend fun fullHash(file: File, onBytesHashed: suspend (Long) -> Unit): String? = try {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(FULL_HASH_BUFFER_BYTES)
        file.inputStream().use { input ->
            var bytesSinceProgress = 0L
            while (true) {
                currentCoroutineContext().ensureActive()
                val read = input.read(buffer)
                if (read < 0) break
                if (read == 0) continue
                digest.update(buffer, 0, read)
                bytesSinceProgress += read
                if (bytesSinceProgress >= HASH_BYTE_PROGRESS_INTERVAL) {
                    onBytesHashed(bytesSinceProgress)
                    bytesSinceProgress = 0L
                }
            }
            if (bytesSinceProgress > 0L) onBytesHashed(bytesSinceProgress)
        }
        digest.digest().toHex()
    } catch (error: Throwable) {
        error.rethrowIfCancellation()
        null
    }

    private class DigestOutputStreamAdapter(private val digest: MessageDigest) : java.io.OutputStream() {
        override fun write(b: Int) = digest.update(b.toByte())
        override fun write(b: ByteArray, off: Int, len: Int) = digest.update(b, off, len)
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private suspend fun walk(
        rootPaths: List<String>,
        limits: StorageCleanerScanLimits,
        ignoredPaths: Set<String> = emptySet(),
        includeDownloadClassification: Boolean,
        onSnapshot: suspend (CleanerFileSnapshot, scannedFiles: Int, visitedEntries: Int, pendingEntries: Int) -> Unit
    ): WalkResult {
        val pending = ArrayDeque<Pair<File, Int>>()
        val rootFiles = rootPaths.map { File(it) }
            .distinctBy { it.absolutePath }
        val protectedRoots = OnlyFilesVaultFormat.pathsInsideVault(rootFiles.map(File::getAbsolutePath))
        rootFiles
            .filter { it.exists() && it.isDirectory && it.absolutePath !in protectedRoots }
            .forEach { pending.add(it to 0) }
        var partial = false
        var scannedFiles = 0
        var visitedEntries = 0

        while (pending.isNotEmpty()) {
            currentCoroutineContext().ensureActive()
            if (scannedFiles >= limits.maxFiles) return WalkResult(scannedFiles, isPartial = true)

            val (current, depth) = pending.removeFirst()
            visitedEntries++
            if (shouldSkip(current) || isPathIgnored(current.absolutePath, ignoredPaths)) continue

            if (current.isFile) {
                if (!OnlyFilesVaultFormat.isVaultHeaderName(current.name)) {
                    scannedFiles++
                    onSnapshot(
                        current.toSnapshot(includeDownloadClassification = includeDownloadClassification),
                        scannedFiles,
                        visitedEntries,
                        pending.size
                    )
                }
                continue
            }
            if (!current.isDirectory) continue
            if (depth >= limits.maxDepth) {
                partial = true
                continue
            }

            val children = try {
                current.listFiles()
            } catch (error: Exception) {
                error.rethrowIfCancellation()
                null
            }
            if (children == null) {
                // Scoped-storage and filesystem permissions can make otherwise valid folders
                // unreadable. Skipping those expected boundaries does not make accessible
                // cleaner results incomplete.
                continue
            }
            if (children.any { OnlyFilesVaultFormat.isVaultHeaderName(it.name) }) {
                // Directory contains vault headers - prune this entire vault root
                continue
            }
            // Android creates and recreates its standard folders; empty, they aren't clutter.
            val isStandardFolder = depth == 1 && current.name.lowercase(Locale.ROOT) in standardFolderNames
            if (children.isEmpty() && depth > 0 && !isStandardFolder) {
                scannedFiles++
                onSnapshot(
                    current.toSnapshot(
                        isDirectory = true,
                        includeDownloadClassification = includeDownloadClassification
                    ),
                    scannedFiles,
                    visitedEntries,
                    pending.size
                )
                continue
            }
            children.forEach { child -> pending.add(child to depth + 1) }
        }
        return WalkResult(scannedFiles, partial)
    }

    private fun isPathIgnored(path: String, ignoredPaths: Set<String>): Boolean {
        if (ignoredPaths.isEmpty()) return false
        val normalized = path.removeSuffix(File.separator).removeSuffix("/")
        return ignoredPaths.any { ignored ->
            val normIgnored = ignored.removeSuffix(File.separator).removeSuffix("/")
            normalized == normIgnored ||
                normalized.startsWith("$normIgnored/") ||
                normalized.startsWith("$normIgnored\\")
        }
    }

    private fun File.toSnapshot(
        isDirectory: Boolean = false,
        includeDownloadClassification: Boolean
    ): CleanerFileSnapshot {
        val normalizedPath = absolutePath
        return CleanerFileSnapshot(
            name = name,
            absolutePath = normalizedPath,
            size = if (isDirectory) 0L else length().coerceAtLeast(0L),
            lastModified = lastModified(),
            extension = extension.lowercase(Locale.ROOT),
            isInDownloads = includeDownloadClassification && normalizedPath.split(File.separatorChar).any {
                it.equals("download", ignoreCase = true) || it.equals("downloads", ignoreCase = true)
            },
            isDirectory = isDirectory
        )
    }

    private fun shouldSkip(file: File): Boolean {
        val name = file.name.lowercase(Locale.ROOT)
        return name == ".arcile" || name == ".trash" || name == ".thumbnails" ||
            OnlyFilesVaultFormat.isVaultHeaderName(file.name)
    }

    private fun isJunk(file: CleanerFileSnapshot): Boolean {
        val lowerName = file.name.lowercase(Locale.ROOT)
        return file.extension in junkExtensions || lowerName.endsWith(".tmp") || lowerName.endsWith(".temp")
    }

    private fun isMarkerFile(file: CleanerFileSnapshot): Boolean =
        file.name.lowercase(Locale.ROOT) in markerFileNames

    private fun classifyRisk(file: CleanerFileSnapshot): RiskClassification {
        val reasons = linkedSetOf<CleanerRiskReason>()
        val lowerSegments = file.absolutePath.split(File.separatorChar).map { it.lowercase(Locale.ROOT) }
        val lowerPath = file.absolutePath.lowercase(Locale.ROOT)
        val parentSegments = lowerSegments.dropLast(1)

        if (".arcile" in lowerSegments) reasons += CleanerRiskReason.ArcileInternal
        if (isAndroidSensitivePath(lowerSegments)) reasons += CleanerRiskReason.SystemOwnedPath
        if (parentSegments.any(::isPackageLikeSegment)) reasons += CleanerRiskReason.AppLikeFolder
        if (parentSegments.any { it in tempOrCacheFolderNames }) reasons += CleanerRiskReason.TemporaryOrCache
        if (parentSegments.any { it in userFolderNames }) reasons += CleanerRiskReason.UserFolder
        if (parentSegments.any { it in mediaFolderNames }) reasons += CleanerRiskReason.MediaFolder

        when (file.extension) {
            "log" -> reasons += CleanerRiskReason.LogFile
            "bak", "old" -> reasons += CleanerRiskReason.BackupFile
            "dmp" -> reasons += CleanerRiskReason.DumpFile
            "tmp", "temp" -> reasons += CleanerRiskReason.TemporaryOrCache
        }
        if (file.name.lowercase(Locale.ROOT).endsWith(".tmp") || lowerPath.endsWith(".temp")) {
            reasons += CleanerRiskReason.TemporaryOrCache
        }
        // Removing it puts the folder's hidden media into every gallery.
        if (file.name.lowercase(Locale.ROOT) == ".nomedia") reasons += CleanerRiskReason.HidesMedia

        val level = when {
            reasons.any {
                it == CleanerRiskReason.ArcileInternal || it == CleanerRiskReason.SystemOwnedPath ||
                    it == CleanerRiskReason.AppLikeFolder
            } -> CleanerRiskLevel.High
            reasons.any {
                it == CleanerRiskReason.UserFolder || it == CleanerRiskReason.MediaFolder ||
                    it == CleanerRiskReason.LogFile || it == CleanerRiskReason.BackupFile ||
                    it == CleanerRiskReason.DumpFile || it == CleanerRiskReason.HidesMedia
            } -> CleanerRiskLevel.Review
            else -> CleanerRiskLevel.Low
        }
        return RiskClassification(level, reasons)
    }

    private fun isAndroidSensitivePath(segments: List<String>): Boolean {
        val androidIndex = segments.indexOf("android")
        if (androidIndex < 0 || androidIndex == segments.lastIndex) return false
        return segments[androidIndex + 1] == "data" || segments[androidIndex + 1] == "obb"
    }

    private fun isPackageLikeSegment(segment: String): Boolean = packageSegmentRegex.matches(segment)

    private fun CleanerFileSnapshot.toCandidate(
        groups: Set<CleanerGroupType>,
        risk: RiskClassification,
        duplicateGroupKey: String? = null,
        filenameVersionMetadata: FilenameVersionMetadata? = null
    ) = CleanerCandidate(
        name = name,
        absolutePath = absolutePath,
        size = size,
        lastModified = lastModified,
        groupTypes = groups,
        riskLevel = risk.level,
        riskReasons = risk.reasons,
        isDirectory = isDirectory,
        duplicateGroupKey = duplicateGroupKey,
        filenameVersionMetadata = filenameVersionMetadata
    )

    private fun StorageCleanerResult.withoutStaleCandidates(): StorageCleanerResult {
        val protectedPaths = OnlyFilesVaultFormat.pathsInsideVault(
            groups.flatMap(CleanerGroup::candidates).map(CleanerCandidate::absolutePath)
        )
        return copy(
            groups = groups.map { group ->
                val existingCandidates = group.candidates.filter { candidate ->
                    val file = File(candidate.absolutePath)
                    file.exists() && file.isDirectory == candidate.isDirectory &&
                        (candidate.isDirectory || file.length().coerceAtLeast(0L) == candidate.size) &&
                        candidate.absolutePath !in protectedPaths
                }
                group.copy(
                    candidates = when (group.type) {
                        CleanerGroupType.Duplicates -> {
                            existingCandidates.groupBy { it.duplicateGroupKey ?: it.absolutePath }
                                .values
                                .filter { it.size > 1 }
                                .flatten()
                        }
                        CleanerGroupType.FilenameVersions -> {
                            existingCandidates.groupBy { it.filenameVersionMetadata?.familyKey ?: it.absolutePath }
                                .values
                                .filter { it.size > 1 }
                                .flatten()
                        }
                        else -> existingCandidates
                    }
                )
            }
        )
    }

    private data class RiskClassification(
        val level: CleanerRiskLevel,
        val reasons: Set<CleanerRiskReason>
    )

    private data class WalkResult(val scannedFiles: Int, val isPartial: Boolean)

    private class CandidateAccumulator(private val limit: Int) {
        private val candidates = PriorityQueue<CleanerCandidate>(
            compareBy<CleanerCandidate> { it.size }
                .thenByDescending { it.name.lowercase(Locale.ROOT) }
                .thenByDescending { it.absolutePath }
        )

        fun add(candidate: CleanerCandidate) {
            if (limit <= 0) return
            if (candidates.size < limit) {
                candidates.add(candidate)
                return
            }
            val lowestRanked = candidates.peek() ?: return
            val isBetter = candidate.size > lowestRanked.size ||
                (candidate.size == lowestRanked.size &&
                    candidate.name.lowercase(Locale.ROOT) < lowestRanked.name.lowercase(Locale.ROOT))
            if (isBetter) {
                candidates.poll()
                candidates.add(candidate)
            }
        }

        fun sorted(): List<CleanerCandidate> = candidates.sortedWith(
            compareByDescending<CleanerCandidate> { it.size }
                .thenBy { it.name.lowercase(Locale.ROOT) }
                .thenBy { it.absolutePath }
        )
    }

    private companion object {
        val videoExtensions = FileCategories.Videos.extensions
        val junkExtensions = setOf("tmp", "temp", "log", "bak", "old", "dmp")
        val markerFileNames = setOf(".nomedia", "desktop.ini", "thumbs.db", ".ds_store")
        val tempOrCacheFolderNames = setOf("temp", "tmp", "cache", "caches")
        val userFolderNames = setOf("download", "downloads", "documents", "document")
        // Environment.DIRECTORY_* at the top of a volume.
        val standardFolderNames = setOf(
            "alarms", "audiobooks", "dcim", "documents", "download", "movies", "music",
            "notifications", "pictures", "podcasts", "recordings", "ringtones"
        )
        val mediaFolderNames = setOf("dcim", "pictures", "picture", "movies", "movie", "videos", "video")
        val packageSegmentRegex = Regex("[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*){1,}")
        const val SAMPLE_WINDOW_BYTES = 4096
        const val PROGRESS_FILE_INTERVAL = 256
        const val HASH_PROGRESS_INTERVAL = 16
        const val FULL_HASH_BUFFER_BYTES = 128 * 1024
        const val HASH_BYTE_PROGRESS_INTERVAL = 8L * 1024L * 1024L
        const val PROGRESS_TIME_INTERVAL_NANOS = 200_000_000L
        const val MIN_ETA_ELAPSED_MILLIS = 750L
        const val MIN_ETA_PROGRESS = 0.02f
        const val INVENTORY_DUPLICATE_WEIGHT = 0.72f
        const val INVENTORY_ONLY_WEIGHT = 0.98f
        const val SAMPLE_HASH_WEIGHT = 0.4f
    }
}

internal data class CleanerFileSnapshot(
    val name: String,
    val absolutePath: String,
    val size: Long,
    val lastModified: Long,
    val extension: String,
    val isInDownloads: Boolean,
    val isDirectory: Boolean
)
