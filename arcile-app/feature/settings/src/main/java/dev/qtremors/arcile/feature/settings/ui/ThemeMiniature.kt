package dev.qtremors.arcile.feature.settings.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.ui.theme.CategoryColors

/**
 * Arcile's Home in a theme's colors: the storage card with its category bar, the category
 * circles, Quick Access chips and the floating button. Sized from its own width, so the same
 * drawing serves the gallery tiles and the larger preview.
 */
@Composable
internal fun ThemeMiniature(
    scheme: ColorScheme,
    categories: CategoryColors,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .clip(shape)
            .background(scheme.surface)
            .border(1.dp, scheme.outlineVariant, shape)
    ) {
        val unit = maxWidth / 20
        Column(
            modifier = Modifier.fillMaxSize().padding(unit),
            verticalArrangement = Arrangement.spacedBy(unit * 0.9f)
        ) {
            TopBar(scheme, unit)
            StorageCard(scheme, categories, unit)
            CategoryCircles(categories, unit, perRow = 3)
            Row(horizontalArrangement = Arrangement.spacedBy(unit * 0.6f)) {
                Chip(scheme, unit, Modifier.weight(1f))
                Chip(scheme, unit, Modifier.weight(1f))
            }
            // Recent files fill the rest, cut off by the screen's edge like a list that scrolls.
            Column(verticalArrangement = Arrangement.spacedBy(unit * 0.3f)) {
                listOf(categories.images, categories.docs, categories.audio).forEachIndexed { index, color ->
                    FileRow(scheme, color, unit * 0.8f, first = index == 0, last = index == 2)
                }
            }
        }
        Fab(scheme, unit * 1.1f, Modifier.align(Alignment.BottomEnd).padding(unit))
    }
}

/** The wide preview: Home on the left, a list of recent files on the right. */
@Composable
internal fun ThemePreviewMiniature(
    scheme: ColorScheme,
    categories: CategoryColors,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .clip(shape)
            .background(scheme.surface)
            .border(1.dp, scheme.outlineVariant, shape)
    ) {
        val unit = maxWidth / 40
        Row(
            modifier = Modifier.fillMaxSize().padding(unit * 1.4f),
            horizontalArrangement = Arrangement.spacedBy(unit * 1.4f)
        ) {
            Column(
                modifier = Modifier.weight(1.15f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(unit * 1.1f)
            ) {
                TopBar(scheme, unit)
                StorageCard(scheme, categories, unit)
                CategoryCircles(categories, unit, perRow = 6)
                Row(horizontalArrangement = Arrangement.spacedBy(unit * 0.8f)) {
                    repeat(3) { Chip(scheme, unit, Modifier.weight(1f)) }
                }
            }
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                Column(verticalArrangement = Arrangement.spacedBy(unit * 0.5f)) {
                    MiniBar(scheme.onSurfaceVariant, 0.4f, unit * 0.6f)
                    Spacer(modifier = Modifier.height(unit * 0.4f))
                    listOf(categories.images, categories.docs, categories.audio, categories.videos)
                        .forEachIndexed { index, color ->
                            FileRow(scheme, color, unit, first = index == 0, last = index == 3)
                        }
                }
                Fab(scheme, unit * 1.6f, Modifier.align(Alignment.BottomEnd))
            }
        }
    }
}

@Composable
private fun TopBar(scheme: ColorScheme, unit: Dp) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        MiniBar(scheme.onSurface, 0.45f, unit * 0.9f, Modifier.weight(1f))
        Box(
            modifier = Modifier
                .size(unit * 1.6f)
                .clip(CircleShape)
                .background(scheme.surfaceContainerHigh)
        )
    }
}

/** The storage card, its usage bar split into category colors the way Home splits it. */
@Composable
private fun StorageCard(scheme: ColorScheme, categories: CategoryColors, unit: Dp) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(unit * 1.4f))
            .background(scheme.primaryContainer)
            .padding(unit),
        verticalArrangement = Arrangement.spacedBy(unit * 0.8f)
    ) {
        MiniBar(scheme.onPrimaryContainer, 0.55f, unit * 0.7f)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(unit * 0.7f)
                .clip(CircleShape)
                .background(scheme.surfaceContainerHighest)
        ) {
            listOf(
                categories.images to 0.2f,
                categories.videos to 0.16f,
                categories.audio to 0.12f,
                categories.docs to 0.08f,
                categories.apks to 0.06f
            ).forEach { (color, share) ->
                Box(modifier = Modifier.fillMaxHeight().weight(share).background(color))
            }
            Spacer(modifier = Modifier.weight(0.38f))
        }
    }
}

/** Category circles: a soft fill of each category color with its icon's color at the center. */
@Composable
private fun CategoryCircles(categories: CategoryColors, unit: Dp, perRow: Int) {
    val colors = listOf(categories.images, categories.videos, categories.audio, categories.docs, categories.archives, categories.apks)
    Column(verticalArrangement = Arrangement.spacedBy(unit * 0.6f)) {
        colors.chunked(perRow).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                row.forEach { color ->
                    Box(
                        modifier = Modifier
                            .size(unit * 3f)
                            .clip(CircleShape)
                            .background(color.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(modifier = Modifier.size(unit * 1.2f).clip(RoundedCornerShape(unit * 0.3f)).background(color))
                    }
                }
            }
        }
    }
}

@Composable
private fun Chip(scheme: ColorScheme, unit: Dp, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .height(unit * 2.2f)
            .clip(CircleShape)
            .background(scheme.surfaceContainer)
            .padding(horizontal = unit * 0.6f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(unit * 0.4f)
    ) {
        Box(modifier = Modifier.size(unit * 0.8f).clip(CircleShape).background(scheme.primary))
        MiniBar(scheme.onSurfaceVariant, 0.8f, unit * 0.4f)
    }
}

@Composable
private fun FileRow(scheme: ColorScheme, color: Color, unit: Dp, first: Boolean, last: Boolean) {
    val big = unit * 1.2f
    val small = unit * 0.35f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(
                RoundedCornerShape(
                    topStart = if (first) big else small, topEnd = if (first) big else small,
                    bottomStart = if (last) big else small, bottomEnd = if (last) big else small
                )
            )
            .background(scheme.surfaceContainer)
            .padding(unit * 0.8f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(unit * 0.8f)
    ) {
        Box(
            modifier = Modifier.size(unit * 2.2f).clip(CircleShape).background(color.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center
        ) {
            Box(modifier = Modifier.size(unit).clip(RoundedCornerShape(unit * 0.25f)).background(color))
        }
        Column(verticalArrangement = Arrangement.spacedBy(unit * 0.4f)) {
            MiniBar(scheme.onSurface, 0.75f, unit * 0.55f)
            MiniBar(scheme.onSurfaceVariant, 0.45f, unit * 0.45f)
        }
    }
}

@Composable
private fun Fab(scheme: ColorScheme, size: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(size * 2f)
            .clip(RoundedCornerShape(size * 0.6f))
            .background(scheme.primary),
        contentAlignment = Alignment.Center
    ) {
        Box(modifier = Modifier.size(size * 0.7f).clip(CircleShape).background(scheme.onPrimary))
    }
}

@Composable
private fun MiniBar(color: Color, widthFraction: Float, height: Dp, modifier: Modifier = Modifier) {
    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth(widthFraction)
                .height(height)
                .clip(CircleShape)
                .background(color)
        )
    }
}
