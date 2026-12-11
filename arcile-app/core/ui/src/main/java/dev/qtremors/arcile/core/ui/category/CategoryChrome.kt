package dev.qtremors.arcile.core.ui.category

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.FlipToBack
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.ui.ArcileDropdownMenu
import dev.qtremors.arcile.core.ui.ArcileDropdownMenuItem
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.SearchFiltersSheet
import dev.qtremors.arcile.core.ui.SearchTopBar
import dev.qtremors.arcile.core.ui.SplitButtonGroup
import dev.qtremors.arcile.core.ui.ToolbarAction
import dev.qtremors.arcile.core.ui.lists.ActiveFiltersRow
import dev.qtremors.arcile.core.ui.rememberArcileHaptics
import dev.qtremors.arcile.core.storage.domain.SearchFilters
import dev.qtremors.arcile.core.ui.theme.ArcileMotion

/**
 * A category-specific action shown in the shared floating overflow menu.
 *
 * Category screens own the meaning of each action. The shared shell owns only
 * presentation, selection indication, dismissal, and interaction feedback.
 */
data class CategoryMenuAction(
    val label: String,
    val icon: ImageVector,
    val selected: Boolean = false,
    val enabled: Boolean = true,
    val onClick: () -> Unit
)

/**
 * A destination shown in the shared floating category navigation bar.
 */
data class CategoryTabSpec(
    val label: String,
    val icon: ImageVector,
    val selected: Boolean,
    val onClick: () -> Unit
)

/**
 * Image-gallery-derived top chrome shared by rich file categories.
 *
 * Search state and menu actions remain feature-owned so using the shell cannot
 * couple a category to image, video, audio, or document domain behavior.
 */
