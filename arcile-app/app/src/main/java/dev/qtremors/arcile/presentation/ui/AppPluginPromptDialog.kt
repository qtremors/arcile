package dev.qtremors.arcile.presentation.ui

import dev.qtremors.arcile.core.ui.dialogs.DialogConfirmButton
import dev.qtremors.arcile.core.ui.dialogs.DialogDismissButton
import dev.qtremors.arcile.core.ui.dialogs.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import dev.qtremors.arcile.core.plugin.android.PluginFileResolution
import dev.qtremors.arcile.core.plugin.android.PluginManager
import dev.qtremors.arcile.core.ui.R

@Composable
internal fun AppPluginPromptDialog(
    prompt: PluginFileResolution?,
    onDismiss: () -> Unit
) {
    val uriHandler = LocalUriHandler.current
    when (prompt) {
        is PluginFileResolution.Missing -> AlertDialog(
            onDismissRequest = onDismiss,
            title = {
                Text(stringResource(R.string.plugin_missing_title, prompt.catalogEntry.name))
            },
            text = {
                Text(stringResource(R.string.plugin_missing_message, prompt.catalogEntry.name))
            },
            confirmButton = {
                DialogConfirmButton(
                    text = stringResource(R.string.install),
                    onClick = {
                        onDismiss()
                        uriHandler.openUri(PluginManager.RELEASES_URL)
                    }
                )
            },
            dismissButton = { DialogDismissButton(onClick = onDismiss) }
        )

        is PluginFileResolution.Incompatible -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(R.string.plugin_incompatible_title)) },
            text = {
                Text(stringResource(R.string.plugin_incompatible_message, prompt.plugin.name))
            },
            confirmButton = {
                DialogConfirmButton(
                    text = stringResource(R.string.view_releases),
                    onClick = {
                        onDismiss()
                        uriHandler.openUri(PluginManager.RELEASES_URL)
                    }
                )
            },
            dismissButton = { DialogDismissButton(onClick = onDismiss) }
        )

        else -> Unit
    }
}
