package dev.qtremors.arcile.feature.storagecleaner.ui

import dev.qtremors.arcile.core.storage.domain.CleanerCandidate
import dev.qtremors.arcile.core.storage.domain.CleanerGroup
import dev.qtremors.arcile.core.storage.domain.CleanerGroupType
import dev.qtremors.arcile.core.storage.domain.CleanerRiskLevel
import dev.qtremors.arcile.core.storage.domain.FilenameVersionEvidence
import dev.qtremors.arcile.core.storage.domain.FilenameVersionMetadata
import dev.qtremors.arcile.core.ui.R
import org.junit.Assert.assertEquals
import org.junit.Test

class CleanerSetsTest {
    private fun duplicate(path: String, modified: Long, key: String = "a", risk: CleanerRiskLevel = CleanerRiskLevel.Low) =
        CleanerCandidate(
            name = path.substringAfterLast('/'),
            absolutePath = path,
            size = 10L,
            lastModified = modified,
            groupTypes = setOf(CleanerGroupType.Duplicates),
            riskLevel = risk,
            duplicateGroupKey = key
        )

    @Test
    fun `duplicate sets put the oldest copy first`() {
        val copy = duplicate("/d/copy of photo.jpg", modified = 20L)
        val original = duplicate("/i/photo.jpg", modified = 10L)

        assertEquals(listOf(listOf(original, copy)), duplicateSets(listOf(copy, original)))
    }

    @Test
    fun `select all leaves one copy of every duplicate set`() {
        val group = CleanerGroup(
            CleanerGroupType.Duplicates,
            listOf(
                duplicate("/d/copy.jpg", modified = 20L),
                duplicate("/i/photo.jpg", modified = 10L),
                duplicate("/d/copy (1).jpg", modified = 30L),
                duplicate("/x/b.txt", modified = 5L, key = "b"),
                duplicate("/y/b.txt", modified = 6L, key = "b", risk = CleanerRiskLevel.High)
            )
        )

        assertEquals(setOf("/d/copy.jpg", "/d/copy (1).jpg"), selectAllPaths(group))
    }

    @Test
    fun `select all leaves the newest version of every family`() {
        fun version(path: String, index: Int) = CleanerCandidate(
            name = path.substringAfterLast('/'),
            absolutePath = path,
            size = 10L,
            lastModified = 0L,
            groupTypes = setOf(CleanerGroupType.FilenameVersions),
            filenameVersionMetadata = FilenameVersionMetadata(
                familyKey = "report",
                displayStem = "report",
                evidenceType = FilenameVersionEvidence.SemanticVersion,
                isLikelyNewest = index == 0,
                newestFirstIndex = index
            )
        )
        val group = CleanerGroup(
            CleanerGroupType.FilenameVersions,
            listOf(version("/r/report v1.pdf", 1), version("/r/report v2.pdf", 0))
        )

        assertEquals(setOf("/r/report v1.pdf"), selectAllPaths(group))
    }

    @Test
    fun `select all takes every low risk file elsewhere`() {
        val group = CleanerGroup(
            CleanerGroupType.Apks,
            listOf(duplicate("/a/one.apk", 1L, key = "x"), duplicate("/a/two.apk", 1L, key = "y"))
        )

        assertEquals(setOf("/a/one.apk", "/a/two.apk"), selectAllPaths(group))
    }

    @Test
    fun `the confirm preview lists every high risk file first, then the largest`() {
        fun file(path: String, size: Long, risk: CleanerRiskLevel = CleanerRiskLevel.Low) =
            duplicate(path, 0L, key = path, risk = risk).copy(size = size)
        val small = file("/a/small", 1L)
        val big = file("/a/big", 9L)
        val mid = file("/a/mid", 5L)
        val tiny = file("/a/tiny", 0L)
        val risky = file("/a/risky", 2L, CleanerRiskLevel.High)

        assertEquals(listOf(risky, big, mid), cleanerConfirmPreview(listOf(small, big, mid, tiny, risky)))

        val review = file("/a/.nomedia", 0L, CleanerRiskLevel.Review)
        assertEquals(listOf(risky, review, big), cleanerConfirmPreview(listOf(small, big, review, risky)))
    }

    @Test
    fun `the clean message says folders when only folders went`() {
        fun pluralOf(message: dev.qtremors.arcile.feature.storagecleaner.CleanerSuccessMessage) =
            (message.feedbackText() as dev.qtremors.arcile.core.presentation.UiText.PluralResource).resId

        assertEquals(R.plurals.clean_success, pluralOf(dev.qtremors.arcile.feature.storagecleaner.CleanerSuccessMessage(2)))
        assertEquals(
            R.plurals.clean_success_folders,
            pluralOf(dev.qtremors.arcile.feature.storagecleaner.CleanerSuccessMessage(2, folderCount = 2))
        )
        assertEquals(
            R.plurals.clean_success_items,
            pluralOf(dev.qtremors.arcile.feature.storagecleaner.CleanerSuccessMessage(3, folderCount = 1))
        )
    }
}
