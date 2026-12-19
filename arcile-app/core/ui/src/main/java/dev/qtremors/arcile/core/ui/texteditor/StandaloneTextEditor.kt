@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package dev.qtremors.arcile.core.ui.texteditor

import dev.qtremors.arcile.core.ui.dialogs.DialogConfirmButton
import dev.qtremors.arcile.core.ui.dialogs.DialogDismissButton
import dev.qtremors.arcile.core.runtime.runCatchingCancellable
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.core.net.toUri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import dev.qtremors.arcile.core.ui.dialogs.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.externalfile.ExternalFileAccessHelper
import java.io.File
import java.util.concurrent.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import dev.qtremors.arcile.core.ui.theme.ArcileMotion
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LoadingIndicator

enum class TextEditorMode {
    EDIT, PREVIEW
}

private sealed interface TextLoadState {
    data object Loading : TextLoadState
    data object Ready : TextLoadState
    data class Failed(val message: String?) : TextLoadState
}

@Composable
fun StandaloneTextEditor(
    reference: String,
    title: String,
    sizeBytes: Long,
    writable: Boolean,
    supportsMarkdownPreview: Boolean,
    onNavigateBack: () -> Unit,
    onShare: () -> Unit,
    onOpenWith: () -> Unit,
    modifier: Modifier = Modifier,
    loadContent: (suspend () -> String)? = null,
    persistContent: (suspend (String) -> Result<Unit>)? = null,
    privateSession: Boolean = false
) {
    require(!privateSession || loadContent != null && (!writable || persistContent != null))
    val context = LocalContext.current
    val resources = LocalResources.current
    val coroutineScope = rememberCoroutineScope()
    var loadState by remember(reference) { mutableStateOf<TextLoadState>(TextLoadState.Loading) }
    var loadRequest by remember { mutableIntStateOf(0) }
    val session: TextEditorSession = if (privateSession) remember(reference) { TextEditorSession() }
        else viewModel(key = "text-editor:$reference")
    var textState by session::text
    var sessionInitialized by session::initialized
    var originalText by session::original
    var lineEnding by session::lineEnding
    var recoveryDraft by session::recoveryDraft
    var cursorStart by rememberSaveable(reference) { mutableIntStateOf(0) }
    var cursorEnd by rememberSaveable(reference) { mutableIntStateOf(0) }
    var mode by rememberSaveable(reference) {
        mutableStateOf(
            if (supportsMarkdownPreview && !writable) TextEditorMode.PREVIEW else TextEditorMode.EDIT
        )
    }
    var isSaving by remember { mutableStateOf(false) }
    var showUnsavedDialog by rememberSaveable { mutableStateOf(false) }
    var infoVisible by rememberSaveable { mutableStateOf(false) }
    var draftFailureShown by remember { mutableStateOf(false) }
    var undoStack by session::undo
    var redoStack by session::redo
    val editorScrollState = rememberScrollState()
    val previewScrollState = rememberScrollState()
    val snackbarHostState = remember { androidx.compose.material3.SnackbarHostState() }
    var bottomChromeHeightPx by remember { mutableIntStateOf(0) }

    // A text too long for a text field opens read-only in a list; see MAX_EDITABLE_CHARS.
    val tooLargeToEdit = loadState is TextLoadState.Ready && !textFitsTextField(originalText)
    val editable = writable && !tooLargeToEdit
    val isDirty = editable && textState.text != originalText

    LaunchedEffect(reference, loadRequest) {
        loadState = TextLoadState.Loading
        val loaded = withContext(Dispatchers.IO) {
            runCatchingCancellable {
                val source = (loadContent?.invoke() ?: readTextFileContent(context, reference)).toEditableText()
                if (!textFitsEditor(source.text)) throw TextTooLargeException()
                val draft = if (!privateSession && writable && !sessionInitialized) readRecoveryDraft(context, reference) else null
                source to draft
            }
        }
        loaded.fold(
            onSuccess = { (source, restoredDraft) ->
                if (!sessionInitialized) {
                    val sourceText = source.text
                    lineEnding = source.lineEnding
                    originalText = sourceText
                    recoveryDraft = restoredDraft?.takeUnless { it.matches(sourceText) || it.text == sourceText }
                    val restoredText = restoredDraft?.takeIf { it.matches(sourceText) }?.text ?: sourceText
                    textState = TextFieldValue(restoredText, TextRange(cursorStart.coerceIn(0, restoredText.length), cursorEnd.coerceIn(0, restoredText.length)))
                    sessionInitialized = true
                }
                loadState = TextLoadState.Ready
            },
            onFailure = { error ->
                if (error is CancellationException) throw error
                loadState = TextLoadState.Failed(if (error is TextTooLargeException)
                    resources.getString(R.string.text_editor_too_large) else error.localizedMessage)
            }
        )
    }

    LaunchedEffect(textState.selection, sessionInitialized) {
        if (sessionInitialized) {
            cursorStart = textState.selection.start
            cursorEnd = textState.selection.end
        }
    }

    LaunchedEffect(reference, textState.text, originalText, sessionInitialized, isSaving, recoveryDraft) {
        if (privateSession || !writable || !sessionInitialized || isSaving || recoveryDraft != null) return@LaunchedEffect
        delay(600)
        val textToPersist = textState.text
        val draftResult = withContext(Dispatchers.IO) {
            val draftContext = currentCoroutineContext()
            runCatchingCancellable {
                if (textToPersist != originalText) {
                    writeDraft(context, reference, originalText, textToPersist) { draftContext.ensureActive() }
                } else {
                    clearMatchingDraft(context, reference, originalText) { draftContext.ensureActive() }
                }
            }
        }
        if (draftResult.isFailure && !draftFailureShown) {
            draftFailureShown = true
            coroutineScope.launch {
                snackbarHostState.showSnackbar(resources.getString(R.string.text_editor_draft_failed))
            }
        }
    }

    val attemptBack: () -> Unit = {
        when {
            infoVisible -> infoVisible = false
            isSaving -> coroutineScope.launch {
                snackbarHostState.showSnackbar(resources.getString(R.string.text_editor_wait_for_save))
            }
            isDirty -> showUnsavedDialog = true
            else -> onNavigateBack()
        }
    }

    PredictiveBackHandler(enabled = infoVisible) { progress ->
        try {
            progress.collect { }
            infoVisible = false
        } catch (error: CancellationException) {
            throw error
        }
    }
    BackHandler(enabled = !infoVisible, onBack = attemptBack)

    fun updateTextWithHistory(newValue: TextFieldValue) {
        if (!writable) return
        if (!textFitsEditor(newValue.text)) {
            coroutineScope.launch { snackbarHostState.showSnackbar(resources.getString(R.string.text_editor_edit_limit)) }
            return
        }
        if (newValue.text != textState.text) {
            undoStack = boundedEditorHistory(undoStack + textState, emptyList()).first
            redoStack = emptyList()
        }
        textState = newValue
    }

    fun handleUndo() {
        val previous = undoStack.lastOrNull() ?: return
        val history = boundedEditorHistory(undoStack.dropLast(1), redoStack + textState)
        undoStack = history.first
        redoStack = history.second
        textState = previous
    }

    fun handleRedo() {
        val next = redoStack.lastOrNull() ?: return
        val history = boundedEditorHistory(undoStack + textState, redoStack.dropLast(1))
        undoStack = history.first
        redoStack = history.second
        textState = next
    }

    fun insertFormatting(prefix: String, suffix: String) {
        if (!writable) return
        updateTextWithHistory(formatEditorSelection(textState, prefix, suffix))
    }

    fun performSave(onSuccess: () -> Unit = {}) {
        if (!writable || isSaving || !isDirty) return
        val snapshot = textState.text
        isSaving = true
        coroutineScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatchingCancellable {
                    // Preserve this snapshot durably before any provider can truncate its target.
                    if (!privateSession) writeDraft(context, reference, originalText, snapshot)
                    val fileText = snapshot.withLineEnding(lineEnding)
                    (persistContent?.invoke(fileText)
                        ?: writeAndVerifyTextFile(context, reference, fileText)).getOrThrow()
                }
            }
            isSaving = false
            result.fold(
                onSuccess = {
                    originalText = snapshot
                    withContext(Dispatchers.IO) {
                        // Keep newer edits even if they arrived while publication was running.
                        if (!privateSession && textState.text == snapshot) clearDraft(context, reference)
                    }
                    val noNewEdits = textState.text == snapshot
                    // The title already reads "Saved"; only a provider's limitation is worth a message.
                    if (persistContent == null && reference.toUri().scheme == "content") coroutineScope.launch {
                        snackbarHostState.showSnackbar(resources.getString(R.string.text_editor_provider_save_success))
                    }
                    if (noNewEdits) onSuccess()
                },
                onFailure = { error ->
                    if (error is CancellationException) throw error
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar(
                            resources.getString(
                                R.string.text_editor_save_failed_detail,
                                error.localizedMessage ?: resources.getString(R.string.text_editor_unknown_error)
                            )
                        )
                    }
                }
            )
        }
    }

    fun afterSavingIfNeeded(action: () -> Unit) {
        if (isDirty) performSave(onSuccess = action) else action()
    }

    recoveryDraft?.let { draft ->
        AlertDialog(
            onDismissRequest = { recoveryDraft = null },
            title = { Text(stringResource(R.string.text_editor_recover_draft)) },
            text = { Text(stringResource(R.string.text_editor_recover_draft_message)) },
            confirmButton = {
                DialogConfirmButton(
                    text = stringResource(R.string.text_editor_recover_draft),
                    onClick = {
                        textState = TextFieldValue(draft.text)
                        recoveryDraft = null
                    }
                )
            },
            dismissButton = {
                DialogDismissButton(
                    onClick = { recoveryDraft = null },
                    text = stringResource(R.string.text_editor_keep_current)
                )
            }
        )
    }

    Surface(
        modifier = modifier.fillMaxSize().imePadding(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(Modifier.fillMaxSize()) {
            when (val state = loadState) {
                TextLoadState.Loading -> LoadingIndicator(
                    modifier = Modifier.align(Alignment.Center)
                )
                is TextLoadState.Failed -> LoadFailure(
                    message = state.message,
                    onRetry = { loadRequest += 1 },
                    onOpenWith = onOpenWith,
                    modifier = Modifier.align(Alignment.Center)
                )
                TextLoadState.Ready -> {
                    val editorTextStyle = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 15.sp,
                        lineHeight = 23.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.92f)
                    )
                    val topPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 92.dp
                    val bottomPadding = if (
                        editable && supportsMarkdownPreview && mode == TextEditorMode.EDIT
                    ) {
                        168.dp
                    } else {
                        104.dp
                    } + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                    if (tooLargeToEdit) {
                        LargeTextView(
                            text = textState.text,
                            textStyle = editorTextStyle,
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                start = 18.dp,
                                top = topPadding + 12.dp,
                                end = 18.dp,
                                bottom = bottomPadding + 12.dp
                            )
                        )
                    } else AnimatedContent(
                        targetState = mode,
                        modifier = Modifier.fillMaxSize(),
                        transitionSpec = {
                            fadeIn(ArcileMotion.spring(stiffness = Spring.StiffnessLow)) togetherWith
                                fadeOut(ArcileMotion.spring(stiffness = Spring.StiffnessLow))
                        },
                        label = "editorModeTransition"
                    ) { targetMode ->
                        if (targetMode == TextEditorMode.PREVIEW && supportsMarkdownPreview) {
                            MarkdownRenderer(
                                content = textState.text,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(previewScrollState)
                                    .padding(top = topPadding, bottom = bottomPadding)
                            )
                        } else {
                            BasicTextField(
                                value = textState,
                                onValueChange = ::updateTextWithHistory,
                                readOnly = !writable,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(editorScrollState)
                                    .padding(
                                        start = 18.dp,
                                        top = topPadding + 12.dp,
                                        end = 18.dp,
                                        bottom = bottomPadding + 12.dp
                                    ),
                                textStyle = editorTextStyle,
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                decorationBox = { innerTextField ->
                                    Box {
                                        // An empty file otherwise looks like one that never loaded.
                                        if (textState.text.isEmpty()) Text(
                                            text = stringResource(R.string.text_editor_empty),
                                            style = editorTextStyle,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                        )
                                        innerTextField()
                                    }
                                }
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = !infoVisible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter)
            ) {
                TextEditorTopChrome(
                    title = title,
                    isDirty = isDirty,
                    isSaving = isSaving,
                    writable = editable,
                    onNavigateBack = attemptBack,
                    loading = loadState is TextLoadState.Loading,
                    tooLargeToEdit = tooLargeToEdit
                )
            }
            AnimatedVisibility(
                visible = loadState is TextLoadState.Ready && !infoVisible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter)
                    .onSizeChanged { bottomChromeHeightPx = it.height }
            ) {
                TextEditorBottomChrome(
                    text = textState.text,
                    mode = mode,
                    writable = editable,
                    supportsMarkdownPreview = supportsMarkdownPreview,
                    isDirty = isDirty,
                    isSaving = isSaving,
                    canUndo = undoStack.isNotEmpty(),
                    canRedo = redoStack.isNotEmpty(),
                    onModeSelected = { mode = it },
                    onUndo = ::handleUndo,
                    onRedo = ::handleRedo,
                    onSave = { performSave() },
                    onShare = { afterSavingIfNeeded(onShare) },
                    onInfo = { infoVisible = true },
                    onOpenWith = { afterSavingIfNeeded(onOpenWith) },
                    onFormat = ::insertFormatting
                )
            }
            if (infoVisible) {
                TextDocumentInfoSheet(
                    title = title,
                    reference = reference,
                    sizeBytes = if (editable) textState.text.withLineEnding(lineEnding).toByteArray().size.toLong() else sizeBytes,
                    text = textState.text,
                    onDismiss = { infoVisible = false }
                )
            }
            val density = LocalDensity.current
            dev.qtremors.arcile.core.ui.ArcileSnackbarHost(
                hostState = snackbarHostState,
                // Above the bottom toolbar when it shows; its height already includes the navigation bar.
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .then(
                        if (bottomChromeHeightPx > 0) Modifier.padding(bottom = with(density) { bottomChromeHeightPx.toDp() })
                        else Modifier.navigationBarsPadding()
                    )
            )
        }
    }

    if (showUnsavedDialog) {
        AlertDialog(
            onDismissRequest = { showUnsavedDialog = false },
            title = { Text(stringResource(R.string.text_editor_unsaved_changes)) },
            text = { Text(stringResource(R.string.text_editor_unsaved_changes_message)) },
            confirmButton = {
                DialogConfirmButton(
                    text = stringResource(R.string.text_editor_save_and_exit),
                    onClick = {
                        showUnsavedDialog = false
                        performSave(onSuccess = onNavigateBack)
                    }
                )
            },
            dismissButton = {
                Row {
                    DialogDismissButton(onClick = { showUnsavedDialog = false })
                    // Discard throws the edits away, so it is red, but still a text button: Save is the action.
                    DialogDismissButton(
                        onClick = {
                            showUnsavedDialog = false
                            if (!privateSession) clearDraft(context, reference)
                            onNavigateBack()
                        },
                        text = stringResource(R.string.text_editor_discard),
                        destructive = true
                    )
                }
            }
        )
    }
}

