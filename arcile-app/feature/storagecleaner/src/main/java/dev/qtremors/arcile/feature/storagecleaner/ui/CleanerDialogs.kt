package dev.qtremors.arcile.feature.storagecleaner.ui

import dev.qtremors.arcile.core.ui.TextButtonLabelInset
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.presentation.formatFileSize
import dev.qtremors.arcile.core.storage.domain.CleanerCandidate
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.dialogs.AlertDialog
import dev.qtremors.arcile.core.ui.ArcileToggleRow
import dev.qtremors.arcile.core.ui.theme.ExpressiveShapes
import dev.qtremors.arcile.core.ui.theme.expressiveSegmentedShapes
import dev.qtremors.arcile.core.ui.withTapHaptic
import java.io.File

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun IgnoredItemsDialog(
    ignoredPaths: Set<String>,
    onUnignorePath: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.cleaner_ignored_items)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.cleaner_ignored_items_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (ignoredPaths.isEmpty()) {
                    Surface(
                        shape = ExpressiveShapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.VisibilityOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.cleaner_no_ignored_items),
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = stringResource(R.string.cleaner_no_ignored_items_description),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    val sortedPaths = ignoredPaths.sorted()
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
                    ) {
                        itemsIndexed(sortedPaths, key = { _, path -> path }) { index, path ->
                            val normalizedPath = path.trimEnd('/')
                            val ignoredItem = File(path)
                            val itemName = normalizedPath.substringAfterLast('/').ifBlank { path }
                            val parentPath = normalizedPath.substringBeforeLast('/', "")
                            SegmentedListItem(
                                shapes = expressiveSegmentedShapes(index, sortedPaths.size),
                                colors = ListItemDefaults.segmentedColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                                ),
                                modifier = Modifier.fillMaxWidth(),
                                leadingContent = {
                                    Icon(
                                        imageVector = if (ignoredItem.isDirectory) {
                                            Icons.Default.Folder
                                        } else {
                                            Icons.AutoMirrored.Filled.InsertDriveFile
                                        },
                                        contentDescription = null
                                    )
                                },
                                supportingContent = {
                                    Text(
                                        text = cleanFilePath(parentPath).ifBlank { parentPath },
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                trailingContent = {
                                    TextButton(
                                        // The trailing slot already leaves 16 dp; this keeps the label there, not 32 dp in.
                                        modifier = Modifier.offset(x = TextButtonLabelInset),
                                        onClick = withTapHaptic { onUnignorePath(path) },
                                        shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium)
                                    ) {
                                        Text(stringResource(R.string.cleaner_restore_item))
                                    }
                                },
                                content = {
                                    Text(
                                        text = itemName,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            )
                        }
                    }
                }
                Text(
                    text = stringResource(R.string.cleaner_ignored_patterns_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = withTapHaptic(onDismiss),
                shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium)
            ) {
                Text(stringResource(R.string.ok))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun CleanerConfirmContent(
    selectedCandidates: List<CleanerCandidate>,
    hasHighRisk: Boolean,
    highRiskAcknowledged: Boolean,
    onHighRiskAcknowledgedChange: (Boolean) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(pluralStringResource(R.plurals.clean_confirm_message, selectedCandidates.size, selectedCandidates.size))
        LazyColumn(
            modifier = Modifier.heightIn(max = 240.dp),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
        ) {
            itemsIndexed(selectedCandidates, key = { _, candidate -> candidate.absolutePath }) { index, candidate ->
                SegmentedListItem(
                    shapes = expressiveSegmentedShapes(index, selectedCandidates.size),
                    colors = ListItemDefaults.segmentedColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    supportingContent = {
                        Text(
                            text = stringResource(
                                R.string.cleaner_confirm_file_detail,
                                formatFileSize(LocalContext.current, candidate.size),
                                cleanerRiskLabel(candidate.riskLevel)
                            ),
                            color = cleanerRiskColor(candidate.riskLevel)
                        )
                    },
                    content = {
                        Text(
                            text = cleanFilePath(candidate.absolutePath).ifBlank { candidate.absolutePath },
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
        }
        if (hasHighRisk) {
            ArcileToggleRow(
                title = stringResource(R.string.cleaner_high_risk_acknowledge),
                checked = highRiskAcknowledged,
                onCheckedChange = onHighRiskAcknowledgedChange,
                containerColor = MaterialTheme.colorScheme.errorContainer
            )
        }
    }
}
