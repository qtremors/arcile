package dev.qtremors.arcile.core.ui.dialogs

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
        fitsAboveKeyboard = true,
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
            DialogConfirmButton(
                text = stringResource(R.string.action_rename),
                onClick = { onConfirm(validation.sanitizedName) },
                enabled = validation.isValid && hasChanged
            )
        },
        dismissButton = { DialogDismissButton(onClick = onDismiss) }
    )
}

internal fun initialRenameSelection(name: String, isDirectory: Boolean): TextRange {
    val extensionStart = name.lastIndexOf('.').takeIf {
        !isDirectory && it > 0 && it < name.lastIndex
    }
    return TextRange(0, extensionStart ?: name.length)
}
