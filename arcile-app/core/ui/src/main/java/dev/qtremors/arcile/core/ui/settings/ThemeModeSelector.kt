package dev.qtremors.arcile.core.ui.settings

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.SettingsSuggest
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.ui.theme.ThemeMode
import dev.qtremors.arcile.core.ui.ArcileToggleRow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.filled.InvertColors

import dev.qtremors.arcile.core.ui.theme.LocalReducedMotionEnabled
import androidx.compose.ui.res.stringResource
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.theme.ArcileMotion

/** Light or dark for every theme, and pure black on top of dark. */
@Composable
fun ThemeModeSelector(
    currentMode: ThemeMode,
    onModeSelected: (ThemeMode) -> Unit,
    pureBlack: Boolean,
    onPureBlackChange: (Boolean) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp)) {
        SettingsChoiceHeader(
            title = stringResource(R.string.theme_mode),
            icon = Icons.Default.Contrast
        )
        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .selectableGroup(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            ThemeMode.entries.forEach { mode ->
                val (label, icon) = when (mode) {
                    ThemeMode.SYSTEM -> stringResource(R.string.theme_system) to Icons.Default.SettingsSuggest
                    ThemeMode.LIGHT -> stringResource(R.string.theme_light) to Icons.Default.LightMode
                    ThemeMode.DARK -> stringResource(R.string.theme_dark) to Icons.Default.DarkMode
                }

                ThemeModeCard(
                    mode = mode,
                    label = label,
                    icon = icon,
                    isSelected = currentMode == mode,
                    modifier = Modifier.weight(1f),
                    onClick = onModeSelected
                )
            }
        }
        // Off in Light: nothing turns dark there, so the switch would do nothing.
        ArcileToggleRow(
            title = stringResource(R.string.settings_pure_black),
            description = stringResource(R.string.settings_pure_black_description),
            checked = pureBlack,
            onCheckedChange = onPureBlackChange,
            icon = Icons.Default.InvertColors,
            enabled = currentMode != ThemeMode.LIGHT,
            containerColor = Color.Transparent,
            modifier = Modifier.padding(top = 8.dp).testTag("pure_black_setting_row"),
            switchModifier = Modifier.testTag("pure_black_switch")
        )
    }
}

@Composable
fun ThemeModeCard(
    mode: ThemeMode,
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: (ThemeMode) -> Unit
) {
    val haptics = dev.qtremors.arcile.core.ui.rememberArcileHaptics()
    val containerColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        label = "containerColor"
    )
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "contentColor"
    )

    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            selected = isSelected,
            onClick = {
                if (!isSelected) haptics.selectionChanged()
                onClick(mode)
            },
            shape = if (isSelected) MaterialTheme.shapes.extraLarge else MaterialTheme.shapes.large,
            color = containerColor,
            contentColor = contentColor,
            border = if (!isSelected) androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant) else null,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .semantics {
                    contentDescription = label
                    role = androidx.compose.ui.semantics.Role.RadioButton
                }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            // The tile above already announces the label.
            modifier = Modifier.clearAndSetSemantics { }
        )
    }
}
