package dev.qtremors.arcile.feature.browser

import dev.qtremors.arcile.core.storage.domain.QuickAccessItem
import dev.qtremors.arcile.core.storage.domain.QuickAccessPreferencesStore
import dev.qtremors.arcile.core.storage.domain.QuickAccessType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BrowserQuickAccessViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `pinning browser folder adds it to Quick Access but not Home`() = runTest(dispatcher) {
        val store = RecordingQuickAccessStore()
        val viewModel = BrowserQuickAccessViewModel(store)

        viewModel.addCustomFolder("/storage/Documents", "Documents")
        advanceUntilIdle()

        val item = store.added.single()
        assertTrue(item.id.startsWith("custom_"))
        assertEquals("Documents", item.label)
        assertEquals("/storage/Documents", item.targetReference)
        assertEquals(QuickAccessType.CUSTOM, item.type)
        assertFalse(item.isPinned)
        assertTrue(item.isEnabled)
    }

    @Test
    fun `a file pins as a file shortcut and a second toggle unpins it`() = runTest(dispatcher) {
        val store = RecordingQuickAccessStore()
        val viewModel = BrowserQuickAccessViewModel(store)

        viewModel.togglePin("/storage/Documents/notes.txt", "notes.txt", isDirectory = false)
        advanceUntilIdle()
        val item = store.items.value.single()
        assertEquals(QuickAccessType.FILE, item.type)
        assertFalse(item.isPinned)

        viewModel.togglePin("/storage/Documents/notes.txt", "notes.txt", isDirectory = false)
        advanceUntilIdle()
        assertTrue(store.items.value.isEmpty())
    }
}

private class RecordingQuickAccessStore : QuickAccessPreferencesStore {
    val items = MutableStateFlow<List<QuickAccessItem>>(emptyList())
    override val quickAccessItems: Flow<List<QuickAccessItem>> = items
    val added = mutableListOf<QuickAccessItem>()

    override suspend fun updateItems(items: List<QuickAccessItem>) = Unit

    override suspend fun addItem(item: QuickAccessItem) {
        added += item
        items.value = items.value + item
    }

    override suspend fun removeItem(id: String) {
        items.value = items.value.filterNot { it.id == id }
    }
}
