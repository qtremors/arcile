package dev.qtremors.arcile.core.ui.settings

import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.ui.ArcileModalSheet
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.TextButtonLabelInset
import dev.qtremors.arcile.core.ui.theme.AccentColor
import dev.qtremors.arcile.core.ui.theme.ArcileMotion
import dev.qtremors.arcile.core.ui.theme.DefaultCustomAccentHex
import dev.qtremors.arcile.core.ui.theme.ExpressiveShapes
import dev.qtremors.arcile.core.ui.theme.arcileCombinedClickable
import dev.qtremors.arcile.core.ui.theme.buildMonochromeScheme
import dev.qtremors.arcile.core.ui.theme.buildScheme
import dev.qtremors.arcile.core.ui.theme.parseHexColorOrNull
import dev.qtremors.arcile.core.ui.theme.readableOn
import dev.qtremors.arcile.core.ui.theme.sheet

// ============================================================================
// EXPRESSIVE BOTTOM SHEET PICKER
// ============================================================================

/**
 * Material Design 3 Expressive Bottom Sheet for selecting accent colors.
 * Compact, lightweight, and easily dismissible by drag handle or downward swipe.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccentColorPickerSheet(
    currentAccent: AccentColor?,
    onAccentSelected: (AccentColor) -> Unit,
    onDismiss: () -> Unit,
    /** Shows a Custom choice that hands over to [CustomAccentSheet]. */
    onCustomRequested: (() -> Unit)? = null
) {
    val sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden)

    ArcileModalSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { BottomSheetDefaults.DragHandle() },
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = ExpressiveShapes.sheet
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Sheet Header Row with Title and Close Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.select_accent_color),
                    style = MaterialTheme.typography.titleLarge
                )
                TextButton(
                    onClick = onDismiss,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.offset(x = TextButtonLabelInset)
                ) {
                    Text(stringResource(R.string.done), style = MaterialTheme.typography.labelLarge)
                }
            }

            // Compact Live Component & Tonal Palette Preview Card
            LiveAccentPreviewCard(
                accent = currentAccent ?: AccentColor.DYNAMIC,
                currentAccent = currentAccent
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Special System Options (Dynamic Material You & Monochrome)
            Text(
                text = stringResource(R.string.accent_system_themes),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SpecialAccentItem(
                    title = stringResource(R.string.accent_dynamic),
                    subtitle = stringResource(R.string.accent_dynamic_description),
                    icon = Icons.Default.ColorLens,
                    isSelected = currentAccent == AccentColor.DYNAMIC,
                    onClick = { onAccentSelected(AccentColor.DYNAMIC) },
                    modifier = Modifier.weight(1f)
                )
                SpecialAccentItem(
                    title = stringResource(R.string.accent_monochrome),
                    subtitle = stringResource(R.string.accent_monochrome_description),
                    icon = Icons.Default.Contrast,
                    isSelected = currentAccent == AccentColor.MONOCHROME,
                    onClick = { onAccentSelected(AccentColor.MONOCHROME) },
                    modifier = Modifier.weight(1f)
                )
            }
            if (onCustomRequested != null) {
                Spacer(modifier = Modifier.height(10.dp))
                SpecialAccentItem(
                    title = stringResource(R.string.accent_custom),
                    subtitle = stringResource(R.string.accent_custom_description),
                    icon = Icons.Default.Colorize,
                    isSelected = currentAccent == AccentColor.CUSTOM,
                    onClick = onCustomRequested,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            Spacer(modifier = Modifier.height(12.dp))

            // Categorized Accent Color Swatches
            AccentCategorySection(
                title = stringResource(R.string.accent_palette_warm),
                colors = listOf(
                    AccentColor.RED, AccentColor.PINK, AccentColor.DEEP_ORANGE,
                    AccentColor.ORANGE, AccentColor.AMBER, AccentColor.YELLOW
                ),
                currentAccent = currentAccent,
                onSelect = onAccentSelected
            )

            Spacer(modifier = Modifier.height(10.dp))

            AccentCategorySection(
                title = stringResource(R.string.accent_palette_cool_vibrant),
                colors = listOf(
                    AccentColor.BLUE, AccentColor.LIGHT_BLUE, AccentColor.CYAN,
                    AccentColor.INDIGO, AccentColor.PURPLE, AccentColor.DEEP_PURPLE
                ),
                currentAccent = currentAccent,
                onSelect = onAccentSelected
            )

            Spacer(modifier = Modifier.height(10.dp))

            AccentCategorySection(
                title = stringResource(R.string.accent_palette_nature_fresh),
                colors = listOf(
                    AccentColor.TEAL, AccentColor.GREEN, AccentColor.LIGHT_GREEN, AccentColor.LIME
                ),
                currentAccent = currentAccent,
                onSelect = onAccentSelected
            )

            Spacer(modifier = Modifier.height(10.dp))

            AccentCategorySection(
                title = stringResource(R.string.accent_palette_earth_neutral),
                colors = listOf(
                    AccentColor.BROWN, AccentColor.BLUE_GREY, AccentColor.GREY, AccentColor.BLACK
                ),
                currentAccent = currentAccent,
                onSelect = onAccentSelected
            )
        }
    }
}

