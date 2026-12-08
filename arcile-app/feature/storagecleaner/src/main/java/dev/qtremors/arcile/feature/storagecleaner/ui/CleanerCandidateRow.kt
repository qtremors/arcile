package dev.qtremors.arcile.feature.storagecleaner.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.presentation.formatFileSize
import dev.qtremors.arcile.core.storage.domain.CleanerCandidate
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.rememberArcileHaptics
import dev.qtremors.arcile.core.ui.theme.ExpressiveShapes
import dev.qtremors.arcile.core.ui.theme.arcileCombinedClickable
import dev.qtremors.arcile.core.ui.theme.bodyLargeMedium
import dev.qtremors.arcile.core.ui.theme.bodyMediumBold
import dev.qtremors.arcile.core.ui.theme.expressiveSegmentedShapes
import dev.qtremors.arcile.core.ui.withTapHaptic

@Composable
internal fun CleanerCandidateRow(
    file: CleanerCandidate,
    selected: Boolean,
    index: Int = 0,
    count: Int = 1,
    isInSelectionMode: Boolean = false,
    onToggle: () -> Unit,
    onOpenFile: (String) -> Unit = {},
    onOpenContainingFolder: (String) -> Unit = {},
    onIgnoreFile: (String) -> Unit = {}
) {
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
                text = file.name,
                style = MaterialTheme.typography.bodyLargeMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        supportingContent = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = cleanFilePath(file.absolutePath),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                CleanerRiskActions(
                    file = file,
                    appContext = appContext,
                    onIgnoreFile = onIgnoreFile
                )
            }
        },
        trailingContent = {
            Text(
                text = formatFileSize(LocalContext.current, file.size),
                style = MaterialTheme.typography.bodyMediumBold
            )
        }
    )
}

/**
 * Selectable cleaner row shared by every candidate list. Tap reveals the file's folder (or
 * toggles it while selecting), long press starts or extends the selection, and the thumbnail
 * opens the file itself.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun CleanerCandidateListItem(
    file: CleanerCandidate,
    selected: Boolean,
    isInSelectionMode: Boolean,
    shapes: ListItemShapes,
    onToggle: () -> Unit,
    onOpenFile: (String) -> Unit,
    onOpenContainingFolder: (String) -> Unit,
    content: @Composable () -> Unit,
    supportingContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    trailingContent: (@Composable () -> Unit)? = null
) {
    val haptics = rememberArcileHaptics()
    SegmentedListItem(
        selected = selected,
        onClick = {
            if (isInSelectionMode) {
                haptics.selectionChanged()
                onToggle()
            } else {
                haptics.tap()
                onOpenContainingFolder(file.absolutePath)
            }
        },
        onLongClick = {
            if (isInSelectionMode) haptics.selectionChanged() else haptics.selectionStart()
            onToggle()
        },
        shapes = shapes,
        colors = ListItemDefaults.segmentedColors(
            containerColor = containerColor,
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            selectedSupportingContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            selectedTrailingContentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("cleaner_row_${file.absolutePath}")
            .semantics { this.selected = selected },
        leadingContent = {
            CleanerFilePreview(
                file = file,
                badgeBgColor = if (selected) {
                    MaterialTheme.colorScheme.surfaceContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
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
        },
        trailingContent = trailingContent,
        supportingContent = supportingContent,
        content = {
            Column(modifier = Modifier.testTag("cleaner_location_${file.absolutePath}")) {
                content()
            }
        }
    )
}

/** Risk level, reasons and the Ignore action, as one line under a candidate. */
@Composable
internal fun CleanerRiskActions(
    file: CleanerCandidate,
    appContext: dev.qtremors.arcile.core.ui.ApplicationIconInfo?,
    onIgnoreFile: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CleanerRiskSummary(
            file = file,
            appContext = appContext,
            modifier = Modifier.weight(1f)
        )
        TextButton(
            onClick = withTapHaptic { onIgnoreFile(file.absolutePath) },
            shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium)
        ) {
            Text(stringResource(R.string.cleaner_ignore_file))
        }
    }
}

internal const val DAY_MS = 24L * 60L * 60L * 1000L
