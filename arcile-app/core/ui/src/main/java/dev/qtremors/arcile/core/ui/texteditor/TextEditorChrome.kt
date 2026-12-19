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
    onNavigateBack: () -> Unit,
    loading: Boolean = false,
    tooLargeToEdit: Boolean = false
) {
    val marqueeEnabled = LocalMarqueeFilenames.current
    val scrim = MaterialTheme.colorScheme.background
    Row(
        modifier = Modifier
            .fillMaxWidth()
            // Text scrolls under the header; this keeps the status bar and header readable over it.
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    0f to scrim, 0.85f to scrim, 1f to scrim.copy(alpha = 0f)
                )
            )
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
            // Nothing is saved or unsaved until the text is open.
            if (!loading) Text(
                text = when {
                    tooLargeToEdit -> stringResource(R.string.text_editor_read_only_large)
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
    val stats = rememberTextStats(text)
    val lines = stats.lines
    val words = stats.words
    val chars = stats.characters

    val scrim = MaterialTheme.colorScheme.background
    Column(
        modifier = Modifier
            .fillMaxWidth()
            // The same scrim as the header, so text never shows in the navigation bar strip.
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    0f to scrim.copy(alpha = 0f), 0.15f to scrim, 1f to scrim
                )
            )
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
                                // A read-only file can show its source but not edit it, so no pencil.
                                icon = when {
                                    mode == TextEditorMode.EDIT -> Icons.Default.Visibility
                                    writable -> Icons.Default.Edit
                                    else -> Icons.Default.Code
                                },
                                contentDescription = when {
                                    mode == TextEditorMode.EDIT -> stringResource(R.string.text_editor_mode_preview)
                                    writable -> stringResource(R.string.text_editor_mode_edit)
                                    else -> stringResource(R.string.text_editor_mode_source)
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
                // The same grouped menu as every other file; Open with and Share wait for a save.
                dev.qtremors.arcile.core.ui.FileSelectionMoreMenu(
                    actions = dev.qtremors.arcile.core.ui.FileSelectionMenuActions(
                        openWith = onOpenWith.takeIf { !isSaving },
                        share = onShare.takeIf { !isSaving },
                        properties = onInfo
                    )
                ) { expanded, setExpanded ->
                    ViewerMenuButton(
                        expanded = expanded,
                        description = stringResource(R.string.action_more_options),
                        onExpandedChange = setExpanded
                    )
                }
            }
            Text(
                text = listOf(
                    androidx.compose.ui.res.pluralStringResource(R.plurals.text_editor_line_count, lines, formatCount(lines)),
                    androidx.compose.ui.res.pluralStringResource(R.plurals.text_editor_word_count, words, formatCount(words)),
                    androidx.compose.ui.res.pluralStringResource(R.plurals.text_editor_character_count, chars, formatCount(chars))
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
