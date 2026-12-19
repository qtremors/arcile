package dev.qtremors.arcile.core.ui.image

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp

private val PdfPageShape = RoundedCornerShape(3.dp)

/**
 * Sizes a first-page PDF thumbnail as a small outlined page inside a round row icon. Cropped to
 * the circle, a mostly white page read as a blank disc.
 */
@Composable
fun Modifier.pdfPageThumbnail(): Modifier = this
    .fillMaxHeight(0.72f)
    .aspectRatio(0.78f)
    .clip(PdfPageShape)
    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, PdfPageShape)

/** The page's top holds its title and first lines, so that is the part shown. */
val PdfPageThumbnailAlignment = Alignment.TopCenter