// ============================================================================
// LIVE COMPONENT PREVIEW CARD
// ============================================================================

/**
 * Expressive preview card demonstrating live theme accent rendering on Arcile's actual UI components.
 */
@Composable
fun LiveAccentPreviewCard(
    accent: AccentColor,
    currentAccent: AccentColor?,
    modifier: Modifier = Modifier
) {
    val scheme = resolvePreviewColorScheme(accent = accent, currentAccent = currentAccent)

    val primary by animateColorAsState(scheme.primary, ArcileMotion.spring(stiffness = 300f), label = "prevPrimary")
    val onPrimary by animateColorAsState(scheme.onPrimary, ArcileMotion.spring(stiffness = 300f), label = "prevOnPrimary")
    val primaryContainer by animateColorAsState(scheme.primaryContainer, ArcileMotion.spring(stiffness = 300f), label = "prevPrimaryContainer")
    val onPrimaryContainer by animateColorAsState(scheme.onPrimaryContainer, ArcileMotion.spring(stiffness = 300f), label = "prevOnPrimaryContainer")
    val secondaryContainer by animateColorAsState(scheme.secondaryContainer, ArcileMotion.spring(stiffness = 300f), label = "prevSecondaryContainer")
    val surfaceContainer by animateColorAsState(scheme.surfaceContainer, ArcileMotion.spring(stiffness = 300f), label = "prevSurfaceContainer")
    val surfaceContainerHigh by animateColorAsState(scheme.surfaceContainerHigh, ArcileMotion.spring(stiffness = 300f), label = "prevSurfaceContainerHigh")
    val onSurface by animateColorAsState(scheme.onSurface, ArcileMotion.spring(stiffness = 300f), label = "prevOnSurface")
    val onSurfaceVariant by animateColorAsState(scheme.onSurfaceVariant, ArcileMotion.spring(stiffness = 300f), label = "prevOnSurfaceVariant")

    Card(
        shape = ExpressiveShapes.medium,
        colors = CardDefaults.cardColors(containerColor = surfaceContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            // Compact Header + Accent Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = onPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.accent_preview_interface),
                        style = MaterialTheme.typography.titleSmall,
                        color = onSurface
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = primaryContainer
                ) {
                    Text(
                        text = stringResource(accentLabelRes(accent)),
                        style = MaterialTheme.typography.labelSmall,
                        color = onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Mini Segmented List Item Preview
            Surface(
                shape = ExpressiveShapes.small,
                color = surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Star,
                                contentDescription = null,
                                tint = onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.accent_preview_list_controls),
                            style = MaterialTheme.typography.labelMedium,
                            color = onSurface
                        )
                    }

                    // Active Switch / Action Pill Sample
                    Surface(
                        shape = CircleShape,
                        color = primary
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                tint = onPrimary,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Associated Tonal Scheme Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(CircleShape),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Box(modifier = Modifier.weight(1f).fillMaxHeight().background(primary))
                Box(modifier = Modifier.weight(1f).fillMaxHeight().background(primaryContainer))
                Box(modifier = Modifier.weight(1f).fillMaxHeight().background(secondaryContainer))
                Box(modifier = Modifier.weight(1f).fillMaxHeight().background(surfaceContainerHigh))
            }
        }
    }
}

