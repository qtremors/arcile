package dev.qtremors.arcile.core.ui.externalfile

import dev.qtremors.arcile.core.runtime.runCatchingCancellable
import android.content.Context
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.net.Uri
import android.os.Environment
import android.os.StatFs
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.core.net.toUri
import dev.qtremors.arcile.core.storage.domain.StorageNodeRef
import dev.qtremors.arcile.core.runtime.logging.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.NoSuchFileException
import java.nio.file.StandardCopyOption
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.jvm.JvmName

object ExternalFileAccessHelper {
    private val plaintextFallbackLock = Any()
    private const val TAG = "ExternalFileAccessHelper"
    private const val STAGING_ROOT = "external_access"
    private const val OPEN_STAGING = "open"
    private const val SHARE_STAGING = "share"
    private const val ARCHIVE_ENTRY_STAGING = "archive_entry"
    private const val VAULT_FALLBACK_STAGING = "onlyfiles_fallback"
    private const val VAULT_FALLBACK_CLEANUP_PREFIX = ".onlyfiles_fallback_cleanup_"
    private const val MAX_CACHE_SIZE_BYTES = 500L * 1024 * 1024 // 500MB
    private const val MAX_CACHE_AGE_MS = 6L * 60 * 60 * 1000 // 6 hours
    private const val MAX_SHARE_FILE_BYTES = 256L * 1024 * 1024 // 256MB
    private const val MAX_SHARE_BATCH_BYTES = 750L * 1024 * 1024 // 750MB
    private const val FALLBACK_FREE_SPACE_RESERVE_BYTES = 8L * 1024 * 1024
    private val READ_ONLY_SYSTEM_ROOTS = listOf(
        "/apex",
        "/odm",
        "/oem",
        "/product",
        "/system",
        "/system_ext",
        "/vendor"
    )

    data class StagingCacheStats(
        val fileCount: Int,
        val sizeBytes: Long
    )

    data class ShareTarget(
        val uri: Uri,
        val mimeType: String,
        val displayName: String,
        val sizeBytes: Long
    )

    data class PrivatePlaintextFallback(
        val id: String,
        val target: ShareTarget
    )

    data class ExternalFileReference(
        val path: String,
        val displayName: String? = null,
        val sizeBytes: Long? = null,
        val mimeType: String? = null,
        val nodeRef: StorageNodeRef? = null,
        val allowManagedTrashPayload: Boolean = false
    ) {
        val contentUri: String?
            get() = nodeRef?.contentUri?.takeIf { it.isNotBlank() }
    }

    private data class OpenTarget(
        val uri: Uri,
        val mimeType: String,
        val displayName: String
    )

    internal var directOpenUriFactory: (Context, File) -> Uri = ::createStagedContentUri
    internal var readOnlySystemRootsOverrideForTest: List<String>? = null

    internal fun resetDirectOpenUriFactoryForTest() {
        directOpenUriFactory = ::createStagedContentUri
    }

    internal fun resetReadOnlySystemRootsForTest() {
        readOnlySystemRootsOverrideForTest = null
    }

    fun cleanupStagingArea(context: Context): StagingCacheStats {
        val baseStagingDir = File(context.cacheDir, STAGING_ROOT)
        if (!baseStagingDir.exists()) return StagingCacheStats(fileCount = 0, sizeBytes = 0L)

        val allStagedFiles = baseStagingDir.walkTopDown()
            .filter { it.isFile }
            .sortedBy {
                runCatching {
                    java.nio.file.Files.readAttributes(
                        it.toPath(),
                        java.nio.file.attribute.BasicFileAttributes::class.java
                    ).creationTime().toMillis()
                }.getOrDefault(it.lastModified())
            }
            .toList()

        var currentSizeBytes = allStagedFiles.sumOf { it.length() }
        val now = System.currentTimeMillis()

        for (file in allStagedFiles) {
            val ageMs = runCatching {
                now - java.nio.file.Files.readAttributes(
                    file.toPath(),
                    java.nio.file.attribute.BasicFileAttributes::class.java
                ).creationTime().toMillis()
            }.getOrDefault(0L) // Default to 0 age if unknown to avoid accidental delete

            val isOld = ageMs > MAX_CACHE_AGE_MS
            val isOversized = currentSizeBytes > MAX_CACHE_SIZE_BYTES

            if (isOld || isOversized) {
                val size = file.length()
                if (file.delete()) {
                    currentSizeBytes -= size
                }
            } else {
                break
            }
        }

        pruneEmptyDirectories(baseStagingDir)
        return getStagingCacheStats(context)
    }

