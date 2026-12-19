@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package dev.qtremors.arcile.feature.audio

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.qtremors.arcile.core.ui.TopBarActionSize
import dev.qtremors.arcile.core.ui.theme.LocalReducedMotionEnabled
import dev.qtremors.arcile.core.ui.withTapHaptic

/**
 * The compact form of the mini player for top bars outside Audio: the artwork inside the same
 * progress ring, at the size of the bar's other actions. Tapping it opens the full player.
 */
@Composable
internal fun AudioNowPlayingButton(
    coordinator: AudioPlayerCoordinator,
    playbackController: AudioPlaybackController
) {
    val panel by coordinator.state.collectAsStateWithLifecycle()
    val playback by playbackController.state.collectAsStateWithLifecycle()
    val track = panel.queue.firstOrNull { it.file.reference == playback.currentMediaId }
        ?: panel.queue.firstOrNull { it.file.reference == panel.initialPath }
    val reducedMotion = LocalReducedMotionEnabled.current
    val nowPlaying = stringResource(R.string.audio_now_playing)
    val expand = withTapHaptic(coordinator::expand)
    AnimatedVisibility(
        visible = panel.visible && !panel.expanded && track != null,
        enter = fadeIn() + scaleIn(initialScale = 0.8f),
        exit = fadeOut() + scaleOut(targetScale = 0.8f)
    ) {
        if (track == null) return@AnimatedVisibility
        val progress = audioProgressFraction(
            playback.positionMs.toFloat(),
            playback.durationMs.takeIf { it > 0L } ?: track.durationMs
        )
        val ringStroke = Stroke(
            width = with(LocalDensity.current) { 3.dp.toPx() },
            cap = StrokeCap.Round
        )
        // Emits nothing when hidden, so the bar's spacing leaves no stray gap.
        Box(
            modifier = Modifier
                .size(TopBarActionSize)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = expand)
                .semantics {
                    contentDescription = nowPlaying
                    stateDescription = track.displayTitle
                },
            contentAlignment = Alignment.Center
        ) {
            AudioArtwork(track = track, shape = CircleShape, modifier = Modifier.size(38.dp))
            CircularWavyProgressIndicator(
                progress = { progress },
                modifier = Modifier.size(TopBarActionSize),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.secondaryContainer,
                stroke = ringStroke,
                trackStroke = ringStroke,
                amplitude = { if (playback.isPlaying && !reducedMotion) 1f else 0f }
            )
        }
    }
}
