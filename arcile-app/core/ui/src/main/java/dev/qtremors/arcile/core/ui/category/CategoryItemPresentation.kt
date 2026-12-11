package dev.qtremors.arcile.core.ui.category

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.ui.theme.ExpressiveShapes
import dev.qtremors.arcile.core.ui.theme.ArcileMotion
import dev.qtremors.arcile.core.ui.theme.ArcileSurfaces
import dev.qtremors.arcile.core.ui.theme.arcileCombinedClickable

data class CategoryItemInfo(
    val title: String,
    val detailLines: List<String> = emptyList()
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CategoryListItem(
    info: CategoryItemInfo,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    zoom: Float = 1f,
    preview: @Composable BoxScope.() -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 0.98f else 1f,
        animationSpec = ArcileMotion.spatialSpring(),
        label = "categoryListItemScale"
    )
    val itemShape = if (selected || highlighted) MaterialTheme.shapes.large else MaterialTheme.shapes.extraLarge
    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer(scaleX = scale, scaleY = scale)
            .clip(itemShape)
            .combinedClickable(
                hapticFeedbackEnabled = false,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .background(
                when {
                    selected -> MaterialTheme.colorScheme.primaryContainer
                    highlighted -> MaterialTheme.colorScheme.secondaryContainer
                    else -> Color.Transparent
                }
            )
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size((48f * zoom).dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
            content = preview
        )
        Spacer(Modifier.width(16.dp))
        CategoryItemText(
            info = info,
            emphasized = selected || highlighted,
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Icon(
                Icons.Default.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(start = 8.dp)
                    .size(24.dp)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CategoryGridItem(
    info: CategoryItemInfo,
    selected: Boolean,
    showInfo: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    previewAspectRatio: Float = 1f,
    previewBackground: Boolean = true,
    preview: @Composable BoxScope.() -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 0.92f else 1f,
        animationSpec = ArcileMotion.spatialSpring(),
        label = "categoryGridItemScale"
    )
    val shape = ExpressiveShapes.medium
    val itemModifier = modifier
        .fillMaxWidth()
        .graphicsLayer(scaleX = scale, scaleY = scale)
        .clip(shape)
        .combinedClickable(
                hapticFeedbackEnabled = false,
                onClick = onClick,
                onLongClick = onLongClick
            )
    if (showInfo) {
        Surface(
            shape = shape,
            color = when {
                selected -> MaterialTheme.colorScheme.primaryContainer
                highlighted -> MaterialTheme.colorScheme.secondaryContainer
                else -> MaterialTheme.colorScheme.surfaceContainer
            },
            modifier = itemModifier
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                CategoryGridPreview(
                    selected = selected,
                    aspectRatio = previewAspectRatio,
                    drawBackground = previewBackground,
                    preview = preview
                )
                CategoryItemText(
                    info = info,
                    emphasized = selected || highlighted,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                )
            }
        }
    } else {
        Box(
            modifier = itemModifier.aspectRatio(previewAspectRatio),
            contentAlignment = Alignment.Center
        ) {
            preview()
            CategorySelectionOverlay(selected)
        }
    }
}

@Composable
private fun CategoryGridPreview(
    selected: Boolean,
    aspectRatio: Float,
    drawBackground: Boolean,
    preview: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .then(
                if (drawBackground) {
                    Modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest)
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        preview()
        CategorySelectionOverlay(selected)
    }
}

@Composable
private fun BoxScope.CategorySelectionOverlay(selected: Boolean) {
    if (selected) {
        Box(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
        )
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .size(24.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CategoryFolderGridItem(
    info: CategoryItemInfo,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    preview: @Composable BoxScope.() -> Unit
) {
    val shape = ExpressiveShapes.large
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = shape,
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .arcileCombinedClickable(onLongClick = onLongClick, onClick = onClick)
    ) {
        Column(Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                    .background(ArcileSurfaces.placeholder),
                contentAlignment = Alignment.Center,
                content = preview
            )
            CategoryItemText(
                info = info,
                emphasized = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
            )
        }
    }
}

@Composable
fun CategorySectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    /** 16 dp for edge-to-edge lists; 0 inside a grid that already pads its sides, so the pill lines up with the tiles. */
    horizontalPadding: Dp = 16.dp
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding, vertical = 8.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
            )
        }
    }
}

@Composable
private fun CategoryItemText(
    info: CategoryItemInfo,
    emphasized: Boolean,
    modifier: Modifier = Modifier
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = info.title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (emphasized) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            // A fixed width: laid out at its measured width, a right-to-left name ending in ".txt"
            // came out narrower than the text and was cut to "name.t…" with room to spare.
            modifier = Modifier.fillMaxWidth()
        )
        info.detailLines.filter(String::isNotBlank).forEach { line ->
            Text(
                text = line,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
