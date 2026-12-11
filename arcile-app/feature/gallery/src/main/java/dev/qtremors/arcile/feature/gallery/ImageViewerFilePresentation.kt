package dev.qtremors.arcile.feature.gallery

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import dev.qtremors.arcile.core.storage.domain.FileModel
import dev.qtremors.arcile.core.storage.domain.storagePathName
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)

internal fun fileModelFromPath(path: String): FileModel {
    val name = storagePathName(path).ifBlank { path }
    val extension = name.substringAfterLast('.', "").lowercase()
    return FileModel(
        name = name,
        reference = path,
        size = 0L,
        lastModified = 0L,
        isDirectory = false,
        extension = extension,
        isHidden = name.startsWith("."),
        mimeType = when (extension) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "gif" -> "image/gif"
            "webp" -> "image/webp"
            "heic", "heif" -> "image/heif"
            "bmp" -> "image/bmp"
            "avif" -> "image/avif"
            "tif", "tiff" -> "image/tiff"
            else -> null
        }
    )
}

internal fun FileModel.openableReference(): String =
    nodeRef.contentUri?.takeIf { it.isNotBlank() } ?: reference

internal fun viewerPositionLabel(currentPage: Int, total: Int): String {
    if (total <= 0) return "0/0"
    return "${currentPage.coerceIn(0, total - 1) + 1}/$total"
}

internal fun formatViewerDateTime(
    timestampMillis: Long,
    locale: Locale = Locale.getDefault(),
    timeZone: TimeZone = TimeZone.getDefault()
): String? {
    if (timestampMillis <= 0L) return null
    // The locale's own date and time, as in the file lists, joined the viewer's way.
    val date = Date(timestampMillis)
    val dateText = java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM, locale)
        .apply { this.timeZone = timeZone }
        .format(date)
    val timeText = java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT, locale)
        .apply { this.timeZone = timeZone }
        .format(date)
    return "$dateText • $timeText"
}

/**
 * EXIF stores "2008:09:03 16:52:15" in the camera's local time; shown in the viewer's own format.
 * Anything that doesn't parse is shown as written; "no date" placeholders give null.
 */
internal fun formatExifDateTime(
    value: String,
    locale: Locale = Locale.getDefault(),
    timeZone: TimeZone = TimeZone.getDefault()
): String? = dev.qtremors.arcile.core.ui.metadata.formatMediaDate(value, timeZone) {
    formatViewerDateTime(it, locale, timeZone)
}

internal fun formatResolution(width: Int, height: Int): String? {
    if (width <= 0 || height <= 0) return null
    return "$width x $height"
}
internal fun viewerParentPath(path: String): String? {
    val normalized = path.trimEnd('/', '\\')
    val separatorIndex = normalized.lastIndexOfAny(charArrayOf('/', '\\'))
    return normalized.substring(0, separatorIndex).takeIf { separatorIndex > 0 }
}