    fun clearStagingArea(context: Context): StagingCacheStats {
        File(context.cacheDir, STAGING_ROOT).deleteRecursively()
        return getStagingCacheStats(context)
    }

    fun clearPrivatePlaintextFallbacks(context: Context) {
        File(context.cacheDir, "$STAGING_ROOT${File.separator}$VAULT_FALLBACK_STAGING").deleteRecursively()
        clearQuarantinedPrivatePlaintextFallbacks(context)
    }

    /**
     * Moves abandoned fallback directories aside while keeping live owners accessible. The result
     * reports whether a directory was moved; recursive cleanup belongs on a background scope.
     */
    fun quarantinePrivatePlaintextFallbacks(context: Context): Boolean {
        return synchronized(plaintextFallbackLock) {
            val stagingRoot = File(context.cacheDir, STAGING_ROOT)
            val active = File(stagingRoot, VAULT_FALLBACK_STAGING)
            var moved = false
            active.listFiles().orEmpty().forEach { child ->
                val ownerFile = File(child, ".owner")
                if (ownerFile.exists()) {
                    val owner = runCatching { ownerFile.readText() }.getOrNull()
                    if (owner == null || dev.qtremors.arcile.core.runtime.ProcessOwnership.isAlive(owner)) return@forEach
                }
                val quarantined = File(stagingRoot, "$VAULT_FALLBACK_CLEANUP_PREFIX${UUID.randomUUID()}")
                moved = try {
                    Files.move(child.toPath(), quarantined.toPath(), StandardCopyOption.ATOMIC_MOVE)
                    true
                } catch (_: NoSuchFileException) {
                    false
                } catch (_: AtomicMoveNotSupportedException) {
                    child.renameTo(quarantined)
                } catch (error: IOException) {
                    AppLogger.w(TAG, "Unable to quarantine private compatibility storage", error)
                    false
                } || moved
            }
            if (active.list()?.isEmpty() == true) active.delete()
            moved
        }
    }

    fun clearQuarantinedPrivatePlaintextFallbacks(context: Context) {
        val stagingRoot = File(context.cacheDir, STAGING_ROOT)
        stagingRoot.listFiles { candidate ->
            candidate.isDirectory && candidate.name.startsWith(VAULT_FALLBACK_CLEANUP_PREFIX)
        }?.forEach(File::deleteRecursively)
    }

    fun deletePrivatePlaintextFallback(context: Context, id: String): Boolean {
        if (!id.matches(Regex("[0-9a-f]{64}"))) return false
        val root = File(context.cacheDir, "$STAGING_ROOT${File.separator}$VAULT_FALLBACK_STAGING").canonicalFile
        val target = File(root, id).canonicalFile
        if (target.parentFile != root) return false
        return !target.exists() || target.deleteRecursively()
    }

