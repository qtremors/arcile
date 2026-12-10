package dev.qtremors.arcile.core.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class FileNameBreaksTest {
    private val zwsp = '\u200B'

    @Test
    fun `breaks follow separators and precede the extension`() {
        assertEquals("UNIQUE_${zwsp}SOURCE${zwsp}.txt", "UNIQUE_SOURCE.txt".withFileNameBreaks())
        assertEquals("a-${zwsp}b", "a-b".withFileNameBreaks())
    }

    @Test
    fun `dot files and plain names stay as they are`() {
        assertEquals(".nomedia", ".nomedia".withFileNameBreaks())
        assertEquals("README", "README".withFileNameBreaks())
    }

    @Test
    fun `removing the breaks gives back the original name`() {
        val name = "my_photo-2026.final.jpg"
        assertEquals(name, name.withFileNameBreaks().replace(zwsp.toString(), ""))
    }
}
