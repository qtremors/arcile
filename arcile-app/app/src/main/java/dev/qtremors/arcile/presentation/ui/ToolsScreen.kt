package dev.qtremors.arcile.presentation.ui

import dev.qtremors.arcile.core.ui.ExpressiveSwitch
import dev.qtremors.arcile.core.ui.arcileTopAppBarNestedScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.ui.ArcileScreenScaffold
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.reorder.ReorderControls
import dev.qtremors.arcile.core.ui.theme.expressiveSegmentedShapes
import dev.qtremors.arcile.core.ui.theme.spacing
import dev.qtremors.arcile.core.ui.withTapHaptic
import dev.qtremors.arcile.core.ui.utilities.ArcileUtilityCatalog
import dev.qtremors.arcile.core.ui.utilities.UtilityAction
import dev.qtremors.arcile.core.ui.utilities.UtilityDefinition
import dev.qtremors.arcile.core.ui.ReadableLazyColumn

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ToolsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToCleaner: () -> Unit,
    onNavigateToTrash: () -> Unit,
    onNavigateToActivity: () -> Unit,
    onNavigateToOnlyFiles: () -> Unit,
    homeUtilityIds: List<String>?,
    onUtilityHomeVisibilityChange: (String, Boolean) -> Unit,
    onMoveUtility: (String, Int) -> Unit
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val loaded = homeUtilityIds != null
    val shownIds = homeUtilityIds.orEmpty()
    val selectedDefinitions = shownIds.mapNotNull { id ->
        ArcileUtilityCatalog.firstOrNull { it.id == id }
    }
    val displayed = if (loaded) {
        selectedDefinitions + ArcileUtilityCatalog.filterNot { it.id in shownIds }
    } else {
        emptyList()
    }
    fun open(definition: UtilityDefinition) = when (definition.action) {
        UtilityAction.Cleaner -> onNavigateToCleaner()
        UtilityAction.Trash -> onNavigateToTrash()
        UtilityAction.Activity -> onNavigateToActivity()
        UtilityAction.OnlyFiles -> onNavigateToOnlyFiles()
    }

    ArcileScreenScaffold(
        modifier = Modifier.arcileTopAppBarNestedScroll(scrollBehavior),
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text(stringResource(R.string.tools_title), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                scrollBehavior = dev.qtremors.arcile.core.ui.arcileTopAppBarScrollBehavior(scrollBehavior),
                navigationIcon = {
                    IconButton(onClick = onNavigateBack, shapes = IconButtonDefaults.shapes()) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                    }
                }
            )
        }
    ) { padding ->
        ReadableLazyColumn(
            modifier = Modifier.padding(top = padding.calculateTopPadding()),
            minHorizontalPadding = MaterialTheme.spacing.screenGutter,
            topPadding = MaterialTheme.spacing.small,
            bottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
                MaterialTheme.spacing.screenGutter,
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
        ) {
            item {
                Text(
                    stringResource(R.string.tools_home_description),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp, bottom = 12.dp)
                )
            }
            itemsIndexed(displayed, key = { _, definition -> definition.id }) { index, definition ->
                val homeIndex = shownIds.indexOf(definition.id)
                val shown = homeIndex >= 0
                SegmentedListItem(
                    onClick = withTapHaptic { open(definition) },
                    shapes = expressiveSegmentedShapes(index, displayed.size),
                    // Neutral rows like Manage Quick Access; the badge and switch carry the state.
                    colors = ListItemDefaults.segmentedColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem(),
                    leadingContent = {
                        Surface(
                            shape = CircleShape,
                            color = if (shown) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Icon(
                                definition.icon,
                                contentDescription = null,
                                modifier = Modifier.padding(10.dp).size(24.dp),
                                tint = if (shown) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    },
                    supportingContent = {
                        Text(
                            stringResource(if (shown) R.string.tools_visible_on_home else R.string.tools_hidden_from_home)
                        )
                    },
                    trailingContent = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (shown) {
                                ReorderControls(
                                    itemLabel = stringResource(definition.nameRes),
                                    position = homeIndex,
                                    itemCount = shownIds.size,
                                    onMoveUp = { onMoveUtility(definition.id, -1) },
                                    onMoveDown = { onMoveUtility(definition.id, 1) }
                                )
                            }
                            ExpressiveSwitch(
                                checked = shown,
                                onCheckedChange = { onUtilityHomeVisibilityChange(definition.id, it) }
                            )
                        }
                    }
                ) {
                    Text(stringResource(definition.nameRes))
                }
            }
        }
    }
}
