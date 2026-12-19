package dev.qtremors.arcile.core.ui.dialogs

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.storage.domain.BatchRenameEngine
import dev.qtremors.arcile.core.storage.domain.BatchRenameError
import dev.qtremors.arcile.core.storage.domain.BatchRenameItem
import dev.qtremors.arcile.core.storage.domain.BatchRenameRule
import dev.qtremors.arcile.core.storage.domain.CaseTransform
import dev.qtremors.arcile.core.storage.domain.EnumerationConfig
import dev.qtremors.arcile.core.storage.domain.FileModel
import dev.qtremors.arcile.core.storage.domain.RenameTargetScope
import dev.qtremors.arcile.core.ui.ArcileCardDropdownMenu
import dev.qtremors.arcile.core.ui.ArcileCardDropdownMenuItem
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.rememberArcileHaptics
import dev.qtremors.arcile.core.ui.settings.SettingsConnectedChoices
import dev.qtremors.arcile.core.ui.theme.FieldShape

private data class RegexPreset(@StringRes val label: Int, val pattern: String)

private val REGEX_PRESETS = listOf(
    RegexPreset(R.string.regex_preset_remove_brackets, """\s*\[.*\]"""),
    RegexPreset(R.string.regex_preset_remove_numbers, """\s*\(\d+\)"""),
    RegexPreset(R.string.regex_preset_remove_leading_numbers, """^\d+[\.\_\s-]+"""),
    RegexPreset(R.string.regex_preset_normalize_spaces, """\s+""")
)

private val SCOPES = listOf(RenameTargetScope.NAME_ONLY, RenameTargetScope.EXTENSION_ONLY, RenameTargetScope.BOTH)
private val CASES = listOf(CaseTransform.NONE, CaseTransform.UPPERCASE, CaseTransform.LOWERCASE, CaseTransform.TITLE_CASE)

private const val PREVIEW_MAX_HEIGHT_DP = 240

/**
 * Find and replace across several files, laid out as a form with a live preview: the new names on
 * top, then what to find and replace, then the options as connected buttons, then the actions.
 */
