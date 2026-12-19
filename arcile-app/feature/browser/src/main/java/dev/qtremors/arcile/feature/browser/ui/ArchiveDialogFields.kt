package dev.qtremors.arcile.feature.browser.ui

import dev.qtremors.arcile.core.ui.dialogs.DialogConfirmButton
import dev.qtremors.arcile.core.ui.dialogs.DialogDismissButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderZip
import dev.qtremors.arcile.core.ui.dialogs.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.archive.PasswordInputField

@Composable
internal fun ArchivePasswordPromptDialog(
    archiveName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
    /** The last password tried didn't work; cleared once the field is edited. */
    wrongPassword: Boolean = false
) {
    var password by rememberSaveable { mutableStateOf("") }
    var edited by rememberSaveable { mutableStateOf(false) }
    val showWrong = wrongPassword && !edited
    val submit = { if (password.isNotEmpty()) onConfirm(password) }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.FolderZip, contentDescription = null) },
        title = { Text(stringResource(R.string.archive_password_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(archiveName, maxLines = 2, overflow = TextOverflow.Ellipsis)
                PasswordInputField(
                    value = password,
                    onValueChange = { password = it; edited = true },
                    label = stringResource(R.string.archive_password),
                    isError = showWrong,
                    supportingText = if (showWrong) stringResource(R.string.archive_password_wrong) else null,
                    onDone = submit,
                    passwordVisible = passwordVisible,
                    onToggleVisibility = { passwordVisible = !passwordVisible }
                )
            }
        },
        confirmButton = {
            DialogConfirmButton(
                text = stringResource(R.string.open),
                onClick = submit,
                enabled = password.isNotEmpty()
            )
        },
        dismissButton = { DialogDismissButton(onClick = onDismiss) }
    )
}
