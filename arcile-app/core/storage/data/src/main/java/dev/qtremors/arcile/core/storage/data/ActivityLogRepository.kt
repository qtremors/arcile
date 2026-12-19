package dev.qtremors.arcile.core.storage.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dev.qtremors.arcile.core.storage.domain.ActivityLogEntry
import dev.qtremors.arcile.core.storage.domain.ActivityLogPage
import dev.qtremors.arcile.core.storage.domain.ActivityLogStore
import dev.qtremors.arcile.core.runtime.di.ArcileDispatchers
import dev.qtremors.arcile.core.runtime.logging.AppLogger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.IOException
import java.util.UUID

val Context.activityLogDataStore by preferencesDataStore(name = "activity_log")

class ActivityLogRepository(
    context: Context,
    private val dataStore: DataStore<Preferences> = context.activityLogDataStore,
    private val dispatchers: ArcileDispatchers = ArcileDispatchers.Standard
) : ActivityLogStore {
    private val entriesKey = stringPreferencesKey("entries")
    private val recordingEnabledKey = booleanPreferencesKey("recording_enabled")
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        classDiscriminator = "kind"
    }

    override val entries: Flow<List<ActivityLogEntry>> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs -> decodeEntries(prefs[entriesKey]) }
        .flowOn(dispatchers.io)

    override val recordingEnabled: Flow<Boolean> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { prefs -> prefs[recordingEnabledKey] ?: true }
        .flowOn(dispatchers.io)

    override suspend fun recordFolderOpened(path: String, volumeId: String?) {
        append(
            ActivityLogEntry.FolderOpened(
                id = UUID.randomUUID().toString(),
                timestampMillis = System.currentTimeMillis(),
                path = path,
                volumeId = volumeId
            )
        )
    }

    override suspend fun recordFileOpened(path: String) {
        append(
            ActivityLogEntry.FileOpened(
                id = UUID.randomUUID().toString(),
                timestampMillis = System.currentTimeMillis(),
                path = path
            )
        )
    }

    override suspend fun recordPageVisited(page: ActivityLogPage, detail: String?) {
        // Home is passed through on the way to everything and Activity is this log itself; both only bury real entries.
        if (page == ActivityLogPage.HOME || page == ActivityLogPage.ACTIVITY) return
        append(
            ActivityLogEntry.PageVisited(
                id = UUID.randomUUID().toString(),
                timestampMillis = System.currentTimeMillis(),
                page = page,
                detail = detail
            )
        )
    }

    override suspend fun upsertFileOperation(entry: ActivityLogEntry.FileOperation) {
        withContext(dispatchers.io) {
            dataStore.edit { prefs ->
                if (prefs[recordingEnabledKey] == false) return@edit
                val existing = decodeEntries(prefs[entriesKey])
                    .filterNot { it is ActivityLogEntry.FileOperation && it.operationId == entry.operationId }
                prefs[entriesKey] = json.encodeToString(trim(listOf(entry) + existing))
            }
        }
    }

    override suspend fun clear() {
        withContext(dispatchers.io) {
            dataStore.edit { prefs -> prefs.remove(entriesKey) }
        }
    }

    override suspend fun setRecordingEnabled(enabled: Boolean) {
        withContext(dispatchers.io) {
            dataStore.edit { prefs -> prefs[recordingEnabledKey] = enabled }
        }
    }

    private suspend fun append(entry: ActivityLogEntry) {
        withContext(dispatchers.io) {
            dataStore.edit { prefs ->
                if (prefs[recordingEnabledKey] == false) return@edit
                val existing = decodeEntries(prefs[entriesKey])
                // Reloading where you already are (a refresh after an operation, a rotation) is not
                // a new visit: the last visit moves up with the new time instead of repeating.
                val lastVisit = existing.firstOrNull { it !is ActivityLogEntry.FileOperation }
                val rest = if (lastVisit != null && lastVisit.isSameVisitAs(entry)) existing - lastVisit else existing
                prefs[entriesKey] = json.encodeToString(trim(listOf(entry) + rest))
            }
        }
    }

    private fun ActivityLogEntry.isSameVisitAs(other: ActivityLogEntry): Boolean = when (this) {
        is ActivityLogEntry.FolderOpened -> other is ActivityLogEntry.FolderOpened && other.path == path
        is ActivityLogEntry.PageVisited ->
            other is ActivityLogEntry.PageVisited && other.page == page && other.detail == detail
        else -> false
    }

    private fun decodeEntries(encoded: String?): List<ActivityLogEntry> {
        if (encoded.isNullOrBlank()) return emptyList()
        return try {
            json.decodeFromString<List<ActivityLogEntry>>(encoded)
        } catch (error: SerializationException) {
            AppLogger.w("ActivityLog", "Dropping unreadable activity log", error)
            emptyList()
        } catch (error: IllegalArgumentException) {
            AppLogger.w("ActivityLog", "Dropping unreadable activity log", error)
            emptyList()
        }
    }

    private fun trim(entries: List<ActivityLogEntry>): List<ActivityLogEntry> =
        entries.sortedByDescending { it.timestampMillis }.take(MAX_ENTRIES)

    private companion object {
        const val MAX_ENTRIES = 1_000
    }
}
