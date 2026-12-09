package dev.qtremors.arcile.core.ui.pdf

import dev.qtremors.arcile.core.runtime.runCatchingCancellable
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.ui.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun PdfPage(
    document: PdfDocumentHandle,
    pageIndex: Int,
    requestedWidthPx: Int,
    matches: List<PdfTextMatch>,
    activeMatch: PdfTextMatch?,
    onTap: () -> Unit,
    onDoubleTap: () -> Unit
) {
    val rendered by produceState<Bitmap?>(
        initialValue = null,
        document,
        pageIndex,
        requestedWidthPx
    ) {
        value = withContext(Dispatchers.IO) {
            runCatchingCancellable { document.renderPage(pageIndex, requestedWidthPx) }.getOrNull()
        }
    }
    val pageSize = document.pageSizes[pageIndex]
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = Color.White,
        shadowElevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(pageSize.aspectRatio)
            .pointerInput(document, pageIndex) {
                detectTapGestures(
                    onTap = { onTap() },
                    onDoubleTap = { onDoubleTap() }
                )
            }
    ) {
        Box(contentAlignment = Alignment.Center) {
            val bitmap = rendered
            if (bitmap == null) {
                LoadingIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(40.dp)
                )
            } else {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = stringResource(R.string.pdf_page_description, pageIndex + 1),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.FillBounds
                )
                if (matches.isNotEmpty()) {
                    Canvas(Modifier.fillMaxSize()) {
                        val sourceWidth = pageSize.width.coerceAtLeast(1).toFloat()
                        val sourceHeight = pageSize.height.coerceAtLeast(1).toFloat()
                        matches.forEach { match ->
                            match.bounds.forEach { bounds ->
                                drawRect(
                                    color = if (match == activeMatch) {
                                        Color(0xFFFFA000).copy(alpha = 0.52f)
                                    } else {
                                        Color(0xFFFFEB3B).copy(alpha = 0.34f)
                                    },
                                    topLeft = Offset(
                                        bounds.left / sourceWidth * size.width,
                                        bounds.top / sourceHeight * size.height
                                    ),
                                    size = Size(
                                        bounds.width() / sourceWidth * size.width,
                                        bounds.height() / sourceHeight * size.height
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
