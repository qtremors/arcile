package dev.qtremors.arcile.core.storage.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import dev.qtremors.arcile.core.storage.data.db.ArcileDatabase
import dev.qtremors.arcile.core.storage.domain.CleanerCandidate
import dev.qtremors.arcile.core.storage.domain.CleanerGroup
import dev.qtremors.arcile.core.storage.domain.CleanerGroupType
import dev.qtremors.arcile.core.storage.domain.CleanerSectionRule
import dev.qtremors.arcile.core.storage.domain.StorageCleanerResult
import dev.qtremors.arcile.core.storage.domain.StorageCleanerRules
import dev.qtremors.arcile.core.storage.domain.StorageCleanerScanLimits
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StorageCleanerSnapshotStoreTest {
    private val root = "/storage/emulated/0"
    private val limits = StorageCleanerScanLimits()

    private fun apk(name: String) = CleanerCandidate(
        name = name,
        absolutePath = "$root/Download/$name",
        size = 10L,
        lastModified = 0L,
        groupTypes = setOf(CleanerGroupType.Apks)
    )

    private fun withStore(block: suspend (StorageCleanerSnapshotStore) -> Unit) = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            ArcileDatabase::class.java
        ).build()
        try {
            block(StorageCleanerSnapshotStore(db.storageCleanerSnapshotDao()))
        } finally {
            db.close()
        }
    }

    @Test
    fun `another section's rules don't discard a saved scan`() = withStore { store ->
        val rules = StorageCleanerRules()
        val apks = setOf(CleanerGroupType.Apks)
        store.put(
            listOf(root), limits, rules, apks,
            StorageCleanerResult(listOf(CleanerGroup(CleanerGroupType.Apks, listOf(apk("a.apk")))), 1, false)
        )

        val changedElsewhere = rules.withSection(
            CleanerGroupType.FilenameVersions,
            CleanerSectionRule(ignoredNamePatterns = setOf("*2.1.0*"))
        )

        assertNotNull(store.get(listOf(root), limits, changedElsewhere, apks))
    }

    @Test
    fun `ignored files are left out of a saved scan`() = withStore { store ->
        val apks = setOf(CleanerGroupType.Apks)
        store.put(
            listOf(root), limits, StorageCleanerRules(), apks,
            StorageCleanerResult(
                listOf(CleanerGroup(CleanerGroupType.Apks, listOf(apk("a.apk"), apk("b.apk")))),
                2,
                false
            )
        )

        val cached = store.get(
            listOf(root), limits, StorageCleanerRules().withIgnoredPath("$root/Download/a.apk"), apks
        )

        assertEquals(listOf("b.apk"), cached?.result?.groups?.single()?.candidates?.map { it.name })
    }
}
