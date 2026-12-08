package dev.qtremors.arcile.feature.storagecleaner.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.storage.domain.CleanerGroupType
import dev.qtremors.arcile.core.storage.domain.CleanerSectionRule
import dev.qtremors.arcile.core.ui.ArcileToggleRow
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.dialogs.AlertDialog
import dev.qtremors.arcile.core.ui.keyboardInputField
import dev.qtremors.arcile.core.ui.theme.ExpressiveShapes
import dev.qtremors.arcile.core.ui.theme.FieldShape
import dev.qtremors.arcile.core.ui.theme.expressiveSegmentedShapes
import dev.qtremors.arcile.core.ui.withTapHaptic

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun CleanerSectionSettingsDialog(
    type: CleanerGroupType,
    rule: CleanerSectionRule,
    onSave: (CleanerSectionRule) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val sectionName = cleanerTitle(type)
    var enabled by remember(type, rule) { mutableStateOf(rule.enabled) }
    var namePatterns by remember(type, rule) { mutableStateOf(rule.ignoredNamePatterns) }
    var pathPatterns by remember(type, rule) { mutableStateOf(rule.ignoredPathPatterns) }
    var namePatternInput by remember(type, rule) { mutableStateOf("") }
    var pathPatternInput by remember(type, rule) { mutableStateOf("") }
    var largeThresholdMb by remember(type, rule) {
        mutableStateOf(rule.largeFileThresholdBytes?.let { (it / (1024L * 1024L)).toString() }.orEmpty())
    }
    var oldDownloadAgeDays by remember(type, rule) {
        mutableStateOf(rule.oldDownloadAgeMs?.let { (it / DAY_MS).toString() }.orEmpty())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    R.string.cleaner_section_settings_title,
                    sectionName
                )
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(
                        R.string.cleaner_section_settings_description,
                        sectionName
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ArcileToggleRow(
                    title = stringResource(R.string.cleaner_section_enabled),
                    checked = enabled,
                    onCheckedChange = { enabled = it },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                )
                if (type == CleanerGroupType.LargeFiles) {
                    OutlinedTextField(
                        value = largeThresholdMb,
                        onValueChange = { largeThresholdMb = it.filter(Char::isDigit) },
                        label = { Text(stringResource(R.string.cleaner_large_threshold_mb)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = FieldShape,
                        modifier = Modifier.fillMaxWidth().keyboardInputField()
                    )
                }
                if (type == CleanerGroupType.OldDownloads) {
                    OutlinedTextField(
                        value = oldDownloadAgeDays,
                        onValueChange = { oldDownloadAgeDays = it.filter(Char::isDigit) },
                        label = { Text(stringResource(R.string.cleaner_old_download_age_days)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = FieldShape,
                        modifier = Modifier.fillMaxWidth().keyboardInputField()
                    )
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = ExpressiveShapes.medium,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.cleaner_pattern_matching_description),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                PatternEditor(
                    title = stringResource(R.string.cleaner_ignore_name_patterns),
                    description = stringResource(R.string.cleaner_ignore_name_patterns_description),
                    example = stringResource(R.string.cleaner_ignore_name_patterns_example),
                    patterns = namePatterns,
                    input = namePatternInput,
                    onInputChange = { namePatternInput = it },
                    onAdd = {
                        val trimmed = namePatternInput.trim()
                        if (trimmed.isNotBlank()) {
                            namePatterns = namePatterns + trimmed
                            namePatternInput = ""
                        }
                    },
                    onRemove = { namePatterns = namePatterns - it }
                )
                PatternEditor(
                    title = stringResource(R.string.cleaner_ignore_path_patterns),
                    description = stringResource(R.string.cleaner_ignore_path_patterns_description),
                    example = stringResource(R.string.cleaner_ignore_path_patterns_example),
                    patterns = pathPatterns,
                    input = pathPatternInput,
                    onInputChange = { pathPatternInput = it },
                    onAdd = {
                        val trimmed = pathPatternInput.trim()
                        if (trimmed.isNotBlank()) {
                            pathPatterns = pathPatterns + trimmed
                            pathPatternInput = ""
                        }
                    },
                    onRemove = { pathPatterns = pathPatterns - it }
                )
            }
        },
        confirmButton = {
            val saveClick = {
                onSave(
                    CleanerSectionRule(
                        enabled = enabled,
                        ignoredNamePatterns = namePatterns,
                        ignoredPathPatterns = pathPatterns,
                        largeFileThresholdBytes = largeThresholdMb.toLongOrNull()?.times(1024L * 1024L),
                        oldDownloadAgeMs = oldDownloadAgeDays.toLongOrNull()?.times(DAY_MS)
                    )
                )
            }
            FilledTonalButton(
                onClick = withTapHaptic(saveClick),
                shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium)
            ) {
                Text(stringResource(R.string.apply))
            }
        },
        dismissButton = {
            Row {
                TextButton(
                    onClick = withTapHaptic(onReset),
                    shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium)
                ) {
                    Text(stringResource(R.string.reset))
                }
                TextButton(
                    onClick = withTapHaptic(onDismiss),
                    shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium)
                ) {
                    Text(stringResource(R.string.cancel))
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PatternEditor(
    title: String,
    description: String,
    example: String,
    patterns: Set<String>,
    input: String,
    onInputChange: (String) -> Unit,
    onAdd: () -> Unit,
    onRemove: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = input,
                onValueChange = onInputChange,
                label = { Text(stringResource(R.string.cleaner_patterns_hint)) },
                singleLine = true,
                shape = FieldShape,
                modifier = Modifier.weight(1f).keyboardInputField()
            )
            Spacer(modifier = Modifier.width(8.dp))
            FilledTonalButton(
                onClick = withTapHaptic(onAdd),
                enabled = input.trim().isNotBlank(),
                shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium)
            ) {
                Text(stringResource(R.string.add))
            }
        }
        Text(
            text = example,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        val sortedPatterns = patterns.sorted()
        Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
            sortedPatterns.forEachIndexed { index, pattern ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = expressiveSegmentedShapes(index, sortedPatterns.size).shape,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest
                ) {
                    Row(
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = pattern,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        TextButton(
                            onClick = withTapHaptic { onRemove(pattern) },
                            shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium)
                        ) {
                            Text(stringResource(R.string.remove))
                        }
                    }
                }
            }
        }
    }
}
