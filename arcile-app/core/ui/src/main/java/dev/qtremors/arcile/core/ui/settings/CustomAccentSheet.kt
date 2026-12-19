package dev.qtremors.arcile.core.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.ui.ArcileModalSheet
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.TextButtonLabelInset
import dev.qtremors.arcile.core.ui.theme.AccentColor
import dev.qtremors.arcile.core.ui.theme.ExpressiveShapes
import dev.qtremors.arcile.core.ui.theme.buildScheme
import dev.qtremors.arcile.core.ui.theme.sheet
import dev.qtremors.arcile.core.ui.theme.toHexString
import dev.qtremors.arcile.core.ui.withTapHaptic

/**
 * Any accent for the default theme. Like the custom theme editor, the sheet is drawn in the color
 * being picked, so it is its own preview, and closing it keeps the color.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomAccentSheet(
    initialColor: Color,
    onApply: (hex: String) -> Unit,
    onDismiss: () -> Unit
) {
    var color by remember { mutableStateOf(initialColor) }
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val scheme = remember(color, dark) { buildScheme(color, dark) }
    val close = {
        onApply(color.toHexString())
        onDismiss()
    }

    MaterialTheme(colorScheme = scheme) {
        ArcileModalSheet(
            onDismissRequest = close,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = ExpressiveShapes.sheet
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.custom_accent_title), style = MaterialTheme.typography.titleLarge)
                    TextButton(
                        onClick = withTapHaptic(close),
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.offset(x = TextButtonLabelInset)
                    ) {
                        Text(stringResource(R.string.done))
                    }
                }
                // Previewing the "current" accent shows the scheme this sheet is drawn in.
                LiveAccentPreviewCard(accent = AccentColor.CUSTOM, currentAccent = AccentColor.CUSTOM)
                HsvColorPicker(color = color, onColorChange = { color = it })
                ColorSwatchGrid(
                    colors = displayedAccentColors().mapNotNull { it.color },
                    selected = color,
                    onSelect = { color = it }
                )
            }
        }
    }
}
