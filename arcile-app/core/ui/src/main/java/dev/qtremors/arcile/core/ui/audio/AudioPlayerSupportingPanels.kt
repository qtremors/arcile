package dev.qtremors.arcile.core.ui.audio

import dev.qtremors.arcile.core.ui.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.OutlinedIconToggleButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.IconToggleButtonShapes
import androidx.compose.material3.IconButtonShapes
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

@Composable
internal fun AudioPlayerBottomActions(
    playback: AudioPlaybackState,
    onShowMetadata: () -> Unit,
    onShowQueue: () -> Unit,
    onToggleRepeat: () -> Unit,
    onToggleShuffle: () -> Unit,
    onShowMore: () -> Unit,
    moreMenu: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val buttonColor = MaterialTheme.colorScheme.primaryContainer
    val iconColor = MaterialTheme.colorScheme.onPrimaryContainer
    val compact = LocalConfiguration.current.screenWidthDp < 342
    val buttonSize = 48.dp
    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = if (compact) 12.dp else 30.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
            AudioQueueAction(
                icon = Icons.AutoMirrored.Filled.QueueMusic,
                contentDescription = stringResource(R.string.audio_queue),
                leading = true,
                onClick = onShowQueue,
                buttonColor = buttonColor,
                iconColor = iconColor,
                size = buttonSize
            )
            AudioQueueAction(
                icon = Icons.Default.Info,
                contentDescription = stringResource(R.string.audio_metadata),
                leading = false,
                onClick = onShowMetadata,
                buttonColor = buttonColor,
                iconColor = iconColor,
                size = buttonSize
            )
        }
        Spacer(Modifier.size(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
            AudioQueueAction(
                icon = Icons.Default.Shuffle,
                contentDescription = stringResource(R.string.audio_shuffle),
                leading = true,
                active = playback.shuffleEnabled,
                onClick = onToggleShuffle,
                buttonColor = buttonColor,
                iconColor = iconColor,
                size = buttonSize
            )
            AudioQueueAction(
                icon = if (playback.repeatMode == AudioRepeatMode.ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
                contentDescription = stringResource(
                    when (playback.repeatMode) {
                        AudioRepeatMode.OFF -> R.string.audio_repeat
                        AudioRepeatMode.ALL -> R.string.audio_repeat_all
                        AudioRepeatMode.ONE -> R.string.audio_repeat_one
                    }
                ),
                leading = false,
                active = playback.repeatMode != AudioRepeatMode.OFF,
                onClick = onToggleRepeat,
                buttonColor = buttonColor,
                iconColor = iconColor,
                size = buttonSize
            )
        }
        Spacer(Modifier.weight(1f))
        Box {
            FilledIconButton(
                onClick = onShowMore,
                shapes = IconButtonDefaults.shapes(),
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = buttonColor, contentColor = iconColor),
                modifier = Modifier.size(buttonSize)
            ) {
                Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.audio_more), modifier = Modifier.size(24.dp))
            }
            moreMenu()
        }
    }
}
@Composable
private fun AudioQueueAction(
    icon: ImageVector,
    contentDescription: String,
    leading: Boolean,
    onClick: () -> Unit,
    buttonColor: Color,
    iconColor: Color,
    size: Dp,
    active: Boolean? = null
) {
    val shape = if (leading) ButtonGroupDefaults.connectedLeadingButtonShape else ButtonGroupDefaults.connectedTrailingButtonShape
    val pressedShape = if (leading) {
        ButtonGroupDefaults.connectedLeadingButtonPressShape
    } else {
        ButtonGroupDefaults.connectedTrailingButtonPressShape
    }
    val idleColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
    val border = BorderStroke(1.dp, buttonColor.copy(alpha = 0.3f))
    val content: @Composable () -> Unit = {
        Icon(icon, contentDescription = contentDescription, modifier = Modifier.size(24.dp))
    }
    if (active == null) {
        OutlinedIconButton(
            onClick = onClick,
            shapes = IconButtonShapes(shape = shape, pressedShape = pressedShape),
            colors = IconButtonDefaults.outlinedIconButtonColors(contentColor = idleColor),
            border = border,
            modifier = Modifier.size(size),
            content = content
        )
    } else {
        // Checked toggles round out, the way connected toggle groups mark the active choice.
        OutlinedIconToggleButton(
            checked = active,
            onCheckedChange = { onClick() },
            shapes = IconToggleButtonShapes(
                shape = shape,
                pressedShape = pressedShape,
                checkedShape = ButtonGroupDefaults.connectedButtonCheckedShape
            ),
            colors = IconButtonDefaults.outlinedIconToggleButtonColors(
                contentColor = idleColor,
                checkedContainerColor = buttonColor,
                checkedContentColor = iconColor
            ),
            border = if (active) null else border,
            modifier = Modifier.size(size),
            content = content
        )
    }
}
