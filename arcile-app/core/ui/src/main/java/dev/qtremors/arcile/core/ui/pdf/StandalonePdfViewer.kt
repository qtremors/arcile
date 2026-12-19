package dev.qtremors.arcile.core.ui.pdf

import dev.qtremors.arcile.core.runtime.runCatchingCancellable
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.RectF
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.LruCache
import androidx.activity.compose.BackHandler
import androidx.annotation.RequiresApi
import androidx.core.net.toUri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.ScreenLockPortrait
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.presentation.formatFileSize
import dev.qtremors.arcile.core.ui.ArcileDropdownMenu
import dev.qtremors.arcile.core.ui.ArcileDropdownMenuItem
import dev.qtremors.arcile.core.ui.ArcileSnackbarHost
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.SplitButtonGroup
import dev.qtremors.arcile.core.ui.ToolbarAction
import dev.qtremors.arcile.core.ui.rememberArcileHaptics
import dev.qtremors.arcile.core.ui.theme.LocalMarqueeFilenames
import dev.qtremors.arcile.core.storage.domain.FileModel
import dev.qtremors.arcile.core.storage.domain.StorageNodeCapabilities
import dev.qtremors.arcile.core.storage.domain.StorageNodeRef
import dev.qtremors.arcile.core.ui.viewer.ViewerActionHost
import dev.qtremors.arcile.core.ui.viewer.ViewerFileAction
import dev.qtremors.arcile.core.ui.viewer.PrivateViewerActions
import dev.qtremors.arcile.core.ui.viewer.ViewerSourceScope
import dev.qtremors.arcile.core.ui.viewer.rememberViewerActionController
import java.io.Closeable
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import kotlin.math.sqrt
import dev.qtremors.arcile.core.ui.theme.ArcileMotion
import dev.qtremors.arcile.core.ui.ArcileModalSheet
data class PdfPageSize(
    val width: Int,
    val height: Int
) {
    val aspectRatio: Float
        get() = width.toFloat() / height.coerceAtLeast(1).toFloat()
}
internal data class PdfTextMatch(
    val pageIndex: Int,
    val bounds: List<RectF>
)

/**
 * Thread-safe, bounded PdfRenderer owner shared by the internal and global viewers.
 */
