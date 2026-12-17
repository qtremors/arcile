package dev.qtremors.arcile.feature.settings.ui

import androidx.compose.foundation.Canvas
import dev.qtremors.arcile.core.ui.theme.CustomThemeNameMaxLength
import androidx.compose.material3.AlertDialog
import androidx.compose.material.icons.filled.DeleteOutline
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import dev.qtremors.arcile.core.ui.ExpressiveSwitch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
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
import dev.qtremors.arcile.core.ui.ArcileModalSheet
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.TextButtonLabelInset
import dev.qtremors.arcile.core.ui.keyboardInputField
import dev.qtremors.arcile.core.ui.settings.SettingsConnectedChoices
import dev.qtremors.arcile.core.ui.settings.displayedAccentColors
import dev.qtremors.arcile.core.ui.theme.ExpressiveShapes
import dev.qtremors.arcile.core.ui.theme.FieldShape
import dev.qtremors.arcile.core.ui.theme.MinAccentContrast
import dev.qtremors.arcile.core.ui.theme.MinTextContrast
import dev.qtremors.arcile.core.ui.theme.contrastRatio
import dev.qtremors.arcile.core.ui.theme.customColorScheme
import dev.qtremors.arcile.core.ui.theme.parseHexColorOrNull
import dev.qtremors.arcile.core.ui.theme.sheet
import dev.qtremors.arcile.core.ui.theme.toHexString
import dev.qtremors.arcile.core.ui.withTapHaptic
import java.util.Locale

internal enum class CustomThemeTarget { Accent, Background }

/** Backgrounds to start from: dark ones first, then light. */
private val BackgroundPresets = listOf(
    0xFF000000, 0xFF121212, 0xFF1A1B26, 0xFF282A36, 0xFF1F2A28, 0xFF2A2230,
    0xFFFFFFFF, 0xFFF5F5F5, 0xFFFAF6EE, 0xFFEEF2F7, 0xFFF1ECF7, 0xFFEAF3EC
).map(::Color)

private const val SwatchColumns = 6

/**
 * The custom theme editor. The whole sheet is drawn in the colors being picked, so it is its own
 * preview, and a sample of real components shows them in use. Closing it keeps the colors, like
 * the accent sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CustomThemeSheet(
    initialName: String,
    initialAccent: Color,
    initialBackground: Color,
    canDelete: Boolean,
    onApply: (name: String, accentHex: String, backgroundHex: String) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    var accent by remember { mutableStateOf(initialAccent) }
    var background by remember { mutableStateOf(initialBackground) }
    var target by rememberSaveable { mutableStateOf(CustomThemeTarget.Accent) }
    var confirmDelete by remember { mutableStateOf(false) }
    val scheme = remember(accent, background) { customColorScheme(accent, background) }
    val close = {
        onApply(name.trim(), accent.toHexString(), background.toHexString())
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
                    Text(stringResource(R.string.custom_theme_title), style = MaterialTheme.typography.titleLarge)
                    TextButton(
                        onClick = withTapHaptic(close),
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.offset(x = TextButtonLabelInset)
                    ) {
                        Text(stringResource(R.string.done))
                    }
                }
                ThemeNameField(name = name, onNameChange = { name = it.take(CustomThemeNameMaxLength) })
                CustomThemePreview()
                ContrastReadout(accent = accent, background = background)
                SettingsConnectedChoices(
                    options = listOf(
                        stringResource(R.string.custom_theme_accent),
                        stringResource(R.string.custom_theme_background)
                    ),
                    isSelected = { CustomThemeTarget.entries[it] == target },
                    onSelectionChanged = { index, checked -> if (checked) target = CustomThemeTarget.entries[index] },
                    rowTag = "custom_theme_target",
                    dynamicExpand = true,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                )
                val picked = if (target == CustomThemeTarget.Accent) accent else background
                val setPicked: (Color) -> Unit = { color ->
                    if (target == CustomThemeTarget.Accent) accent = color else background = color
                }
                // Keyed on the target so each side keeps its own hue, even at zero saturation.
                ColorPicker(
                    key = target,
                    color = picked,
                    onColorChange = setPicked
                )
                SwatchGrid(
                    colors = if (target == CustomThemeTarget.Accent) {
                        displayedAccentColors().mapNotNull { it.color }
                    } else {
                        BackgroundPresets
                    },
                    selected = picked,
                    onSelect = setPicked
                )
                if (canDelete) {
                    TextButton(
                        onClick = withTapHaptic { confirmDelete = true },
                        shapes = ButtonDefaults.shapes(),
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.offset(x = -TextButtonLabelInset).testTag("custom_theme_delete")
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(stringResource(R.string.custom_theme_delete))
                    }
                }
            }
        }
        if (confirmDelete) {
            DeleteCustomThemeDialog(
                name = name.ifBlank { initialName },
                onConfirm = {
                    confirmDelete = false
                    onDelete()
                    onDismiss()
                },
                onDismiss = { confirmDelete = false }
            )
        }
    }
}

/** Confirms deleting a saved theme, from the editor, its tile's panel or its long-press menu. */
@Composable
internal fun DeleteCustomThemeDialog(name: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.DeleteOutline, contentDescription = null) },
        title = { Text(stringResource(R.string.custom_theme_delete_title, name)) },
        // Full width, like the other confirmations; a title alone made a narrow box.
        text = { Text(stringResource(R.string.delete_irreversible_warning), modifier = Modifier.fillMaxWidth()) },
        confirmButton = {
            FilledTonalButton(
                onClick = withTapHaptic(onConfirm),
                shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium),
                modifier = Modifier.testTag("custom_theme_delete_confirm")
            ) {
                Text(stringResource(R.string.custom_theme_delete))
            }
        },
        dismissButton = {
            TextButton(
                onClick = withTapHaptic(onDismiss),
                shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium)
            ) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
