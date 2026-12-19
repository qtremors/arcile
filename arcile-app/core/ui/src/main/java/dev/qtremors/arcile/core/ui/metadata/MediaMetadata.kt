package dev.qtremors.arcile.core.ui.metadata

import android.content.Context

/** Shared visual-media fields with optional camera/EXIF details populated by image readers. */
data class VisualMediaMetadata(
    val path: String,
    val size: Long,
    val mimeType: String?,
    val width: Int,
    val height: Int,
    val megapixel: Double,
    val cameraMaker: String?,
    val cameraModel: String?,
    val lensModel: String?,
    val iso: Int?,
    val exposureTime: String?,
    val fNumber: Double?,
    val focalLength: Double?,
    val whiteBalance: String?,
    val flash: String?,
    val dateTaken: String?,
    val latitude: Double?,
    val longitude: Double?,
    val altitude: Double?,
    val description: String? = null,
    val userComment: String? = null,
    val artist: String? = null,
    val copyright: String? = null,
    val isEditable: Boolean = false
)

data class MediaMetadataDetailLabels(
    val title: String,
    val date: String,
    val dateTaken: String,
    val resolution: String,
    val size: String,
    val uri: String,
    val path: String,
    val mimeType: String,
    val extension: String,
    val aspectRatio: String
)

data class MediaMetadataDetailRow(
    val label: String,
    val value: String
)

fun buildMediaMetadataDetailRows(
    title: String,
    reference: String,
    size: Long,
    lastModifiedText: String?,
    mimeType: String?,
    extension: String?,
    metadata: VisualMediaMetadata?,
    labels: MediaMetadataDetailLabels,
    context: Context,
    isUriReference: Boolean = reference.startsWith("content://"),
    fileSizeFormatter: ((Long) -> String)? = null
): List<MediaMetadataDetailRow> {
    val rows = mutableListOf<MediaMetadataDetailRow>()
    title.takeIf { it.isNotBlank() }?.let { rows += MediaMetadataDetailRow(labels.title, it) }
    lastModifiedText?.takeIf { it.isNotBlank() }?.let { rows += MediaMetadataDetailRow(labels.date, it) }
    metadata?.dateTaken?.takeIf { it.isNotBlank() }?.let { rows += MediaMetadataDetailRow(labels.dateTaken, it) }
    metadata?.let { formatMediaResolution(it.width, it.height) }?.let { rows += MediaMetadataDetailRow(labels.resolution, it) }
    metadata?.let { formatMediaAspectRatio(it.width, it.height) }?.let {
        rows += MediaMetadataDetailRow(labels.aspectRatio, it)
    }
    val formattedSize = fileSizeFormatter?.invoke(size.takeIf { it > 0L } ?: metadata?.size ?: 0L)
        ?: dev.qtremors.arcile.core.presentation.formatFileSize(
            context,
            size.takeIf { it > 0L } ?: metadata?.size ?: 0L
        )
    rows += MediaMetadataDetailRow(labels.size, formattedSize)
    reference.takeIf { it.isNotBlank() }?.let {
        rows += MediaMetadataDetailRow(if (isUriReference) labels.uri else labels.path, it)
    }
    (metadata?.mimeType ?: mimeType)?.takeIf { it.isNotBlank() }?.let {
        rows += MediaMetadataDetailRow(labels.mimeType, it)
    }
    extension?.takeIf { it.isNotBlank() }?.let {
        rows += MediaMetadataDetailRow(labels.extension, it.uppercase())
    }
    return rows
}

/**
 * EXIF dates ("2008:09:03 16:52:15") carry no zone; they are the camera's local time, read in [timeZone].
 * Video containers use "20080903T165215.000Z", which is UTC. Returns null for anything else.
 */
fun parseExifDateTime(value: String, timeZone: java.util.TimeZone = java.util.TimeZone.getDefault()): Long? {
    val trimmed = value.trim()
    val patterns = listOf(
        "yyyy:MM:dd HH:mm:ss" to timeZone,
        "yyyy-MM-dd HH:mm:ss" to timeZone,
        "yyyyMMdd'T'HHmmss.SSS'Z'" to java.util.TimeZone.getTimeZone("UTC")
    )
    return patterns.firstNotNullOfOrNull { (pattern, zone) ->
        runCatching {
            java.text.SimpleDateFormat(pattern, java.util.Locale.US).apply {
                isLenient = false
                this.timeZone = zone
            }.parse(trimmed)?.time
        }.getOrNull()
    }
}

