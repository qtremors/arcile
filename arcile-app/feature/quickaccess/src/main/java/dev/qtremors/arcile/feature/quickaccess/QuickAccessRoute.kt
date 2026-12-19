package dev.qtremors.arcile.feature.quickaccess

import dev.qtremors.arcile.core.ui.dialogs.DialogDismissButton
import android.content.ContentResolver
import android.net.Uri
import androidx.core.net.toUri
import android.provider.DocumentsContract
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import dev.qtremors.arcile.core.ui.picker.FolderPickerDialog
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material3.Text
import androidx.compose.ui.res.stringResource
import dev.qtremors.arcile.core.storage.domain.QuickAccessItem
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.dialogs.AlertDialog

internal data class QuickAccessActions(
    val navigateBack: () -> Unit,
    val navigateToPath: (String) -> Unit,
    val openFile: (String) -> Unit,
    val navigateToSaf: (String) -> Unit,
    val navigateToRestrictedFolder: (QuickAccessItem) -> Unit,
    val togglePin: (QuickAccessItem) -> Unit,
    val removeItem: (QuickAccessItem) -> Unit,
    val addCustomFolder: (String, String) -> Unit,
    val chooseFolder: () -> Unit,
    val addFilesShortcut: () -> Unit,
    val addAndroidDataShortcut: () -> Unit,
    val addAndroidObbShortcut: () -> Unit,
    val movePinnedItem: (String, Int) -> Unit
)

@Composable
internal fun QuickAccessRoute(
    onNavigateBack: () -> Unit,
    onDestination: (QuickAccessDestination) -> Unit,
    viewModel: QuickAccessViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var choosingFolder by rememberSaveable { mutableStateOf(false) }

    QuickAccessScreen(
        state = state,
        actions = QuickAccessActions(
            navigateBack = onNavigateBack,
            navigateToPath = { path ->
                onDestination(QuickAccessDestination.LocalPath(path))
            },
            openFile = { path -> onDestination(QuickAccessDestination.LocalFile(path)) },
            navigateToSaf = { uri ->
                onDestination(QuickAccessDestination.ExternalFolder(uri))
            },
            navigateToRestrictedFolder = { item ->
                onDestination(QuickAccessDestination.ExternalFolder(item.targetReference))
            },
            togglePin = viewModel::togglePin,
            removeItem = viewModel::removeCustomItem,
            addCustomFolder = viewModel::addCustomFolder,
            chooseFolder = { choosingFolder = true },
            addFilesShortcut = {
                viewModel.addFilesAppShortcut(restrictedExternalStorageUri("").toString())
            },
            addAndroidDataShortcut = {
                viewModel.addExternalHandoffFolder(
                    restrictedExternalStorageUri("Android/data").toString(),
                    "Android/data"
                )
            },
            addAndroidObbShortcut = {
                viewModel.addExternalHandoffFolder(
                    restrictedExternalStorageUri("Android/obb").toString(),
                    "Android/obb"
                )
            },
            movePinnedItem = viewModel::movePinnedItem
        )
    )

    if (choosingFolder) {
        FolderPickerDialog(
            confirmLabel = stringResource(R.string.select_folder),
            onChoose = { folder ->
                choosingFolder = false
                viewModel.addCustomFolder(folder.path, folder.name)
            },
            onDismiss = { choosingFolder = false }
        )
    }

    state.error?.let { message ->
        AlertDialog(
            onDismissRequest = viewModel::dismissError,
            title = { Text(stringResource(R.string.quick_access_error_title)) },
            text = { Text(message) },
            confirmButton = {
                DialogDismissButton(
                    onClick = viewModel::dismissError,
                    text = stringResource(R.string.ok)
                )
            }
        )
    }
}

internal fun restrictedExternalStorageUri(relativeDocumentPath: String): Uri {
    val normalizedPath = relativeDocumentPath
        .trim()
        .replace('\\', '/')
        .trim('/')
    require(normalizedPath.split('/').none { it == "." || it == ".." }) {
        "Restricted folder path must not contain relative segments"
    }
    val treeUri = DocumentsContract.buildTreeDocumentUri(
        EXTERNAL_STORAGE_AUTHORITY,
        PRIMARY_STORAGE_ROOT
    )
    val documentId = if (normalizedPath.isEmpty()) {
        "$PRIMARY_STORAGE_ROOT:"
    } else {
        "$PRIMARY_STORAGE_ROOT:$normalizedPath"
    }
    return DocumentsContract.buildDocumentUriUsingTree(treeUri, documentId)
}

internal fun restrictedLocalPath(uriString: String): String? = runCatching {
    val uri = uriString.toUri()
    require(uri.scheme == ContentResolver.SCHEME_CONTENT)
    require(uri.authority == EXTERNAL_STORAGE_AUTHORITY)
    val documentId = DocumentsContract.getDocumentId(uri)
    require(documentId == "$PRIMARY_STORAGE_ROOT:" || documentId.startsWith("$PRIMARY_STORAGE_ROOT:"))
    val relativePath = documentId.removePrefix("$PRIMARY_STORAGE_ROOT:").trim('/')
    require(relativePath.split('/').none { it == "." || it == ".." })
    if (relativePath.isEmpty()) "/storage/emulated/0"
    else "/storage/emulated/0/$relativePath"
}.getOrNull()

private const val EXTERNAL_STORAGE_AUTHORITY = "com.android.externalstorage.documents"
private const val PRIMARY_STORAGE_ROOT = "primary"
