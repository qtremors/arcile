package dev.qtremors.arcile.core.ui.lists

import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import dev.qtremors.arcile.core.storage.domain.FileViewMode
import dev.qtremors.arcile.core.ui.image.ThumbnailPolicy
import dev.qtremors.arcile.core.ui.image.ThumbnailPolicyInput

internal val NoVisibleRange: () -> IntRange? = { null }

/**
 * Reads the visible range only inside a derived state, so scrolling recomposes a row just when
 * its own load decision changes instead of every visible row on every range change.
 */
@Composable
internal fun rememberShouldLoadThumbnail(
    row: FileRowUiModel,
    viewMode: FileViewMode,
    presentation: FileItemPresentation,
    itemIndex: Int,
    visibleRange: () -> IntRange?,
    thumbnailPolicy: ThumbnailPolicy
): Boolean {
    val currentVisibleRange by rememberUpdatedState(visibleRange)
    val userEnabled = presentation.showThumbnails
    val paused = presentation.thumbnailLoadingPaused
    val decision = remember(
        row.canShowThumbnail,
        row.thumbnailKey,
        row.thumbnailSizePx,
        viewMode,
        userEnabled,
        paused,
        itemIndex,
        thumbnailPolicy
    ) {
        derivedStateOf {
            row.canShowThumbnail && thumbnailPolicy.shouldLoad(
                ThumbnailPolicyInput(
                    userEnabled = userEnabled,
                    viewMode = viewMode,
                    thumbnailSizePx = row.thumbnailSizePx,
                    itemIndex = itemIndex,
                    visibleRange = currentVisibleRange(),
                    isOperationActive = paused,
                    key = row.thumbnailKey
                )
            )
        }
    }
    return decision.value
}
