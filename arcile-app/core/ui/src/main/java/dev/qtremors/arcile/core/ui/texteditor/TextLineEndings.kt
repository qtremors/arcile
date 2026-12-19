package dev.qtremors.arcile.core.ui.texteditor

/** A file's line break, kept so saving writes the same bytes the editor normalized away. */
internal enum class LineEnding(val separator: String) {
    LF("\n"),
    CRLF("\r\n"),
    CR("\r")
}

internal data class EditableText(val text: String, val lineEnding: LineEnding)

/**
 * Text fields break lines only at "\n", so a Windows "\r" stays in the line as an invisible
 * character the cursor can land behind. The editor works on "\n" and saves the file's own ending;
 * a file with mixed endings saves with the first one it uses.
 */
internal fun String.toEditableText(): EditableText {
    val firstBreak = indexOfFirst { it == '\r' || it == '\n' }
    val ending = when {
        firstBreak < 0 || this[firstBreak] == '\n' -> LineEnding.LF
        firstBreak + 1 < length && this[firstBreak + 1] == '\n' -> LineEnding.CRLF
        else -> LineEnding.CR
    }
    val normalized = if ('\r' in this) replace("\r\n", "\n").replace('\r', '\n') else this
    return EditableText(normalized, ending)
}

internal fun String.withLineEnding(ending: LineEnding): String =
    if (ending == LineEnding.LF) this else replace("\n", ending.separator)