@Composable
private fun LoadFailure(
    message: String?,
    onRetry: () -> Unit,
    onOpenWith: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .padding(24.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = stringResource(R.string.text_editor_load_failed),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        if (!message.isNullOrBlank()) {
            Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onRetry, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.retry)) }
            TextButton(onClick = onOpenWith, shapes = ButtonDefaults.shapes()) {
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.viewer_open_with))
            }
        }
    }
}

internal fun readTextFileContent(context: Context, reference: String): String {
    val uri = reference.toUri()
    return when (uri.scheme) {
        "content" -> context.contentResolver.openInputStream(uri)?.use {
            readBoundedText(it)
        } ?: error("Unable to open the document for reading")
        "file", null -> {
            val file = if (uri.scheme == "file") File(uri.path.orEmpty()) else File(reference)
            require(file.isFile && ExternalFileAccessHelper.isAllowedUserFile(context, file)) {
                "Access denied or file does not exist"
            }
            file.inputStream().use { readBoundedText(it) }
        }
        else -> error("Unsupported URI scheme ${uri.scheme}")
    }
}

/**
 * Publishes [content] to the document. The caller writes the recovery draft first, once.
 *
 * Local files go through [persistAtomicText], which needs no read-back. Content providers can
 * silently truncate or keep stale bytes, so only they are read back to verify the save.
 */
