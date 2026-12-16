package dev.qtremors.arcile.feature.storagecleaner.ui

import dev.qtremors.arcile.core.presentation.UiText
import dev.qtremors.arcile.feature.storagecleaner.CleanerSuccessMessage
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.presentation.formatFileSize
import dev.qtremors.arcile.core.storage.domain.CleanerCandidate
import dev.qtremors.arcile.core.storage.domain.CleanerRiskLevel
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
        icon = { Icon(Icons.Default.VisibilityOff, contentDescription = null) },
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
                        // The dialog's icon already says what this is; the row only says it's empty.
                        Text(
                            text = stringResource(R.string.cleaner_no_ignored_items),
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.padding(16.dp)
                        )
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
                                        text = cleanerFolderLabel(normalizedPath),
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

/**
 * What the shared delete dialog shows under its summary when cleaning: a few of the files going,
 * high-risk ones first and always listed, then a count of the rest. The full list is the page behind.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun CleanerConfirmContent(
    selectedCandidates: List<CleanerCandidate>,
    hasHighRisk: Boolean,
    highRiskAcknowledged: Boolean,
    onHighRiskAcknowledgedChange: (Boolean) -> Unit
) {
    val preview = remember(selectedCandidates) { cleanerConfirmPreview(selectedCandidates) }
    val remaining = selectedCandidates.size - preview.size
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
            preview.forEachIndexed { index, candidate ->
                SegmentedListItem(
                    shapes = expressiveSegmentedShapes(index, preview.size),
                    colors = ListItemDefaults.segmentedColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                    leadingContent = { CleanerFilePreview(file = candidate, size = 36.dp) },
                    supportingContent = {
                        Text(
                            text = when {
                                candidate.riskLevel == CleanerRiskLevel.High -> cleanerRiskLabel(candidate.riskLevel)
                                // An empty folder has no size; where it is says more.
                                candidate.isDirectory -> cleanerFolderLabel(candidate.absolutePath)
                                else -> formatFileSize(LocalContext.current, candidate.size)
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = if (candidate.riskLevel == CleanerRiskLevel.High) {
                                cleanerRiskColor(candidate.riskLevel)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    },
                    content = {
                        Text(text = candidate.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                )
            }
        }
        if (remaining > 0) {
            Text(
                text = pluralStringResource(R.plurals.cleaner_confirm_more, remaining, remaining),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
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

/** High-risk files first (every one of them), then the largest, three at least. */
internal fun cleanerConfirmPreview(candidates: List<CleanerCandidate>): List<CleanerCandidate> {
    val highRisk = candidates.filter { it.riskLevel == CleanerRiskLevel.High }
    // Then files that need review (a .nomedia), then the largest: what's worth a second look.
    val rest = (candidates - highRisk.toSet()).sortedWith(
        compareByDescending<CleanerCandidate> { it.riskLevel == CleanerRiskLevel.Review }
            .thenByDescending { it.size }
    )
    return highRisk + rest.take((CONFIRM_PREVIEW_ROWS - highRisk.size).coerceAtLeast(0))
}

private const val CONFIRM_PREVIEW_ROWS = 3

/** "Moved 3 files", "Moved 2 folders", or "Moved 4 items" when both went. */
internal fun CleanerSuccessMessage.feedbackText(): UiText {
    val plural = when (folderCount) {
        0 -> R.plurals.clean_success
        cleanedCount -> R.plurals.clean_success_folders
        else -> R.plurals.clean_success_items
    }
    return UiText.PluralResource(plural, cleanedCount, listOf(cleanedCount))
}
