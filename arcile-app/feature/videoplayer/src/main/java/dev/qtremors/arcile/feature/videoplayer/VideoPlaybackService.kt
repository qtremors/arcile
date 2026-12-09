package dev.qtremors.arcile.feature.videoplayer

import android.app.PendingIntent
import android.content.Intent
import android.os.Bundle
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.core.os.BundleCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionError
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

@androidx.annotation.OptIn(UnstableApi::class)
internal class VideoPlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null
    private var launcherActivity: PendingIntent? = null
    private val closePlayerCommand = SessionCommand(ACTION_CLOSE_VIDEO_PLAYER, Bundle.EMPTY)
    private val sessionCallback = object : MediaSession.Callback {
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo
        ): MediaSession.ConnectionResult {
            if (controller.packageName == packageName) {
                // The most recent viewer decides where the notification leads: a standalone viewer
                // asks to be reopened, the in-app viewer falls back to the launcher.
                val requested = BundleCompat.getParcelable(
                    controller.connectionHints,
                    CONNECTION_HINT_SESSION_ACTIVITY,
                    PendingIntent::class.java
                )
                (requested ?: launcherActivity)?.let(session::setSessionActivity)
            }
            return MediaSession.ConnectionResult.AcceptedResultBuilder()
                .setAvailableSessionCommands(
                    MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS
                        .buildUpon()
                        .add(closePlayerCommand)
                        .build()
                )
                .setAvailablePlayerCommands(MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS)
                .build()
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle
        ): ListenableFuture<SessionResult> {
            if (customCommand == closePlayerCommand) {
                session.player.stop()
                session.player.clearMediaItems()
                sendBroadcast(
                    Intent(ACTION_CLOSE_VIDEO_PLAYER).setPackage(packageName)
                )
                return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            }
            return Futures.immediateFuture(SessionResult(SessionError.ERROR_NOT_SUPPORTED))
        }
    }

    override fun onCreate() {
        super.onCreate()
        setMediaNotificationProvider(
            DefaultMediaNotificationProvider.Builder(this)
                .build()
                .apply { setSmallIcon(R.drawable.ic_arcile_notification) }
        )
        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(videoPlaybackAudioAttributes(), true)
            .setHandleAudioBecomingNoisy(true)
            .build()
        launcherActivity = packageManager.getLaunchIntentForPackage(packageName)?.let { intent ->
            PendingIntent.getActivity(
                this,
                0,
                intent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
        mediaSession = MediaSession.Builder(this, player)
            // Media3 allows one session per ID in a process; the audio service uses the default.
            .setId(VIDEO_SESSION_ID)
            .apply { launcherActivity?.let(::setSessionActivity) }
            .setCallback(sessionCallback)
            .build()
            .apply {
                setMediaButtonPreferences(
                    listOf(
                        CommandButton.Builder(CommandButton.ICON_UNDEFINED)
                            .setCustomIconResId(R.drawable.ic_video_close_notification)
                            .setDisplayName(getString(R.string.video_close_player))
                            .setSessionCommand(closePlayerCommand)
                            .setSlots(CommandButton.SLOT_OVERFLOW)
                            .build()
                    )
                )
            }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession

    override fun onDestroy() {
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        super.onDestroy()
    }
}

internal fun videoPlaybackAudioAttributes(): AudioAttributes =
    AudioAttributes.Builder()
        .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
        .setUsage(C.USAGE_MEDIA)
        .build()

private const val VIDEO_SESSION_ID = "arcile.video"
