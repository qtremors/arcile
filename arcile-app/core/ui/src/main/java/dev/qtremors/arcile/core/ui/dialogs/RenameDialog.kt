package dev.qtremors.arcile.core.ui.dialogs

import dev.qtremors.arcile.core.ui.withTapHaptic
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.theme.ExpressiveShapes
import androidx.compose.material3.ButtonDefaults

@Composable
fun RenameDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
    existingNames: Set<String> = emptySet(),
    isDirectory: Boolean = false,
    saveInput: Boolean = true
) {
    val initialInput = {
        mutableStateOf(TextFieldValue(currentName, initialRenameSelection(currentName, isDirectory)))
    }
    var newName by if (saveInput) {
        rememberSaveable(currentName, isDirectory, stateSaver = TextFieldValue.Saver, init = initialInput)
    } else {
        remember(currentName, isDirectory, calculation = initialInput)
    }
    val validation = remember(newName, existingNames, currentName) {
        validateFileName(newName.text, existingNames, ignoredName = currentName)
    }
    val hasChanged = validation.sanitizedName != currentName

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.title_rename)) },
        shape = MaterialTheme.shapes.extraLarge,
        text = {
            FileNameInput(
                value = newName,
                onValueChange = { newName = it },
                label = stringResource(R.string.label_new_name),
                existingNames = existingNames,
                ignoredName = currentName,
                autoFocus = true,
                onDone = {
                    if (validation.isValid && hasChanged) {
                        onConfirm(validation.sanitizedName)
                    }
                }
            )
        },
        confirmButton = {
            FilledTonalButton(
                onClick = { onConfirm(validation.sanitizedName) },
                enabled = validation.isValid && hasChanged,
                shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium)
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.action_rename))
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

internal fun initialRenameSelection(name: String, isDirectory: Boolean): TextRange {
    val extensionStart = name.lastIndexOf('.').takeIf {
        !isDirectory && it > 0 && it < name.lastIndex
    }
    return TextRange(0, extensionStart ?: name.length)
}
