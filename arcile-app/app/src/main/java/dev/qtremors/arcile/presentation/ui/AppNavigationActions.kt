package dev.qtremors.arcile.presentation.ui

import dev.qtremors.arcile.core.runtime.runCatchingCancellable
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.media3.common.MediaItem
import androidx.navigation.NavHostController
import dev.qtremors.arcile.PdfViewerActivity
import dev.qtremors.arcile.TextEditorActivity
import dev.qtremors.arcile.core.plugin.android.PluginFileResolution
import dev.qtremors.arcile.core.plugin.android.PluginLaunchResult
import dev.qtremors.arcile.core.plugin.android.PluginManager
import dev.qtremors.arcile.core.presentation.UiText
import dev.qtremors.arcile.core.storage.domain.AudioTrack
import dev.qtremors.arcile.core.storage.domain.FileCategories
import dev.qtremors.arcile.core.storage.domain.FileModel
import dev.qtremors.arcile.core.storage.domain.FileOpenBehavior
import dev.qtremors.arcile.core.storage.domain.FileOpenAsType
import dev.qtremors.arcile.core.ui.ArcileFeedbackEvent
import dev.qtremors.arcile.core.ui.ArcileFeedbackSeverity
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.externalfile.ExternalFileAccessHelper
import dev.qtremors.arcile.core.ui.video.GlobalVideoPlaybackSessions
import dev.qtremors.arcile.core.ui.video.VideoPlaybackItem
import dev.qtremors.arcile.core.ui.video.VideoPlaybackSession
import dev.qtremors.arcile.navigation.AppRoutes
import dev.qtremors.arcile.feature.audio.AudioFeatureEntryPoint
import dev.qtremors.arcile.core.vault.domain.VaultNodeMetadata
import dev.qtremors.arcile.feature.onlyfiles.VaultPluginViewer
import dev.qtremors.arcile.plugin.api.PluginCompatibility
import dev.qtremors.arcile.presentation.utils.ShareHelper
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Stable
internal class AppNavigationActions(
    private val context: Context,
    private val navController: NavHostController,
    private val coroutineScope: CoroutineScope,
    private val fileOpenResolver: AppFileOpenResolver,
    private val onOpenFile: (String) -> Unit,
    private val onOpenFileWith: (String) -> Unit,
    private val onRecordFileOpened: (String) -> Unit,
    private val onFeedback: (ArcileFeedbackEvent) -> Unit,
    apkTargetState: MutableState<AppFileOpenResolution.InstallApk?>,
    private val pluginManager: PluginManager = PluginManager(context)
) {
    var pluginPrompt by mutableStateOf<PluginFileResolution?>(null)
        private set

    var apkInstallTarget by apkTargetState
        private set

    val destinationMappers = AppDestinationMappers(
        navigateToBrowser = ::navigateToBrowser,
        openPath = ::openPath,
        openGalleryPath = ::openGalleryPath,
        openExternalFolder = ::openExternalFolder
    )

    fun dismissPluginPrompt() {
        pluginPrompt = null
    }

    fun findVaultPlugin(node: VaultNodeMetadata): VaultPluginViewer? {
        val plugin = pluginManager.findPlugin(node.mimeType, node.extension) ?: return null
        if (plugin.compatibility != PluginCompatibility.COMPATIBLE) return null
        return VaultPluginViewer(plugin.name) { grant ->
            pluginManager.launchPlugin(
                plugin, Uri.parse(grant.contentUri), grant.mimeType, grant.displayName
            ) == PluginLaunchResult.Launched
        }
    }

    fun dismissApkInstaller() {
        apkInstallTarget = null
        dev.qtremors.arcile.core.operation.android.apk.PackageInstallerEngine.resetState()
    }

    fun navigateToBrowser(route: AppRoutes.Main) {
        navController.navigate(route)
    }

    fun openPath(path: String) {
        openPathWithContext(path, emptyList(), returnToBrowserPage = false)
    }

    fun openPathWithContext(path: String, files: List<FileModel>) {
        openPathWithContext(path, files, returnToBrowserPage = false)
    }

    fun openBrowserFile(path: String, files: List<FileModel>) {
        openPathWithContext(path, files, returnToBrowserPage = true)
    }

    fun openGalleryPath(path: String, files: List<FileModel>, selectedPaths: Set<String>) {
        openPathWithContext(
            path = path,
            surroundingFiles = files,
            returnToBrowserPage = false,
            selectedPaths = selectedPaths
        )
    }

    fun openFileWith(path: String) {
        onRecordFileOpened(path)
        onOpenFileWith(path)
    }

    fun openFileAs(path: String, type: FileOpenAsType) {
        onRecordFileOpened(path)
        coroutineScope.launch {
            runCatchingCancellable {
                val intent = ExternalFileAccessHelper.createOpenIntent(
                    context,
                    ExternalFileAccessHelper.ExternalFileReference(
                        path = path,
                        mimeType = type.mimeType
                    )
                )
                context.startActivity(
                    ExternalFileAccessHelper.createExternalOpenChooser(
                        context,
                        intent,
                        context.getString(R.string.open_as_title)
                    )
                )
            }.onFailure { error ->
                if (error is kotlinx.coroutines.CancellationException) throw error
                reportError(
                    UiText.StringResource(
                        R.string.cannot_open_file,
                        listOf(error.localizedMessage.orEmpty())
                    )
                )
            }
        }
    }

    fun sendToOnlyFiles(paths: List<String>) {
        dev.qtremors.arcile.feature.onlyfiles.createOnlyFilesImportRoute(paths)?.let { navController.navigate(it) }
    }

    fun openAudioPlayer(
        track: AudioTrack,
        queue: List<AudioTrack>,
        startPlayback: Boolean
    ) {
        onRecordFileOpened(track.file.reference)
        AudioFeatureEntryPoint.playInApp(context, track, queue, startPlayback)
    }

    fun openAudioEditor(paths: List<String>) {
        if (paths.isNotEmpty()) {
            context.startActivity(AudioFeatureEntryPoint.createEditorIntent(context, paths))
        }
    }

    fun openExternalFolder(uri: String) {
        if (!ExternalFileAccessHelper.openInFilesApp(context, uri)) {
            reportError(UiText.StringResource(R.string.could_not_open_folder_files_app))
        }
    }

    suspend fun shareKnownFiles(paths: List<String>, files: List<FileModel>): Boolean {
        val byPath = files.associateBy(FileModel::reference)
        val references = paths.map { path ->
            byPath[path]?.toInternalReference()
                ?: ExternalFileAccessHelper.ExternalFileReference(path = path)
        }
        return ShareHelper.shareFileReferences(context, references)
    }

    fun shareKnownFilesAsync(paths: List<String>, files: List<FileModel>) {
        coroutineScope.launch { shareKnownFiles(paths, files) }
    }

    fun shareViewerFile(file: FileModel, managedTrash: Boolean) {
        coroutineScope.launch {
            ShareHelper.shareFileReferences(
                context,
                listOf(
                    if (managedTrash) file.toManagedTrashReference()
                    else file.toInternalReference()
                )
            )
        }
    }

    fun openViewerFileWith(file: FileModel, managedTrash: Boolean) {
        onRecordFileOpened(file.reference)
        if (managedTrash) openManagedTrashFileExternally(file, forceChooser = true)
        else onOpenFileWith(file.reference)
    }

    fun openManagedTrashFile(file: FileModel, surroundingFiles: List<FileModel>) {
        onRecordFileOpened(file.reference)
        val category = FileCategories.getCategoryForFile(file.extension, file.mimeType)
        if (category == FileCategories.Images) {
            val images = (surroundingFiles + file).distinctBy(FileModel::reference).filter {
                !it.isDirectory &&
                    FileCategories.getCategoryForFile(it.extension, it.mimeType) == FileCategories.Images
            }
            openImageViewer(
                resolution = AppFileOpenResolution.ViewImage(
                    path = file.reference,
                    contextPaths = images.map(FileModel::reference)
                ),
                returnToBrowserPage = false,
                selectedPaths = emptySet(),
                contextFiles = images,
                managedTrash = true
            )
        } else if (category == FileCategories.Videos) {
            openVideoViewer(file.reference, managedTrash = true, surroundingFiles = surroundingFiles)
        } else {
            openManagedTrashFileExternally(file, forceChooser = false)
        }
    }

    fun openManagedTrashFileWith(file: FileModel) {
        onRecordFileOpened(file.reference)
        openManagedTrashFileExternally(file, forceChooser = true)
    }

    private fun openManagedTrashFileExternally(file: FileModel, forceChooser: Boolean) {
        coroutineScope.launch {
            runCatchingCancellable {
                val intent = ExternalFileAccessHelper.createOpenIntent(
                    context,
                    file.toManagedTrashReference()
                )
                context.startActivity(
                    if (forceChooser) {
                        Intent.createChooser(intent, file.name).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                    } else {
                        intent.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                    }
                )
            }.onFailure { error ->
                if (error is kotlinx.coroutines.CancellationException) throw error
                reportError(
                    UiText.StringResource(
                        R.string.cannot_open_file,
                        listOf(error.localizedMessage.orEmpty())
                    )
                )
            }
        }
    }

    suspend fun shareManagedTrashFiles(files: List<FileModel>): Boolean {
        return ShareHelper.shareFileReferences(
            context,
            files.filterNot(FileModel::isDirectory).map { it.toManagedTrashReference() }
        )
    }

    private fun openPathWithContext(
        path: String,
        surroundingFiles: List<FileModel>,
        returnToBrowserPage: Boolean,
        selectedPaths: Set<String> = emptySet()
    ) {
        onRecordFileOpened(path)
        coroutineScope.launch {
            val knownFile = surroundingFiles.firstOrNull { it.reference == path }
            val preparedFiles = surroundingFiles
            when (val resolution = fileOpenResolver.resolve(path, preparedFiles)) {
                AppFileOpenResolution.Handled -> Unit
                is AppFileOpenResolution.PluginPrompt -> pluginPrompt = resolution.prompt
                is AppFileOpenResolution.Failed -> reportError(
                    UiText.StringResource(
                        R.string.cannot_open_file,
                        listOf(resolution.error.localizedMessage.orEmpty())
                    )
                )
                is AppFileOpenResolution.BrowseArchive -> navigateToBrowser(
                    AppRoutes.Main(
                        initialPage = BROWSER_PAGE,
                        archivePath = resolution.path,
                        seedInitialPathHistory = false
                    )
                )
                AppFileOpenResolution.UnsupportedArchive -> reportError(
                    UiText.StringResource(R.string.unsupported_archive_format)
                )
                is AppFileOpenResolution.ViewImage -> openImageViewer(
                    resolution,
                    returnToBrowserPage,
                    selectedPaths,
                    preparedFiles
                )
                is AppFileOpenResolution.ViewVideo -> openVideoViewer(
                    path = resolution.path,
                    surroundingFiles = preparedFiles,
                    selectedPaths = selectedPaths
                )
                is AppFileOpenResolution.ViewAudio -> {
                    AudioFeatureEntryPoint.playFilesInApp(
                        context,
                        resolution.path,
                        preparedFiles.filter {
                            FileCategories.getCategoryForFile(it.extension, it.mimeType) ==
                                FileCategories.Audio
                        }
                    )
                }
                is AppFileOpenResolution.ViewPdf -> {
                    // A plain local file opens by path, so the viewer offers Rename, Copy and the
                    // other file actions and shows the real path, as the text editor does.
                    val localFile = File(resolution.path).takeIf {
                        resolution.path.startsWith("/") && knownFile?.nodeRef?.contentUri == null
                    }
                    val intent = if (localFile != null) {
                        Intent(Intent.ACTION_VIEW)
                            .setClass(context, PdfViewerActivity::class.java)
                            .setDataAndType(Uri.fromFile(localFile), "application/pdf")
                            .putExtra(Intent.EXTRA_TITLE, localFile.name)
                    } else ExternalFileAccessHelper.createOpenIntent(
                        context,
                        knownFile?.toInternalReference()
                            ?: ExternalFileAccessHelper.ExternalFileReference(
                                path = resolution.path
                            )
                    ).setClass(context, PdfViewerActivity::class.java)
                    context.startActivity(intent)
                }
                is AppFileOpenResolution.EditText -> {
                    val intent = Intent(Intent.ACTION_EDIT).apply {
                        val file = File(resolution.path)
                        setClass(context, TextEditorActivity::class.java)
                        setDataAndType(Uri.fromFile(file), knownFile?.mimeType ?: "text/plain")
                        putExtra(Intent.EXTRA_TITLE, file.name)
                        addFlags(
                            Intent.FLAG_GRANT_READ_URI_PERMISSION or
                                Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                        )
                    }
                    context.startActivity(intent)
                }
                is AppFileOpenResolution.InstallApk -> apkInstallTarget = resolution.copy(
                    contentUri = knownFile?.nodeRef?.contentUri,
                    displayName = knownFile?.name
                )
                is AppFileOpenResolution.External -> {
                    if (resolution.forceChooser) {
                        onOpenFileWith(resolution.path)
                    } else {
                        onOpenFile(resolution.path)
                    }
                }
            }
        }
    }

    private fun openVideoViewer(
        path: String,
        managedTrash: Boolean = false,
        surroundingFiles: List<FileModel> = emptyList(),
        selectedPaths: Set<String> = emptySet()
    ) {
        val queue = surroundingFiles
            .asSequence()
            .filterNot(FileModel::isDirectory)
            .filter { FileCategories.getCategoryForFile(it.extension, it.mimeType) == FileCategories.Videos }
            .distinctBy(FileModel::reference)
            .toList()
            .takeIf { candidates -> candidates.any { it.reference == path } }
            ?: listOf(
                FileModel(
                    reference = path,
                    name = File(path).name,
                    isDirectory = false,
                    size = File(path).length(),
                    lastModified = File(path).lastModified()
                )
            )
        val selectedFile = queue.first { it.reference == path }
        val playbackUri = selectedFile.nodeRef.contentUri?.takeIf(String::isNotBlank)
            ?.let(Uri::parse)
            ?: Uri.fromFile(File(selectedFile.reference))
        val selectedItem = VideoPlaybackItem(
            mediaItem = MediaItem.Builder()
                .setUri(playbackUri)
                .setMimeType(selectedFile.mimeType)
                .setMediaId(selectedFile.reference)
                .build(),
            title = selectedFile.name,
            onShare = { shareVideo(selectedFile, managedTrash) },
            onOpenWith = { openVideoWith(selectedFile, managedTrash) }
        )
        val token = GlobalVideoPlaybackSessions.register(
            VideoPlaybackSession(
                items = listOf(selectedItem),
                files = queue,
                initialSelectedPaths = selectedPaths,
                managedTrash = managedTrash
            )
        )
        navController.navigate(AppRoutes.VideoViewer(token))
    }

    fun shareVideo(file: FileModel, managedTrash: Boolean) {
        coroutineScope.launch {
            ShareHelper.shareFileReferences(
                context,
                listOf(
                    if (managedTrash) file.toManagedTrashReference() else file.toInternalReference()
                )
            )
        }
    }

    fun openVideoWith(file: FileModel, managedTrash: Boolean) {
        if (!managedTrash) {
            onOpenFileWith(file.reference)
            return
        }
        coroutineScope.launch {
            runCatchingCancellable {
                val intent = ExternalFileAccessHelper.createOpenIntent(
                    context,
                    ExternalFileAccessHelper.ExternalFileReference(
                        path = file.reference,
                        allowManagedTrashPayload = true
                    )
                )
                context.startActivity(Intent.createChooser(intent, file.name))
            }.onFailure { error ->
                if (error is kotlinx.coroutines.CancellationException) throw error
                reportError(
                    UiText.StringResource(R.string.cannot_open_file, listOf(error.localizedMessage.orEmpty()))
                )
            }
        }
    }

    private fun openImageViewer(
        resolution: AppFileOpenResolution.ViewImage,
        returnToBrowserPage: Boolean,
        selectedPaths: Set<String>,
        contextFiles: List<FileModel>,
        managedTrash: Boolean = false
    ) {
        val savedStateHandle = navController.currentBackStackEntry?.savedStateHandle
        if (resolution.contextPaths.isNotEmpty() && resolution.path in resolution.contextPaths) {
            savedStateHandle?.set(
                AppRoutes.IMAGE_VIEWER_CONTEXT_PATHS_KEY,
                ArrayList(resolution.contextPaths)
            )
            val filesByPath = contextFiles.associateBy(FileModel::reference)
            val orderedFiles = resolution.contextPaths.mapNotNull(filesByPath::get)
            if (orderedFiles.size == resolution.contextPaths.size) {
                savedStateHandle?.set(
                    AppRoutes.IMAGE_VIEWER_CONTEXT_NAMES_KEY,
                    ArrayList(orderedFiles.map(FileModel::name))
                )
                savedStateHandle?.set(
                    AppRoutes.IMAGE_VIEWER_CONTEXT_EXTENSIONS_KEY,
                    ArrayList(orderedFiles.map(FileModel::extension))
                )
                savedStateHandle?.set(
                    AppRoutes.IMAGE_VIEWER_CONTEXT_MIME_TYPES_KEY,
                    ArrayList(orderedFiles.map { it.mimeType.orEmpty() })
                )
                savedStateHandle?.set(
                    AppRoutes.IMAGE_VIEWER_CONTEXT_SIZES_KEY,
                    orderedFiles.map(FileModel::size).toLongArray()
                )
                savedStateHandle?.set(
                    AppRoutes.IMAGE_VIEWER_CONTEXT_MODIFIED_KEY,
                    orderedFiles.map(FileModel::lastModified).toLongArray()
                )
                savedStateHandle?.set(
                    AppRoutes.IMAGE_VIEWER_CONTEXT_CONTENT_URIS_KEY,
                    ArrayList(orderedFiles.map { it.nodeRef.contentUri.orEmpty() })
                )
                savedStateHandle?.set(
                    AppRoutes.IMAGE_VIEWER_CONTEXT_BACKEND_IDS_KEY,
                    ArrayList(orderedFiles.map { it.nodeRef.backendId })
                )
                savedStateHandle?.set(
                    AppRoutes.IMAGE_VIEWER_CONTEXT_BACKEND_IDENTITIES_KEY,
                    ArrayList(orderedFiles.map { it.nodeRef.backendIdentity.orEmpty() })
                )
            } else {
                clearViewerContextMetadata(savedStateHandle)
            }
        } else {
            savedStateHandle?.remove<ArrayList<String>>(AppRoutes.IMAGE_VIEWER_CONTEXT_PATHS_KEY)
            clearViewerContextMetadata(savedStateHandle)
        }
        if (selectedPaths.isNotEmpty()) {
            savedStateHandle?.set(
                AppRoutes.IMAGE_VIEWER_SELECTION_PATHS_KEY,
                ArrayList(selectedPaths)
            )
        } else {
            savedStateHandle?.remove<ArrayList<String>>(AppRoutes.IMAGE_VIEWER_SELECTION_PATHS_KEY)
        }
        if (returnToBrowserPage) {
            savedStateHandle?.set(BROWSER_VIEWER_RETURN_PENDING_KEY, true)
        }
        navController.navigate(
            AppRoutes.ImageViewer(
                initialPath = resolution.path,
                returnToBrowserPage = returnToBrowserPage,
                managedTrash = managedTrash
            )
        )
    }

    private fun clearViewerContextMetadata(savedStateHandle: androidx.lifecycle.SavedStateHandle?) {
        savedStateHandle?.remove<ArrayList<String>>(AppRoutes.IMAGE_VIEWER_CONTEXT_NAMES_KEY)
        savedStateHandle?.remove<ArrayList<String>>(AppRoutes.IMAGE_VIEWER_CONTEXT_EXTENSIONS_KEY)
        savedStateHandle?.remove<ArrayList<String>>(AppRoutes.IMAGE_VIEWER_CONTEXT_MIME_TYPES_KEY)
        savedStateHandle?.remove<LongArray>(AppRoutes.IMAGE_VIEWER_CONTEXT_SIZES_KEY)
        savedStateHandle?.remove<LongArray>(AppRoutes.IMAGE_VIEWER_CONTEXT_MODIFIED_KEY)
        savedStateHandle?.remove<ArrayList<String>>(AppRoutes.IMAGE_VIEWER_CONTEXT_CONTENT_URIS_KEY)
        savedStateHandle?.remove<ArrayList<String>>(AppRoutes.IMAGE_VIEWER_CONTEXT_BACKEND_IDS_KEY)
        savedStateHandle?.remove<ArrayList<String>>(AppRoutes.IMAGE_VIEWER_CONTEXT_BACKEND_IDENTITIES_KEY)
    }

    private fun FileModel.toInternalReference() =
        ExternalFileAccessHelper.ExternalFileReference(
            path = reference,
            displayName = name,
            sizeBytes = size,
            mimeType = mimeType,
            nodeRef = nodeRef
        )

    private fun openFileModelExternally(file: FileModel, forceChooser: Boolean) {
        coroutineScope.launch {
            runCatchingCancellable {
                val intent = ExternalFileAccessHelper.createOpenIntent(
                    context,
                    file.toInternalReference()
                )
                context.startActivity(
                    if (forceChooser) {
                        ExternalFileAccessHelper.createExternalOpenChooser(context, intent, file.name)
                    } else {
                        intent.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                    }
                )
            }.onFailure { error ->
                if (error is kotlinx.coroutines.CancellationException) throw error
                reportError(
                    UiText.StringResource(
                        R.string.cannot_open_file,
                        listOf(error.localizedMessage.orEmpty())
                    )
                )
            }
        }
    }

    private fun FileModel.toManagedTrashReference() =
        ExternalFileAccessHelper.ExternalFileReference(
            path = reference,
            displayName = name,
            sizeBytes = size,
            mimeType = mimeType,
            nodeRef = nodeRef,
            allowManagedTrashPayload = true
        )

    private fun reportError(message: UiText) {
        onFeedback(
            ArcileFeedbackEvent(
                message = message,
                severity = ArcileFeedbackSeverity.Error
            )
        )
    }
}