    suspend fun createPrivatePlaintextFallback(
        context: Context,
        displayName: String,
        mimeType: String,
        declaredSizeBytes: Long,
        writePlaintext: (OutputStream) -> Unit
    ): PrivatePlaintextFallback = withContext(Dispatchers.IO) {
        require(declaredSizeBytes >= 0L) { "Invalid plaintext size" }
        val available = StatFs(context.cacheDir.absolutePath).availableBytes
        require(declaredSizeBytes <= available - FALLBACK_FREE_SPACE_RESERVE_BYTES) {
            "There is not enough private storage for a compatibility copy"
        }
        val id = ByteArray(32).also(java.security.SecureRandom()::nextBytes)
            .joinToString("") { "%02x".format(it.toInt() and 0xff) }
        val directory = File(
            context.cacheDir,
            "$STAGING_ROOT${File.separator}$VAULT_FALLBACK_STAGING${File.separator}$id"
        )
        synchronized(plaintextFallbackLock) {
            check(directory.mkdirs()) { "Unable to create private compatibility storage" }
            dev.qtremors.arcile.core.runtime.ProcessOwnership.token?.let { owner ->
                FileOutputStream(File(directory, ".owner")).use { output ->
                    output.write(owner.toByteArray())
                    output.fd.sync()
                }
            }
        }
        val finalFile = File(directory, sanitizeDisplayName(displayName))
        val partial = File(directory, ".partial")
        try {
            FileOutputStream(partial).use { output ->
                writePlaintext(output)
                output.flush()
                output.fd.sync()
            }
            require(partial.length() == declaredSizeBytes) { "Compatibility copy length changed" }
            check(partial.renameTo(finalFile)) { "Unable to publish compatibility copy" }
            PrivatePlaintextFallback(
                id,
                ShareTarget(
                    uri = createStagedContentUri(context, finalFile),
                    mimeType = mimeType,
                    displayName = displayName,
                    sizeBytes = declaredSizeBytes
                )
            )
        } catch (error: Throwable) {
            directory.deleteRecursively()
            throw error
        }
    }

    fun getStagingCacheStats(context: Context): StagingCacheStats {
        val baseStagingDir = File(context.cacheDir, STAGING_ROOT)
        if (!baseStagingDir.exists()) return StagingCacheStats(fileCount = 0, sizeBytes = 0L)
        val files = baseStagingDir.walkTopDown().filter { it.isFile }.toList()
        return StagingCacheStats(
            fileCount = files.size,
            sizeBytes = files.sumOf { it.length() }
        )
    }

    private fun pruneEmptyDirectories(root: File) {
        root.walkBottomUp()
            .filter { it.isDirectory && it != root && (it.list()?.isEmpty() != false) }
            .forEach { it.delete() }
    }

    private fun allowedStorageRoots(context: Context): List<String> {
        val roots = mutableSetOf<String>()
        roots += Environment.getExternalStorageDirectory().canonicalPath
        context.getExternalFilesDirs(null).mapNotNullTo(roots) { dir ->
            dir?.parentFile?.parentFile?.parentFile?.parentFile?.canonicalPath
        }
        return roots.toList()
    }

    fun isAllowedUserFile(
        context: Context,
        file: File,
        allowManagedTrashPayload: Boolean = false
    ): Boolean {
        val canonicalPath = file.canonicalPath
        val normalizedSegments = canonicalPath
            .split(File.separatorChar, '/', '\\')
            .map { it.lowercase() }
            .filter { it.isNotBlank() }
        val disallowedRoots = listOfNotNull(
            context.cacheDir.canonicalPath,
            context.filesDir?.canonicalPath,
            context.dataDir?.canonicalPath
        )
        if (disallowedRoots.any { canonicalPath == it || canonicalPath.startsWith("$it${File.separator}") }) {
            return false
        }
        val isManagedTrashPayload = normalizedSegments
            .zipWithNext()
            .any { (first, second) -> first == ".arcile" && second == ".trash" }
        if (
            canonicalPath.contains("${File.separator}.arcile${File.separator}") ||
            canonicalPath.endsWith("${File.separator}.arcile")
        ) {
            if (!allowManagedTrashPayload || !isManagedTrashPayload) return false
        }
        if (normalizedSegments.zipWithNext().any { (first, second) ->
                first == "android" && (second == "data" || second == "obb")
            }
        ) {
            return false
        }
        val isSharedStorageFile = allowedStorageRoots(context).any { root ->
            canonicalPath == root || canonicalPath.startsWith("$root${File.separator}")
        }
        if (isSharedStorageFile) return true

        val readOnlySystemRoots = readOnlySystemRootsOverrideForTest ?: READ_ONLY_SYSTEM_ROOTS
        return file.isFile && file.canRead() && readOnlySystemRoots.any { root ->
            canonicalPath == root || canonicalPath.startsWith("$root${File.separator}")
        }
    }