internal fun writeAndVerifyTextFile(
    context: Context,
    reference: String,
    content: String
): Result<Unit> {
    val uri = reference.toUri()
    return when (uri.scheme) {
        "content" -> persistVerifiedText(
            content = content,
            write = { snapshot ->
                context.contentResolver.openOutputStream(uri, "wt")?.use {
                    it.bufferedWriter().use { writer -> writer.write(snapshot) }
                } ?: error("The document provider did not allow writing")
            },
            read = { readTextFileContent(context, reference) }
        )
        "file", null -> runCatching {
            val file = if (uri.scheme == "file") File(uri.path.orEmpty()) else File(reference)
            require(
                file.isFile &&
                    file.canWrite() &&
                    ExternalFileAccessHelper.isAllowedUserFile(context, file)
            ) {
                "The file is read-only or no longer available"
            }
            persistAtomicText(file, content).getOrThrow()
            // The replace is a rename, which Android's media index does not notice on its own;
            // without this, category lists keep the old size and date.
            android.media.MediaScannerConnection.scanFile(
                context.applicationContext, arrayOf(file.absolutePath), null, null
            )
        }
        else -> Result.failure(IllegalStateException("Unsupported URI scheme ${uri.scheme}"))
    }
}

internal fun persistVerifiedText(
    content: String,
    write: (String) -> Unit,
    read: () -> String
): Result<Unit> = runCatching {
    write(content)
    check(read() == content) { "The provider did not persist the complete document" }
}
