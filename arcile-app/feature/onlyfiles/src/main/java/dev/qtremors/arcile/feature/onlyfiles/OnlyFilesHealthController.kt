package dev.qtremors.arcile.feature.onlyfiles

import dev.qtremors.arcile.core.vault.domain.VaultHealthMode
import dev.qtremors.arcile.core.vault.domain.VaultHealthService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** Health check, transaction recovery and leftover cleanup for the open vault. */
internal class OnlyFilesHealthController(
    private val health: VaultHealthService,
    private val state: MutableStateFlow<OnlyFilesUiState>,
    private val runBusy: (suspend () -> Unit) -> Unit,
    private val reload: () -> Unit,
    private val showError: (Throwable) -> Unit
) {
    fun verify(mode: VaultHealthMode) {
        val mount = state.value
        val id = mount.selectedVaultId ?: return
        runBusy { publish(mount.mountGeneration, health.verify(id, mode)) }
    }

    fun dismiss() = state.update { it.copy(healthReport = null) }

    fun recoverTransactions() {
        val mount = state.value
        val id = mount.selectedVaultId ?: return
        if (mount.healthReport?.issues?.none { it.code == PENDING_TRANSACTION } != false) return
        runBusy {
            health.recoverTransactions(id).fold(
                onSuccess = {
                    if (state.value.mountGeneration == mount.mountGeneration) {
                        reload()
                        publish(mount.mountGeneration, health.verify(id, VaultHealthMode.QUICK))
                    }
                },
                onFailure = showError
            )
        }
    }

    /** Deletes the leftovers the shown report found; the repository re-checks them before deleting. */
    fun cleanUpLeftovers() {
        val mount = state.value
        val id = mount.selectedVaultId ?: return
        val report = mount.healthReport ?: return
        if (report.orphanObjectIds.isEmpty()) return
        runBusy {
            health.cleanupOrphans(id, report.orphanObjectIds).fold(
                onSuccess = { publish(mount.mountGeneration, health.verify(id, report.mode)) },
                onFailure = showError
            )
        }
    }

    private fun publish(mountGeneration: Long, result: Result<dev.qtremors.arcile.core.vault.domain.VaultHealthReport>) {
        result.fold(
            onSuccess = { report ->
                state.update { if (it.mountGeneration == mountGeneration) it.copy(healthReport = report) else it }
            },
            onFailure = showError
        )
    }

    private companion object {
        const val PENDING_TRANSACTION = "pending_transaction"
    }
}