// ============================================================================
// ACCENT CATEGORY & SWATCH COMPONENTS
// ============================================================================

/**
 * Grouped category section of color swatches.
 */
@Composable
private fun AccentCategorySection(
    title: String,
    colors: List<AccentColor>,
    currentAccent: AccentColor?,
    onSelect: (AccentColor) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            colors.forEach { accent ->
                ExpressiveColorSwatch(
                    accent = accent,
                    isSelected = currentAccent == accent,
                    onSelect = { onSelect(accent) },
                    modifier = Modifier.weight(1f)
                )
            }
            // Shorter palettes keep six columns, so every swatch is the same size.
            repeat((6 - colors.size).coerceAtLeast(0)) { Spacer(modifier = Modifier.weight(1f)) }
        }
    }
}

/**
 * Expressive color swatch item with morphing shape, adaptive ring border, and spring animations.
 */
@Composable
fun ExpressiveColorSwatch(
    accent: AccentColor,
    isSelected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val displayColor = accent.color ?: Color.Gray
    val accentLabel = stringResource(accentLabelRes(accent))
    val isDark = isSystemInDarkTheme()

    // Expressive morphing corner radius animation (Circle -> Rounded Squircle)
    val cornerRadius by animateDpAsState(
        targetValue = if (isSelected) 14.dp else 24.dp,
        animationSpec = ArcileMotion.spring(dampingRatio = 0.7f, stiffness = 400f),
        label = "swatchCornerRadius"
    )

    // Animated scale on selection
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.08f else 1f,
        animationSpec = ArcileMotion.spring(dampingRatio = 0.7f, stiffness = 400f),
        label = "swatchScale"
    )

    // Dynamic border color tailored to theme & luminance without harsh white rings
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) {
            if (isDark) {
                if (displayColor.luminance() > 0.6f) Color.Black.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.4f)
            } else {
                if (displayColor.luminance() > 0.6f) Color.Black.copy(alpha = 0.6f) else displayColor
            }
        } else {
            displayColor.copy(alpha = 0.2f)
        },
        animationSpec = ArcileMotion.spring(stiffness = 300f),
        label = "swatchBorder"
    )

    val shape = RoundedCornerShape(cornerRadius)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .aspectRatio(1f)
            .scale(scale)
            .clip(shape)
            .background(displayColor)
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = borderColor,
                shape = shape
            )
            .arcileCombinedClickable(onClick = onSelect)
            .semantics {
                contentDescription = accentLabel
                selected = isSelected
            }
    ) {
        androidx.compose.animation.AnimatedVisibility(
            visible = isSelected,
            enter = scaleIn(ArcileMotion.spring(dampingRatio = 0.6f, stiffness = 500f)) + fadeIn(),
            exit = scaleOut() + fadeOut()
        ) {
            val iconTint = if (displayColor.luminance() > 0.5f) Color.Black else Color.White
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (displayColor.luminance() > 0.6f) Color.Black.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

/**
 * Expressive card item for system-wide accents (Dynamic Material You & Monochrome).
 */
@Composable
fun SpecialAccentItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedBg by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        animationSpec = ArcileMotion.spring(stiffness = 300f),
        label = "specialBg"
    )

    val haptics = dev.qtremors.arcile.core.ui.rememberArcileHaptics()
    Surface(
        selected = isSelected,
        onClick = {
            if (!isSelected) haptics.selectionChanged()
            onClick()
        },
        shape = ExpressiveShapes.medium,
        color = animatedBg,
        border = if (!isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)) else null,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}