/**
 * A capture date for display: [format]ted when it parses, as written when it doesn't, and null for the
 * "no date" placeholders cameras and muxers write (EXIF "0000:00:00 00:00:00", the MP4 1904 epoch).
 */
fun formatMediaDate(
    value: String,
    timeZone: java.util.TimeZone = java.util.TimeZone.getDefault(),
    format: (Long) -> String?
): String? {
    val trimmed = value.trim()
    if (trimmed.isEmpty() || trimmed.startsWith("0000")) return null
    val millis = parseExifDateTime(trimmed, timeZone) ?: return trimmed
    if (millis <= 0L) return null
    return format(millis) ?: trimmed
}

/** Six decimals is about 10 cm, finer than any phone's GPS; drops float noise like 72.86999999999999. */
/** A viewer header's "date • time" in the locale's own formats; null for a missing timestamp. */
fun formatViewerDateTime(
    timestampMillis: Long,
    locale: java.util.Locale = java.util.Locale.getDefault(),
    timeZone: java.util.TimeZone = java.util.TimeZone.getDefault()
): String? {
    if (timestampMillis <= 0L) return null
    // The locale's own date and time, as in the file lists, joined the viewer's way.
    val date = java.util.Date(timestampMillis)
    val dateText = java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM, locale)
        .apply { this.timeZone = timeZone }
        .format(date)
    val timeText = java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT, locale)
        .apply { this.timeZone = timeZone }
        .format(date)
    return "$dateText • $timeText"
}

/** Five decimals is about a metre, and hides the noise EXIF degree-minute-second rationals leave behind. */
fun formatCoordinate(value: Double): String =
    String.format(java.util.Locale.ROOT, "%.5f", value).trimEnd('0').trimEnd('.')

/** Joins camera make and model, without repeating a make the model already starts with ("Pixel Pixel 7"). */
fun cameraDeviceLabel(maker: String?, model: String?): String? {
    val make = maker?.trim().orEmpty()
    val name = model?.trim().orEmpty()
    return when {
        name.isEmpty() -> make.ifEmpty { null }
        make.isEmpty() || name.startsWith(make, ignoreCase = true) -> name
        else -> "$make $name"
    }
}

fun formatMediaResolution(width: Int, height: Int): String? {
    if (width <= 0 || height <= 0) return null
    return "$width × $height"
}

private val CommonAspectRatios = listOf(1 to 1, 5 to 4, 4 to 3, 3 to 2, 16 to 10, 16 to 9, 2 to 1)

/**
 * Small exact ratios read as they are (4:3, 12:5). Encodes a few pixels off a known ratio
 * (854 x 480 is 427:240) snap to it within 1%; anything else reads as a decimal, like 2.39:1.
 */
fun formatMediaAspectRatio(width: Int, height: Int): String? {
    if (width <= 0 || height <= 0) return null
    val divisor = greatestCommonDivisor(width, height)
    val exactWidth = width / divisor
    val exactHeight = height / divisor
    if (maxOf(exactWidth, exactHeight) <= 32) return "$exactWidth:$exactHeight"
    val landscape = width >= height
    val wide = if (landscape) width.toDouble() / height else height.toDouble() / width
    CommonAspectRatios.firstOrNull { (long, short) ->
        val known = long.toDouble() / short
        kotlin.math.abs(wide - known) / known < 0.01
    }?.let { (long, short) -> return if (landscape) "$long:$short" else "$short:$long" }
    val decimal = String.format(java.util.Locale.ROOT, "%.2f", wide).trimEnd('0').trimEnd('.')
    return if (landscape) "$decimal:1" else "1:$decimal"
}

private tailrec fun greatestCommonDivisor(a: Int, b: Int): Int =
    if (b == 0) kotlin.math.abs(a).coerceAtLeast(1) else greatestCommonDivisor(b, a % b)
