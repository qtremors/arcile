package dev.qtremors.arcile.feature.settings.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.VerticalSplit
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.picker.FolderPickerDialog
import dev.qtremors.arcile.core.ui.rememberArcileHaptics
import dev.qtremors.arcile.core.ui.settings.SettingsChoiceHeader
import dev.qtremors.arcile.core.ui.settings.SettingsConnectedChoices
import dev.qtremors.arcile.core.ui.theme.SecondPaneStart
import dev.qtremors.arcile.core.ui.theme.UiPreferences

/** Where the second browser pane starts. Folder asks for one with the shared picker, and asks again when tapped while chosen. */
@Composable
internal fun SecondPaneStartSelector(theme: UiPreferences, onThemeChange: (UiPreferences) -> Unit) {
    val haptics = rememberArcileHaptics()
    var picking by rememberSaveable { mutableStateOf(false) }
    val options = SecondPaneStart.entries
    val labels = options.map { option ->
        when (option) {
            // Short on purpose: three choices share one row, and a longer label pushes the last one off the card.
            SecondPaneStart.INTERNAL_STORAGE -> stringResource(R.string.settings_second_pane_storage)
            SecondPaneStart.SAME_FOLDER -> stringResource(R.string.settings_second_pane_same_folder)
            SecondPaneStart.FOLDER -> stringResource(R.string.settings_second_pane_folder)
        }
    }
    val folder = theme.secondPaneFolder?.takeIf { theme.secondPaneStart == SecondPaneStart.FOLDER }
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
        SettingsChoiceHeader(
            title = stringResource(R.string.settings_second_pane),
            description = folder?.trimEnd('/')?.substringAfterLast('/'),
            icon = Icons.Default.VerticalSplit
        )
        SettingsConnectedChoices(
            options = labels,
            isSelected = { options[it] == theme.secondPaneStart },
            onSelectionChanged = { index, checked ->
                val option = options[index]
                if (option == SecondPaneStart.FOLDER) {
                    haptics.selectionStart()
                    picking = true
                } else if (checked) {
                    haptics.selectionStart()
                    onThemeChange(theme.copy(secondPaneStart = option))
                }
            },
            testTagForIndex = { "second_pane_${options[it].name.lowercase()}" },
            dynamicExpand = true,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp)
        )
    }
    if (picking) {
        FolderPickerDialog(
            confirmLabel = stringResource(R.string.settings_second_pane_use_folder),
            initialPath = theme.secondPaneFolder,
            onChoose = { directory ->
                picking = false
                onThemeChange(theme.copy(secondPaneStart = SecondPaneStart.FOLDER, secondPaneFolder = directory.path))
            },
            onDismiss = { picking = false }
        )
    }
}
