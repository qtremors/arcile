package dev.qtremors.arcile.core.ui.theme

import android.content.Context
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.compose.ui.graphics.Color
import com.materialkolor.hct.Hct
import com.materialkolor.quantize.QuantizerCelebi
import com.materialkolor.score.Score
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The colors a custom theme takes from a photo. */
data class PhotoThemeColors(val accent: Color, val background: Color)

private const val PhotoPaletteSize = 128

// A small copy holds every color worth having and decodes in a moment.
private const val PhotoSampleEdge = 128

/** Reads a picked photo small and works out its theme; null when it can't be read. */
suspend fun readPhotoThemeColors(context: Context, uri: Uri): PhotoThemeColors? = withContext(Dispatchers.Default) {
    runCatching {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            val longest = maxOf(info.size.width, info.size.height)
            if (longest > PhotoSampleEdge) {
                val scale = PhotoSampleEdge.toFloat() / longest
                decoder.setTargetSize(
                    (info.size.width * scale).toInt().coerceAtLeast(1),
                    (info.size.height * scale).toInt().coerceAtLeast(1)
                )
            }
            // Pixels are read back, which a hardware bitmap does not allow.
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        bitmap.recycle()
        photoThemeColors(pixels)
    }.getOrNull()
}

/**
 * A theme from a photo's pixels, worked out on the device: the color Android would pick from it as
 * a wallpaper becomes the accent, lifted until it is colorful, and the photo's most common color,
 * quietened, becomes the page. A mostly dark photo
 * makes a dark theme. Null when there are no pixels to read.
 */
fun photoThemeColors(pixels: IntArray): PhotoThemeColors? {
    if (pixels.isEmpty()) return null
    val population = QuantizerCelebi.quantize(pixels, PhotoPaletteSize)
    if (population.isEmpty()) return null
    val total = population.values.sum().toDouble()
    // Population-weighted lightness decides light or dark, so a night photo makes a dark theme.
    val meanTone = population.entries.sumOf { (argb, count) -> Hct.fromInt(argb).tone * count } / total
    val dark = meanTone < 50.0
    val dominant = population.maxBy { it.value }.key
    val background = counterpartBackground(Color(dominant), dark)
    val seed = Score.score(population, desired = 1, fallbackColorArgb = dominant, filter = true).first()
    // Strong enough to show on the page, the same rule every theme's accents follow.
    val seedHct = Hct.fromInt(seed)
    val vivid = Color(Hct.from(seedHct.hue, seedHct.chroma.coerceAtLeast(36.0), seedHct.tone).toInt())
    return PhotoThemeColors(accent = ensureContrast(vivid, background, MinAccentContrast), background = background)
}
