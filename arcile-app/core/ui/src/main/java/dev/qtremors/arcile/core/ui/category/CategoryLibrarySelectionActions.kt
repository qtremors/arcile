package dev.qtremors.arcile.core.ui.category

import androidx.compose.runtime.Composable
import dev.qtremors.arcile.core.storage.domain.FileOpenAsType
import dev.qtremors.arcile.core.ui.CategorySelectionBar
import dev.qtremors.arcile.core.ui.FileSelectionMenuActions
import dev.qtremors.arcile.core.ui.fileSelectionToolbarActions

@Composable
internal fun CategoryLibrarySelectionActions(
    singleFile: Boolean,
    actions: CategoryLibraryFileActionCallbacks,
    onShowRename: () -> Unit,
    onShare: () -> Unit,
    onOpenWith: () -> Unit,
    onOpenAs: ((FileOpenAsType) -> Unit)?,
    onSendToOnlyFiles: (() -> Unit)?
) {
    CategorySelectionBar(
        actions = fileSelectionToolbarActions(
            onCopy = actions.onCopy,
            onCut = actions.onCut,
            onDelete = actions.onDelete,
            onRename = onShowRename.takeIf { singleFile }
        ),
        menu = FileSelectionMenuActions(
            openWith = onOpenWith.takeIf { singleFile },
            openAs = onOpenAs?.takeIf { singleFile },
            createArchive = actions.onCreateZip,
            sendToOnlyFiles = onSendToOnlyFiles,
            share = onShare,
            properties = actions.onOpenProperties
        )
    )
}
