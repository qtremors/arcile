package dev.qtremors.arcile.core.ui.archive

import dev.qtremors.arcile.core.ui.dialogs.DialogConfirmButton
import dev.qtremors.arcile.core.ui.dialogs.DialogDismissButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.dialogs.AlertDialog
import dev.qtremors.arcile.core.ui.keyboardInputField
import dev.qtremors.arcile.core.ui.ArcileChoiceRow
import androidx.compose.material3.ListItemDefaults
import dev.qtremors.arcile.core.ui.theme.FieldShape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.heightIn

enum class ArchiveExtractionChoice { NAMED_FOLDER, SAME_FOLDER, CUSTOM_FOLDER }

/** Browser's destination choices, with slots for protected folder picking and archive credentials. */
@Composable
fun ExtractArchiveDialog(
    archiveName: String,
    defaultDestinationPath: String,
    onDismiss: () -> Unit,
    onConfirm: (ArchiveExtractionChoice, String?) -> Unit,
    privateSession: Boolean = false,
    /** The destinations on offer; with one, the choice rows are left out. */
    choices: List<ArchiveExtractionChoice> = ArchiveExtractionChoice.entries,
    customDestinationContent: (@Composable () -> Unit)? = null,
    canConfirmTarget: (ArchiveExtractionChoice) -> Boolean = { true },
    extraContent: @Composable (ArchiveExtractionChoice) -> Unit = {}
) {
    var target by if (privateSession) remember(archiveName) { mutableStateOf(choices.first()) }
        else rememberSaveable(archiveName) { mutableStateOf(choices.first()) }
    var customDestination by if (privateSession) remember(defaultDestinationPath) { mutableStateOf(defaultDestinationPath) }
        else rememberSaveable(defaultDestinationPath) { mutableStateOf(defaultDestinationPath) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.archive_extract_title)) },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(archiveName, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (choices.size > 1) Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                    val options = choices
                    options.forEachIndexed { index, option ->
                        ArcileChoiceRow(
                            title = stringResource(when (option) {
                                ArchiveExtractionChoice.NAMED_FOLDER -> R.string.archive_create_subfolder
                                ArchiveExtractionChoice.SAME_FOLDER -> R.string.archive_extract_here
                                ArchiveExtractionChoice.CUSTOM_FOLDER -> R.string.archive_choose_folder
                            }),
                            selected = target == option,
                            onClick = { target = option },
                            index = index,
                            count = options.size
                        )
                    }
                }
                if (target == ArchiveExtractionChoice.CUSTOM_FOLDER) {
                    if (customDestinationContent != null) customDestinationContent()
                    else OutlinedTextField(
                        value = customDestination, onValueChange = { customDestination = it },
                        modifier = Modifier.fillMaxWidth().keyboardInputField(), singleLine = true,
                        label = { Text(stringResource(R.string.archive_destination_folder)) },
                        leadingIcon = { Icon(Icons.Default.Folder, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                        shape = FieldShape
                    )
                }
                extraContent(target)
            }
        },
        confirmButton = {
            val enabled = canConfirmTarget(target) && (target != ArchiveExtractionChoice.CUSTOM_FOLDER ||
                customDestinationContent != null || customDestination.isNotBlank())
            val confirm = { onConfirm(target, customDestination.takeIf { target == ArchiveExtractionChoice.CUSTOM_FOLDER }) }
            DialogConfirmButton(
                text = stringResource(R.string.archive_extract_archive),
                onClick = confirm,
                enabled = enabled
            )
        },
        dismissButton = { DialogDismissButton(onClick = onDismiss) }
    )
}
