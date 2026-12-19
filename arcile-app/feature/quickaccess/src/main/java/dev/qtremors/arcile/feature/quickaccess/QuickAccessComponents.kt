@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package dev.qtremors.arcile.feature.quickaccess

import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import dev.qtremors.arcile.core.ui.dialogs.DialogConfirmButton
import dev.qtremors.arcile.core.ui.dialogs.DialogDismissButton
import dev.qtremors.arcile.core.ui.withTapHaptic
import dev.qtremors.arcile.core.ui.ExpressiveSwitch
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderSpecial
import dev.qtremors.arcile.core.ui.dialogs.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.storage.domain.PinnedFileDetails
import dev.qtremors.arcile.core.storage.domain.QuickAccessItem
import dev.qtremors.arcile.core.presentation.formatFileSize
import dev.qtremors.arcile.core.ui.rememberDateOnlyFormatter
import androidx.compose.ui.platform.LocalContext
import java.util.Date
import dev.qtremors.arcile.core.storage.domain.QuickAccessType
import dev.qtremors.arcile.core.ui.QuickAccessAppIcon
import dev.qtremors.arcile.core.ui.category.storagePathLabel
import dev.qtremors.arcile.core.ui.reorder.ReorderControls
import androidx.compose.material3.IconButtonDefaults

@Composable
internal fun SectionHeader(title: String) {
    // The same header as the settings pages, in line with the card text below.
    dev.qtremors.arcile.core.ui.settings.SettingsSectionHeader(title)
}

@Composable
internal fun QuickAccessListItem(
    item: QuickAccessItem,
    index: Int,
    count: Int,
    onNavigate: () -> Unit,
    onTogglePin: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    reorderPosition: Int? = null,
    reorderCount: Int = 0,
    onMoveUp: () -> Unit = {},
    onMoveDown: () -> Unit = {},
    missing: Boolean = false,
    fileDetails: PinnedFileDetails? = null
) {
    val context = LocalContext.current
    val dateFormatter = rememberDateOnlyFormatter()
    var showRemoveDialog by remember { mutableStateOf(false) }
    val fallbackIcon = iconForQuickAccessItem(item)

    if (showRemoveDialog) {
        AlertDialog(
            onDismissRequest = { showRemoveDialog = false },
            title = {
                Text(
                    stringResource(
                        if (item.type == QuickAccessType.FILE) R.string.quick_access_remove_file_title else R.string.quick_access_remove_title
                    )
                )
            },
            text = { Text(stringResource(R.string.quick_access_remove_message, item.label)) },
            confirmButton = {
                val removeClick = {
                    onRemove()
                    showRemoveDialog = false
                }
                DialogConfirmButton(
                    text = stringResource(R.string.remove),
                    onClick = removeClick
                )
            },
            dismissButton = {
                val dismissClick = { showRemoveDialog = false }
                DialogDismissButton(
                    onClick = dismissClick
                )
            }
        )
    }

    SegmentedListItem(
        onClick = onNavigate,
        shapes = dev.qtremors.arcile.core.ui.theme.expressiveSegmentedShapes(index = index, count = count),
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        leadingContent = {
            Box(
                modifier = Modifier.fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        QuickAccessAppIcon(
                            item = item,
                            fallbackIcon = fallbackIcon,
                            fallbackTint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(24.dp),
                            appIconModifier = Modifier.size(40.dp)
                        )
                    }
                }
            }
        },
        supportingContent = {
            Text(
                // From the type, not the stored handoffDescription: saved English can't be translated or reworded.
                text = when {
                    missing -> stringResource(R.string.quick_access_file_missing)
                    // Size and date first, as in Browse, then the folder it sits in.
                    fileDetails != null -> listOf(
                        formatFileSize(context, fileDetails.size),
                        dateFormatter.format(Date(fileDetails.lastModified)),
                        item.targetReference.substringBeforeLast('/').substringAfterLast('/')
                    ).joinToString(" · ")
                    else -> when (item.type) {
                    QuickAccessType.SAF_TREE -> stringResource(R.string.quick_access_scoped_description)
                    QuickAccessType.EXTERNAL_HANDOFF -> stringResource(R.string.quick_access_handoff_description)
                    QuickAccessType.FILES_APP -> stringResource(R.string.quick_access_files_app_description)
                    // The Arcile shortcut has no path: it opens the storage list.
                    else -> if (item.id == ARCILE_STORAGE_ID) stringResource(R.string.quick_access_all_storage_description)
                    else storagePathLabel(item.targetReference)
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (missing) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        trailingContent = {
            Box(
                modifier = Modifier.fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Remove comes first so the arrows and switch stay in one column on every row.
                    if (item.type != QuickAccessType.STANDARD) {
                        val removeClick = { showRemoveDialog = true }
                        IconButton(
                            onClick = withTapHaptic(removeClick),
                            shapes = IconButtonDefaults.shapes()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = stringResource(R.string.remove),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    if (reorderPosition != null) {
                        ReorderControls(
                            itemLabel = item.label,
                            position = reorderPosition,
                            itemCount = reorderCount,
                            onMoveUp = onMoveUp,
                            onMoveDown = onMoveDown
                        )
                    }
                    val showOnHomeLabel = stringResource(R.string.quick_access_show_on_home)
                    val showOnHomeContentDescription = stringResource(
                        R.string.quick_access_home_toggle_description,
                        item.label,
                        showOnHomeLabel
                    )
                    ExpressiveSwitch(
                        checked = item.isPinned,
                        onCheckedChange = {
                            onTogglePin()
                        },
                        modifier = Modifier.semantics {
                            contentDescription = showOnHomeContentDescription
                        }
                    )

                }
            }
        },
        content = {
            Text(
                text = item.label,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    )
}

internal fun iconForQuickAccessItem(item: QuickAccessItem): ImageVector {
    if (item.id == ROOT_STORAGE_ID) return Icons.Default.AccountTree
    return when (item.type) {
        QuickAccessType.SAF_TREE -> Icons.Default.FolderSpecial
        QuickAccessType.EXTERNAL_HANDOFF -> Icons.Default.FolderSpecial
        QuickAccessType.FILES_APP -> Icons.Default.FolderSpecial
        QuickAccessType.FILE -> Icons.AutoMirrored.Filled.InsertDriveFile
        else -> Icons.Default.Folder
    }
}
