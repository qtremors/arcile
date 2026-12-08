package dev.qtremors.arcile.core.ui

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import dev.qtremors.arcile.core.ui.theme.LocalHapticsEnabled
import kotlin.math.roundToInt

/**
 * Named haptic moments for Arcile. Every call is a no-op when haptics are off in Arcile's settings.
 *
 * Wraps [View.performHapticFeedback], so the system's own tuned effects and haptic setting apply.
 * Avoids KEYBOARD_TAP, which some devices tie to the keyboard vibration setting and silence.
 */
@Stable
class ArcileHaptics(private val view: View, private val enabled: Boolean) {

    /** A button, option or row was pressed. */
    fun tap() = perform(HapticFeedbackConstants.VIRTUAL_KEY)

    /** Selection mode started, or a long-press opened something. */
    fun selectionStart() = perform(HapticFeedbackConstants.LONG_PRESS)

    /** An item was added to or removed from a selection, or a choice changed. */
    fun selectionChanged() = perform(HapticFeedbackConstants.CONTEXT_CLICK)

    /** A switch or similar on/off control changed. */
    fun toggle(on: Boolean) = perform(
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE ->
                if (on) HapticFeedbackConstants.TOGGLE_ON else HapticFeedbackConstants.TOGGLE_OFF
            on -> HapticFeedbackConstants.VIRTUAL_KEY
            else -> HapticFeedbackConstants.CONTEXT_CLICK
        }
    )

    /** A slider landed on a new step, or a scrubbed label changed. Light enough to repeat quickly. */
    fun tick() = perform(
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
    )

    /** A drag crossed the point where letting go will act, such as pull to refresh. */
    fun threshold() = perform(
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            HapticFeedbackConstants.GESTURE_THRESHOLD_ACTIVATE
        } else {
            HapticFeedbackConstants.CONTEXT_CLICK
        }
    )

    /** Something was picked up to drag, such as the fast scrollbar thumb. */
    fun grab() = perform(
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            HapticFeedbackConstants.DRAG_START
        } else {
            HapticFeedbackConstants.CONTEXT_CLICK
        }
    )

    fun success() = perform(HapticFeedbackConstants.CONFIRM)

    fun error() = perform(HapticFeedbackConstants.REJECT)

    /** An irreversible action was confirmed; heavier on purpose. */
    fun destructiveConfirm() = perform(HapticFeedbackConstants.LONG_PRESS)

    fun toggleMenu() = perform(HapticFeedbackConstants.CONTEXT_CLICK)

    private fun perform(constant: Int) {
        if (enabled) view.performHapticFeedback(constant)
    }
}

@Composable
fun rememberArcileHaptics(): ArcileHaptics {
    val view = LocalView.current
    val enabled = LocalHapticsEnabled.current
    return remember(view, enabled) { ArcileHaptics(view, enabled) }
}

/** A button click that plays the app's tap first; official buttons have no haptic of their own. */
@Composable
fun withTapHaptic(onClick: () -> Unit): () -> Unit {
    val haptics = rememberArcileHaptics()
    return {
        haptics.tap()
        onClick()
    }
}

/** Ticks each time a stepped slider moves to a new step; [ArcileSlider] calls it. The first composition is silent. */
@Composable
internal fun SliderStepHaptics(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int
) {
    val haptics = rememberArcileHaptics()
    val span = valueRange.endInclusive - valueRange.start
    val segments = steps + 1
    val step = if (span <= 0f || steps < 0) 0 else {
        (((value - valueRange.start) / span).coerceIn(0f, 1f) * segments).roundToInt()
    }
    // A new range or step count (such as switching list and grid) starts fresh instead of ticking.
    val lastStep = remember(valueRange, steps) { intArrayOf(step) }
    LaunchedEffect(step) {
        if (lastStep[0] != step) {
            lastStep[0] = step
            haptics.tick()
        }
    }
}
