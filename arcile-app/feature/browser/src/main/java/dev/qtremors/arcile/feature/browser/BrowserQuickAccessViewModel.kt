package dev.qtremors.arcile.feature.browser

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.qtremors.arcile.core.storage.domain.QuickAccessItem
import dev.qtremors.arcile.core.storage.domain.QuickAccessPreferencesStore
import dev.qtremors.arcile.core.storage.domain.QuickAccessType
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
internal class BrowserQuickAccessViewModel @Inject constructor(
    private val preferencesStore: QuickAccessPreferencesStore
) : ViewModel() {

    /** Folders and files the user added, by path; built-in shortcuts can't be unpinned from here. */
    val pinnedTargets: StateFlow<Set<String>> = preferencesStore.quickAccessItems
        .map { items -> items.filter { it.isUserPinnedPath() }.mapTo(mutableSetOf()) { it.targetReference } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    fun addCustomFolder(path: String, label: String) {
        viewModelScope.launch { preferencesStore.addItem(userPin(path, label, isDirectory = true)) }
    }

    /** Pins a file or folder from a selection, or unpins it when it is already there. */
    fun togglePin(path: String, label: String, isDirectory: Boolean) {
        viewModelScope.launch {
            val existing = preferencesStore.quickAccessItems.first()
                .firstOrNull { it.isUserPinnedPath() && it.targetReference == path }
            if (existing != null) {
                preferencesStore.removeItem(existing.id)
            } else {
                preferencesStore.addItem(userPin(path, label, isDirectory))
            }
        }
    }

    private fun QuickAccessItem.isUserPinnedPath(): Boolean =
        type == QuickAccessType.CUSTOM || type == QuickAccessType.FILE

    // Pins land on the Quick Access page only; Home shows what the user switches on there.
    private fun userPin(path: String, label: String, isDirectory: Boolean) = QuickAccessItem(
        id = "${if (isDirectory) "custom" else "file"}_${UUID.randomUUID()}",
        label = label,
        targetReference = path,
        type = if (isDirectory) QuickAccessType.CUSTOM else QuickAccessType.FILE,
        isPinned = false,
        isEnabled = true
    )
}
