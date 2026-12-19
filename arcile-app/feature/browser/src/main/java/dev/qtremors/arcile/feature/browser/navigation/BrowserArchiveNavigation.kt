package dev.qtremors.arcile.feature.browser.navigation

import dev.qtremors.arcile.core.presentation.UiText
import dev.qtremors.arcile.core.storage.domain.ArchiveNameEncoding
import dev.qtremors.arcile.core.storage.domain.storageParentPath
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.feature.browser.ArchivePasswordAction
import dev.qtremors.arcile.feature.browser.BrowserArchiveContext
import dev.qtremors.arcile.feature.browser.withUpdatedDisplayState
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toPersistentList
import kotlinx.collections.immutable.toPersistentMap
import kotlinx.coroutines.launch

internal fun BrowserNavigationController.openArchive(
    archivePath: String,
    entryPrefix: String? = null,
    seedHistory: Boolean = true,
    isRootStorageScope: Boolean = state.value.isRootStorageScope
) {
    val volume = if (isRootStorageScope) null else findVolumeForPath(archivePath)
    if (volume == null && !isRootStorageScope) {
        openFileBrowser(errorMessage = UiText.StringResource(R.string.error_storage_for_path_unavailable))
        return
    }
    navigationPersistence.clear()
    val parent = storageParentPath(archivePath)
    if (seedHistory && !parent.isNullOrBlank()) {
        navigationPersistence.push(BrowserHistoryEntry.Directory(parent, isRootStorageScope))
    }
    loadArchiveEntries(
        archivePath = archivePath,
        entryPrefix = entryPrefix,
        password = state.value.archiveContext
            ?.takeIf { it.archivePath == archivePath }
            ?.password,
        nameEncoding = state.value.archiveContext
            ?.takeIf { it.archivePath == archivePath }
            ?.nameEncoding
            ?: ArchiveNameEncoding.UTF_8,
        pushHistory = false,
        isRootStorageScope = isRootStorageScope
    )
}

/** Opens an archive staged out of the current one; Back from its root returns to the outer archive. */
internal fun BrowserNavigationController.openNestedArchive(stagedPath: String) {
    val outer = state.value.archiveContext ?: return
    navigationPersistence.push(BrowserHistoryEntry.Archive(outer.archivePath, outer.entryPrefix, outer.nestedInPath))
    loadArchiveEntries(
        archivePath = stagedPath,
        entryPrefix = null,
        password = null,
        nameEncoding = ArchiveNameEncoding.UTF_8,
        pushHistory = false,
        nestedInPath = outer.nestedInPath ?: outer.archivePath
    )
}

internal fun BrowserNavigationController.submitArchivePassword(password: String) {
    val archive = state.value.archiveContext ?: return
    loadArchiveEntries(
        archivePath = archive.archivePath,
        entryPrefix = archive.entryPrefix,
        password = password,
        nameEncoding = archive.nameEncoding,
        pushHistory = false,
        isRootStorageScope = state.value.isRootStorageScope
    )
}

internal fun BrowserNavigationController.openArchiveFolder(entryPrefix: String) {
    val archive = state.value.archiveContext ?: return
    loadArchiveEntries(
        archivePath = archive.archivePath,
        entryPrefix = entryPrefix,
        password = archive.password,
        nameEncoding = archive.nameEncoding,
        pushHistory = true,
        isRootStorageScope = state.value.isRootStorageScope
    )
}

internal fun BrowserNavigationController.loadArchiveEntries(
    archivePath: String,
    entryPrefix: String?,
    password: String?,
    nameEncoding: ArchiveNameEncoding,
    pushHistory: Boolean,
    isRootStorageScope: Boolean = state.value.isRootStorageScope,
    nestedInPath: String? = state.value.archiveContext?.takeIf { it.archivePath == archivePath }?.nestedInPath
) {
    val previous = state.value.archiveContext
    val generation = nextLoadGeneration()
    if (pushHistory && previous?.entryPrefix != entryPrefix) {
        navigationPersistence.push(
            BrowserHistoryEntry.Archive(
                archivePath = previous?.archivePath ?: archivePath,
                entryPrefix = previous?.entryPrefix,
                nestedInPath = previous?.nestedInPath
            )
        )
    }
    val volume = if (isRootStorageScope) null else findVolumeForPath(archivePath)
    onLocationChanged()
    fileBrowserRepository.cancelFolderStatsOutside(archivePath)
    update {
        it.withValues(
            archiveContext = BrowserArchiveContext(
                archivePath = archivePath,
                entryPrefix = entryPrefix,
                password = password,
                nameEncoding = nameEncoding,
                entries = previous?.takeIf { context ->
                    context.archivePath == archivePath
                }?.entries.orEmpty(),
                nestedInPath = nestedInPath
            ),
            currentPath = archivePath,
            currentVolumeId = volume?.id,
            isRootStorageScope = isRootStorageScope,
            isVolumeRootScreen = false,
            isCategoryScreen = false,
            activeCategoryName = "",
            selectedFolderTabPath = null,
            files = persistentListOf(),
            folderStatsByPath = persistentMapOf(),
            folderStatsLoadingPaths = persistentSetOf(),
            isLoading = true,
            error = null
        ).withUpdatedDisplayState()
    }
    saveNavStateIfActive(generation)
    activeLoadJob = viewModelScope.launch {
        archiveRepository.listArchiveEntries(archivePath, password, nameEncoding)
            .onSuccess { entries ->
                if (!isActiveLoad(generation)) return@onSuccess
                update {
                    it.withValues(
                        isLoading = false,
                        isPullToRefreshing = false,
                        archiveContext = BrowserArchiveContext(
                            archivePath = archivePath,
                            entryPrefix = entryPrefix,
                            password = password,
                            nameEncoding = nameEncoding,
                            entries = entries,
                            nestedInPath = nestedInPath
                        ),
                        files = BrowserArchiveListingMapper.map(
                            archivePath,
                            entries,
                            entryPrefix
                        ).toPersistentList(),
                        folderStatsByPath = BrowserArchiveListingMapper.folderStats(
                            archivePath,
                            entries,
                            entryPrefix
                        ).toPersistentMap()
                    ).withUpdatedDisplayState()
                }
                saveNavStateIfActive(generation)
            }
            .onFailure { error ->
                if (!isActiveLoad(generation)) return@onFailure
                val passwordError = error.isArchivePasswordError()
                update {
                    it.withValues(
                        isLoading = false,
                        isPullToRefreshing = false,
                        archiveContext = BrowserArchiveContext(
                            archivePath = archivePath,
                            entryPrefix = entryPrefix,
                            password = password,
                            nameEncoding = nameEncoding,
                            entries = previous?.entries.orEmpty(),
                            passwordRequired = passwordError,
                            locked = passwordError,
                            unreadable = !passwordError,
                            pendingPasswordAction = ArchivePasswordAction.OPEN,
                            nestedInPath = nestedInPath
                        ),
                        // The archive's empty state explains both cases in place.
                        error = null
                    ).withUpdatedDisplayState()
                }
            }
    }
}

private fun Throwable.isArchivePasswordError(): Boolean =
    message.orEmpty().contains("password", ignoreCase = true) ||
        message.orEmpty().contains("encrypted", ignoreCase = true)
