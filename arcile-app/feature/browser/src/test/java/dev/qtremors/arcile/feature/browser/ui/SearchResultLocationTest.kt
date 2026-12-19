package dev.qtremors.arcile.feature.browser.ui

import dev.qtremors.arcile.core.storage.domain.StorageVolume
import org.junit.Assert.assertEquals
import org.junit.Test

class SearchResultLocationTest {
    private val internal = StorageVolume(
        id = "primary", storageKey = "primary", name = "Internal Storage", path = "/storage/emulated/0",
        totalBytes = 0L, freeBytes = 0L, isPrimary = true, isRemovable = false
    )
    private val volumes = listOf(internal)

    @Test
    fun `results below the searched folder show the folders between`() {
        assertEquals(
            "Ops/Target",
            searchResultLocation("/storage/emulated/0/ArcileTest/Ops/Target/a.txt", "/storage/emulated/0/ArcileTest", volumes)
        )
    }

    @Test
    fun `results directly in the searched folder show its name`() {
        assertEquals("ArcileTest", searchResultLocation("/storage/emulated/0/ArcileTest/a.txt", "/storage/emulated/0/ArcileTest", volumes))
        assertEquals("Internal Storage", searchResultLocation("/storage/emulated/0/a.txt", "/storage/emulated/0", volumes))
    }

    @Test
    fun `results outside the searched folder are placed within their storage`() {
        assertEquals("Download", searchResultLocation("/storage/emulated/0/Download/a.txt", "/", volumes))
        assertEquals("Internal Storage", searchResultLocation("/storage/emulated/0/a.txt", "/", volumes))
    }
}
