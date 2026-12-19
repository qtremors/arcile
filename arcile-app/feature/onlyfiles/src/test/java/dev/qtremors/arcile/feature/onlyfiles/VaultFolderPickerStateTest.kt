package dev.qtremors.arcile.feature.onlyfiles

import dev.qtremors.arcile.core.storage.domain.SaveDestinationDirectory
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VaultFolderPickerStateTest {
    private val folder = SaveDestinationDirectory("/storage/emulated/0/Chosen", "Chosen", canSave = true)

    @Test fun `a new vault can go in any writable folder`() {
        assertTrue(VaultFolderPickerState(VaultFolderPickerMode.CREATE, folder).canChoose)
    }

    @Test fun `add existing only takes a folder that is a vault`() {
        assertFalse(VaultFolderPickerState(VaultFolderPickerMode.ATTACH, folder).canChoose)
        assertTrue(VaultFolderPickerState(VaultFolderPickerMode.ATTACH, folder, holdsVault = true).canChoose)
    }

    @Test fun `nothing can be chosen at the storage list or while loading`() {
        assertFalse(VaultFolderPickerState(VaultFolderPickerMode.CREATE).canChoose)
        assertFalse(VaultFolderPickerState(VaultFolderPickerMode.CREATE, folder, isLoading = true).canChoose)
    }
}

class OnlyFilesLocalPickerStateTest {
    private val folder = SaveDestinationDirectory("/storage/emulated/0/Chosen", "Chosen", canSave = true)

    @Test fun `a restore only takes a folder that is a backup`() {
        assertFalse(OnlyFilesLocalPickerState(OnlyFilesLocalPickerMode.BACKUP_SOURCE, folder).canChoose)
        assertTrue(OnlyFilesLocalPickerState(OnlyFilesLocalPickerMode.BACKUP_SOURCE, folder, holdsBackup = true).canChoose)
    }

    @Test fun `importing a folder takes any folder`() {
        assertTrue(OnlyFilesLocalPickerState(OnlyFilesLocalPickerMode.IMPORT_FOLDER, folder).canChoose)
    }
}
