package dev.qtremors.arcile.core.vault.data

import dev.qtremors.arcile.core.vault.domain.VaultFailure
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class VaultNewFolderTest {
    @get:Rule val temp = TemporaryFolder()

    @Test fun `a vault goes in a new folder named after it, beside what is already there`() {
        val parent = temp.newFolder("Chosen").apply { File(this, "notes.txt").writeText("kept") }
        val used = inNewVaultFolder(parent, "  Work ") { it }
        assertEquals(File(parent, "Work"), used)
        assertTrue(used.isDirectory)
        assertEquals("kept", File(parent, "notes.txt").readText())
    }

    @Test fun `a failed create removes the folder it made`() {
        val parent = temp.newFolder("Chosen")
        val failure = runCatching { inNewVaultFolder(parent, "Work") { error("create failed") } }.exceptionOrNull()
        assertTrue(failure is IllegalStateException)
        assertFalse(File(parent, "Work").exists())
    }

    @Test fun `a failed create keeps a folder that was already there`() {
        val parent = temp.newFolder("Chosen")
        val existing = File(parent, "Work").apply { mkdir(); File(this, "mine.txt").writeText("mine") }
        runCatching { inNewVaultFolder(parent, "Work") { throw VaultFailure.FolderNotEmpty() } }
        assertEquals("mine", File(existing, "mine.txt").readText())
    }

    @Test fun `a name that is not a folder name is refused before anything is made`() {
        val parent = temp.newFolder("Chosen")
        val failure = runCatching { inNewVaultFolder(parent, "../Escape") { it } }.exceptionOrNull()
        assertTrue(failure is VaultFailure.InvalidName)
        assertEquals(0, parent.listFiles()!!.size)
    }
}
