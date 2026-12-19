package dev.qtremors.arcile.core.ui.viewer

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Box
import dev.qtremors.arcile.core.storage.domain.FileModel
import dev.qtremors.arcile.core.ui.FileSelectionMenuActions
import dev.qtremors.arcile.core.ui.FileSelectionMoreMenu
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.SelectionMenuItem
import dev.qtremors.arcile.core.ui.rememberArcileHaptics

data class ViewerOverflowExtraAction(
    val label: String,
    val icon: ImageVector,
    val onClick: () -> Unit
)

/**
 * A viewer's more menu: the same grouped menu as every file selection, so a file offers the
 * same actions in the same order whether it is selected in a list or open in a viewer.
 *
 * [extraActions] are the viewer's own, such as subtitles. [deleteInMenu] is false when the
 * viewer's bar already holds Delete.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ViewerOverflowMenu(
    currentFile: FileModel?,
    allowedActions: Set<ViewerFileAction>,
    onAction: (ViewerFileAction) -> Unit,
    onShowMetadata: (() -> Unit)? = null,
    extraActions: List<ViewerOverflowExtraAction> = emptyList(),
    modifier: Modifier = Modifier,
    deleteInMenu: Boolean = true,
    buttonShape: Shape = CircleShape,
    buttonColor: Color = Color.Black.copy(alpha = 0.5f),
    buttonContentColor: Color = Color.White,
    onExpandedChange: (Boolean) -> Unit = {}
) {
    val haptics = rememberArcileHaptics()
    fun allowed(action: ViewerFileAction): (() -> Unit)? =
        if (action in allowedActions) ({ onAction(action) }) else null

    val fileItems = buildList {
        allowed(ViewerFileAction.Rename)?.let { add(SelectionMenuItem(Icons.Default.DriveFileRenameOutline, stringResource(R.string.action_rename), it)) }
        allowed(ViewerFileAction.Copy)?.let { add(SelectionMenuItem(Icons.Default.ContentCopy, stringResource(R.string.action_copy), it)) }
        allowed(ViewerFileAction.Cut)?.let { add(SelectionMenuItem(Icons.Default.ContentCut, stringResource(R.string.action_cut), it)) }
        if (deleteInMenu) {
            allowed(ViewerFileAction.Delete)?.let { add(SelectionMenuItem(Icons.Default.Delete, stringResource(R.string.action_delete), it)) }
        }
    }
    val menu = FileSelectionMenuActions(
        openWith = allowed(ViewerFileAction.OpenWith),
        screenItems = extraActions.map { SelectionMenuItem(it.icon, it.label, it.onClick) },
        fileItems = fileItems,
        createArchive = allowed(ViewerFileAction.CreateArchive),
        share = allowed(ViewerFileAction.Share),
        properties = onShowMetadata ?: allowed(ViewerFileAction.Properties)
    )
    if (currentFile == null) return
    Box(modifier) {
        FileSelectionMoreMenu(
            actions = menu,
            onExpandedChange = onExpandedChange
        ) { expanded, setExpanded ->
            FilledIconToggleButton(
                checked = expanded,
                onCheckedChange = {
                    haptics.toggleMenu()
                    setExpanded(it)
                },
                shapes = IconButtonDefaults.toggleableShapes(shape = buttonShape),
                colors = IconButtonDefaults.filledIconToggleButtonColors(
                    containerColor = buttonColor,
                    contentColor = buttonContentColor,
                    checkedContainerColor = buttonContentColor,
                    checkedContentColor = buttonColor.copy(alpha = 1f)
                ),
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = stringResource(R.string.action_more_options),
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}
