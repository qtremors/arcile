package dev.qtremors.arcile.core.ui.dialogs

import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.rememberArcileHaptics

/*
 * Every dialog's buttons. A dialog's one action is a filled [DialogConfirmButton] that names
 * what happens ("Rename", "Delete"); leaving, acknowledging or a lesser choice ("Cancel", "OK",
 * "Reset", "Discard") is a [DialogDismissButton]. A dialog that only informs uses a dismiss button
 * alone, in the confirm slot. Styling a dialog button any other way means changing it here, for
 * every dialog at once.
 */

/** The dialog's action, filled; red with a heavier haptic when it can't be undone. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DialogConfirmButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    destructive: Boolean = false
) {
    val haptics = rememberArcileHaptics()
    Button(
        onClick = {
            if (destructive) haptics.destructiveConfirm() else haptics.tap()
            onClick()
        },
        modifier = modifier,
        enabled = enabled,
        shapes = ButtonDefaults.shapes(),
        colors = if (destructive) {
            ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError
            )
        } else {
            ButtonDefaults.buttonColors()
        }
    ) {
        Text(text)
    }
}

/**
 * A text button: Cancel by default, or Close, OK, or a lesser choice beside the action such as
 * Reset; red when that choice throws work away, such as Discard.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DialogDismissButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    text: String = stringResource(R.string.cancel),
    enabled: Boolean = true,
    destructive: Boolean = false
) {
    val haptics = rememberArcileHaptics()
    TextButton(
        onClick = {
            haptics.tap()
            onClick()
        },
        modifier = modifier,
        enabled = enabled,
        shapes = ButtonDefaults.shapes(),
        colors = if (destructive) {
            ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
        } else {
            ButtonDefaults.textButtonColors()
        }
    ) {
        Text(text)
    }
}
