package dev.qtremors.arcile.feature.settings.ui

import dev.qtremors.arcile.core.ui.dialogs.DialogConfirmButton
import dev.qtremors.arcile.core.ui.dialogs.DialogDismissButton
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
import dev.qtremors.arcile.core.ui.settings.ColorSwatchGrid
import dev.qtremors.arcile.core.ui.settings.HsvColorPicker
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
                HsvColorPicker(
                    key = target,
                    color = picked,
                    onColorChange = setPicked
                )
                ColorSwatchGrid(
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
            DialogConfirmButton(
                text = stringResource(R.string.custom_theme_delete),
                onClick = onConfirm,
                modifier = Modifier.testTag("custom_theme_delete_confirm"),
                destructive = true
            )
        },
        dismissButton = { DialogDismissButton(onClick = onDismiss) }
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
