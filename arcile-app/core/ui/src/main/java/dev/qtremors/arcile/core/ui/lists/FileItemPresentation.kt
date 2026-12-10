package dev.qtremors.arcile.core.ui.lists

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import dev.qtremors.arcile.core.storage.domain.FileModel
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.theme.FileDetailVisibility

@Immutable
data class FileItemPresentation(
    val zoom: Float = 1f,
    val showThumbnails: Boolean = true,
    val showDetails: Boolean = true,
    val thumbnailLoadingPaused: Boolean = false,
    val openFileFromThumbnailInSelectionMode: Boolean = false,
    val thumbnailData: ((FileModel, Int) -> Any?)? = null,
    val contextLabel: ((FileModel) -> String?)? = null,
    /** Where the item sits, shown after its size; for results gathered from several folders. */
    val locationLabel: ((FileModel) -> String?)? = null
)

/** The subtitle under the name: [FileItemPresentation.contextLabel] if set, else the details and the location. */
@Composable
internal fun FileItemPresentation.subtitle(
    file: FileModel,
    row: FileRowUiModel,
    details: FileDetailVisibility = FileDetailVisibility()
): String {
    contextLabel?.invoke(file)?.let { return it }
    val summary = row.displaySubtitle(details)
    val location = locationLabel?.invoke(file)?.takeIf(String::isNotBlank) ?: return summary
    return if (summary.isBlank()) location else stringResource(R.string.folder_stats_summary, summary, location)
}

internal fun TextStyle.scaled(zoom: Float): TextStyle = copy(
    fontSize = fontSize * zoom,
    lineHeight = lineHeight * zoom
)