@Composable
fun BatchRenameDialog(
    files: List<FileModel>,
    onDismiss: () -> Unit,
    onConfirm: (List<Pair<FileModel, String>>) -> Unit,
    existingFolderNames: Set<String> = emptySet(),
    searchHistory: List<String> = emptyList(),
    onSaveFindQuery: (String) -> Unit = {},
    onRemoveHistoryItem: (String) -> Unit = {},
    evaluatePreview: ((List<FileModel>, BatchRenameRule) -> List<BatchRenameItem>)? = null
) {
    var findQuery by remember { mutableStateOf("") }
    var replacement by remember { mutableStateOf("") }
    var useRegex by remember { mutableStateOf(false) }
    var matchCase by remember { mutableStateOf(false) }
    var targetScope by remember { mutableStateOf(RenameTargetScope.NAME_ONLY) }
    var caseTransform by remember { mutableStateOf(CaseTransform.NONE) }
    var useEnumerate by remember { mutableStateOf(false) }
    var showPresetsMenu by remember { mutableStateOf(false) }
    var showHistoryMenu by remember { mutableStateOf(false) }
    val haptics = rememberArcileHaptics()

    val rule = remember(findQuery, replacement, useRegex, matchCase, targetScope, caseTransform, useEnumerate) {
        BatchRenameRule(
            findQuery = findQuery,
            replacement = replacement,
            useRegex = useRegex,
            matchCase = matchCase,
            targetScope = targetScope,
            caseTransform = caseTransform,
            enumeration = EnumerationConfig(enabled = useEnumerate)
        )
    }
    val previewItems = remember(files, rule, existingFolderNames, evaluatePreview) {
        evaluatePreview?.invoke(files, rule) ?: BatchRenameEngine.evaluate(files, rule, existingFolderNames)
    }
    val changedCount = remember(previewItems) { previewItems.count { it.isChanged } }
    val problemCount = remember(previewItems) { previewItems.count { !it.isValid } }
    val canApply = changedCount > 0 && problemCount == 0

    val presetMenuItems = REGEX_PRESETS.map { preset ->
        @Composable {
            ArcileCardDropdownMenuItem(
                text = {
                    Column {
                        Text(stringResource(preset.label), style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = preset.pattern,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                onClick = {
                    findQuery = preset.pattern
                    useRegex = true
                    showPresetsMenu = false
                }
            )
        }
    }
    val historyMenuItems = searchHistory.take(8).map { query ->
        @Composable {
            ArcileCardDropdownMenuItem(
                text = {
                    Text(
                        text = query,
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                onClick = {
                    findQuery = query
                    showHistoryMenu = false
                },
                trailingIcon = {
                    IconButton(
                        onClick = { onRemoveHistoryItem(query) },
                        modifier = Modifier.size(32.dp),
                        shapes = IconButtonDefaults.shapes()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.action_remove_history),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            )
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = pluralStringResource(R.plurals.title_batch_rename, files.size, files.size),
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.weight(1f)
                    )
                    Box {
                        IconButton(onClick = { showPresetsMenu = true }, shapes = IconButtonDefaults.shapes()) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = stringResource(R.string.regex_presets),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        ArcileCardDropdownMenu(
                            expanded = showPresetsMenu,
                            onDismissRequest = { showPresetsMenu = false },
                            items = presetMenuItems
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                BatchRenamePreview(
                    items = previewItems,
                    waitingForInput = findQuery.isBlank() && changedCount == 0,
                    changedCount = changedCount,
                    problemCount = problemCount
                )

                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = findQuery,
                    onValueChange = { findQuery = it },
                    label = { Text(stringResource(R.string.label_find)) },
                    singleLine = true,
                    trailingIcon = if (searchHistory.isEmpty()) null else {
                        {
                            Box {
                                IconButton(onClick = { showHistoryMenu = true }, shapes = IconButtonDefaults.shapes()) {
                                    Icon(Icons.Default.History, contentDescription = stringResource(R.string.search_history))
                                }
                                ArcileCardDropdownMenu(
                                    expanded = showHistoryMenu,
                                    onDismissRequest = { showHistoryMenu = false },
                                    items = historyMenuItems
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = FieldShape
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = replacement,
                    onValueChange = { replacement = it },
                    label = { Text(stringResource(R.string.label_replace_with)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = FieldShape
                )

                Spacer(Modifier.height(16.dp))
                // Independent on/off options: a connected row where any number can be on.
                val options = listOf(useRegex, matchCase, useEnumerate)
                SettingsConnectedChoices(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    options = listOf(
                        stringResource(R.string.option_regex),
                        stringResource(R.string.option_match_case),
                        stringResource(R.string.option_enumerate)
                    ),
                    isSelected = { options[it] },
                    onSelectionChanged = { index, on ->
                        haptics.toggle(on)
                        when (index) {
                            0 -> useRegex = on
                            1 -> matchCase = on
                            else -> useEnumerate = on
                        }
                    },
                    dynamicExpand = true
                )

                BatchRenameChoiceLabel(R.string.batch_rename_target_scope)
                SettingsConnectedChoices(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    options = listOf(
                        stringResource(R.string.scope_name_only),
                        stringResource(R.string.scope_extension_only),
                        stringResource(R.string.scope_both)
                    ),
                    isSelected = { SCOPES[it] == targetScope },
                    onSelectionChanged = { index, checked ->
                        if (checked) {
                            haptics.selectionChanged()
                            targetScope = SCOPES[index]
                        }
                    },
                    dynamicExpand = true
                )

                BatchRenameChoiceLabel(R.string.batch_rename_case_transform)
                SettingsConnectedChoices(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    options = listOf(
                        stringResource(R.string.case_none),
                        stringResource(R.string.case_uppercase),
                        stringResource(R.string.case_lowercase),
                        stringResource(R.string.case_title_case)
                    ),
                    isSelected = { CASES[it] == caseTransform },
                    onSelectionChanged = { index, checked ->
                        if (checked) {
                            haptics.selectionChanged()
                            caseTransform = CASES[index]
                        }
                    },
                    dynamicExpand = true
                )

                Spacer(Modifier.height(24.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) {
                        Text(stringResource(R.string.cancel))
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (findQuery.isNotBlank()) onSaveFindQuery(findQuery)
                            onConfirm(
                                previewItems
                                    .filter { it.isChanged && it.isValid }
                                    .map { it.file to it.proposedName }
                            )
                        },
                        enabled = canApply,
                        shapes = ButtonDefaults.shapes()
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                        Text(stringResource(R.string.action_apply_rename))
                    }
                }
            }
        }
    }
}

@Composable
private fun BatchRenameChoiceLabel(@StringRes label: Int) {
    Text(
        text = stringResource(label),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
    )
}

/** The result first: how many names change, how many need fixing, then each old and new name. */
@Composable
private fun BatchRenamePreview(
    items: List<BatchRenameItem>,
    waitingForInput: Boolean,
    changedCount: Int,
    problemCount: Int
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceBright
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (waitingForInput) {
                Text(
                    text = stringResource(R.string.batch_rename_preview_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = pluralStringResource(
                        R.plurals.batch_rename_preview_summary,
                        items.size,
                        changedCount,
                        items.size
                    ),
                    style = MaterialTheme.typography.titleSmall
                )
                if (problemCount > 0) {
                    Text(
                        text = pluralStringResource(R.plurals.batch_rename_preview_problems, problemCount, problemCount),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = PREVIEW_MAX_HEIGHT_DP.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(items, key = { it.file.reference }) { item -> BatchRenameItemRow(item) }
            }
        }
    }
}

@Composable
private fun BatchRenameItemRow(item: BatchRenameItem) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = item.file.name,
            style = MaterialTheme.typography.bodyMedium,
            color = if (item.isChanged) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (item.isChanged) {
            Text(
                text = item.proposedName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (item.isValid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        val error = item.error
        if (error != null) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.error
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = batchRenameErrorMessage(error),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun batchRenameErrorMessage(error: BatchRenameError): String = when (error) {
    BatchRenameError.EMPTY_NAME -> stringResource(R.string.error_empty_name)
    BatchRenameError.INVALID_CHARACTERS -> stringResource(R.string.error_invalid_chars)
    BatchRenameError.DUPLICATE_IN_BATCH -> stringResource(R.string.error_duplicate_in_batch)
    BatchRenameError.EXISTS_ON_DISK -> stringResource(R.string.error_exists_on_disk)
}
