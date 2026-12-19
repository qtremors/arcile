package dev.qtremors.arcile.core.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** Round at rest, squarer when pressed or checked. Final 1.5.0 has no ToggleButtonDefaults.shapes(). */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun standaloneToggleShapes() = ToggleButtonShapes(
    shape = ToggleButtonDefaults.shape,
    pressedShape = ToggleButtonDefaults.pressedShape,
    checkedShape = ToggleButtonDefaults.checkedShape
)

/** One choice among a few, laid out freely (sort and grouping grids). Checked choices square off. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: @Composable (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    onLongClickLabel: String? = null
) {
    val haptics = rememberArcileHaptics()
    ToggleButton(
        checked = selected,
        onCheckedChange = {
            haptics.selectionChanged()
            onClick()
        },
        modifier = modifier
            .then(
                if (onLongClick != null && enabled) {
                    Modifier.longPressBeforeClick(onLongClickLabel) {
                        haptics.selectionStart()
                        onLongClick()
                    }
                } else {
                    Modifier
                }
            )
            .heightIn(min = 44.dp),
        enabled = enabled,
        shapes = standaloneToggleShapes(),
        // Checked uses the same primary fill as ExpressiveSegmentedRow; sort grids sit beside segmented rows.
        colors = ToggleButtonDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        contentPadding = PaddingValues(horizontal = 16.dp)
    ) {
        if (leadingIcon != null) {
            leadingIcon()
            Spacer(modifier = Modifier.width(8.dp))
        }
        label()
    }
}

/** A single choice among a few options in one connected row; scrolls when it does not fit. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ConnectedChoiceRow(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcons: List<ImageVector>? = null,
    scrollable: Boolean = true,
    /** Fill the width with equal buttons; never scrolls. */
    equalWidth: Boolean = false
) {
    if (options.isEmpty()) return
    val haptics = rememberArcileHaptics()
    Row(
        modifier = when {
            equalWidth -> modifier.fillMaxWidth()
            scrollable -> modifier.horizontalScroll(rememberScrollState())
            else -> modifier
        },
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEachIndexed { index, option ->
            ToggleButton(
                checked = index == selectedIndex,
                onCheckedChange = {
                    if (index != selectedIndex) {
                        haptics.selectionChanged()
                        onSelect(index)
                    }
                },
                enabled = enabled,
                shapes = when {
                    options.size == 1 -> standaloneToggleShapes()
                    index == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    index == options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                modifier = (if (equalWidth) Modifier.weight(1f) else Modifier).heightIn(min = 44.dp),
                contentPadding = PaddingValues(horizontal = 16.dp)
            ) {
                leadingIcons?.getOrNull(index)?.let { icon ->
                    Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text(option, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/**
 * A long press for a button that only takes clicks. Touches are watched before the button sees
 * them, and once the press fires the rest of that touch is consumed, so no click follows it.
 */
private fun Modifier.longPressBeforeClick(label: String?, onLongPress: () -> Unit): Modifier =
    semantics {
        onLongClick(label) {
            onLongPress()
            true
        }
    }.pointerInput(onLongPress) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val endedEarly = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                var ended = false
                while (!ended) {
                    val change = awaitPointerEvent(PointerEventPass.Initial).changes
                        .firstOrNull { it.id == down.id }
                    ended = change == null || !change.pressed ||
                        (change.position - down.position).getDistance() > viewConfiguration.touchSlop
                }
                true
            }
            if (endedEarly == null) {
                onLongPress()
                do {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    event.changes.forEach { it.consume() }
                } while (event.changes.any { it.pressed })
            }
        }
    }
