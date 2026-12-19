package dev.qtremors.arcile.core.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString

private const val BREAK = '\u200B'

/**
 * The name with invisible break points after "_" and "-" and before the extension, so a long
 * name without spaces wraps at a separator ("UNIQUE_" / "SOURCE.txt") instead of mid-word.
 * For display only: pair it with [fileNameSemantics] so screen readers and searches get the plain name.
 */
fun String.withFileNameBreaks(): String {
    val extensionDot = lastIndexOf('.').takeIf { it > 0 }
    return buildString(length + 4) {
        this@withFileNameBreaks.forEachIndexed { index, char ->
            if (index == extensionDot) append(BREAK)
            append(char)
            if (char == '_' || char == '-') append(BREAK)
        }
    }
}

/** Exposes [name] itself as the text of a [withFileNameBreaks] label, without the break points. */
fun Modifier.fileNameSemantics(name: String): Modifier = clearAndSetSemantics { text = AnnotatedString(name) }
