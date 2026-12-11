package dev.qtremors.arcile.core.ui.texteditor

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.HorizontalRule
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.InsertLink
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Title
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.ui.ArcileDropdownMenu
import dev.qtremors.arcile.core.ui.ArcileDropdownMenuItem
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.SplitButtonGroup
import dev.qtremors.arcile.core.ui.ToolbarAction
import dev.qtremors.arcile.core.ui.rememberArcileHaptics
import dev.qtremors.arcile.core.ui.theme.LocalMarqueeFilenames
import dev.qtremors.arcile.core.ui.withTapHaptic

@Composable
internal fun TextEditorTopChrome(
    title: String,
    isDirty: Boolean,
    isSaving: Boolean,
    writable: Boolean,
    onNavigateBack: () -> Unit
) {
    val marqueeEnabled = LocalMarqueeFilenames.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ViewerIconButton(
            icon = Icons.AutoMirrored.Filled.ArrowBack,
            description = stringResource(R.string.back),
            onClick = onNavigateBack
        )
        Spacer(Modifier.width(12.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = if (marqueeEnabled) TextOverflow.Clip else TextOverflow.Ellipsis,
                modifier = if (marqueeEnabled) Modifier.basicMarquee() else Modifier
            )
            Text(
                text = when {
                    !writable -> stringResource(R.string.text_editor_read_only)
                    isSaving -> stringResource(R.string.text_editor_saving)
                    isDirty -> stringResource(R.string.text_editor_status_unsaved)
                    else -> stringResource(R.string.text_editor_saved)
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun TextEditorBottomChrome(
    text: String,
    mode: TextEditorMode,
    writable: Boolean,
    supportsMarkdownPreview: Boolean,
    isDirty: Boolean,
    isSaving: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    onModeSelected: (TextEditorMode) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onInfo: () -> Unit,
    onOpenWith: () -> Unit,
    onFormat: (prefix: String, suffix: String) -> Unit
) {
    val lines = remember(text) { text.lines().size }
    val words = remember(text) { text.wordCount() }
    val chars = remember(text) { text.length }
    var showMenu by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (writable && supportsMarkdownPreview && mode == TextEditorMode.EDIT) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .horizontalScroll(rememberScrollState())
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SplitButtonGroup(
                    actions = listOf(
                        ToolbarAction(Icons.Default.Title, stringResource(R.string.text_editor_format_heading)) { onFormat("# ", "") },
                        ToolbarAction(Icons.Default.FormatBold, stringResource(R.string.text_editor_format_bold)) { onFormat("**", "**") },
                        ToolbarAction(Icons.Default.FormatItalic, stringResource(R.string.text_editor_format_italic)) { onFormat("*", "*") },
                        ToolbarAction(Icons.Default.Code, stringResource(R.string.text_editor_format_code)) { onFormat("`", "`") },
                        ToolbarAction(Icons.AutoMirrored.Filled.FormatListBulleted, stringResource(R.string.text_editor_format_list)) { onFormat("- ", "") },
                        ToolbarAction(Icons.Default.FormatQuote, stringResource(R.string.text_editor_format_quote)) { onFormat("> ", "") },
                        ToolbarAction(Icons.Default.InsertLink, stringResource(R.string.text_editor_format_link)) { onFormat("[", "](url)") },
                        ToolbarAction(Icons.Default.HorizontalRule, stringResource(R.string.text_editor_format_hr)) { onFormat("\n---\n", "") }
                    ),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    height = 40.dp,
                    minWidth = 40.dp,
                    iconSize = 20.dp
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val actions = buildList {
                    if (supportsMarkdownPreview) {
                        add(
                            ToolbarAction(
                                icon = if (mode == TextEditorMode.EDIT) Icons.Default.Visibility else Icons.Default.Edit,
                                contentDescription = if (mode == TextEditorMode.EDIT) {
                                    stringResource(R.string.text_editor_mode_preview)
                                } else {
                                    stringResource(R.string.text_editor_mode_edit)
                                },
                                onClick = {
                                    onModeSelected(
                                        if (mode == TextEditorMode.EDIT) TextEditorMode.PREVIEW else TextEditorMode.EDIT
                                    )
                                }
                            )
                        )
                    }
                    if (writable && mode == TextEditorMode.EDIT) {
                        add(
                            ToolbarAction(
                                icon = Icons.AutoMirrored.Filled.Undo,
                                contentDescription = stringResource(R.string.text_editor_undo),
                                tint = if (canUndo) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
                                onClick = { if (canUndo) onUndo() }
                            )
                        )
                        add(
                            ToolbarAction(
                                icon = Icons.AutoMirrored.Filled.Redo,
                                contentDescription = stringResource(R.string.text_editor_redo),
                                tint = if (canRedo) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
                                onClick = { if (canRedo) onRedo() }
                            )
                        )
                        add(
                            ToolbarAction(
                                icon = Icons.Default.Save,
                                contentDescription = stringResource(R.string.text_editor_save),
                                tint = if (isDirty && !isSaving) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
                                onClick = { if (isDirty && !isSaving) onSave() }
                            )
                        )
                    }
                }
                if (actions.isNotEmpty()) {
                    SplitButtonGroup(
                        actions = actions,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        height = 48.dp,
                        minWidth = 48.dp,
                        iconSize = 24.dp
                    )
                }
                Spacer(Modifier.weight(1f))
                Box {
                    ViewerMenuButton(
                        expanded = showMenu,
                        description = stringResource(R.string.action_more_options),
                        onExpandedChange = { showMenu = it }
                    )
                    ArcileDropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        items = listOf(
                            {
                                ArcileDropdownMenuItem(
                                    text = stringResource(R.string.text_editor_file_info_action),
                                    leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
                                    onClick = { showMenu = false; onInfo() }
                                )
                            },
                            {
                                ArcileDropdownMenuItem(
                                    text = stringResource(R.string.action_open_with),
                                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null) },
                                    enabled = !isSaving,
                                    onClick = { showMenu = false; onOpenWith() }
                                )
                            },
                            {
                                ArcileDropdownMenuItem(
                                    text = stringResource(R.string.share),
                                    leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                                    enabled = !isSaving,
                                    onClick = { showMenu = false; onShare() }
                                )
                            }
                        )
                    )
                }
            }
            Text(
                text = listOf(
                    androidx.compose.ui.res.pluralStringResource(R.plurals.text_editor_line_count, lines, lines),
                    androidx.compose.ui.res.pluralStringResource(R.plurals.text_editor_word_count, words, words),
                    androidx.compose.ui.res.pluralStringResource(R.plurals.text_editor_character_count, chars, chars)
                ).joinToString(" • "),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ViewerIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit
) {
    FilledTonalIconButton(
        onClick = withTapHaptic(onClick),
        shapes = IconButtonDefaults.shapes(),
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        modifier = Modifier.size(48.dp)
    ) {
        Icon(icon, contentDescription = description, modifier = Modifier.size(24.dp))
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ViewerMenuButton(
    expanded: Boolean,
    description: String,
    onExpandedChange: (Boolean) -> Unit
) {
    val haptics = rememberArcileHaptics()
    FilledTonalIconToggleButton(
        checked = expanded,
        onCheckedChange = {
            haptics.toggleMenu()
            onExpandedChange(it)
        },
        shapes = IconButtonDefaults.toggleableShapes(),
        colors = IconButtonDefaults.filledTonalIconToggleButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        modifier = Modifier.size(48.dp)
    ) {
        Icon(Icons.Default.MoreVert, contentDescription = description, modifier = Modifier.size(24.dp))
    }
}

internal fun String.wordCount(): Int =
    if (isBlank()) 0 else trim().split(Regex("""\s+""")).size
