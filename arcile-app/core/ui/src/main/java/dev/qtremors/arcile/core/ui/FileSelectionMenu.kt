package dev.qtremors.arcile.core.ui

import androidx.compose.material.icons.filled.PushPin
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorPosition
import androidx.compose.material3.MenuDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.storage.domain.FileOpenAsType
import dev.qtremors.arcile.core.ui.dialogs.OpenAsDialog

/** A screen's own entry in a selection menu, such as Add to playlist. */
data class SelectionMenuItem(
    val icon: ImageVector,
    val label: String,
    val onClick: () -> Unit,
    /** Shows the item as on, for a setting such as Keep screen on. */
    val selected: Boolean = false
)

/**
 * Everything a file selection's more menu can offer. Every selection screen fills this in, so
 * the same actions sit in the same order everywhere; an action left null is not shown.
 *
 * The menu has up to four groups: opening the one selected file, the screen's own
 * [screenItems], [fileItems] such as Rename or Copy where no toolbar holds them, then acting on
 * the whole selection.
 */
data class FileSelectionMenuActions(
    val openWith: (() -> Unit)? = null,
    /** Opens the file as the chosen type; the menu asks which type itself. */
    val openAs: ((FileOpenAsType) -> Unit)? = null,
    val extractHere: (() -> Unit)? = null,
    val openContainingFolder: (() -> Unit)? = null,
    val screenItems: List<SelectionMenuItem> = emptyList(),
    val fileItems: List<SelectionMenuItem> = emptyList(),
    val createArchive: (() -> Unit)? = null,
    val sendToOnlyFiles: (() -> Unit)? = null,
    /** Pins or unpins one item; [pinnedToQuickAccess] picks the label. */
    val toggleQuickAccessPin: (() -> Unit)? = null,
    val pinnedToQuickAccess: Boolean = false,
    val share: (() -> Unit)? = null,
    val properties: (() -> Unit)? = null
)

/** The groups [actions] produce, in order, without empty ones. */
@Composable
internal fun fileSelectionMenuGroups(
    actions: FileSelectionMenuActions,
    onOpenAs: () -> Unit
): List<List<SelectionMenuItem>> {
    val open = buildList {
        actions.openWith?.let { add(SelectionMenuItem(Icons.AutoMirrored.Filled.OpenInNew, stringResource(R.string.viewer_open_with), it)) }
        if (actions.openAs != null) add(SelectionMenuItem(Icons.Default.FileOpen, stringResource(R.string.open_as), onOpenAs))
        actions.extractHere?.let { add(SelectionMenuItem(Icons.Default.Unarchive, stringResource(R.string.archive_extract_archive), it)) }
        actions.openContainingFolder?.let { add(SelectionMenuItem(Icons.Default.Folder, stringResource(R.string.open_containing_folder), it)) }
    }
    val manage = buildList {
        actions.createArchive?.let { add(SelectionMenuItem(Icons.Default.FolderZip, stringResource(R.string.archive_create_menu_action), it)) }
        actions.sendToOnlyFiles?.let { add(SelectionMenuItem(Icons.Default.Lock, stringResource(R.string.send_to_onlyfiles), it)) }
        actions.toggleQuickAccessPin?.let {
            val label = if (actions.pinnedToQuickAccess) R.string.unpin_from_quick_access else R.string.pin_to_quick_access
            add(SelectionMenuItem(Icons.Default.PushPin, stringResource(label), it))
        }
        actions.share?.let { add(SelectionMenuItem(Icons.Default.Share, stringResource(R.string.share), it)) }
        actions.properties?.let { add(SelectionMenuItem(Icons.Default.Info, stringResource(R.string.properties_title), it)) }
    }
    return listOf(open, actions.screenItems, actions.fileItems, manage).filter { it.isNotEmpty() }
}

/**
 * The more button of a file selection and the menu it opens. [button] draws the button from
 * whether the menu is open and how to open or close it, so a floating toolbar and a viewer can
 * each use their own. [onExpandedChange] lets a host keep its chrome up while the menu is open.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FileSelectionMoreMenu(
    actions: FileSelectionMenuActions,
    onExpandedChange: (Boolean) -> Unit = {},
    button: @Composable (expanded: Boolean, setExpanded: (Boolean) -> Unit) -> Unit = { _, setExpanded ->
        FloatingSelectionOverflowButton(onClick = { setExpanded(true) })
    }
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var choosingOpenAs by rememberSaveable { mutableStateOf(false) }
    val currentOnExpandedChange by androidx.compose.runtime.rememberUpdatedState(onExpandedChange)
    androidx.compose.runtime.DisposableEffect(expanded) {
        currentOnExpandedChange(expanded)
        onDispose { if (expanded) currentOnExpandedChange(false) }
    }
    Box {
        button(expanded) { expanded = it }
        val groups = fileSelectionMenuGroups(actions, onOpenAs = { choosingOpenAs = true })
        DropdownMenuPopup(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            popupPositionProvider = MenuDefaults.rememberDropdownMenuPopupPositionProvider(
                MenuAnchorPosition.Below,
                DpOffset(0.dp, 4.dp)
            )
        ) {
            ArcileMenuGroups(modifier = Modifier.testTag("file_selection_menu")) {
                groups.forEachIndexed { index, group ->
                    if (index > 0) Spacer(Modifier.height(MenuDefaults.GroupSpacing))
                    ArcileMenuGroup(
                        MenuDefaults.groupShape(index, groups.size),
                        group.map { item ->
                            @Composable {
                                ArcileDropdownMenuItem(
                                    text = item.label,
                                    leadingIcon = { Icon(item.icon, contentDescription = null) },
                                    isSelected = item.selected,
                                    onClick = {
                                        expanded = false
                                        item.onClick()
                                    }
                                )
                            }
                        }
                    )
                }
            }
        }
    }
    val openAs = actions.openAs
    if (choosingOpenAs && openAs != null) {
        OpenAsDialog(
            onSelect = { type ->
                choosingOpenAs = false
                openAs(type)
            },
            onDismiss = { choosingOpenAs = false }
        )
    }
}

/**
 * The selection bar of a category library: the same toolbar, actions and more menu as every
 * other file selection.
 */
@Composable
fun CategorySelectionBar(
    actions: List<ToolbarAction>,
    menu: FileSelectionMenuActions,
    modifier: Modifier = Modifier
) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        SelectionToolbar(actions = actions, moreContent = { FileSelectionMoreMenu(menu) })
    }
}
