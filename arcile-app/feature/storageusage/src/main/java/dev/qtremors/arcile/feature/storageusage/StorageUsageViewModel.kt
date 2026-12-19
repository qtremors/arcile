package dev.qtremors.arcile.feature.storageusage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.qtremors.arcile.core.operation.BulkFileOperationCoordinator
import dev.qtremors.arcile.core.operation.BulkFileOperationEvent
import dev.qtremors.arcile.core.operation.NoOpBulkFileOperationCoordinator
import dev.qtremors.arcile.core.storage.domain.StorageUsageScanner
import dev.qtremors.arcile.core.storage.domain.HomeAndUtilityPreferencesStore
import dev.qtremors.arcile.core.storage.domain.NoOpHomeAndUtilityPreferencesStore
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import dev.qtremors.arcile.core.storage.domain.VolumeRepository
import dev.qtremors.arcile.core.storage.domain.NoOpStorageMutationNotifier
import dev.qtremors.arcile.core.storage.domain.StorageMutationNotifier
import dev.qtremors.arcile.core.storage.domain.StorageKind
import dev.qtremors.arcile.core.storage.domain.StorageUsageNode
import dev.qtremors.arcile.core.storage.domain.StorageUsageScanState
import dev.qtremors.arcile.core.storage.domain.StorageVolume
import dev.qtremors.arcile.core.storage.domain.isIndexed
import dev.qtremors.arcile.core.presentation.UiText
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

internal data class StorageUsageUiState(
    val selectedVolumeId: String? = null,
    val rootVolume: StorageVolume? = null,
    val scanState: StorageUsageScanState = StorageUsageScanState.Idle,
    val currentRoot: StorageUsageNode? = null,
    val selectedNode: StorageUsageNode? = null,
    val breadcrumbs: List<StorageUsageNode> = emptyList(),
    val unavailableVolume: StorageVolume? = null,
    val error: UiText? = null,
    val isDrilledDown: Boolean = false
) {
    val volumeTotalBytes: Long get() = rootVolume?.totalBytes ?: 0L
    val volumeFreeBytes: Long get() = rootVolume?.freeBytes ?: 0L
}


