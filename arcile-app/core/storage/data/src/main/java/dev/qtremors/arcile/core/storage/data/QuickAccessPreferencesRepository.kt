package dev.qtremors.arcile.core.storage.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dev.qtremors.arcile.core.storage.domain.PinnedFileDetails
import dev.qtremors.arcile.core.storage.domain.QuickAccessItem
import dev.qtremors.arcile.core.storage.domain.QuickAccessPreferencesStore
import dev.qtremors.arcile.core.storage.domain.QuickAccessType
import dev.qtremors.arcile.core.runtime.di.ArcileDispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import android.os.Environment
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

val Context.quickAccessDataStore: DataStore<Preferences> by preferencesDataStore(name = "quick_access_prefs")

@Singleton
class QuickAccessPreferencesRepository @Inject constructor(
    private val context: Context,
    private val dataStore: DataStore<Preferences> = context.quickAccessDataStore,
    private val dispatchers: ArcileDispatchers = ArcileDispatchers.Standard
) : QuickAccessPreferencesStore {
    private val QUICK_ACCESS_ITEMS_KEY = stringPreferencesKey("quick_access_items")
    private val ROOT_DEFAULT_UNPINNED_KEY = booleanPreferencesKey("root_default_unpinned")

    private val json = Json { ignoreUnknownKeys = true }

    private fun createExternalHandoffItem(id: String, label: String, relativeDocPath: String) = QuickAccessItem(
        id = id,
        label = label,
        targetReference = buildAndroidTreeUri(relativeDocPath),
        type = QuickAccessType.EXTERNAL_HANDOFF,
        handoffDescription = "Opens in the Android Files app due to platform restrictions.",
        isPinned = false,
        isEnabled = true
    )

    private fun buildAndroidTreeUri(relativeDocPath: String): String {
        val treeUri = android.provider.DocumentsContract.buildTreeDocumentUri(
            "com.android.externalstorage.documents",
            "primary"
        )
        return android.provider.DocumentsContract.buildDocumentUriUsingTree(treeUri, "primary:$relativeDocPath").toString()
    }

    private fun migrateStoredItem(item: QuickAccessItem): QuickAccessItem {
        if (item.type == QuickAccessType.SAF_TREE && (item.label == "Android/data" || item.label == "Android/obb")) {
            return item.copy(
                type = QuickAccessType.EXTERNAL_HANDOFF,
                handoffDescription = "Opens in the Android Files app due to platform restrictions."
            )
        }
        if (item.type == QuickAccessType.FILES_APP || item.id == "handoff_files_app") {
            return item.copy(
                targetReference = buildAndroidTreeUri(""),
                type = QuickAccessType.FILES_APP,
                handoffDescription = "Open the Android Files app."
            )
        }
        return item
    }

    private val defaultItems: List<QuickAccessItem> by lazy {
        val root = Environment.getExternalStorageDirectory()
        listOf(
            QuickAccessItem(
                id = "standard_downloads",
                label = "Downloads",
                targetReference = File(root, Environment.DIRECTORY_DOWNLOADS).absolutePath,
                type = QuickAccessType.STANDARD,
                isPinned = true,
                isEnabled = true
            ),
            QuickAccessItem(
                id = "standard_dcim",
                label = "DCIM",
                targetReference = File(root, Environment.DIRECTORY_DCIM).absolutePath,
                type = QuickAccessType.STANDARD,
                isPinned = true,
                isEnabled = true
            ),
            QuickAccessItem(
                id = "standard_documents",
                label = "Documents",
                targetReference = File(root, Environment.DIRECTORY_DOCUMENTS).absolutePath,
                type = QuickAccessType.STANDARD,
                isPinned = true,
                isEnabled = true
            ),
            QuickAccessItem(
                id = "handoff_files_app",
                label = "Files",
                targetReference = buildAndroidTreeUri(""),
                type = QuickAccessType.FILES_APP,
                handoffDescription = "Open the Android Files app.",
                isPinned = true,
                isEnabled = true
            ),
            QuickAccessItem(
                id = "standard_whatsapp_media",
                label = "WhatsApp",
                targetReference = "/storage/emulated/0/Android/media/com.whatsapp/WhatsApp/Media",
                type = QuickAccessType.STANDARD,
                isPinned = false,
                isEnabled = true
            ),
            QuickAccessItem(
                id = "internal_all_files",
                label = "Arcile",
                targetReference = "",
                type = QuickAccessType.STANDARD,
                isPinned = true,
                isEnabled = true
            ),
            QuickAccessItem(
                id = "standard_root_storage",
                label = "Root Storage",
                targetReference = "/",
                type = QuickAccessType.STANDARD,
                isPinned = false,
                isEnabled = true
            ),
            QuickAccessItem(
                id = "standard_pictures",
                label = "Pictures",
                targetReference = File(root, Environment.DIRECTORY_PICTURES).absolutePath,
                type = QuickAccessType.STANDARD,
                isPinned = false,
                isEnabled = true
            ),
            QuickAccessItem(
                id = "standard_music",
                label = "Music",
                targetReference = File(root, Environment.DIRECTORY_MUSIC).absolutePath,
                type = QuickAccessType.STANDARD,
                isPinned = false,
                isEnabled = true
            ),
            QuickAccessItem(
                id = "standard_movies",
                label = "Movies",
                targetReference = File(root, Environment.DIRECTORY_MOVIES).absolutePath,
                type = QuickAccessType.STANDARD,
                isPinned = false,
                isEnabled = true
            ),
            createExternalHandoffItem(
                id = "handoff_android_data",
                label = "Android/data",
                relativeDocPath = "Android/data"
            ),
            createExternalHandoffItem(
                id = "handoff_android_obb",
                label = "Android/obb",
                relativeDocPath = "Android/obb"
            )
        )
    }

    private fun decodeStoredItems(serialized: String?): List<QuickAccessItem> {
        if (serialized.isNullOrEmpty()) return defaultItems
        return runCatchingPreservingCancellation {
            json.decodeFromString<List<QuickAccessItem>>(serialized).map(::migrateStoredItem)
        }.getOrDefault(defaultItems)
    }

    private fun mergeDefaultAndStored(storedItems: List<QuickAccessItem>): List<QuickAccessItem> {
        val storedIds = storedItems.map { it.id }.toSet()
        val missingDefaultItems = defaultItems.filter { it.id !in storedIds }
        return (storedItems + missingDefaultItems)
            .distinctBy { it.id }
            .filter { it.isEnabled }
    }

    private fun applyRootDefaultMigration(
        items: List<QuickAccessItem>,
        migrationCompleted: Boolean
    ): List<QuickAccessItem> = if (migrationCompleted) {
        items
    } else {
        items.map { item ->
            if (item.id == "standard_root_storage") item.copy(isPinned = false) else item
        }
    }

    override val quickAccessItems: Flow<List<QuickAccessItem>> = dataStore.data.map { preferences ->
        val serialized = preferences[QUICK_ACCESS_ITEMS_KEY]
        val items = if (serialized.isNullOrEmpty()) {
            defaultItems
        } else {
            mergeDefaultAndStored(decodeStoredItems(serialized))
        }
        applyRootDefaultMigration(
            items = items,
            migrationCompleted = preferences[ROOT_DEFAULT_UNPINNED_KEY] == true
        )
    }

    override suspend fun updateItems(items: List<QuickAccessItem>) {
        dataStore.edit { preferences ->
            val storedTombstones = decodeStoredItems(preferences[QUICK_ACCESS_ITEMS_KEY])
                .filter { !it.isEnabled && defaultItems.any { defaultItem -> defaultItem.id == it.id } }
            preferences[QUICK_ACCESS_ITEMS_KEY] = json.encodeToString((items + storedTombstones).distinctBy { it.id })
            preferences[ROOT_DEFAULT_UNPINNED_KEY] = true
        }
    }

    override suspend fun addItem(item: QuickAccessItem) {
        dataStore.edit { preferences ->
            val currentList = applyRootDefaultMigration(
                decodeStoredItems(preferences[QUICK_ACCESS_ITEMS_KEY]),
                preferences[ROOT_DEFAULT_UNPINNED_KEY] == true
            )
            val existing = currentList.firstOrNull { it.id == item.id || it.targetReference == item.targetReference }
            val updatedList = if (existing == null) {
                currentList + item
            } else if (!existing.isEnabled) {
                currentList.filter { it.id != existing.id } + item
            } else {
                currentList
            }
            preferences[QUICK_ACCESS_ITEMS_KEY] = json.encodeToString(updatedList.distinctBy { it.id })
            preferences[ROOT_DEFAULT_UNPINNED_KEY] = true
        }
    }

    override suspend fun pinnedFileDetails(items: List<QuickAccessItem>): Map<String, PinnedFileDetails?> =
        withContext(dispatchers.io) {
            items.filter { it.type == QuickAccessType.FILE }.associate { item ->
                val file = File(item.targetReference)
                item.targetReference to file.takeIf { it.isFile }?.let { PinnedFileDetails(it.length(), it.lastModified()) }
            }
        }

    override suspend fun removeItem(id: String) {
         dataStore.edit { preferences ->
            val currentList = applyRootDefaultMigration(
                decodeStoredItems(preferences[QUICK_ACCESS_ITEMS_KEY]),
                preferences[ROOT_DEFAULT_UNPINNED_KEY] == true
            )
            val defaultItem = defaultItems.firstOrNull { it.id == id }
            val tombstone = defaultItem
                ?.takeIf { it.type != QuickAccessType.STANDARD }
                ?.copy(isEnabled = false, isPinned = false)
            val newList = (currentList.filter { it.id != id } + listOfNotNull(tombstone))
                .distinctBy { it.id }
            preferences[QUICK_ACCESS_ITEMS_KEY] = json.encodeToString(newList)
            preferences[ROOT_DEFAULT_UNPINNED_KEY] = true
        }
    }
}
