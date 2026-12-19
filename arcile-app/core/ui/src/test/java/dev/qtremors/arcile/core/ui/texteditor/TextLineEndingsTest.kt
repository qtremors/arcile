package dev.qtremors.arcile.core.ui.texteditor

import org.junit.Assert.assertEquals
import org.junit.Test

class TextLineEndingsTest {

    @Test
    fun `windows text edits with plain breaks and saves its own`() {
        val editable = "UPPER lower\r\nsecond\r\n".toEditableText()
        assertEquals("UPPER lower\nsecond\n", editable.text)
        assertEquals(LineEnding.CRLF, editable.lineEnding)
        val edited = editable.text.replace("lower", "lower edited")
        assertEquals("UPPER lower edited\r\nsecond\r\n", edited.withLineEnding(editable.lineEnding))
    }

    @Test
    fun `unix and classic mac endings round trip`() {
        val unix = "a\nb\n".toEditableText()
        assertEquals(LineEnding.LF, unix.lineEnding)
        assertEquals("a\nb\n", unix.text.withLineEnding(unix.lineEnding))

        val mac = "a\rb\r".toEditableText()
        assertEquals("a\nb\n", mac.text)
        assertEquals(LineEnding.CR, mac.lineEnding)
        assertEquals("a\rb\r", mac.text.withLineEnding(mac.lineEnding))
    }

    @Test
    fun `text without breaks stays as it is`() {
        val editable = "one line".toEditableText()
        assertEquals("one line", editable.text)
        assertEquals(LineEnding.LF, editable.lineEnding)
    }

    @Test
    fun `mixed endings save with the first one`() {
        val editable = "a\r\nb\nc\rd".toEditableText()
        assertEquals("a\nb\nc\nd", editable.text)
        assertEquals("a\r\nb\r\nc\r\nd", editable.text.withLineEnding(editable.lineEnding))
    }
}