class PdfDocumentHandle private constructor(
    private val descriptor: ParcelFileDescriptor,
    private val renderer: PdfRenderer,
    val pageSizes: List<PdfPageSize>
) : Closeable {
    private val renderLock = Any()
    private var closed = false
    private val bitmapCache = object : LruCache<String, Bitmap>(BITMAP_CACHE_KIB) {
        override fun sizeOf(key: String, value: Bitmap): Int =
            (value.byteCount / 1024).coerceAtLeast(1)
    }

    val pageCount: Int
        get() = pageSizes.size

    fun renderPage(pageIndex: Int, requestedWidthPx: Int): Bitmap = synchronized(renderLock) {
        check(!closed) { "PDF document is closed" }
        require(pageIndex in pageSizes.indices) { "Invalid PDF page" }
        val size = pageSizes[pageIndex]
        val requestedWidth = requestedWidthPx.coerceIn(MIN_RENDER_WIDTH_PX, MAX_RENDER_EDGE_PX)
        val requestedHeight = (
            requestedWidth.toFloat() *
                size.height.coerceAtLeast(1).toFloat() /
                size.width.coerceAtLeast(1).toFloat()
            ).roundToInt().coerceAtLeast(1)
        val pixelCount = requestedWidth.toLong() * requestedHeight.toLong()
        val scale = if (pixelCount > MAX_RENDER_PIXELS) {
            sqrt(MAX_RENDER_PIXELS.toDouble() / pixelCount.toDouble()).toFloat()
        } else {
            1f
        }
        val width = (requestedWidth * scale).roundToInt().coerceAtLeast(1)
        val height = (requestedHeight * scale).roundToInt().coerceAtLeast(1)
        val cacheKey = "$pageIndex:$width:$height"
        bitmapCache.get(cacheKey)?.let { return@synchronized it }

        val bitmap = androidx.core.graphics.createBitmap(width, height).apply { eraseColor(AndroidColor.WHITE) }
        renderer.openPage(pageIndex).use { page ->
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        }
        bitmapCache.put(cacheKey, bitmap)
        bitmap
    }

    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    internal fun searchText(query: String): List<PdfTextMatch> = synchronized(renderLock) {
        check(!closed) { "PDF document is closed" }
        require(query.isNotBlank())
        pageSizes.indices.flatMap { pageIndex ->
            renderer.openPage(pageIndex).use { page ->
                page.searchText(query).map { match ->
                    PdfTextMatch(pageIndex, match.bounds.map(::RectF))
                }
            }
        }
    }

    override fun close() = synchronized(renderLock) {
        if (closed) return@synchronized
        closed = true
        bitmapCache.evictAll()
        renderer.close()
        descriptor.close()
    }

    companion object {
        fun open(context: Context, reference: String): PdfDocumentHandle {
            val descriptor = openDescriptor(context, reference)
                ?: throw IllegalArgumentException("Unable to open PDF")
            return open(descriptor)
        }

        private fun open(descriptor: ParcelFileDescriptor): PdfDocumentHandle {
            try {
                val renderer = PdfRenderer(descriptor)
                try {
                    val sizes = (0 until renderer.pageCount).map { index ->
                        renderer.openPage(index).use { page ->
                            PdfPageSize(page.width, page.height)
                        }
                    }
                    require(sizes.isNotEmpty()) { "PDF contains no pages" }
                    return PdfDocumentHandle(descriptor, renderer, sizes)
                } catch (error: Throwable) {
                    renderer.close()
                    throw error
                }
            } catch (error: Throwable) {
                descriptor.close()
                throw error
            }
        }

        internal fun openPrivate(descriptor: ParcelFileDescriptor): PdfDocumentHandle = open(descriptor)

        private fun openDescriptor(context: Context, reference: String): ParcelFileDescriptor? {
            val uri = runCatching { reference.toUri() }.getOrNull()
            return if (uri?.scheme == "content") {
                context.contentResolver.openFileDescriptor(uri, "r")
            } else {
                val file = when (uri?.scheme) {
                    "file" -> File(uri.path.orEmpty())
                    else -> File(reference)
                }
                if (!file.isFile) null else {
                    ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                }
            }
        }

        private const val MIN_RENDER_WIDTH_PX = 320
        private const val MAX_RENDER_EDGE_PX = 3_072
        private const val MAX_RENDER_PIXELS = 8_000_000L
        private const val BITMAP_CACHE_KIB = 64 * 1024
    }
}

