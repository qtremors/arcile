package dev.qtremors.arcile.feature.onlyfiles

import dev.qtremors.arcile.core.vault.domain.OnlyFilesVaultFormat
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Whether a folder is a vault or a vault backup, which share one layout. Pickers that take an existing
 * vault or backup only enable their button here, so a wrong folder can't end in an error.
 */
internal suspend fun isVaultFolder(path: String): Boolean = withContext(Dispatchers.IO) {
    File(path, OnlyFilesVaultFormat.PRIMARY_FILE).isFile
}
