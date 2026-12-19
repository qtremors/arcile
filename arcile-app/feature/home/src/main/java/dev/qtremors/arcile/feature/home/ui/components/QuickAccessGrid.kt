package dev.qtremors.arcile.feature.home.ui.components

import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.storage.domain.QuickAccessItem
import dev.qtremors.arcile.core.storage.domain.QuickAccessType
import dev.qtremors.arcile.core.ui.QuickAccessAppIcon
import dev.qtremors.arcile.core.ui.withTapHaptic

@Composable
internal fun QuickAccessGrid(
    quickAccessItems: List<QuickAccessItem>,
    onOpenFileBrowser: () -> Unit,
    onNavigateToPath: (String) -> Unit,
    onNavigateToSaf: (QuickAccessItem) -> Unit,
    onOpenFile: (String) -> Unit = {}
) {
    val folders = quickAccessItems.filter { it.isPinned }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val rows = folders.chunked(3)

        rows.forEach { rowFolders ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rowFolders.forEach { folder ->
                    val openFolder = {
                        if (folder.id == "internal_all_files") {
                            onOpenFileBrowser()
                        } else if (folder.type == QuickAccessType.SAF_TREE || folder.type == QuickAccessType.EXTERNAL_HANDOFF || folder.type == QuickAccessType.FILES_APP) {
                            onNavigateToSaf(folder)
                        } else if (folder.type == QuickAccessType.FILE) {
                            onOpenFile(folder.targetReference)
                        } else {
                            onNavigateToPath(folder.targetReference)
                        }
                    }
                    Surface(
                        onClick = withTapHaptic(openFolder),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QuickAccessIcon(
                                item = folder,
                                fallbackIcon = iconForHomeQuickAccessItem(folder)
                            )
                            // Chips are a third of the row: Root gets a short name of its own, and anything
                            // still too long ends in an ellipsis instead of being cut mid-word.
                            val rootLabel = stringResource(R.string.quick_access_root_chip)
                            val displayLabel = if (folder.id == "standard_root_storage") rootLabel else folder.label.trimEnd('/').let { cleaned ->
                                val lastSlash = cleaned.lastIndexOf('/')
                                val lastColon = cleaned.lastIndexOf(':')
                                val index = maxOf(lastSlash, lastColon)
                                if (index != -1 && index < cleaned.length - 1) {
                                    cleaned.substring(index + 1)
                                } else {
                                    cleaned
                                }
                            }
                            Text(
                                text = displayLabel,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                
                if (rowFolders.size < 3) {
                    repeat(3 - rowFolders.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

internal fun iconForHomeQuickAccessItem(item: QuickAccessItem): ImageVector {
    if (item.id == "standard_root_storage") return Icons.Outlined.AccountTree
    if (item.type == QuickAccessType.FILES_APP) return Icons.Outlined.Folder
    if (item.type == QuickAccessType.EXTERNAL_HANDOFF) return Icons.AutoMirrored.Outlined.OpenInNew
    if (item.type == QuickAccessType.FILE) return Icons.AutoMirrored.Outlined.InsertDriveFile
    return when (item.label.lowercase()) {
        "dcim" -> Icons.Outlined.CameraAlt
        "downloads", "download" -> Icons.Outlined.Download
        "whatsapp" -> Icons.AutoMirrored.Outlined.Chat
        "pictures", "images" -> Icons.Outlined.Image
        "documents", "docs" -> Icons.Outlined.Description
        "music", "audio" -> Icons.Outlined.MusicNote
        "movies", "videos", "video" -> Icons.Outlined.Movie
        else -> Icons.Outlined.Folder
    }
}

@Composable
private fun QuickAccessIcon(
    item: QuickAccessItem,
    fallbackIcon: ImageVector
) {
    QuickAccessAppIcon(
        item = item,
        fallbackIcon = fallbackIcon,
        modifier = Modifier.size(20.dp),
        fallbackTint = MaterialTheme.colorScheme.primary
    )
}
