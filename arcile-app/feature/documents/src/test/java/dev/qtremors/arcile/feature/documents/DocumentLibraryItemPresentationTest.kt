package dev.qtremors.arcile.feature.documents

import dev.qtremors.arcile.core.presentation.formatFileSize
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DocumentLibraryItemPresentationTest {

    @Test
    fun `grid mode produces single detail line with size and formatted date`() {
        val context = RuntimeEnvironment.getApplication()
        val size = 1048576L
        val lines = documentItemDetailLines(
            context = context,
            sizeBytes = size,
            lastModified = 1700000000000L,
            isGrid = true,
            dateFormatter = { "Nov 14, 2023" }
        )

        assertEquals(1, lines.size)
        assertEquals("${formatFileSize(context, size)} • Nov 14, 2023", lines[0])
    }

    @Test
    fun `list mode shows only the size because the date sits at the row end`() {
        val context = RuntimeEnvironment.getApplication()
        val size = 2048L
        val lines = documentItemDetailLines(
            context = context,
            sizeBytes = size,
            lastModified = 1700000000000L,
            isGrid = false,
            dateFormatter = { "Nov 14, 2023" }
        )

        assertEquals(listOf(formatFileSize(context, size)), lines)
    }
}
