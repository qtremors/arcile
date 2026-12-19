package dev.qtremors.arcile.core.ui.dialogs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.ui.ConnectedChoiceRow
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.keyboardInputField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.DataUsage
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Check
import dev.qtremors.arcile.core.ui.theme.FieldShape

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateSyntheticFileDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, Long) -> Unit
) {
    var fileName by remember { mutableStateOf("") }
    var extension by remember { mutableStateOf("bin") }
    var sizeText by remember { mutableStateOf("10") }
    var unit by remember { mutableStateOf(FileSizeUnit.MB) }

    AlertDialog(
        fitsAboveKeyboard = true,
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.title_create_synthetic_file)) },
        shape = MaterialTheme.shapes.extraLarge,
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    value = fileName,
                    onValueChange = { fileName = it },
                    label = { Text(stringResource(R.string.label_synthetic_file_name)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    singleLine = true,
                    shape = FieldShape,
                    modifier = Modifier.fillMaxWidth().keyboardInputField()
                )
                OutlinedTextField(
                    value = extension,
                    onValueChange = { extension = it },
                    label = { Text(stringResource(R.string.label_synthetic_file_extension)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Extension,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    singleLine = true,
                    shape = FieldShape,
                    modifier = Modifier.fillMaxWidth().keyboardInputField()
                )
                OutlinedTextField(
                    value = sizeText,
                    onValueChange = {
                        if (it.all { char -> char.isDigit() }) {
                            sizeText = it
                        }
                    },
                    label = { Text(stringResource(R.string.label_synthetic_file_size)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.DataUsage,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = FieldShape,
                    modifier = Modifier.fillMaxWidth().keyboardInputField()
                )
                val units = FileSizeUnit.entries
                ConnectedChoiceRow(
                    options = units.map { stringResource(it.labelRes) },
                    selectedIndex = units.indexOf(unit),
                    onSelect = { unit = units[it] },
                    equalWidth = true
                )
            }
        },
        confirmButton = {
            val size = sizeText.toLongOrNull() ?: 0L
            val isEnabled = fileName.isNotBlank() && extension.isNotBlank() && size > 0
            DialogConfirmButton(
                text = stringResource(R.string.action_create),
                onClick = {
                    val fullFileName = if (extension.startsWith(".")) "$fileName$extension" else "$fileName.$extension"
                    val sizeInBytes = size * unit.multiplier
                    onConfirm(fullFileName, sizeInBytes)
                },
                enabled = isEnabled
            )
        },
        dismissButton = { DialogDismissButton(onClick = onDismiss) }
    )
}

enum class FileSizeUnit(val labelRes: Int, val multiplier: Long) {
    KB(R.string.unit_kb, 1024L),
    MB(R.string.unit_mb, 1024L * 1024L),
    GB(R.string.unit_gb, 1024L * 1024L * 1024L)
}