@Composable
fun CategoryFloatingTopBar(
    query: String,
    searchPlaceholder: String,
    showSearchBar: Boolean,
    menuActions: List<CategoryMenuAction>,
    onSearchClick: () -> Unit,
    onCloseSearch: () -> Unit,
    onQueryChange: (String) -> Unit,
    onViewSort: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    searchFilters: SearchFilters? = null,
    onSearchFiltersChange: ((SearchFilters) -> Unit)? = null,
    showCategoryFilter: Boolean = false,
    showNowPlaying: Boolean = true
) {
    val haptics = rememberArcileHaptics()
    var showOverflow by rememberSaveable { mutableStateOf(false) }
    var showSearchFilters by rememberSaveable { mutableStateOf(false) }

    if (showSearchBar) {
        Column(
            modifier = modifier
        ) {
            SearchTopBar(
                query = query,
                onQueryChange = onQueryChange,
                onClose = {
                    haptics.selectionChanged()
                    onCloseSearch()
                },
                onFilterClick = if (searchFilters != null && onSearchFiltersChange != null) {
                    {
                        haptics.selectionChanged()
                        showSearchFilters = true
                    }
                } else null,
                placeholder = searchPlaceholder,
                filtersActive = searchFilters?.hasActiveFilters == true
            )
            if (searchFilters != null && onSearchFiltersChange != null) {
                ActiveFiltersRow(
                    filters = searchFilters,
                    onClearFilter = onSearchFiltersChange
                )
            }
        }
        if (showSearchFilters && searchFilters != null && onSearchFiltersChange != null) {
            SearchFiltersSheet(
                currentFilters = searchFilters,
                onApplyFilters = onSearchFiltersChange,
                onDismiss = { showSearchFilters = false },
                showCategoryFilter = showCategoryFilter
            )
        }
        return
    }

    Box(
        modifier = modifier
            .statusBarsPadding()
            // Same spot as the search bar it turns into: 12 dp sides, 64 dp tall.
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .height(56.dp)
    ) {
        val navigateBack = {
            haptics.selectionChanged()
            onNavigateBack()
        }
        FilledTonalIconButton(
            onClick = navigateBack,
            shapes = IconButtonDefaults.shapes(),
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.85f),
                contentColor = MaterialTheme.colorScheme.onSurface
            ),
            modifier = Modifier
                .size(48.dp)
                .align(Alignment.CenterStart)
        ) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.back),
                modifier = Modifier.size(24.dp)
            )
        }

        Box(
            modifier = Modifier
                .height(48.dp)
                .align(Alignment.CenterEnd)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (showNowPlaying) dev.qtremors.arcile.core.ui.LocalTopBarNowPlaying.current?.invoke()
                SplitButtonGroup(
                    actions = listOf(
                        ToolbarAction(
                            icon = Icons.Default.Search,
                            contentDescription = stringResource(R.string.action_search),
                            onClick = {
                                haptics.selectionChanged()
                                onSearchClick()
                            }
                        ),
                        ToolbarAction(
                            icon = Icons.AutoMirrored.Filled.Sort,
                            contentDescription = stringResource(R.string.action_sort),
                            onClick = {
                                haptics.selectionChanged()
                                onViewSort()
                            }
                        )
                    ),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.85f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    height = 48.dp,
                    minWidth = 48.dp,
                    iconSize = 24.dp
                )
                FilledTonalIconToggleButton(
                    checked = showOverflow,
                    onCheckedChange = {
                        haptics.toggleMenu()
                        showOverflow = it
                    },
                    shapes = IconButtonDefaults.toggleableShapes(),
                    colors = IconButtonDefaults.filledTonalIconToggleButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.85f),
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        Icons.Default.MoreVert,
                        contentDescription = stringResource(R.string.action_more_options),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            val overflowItems = buildList<@Composable () -> Unit> {
                menuActions.forEach { action ->
                    add {
                        ArcileDropdownMenuItem(
                            text = {
                                Text(
                                    text = action.label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = {
                                Icon(action.icon, contentDescription = null)
                            },
                            trailingIcon = if (action.selected) {
                                {
                                    Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = null
                                    )
                                }
                            } else {
                                null
                            },
                            enabled = action.enabled,
                            isSelected = action.selected,
                            onClick = {
                                showOverflow = false
                                action.onClick()
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
            ArcileDropdownMenu(
                expanded = showOverflow,
                onDismissRequest = { showOverflow = false },
                items = overflowItems
            )
        }
    }
}

/**
 * Shared selection chrome matching the gallery count/size and selection controls.
 */
@Composable
fun CategorySelectionTopBar(
    selectedCountText: String,
    selectedSizeText: String,
    onClearSelection: () -> Unit,
    onSelectAll: () -> Unit,
    onInvertSelection: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberArcileHaptics()
    BoxWithConstraints(
        modifier = modifier
            .statusBarsPadding()
            // Same spot as the search bar it turns into: 12 dp sides, 64 dp tall.
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .height(56.dp)
    ) {
        val compactText = maxWidth < 420.dp || LocalDensity.current.fontScale > 1.3f
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                tonalElevation = 6.dp,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 6.dp, end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val clearSelection = {
                        haptics.selectionChanged()
                        onClearSelection()
                    }
                    IconButton(
                        onClick = clearSelection,
                        shapes = IconButtonDefaults.shapes(),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.Start
                    ) {
                        Text(
                            text = selectedCountText,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!compactText) {
                            Text(
                                text = selectedSizeText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                tonalElevation = 6.dp,
                shadowElevation = 6.dp,
                modifier = Modifier.height(56.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    CategorySelectionIconButton(
                        icon = Icons.Default.SelectAll,
                        description = stringResource(R.string.select_all)
                    ) {
                        haptics.selectionChanged()
                        onSelectAll()
                    }
                    CategorySelectionIconButton(
                        icon = Icons.Default.FlipToBack,
                        description = stringResource(R.string.invert_selection)
                    ) {
                        haptics.selectionChanged()
                        onInvertSelection()
                    }
                }
            }
        }
    }
}

@Composable
private fun CategorySelectionIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        shapes = IconButtonDefaults.shapes(),
        modifier = Modifier.size(44.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            modifier = Modifier.size(22.dp)
        )
    }
}

/**
 * Shared gallery-style tab navigation used inside floating category bottom chrome.
 */
@Composable
fun CategoryNavigationBar(
    tabs: List<CategoryTabSpec>,
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.spacedBy(8.dp)
) {
    Row(
        modifier = modifier
            .background(
                color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.85f),
                shape = CircleShape
            )
            .padding(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = horizontalArrangement
    ) {
        tabs.forEach { tab ->
            CategoryTabItem(tab)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CategoryTabItem(tab: CategoryTabSpec) {
    val haptics = rememberArcileHaptics()
    val horizontalPadding by animateDpAsState(
        targetValue = if (tab.selected) 16.dp else 12.dp,
        label = "categoryTabPadding"
    )

    ToggleButton(
        checked = tab.selected,
        onCheckedChange = {
            if (!tab.selected) haptics.selectionChanged()
            tab.onClick()
        },
        shapes = ToggleButtonShapes(
            shape = CircleShape,
            pressedShape = ToggleButtonDefaults.pressedShape,
            checkedShape = CircleShape
        ),
        colors = ToggleButtonDefaults.colors(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        contentPadding = PaddingValues(horizontal = horizontalPadding),
        modifier = Modifier.height(44.dp)
    ) {
        Icon(
            imageVector = tab.icon,
            contentDescription = if (tab.selected) null else tab.label,
            modifier = Modifier.size(20.dp)
        )
        AnimatedVisibility(
            visible = tab.selected,
            enter = expandHorizontally() + fadeIn(),
            exit = shrinkHorizontally() + fadeOut()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    // A tab can carry an open folder's name, so long ones end in an ellipsis.
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 200.dp)
                )
            }
        }
    }
}

/**
 * Shared bottom-chrome motion and sizing.
 *
 * [supportingContent] is intentionally outside the flip surface for media-specific
 * UI such as Audio's mini player. The shell animates between normal and selection
 * content while the feature retains complete control over both payloads.
 */
@Composable
fun CategoryBottomChrome(
    visible: Boolean,
    selectionMode: Boolean,
    modifier: Modifier = Modifier,
    selectionBackProgress: Float = 0f,
    supportingContent: @Composable ColumnScope.() -> Unit = {},
    normalContent: @Composable () -> Unit,
    selectionContent: @Composable () -> Unit
) {
    val bottomOffset by animateDpAsState(
        targetValue = if (visible || selectionMode) 0.dp else 160.dp,
        animationSpec = ArcileMotion.spring(stiffness = Spring.StiffnessMediumLow),
        label = "categoryBottomOffset"
    )
    val bottomAlpha by animateFloatAsState(
        targetValue = if (visible || selectionMode) 1f else 0f,
        animationSpec = ArcileMotion.spring(stiffness = Spring.StiffnessMediumLow),
        label = "categoryBottomAlpha"
    )
    val rotationX by animateFloatAsState(
        targetValue = if (selectionMode) 180f else 0f,
        animationSpec = ArcileMotion.spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "categoryBottomFlip"
    )
    val density = LocalDensity.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 16.dp)
            .graphicsLayer {
                translationY = bottomOffset.toPx()
                alpha = bottomAlpha
            },
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.widthIn(max = 600.dp)
        ) {
            supportingContent()
            Box(
                modifier = Modifier
                    .then(if (selectionMode) Modifier.fillMaxWidth() else Modifier)
                    .graphicsLayer {
                        this.rotationX = rotationX
                        cameraDistance = 12f * density.density
                        if (selectionMode && selectionBackProgress > 0f) {
                            val scale = 1f - selectionBackProgress * 0.15f
                            scaleX = scale
                            scaleY = scale
                            alpha = 1f - selectionBackProgress
                        }
                    }
                    .animateContentSize(),
                contentAlignment = Alignment.Center
            ) {
                if (rotationX <= 90f) {
                    normalContent()
                } else {
                    // Same pill as the tab bar it replaces, so actions stay readable over selected rows.
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer { this.rotationX = 180f }
                            .background(
                                color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.85f),
                                shape = CircleShape
                            )
                            .padding(6.dp)
                    ) {
                        selectionContent()
                    }
                }
            }
        }
    }
}
