package dev.qtremors.arcile.feature.storagecleaner.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.presentation.formatFileSize
import dev.qtremors.arcile.core.storage.domain.CleanerGroup
import dev.qtremors.arcile.core.storage.domain.CleanerGroupType
import dev.qtremors.arcile.core.storage.domain.StorageCleanerScanPhase
import dev.qtremors.arcile.core.storage.domain.StorageCleanerScanProgress
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.theme.bodyLargeMedium
import dev.qtremors.arcile.core.ui.theme.expressiveSegmentedShapes
import dev.qtremors.arcile.core.ui.withTapHaptic

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun CleanerCategoryCard(
    group: CleanerGroup,
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    isScanning: Boolean = false,
    scanProgress: StorageCleanerScanProgress? = null,
    isLoaded: Boolean = true,
    isRestoring: Boolean = false,
    isStale: Boolean = false,
    selected: Boolean = false,
    onClick: () -> Unit
) {
    val type = group.type
    val color = cleanerColor(type)
    SegmentedListItem(
        selected = selected,
        onClick = withTapHaptic(onClick),
        shapes = expressiveSegmentedShapes(index, count),
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer
        ),
        modifier = modifier.fillMaxWidth(),
        leadingContent = { CleanerBadge(icon = cleanerIcon(type), color = color) },
        supportingContent = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(cleanerDescription(type))
                val outOfDate = stringResource(R.string.cleaner_out_of_date)
                val scanning = stringResource(R.string.cleaner_scanning_short)
                val result = when {
                    group.candidates.isEmpty() -> null
                    type == CleanerGroupType.EmptyFolders -> pluralStringResource(
                        R.plurals.cleaner_group_folder_stat,
                        group.candidates.size,
                        group.candidates.size
                    )
                    // Marker files are usually empty: "4 files • 0 B" adds nothing.
                    group.totalBytes == 0L -> pluralStringResource(
                        R.plurals.folder_stats_files,
                        group.candidates.size,
                        group.candidates.size
                    )
                    else -> pluralStringResource(
                        R.plurals.cleaner_group_stat,
                        group.candidates.size,
                        group.candidates.size,
                        formatFileSize(LocalContext.current, group.totalBytes)
                    )
                }
                Text(
                    text = when {
                        isScanning && scanProgress != null -> scanProgressText(scanProgress)
                        // A rescan keeps the last result until the section finishes; say both.
                        isScanning -> result?.let { "$it • $scanning" } ?: scanning
                        // Blank, at full height, until saved results arrive.
                        isRestoring && !isLoaded -> ""
                        result != null -> if (isStale && isLoaded) "$result • $outOfDate" else result
                        !isLoaded -> stringResource(R.string.cleaner_tap_to_scan)
                        else -> stringResource(R.string.cleaner_empty)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = color,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        content = {
            Text(text = cleanerTitle(type), style = MaterialTheme.typography.bodyLargeMedium)
        }
    )
}

/** Tinted circular icon badge leading cleaner rows. */
@Composable
internal fun CleanerBadge(icon: ImageVector, color: Color) {
    Surface(
        shape = CircleShape,
        color = color.copy(alpha = 0.2f),
        modifier = Modifier.size(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun CleanerScanStatus(
    progress: StorageCleanerScanProgress?,
    modifier: Modifier = Modifier
) {
    val fraction = progress?.progressFraction
    val phaseText = when (progress?.phase) {
        StorageCleanerScanPhase.CheckingDuplicates -> stringResource(R.string.cleaner_checking_duplicates)
        else -> stringResource(R.string.cleaner_scanning)
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = MaterialTheme.shapes.extraLarge
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LoadingIndicator(modifier = Modifier.size(28.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = phaseText,
                        style = MaterialTheme.typography.bodyLargeMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = scanProgressText(progress),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            if (fraction != null) {
                LinearWavyProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun scanProgressText(progress: StorageCleanerScanProgress?): String {
    val scanned = progress?.scannedFiles ?: 0
    val percent = progress?.progressFraction?.let { (it * 100f).toInt().coerceIn(0, 100) }
    val etaMillis = progress?.estimatedRemainingMillis
    return when {
        etaMillis != null -> pluralStringResource(
            R.plurals.cleaner_scan_progress_eta,
            scanned,
            scanned,
            percent ?: 0,
            formatEta(etaMillis)
        )
        percent != null -> pluralStringResource(R.plurals.cleaner_scan_progress, scanned, scanned, percent)
        else -> pluralStringResource(R.plurals.cleaner_scan_count, scanned, scanned)
    }
}

@Composable
private fun formatEta(milliseconds: Long): String {
    val totalSeconds = (milliseconds / 1_000L).coerceAtLeast(1L)
    val minutes = (totalSeconds / 60L).toInt()
    val seconds = (totalSeconds % 60L).toInt()
    return if (minutes > 0) {
        stringResource(R.string.cleaner_eta_minutes_seconds, minutes, seconds)
    } else {
        stringResource(R.string.cleaner_eta_seconds, seconds)
    }
}

