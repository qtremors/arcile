package dev.qtremors.arcile.core.ui.texteditor

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * A text too long for a text field, shown read-only one line per row, so only the lines on screen
 * are laid out. Lines can still be selected and copied.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun LargeTextView(
    text: String,
    textStyle: TextStyle,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val lines by produceState<List<String>?>(initialValue = null, text) {
        value = withContext(Dispatchers.Default) { text.lines() }
    }
    Box(modifier.fillMaxSize()) {
        val current = lines
        if (current == null) {
            LoadingIndicator(Modifier.align(Alignment.Center))
        } else {
            SelectionContainer {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = contentPadding
                ) {
                    itemsIndexed(current, contentType = { _, _ -> "line" }) { _, line ->
                        // An empty line keeps its height, as in the editor.
                        Text(text = line.ifEmpty { " " }, style = textStyle, softWrap = true)
                    }
                }
            }
        }
    }
}
