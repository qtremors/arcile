package dev.qtremors.arcile.feature.storagecleaner.ui

import dev.qtremors.arcile.core.ui.TextButtonLabelInset
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import dev.qtremors.arcile.core.presentation.formatFileSize
import dev.qtremors.arcile.core.storage.domain.CleanerCandidate
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.rememberDateTimeFormatter
import dev.qtremors.arcile.core.ui.theme.ExpressiveShapes
import dev.qtremors.arcile.core.ui.theme.bodyLargeMedium
import dev.qtremors.arcile.core.ui.theme.expressiveSegmentedShapes
import dev.qtremors.arcile.core.ui.withTapHaptic
import java.util.Date

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun DuplicateGroupCard(
    filesInGroup: List<CleanerCandidate>,
    selectedFiles: Set<String>,
    onSelectedFilesChange: (Set<String>) -> Unit,
    onOpenFile: (String) -> Unit = {},
    onOpenContainingFolder: (String) -> Unit = {},
    onCompare: () -> Unit,
    onIgnoreFile: (String) -> Unit = {}
) {
    val firstFile = filesInGroup.firstOrNull() ?: return
    val count = filesInGroup.size + 1
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
    ) {
        SegmentedListItem(
            shapes = expressiveSegmentedShapes(0, count),
            colors = ListItemDefaults.segmentedColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            ),
            modifier = Modifier.fillMaxWidth(),
            supportingContent = {
                Text(
                    // Copies are identical, so one size describes each; a bare size read as the total.
                    text = pluralStringResource(R.plurals.cleaner_duplicate_count, filesInGroup.size, filesInGroup.size) +
                        " • " + stringResource(R.string.cleaner_duplicate_size_each, formatFileSize(LocalContext.current, firstFile.size)),
                    color = MaterialTheme.colorScheme.tertiary,
                    fontWeight = FontWeight.SemiBold
                )
            },
            trailingContent = {
                TextButton(
                    // The trailing slot already leaves 16 dp; this keeps the label there, not 32 dp in.
                    modifier = Modifier.offset(x = TextButtonLabelInset),
                    onClick = withTapHaptic(onCompare),
                    shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium)
                ) {
                    Text(stringResource(R.string.cleaner_compare))
                }
            },
            content = {
                Text(
                    text = firstFile.name,
                    style = MaterialTheme.typography.bodyLargeMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        )
        filesInGroup.forEachIndexed { index, file ->
            DuplicateFileRow(
                file = file,
                selected = file.absolutePath in selectedFiles,
                index = index + 1,
                count = count,
                isInSelectionMode = selectedFiles.isNotEmpty(),
                onToggle = {
                    onSelectedFilesChange(
                        if (file.absolutePath in selectedFiles) {
                            selectedFiles - file.absolutePath
                        } else {
                            selectedFiles + file.absolutePath
                        }
                    )
                },
                onOpenFile = onOpenFile,
                onOpenContainingFolder = onOpenContainingFolder,
                onIgnoreFile = onIgnoreFile
            )
        }
    }
}

@Composable
internal fun DuplicateFileRow(
    file: CleanerCandidate,
    selected: Boolean,
    index: Int,
    count: Int,
    isInSelectionMode: Boolean = false,
    onToggle: () -> Unit,
    onOpenFile: (String) -> Unit = {},
    onOpenContainingFolder: (String) -> Unit = {},
    onIgnoreFile: (String) -> Unit = {}
) {
    val formatter = rememberDateTimeFormatter()
    val dateString = remember(file.lastModified, formatter) {
        runCatching { formatter.format(Date(file.lastModified)) }.getOrDefault("")
    }
    val appContext = rememberCleanerAppContext(file)

    CleanerCandidateListItem(
        file = file,
        selected = selected,
        isInSelectionMode = isInSelectionMode,
        shapes = expressiveSegmentedShapes(index, count),
        onToggle = onToggle,
        onOpenFile = onOpenFile,
        onOpenContainingFolder = onOpenContainingFolder,
        content = {
            Text(
                text = cleanFilePath(file.absolutePath),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        },
        supportingContent = {
            Column {
                if (dateString.isNotEmpty()) {
                    Text(
                        text = dateString,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.testTag("cleaner_duplicate_timestamp_${file.absolutePath}")
                    )
                }
                CleanerRiskActions(
                    file = file,
                    appContext = appContext,
                    onIgnoreFile = onIgnoreFile
                )
            }
        }
    )
}
