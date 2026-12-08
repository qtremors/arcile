package dev.qtremors.arcile.core.ui.archive

import dev.qtremors.arcile.core.ui.withTapHaptic
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.storage.domain.ArchiveNameEncoding
import dev.qtremors.arcile.core.storage.domain.ConflictResolution
import dev.qtremors.arcile.core.ui.ConflictCard
import dev.qtremors.arcile.core.ui.ExpressiveFilterChip
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.dialogs.AlertDialog
import dev.qtremors.arcile.core.ui.keyboardInputField
import dev.qtremors.arcile.core.ui.theme.ExpressiveShapes
import dev.qtremors.arcile.core.ui.ArcileChoiceRow
import dev.qtremors.arcile.core.ui.ConnectedChoiceRow
import androidx.compose.material3.ListItemDefaults
import java.text.SimpleDateFormat
import java.util.Locale
import dev.qtremors.arcile.core.ui.theme.FieldShape
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ButtonDefaults

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ArchivePasswordDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
    nameEncoding: ArchiveNameEncoding,
    showEncodingSelector: Boolean,
    onSelectNameEncoding: (ArchiveNameEncoding) -> Unit,
    privateSession: Boolean = false
) {
    var password by if (privateSession) remember { mutableStateOf("") }
        else rememberSaveable { mutableStateOf("") }
    var passwordVisible by if (privateSession) remember { mutableStateOf(false) }
        else rememberSaveable { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.FolderZip, contentDescription = null) },
        title = { Text(stringResource(R.string.archive_password_title)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().keyboardInputField(),
                    label = { Text(stringResource(R.string.archive_password)) },
                    supportingText = { Text(stringResource(R.string.archive_password_description)) },
                    shape = FieldShape,
                    visualTransformation = if (passwordVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        val icon = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility
                        val label = stringResource(
                            if (passwordVisible) {
                                R.string.archive_password_hide
                            } else {
                                R.string.archive_password_show
                            }
                        )
                        val togglePasswordVisibility = { passwordVisible = !passwordVisible }
                        IconButton(
                            onClick = withTapHaptic(togglePasswordVisibility),
                            shapes = IconButtonDefaults.shapes()
                        ) {
                            Icon(icon, contentDescription = label)
                        }
                    }
                )
                if (showEncodingSelector) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = nameEncoding.displayName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ArchiveNameEncoding.entries.forEach { encoding ->
                                ExpressiveFilterChip(
                                    selected = encoding == nameEncoding,
                                    onClick = { onSelectNameEncoding(encoding) },
                                    label = { Text(encoding.displayName) }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            val onConfirmClick = { onConfirm(password) }
            TextButton(
                enabled = password.isNotEmpty(),
                onClick = withTapHaptic(onConfirmClick),
                shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium)
            ) {
                Text(stringResource(R.string.open))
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
internal fun ArchiveEncodingDialog(
    selected: ArchiveNameEncoding,
    onDismiss: () -> Unit,
    onSelect: (ArchiveNameEncoding) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.TextFields, contentDescription = null) },
        title = { Text(stringResource(R.string.archive_filename_encoding)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                val encodings = ArchiveNameEncoding.entries
                encodings.forEachIndexed { index, encoding ->
                    ArcileChoiceRow(
                        title = encoding.displayName,
                        selected = encoding == selected,
                        onClick = { onSelect(encoding) },
                        index = index,
                        count = encodings.size
                    )
                }
            }
        },
        confirmButton = {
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
internal fun ArchiveConflictDialog(
    state: ArchiveViewerState,
    onSetConflictResolution: (String, ConflictResolution) -> Unit,
    onApplyConflictResolutionToAll: (ConflictResolution) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val formatter = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }
    val allResolved = state.pendingConflicts.all { state.conflictResolutions[it.sourcePath] != null }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Unarchive, contentDescription = null) },
        title = { Text(stringResource(R.string.archive_resolve_conflicts)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val onKeepBothAll = { onApplyConflictResolutionToAll(ConflictResolution.KEEP_BOTH) }
                    TextButton(
                        onClick = withTapHaptic(onKeepBothAll),
                        shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium)
                    ) {
                        Text(stringResource(R.string.action_keep_both))
                    }
                    val onReplaceAll = { onApplyConflictResolutionToAll(ConflictResolution.REPLACE) }
                    TextButton(
                        onClick = withTapHaptic(onReplaceAll),
                        shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium)
                    ) {
                        Text(stringResource(R.string.action_replace))
                    }
                    val onSkipAll = { onApplyConflictResolutionToAll(ConflictResolution.SKIP) }
                    TextButton(
                        onClick = withTapHaptic(onSkipAll),
                        shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium)
                    ) {
                        Text(stringResource(R.string.action_skip))
                    }
                }
                LazyColumn(
                    modifier = Modifier.heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.pendingConflicts, key = { it.sourcePath }) { conflict ->
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            val resolutions = listOf(
                                ConflictResolution.KEEP_BOTH,
                                ConflictResolution.REPLACE,
                                ConflictResolution.SKIP
                            )
                            ConnectedChoiceRow(
                                options = listOf(
                                    stringResource(R.string.action_keep_both),
                                    stringResource(R.string.action_replace),
                                    stringResource(R.string.action_skip)
                                ),
                                selectedIndex = resolutions.indexOf(state.conflictResolutions[conflict.sourcePath]),
                                onSelect = { onSetConflictResolution(conflict.sourcePath, resolutions[it]) }
                            )
                            ConflictCard(
                                conflict = conflict,
                                resolution = state.conflictResolutions[conflict.sourcePath],
                                formatter = formatter,
                                onResolutionChange = { onSetConflictResolution(conflict.sourcePath, it) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            val onConfirmClick = onConfirm
            TextButton(
                enabled = allResolved,
                onClick = withTapHaptic(onConfirmClick),
                shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium)
            ) {
                Text(stringResource(R.string.archive_extract_archive))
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