@HiltViewModel
internal class StorageUsageViewModel @Inject constructor(
    private val volumeRepository: VolumeRepository,
    private val scanner: StorageUsageScanner,
    private val bulkFileOperationCoordinator: BulkFileOperationCoordinator = NoOpBulkFileOperationCoordinator,
    private val storageMutationNotifier: StorageMutationNotifier = NoOpStorageMutationNotifier,
    private val preferences: HomeAndUtilityPreferencesStore = NoOpHomeAndUtilityPreferencesStore
) : ViewModel() {

    private val _state = MutableStateFlow(StorageUsageUiState())
    val state: StateFlow<StorageUsageUiState> = _state.asStateFlow()

    val showSegmentLabels: StateFlow<Boolean> =
        preferences.usageMapLabels.stateIn(viewModelScope, SharingStarted.Eagerly, true)

    fun setShowSegmentLabels(shown: Boolean) {
        viewModelScope.launch { preferences.setUsageMapLabels(shown) }
    }

    private var scanJob: Job? = null
    private var isInitialScanTriggered = false

    init {
        observeVolumeChanges()
    }


    private fun observeVolumeChanges() {
        viewModelScope.launch {
            bulkFileOperationCoordinator.events.collect { event ->
                val request = (event as? BulkFileOperationEvent.Completed)?.request ?: return@collect
                if (request.type.changesStorageUsage) {
                    scanner.invalidateStorageUsage(request.sourcePaths)
                    refresh(forceScan = false)
                }
            }
        }
        viewModelScope.launch {
            storageMutationNotifier.events.collect { event ->
                scanner.invalidateStorageUsage(event.paths)
                refresh(forceScan = false)
            }
        }
    }


    fun load(selectedVolumeId: String?) {
        if (_state.value.selectedVolumeId == selectedVolumeId && _state.value.scanState !is StorageUsageScanState.Idle) {
            return
        }
        _state.update { StorageUsageUiState(selectedVolumeId = selectedVolumeId) }
        refresh(forceScan = false)
    }

    fun refresh(forceScan: Boolean = true) {
        scanJob?.cancel()
        scanJob = viewModelScope.launch {
            val volumes = volumeRepository.getStorageVolumes().getOrElse { error ->
                _state.update { it.copy(scanState = StorageUsageScanState.Error(error.message.orEmpty())) }
                return@launch
            }
            val selectedVolumeId = _state.value.selectedVolumeId
            val volume = selectVolume(volumes, selectedVolumeId)
            if (volume == null) {
                _state.update {
                    it.copy(
                        scanState = StorageUsageScanState.Error("No indexed storage volume is available"),
                        currentRoot = null,
                        selectedNode = null,
                        breadcrumbs = emptyList()
                    )
                }
                return@launch
            }
            if (!volume.kind.isIndexed) {
                _state.update {
                    it.copy(
                        rootVolume = volume,
                        unavailableVolume = volume,
                        scanState = StorageUsageScanState.Idle,
                        currentRoot = null,
                        selectedNode = null,
                        breadcrumbs = emptyList()
                    )
                }
                return@launch
            }

            if (forceScan) {
                scanner.invalidateStorageUsage(listOf(volume.path))
            }
            _state.update {
                it.copy(
                    rootVolume = volume,
                    unavailableVolume = null,
                    scanState = StorageUsageScanState.Loading(
                        dev.qtremors.arcile.core.storage.domain.StorageUsageScanProgress(volume.path, 0, 0L, null)
                    ),
                    currentRoot = null,
                    selectedNode = null,
                    breadcrumbs = emptyList()
                )
            }

            scanner.scanStorageUsage(volume.path).collect { scanState ->
                _state.update { current ->
                    when (scanState) {
                        is StorageUsageScanState.Loaded -> current.copy(
                            scanState = scanState,
                            currentRoot = scanState.root,
                            selectedNode = scanState.root,
                            breadcrumbs = listOf(scanState.root),
                            isDrilledDown = false
                        )
                        else -> current.copy(scanState = scanState)
                    }
                }
            }
        }
    }

    fun selectNode(node: StorageUsageNode) {
        _state.update { it.copy(selectedNode = node) }
    }

    fun drillInto(node: StorageUsageNode) {
        if (!node.isContainer || node.children.isEmpty()) {
            selectNode(node)
            return
        }
        _state.update {
            it.copy(
                currentRoot = node,
                selectedNode = node,
                breadcrumbs = appendBreadcrumb(it.breadcrumbs, node),
                isDrilledDown = true
            )
        }
    }

    fun navigateToBreadcrumb(index: Int) {
        val breadcrumbs = _state.value.breadcrumbs
        val node = breadcrumbs.getOrNull(index) ?: return
        _state.update {
            it.copy(
                currentRoot = node,
                selectedNode = node,
                breadcrumbs = breadcrumbs.take(index + 1),
                isDrilledDown = true
            )
        }
    }

    fun resetToOverview() {
        val root = _state.value.breadcrumbs.firstOrNull() ?: return
        _state.update {
            it.copy(
                currentRoot = root,
                selectedNode = root,
                breadcrumbs = listOf(root),
                isDrilledDown = false
            )
        }
    }


    fun cancelScan() {
        scanJob?.cancel()
        scanJob = null
        _state.update { it.copy(scanState = StorageUsageScanState.Idle) }
    }

    private fun selectVolume(volumes: List<StorageVolume>, selectedVolumeId: String?): StorageVolume? {
        selectedVolumeId?.let { requested ->
            return volumes.firstOrNull { it.id == requested }
        }
        return volumes.firstOrNull { it.isPrimary && it.kind.isIndexed }
            ?: volumes.firstOrNull { it.kind.isIndexed }
            ?: volumes.firstOrNull { it.kind == StorageKind.INTERNAL }
    }

    private fun appendBreadcrumb(
        breadcrumbs: List<StorageUsageNode>,
        node: StorageUsageNode
    ): List<StorageUsageNode> {
        val existingIndex = breadcrumbs.indexOfFirst { it.path == node.path }
        return if (existingIndex >= 0) {
            breadcrumbs.take(existingIndex + 1)
        } else {
            breadcrumbs + node
        }
    }
}
