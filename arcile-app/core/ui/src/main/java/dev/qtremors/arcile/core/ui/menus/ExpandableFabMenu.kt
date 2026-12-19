package dev.qtremors.arcile.core.ui.menus

import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.material3.ToggleFloatingActionButtonDefaults.animateIcon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.rememberArcileHaptics

data class FabMenuItem(
    val label: String,
    val icon: ImageVector? = null,
    val onClick: () -> Unit,
    val iconContent: (@Composable () -> Unit)? = null
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpandableFabMenu(
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    items: List<FabMenuItem>,
    modifier: Modifier = Modifier
) {
    val haptics = rememberArcileHaptics()
    BackHandler(enabled = isExpanded, onBack = onToggleExpand)
    val createLabel = stringResource(R.string.action_create_new)
    FloatingActionButtonMenu(
        expanded = isExpanded,
        modifier = modifier,
        button = {
            ToggleFloatingActionButton(
                checked = isExpanded,
                onCheckedChange = {
                    haptics.toggleMenu()
                    onToggleExpand()
                },
                modifier = Modifier.semantics { contentDescription = createLabel }
            ) {
                Icon(
                    imageVector = if (checkedProgress > 0.5f) Icons.Default.Close else Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.animateIcon({ checkedProgress })
                )
            }
        }
    ) {
        items.forEach { item ->
            FloatingActionButtonMenuItem(
                onClick = item.onClick,
                text = { Text(item.label) },
                icon = {
                    when {
                        item.iconContent != null -> item.iconContent.invoke()
                        item.icon != null -> Icon(item.icon, contentDescription = null)
                    }
                }
            )
        }
    }
}
