package dev.qtremors.arcile.feature.audio

import android.content.Context
import android.content.Intent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.ui.platform.LocalDensity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import dev.qtremors.arcile.core.storage.domain.AudioTrack
import dev.qtremors.arcile.core.storage.domain.AudioLibraryRepository
import dev.qtremors.arcile.core.storage.domain.FileModel
import dev.qtremors.arcile.core.storage.domain.StorageNodeRef
import dev.qtremors.arcile.core.ui.audio.topBarButtonEnabledState
import kotlinx.coroutines.flow.MutableStateFlow

object AudioFeatureEntryPoint {
    @OptIn(ExperimentalSharedTransitionApi::class)
    val LocalSharedTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }
    const val EXTRA_OPEN_PLAYER = "dev.qtremors.arcile.feature.audio.extra.OPEN_PLAYER"
    private val hostRequested = MutableStateFlow(false)

    fun playInApp(context: Context, track: AudioTrack, queue: List<AudioTrack>, startPlayback: Boolean) {
        hostRequested.value = true
        dependencies(context).coordinator().open(track, queue, startPlayback)
    }

    suspend fun playFilesInApp(context: Context, path: String, contextFiles: List<FileModel>) {
        val selected = contextFiles.firstOrNull { it.reference == path }
            ?: FileModel(
                name = path.substringAfterLast('/'),
                reference = path,
                extension = path.substringAfterLast('.', "").lowercase()
            )
        val immediate = AudioTrack(
            file = selected,
            title = selected.name.substringBeforeLast('.', selected.name)
        )
        playInApp(context, immediate, listOf(immediate), startPlayback = true)
        val dependencies = dependencies(context)
        // Outside Audio there is no mini player, so a song opened from a folder shows the player.
        dependencies.coordinator().expand()
        val indexed = dependencies.repository().getTracks().getOrNull().orEmpty()
            .associateBy { it.file.reference }
        val ordered = contextFiles.map { indexed[it.reference] ?: AudioTrack(
            file = it,
            title = it.name.substringBeforeLast('.', it.name)
        ) }.let { tracks ->
            if (tracks.any { it.file.reference == path }) tracks else tracks + immediate
        }
        dependencies.coordinator().expandQueue(ordered, path)
    }

    fun expandPlayer(context: Context) {
        hostRequested.value = true
        dependencies(context).coordinator().expand()
    }

    @OptIn(ExperimentalSharedTransitionApi::class)
    @Composable
    fun MiniPlayer(sharedTransitionScope: SharedTransitionScope, aboveNavigation: Boolean = false) {
        val context = LocalContext.current
        val requested = hostRequested.collectAsStateWithLifecycle().value
        LaunchedEffect(context.applicationContext) {
            if (!hostRequested.value && hasSavedAudioQueue(context)) hostRequested.value = true
        }
        if (!requested) return
        val dependencies = remember(context.applicationContext) { dependencies(context) }
        AudioPlayerDock(
            sharedTransitionScope,
            dependencies.coordinator(),
            dependencies.playback(),
            aboveNavigation = aboveNavigation
        )
    }

    /** The compact now-playing button for top bars outside Audio. */
    @Composable
    fun NowPlayingButton() {
        val context = LocalContext.current
        val requested = hostRequested.collectAsStateWithLifecycle().value
        LaunchedEffect(context.applicationContext) {
            if (!hostRequested.value && hasSavedAudioQueue(context)) hostRequested.value = true
        }
        val enabled by dev.qtremors.arcile.core.ui.audio.rememberAudioPlayerPreferences().topBarButtonEnabledState()
        if (!requested || !enabled) return
        val dependencies = remember(context.applicationContext) { dependencies(context) }
        AudioNowPlayingButton(dependencies.coordinator(), dependencies.playback())
    }

    @OptIn(ExperimentalSharedTransitionApi::class)
    @Composable
    fun CategoryMiniPlayer() {
        LocalSharedTransitionScope.current?.let { MiniPlayer(it, aboveNavigation = true) }
    }

    @Composable
    fun categoryMiniPlayerVisible(): Boolean {
        val requested by hostRequested.collectAsStateWithLifecycle()
        if (!requested) return false
        val context = LocalContext.current
        val dependencies = remember(context.applicationContext) { dependencies(context) }
        val panel by dependencies.coordinator().state.collectAsStateWithLifecycle()
        val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
        return panel.visible && !panel.expanded && panel.queue.isNotEmpty() && !imeVisible
    }

    @OptIn(ExperimentalSharedTransitionApi::class)
    @Composable
    fun ExpandedPlayer(sharedTransitionScope: SharedTransitionScope) {
        val context = LocalContext.current
        val requested = hostRequested.collectAsStateWithLifecycle().value
        if (!requested) return
        val dependencies = remember(context.applicationContext) { dependencies(context) }
        AudioPlayerExpanded(
            sharedTransitionScope,
            dependencies.coordinator(),
            dependencies.playback(),
            dependencies.listeningStore(),
            dependencies.tagEditor()
        )
    }

    fun createPlayerIntent(
        context: Context,
        path: String,
        contextPaths: List<String> = emptyList(),
        startPlayback: Boolean = true,
        contentUri: String? = null,
        mimeType: String? = null,
        displayName: String? = null,
        nodeRef: StorageNodeRef? = null
    ): Intent = createAudioPlayerIntent(
        context = context,
        path = path,
        contextPaths = contextPaths,
        startPlayback = startPlayback,
        contentUri = contentUri,
        mimeType = mimeType,
        displayName = displayName,
        nodeRef = nodeRef
    )

    fun createEditorIntent(context: Context, paths: List<String>): Intent =
        createAudioEditorIntent(context, paths)

    fun canResolveStandaloneAudio(context: Context, intent: Intent): Boolean =
        dev.qtremors.arcile.feature.audio.canResolveStandaloneAudio(context, intent)

    private fun dependencies(context: Context): AudioPlayerDependencies =
        EntryPointAccessors.fromApplication(context.applicationContext, AudioPlayerDependencies::class.java)
}

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface AudioPlayerDependencies {
    fun coordinator(): AudioPlayerCoordinator
    fun playback(): AudioPlaybackController
    fun listeningStore(): AudioListeningStore
    fun tagEditor(): AudioTagEditor
    fun repository(): AudioLibraryRepository
}
