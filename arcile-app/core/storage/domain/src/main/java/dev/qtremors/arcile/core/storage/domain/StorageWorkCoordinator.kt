package dev.qtremors.arcile.core.storage.domain

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

interface StorageWorkCoordinator {
    val isMutationActive: StateFlow<Boolean>
    fun beginMutation()
    fun endMutation()
    suspend fun awaitLowPrioritySlot()
}

object NoOpStorageWorkCoordinator : StorageWorkCoordinator {
    private val inactive = MutableStateFlow(false)
    override val isMutationActive: StateFlow<Boolean> = inactive.asStateFlow()
    override fun beginMutation() = Unit
    override fun endMutation() = Unit
    override suspend fun awaitLowPrioritySlot() = Unit
}
