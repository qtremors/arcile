package dev.qtremors.arcile.feature.storagecleaner.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.presentation.formatFileSize
import dev.qtremors.arcile.core.storage.domain.CleanerCandidate
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.rememberPreciseDateTimeFormatter
import dev.qtremors.arcile.core.ui.theme.ExpressiveShapes
import dev.qtremors.arcile.core.ui.theme.arcileCombinedClickable
import dev.qtremors.arcile.core.ui.theme.sheet
import dev.qtremors.arcile.core.ui.theme.titleMediumBold
import dev.qtremors.arcile.core.ui.withTapHaptic
import java.util.Date
import dev.qtremors.arcile.core.ui.ArcileModalSheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DuplicateCompareSheet(
    files: List<CleanerCandidate>,
    selectedFiles: Set<String>,
    onSelectedFilesChange: (Set<String>) -> Unit,
    onRequestClean: (Set<String>) -> Unit,
    onOpenFile: (String) -> Unit,
    onOpenContainingFolder: (String) -> Unit,
    onIgnoreFile: (String) -> Unit,
    onDismiss: () -> Unit
) {
    ArcileModalSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
        ),
        shape = ExpressiveShapes.sheet
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                text = stringResource(R.string.cleaner_compare_title),
                style = MaterialTheme.typography.titleMediumBold
            )
            Spacer(modifier = Modifier.height(16.dp))
            if (files.size < 2) {
                Text(
                    text = stringResource(R.string.cleaner_compare_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val comparePaths = files.map { it.absolutePath }.toSet()
                val selectedComparePaths = selectedFiles.intersect(comparePaths)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    files.forEach { file ->
                        DuplicateComparePane(
                            file = file,
                            selected = file.absolutePath in selectedFiles,
                            onToggle = {
                                onSelectedFilesChange(if (file.absolutePath in selectedFiles) {
                                    selectedFiles - file.absolutePath
                                } else {
                                    selectedFiles + file.absolutePath
                                })
                            },
                            onOpenFile = onOpenFile,
                            onOpenContainingFolder = onOpenContainingFolder,
                            onIgnoreFile = onIgnoreFile,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = withTapHaptic { onRequestClean(selectedComparePaths) },
                    enabled = selectedComparePaths.isNotEmpty(),
                    shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(
                            R.string.clean_selected_summary,
                            selectedComparePaths.size,
                            formatFileSize(LocalContext.current, files.filter { it.absolutePath in selectedComparePaths }.sumOf { it.size })
                        )
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun DuplicateComparePane(
    file: CleanerCandidate,
    selected: Boolean,
    onToggle: () -> Unit,
    onOpenFile: (String) -> Unit,
    onOpenContainingFolder: (String) -> Unit,
    onIgnoreFile: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val formatter = rememberPreciseDateTimeFormatter()
    val dateString = remember(file.lastModified, formatter) {
        runCatching { formatter.format(Date(file.lastModified)) }.getOrDefault("")
    }
    val appContext = rememberCleanerAppContext(file)

    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = MaterialTheme.shapes.extraLarge
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CleanerFilePreview(
                    file = file,
                    size = 56.dp,
                    modifier = Modifier
                        .clip(CircleShape)
                        .testTag("cleaner_thumbnail_${file.absolutePath}")
                        .arcileCombinedClickable {
                            if (file.isDirectory) {
                                onOpenContainingFolder(file.absolutePath)
                            } else {
                                onOpenFile(file.absolutePath)
                            }
                        }
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = file.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("cleaner_location_${file.absolutePath}")
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${formatFileSize(LocalContext.current, file.size)}  •  $dateString",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("cleaner_duplicate_timestamp_${file.absolutePath}")
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    // Risk and Ignore share a line, as in the cleaner lists.
                    CleanerRiskActions(file = file, appContext = appContext, onIgnoreFile = onIgnoreFile)
                }
            }

            Surface(
                onClick = withTapHaptic { onOpenContainingFolder(file.absolutePath) },
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = MaterialTheme.shapes.large
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.properties_location),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    // The folder: the name heads the card, and the folder is what tells copies apart.
                    Text(
                        text = cleanerFolderLabel(file.absolutePath),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Keep or Trash as a connected pair: the selected half is the file's state.
            // A single "Keep file" button that showed state read as an action and did the opposite.
            // Its own full-width line, so the other actions can't squeeze it at large font sizes.
            dev.qtremors.arcile.core.ui.ConnectedChoiceRow(
                    options = listOf(
                        stringResource(R.string.cleaner_choice_keep),
                        stringResource(R.string.cleaner_choice_trash)
                    ),
                    selectedIndex = if (selected) 1 else 0,
                    onSelect = { index -> if ((index == 1) != selected) onToggle() },
                    scrollable = false,
                    equalWidth = true
                )
        }
    }
}
