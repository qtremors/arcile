package dev.qtremors.arcile.core.ui

import android.content.Context
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult

/** Presents feedback consistently for the app shell and protected, session-owned screens. */
suspend fun SnackbarHostState.showArcileFeedback(context: Context, event: ArcileFeedbackEvent) {
    val actionLabel = event.actionLabel?.asString(context)
    val result = showSnackbar(
        message = event.message.asString(context),
        actionLabel = actionLabel,
        withDismissAction = false,
        // Four seconds is too short to notice and reach an Undo; actions get the long duration.
        duration = if (actionLabel != null) SnackbarDuration.Long else SnackbarDuration.Short
    )
    if (result == SnackbarResult.ActionPerformed) event.onAction?.invoke()
    else event.onDismiss?.invoke()
}
