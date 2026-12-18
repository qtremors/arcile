package dev.qtremors.arcile.core.ui

import android.provider.Settings
import dev.qtremors.arcile.core.ui.theme.LocalReducedMotionEnabled
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FolderOff
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.ui.R
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import dev.qtremors.arcile.core.ui.theme.ArcileMotion

enum class EmptyStateVariant {
    Generic,
    Folder,
    Search,
    Trash,
    StorageAccess,
    Archive,
    Recent
}

/**
 * A minimal, context-aware empty state component for file-manager surfaces.
 */
@Composable
fun EmptyState(
    modifier: Modifier = Modifier,
    variant: EmptyStateVariant = EmptyStateVariant.Generic,
    icon: ImageVector? = null,
    title: String? = null,
    description: String? = null,
    action: (@Composable () -> Unit)? = null,
    /** Side inset of the card; pass the page gutter when the state sits inside a padded section. */
    horizontalPadding: Dp = 24.dp
) {
    val reduceMotion = LocalReducedMotionEnabled.current
    val visuals = emptyStateVisuals(variant)
    val resolvedTitle = title ?: emptyStateTitle(variant)
    val resolvedDescription = description ?: emptyStateDescription(variant)

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val titleBrush = remember(primaryColor, secondaryColor, tertiaryColor) {
        Brush.linearGradient(
            colors = listOf(primaryColor, secondaryColor, tertiaryColor)
        )
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.45f),
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
            )
        ) {
            // The drifting color sits inside the card, which clips it to its corners; out on the
            // page it spilled past the edges and stopped half under the card.
            Box {
                EmptyStateBlobs(modifier = Modifier.matchParentSize())
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    if (reduceMotion) {
                        EmptyStateIcon(icon ?: visuals.icon, visuals.shape, visuals.containerColor, visuals.iconTint)
                    } else {
                        AnimatedVisibility(visible = true, enter = fadeIn(ArcileMotion.tween(durationMillis = 180))) {
                            EmptyStateIcon(icon ?: visuals.icon, visuals.shape, visuals.containerColor, visuals.iconTint)
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Text(
                        text = resolvedTitle,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            brush = titleBrush
                        ),
                        textAlign = TextAlign.Center
                    )

                    if (resolvedDescription != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = resolvedDescription,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }

                    if (action != null) {
                        Spacer(modifier = Modifier.height(24.dp))
                        action()
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyStateIcon(
    icon: ImageVector,
    shape: Shape,
    containerColor: Color,
    iconTint: Color
) {
    val reduceMotion = LocalReducedMotionEnabled.current
    val scale = remember { Animatable(1f) }
    val rotation = remember { Animatable(0f) }

    // Breathes and turns slowly for as long as the background blobs drift, then eases back to
    // rest so an empty screen left open stops drawing every frame.
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            scale.snapTo(1f)
            rotation.snapTo(0f)
            return@LaunchedEffect
        }
        withTimeoutOrNull(EMPTY_ICON_ACTIVE_MILLIS) {
            coroutineScope {
                launch {
                    scale.snapTo(0.96f)
                    scale.animateTo(1.04f, infiniteRepeatable(tween(3000, easing = FastOutSlowInEasing), RepeatMode.Reverse))
                }
                launch {
                    rotation.animateTo(360f, infiniteRepeatable(tween(20_000, easing = LinearEasing), RepeatMode.Restart))
                }
            }
        }
        coroutineScope {
            launch { scale.animateTo(1f, ArcileMotion.tween(EMPTY_ICON_SETTLE_MILLIS)) }
            launch {
                val target = if (rotation.value % 360f > 180f) 360f else 0f
                rotation.animateTo(target, ArcileMotion.tween(EMPTY_ICON_SETTLE_MILLIS))
            }
        }
    }

    val colors = MaterialTheme.colorScheme
    val primColor = colors.primary
    val secColor = colors.secondary
    val tertColor = colors.tertiary
    val borderBrush = remember(primColor, secColor, tertColor) {
        Brush.sweepGradient(
            colors = listOf(
                primColor.copy(alpha = 0.7f),
                secColor.copy(alpha = 0.2f),
                tertColor.copy(alpha = 0.7f),
                primColor.copy(alpha = 0.7f)
            )
        )
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(96.dp)
            .graphicsLayer {
                // Read in the draw phase so the breathing never recomposes the icon.
                scaleX = scale.value
                scaleY = scale.value
            }
    ) {
        // Only the shape turns; the icon stays upright.
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer { rotationZ = rotation.value }
                .background(containerColor.copy(alpha = 0.25f), shape)
                .border(1.5.dp, borderBrush, shape)
        )
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(38.dp),
            tint = iconTint
        )
    }
}

