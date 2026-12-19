package dev.qtremors.arcile.feature.storageusage.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class StorageShareLabelTest {
    @Test
    fun `small amounts read as under one percent instead of zero`() {
        assertEquals("<1%", storageShareLabel(34, 64_000_000_000))
        assertEquals("0%", storageShareLabel(0, 64_000_000_000))
        assertEquals("31%", storageShareLabel(20_000_000_000, 64_000_000_000))
        assertEquals("0%", storageShareLabel(10, 0))
    }
}
