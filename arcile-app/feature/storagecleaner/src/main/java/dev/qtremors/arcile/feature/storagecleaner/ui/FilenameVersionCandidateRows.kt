package dev.qtremors.arcile.feature.storagecleaner.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.presentation.formatFileSize
import dev.qtremors.arcile.core.storage.domain.CleanerCandidate
import dev.qtremors.arcile.core.storage.domain.FilenameVersionEvidence
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.rememberDateOnlyFormatter
import dev.qtremors.arcile.core.ui.theme.bodyLargeMedium
import dev.qtremors.arcile.core.ui.theme.bodyMediumBold
import dev.qtremors.arcile.core.ui.theme.expressiveSegmentedShapes
import java.util.Date

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun FilenameVersionFamilyCard(
    filesInFamily: List<CleanerCandidate>,
    selectedFiles: Set<String>,
    onSelectedFilesChange: (Set<String>) -> Unit,
    onOpenFile: (String) -> Unit = {},
    onOpenContainingFolder: (String) -> Unit = {},
    onIgnoreFile: (String) -> Unit = {}
) {
    val firstFile = filesInFamily.firstOrNull() ?: return
    val metadata = firstFile.filenameVersionMetadata
    val displayTitle = metadata?.displayStem ?: firstFile.name.substringBeforeLast('.', firstFile.name)
    val evidenceType = metadata?.evidenceType ?: FilenameVersionEvidence.SemanticVersion
    val totalFamilySize = remember(filesInFamily) { filesInFamily.sumOf { it.size } }

    val count = filesInFamily.size + 1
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
                    text = pluralStringResource(R.plurals.cleaner_version_count, filesInFamily.size, filesInFamily.size) +
                        " • " + formatFileSize(LocalContext.current, totalFamilySize),
                    color = MaterialTheme.colorScheme.tertiary,
                    fontWeight = FontWeight.SemiBold
                )
            },
            trailingContent = { EvidenceBadge(evidenceType = evidenceType) },
            content = {
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.bodyLargeMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        )
        filesInFamily.forEachIndexed { index, file ->
            FilenameVersionFileRow(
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
private fun EvidenceBadge(evidenceType: FilenameVersionEvidence) {
    val label = when (evidenceType) {
        FilenameVersionEvidence.SemanticVersion -> stringResource(R.string.cleaner_evidence_semantic_version)
        FilenameVersionEvidence.DuplicateSuffix -> stringResource(R.string.cleaner_evidence_duplicate_suffix)
        FilenameVersionEvidence.PackageVersion -> stringResource(R.string.cleaner_evidence_apk_package)
    }
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun FilenameVersionFileRow(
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
    val dateFormatter = rememberDateOnlyFormatter()
    val isLikelyNewest = file.filenameVersionMetadata?.isLikelyNewest == true

    CleanerCandidateListItem(
        file = file,
        selected = selected,
        isInSelectionMode = isInSelectionMode,
        shapes = expressiveSegmentedShapes(index, count),
        onToggle = onToggle,
        onOpenFile = onOpenFile,
        onOpenContainingFolder = onOpenContainingFolder,
        // Size shares the name's line so Ignore can reach the row's edge (see CleanerCandidateRow).
        content = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Text(
                        text = file.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isLikelyNewest) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isLikelyNewest) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ) {
                            Text(
                                text = stringResource(R.string.cleaner_likely_newest),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = formatFileSize(LocalContext.current, file.size),
                    style = MaterialTheme.typography.bodyMediumBold
                )
            }
        },
        supportingContent = {
            // One line: where and when, then Ignore, as in the other cleaner lists.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // The name is on the line above; the folder alone leaves room for the date.
                val folder = cleanerFolderLabel(file.absolutePath)
                val date = dateFormatter.format(Date(file.lastModified))
                Text(
                    text = "$folder • $date",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                CleanerIgnoreButton(onClick = { onIgnoreFile(file.absolutePath) })
            }
        }
    )
}
