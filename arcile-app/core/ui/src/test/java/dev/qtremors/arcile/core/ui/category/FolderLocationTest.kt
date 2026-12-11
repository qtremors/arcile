package dev.qtremors.arcile.core.ui.category

import dev.qtremors.arcile.core.storage.domain.FileModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FolderLocationTest {

    @Test
    fun `folders sharing a name record their parent`() {
        val folders = buildCategoryFolders(
            listOf(
                file("/storage/emulated/0/ArcileTest/Source/a.txt"),
                file("/storage/emulated/0/ArcileTest/Ops/Source/b.txt"),
                file("/storage/emulated/0/ArcileTest/Names/c.txt")
            )
        ).associateBy(CategoryFolderSummary::path)

        assertEquals(
            "/storage/emulated/0/ArcileTest",
            folders.getValue("/storage/emulated/0/ArcileTest/Source").location
        )
        assertEquals(
            "/storage/emulated/0/ArcileTest/Ops",
            folders.getValue("/storage/emulated/0/ArcileTest/Ops/Source").location
        )
        assertNull(folders.getValue("/storage/emulated/0/ArcileTest/Names").location)
    }

    @Test
    fun `shared names ignore case`() {
        val marked = listOf("Music", "music", "Podcasts").markSharedNames({ it }) { "$it*" }
        assertEquals(listOf("Music*", "music*", "Podcasts"), marked)
    }

    private fun file(path: String) = FileModel(
        name = path.substringAfterLast('/'),
        reference = path,
        extension = path.substringAfterLast('.', "")
    )
}