private sealed interface PdfLoadState {
    data object Loading : PdfLoadState
    data class Ready(val document: PdfDocumentHandle) : PdfLoadState
    data class Failed(val message: String?) : PdfLoadState
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun StandalonePdfViewer(
    reference: String,
    title: String,
    sizeBytes: Long,
    onNavigateBack: () -> Unit,
    onShare: () -> Unit,
    onOpenWith: () -> Unit,
    onFileRenamed: (String, FileModel) -> Unit = { _, _ -> },
    onFileDeleted: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    openPrivateDescriptor: (() -> ParcelFileDescriptor)? = null,
    privateFileActions: PrivateViewerActions? = null
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val view = LocalView.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val horizontalScrollState = rememberScrollState()
    val marqueeEnabled = LocalMarqueeFilenames.current
    val isPrivate = openPrivateDescriptor != null
    val isExternalReference = remember(reference, isPrivate) {
        isPrivate || runCatching { android.net.Uri.parse(reference).scheme == "content" }.getOrDefault(false)
    }
    val currentFile = remember(reference, title, sizeBytes, isExternalReference) {
        val capabilities = if (isExternalReference) {
            StorageNodeCapabilities(
                canRead = true,
                canWrite = false,
                canDelete = false,
                canTrash = false,
                canArchive = false,
                canRename = false,
                canCopy = false,
                canMove = false,
                canShare = true,
                canOpenWith = true
            )
        } else {
            StorageNodeCapabilities(canTrash = true)
        }
        FileModel(
            name = title,
            reference = reference,
            size = sizeBytes,
            extension = "pdf",
            mimeType = "application/pdf",
            nodeRef = StorageNodeRef.local(reference, capabilities = capabilities).copy(
                contentUri = reference.takeIf { isExternalReference && !isPrivate }
            )
        )
    }
    val viewerActionController = rememberViewerActionController(
        currentFile = currentFile,
        sourceScope = if (isExternalReference) ViewerSourceScope.External else ViewerSourceScope.Normal,
        onFileRenamed = onFileRenamed,
        onFileDeleted = onFileDeleted
    )
    val fileActions = if (isPrivate) privateFileActions else null
    val allowedFileActions = fileActions?.allowedActions ?: viewerActionController.state.allowedActions
    val performFileAction: (ViewerFileAction) -> Unit = { action ->
        if (action in allowedFileActions) {
            if (fileActions != null) fileActions.dispatch(action)
            else when (action) {
                ViewerFileAction.Share -> onShare()
                ViewerFileAction.OpenWith -> onOpenWith()
                ViewerFileAction.Properties -> Unit // The PDF information sheet is opened below.
                else -> if (!isPrivate) viewerActionController.onAction(action)
            }
        }
    }
    var uiVisible by remember { mutableStateOf(true) }
    var infoVisible by remember { mutableStateOf(false) }
    // Never restored from saved state: each private print needs a fresh confirmation in this session.
    var privatePrintConfirmation by remember(reference) { mutableStateOf(false) }
    var searchVisible by if (isPrivate) remember(reference) { mutableStateOf(false) }
        else rememberSaveable(reference) { mutableStateOf(false) }
    var searchQuery by if (isPrivate) remember(reference) { mutableStateOf("") }
        else rememberSaveable(reference) { mutableStateOf("") }
    var searchMatches by remember(reference) { mutableStateOf(emptyList<PdfTextMatch>()) }
    // Pages fill the screen while the chrome is hidden, as in the image viewer.
    dev.qtremors.arcile.core.ui.viewer.ViewerSystemBars(chromeVisible = uiVisible || infoVisible || searchVisible)
    var activeSearchIndex by remember(reference) { mutableIntStateOf(0) }
    var searchStatus by remember(reference) { mutableStateOf<PdfSearchStatus?>(null) }
    var keepScreenOn by rememberSaveable(reference) { mutableStateOf(false) }
    var zoom by remember(reference) { mutableFloatStateOf(1f) }
    var loadState by remember(reference) { mutableStateOf<PdfLoadState>(PdfLoadState.Loading) }

    LaunchedEffect(reference, isPrivate) {
        loadState = PdfLoadState.Loading
        var opened: PdfDocumentHandle? = null
        try {
            withContext(Dispatchers.IO) {
                opened = if (openPrivateDescriptor != null) PdfDocumentHandle.openPrivate(openPrivateDescriptor())
                else PdfDocumentHandle.open(context, reference)
            }
            loadState = PdfLoadState.Ready(requireNotNull(opened))
            opened = null
        } catch (error: kotlinx.coroutines.CancellationException) {
            throw error
        } catch (error: Exception) {
            loadState = PdfLoadState.Failed(error.localizedMessage)
        } finally {
            opened?.close()
        }
    }
    val document = (loadState as? PdfLoadState.Ready)?.document
    DisposableEffect(document) {
        onDispose { document?.close() }
    }
    DisposableEffect(view, keepScreenOn) {
        view.keepScreenOn = keepScreenOn
        onDispose { view.keepScreenOn = false }
    }

    LaunchedEffect(searchVisible, searchQuery, document) {
        if (!searchVisible || searchQuery.isBlank() || document == null) {
            searchMatches = emptyList()
            activeSearchIndex = 0
            searchStatus = null
            return@LaunchedEffect
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            searchMatches = emptyList()
            searchStatus = PdfSearchStatus.Unsupported
            return@LaunchedEffect
        }
        delay(PDF_SEARCH_DEBOUNCE_MILLIS)
        searchStatus = PdfSearchStatus.Searching
        val result = withContext(Dispatchers.IO) {
            runCatchingCancellable { document.searchText(searchQuery.trim()) }
        }
        result.fold(
            onSuccess = { matches ->
                searchMatches = matches
                activeSearchIndex = 0
                searchStatus = if (matches.isEmpty()) PdfSearchStatus.NoResults else null
                matches.firstOrNull()?.let { listState.animateScrollToItem(it.pageIndex) }
            },
            onFailure = {
                searchMatches = emptyList()
                searchStatus = PdfSearchStatus.Failed
            }
        )
    }

    BackHandler(enabled = infoVisible || searchVisible) {
        if (searchVisible) {
            searchVisible = false
            searchQuery = ""
        } else {
            infoVisible = false
        }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = Color(0xFF202124)
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val density = LocalDensity.current
            val baseWidthPx = with(density) { maxWidth.roundToPx() }
            val pageWidth = maxWidth * zoom
            val pageCount = document?.pageCount ?: 0
            val currentPage by remember(listState, pageCount) {
                androidx.compose.runtime.derivedStateOf {
                    listState.firstVisibleItemIndex.takeIf { pageCount > 0 }?.coerceAtMost(pageCount - 1) ?: 0
                }
            }
            when (val currentLoadState = loadState) {
                PdfLoadState.Loading -> LoadingIndicator(
                    color = Color.White,
                    modifier = Modifier.align(Alignment.Center)
                )
                is PdfLoadState.Failed -> PdfLoadFailure(
                    onOpenWith = onOpenWith,
                    modifier = Modifier.align(Alignment.Center)
                )
                is PdfLoadState.Ready -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .horizontalScroll(horizontalScrollState)
                            .pointerInput(currentLoadState.document) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    do {
                                        val event = awaitPointerEvent()
                                        if (event.changes.count { it.pressed } >= 2) {
                                            val zoomChange = event.calculateZoom()
                                            if (zoomChange.isFinite() && zoomChange > 0f) {
                                                zoom = (zoom * zoomChange).coerceIn(MIN_ZOOM, MAX_ZOOM)
                                            }
                                            event.changes.forEach { change ->
                                                if (change.positionChanged()) change.consume()
                                            }
                                        }
                                    } while (event.changes.any { it.pressed })
                                }
                            }
                    ) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .width(pageWidth)
                                .fillMaxSize(),
                            contentPadding = PaddingValues(
                                // The floating title bar sits below the status bar, so clear both. The
                                // insets ignore visibility, so pages stay put when the bars hide.
                                top = 88.dp + WindowInsets.statusBarsIgnoringVisibility.asPaddingValues().calculateTopPadding(),
                                bottom = 120.dp + WindowInsets.navigationBarsIgnoringVisibility.asPaddingValues().calculateBottomPadding(),
                                start = 12.dp,
                                end = 12.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            items(
                                items = currentLoadState.document.pageSizes.indices.toList(),
                                key = { it }
                            ) { pageIndex ->
                                PdfPage(
                                    document = currentLoadState.document,
                                    pageIndex = pageIndex,
                                    requestedWidthPx = (baseWidthPx * zoom).roundToInt(),
                                    matches = searchMatches.filter { it.pageIndex == pageIndex },
                                    activeMatch = searchMatches.getOrNull(activeSearchIndex)
                                        ?.takeIf { it.pageIndex == pageIndex },
                                    onTap = { uiVisible = !uiVisible },
                                    onDoubleTap = {
                                        zoom = if (zoom > 1f) 1f else 2f
                                    }
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = uiVisible && !infoVisible && !searchVisible,
                enter = fadeIn(ArcileMotion.spring(stiffness = Spring.StiffnessLow)),
                exit = fadeOut(ArcileMotion.spring(stiffness = Spring.StiffnessLow)),
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
            ) {
                PdfTopChrome(
                    title = title,
                    page = currentPage,
                    pageCount = document?.pageCount ?: 0,
                    marqueeEnabled = marqueeEnabled,
                    onNavigateBack = onNavigateBack,
                    // Text search needs the Android 15 PDF APIs; below that there is no button to tap.
                    onSearch = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                        { searchVisible = true }
                    } else null
                )
            }

            AnimatedVisibility(
                visible = searchVisible && !infoVisible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
            ) {
                val statusText = when (searchStatus) {
                    PdfSearchStatus.Searching -> stringResource(R.string.pdf_searching)
                    PdfSearchStatus.NoResults -> stringResource(R.string.pdf_search_no_results)
                    PdfSearchStatus.Failed -> stringResource(R.string.pdf_search_failed)
                    PdfSearchStatus.Unsupported -> stringResource(R.string.pdf_search_requires_android_15)
                    null -> null
                }
                PdfSearchChrome(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    resultPosition = activeSearchIndex + 1,
                    resultCount = searchMatches.size,
                    statusText = statusText,
                    onPrevious = {
                        if (searchMatches.isNotEmpty()) {
                            activeSearchIndex = (activeSearchIndex - 1).mod(searchMatches.size)
                            coroutineScope.launch {
                                listState.animateScrollToItem(searchMatches[activeSearchIndex].pageIndex)
                            }
                        }
                    },
                    onNext = {
                        if (searchMatches.isNotEmpty()) {
                            activeSearchIndex = (activeSearchIndex + 1).mod(searchMatches.size)
                            coroutineScope.launch {
                                listState.animateScrollToItem(searchMatches[activeSearchIndex].pageIndex)
                            }
                        }
                    },
                    onClose = {
                        searchVisible = false
                        searchQuery = ""
                    }
                )
            }

            AnimatedVisibility(
                // A PDF that failed to open keeps the menu, so it can still be renamed, shared or deleted.
                visible = uiVisible && (document != null || loadState is PdfLoadState.Failed) && !infoVisible && !searchVisible,
                enter = fadeIn(ArcileMotion.spring(stiffness = Spring.StiffnessLow)),
                exit = fadeOut(ArcileMotion.spring(stiffness = Spring.StiffnessLow)),
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
            ) {
                run {
                    val pageCount = document?.pageCount ?: 0
                    PdfBottomChrome(
                        page = currentPage,
                        pageCount = pageCount,
                        documentOpen = document != null,
                        zoom = zoom,
                        onZoomOut = { zoom = (zoom - ZOOM_STEP).coerceAtLeast(MIN_ZOOM) },
                        onZoomIn = { zoom = (zoom + ZOOM_STEP).coerceAtMost(MAX_ZOOM) },
                        onFit = {
                            zoom = 1f
                            coroutineScope.launch { horizontalScrollState.animateScrollTo(0) }
                        },
                        onPageChange = { target ->
                            coroutineScope.launch {
                                listState.scrollToItem(target.coerceIn(0, (pageCount - 1).coerceAtLeast(0)))
                            }
                        },
                        onInfo = { infoVisible = true },
                        onShare = { performFileAction(ViewerFileAction.Share) },
                        onOpenWith = { performFileAction(ViewerFileAction.OpenWith) },
                        keepScreenOn = keepScreenOn,
                        onKeepScreenOnChange = { keepScreenOn = it },
                        onPrint = if (document == null) null else if (isPrivate) ({ privatePrintConfirmation = true }) else ({
                            printPdf(context, reference, title).onFailure {
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(resources.getString(R.string.pdf_print_failed))
                                }
                            }
                        }),
                        viewerActions = allowedFileActions,
                        onViewerAction = { action ->
                            if (action == ViewerFileAction.Properties && action in allowedFileActions) infoVisible = true
                            else performFileAction(action)
                        }
                    )
                }
            }

            ArcileSnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 112.dp)
            )
            }
            if (!isPrivate) ViewerActionHost(viewerActionController)
        }

    if (privatePrintConfirmation && openPrivateDescriptor != null) {
        PrivatePdfPrintDialog(
            onDismiss = { privatePrintConfirmation = false },
            onConfirm = {
                privatePrintConfirmation = false
                printPdf(context, title) {
                    ParcelFileDescriptor.AutoCloseInputStream(openPrivateDescriptor())
                }.onFailure {
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar(resources.getString(R.string.pdf_print_failed))
                    }
                }
            }
        )
    }

    if (infoVisible) {
        ArcileModalSheet(
            onDismissRequest = { infoVisible = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ) {
            PdfInfoSheet(
                title = title,
                reference = reference.takeUnless { isPrivate },
                sizeBytes = sizeBytes,
                pageCount = document?.pageCount ?: 0
            )
        }
    }
}
