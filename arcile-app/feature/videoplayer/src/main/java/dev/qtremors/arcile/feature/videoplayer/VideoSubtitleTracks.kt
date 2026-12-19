package dev.qtremors.arcile.feature.videoplayer

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks

/** Whether the playing video carries subtitles, and whether one of them is showing. */
internal data class VideoSubtitleTracks(val available: Boolean, val enabled: Boolean) {
    companion object {
        val None = VideoSubtitleTracks(available = false, enabled = false)

        fun from(tracks: Tracks): VideoSubtitleTracks {
            val text = tracks.groups.filter { it.type == C.TRACK_TYPE_TEXT && it.isSupported }
            return VideoSubtitleTracks(available = text.isNotEmpty(), enabled = text.any { it.isSelected })
        }
    }
}

/** Embedded subtitle tracks are off unless the file flags one as default; the menu turns them on. */
@Composable
internal fun rememberVideoSubtitleTracks(player: Player): VideoSubtitleTracks {
    var tracks by remember(player) { mutableStateOf(VideoSubtitleTracks.from(player.currentTracks)) }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onTracksChanged(changed: Tracks) {
                tracks = VideoSubtitleTracks.from(changed)
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    return tracks
}

/**
 * Turns subtitles off, or on with the first supported track. Embedded tracks often carry no default
 * flag or a language other than the device's, so turning them on picks one explicitly.
 */
internal fun Player.toggleSubtitles() {
    val text = currentTracks.groups.filter { it.type == C.TRACK_TYPE_TEXT && it.isSupported }
    if (text.isEmpty()) return
    val builder = trackSelectionParameters.buildUpon()
    trackSelectionParameters = if (text.any { it.isSelected }) {
        builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true).build()
    } else {
        builder
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            .setOverrideForType(TrackSelectionOverride(text.first().mediaTrackGroup, 0))
            .build()
    }
}
