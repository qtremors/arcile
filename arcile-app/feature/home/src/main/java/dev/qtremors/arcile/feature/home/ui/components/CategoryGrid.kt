package dev.qtremors.arcile.feature.home.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import dev.qtremors.arcile.core.storage.domain.CategoryStorage
import dev.qtremors.arcile.core.ui.theme.LocalCategoryColors
import dev.qtremors.arcile.core.ui.theme.ArcileMotion
import dev.qtremors.arcile.core.presentation.formatFileSize
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.withTapHaptic
import androidx.compose.ui.graphics.compositeOver

@Composable
internal fun CategoryGrid(
    categoryStorages: List<CategoryStorage>,
    reserveSizeLine: Boolean = false,
    onCategoryClick: (String) -> Unit
) {
    data class CategoryDisplay(
        val id: String,
        val label: String,
        val icon: ImageVector,
        val color: Color,
        val sizeBytes: Long
    )

    val catColors = LocalCategoryColors.current

    val categories = listOf(
        CategoryDisplay("Images", stringResource(R.string.category_images), Icons.Outlined.Image, catColors.images, categoryStorages.find { it.name == "Images" }?.sizeBytes ?: 0),
        CategoryDisplay("Videos", stringResource(R.string.category_videos), Icons.Outlined.VideoFile, catColors.videos, categoryStorages.find { it.name == "Videos" }?.sizeBytes ?: 0),
        CategoryDisplay("Audio", stringResource(R.string.category_audio), Icons.Outlined.AudioFile, catColors.audio, categoryStorages.find { it.name == "Audio" }?.sizeBytes ?: 0),
        CategoryDisplay("Docs", stringResource(R.string.category_docs), Icons.Outlined.Description, catColors.docs, categoryStorages.find { it.name == "Docs" }?.sizeBytes ?: 0),
        CategoryDisplay("Archives", stringResource(R.string.category_archives), Icons.Outlined.FolderZip, catColors.archives, categoryStorages.find { it.name == "Archives" }?.sizeBytes ?: 0),
        CategoryDisplay("APKs", stringResource(R.string.category_apks), Icons.Outlined.Android, catColors.apks, categoryStorages.find { it.name == "APKs" }?.sizeBytes ?: 0),
    )
    // Padding, icon and gaps are fixed; the name and size lines follow the font size, so large
    // text grows the rows instead of cutting the size line off.
    val typography = MaterialTheme.typography
    val rowHeight = with(LocalDensity.current) {
        88.dp + typography.labelMedium.lineHeight.toDp() + typography.labelSmall.lineHeight.toDp()
    }
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .height(rowHeight * 2)
    ) {
        val columnWidth = maxWidth / 3

        // Biggest first, like the storage bar. The sort is stable, so while sizes load (all zero)
        // and on ties the tiles keep their usual order. Each tile is composed in that fixed order
        // and springs to its ranked place, so a tile slides when sizes change instead of jumping.
        val ranked = categories.sortedByDescending { it.sizeBytes }
        categories.forEach { cat ->
            val index = ranked.indexOf(cat)
            val xOffset by animateDpAsState(
                targetValue = columnWidth * (index % 3),
                animationSpec = ArcileMotion.rememberSpatialSpring(),
                label = "${cat.id}_xOffset"
            )
            val yOffset by animateDpAsState(
                targetValue = rowHeight * (index / 3),
                animationSpec = ArcileMotion.rememberSpatialSpring(),
                label = "${cat.id}_yOffset"
            )

            Box(
                modifier = Modifier
                    .width(columnWidth)
                    .height(rowHeight)
                    .offset { IntOffset(xOffset.roundToPx(), yOffset.roundToPx()) }
            ) {
                CategoryItem(
                    name = cat.label,
                    icon = cat.icon,
                    color = cat.color,
                    sizeBytes = cat.sizeBytes,
                    sizeKnown = categoryStorages.any { it.name == cat.id },
                    reserveSizeLine = reserveSizeLine,
                    modifier = Modifier.fillMaxSize(),
                    onClick = { onCategoryClick(cat.id) }
                )
            }
        }
    }
}

@Composable
internal fun CategoryItem(
    name: String,
    icon: ImageVector,
    color: Color,
    sizeBytes: Long,
    modifier: Modifier = Modifier,
    reserveSizeLine: Boolean = false,
    sizeKnown: Boolean = sizeBytes > 0L,
    onClick: () -> Unit = {}
) {
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    
    // The icon squircles in on press, the same shape morph expressive buttons use.
    val iconCorner by animateDpAsState(
        targetValue = if (isPressed) 16.dp else 28.dp,
        animationSpec = ArcileMotion.rememberPressSpring(),
        label = "categoryCorner"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(MaterialTheme.shapes.extraLarge)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.foundation.LocalIndication.current,
                role = Role.Button,
                onClick = withTapHaptic(onClick)
            )
            .padding(8.dp)
    ) {
        // Each category's circle takes its own color, so the grid no longer shares one gray with
        // the toolbar buttons, Quick Access and menus.
        Surface(
            shape = RoundedCornerShape(iconCorner),
            color = color.copy(alpha = CATEGORY_CIRCLE_ALPHA).compositeOver(MaterialTheme.colorScheme.surface),
            modifier = Modifier.size(64.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = name,
                modifier = Modifier.padding(16.dp),
                tint = color
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = name,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        
        val hasSize = sizeKnown
        
        // One size line in sp, so the reserved space grows with the font instead of cutting the text off.
        val sizeLineHeight = with(LocalDensity.current) { MaterialTheme.typography.labelSmall.lineHeight.toDp() }
        Box(
            modifier = Modifier
                .height(sizeLineHeight)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            if (hasSize || reserveSizeLine) {
                Text(
                    text = if (hasSize) formatFileSize(androidx.compose.ui.platform.LocalContext.current, sizeBytes) else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                
                if (!hasSize) {
                    Box(
                        modifier = Modifier
                            .width(48.dp)
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.08f))
                    )
                }
            }
        }
    }
}

private const val CATEGORY_CIRCLE_ALPHA = 0.16f

/** The translated label for a storage category id ("Images", "Docs", ...). */
@Composable
internal fun categoryLabel(id: String): String = when (id) {
    "Images" -> stringResource(R.string.category_images)
    "Videos" -> stringResource(R.string.category_videos)
    "Audio" -> stringResource(R.string.category_audio)
    "Docs" -> stringResource(R.string.category_docs)
    "Archives" -> stringResource(R.string.category_archives)
    "APKs" -> stringResource(R.string.category_apks)
    else -> id
}
