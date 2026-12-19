package dev.qtremors.arcile.core.ui.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.keyboardInputField
import dev.qtremors.arcile.core.ui.theme.FieldShape
import dev.qtremors.arcile.core.ui.theme.parseHexColorOrNull
import dev.qtremors.arcile.core.ui.theme.toHexString
import dev.qtremors.arcile.core.ui.withTapHaptic
import java.util.Locale

// Shared by the custom theme editor and the custom accent sheet.

private const val SwatchColumns = 6

/** Saturation and brightness square, hue bar and hex field, all kept in step. */
@Composable
fun HsvColorPicker(
    color: Color,
    onColorChange: (Color) -> Unit,
    modifier: Modifier = Modifier,
    /** Change it to start over from [color], such as when one picker edits two colors in turn. */
    key: Any? = Unit
) {
    // Hue is held separately: a grey has no hue of its own, and the bar shouldn't jump to red.
    var hsv by remember(key) { mutableStateOf(color.toHsv()) }
    var hexText by remember(key) { mutableStateOf(color.toHexString().drop(1)) }
    LaunchedEffect(key, color.toArgb()) {
        if (Color.hsv(hsv[0], hsv[1], hsv[2]).toArgb() == color.toArgb()) return@LaunchedEffect
        // The color changed outside the picker (a swatch or the hex field): follow it.
        val outside = color.toHsv()
        hsv = if (outside[1] == 0f) floatArrayOf(hsv[0], 0f, outside[2]) else outside
        if (parseHexColorOrNull(hexText)?.toArgb() != color.toArgb()) hexText = color.toHexString().drop(1)
    }
    val pickHsv: (FloatArray) -> Unit = { next ->
        hsv = next
        val picked = Color.hsv(next[0], next[1], next[2])
        hexText = picked.toHexString().drop(1)
        onColorChange(picked)
    }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SaturationValuePanel(hue = hsv[0], saturation = hsv[1], value = hsv[2]) { s, v ->
            pickHsv(floatArrayOf(hsv[0], s, v))
        }
        HueBar(hue = hsv[0]) { h -> pickHsv(floatArrayOf(h, hsv[1], hsv[2])) }
        HexField(
            text = hexText,
            color = color,
            onTextChange = { input ->
                hexText = input
                parseHexColorOrNull(input)?.let(onColorChange)
            }
        )
    }
}

@Composable
private fun SaturationValuePanel(
    hue: Float,
    saturation: Float,
    value: Float,
    onChange: (Float, Float) -> Unit
) {
    val latest by rememberUpdatedState(onChange)
    val description = stringResource(R.string.custom_theme_saturation_brightness)
    val state = "${(saturation * 100).toInt()}%, ${(value * 100).toInt()}%"
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(176.dp)
            .pickerGestures { position, size ->
                latest(
                    (position.x / size.width).coerceIn(0f, 1f),
                    1f - (position.y / size.height).coerceIn(0f, 1f)
                )
            }
            .semantics {
                contentDescription = description
                stateDescription = state
            }
            .testTag("custom_theme_sv_panel")
    ) {
        // Rounded by drawing, not clipping, so the thumb stays whole at the edges.
        val corner = CornerRadius(16.dp.toPx())
        drawRoundRect(Brush.horizontalGradient(listOf(Color.White, Color.hsv(hue, 1f, 1f))), cornerRadius = corner)
        drawRoundRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)), cornerRadius = corner)
        val center = Offset(saturation * size.width, (1f - value) * size.height)
        drawThumb(center, Color.hsv(hue, saturation, value))
    }
}

@Composable
private fun HueBar(hue: Float, onChange: (Float) -> Unit) {
    val latest by rememberUpdatedState(onChange)
    val description = stringResource(R.string.custom_theme_hue)
    val hues = remember { (0..6).map { Color.hsv(it * 60f % 360f, 1f, 1f) } }
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp)
            .clip(CircleShape)
            .pickerGestures { position, size ->
                latest((position.x / size.width).coerceIn(0f, 1f) * 359.9f)
            }
            .semantics {
                contentDescription = description
                stateDescription = "${hue.toInt()}°"
            }
            .testTag("custom_theme_hue_bar")
    ) {
        drawRect(Brush.horizontalGradient(hues))
        val radius = size.height / 2f
        val x = (hue / 360f * size.width).coerceIn(radius, size.width - radius)
        drawThumb(Offset(x, size.height / 2f), Color.hsv(hue, 1f, 1f))
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawThumb(center: Offset, fill: Color) {
    val radius = 11.dp.toPx()
    drawCircle(fill, radius, center)
    drawCircle(Color.White, radius, center, style = Stroke(3.dp.toPx()))
    drawCircle(Color.Black.copy(alpha = 0.35f), radius + 1.5.dp.toPx(), center, style = Stroke(1.dp.toPx()))
}

/**
 * Picks on touch and follows the drag; consumed so the sheet doesn't move while picking. Callers
 * pass a lambda reading [rememberUpdatedState], since the gesture outlives recompositions.
 */
private fun Modifier.pickerGestures(onPick: (Offset, IntSize) -> Unit): Modifier =
    pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown()
            down.consume()
            onPick(down.position, size)
            drag(down.id) { change ->
                change.consume()
                onPick(change.position, size)
            }
        }
    }

@Composable
private fun HexField(text: String, color: Color, onTextChange: (String) -> Unit) {
    val focusManager = LocalFocusManager.current
    val invalid = parseHexColorOrNull(text) == null
    OutlinedTextField(
        value = text,
        onValueChange = { input ->
            onTextChange(input.removePrefix("#").filter { it.isHexDigit() }.take(6).uppercase(Locale.ROOT))
        },
        label = { Text(stringResource(R.string.custom_theme_hex)) },
        prefix = { Text("#") },
        singleLine = true,
        isError = invalid,
        supportingText = if (invalid) {
            { Text(stringResource(R.string.custom_theme_hex_error)) }
        } else {
            null
        },
        trailingIcon = {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
            )
        },
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Characters,
            autoCorrectEnabled = false,
            keyboardType = KeyboardType.Ascii,
            imeAction = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
        shape = FieldShape,
        modifier = Modifier
            .fillMaxWidth()
            .keyboardInputField()
            .testTag("custom_theme_hex_field")
    )
}

private fun Char.isHexDigit(): Boolean = this in '0'..'9' || this in 'a'..'f' || this in 'A'..'F'

/** Starting colors, six to a row so every swatch is the same size. */
@Composable
fun ColorSwatchGrid(colors: List<Color>, selected: Color, onSelect: (Color) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            stringResource(R.string.custom_theme_start_from),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        colors.chunked(SwatchColumns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { swatch ->
                    val isSelected = swatch.toArgb() == selected.toArgb()
                    val hex = swatch.toHexString()
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(CircleShape)
                            .background(swatch)
                            .border(
                                width = if (isSelected) 3.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                shape = CircleShape
                            )
                            .clickable(onClick = withTapHaptic { onSelect(swatch) })
                            .semantics { contentDescription = hex },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                tint = dev.qtremors.arcile.core.ui.theme.readableOn(swatch),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                repeat(SwatchColumns - row.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
        }
    }
}

private fun Color.toHsv(): FloatArray = FloatArray(3).also { android.graphics.Color.colorToHSV(toArgb(), it) }
