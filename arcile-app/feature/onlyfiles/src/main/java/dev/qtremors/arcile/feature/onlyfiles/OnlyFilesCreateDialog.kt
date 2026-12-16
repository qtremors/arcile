package dev.qtremors.arcile.feature.onlyfiles

import dev.qtremors.arcile.core.ui.withTapHaptic
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.FolderOpen
import dev.qtremors.arcile.core.ui.dialogs.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.vault.domain.VaultLocationKind
import dev.qtremors.arcile.core.ui.ConnectedChoiceRow
import dev.qtremors.arcile.core.ui.theme.ExpressiveShapes
import dev.qtremors.arcile.core.ui.theme.FieldShape
import androidx.compose.material3.ButtonDefaults

@Composable
internal fun CreateVaultDialog(
    onDismiss: () -> Unit,
    onCreateAppPrivate: (String, String) -> Unit,
    onChooseFolder: (String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var reveal by remember { mutableStateOf(false) }
    var locationKind by remember { mutableStateOf(VaultLocationKind.APP_PRIVATE) }
    
    var shortAccepted by remember(password) { mutableStateOf(false) }
    val weak = rememberPasswordWeak(password)
    val mismatch = confirm.isNotEmpty() && password != confirm
    val valid = name.isNotBlank() && password.isNotEmpty() && confirm.isNotEmpty() && password == confirm &&
        (!weak || shortAccepted)
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.onlyfiles_create_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.onlyfiles_name)) },
                    singleLine = true,
                    shape = FieldShape,
                    modifier = Modifier.fillMaxWidth()
                )
                PasswordField(password, { password = it }, reveal, { reveal = !reveal })
                PasswordField(
                    confirm, { confirm = it }, reveal, { reveal = !reveal },
                    label = R.string.onlyfiles_confirm_password, isError = mismatch, showKeyboardSwitch = false
                )
                if (mismatch) Text(stringResource(R.string.onlyfiles_password_mismatch), color = MaterialTheme.colorScheme.error)
                if (weak) ShortPasswordConsent(shortAccepted) { shortAccepted = it }
                
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.onlyfiles_storage_locations),
                    style = MaterialTheme.typography.titleSmall
                )
                
                val locationKinds = listOf(VaultLocationKind.APP_PRIVATE, VaultLocationKind.USER_FOLDER)
                ConnectedChoiceRow(
                    options = listOf(
                        stringResource(R.string.onlyfiles_app_storage),
                        stringResource(R.string.onlyfiles_user_folder)
                    ),
                    selectedIndex = locationKinds.indexOf(locationKind),
                    onSelect = { locationKind = locationKinds[it] },
                    leadingIcons = listOf(Icons.Default.Lock, Icons.Outlined.FolderOpen),
                    equalWidth = true
                )
                
                Spacer(modifier = Modifier.height(4.dp))
                // Only the chosen option's consequence, so the two never read as both applying.
                Text(
                    stringResource(
                        if (locationKind == VaultLocationKind.APP_PRIVATE) R.string.onlyfiles_uninstall_warning
                        else R.string.onlyfiles_folder_storage_note
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = withTapHaptic {
                    if (locationKind == VaultLocationKind.APP_PRIVATE) {
                        onCreateAppPrivate(name.trim(), password)
                    } else {
                        onChooseFolder(name.trim(), password)
                    }
                },
                enabled = valid,
                shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium)
            ) {
                Text(
                    stringResource(
                        if (locationKind == VaultLocationKind.APP_PRIVATE) R.string.onlyfiles_create_action
                        else R.string.onlyfiles_choose_folder
                    )
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = withTapHaptic(onDismiss),
                shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium)
            ) {
                Text(stringResource(R.string.onlyfiles_cancel))
            }
        }
    )
}
