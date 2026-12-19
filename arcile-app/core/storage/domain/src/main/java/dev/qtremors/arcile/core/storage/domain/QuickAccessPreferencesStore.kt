package dev.qtremors.arcile.core.storage.domain

import kotlinx.coroutines.flow.Flow

interface QuickAccessPreferencesStore {
    val quickAccessItems: Flow<List<QuickAccessItem>>

    suspend fun updateItems(items: List<QuickAccessItem>)
    suspend fun addItem(item: QuickAccessItem)
    suspend fun removeItem(id: String)

    /** Size and date of each pinned file in [items], by target; null for a file that is no longer there. */
    suspend fun pinnedFileDetails(items: List<QuickAccessItem>): Map<String, PinnedFileDetails?> = emptyMap()
}

data class PinnedFileDetails(val size: Long, val lastModified: Long)
