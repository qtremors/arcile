package dev.qtremors.arcile.core.storage.domain

/**
 * Brings Arcile's index, its caches and Android's media store up to date for [paths] that changed outside
 * the storage layer's own operations, such as plaintext a vault exported. A folder path covers its contents.
 */
fun interface StorageMutationFinalizer {
    suspend fun finalize(paths: Collection<String>)
}