    private fun mimeTypeForPath(path: String, fallback: String? = null): String =
        fallback
            ?: path.substringAfterLast('.', "").lowercase().let { extension ->
                when (extension) {
                    "glb" -> "model/gltf-binary"
                    else -> MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension)
                }
            }
            ?: "*/*"

    private fun isContentReference(reference: String): Boolean =
        runCatching { reference.toUri().scheme == "content" }.getOrDefault(false)

    private fun createStagedContentUri(context: Context, file: File): Uri =
        ExternalFileAccessProvider.uriFor(context, file)

    private suspend fun stageFile(
        context: Context,
        file: File,
        purpose: String,
        stagedName: String = file.name,
        allowManagedTrashPayload: Boolean = false,
        cleanupBeforeStaging: Boolean = true
    ): File = withContext(Dispatchers.IO) {
        require(file.exists() && file.isFile) { "Source file does not exist" }
        require(isAllowedUserFile(context, file, allowManagedTrashPayload)) {
            "Unsupported file path"
        }

        if (cleanupBeforeStaging) cleanupStagingArea(context)

        val stagingDir = File(context.cacheDir, "$STAGING_ROOT${File.separator}$purpose").apply { mkdirs() }
        val stagedFile = File(stagingDir, sanitizeDisplayName(stagedName))
        file.inputStream().use { input ->
            stagedFile.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        stagedFile.setLastModified(file.lastModified())
        stagedFile
    }

    private fun sanitizeDisplayName(name: String): String =
        name
            .replace('\\', '_')
            .replace('/', '_')
            .replace('\u0000', '_')
            .takeIf { it.isNotBlank() && it != "." && it != ".." }
            ?: "File"

    private fun collisionSafeNames(references: List<ExternalFileReference>): List<String> {
        val occupied = mutableSetOf<String>()
        return references.map { reference ->
            val source = reference.path.takeUnless(::isContentReference)?.let(::File)
            val requestedName = sanitizeDisplayName(
                reference.displayName
                    ?: reference.nodeRef?.displayPath?.absolutePath?.let(::File)?.name
                    ?: File(reference.path).name
                    ?: "File"
            )
            val baseName = if (source?.isDirectory == true && !requestedName.endsWith(".zip", true)) {
                "$requestedName.zip"
            } else {
                requestedName
            }
            val stem = baseName.substringBeforeLast('.', baseName)
            val extension = baseName.substringAfterLast('.', missingDelimiterValue = "")
                .takeIf { it.isNotBlank() && it != baseName }
                ?.let { ".$it" }
                .orEmpty()
            var index = 0
            var candidate = baseName
            while (!occupied.add(candidate.lowercase())) {
                index += 1
                candidate = "$stem ($index)$extension"
            }
            candidate
        }
    }

    private fun validateShareBatch(files: List<File>) {
        var totalSize = 0L
        files.forEach { file ->
            val size = if (file.isDirectory) {
                file.walkTopDown().filter(File::isFile).sumOf(File::length)
            } else {
                file.length()
            }
            require(size <= MAX_SHARE_FILE_BYTES) {
                "Share target is too large for staged handoff"
            }
            totalSize = Math.addExact(totalSize, size)
            require(totalSize <= MAX_SHARE_BATCH_BYTES) {
                "Share selection is too large for staged handoff"
            }
        }
    }

    /** A fresh folder for a file copied out of an archive; pruned with the rest of the staging area. */
    fun archiveEntryStagingDir(context: Context): File =
        File(context.cacheDir, "$STAGING_ROOT/$ARCHIVE_ENTRY_STAGING/${System.currentTimeMillis()}")

    /** Opens a staged file read-only in Arcile's own viewer, or offers other apps when Arcile has none. */
    fun createStagedViewIntent(context: Context, file: File, chooserTitle: CharSequence): Intent {
        val view = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(ExternalFileAccessProvider.uriFor(context, file), mimeTypeForPath(file.name))
            putExtra(Intent.EXTRA_TITLE, file.name)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val inApp = Intent(view).setPackage(context.packageName)
        return if (inApp.resolveActivity(context.packageManager) != null) {
            inApp
        } else {
            createExternalOpenChooser(context, view, chooserTitle)
        }
    }

    suspend fun createOpenIntent(context: Context, path: String): Intent =
        createOpenIntent(context, ExternalFileReference(path = path))

    fun createExternalOpenChooser(context: Context, target: Intent, title: CharSequence): Intent {
        val excludedActivities = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(PackageManager.GET_ACTIVITIES.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_ACTIVITIES)
        }.activities.orEmpty().map { activity ->
            ComponentName(context.packageName, activity.name)
        }.toTypedArray()

        return Intent.createChooser(target, title).apply {
            if (excludedActivities.isNotEmpty()) {
                putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, excludedActivities)
            }
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    suspend fun createOpenIntent(context: Context, reference: ExternalFileReference): Intent {
        val contentUri = reference.contentUri ?: reference.path.takeIf(::isContentReference)
        val target = if (contentUri != null) {
            val uri = contentUri.toUri()
            val displayName = reference.displayName
                ?: displayNameForContentUri(context, uri)
                ?: uri.lastPathSegment
                ?: "File"
            OpenTarget(
                uri = uri,
                mimeType = reference.mimeType ?: context.contentResolver.getType(uri) ?: mimeTypeForPath(displayName),
                displayName = displayName
            )
        } else {
            val path = reference.path
            val sourceFile = File(path)
            require(isAllowedUserFile(context, sourceFile, reference.allowManagedTrashPayload)) {
                "Unsupported file path"
            }
            if (sourceFile.exists() && sourceFile.isFile) {
                val stagedFile = stageFile(
                    context,
                    sourceFile,
                    OPEN_STAGING,
                    reference.displayName ?: sourceFile.name,
                    reference.allowManagedTrashPayload
                )
                val uri = runCatchingCancellable {
                    directOpenUriFactory(context, stagedFile)
                }.getOrElse { error ->
                    throw IllegalArgumentException("Unable to create file access grant", error)
                }
                OpenTarget(
                    uri = uri,
                    mimeType = reference.mimeType
                        ?: mimeTypeForPath(reference.displayName ?: sourceFile.name),
                    displayName = reference.displayName ?: sourceFile.name
                )
            } else {
                throw IllegalArgumentException("Source file does not exist")
            }
        }
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(target.uri, target.mimeType)
            putExtra(Intent.EXTRA_TITLE, target.displayName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    suspend fun createShareUris(context: Context, filePaths: List<String>): List<Uri> {
        return createShareTargets(context, filePaths).map { it.uri }
    }

    suspend fun createShareTargets(context: Context, filePaths: List<String>): List<ShareTarget> =
        createShareTargets(context, filePaths.map { ExternalFileReference(path = it) })

    @JvmName("createShareTargetsForReferences")
    suspend fun createShareTargets(context: Context, references: List<ExternalFileReference>): List<ShareTarget> = withContext(Dispatchers.IO) {
        val files = references.filter { it.contentUri == null && !isContentReference(it.path) }.map { File(it.path) }
        validateShareBatch(files)
        val stagedNames = collisionSafeNames(references)
        cleanupStagingArea(context)
        val batchPurpose = "$SHARE_STAGING${File.separator}${UUID.randomUUID()}"
        val batchDirectory = File(context.cacheDir, "$STAGING_ROOT${File.separator}$batchPurpose")

        try {
            references.mapIndexed { index, reference ->
                val contentUri = reference.contentUri ?: reference.path.takeIf(::isContentReference)
                if (contentUri != null) {
                    val uri = contentUri.toUri()
                    val displayName = reference.displayName
                        ?: displayNameForContentUri(context, uri)
                        ?: uri.lastPathSegment
                        ?: "File"
                    return@mapIndexed ShareTarget(
                        uri = uri,
                        mimeType = reference.mimeType ?: context.contentResolver.getType(uri) ?: mimeTypeForPath(displayName),
                        displayName = displayName,
                        sizeBytes = reference.sizeBytes ?: sizeForContentUri(context, uri) ?: 0L
                    )
                }
                val file = File(reference.path)
                val stagedFile = if (file.isDirectory) {
                    stageDirectoryArchive(
                        context = context,
                        directory = file,
                        purpose = batchPurpose,
                        stagedName = stagedNames[index],
                        allowManagedTrashPayload = reference.allowManagedTrashPayload
                    )
                } else {
                    stageFile(
                        context,
                        file,
                        batchPurpose,
                        stagedNames[index],
                        reference.allowManagedTrashPayload,
                        cleanupBeforeStaging = false
                    )
                }
                ShareTarget(
                    uri = createStagedContentUri(context, stagedFile),
                    mimeType = if (file.isDirectory) {
                        "application/zip"
                    } else {
                        reference.mimeType ?: mimeTypeForPath(reference.displayName ?: file.name)
                    },
                    displayName = if (file.isDirectory) {
                        stagedFile.name
                    } else {
                        reference.displayName ?: file.name
                    },
                    sizeBytes = stagedFile.length()
                )
            }
        } catch (error: Throwable) {
            batchDirectory.deleteRecursively()
            if (error is kotlinx.coroutines.CancellationException) throw error
            AppLogger.w("ExternalFileAccess", "Unable to prepare complete share selection")
            throw IllegalArgumentException("Unable to prepare every selected file for sharing", error)
        }
    }

    private fun stageDirectoryArchive(
        context: Context,
        directory: File,
        purpose: String,
        stagedName: String,
        allowManagedTrashPayload: Boolean
    ): File {
        require(directory.exists() && directory.isDirectory) { "Source folder does not exist" }
        require(isAllowedUserFile(context, directory, allowManagedTrashPayload)) {
            "Unsupported folder path"
        }
        val canonicalRoot = directory.canonicalFile
        val stagingDir = File(
            context.cacheDir,
            "$STAGING_ROOT${File.separator}$purpose"
        ).apply { mkdirs() }
        val archive = File(stagingDir, sanitizeDisplayName(stagedName))
        ZipOutputStream(archive.outputStream().buffered()).use { zip ->
            directory.walkTopDown().forEach { entry ->
                val canonicalEntry = entry.canonicalFile
                require(
                    canonicalEntry.path == canonicalRoot.path ||
                        canonicalEntry.path.startsWith("${canonicalRoot.path}${File.separator}")
                ) { "Folder contains an unsupported link" }
                val relative = canonicalEntry.relativeTo(canonicalRoot).invariantSeparatorsPath
                val archivePath = listOf(directory.name, relative)
                    .filter(String::isNotBlank)
                    .joinToString("/")
                    .let { if (entry.isDirectory) "$it/" else it }
                if (archivePath.isBlank()) return@forEach
                zip.putNextEntry(ZipEntry(archivePath).apply { time = entry.lastModified() })
                if (entry.isFile) entry.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
        require(archive.length() <= MAX_SHARE_BATCH_BYTES) {
            "Shared folder archive is too large for staged handoff"
        }
        return archive
    }

    private fun displayNameForContentUri(context: Context, uri: Uri): String? =
        queryContentUriColumn(context, uri, OpenableColumns.DISPLAY_NAME) { cursor, index ->
            cursor.getString(index)
        }

    private fun sizeForContentUri(context: Context, uri: Uri): Long? =
        queryContentUriColumn(context, uri, OpenableColumns.SIZE) { cursor, index ->
            cursor.getLong(index)
        }

    private fun <T> queryContentUriColumn(
        context: Context,
        uri: Uri,
        column: String,
        read: (android.database.Cursor, Int) -> T
    ): T? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(column), null, null, null)?.use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                val index = cursor.getColumnIndex(column)
                if (index < 0 || cursor.isNull(index)) null else read(cursor, index)
            }
        }.getOrNull()
    }

    fun openInFilesApp(context: Context, uriString: String): Boolean {
        return runCatching {
            val uri = uriString.toUri()
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, DocumentsContract.Document.MIME_TYPE_DIR)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)

                val packageInfos = context.packageManager.getPackagesHoldingPermissions(
                    arrayOf(android.Manifest.permission.MANAGE_DOCUMENTS),
                    0
                )
                val documentsUiPackage = packageInfos.firstOrNull { it.packageName.endsWith(".documentsui") }?.packageName
                    ?: packageInfos.firstOrNull()?.packageName
                documentsUiPackage?.let { setPackage(it) }
            }
            context.startActivity(intent)
            true
        }.getOrElse { error ->
            if (error is kotlinx.coroutines.CancellationException) throw error
            AppLogger.e("ExternalFileAccess", "Failed to open folder in Files app", error)
            false
        }
    }
}
