package dev.qtremors.arcile.core.ui.dialogs

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Description
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.ui.R

@Composable
fun CreateFileDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
    existingNames: Set<String> = emptySet(),
    destinationPath: String? = null
) {
    var fileName by remember { mutableStateOf("") }
    var hasEditedFileName by remember { mutableStateOf(false) }
    val validation = remember(fileName, existingNames) {
        validateFileName(fileName, existingNames)
    }

    AlertDialog(
        fitsAboveKeyboard = true,
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.title_create_file)) },
        shape = MaterialTheme.shapes.extraLarge,
        text = {
            androidx.compose.foundation.layout.Column(
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)
            ) {
                FileNameInput(
                    value = fileName,
                    onValueChange = {
                        hasEditedFileName = true
                        fileName = it
                    },
                    label = stringResource(R.string.label_file_name_example),
                    existingNames = existingNames,
                    showValidationErrors = hasEditedFileName,
                    autoFocus = true,
                    leadingIcon = Icons.Default.Description,
                    onDone = {
                        if (validation.isValid) {
                            onConfirm(validation.sanitizedName)
                        }
                    }
                )
                if (!destinationPath.isNullOrBlank() && validation.isValid) {
                    Text(
                        text = stringResource(
                            R.string.create_destination_preview,
                            destinationPath.trimEnd('/', '\\') + "/" + validation.sanitizedName
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        confirmButton = {
            DialogConfirmButton(
                text = stringResource(R.string.action_create),
                onClick = { onConfirm(validation.sanitizedName) },
                enabled = validation.isValid
            )
        },
        dismissButton = { DialogDismissButton(onClick = onDismiss) }
    )
}
