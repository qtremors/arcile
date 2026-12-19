package dev.qtremors.arcile.feature.quickaccess

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.storage.domain.QuickAccessItem
import dev.qtremors.arcile.core.storage.domain.QuickAccessType
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.theme.spacing
import dev.qtremors.arcile.core.ui.ReadableLazyColumn

internal fun LazyListScope.quickAccessSection(
    /** Null for a tab that is one list, with no header. */
    title: String?,
    items: List<QuickAccessItem>,
    actions: QuickAccessActions,
    orderedPinnedCount: Int? = null,
    state: QuickAccessState? = null
) {
    if (items.isEmpty()) return

    if (title != null) {
        item(key = "header_$title") {
            SectionHeader(title)
        }
    }
    itemsIndexed(
        items = items,
        key = { _, item -> item.id }
    ) { index, item ->
        QuickAccessListItem(
            item = item,
            index = index,
            count = items.size,
            onNavigate = {
                if (item.type == QuickAccessType.EXTERNAL_HANDOFF) {
                    actions.navigateToRestrictedFolder(item)
                } else if (
                    item.type == QuickAccessType.SAF_TREE ||
                    item.type == QuickAccessType.FILES_APP
                ) {
                    actions.navigateToSaf(item.targetReference)
                } else if (item.type == QuickAccessType.FILE) {
                    actions.openFile(item.targetReference)
                } else {
                    actions.navigateToPath(item.targetReference)
                }
            },
            onTogglePin = { actions.togglePin(item) },
            onRemove = { actions.removeItem(item) },
            reorderPosition = orderedPinnedCount?.let { index },
            reorderCount = orderedPinnedCount ?: 0,
            onMoveUp = { actions.movePinnedItem(item.id, -1) },
            onMoveDown = { actions.movePinnedItem(item.id, 1) },
            missing = state?.isMissing(item.targetReference) == true,
            fileDetails = state?.fileDetails?.get(item.targetReference),
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .animateItem()
        )
    }
}

internal data class QuickAccessSectionItems(
    val storage: List<QuickAccessItem>,
    val custom: List<QuickAccessItem>,
    val system: List<QuickAccessItem>,
    val apps: List<QuickAccessItem>,
    /** The Files app and folders reached through it. */
    val external: List<QuickAccessItem>
)

internal fun List<QuickAccessItem>.toQuickAccessSections(): QuickAccessSectionItems =
    QuickAccessSectionItems(
        storage = filter { it.id == ARCILE_STORAGE_ID || it.id == ROOT_STORAGE_ID },
        custom = filter { it.type == QuickAccessType.CUSTOM },
        system = filter {
            it.type == QuickAccessType.STANDARD &&
                it.id != ARCILE_STORAGE_ID &&
                it.id != ROOT_STORAGE_ID &&
                !it.isAppFolderShortcut()
        },
        apps = filter { it.type == QuickAccessType.STANDARD && it.isAppFolderShortcut() },
        external = filter {
            it.type == QuickAccessType.FILES_APP ||
                it.type == QuickAccessType.SAF_TREE ||
                it.type == QuickAccessType.EXTERNAL_HANDOFF
        }
    )

private fun QuickAccessItem.isAppFolderShortcut(): Boolean =
    id == WHATSAPP_MEDIA_ID ||
        targetReference.contains("com.whatsapp", ignoreCase = true) ||
        targetReference.contains("whatsapp", ignoreCase = true)

private const val WHATSAPP_MEDIA_ID = "standard_whatsapp_media"
internal const val ARCILE_STORAGE_ID = "internal_all_files"
internal const val ROOT_STORAGE_ID = "standard_root_storage"