@Composable
internal fun rememberAppNavigationActions(
    navController: NavHostController,
    onOpenFile: (String) -> Unit,
    onOpenFileWith: (String) -> Unit,
    onRecordFileOpened: (String) -> Unit,
    fileOpenBehaviors: Map<String, FileOpenBehavior>,
    onFeedback: (ArcileFeedbackEvent) -> Unit
): AppNavigationActions {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val apkTargetState = rememberSaveable(stateSaver = ApkInstallTargetSaver) {
        mutableStateOf<AppFileOpenResolution.InstallApk?>(null)
    }
    return remember(
        context,
        navController,
        coroutineScope,
        onOpenFile,
        onOpenFileWith,
        onRecordFileOpened,
        fileOpenBehaviors,
        onFeedback
    ) {
        val pluginManager = PluginManager(context)
        AppNavigationActions(
            context = context,
            navController = navController,
            coroutineScope = coroutineScope,
            fileOpenResolver = AppFileOpenResolver(
                pluginGateway = InstalledPluginFileResolutionGateway(pluginManager),
                fileOpenBehaviors = fileOpenBehaviors
            ),
            onOpenFile = onOpenFile,
            onOpenFileWith = onOpenFileWith,
            onRecordFileOpened = onRecordFileOpened,
            onFeedback = onFeedback,
            apkTargetState = apkTargetState,
            pluginManager = pluginManager
        )
    }
}

internal val ApkInstallTargetSaver = Saver<AppFileOpenResolution.InstallApk?, List<String>>(
    save = { target ->
        target?.let { listOf(it.path, it.contentUri.orEmpty(), it.displayName.orEmpty()) + it.splitPaths }
            ?: emptyList()
    },
    restore = { saved ->
        if (saved.size < 3) null else AppFileOpenResolution.InstallApk(
            path = saved[0],
            contentUri = saved[1].takeIf(String::isNotEmpty),
            displayName = saved[2].takeIf(String::isNotEmpty),
            splitPaths = saved.drop(3)
        )
    }
)