private fun ThemeNameField(name: String, onNameChange: (String) -> Unit) {
    val focusManager = LocalFocusManager.current
    OutlinedTextField(
        value = name,
        onValueChange = onNameChange,
        label = { Text(stringResource(R.string.custom_theme_name)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Words,
            imeAction = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
        shape = FieldShape,
        modifier = Modifier
            .fillMaxWidth()
            .keyboardInputField()
            .testTag("custom_theme_name_field")
    )
}

/** A few real components in the picked colors: a page card, a row with a switch, and buttons. */
@Composable
private fun CustomThemePreview() {
    val colors = MaterialTheme.colorScheme
    Surface(
        color = colors.surface,
        shape = MaterialTheme.shapes.extraLarge,
        modifier = Modifier.fillMaxWidth().border(1.dp, colors.outlineVariant, MaterialTheme.shapes.extraLarge)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(color = colors.primaryContainer, shape = MaterialTheme.shapes.large) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        stringResource(R.string.internal_storage),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onPrimaryContainer
                    )
                    LinearProgressIndicator(
                        progress = { 0.62f },
                        modifier = Modifier.fillMaxWidth(),
                        trackColor = colors.surfaceContainerHighest
                    )
                    Text(
                        stringResource(R.string.storage_amount_used, "22 GB"),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onPrimaryContainer
                    )
                }
            }
            Surface(color = colors.surfaceContainerHigh, shape = MaterialTheme.shapes.large) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier.size(36.dp).clip(CircleShape).background(colors.secondaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Folder, contentDescription = null, tint = colors.onSecondaryContainer)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.category_docs), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            stringResource(R.string.custom_theme_preview_detail),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                    ExpressiveSwitch(checked = true, onCheckedChange = null)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                Button(onClick = {}, shapes = ButtonDefaults.shapes(), modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.open))
                }
                FilledTonalButton(onClick = {}, shapes = ButtonDefaults.shapes(), modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.share))
                }
            }
        }
    }
}

/** WCAG ratios for text and accent on the background, flagged when below what stays readable. */
@Composable
private fun ContrastReadout(accent: Color, background: Color) {
    val colors = MaterialTheme.colorScheme
    val text = contrastRatio(colors.onSurface, background)
    val accentRatio = contrastRatio(accent, background)
    val textLow = text < MinTextContrast
    val accentLow = accentRatio < MinAccentContrast
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ContrastChip(stringResource(R.string.custom_theme_text_contrast, text.ratioText()), low = textLow)
            ContrastChip(stringResource(R.string.custom_theme_accent_contrast, accentRatio.ratioText()), low = accentLow)
        }
        if (textLow || accentLow) {
            Text(
                text = stringResource(if (textLow) R.string.custom_theme_text_low else R.string.custom_theme_accent_low),
                style = MaterialTheme.typography.bodySmall,
                color = colors.error
            )
        }
    }
}

@Composable
private fun ContrastChip(label: String, low: Boolean) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = ExpressiveShapes.medium,
        color = if (low) colors.errorContainer else colors.surfaceContainerHighest,
        contentColor = if (low) colors.onErrorContainer else colors.onSurfaceVariant
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                if (low) Icons.Default.WarningAmber else Icons.Default.Check,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

private fun Float.ratioText(): String = String.format(Locale.getDefault(), "%.1f", this)

/** Saturation and brightness square, hue bar and hex field, all kept in step. */
@Composable
private fun ColorPicker(
    key: CustomThemeTarget,
    color: Color,
    onColorChange: (Color) -> Unit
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
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
private fun SwatchGrid(colors: List<Color>, selected: Color, onSelect: (Color) -> Unit) {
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
