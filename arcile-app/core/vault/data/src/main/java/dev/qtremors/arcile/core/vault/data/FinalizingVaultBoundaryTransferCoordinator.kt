package dev.qtremors.arcile.core.vault.data

import dev.qtremors.arcile.core.runtime.logging.AppLogger
import dev.qtremors.arcile.core.storage.domain.StorageMutationFinalizer
import dev.qtremors.arcile.core.vault.domain.VaultBatchResult
import dev.qtremors.arcile.core.vault.domain.VaultBoundaryTransferCoordinator
import dev.qtremors.arcile.core.vault.domain.VaultBoundaryTransferReservation
import dev.qtremors.arcile.core.vault.domain.VaultCancellationSignal
import dev.qtremors.arcile.core.vault.domain.VaultConflictResolver
import dev.qtremors.arcile.core.vault.domain.VaultExportRetry
import dev.qtremors.arcile.core.vault.domain.VaultItemResult
import dev.qtremors.arcile.core.vault.domain.VaultPlaintextUndo
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException

/**
 * Plaintext a vault writes or removes outside itself is a storage change like any copy: without this,
 * Arcile's index keeps the size it saw while the file was still empty, and Android never scans it.
 */
@Singleton
class FinalizingVaultBoundaryTransferCoordinator @Inject constructor(
    private val delegate: DefaultVaultBoundaryTransferCoordinator,
    private val finalizer: StorageMutationFinalizer
) : VaultBoundaryTransferCoordinator by delegate {

    override suspend fun exportToDestination(
        reservation: VaultBoundaryTransferReservation,
        destinationPath: String,
        move: Boolean,
        conflicts: VaultConflictResolver,
        cancellation: VaultCancellationSignal
    ): VaultBatchResult = delegate.exportToDestination(reservation, destinationPath, move, conflicts, cancellation)
        .also { finalize(it.items.mapNotNull(VaultItemResult::plaintextUndo)) }

    override suspend fun resumeExport(
        retry: VaultExportRetry,
        conflicts: VaultConflictResolver,
        cancellation: VaultCancellationSignal
    ): VaultItemResult = delegate.resumeExport(retry, conflicts, cancellation)
        .also { finalize(listOfNotNull(it.plaintextUndo)) }

    override suspend fun undoPlaintext(
        proofs: List<VaultPlaintextUndo>,
        cancellation: VaultCancellationSignal
    ): VaultBatchResult = delegate.undoPlaintext(proofs, cancellation)
        .also { finalize(proofs) }

    /** Trash owns its payloads and finalizes them itself, so only exported paths are passed on. */
    private suspend fun finalize(proofs: List<VaultPlaintextUndo>) {
        val paths = proofs.mapNotNull { (it as? PendingVaultPlaintextUndo)?.path }
        if (paths.isEmpty()) return
        // The transfer itself has finished; a failed refresh must not turn it into a failure.
        try {
            finalizer.finalize(paths)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (refreshFailed: Exception) {
            // Only the type: the message may name a plaintext path, which the vault never logs.
            AppLogger.w("VaultBoundary", "Storage refresh after a vault transfer failed: ${refreshFailed::class.java.simpleName}")
        }
    }
}
