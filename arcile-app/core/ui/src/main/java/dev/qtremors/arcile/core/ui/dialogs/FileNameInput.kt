package dev.qtremors.arcile.core.ui.dialogs

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.keyboardInputField
import kotlinx.coroutines.delay
import dev.qtremors.arcile.core.ui.theme.FieldShape

enum class FileNameValidationError {
    Blank,
    InvalidCharacters,
    ParentPath,
    Duplicate
}

data class FileNameValidationResult(
    val sanitizedName: String,
    val error: FileNameValidationError?
) {
    val isValid: Boolean = error == null
}

private val invalidFileNameChars = setOf('/', '\\', ':', '*', '?', '"', '<', '>', '|')

fun validateFileName(
    value: String,
    existingNames: Set<String> = emptySet(),
    ignoredName: String? = null
): FileNameValidationResult {
    val sanitizedName = value.trim()
    val normalizedExistingNames = existingNames
        .filterNot { ignoredName != null && it.equals(ignoredName, ignoreCase = true) }
        .map { it.lowercase() }
        .toSet()
    val error = when {
        sanitizedName.isBlank() -> FileNameValidationError.Blank
        // Slashes are rejected below, so ".." inside a name ("Wait...mp3") can't climb folders.
        sanitizedName == "." || sanitizedName == ".." -> FileNameValidationError.ParentPath
        invalidFileNameChars.any { it in sanitizedName } -> FileNameValidationError.InvalidCharacters
        sanitizedName.lowercase() in normalizedExistingNames -> FileNameValidationError.Duplicate
        else -> null
    }
    return FileNameValidationResult(sanitizedName, error)
}

@Composable
fun FileNameInput(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    existingNames: Set<String> = emptySet(),
    ignoredName: String? = null,
    validationValue: String = value,
    showValidationErrors: Boolean = true,
    autoFocus: Boolean = false,
    leadingIcon: ImageVector = Icons.Default.DriveFileRenameOutline,
    onDone: () -> Unit = {}
) {
    var fieldValue by remember { mutableStateOf(TextFieldValue(value)) }
    if (fieldValue.text != value) fieldValue = fieldValue.copy(text = value)
    FileNameInput(
        value = fieldValue,
        onValueChange = {
            fieldValue = it
            if (it.text != value) onValueChange(it.text)
        },
        label = label,
        modifier = modifier,
        existingNames = existingNames,
        ignoredName = ignoredName,
        validationValue = validationValue,
        showValidationErrors = showValidationErrors,
        autoFocus = autoFocus,
        leadingIcon = leadingIcon,
        onDone = onDone
    )
}

@Composable
fun FileNameInput(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    existingNames: Set<String> = emptySet(),
    ignoredName: String? = null,
    validationValue: String = value.text,
    showValidationErrors: Boolean = true,
    autoFocus: Boolean = false,
    leadingIcon: ImageVector = Icons.Default.DriveFileRenameOutline,
    onDone: () -> Unit = {}
) {
    val validation = remember(validationValue, existingNames, ignoredName) {
        validateFileName(validationValue, existingNames, ignoredName)
    }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(autoFocus) {
        if (autoFocus) {
            delay(100)
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            leadingIcon = {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            isError = validation.error != null && showValidationErrors,
            singleLine = true,
            shape = FieldShape,
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .keyboardInputField(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    if (validation.isValid) {
                        onDone()
                    }
                }
            )
        )
        validation.error?.takeIf { showValidationErrors }?.let { error ->
            val errorText = when (error) {
                FileNameValidationError.Blank -> stringResource(R.string.error_name_blank)
                FileNameValidationError.InvalidCharacters -> stringResource(R.string.error_name_characters)
                FileNameValidationError.ParentPath -> stringResource(R.string.error_name_dots)
                FileNameValidationError.Duplicate -> stringResource(R.string.error_duplicate_name)
            }
            Text(
                text = errorText,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 16.dp, top = 4.dp)
            )
        }
    }
}
