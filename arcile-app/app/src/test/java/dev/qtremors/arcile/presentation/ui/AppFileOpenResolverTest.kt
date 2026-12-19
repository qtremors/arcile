package dev.qtremors.arcile.presentation.ui

import dev.qtremors.arcile.core.storage.domain.FileModel
import dev.qtremors.arcile.core.storage.domain.FileOpenBehavior
import dev.qtremors.arcile.core.storage.domain.FileOpenPreferences
import dev.qtremors.arcile.core.plugin.android.PluginCatalogEntry
import dev.qtremors.arcile.core.plugin.android.PluginFileResolution
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class AppFileOpenResolverTest {

    @Test
    fun `installed plugin launch handles file without fallback`() = runTest {
        val resolver = resolver(PluginFileResolution.Launched)

        val result = resolver.resolve("/storage/document.pdf", emptyList())

        assertSame(AppFileOpenResolution.Handled, result)
    }

    @Test
    fun `missing Arcile plugin falls back to external chooser`() = runTest {
        val catalogEntry = PluginCatalogEntry(
            name = "TIFF Viewer",
            packageName = "dev.example.viewer",
            supportedMimeTypes = setOf("image/tiff"),
            supportedExtensions = setOf("tiff"),
            available = true
        )
        val prompt = PluginFileResolution.Missing(catalogEntry)
        val resolver = resolver(prompt)

        val result = resolver.resolve("/storage/scan.tiff", emptyList())

        assertEquals(
            AppFileOpenResolution.External("/storage/scan.tiff", forceChooser = true),
            result
        )
    }

    @Test
    fun `browsable archive resolves to archive destination`() = runTest {
        val result = resolver().resolve("/storage/files.zip", emptyList())

        assertEquals(AppFileOpenResolution.BrowseArchive("/storage/files.zip"), result)
    }

    @Test
    fun `unsupported archive falls back to external chooser`() = runTest {
        val result = resolver().resolve("/storage/files.rar", emptyList())

        assertEquals(
            AppFileOpenResolution.External("/storage/files.rar", forceChooser = true),
            result
        )
    }

    @Test
    fun `image resolution keeps only unique image context paths`() = runTest {
        val files = listOf(
            file("/storage/a.jpg", "jpg", "image/jpeg"),
            file("/storage/folder", "", null, isDirectory = true),
            file("/storage/readme.txt", "txt", "text/plain"),
            file("/storage/a.jpg", "jpg", "image/jpeg"),
            file("/storage/b.png", "png", "image/png")
        )

        val result = resolver().resolve("/storage/a.jpg", files)

        assertEquals(
            AppFileOpenResolution.ViewImage(
                path = "/storage/a.jpg",
                contextPaths = listOf("/storage/a.jpg", "/storage/b.png")
            ),
            result
        )
    }

    @Test
    fun `pdf resolves to Arcile pdf viewer`() = runTest {
        val result = resolver().resolve("/storage/report.pdf", emptyList())

        assertEquals(AppFileOpenResolution.ViewPdf("/storage/report.pdf"), result)
    }

    @Test
    fun `video resolves to Arcile video viewer`() = runTest {
        val result = resolver().resolve("/storage/movie.mp4", emptyList())

        assertEquals(
            AppFileOpenResolution.ViewVideo(
                path = "/storage/movie.mp4",
                contextPaths = emptyList()
            ),
            result
        )
    }

    @Test
    fun `audio resolves to Arcile audio player`() = runTest {
        val result = resolver().resolve("/storage/song.mp3", emptyList())

        assertEquals(AppFileOpenResolution.ViewAudio("/storage/song.mp3"), result)
    }

    @Test
    fun `text and markdown files resolve to Arcile text editor`() = runTest {
        val txtResult = resolver().resolve("/storage/notes.txt", emptyList())
        val mdResult = resolver().resolve("/storage/readme.md", emptyList())

        assertEquals(AppFileOpenResolution.EditText("/storage/notes.txt"), txtResult)
        assertEquals(AppFileOpenResolution.EditText("/storage/readme.md"), mdResult)
    }

    @Test
    fun `external preference bypasses Arcile viewer for its file category`() = runTest {
        val resolver = AppFileOpenResolver(
            pluginGateway = PluginFileResolutionGateway { _, _, _ ->
                error("External preference should bypass plugin resolution")
            },
            fileOpenBehaviors = mapOf("Images" to FileOpenBehavior.EXTERNAL),
            mimeTypeForExtension = { "image/jpeg" }
        )

        val result = resolver.resolve("/storage/photo.jpg", emptyList())

        assertEquals(
            AppFileOpenResolution.External("/storage/photo.jpg", forceChooser = true),
            result
        )
    }

    @Test
    fun `external docs preference bypasses native pdf viewer`() = runTest {
        val resolver = AppFileOpenResolver(
            pluginGateway = PluginFileResolutionGateway { _, _, _ ->
                error("External preference should bypass plugin resolution")
            },
            fileOpenBehaviors = mapOf("Docs" to FileOpenBehavior.EXTERNAL),
            mimeTypeForExtension = { "application/pdf" }
        )

        val result = resolver.resolve("/storage/report.pdf", emptyList())

        assertEquals(
            AppFileOpenResolution.External("/storage/report.pdf", forceChooser = true),
            result
        )
    }

    @Test
    fun `extension choice overrides a category choice`() = runTest {
        val resolver = AppFileOpenResolver(
            pluginGateway = PluginFileResolutionGateway { _, _, _ -> PluginFileResolution.NotApplicable },
            fileOpenBehaviors = mapOf(
                "Images" to FileOpenBehavior.EXTERNAL,
                FileOpenPreferences.extensionKey("png") to FileOpenBehavior.ARCILE
            ),
            mimeTypeForExtension = { "image/${if (it == "jpg") "jpeg" else it}" }
        )

        assertEquals(
            AppFileOpenResolution.ViewImage("/storage/photo.png", emptyList()),
            resolver.resolve("/storage/photo.png", emptyList())
        )
        assertEquals(
            AppFileOpenResolution.External("/storage/photo.jpg", forceChooser = true),
            resolver.resolve("/storage/photo.jpg", emptyList())
        )
    }

    @Test
    fun `text and compound archive extension choices bypass Arcile`() = runTest {
        val resolver = AppFileOpenResolver(
            pluginGateway = PluginFileResolutionGateway { _, _, _ ->
                error("External extension choice should bypass plugin resolution")
            },
            fileOpenBehaviors = mapOf(
                FileOpenPreferences.extensionKey("md") to FileOpenBehavior.EXTERNAL,
                FileOpenPreferences.extensionKey("tar.gz") to FileOpenBehavior.EXTERNAL
            ),
            mimeTypeForExtension = { null }
        )

        assertEquals(
            AppFileOpenResolution.External("/storage/notes.md", forceChooser = true),
            resolver.resolve("/storage/notes.md", emptyList())
        )
        assertEquals(
            AppFileOpenResolution.External("/storage/files.tar.gz", forceChooser = true),
            resolver.resolve("/storage/files.tar.gz", emptyList())
        )
    }

    @Test
    fun `video resolution keeps only unique video context paths`() = runTest {
        val files = listOf(
            file("/storage/a.mp4", "mp4", "video/mp4"),
            file("/storage/folder", "", null, isDirectory = true),
            file("/storage/readme.txt", "txt", "text/plain"),
            file("/storage/a.mp4", "mp4", "video/mp4"),
            file("/storage/b.mkv", "mkv", "video/x-matroska")
        )

        val result = resolver().resolve("/storage/a.mp4", files)

        assertEquals(
            AppFileOpenResolution.ViewVideo(
                path = "/storage/a.mp4",
                contextPaths = listOf("/storage/a.mp4", "/storage/b.mkv")
            ),
            result
        )
    }

    @Test
    fun `apk and split apk files resolve to InstallApk resolution`() = runTest {
        val apkTypes = listOf("apk", "apks", "xapk", "apkm")
        for (ext in apkTypes) {
            val path = "/storage/app.$ext"
            val result = resolver().resolve(path, emptyList())
            assertEquals(AppFileOpenResolution.InstallApk(path), result)
        }
    }

    @Test
    fun `known metadata is forwarded to plugin gateway`() = runTest {
        var request: Triple<String, String?, String>? = null
        val resolver = AppFileOpenResolver(
            pluginGateway = PluginFileResolutionGateway { path, mimeType, extension ->
                request = Triple(path, mimeType, extension)
                PluginFileResolution.NotApplicable
            },
            mimeTypeForExtension = { error("Known MIME type should be used") }
        )

        resolver.resolve(
            path = "/storage/photo.unknown",
            surroundingFiles = listOf(file("/storage/photo.unknown", "JPG", "image/jpeg"))
        )

        assertEquals(Triple("/storage/photo.unknown", "image/jpeg", "jpg"), request)
        assertTrue(request != null)
    }

    @Test
    fun `file without extension opens in the editor when it reads as text`() = runTest {
        val resolver = resolver(fileHead = "Plain notes\nwith café\n".toByteArray())

        assertEquals(
            AppFileOpenResolution.EditText("/storage/README"),
            resolver.resolve("/storage/README", emptyList())
        )
    }

    @Test
    fun `file without extension goes to the chooser when it is binary or unreadable`() = runTest {
        val binary = resolver(fileHead = byteArrayOf(0x7F, 'E'.code.toByte(), 'L'.code.toByte(), 'F'.code.toByte(), 0, 1))
        val unreadable = resolver(fileHead = null)

        val expected = AppFileOpenResolution.External("/storage/blob", forceChooser = true)
        assertEquals(expected, binary.resolve("/storage/blob", emptyList()))
        assertEquals(expected, unreadable.resolve("/storage/blob", emptyList()))
    }

    @Test
    fun `text sniffing accepts a character cut at the end and rejects invalid UTF-8`() {
        val cut = "naïve ".toByteArray() + "日".toByteArray().copyOf(2)
        assertTrue(looksLikeText(cut))
        assertTrue(looksLikeText(ByteArray(0)))
        assertEquals(false, looksLikeText(byteArrayOf(0xC3.toByte(), 0x28)))
        assertEquals(false, looksLikeText("a\u0000b".toByteArray()))
    }

    private fun resolver(
        pluginResolution: PluginFileResolution = PluginFileResolution.NotApplicable,
        fileHead: ByteArray? = null
    ) = AppFileOpenResolver(
        pluginGateway = PluginFileResolutionGateway { _, _, _ -> pluginResolution },
        mimeTypeForExtension = { extension ->
            when (extension) {
                "jpg" -> "image/jpeg"
                "png" -> "image/png"
                "pdf" -> "application/pdf"
                else -> null
            }
        },
        readFileHead = { fileHead }
    )

    private fun file(
        path: String,
        extension: String,
        mimeType: String?,
        isDirectory: Boolean = false
    ) = FileModel(
        name = path.substringAfterLast('/'),
        reference = path,
        size = 1L,
        lastModified = 0L,
        isDirectory = isDirectory,
        extension = extension,
        mimeType = mimeType
    )
}
