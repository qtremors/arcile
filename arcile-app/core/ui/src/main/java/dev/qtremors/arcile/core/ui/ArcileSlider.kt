package dev.qtremors.arcile.core.ui

import androidx.annotation.IntRange
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.RangeSliderState
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier

/**
 * Arcile's slider: the state-based Material slider behind the familiar value-based parameters.
 *
 * Material deprecated `Slider(value, ...)`; this keeps that shape for callers and builds it the
 * same way the deprecated overload did (state kept per steps and range, then set from [value] on
 * every composition, so outside changes still move the thumb). Stepped sliders tick on each step.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArcileSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    @IntRange(from = 0) steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    colors: SliderColors = SliderDefaults.colors(),
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
) {
    val state = remember(steps, valueRange) { SliderState(value, steps, valueRange) }
    state.value = value
    if (steps > 0) SliderStepHaptics(value = value, valueRange = valueRange, steps = steps)
    Slider(
        state = state,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        onValueChangeFinished = onValueChangeFinished,
        colors = colors,
        interactionSource = interactionSource
    )
}

/** Two-thumb counterpart of [ArcileSlider], built the same way. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArcileRangeSlider(
    value: ClosedFloatingPointRange<Float>,
    onValueChange: (ClosedFloatingPointRange<Float>) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    @IntRange(from = 0) steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    colors: SliderColors = SliderDefaults.colors()
) {
    val startThumbInteractionSource = remember { MutableInteractionSource() }
    val endThumbInteractionSource = remember { MutableInteractionSource() }
    val state = remember(steps, valueRange) {
        RangeSliderState(value.start, value.endInclusive, steps, valueRange)
    }
    state.startValue = value.start
    state.endValue = value.endInclusive
    RangeSlider(
        state = state,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        onValueChangeFinished = onValueChangeFinished,
        colors = colors,
        startThumbInteractionSource = startThumbInteractionSource,
        endThumbInteractionSource = endThumbInteractionSource
    )
}