private data class EmptyStateVisuals(
    val icon: ImageVector,
    val shape: Shape,
    val containerColor: Color,
    val iconTint: Color
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun emptyStateVisuals(variant: EmptyStateVariant): EmptyStateVisuals {
    val colors = MaterialTheme.colorScheme
    val quietContainer = colors.surfaceContainerHighest
    val quietTint = colors.onSurfaceVariant
    return when (variant) {
        EmptyStateVariant.Generic -> EmptyStateVisuals(Icons.Default.FolderOff, MaterialShapes.Cookie9Sided.toShape(), quietContainer, quietTint)
        EmptyStateVariant.Folder -> EmptyStateVisuals(Icons.Default.FolderOff, MaterialShapes.Cookie9Sided.toShape(), quietContainer, colors.primary)
        EmptyStateVariant.Search -> EmptyStateVisuals(Icons.Default.SearchOff, MaterialShapes.Sunny.toShape(), quietContainer, colors.secondary)
        EmptyStateVariant.Trash -> EmptyStateVisuals(Icons.Default.DeleteSweep, MaterialShapes.Clover4Leaf.toShape(), quietContainer, colors.error)
        EmptyStateVariant.StorageAccess -> EmptyStateVisuals(Icons.Default.Storage, MaterialShapes.Cookie12Sided.toShape(), quietContainer, colors.tertiary)
        EmptyStateVariant.Archive -> EmptyStateVisuals(Icons.Default.FolderZip, MaterialShapes.SoftBurst.toShape(), quietContainer, colors.primary)
        EmptyStateVariant.Recent -> EmptyStateVisuals(Icons.Default.History, MaterialShapes.Cookie7Sided.toShape(), quietContainer, quietTint)
    }
}

@Composable
private fun emptyStateTitle(variant: EmptyStateVariant): String =
    when (variant) {
        EmptyStateVariant.Generic -> stringResource(R.string.empty_state_generic_title)
        EmptyStateVariant.Folder -> stringResource(R.string.empty_directory)
        EmptyStateVariant.Search -> stringResource(R.string.no_results_found)
        EmptyStateVariant.Trash -> stringResource(R.string.trash_is_empty)
        EmptyStateVariant.StorageAccess -> stringResource(R.string.storage_management_empty_title)
        EmptyStateVariant.Archive -> stringResource(R.string.archive_empty_title)
        EmptyStateVariant.Recent -> stringResource(R.string.no_recent_files)
    }

@Composable
private fun emptyStateDescription(variant: EmptyStateVariant): String? =
    when (variant) {
        EmptyStateVariant.Generic -> stringResource(R.string.empty_state_generic_description)
        EmptyStateVariant.Folder -> stringResource(R.string.empty_directory_description)
        EmptyStateVariant.Search -> null
        EmptyStateVariant.Trash -> stringResource(R.string.trash_empty_description)
        EmptyStateVariant.StorageAccess -> stringResource(R.string.storage_management_empty_description)
        EmptyStateVariant.Archive -> stringResource(R.string.archive_empty_description)
        EmptyStateVariant.Recent -> stringResource(R.string.no_recent_files_description)
    }

private const val EMPTY_ICON_ACTIVE_MILLIS = 15_000L
private const val EMPTY_ICON_SETTLE_MILLIS = 1_200
