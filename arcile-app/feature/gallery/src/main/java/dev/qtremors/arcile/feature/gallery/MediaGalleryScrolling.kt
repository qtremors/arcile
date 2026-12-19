@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package dev.qtremors.arcile.feature.gallery

import androidx.compose.foundation.layout.size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.ui.Modifier

internal fun Modifier.pinchToResize(
    currentCellSize: Float,
    minSize: Float = 96f,
    maxSize: Float = 256f,
    onSizeChanged: (Float) -> Unit,
    onSizeFinalized: (Float) -> Unit
): Modifier = this.pointerInput(currentCellSize) {
    var accumulatedScale = 1f
    var startCellSize = currentCellSize
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        accumulatedScale = 1f
        startCellSize = currentCellSize
        var isPinching = false

        do {
            val event = awaitPointerEvent()
            val zoom = event.calculateZoom()
            if (event.changes.size >= 2) {
                isPinching = true
                accumulatedScale *= zoom
                val nextSize = (startCellSize * accumulatedScale).coerceIn(minSize, maxSize)
                onSizeChanged(nextSize)
                event.changes.forEach { it.consume() }
            }
        } while (event.changes.any { it.pressed })

        if (isPinching) {
            val finalSize = (startCellSize * accumulatedScale).coerceIn(minSize, maxSize)
            onSizeFinalized(finalSize)
        }
    }
}
