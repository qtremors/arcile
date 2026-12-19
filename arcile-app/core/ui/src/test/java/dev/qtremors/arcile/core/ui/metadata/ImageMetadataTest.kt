package dev.qtremors.arcile.core.ui.metadata

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ImageMetadataTest {
    @Test
    fun `detail rows include content uri image metadata`() {
        val metadata = VisualMediaMetadata(
            path = "content://example/photo",
            size = 4096L,
            mimeType = "image/jpeg",
            width = 4000,
            height = 3000,
            megapixel = 12.0,
            cameraMaker = "Google",
            cameraModel = "Pixel",
            lensModel = null,
            iso = null,
            exposureTime = null,
            fNumber = null,
            focalLength = null,
            whiteBalance = null,
            flash = null,
            dateTaken = "2026:06:21 10:00:00",
            latitude = null,
            longitude = null,
            altitude = null
        )

        val rows = buildMediaMetadataDetailRows(
            title = "photo.jpg",
            reference = "content://example/photo",
            size = 4096L,
            lastModifiedText = null,
            mimeType = "image/jpeg",
            extension = "jpg",
            metadata = metadata,
            labels = labels,
            isUriReference = true,
            context = RuntimeEnvironment.getApplication()
        )

        assertEquals("photo.jpg", rows.valueFor("Title"))
        assertEquals("2026:06:21 10:00:00", rows.valueFor("Date taken"))
        assertEquals("4000 × 3000", rows.valueFor("Resolution"))
        assertEquals("4:3", rows.valueFor("Aspect ratio"))
        assertEquals("4.1 kB", rows.valueFor("Size"))
        assertEquals("content://example/photo", rows.valueFor("URI"))
        assertEquals("image/jpeg", rows.valueFor("MIME type"))
        assertEquals("JPG", rows.valueFor("Extension"))
        assertNull(rows.valueFor("Path"))
    }

    @Test
    fun `detail rows omit resolution when metadata is missing`() {
        val rows = buildMediaMetadataDetailRows(
            title = "photo",
            reference = "/storage/emulated/0/photo",
            size = 0L,
            lastModifiedText = null,
            mimeType = null,
            extension = null,
            metadata = null,
            labels = labels,
            context = RuntimeEnvironment.getApplication()
        )

        assertEquals("0 B", rows.valueFor("Size"))
        assertEquals("/storage/emulated/0/photo", rows.valueFor("Path"))
        assertNull(rows.valueFor("Resolution"))
        assertNull(rows.valueFor("Aspect ratio"))
    }

    @Test
    fun `aspect ratio is reduced using exact dimensions`() {
        assertEquals("16:9", formatMediaAspectRatio(3840, 2160))
        assertEquals("9:16", formatMediaAspectRatio(1080, 1920))
        assertEquals("3.32:1", formatMediaAspectRatio(1053, 317))
        assertEquals("16:9", formatMediaAspectRatio(854, 480))
        assertEquals("9:16", formatMediaAspectRatio(480, 854))
        assertEquals("12:5", formatMediaAspectRatio(3840, 1600))
        assertEquals("2.39:1", formatMediaAspectRatio(1920, 803))
        assertNull(formatMediaAspectRatio(0, 1080))
    }

    @Test
    fun `exif and container dates parse to the same instant`() {
        val utc = java.util.TimeZone.getTimeZone("UTC")
        val expected = 1_220_460_735_000L // 2008-09-03 16:52:15 UTC
        assertEquals(expected, parseExifDateTime("2008:09:03 16:52:15", utc))
        assertEquals(expected, parseExifDateTime("2008-09-03 16:52:15", utc))
        assertEquals(expected, parseExifDateTime("20080903T165215.000Z"))
        assertNull(parseExifDateTime("sometime"))
    }

    @Test
    fun `coordinates drop float noise`() {
        assertEquals("72.87", formatCoordinate(72.86999999999999))
        assertEquals("-33.86514", formatCoordinate(-33.8651431))
        assertEquals("73.82", formatCoordinate(73.819997))
        assertEquals("19", formatCoordinate(19.0))
    }

    @Test
    fun `camera device does not repeat a make the model already names`() {
        assertEquals("Pixel 7", cameraDeviceLabel("Pixel", "Pixel 7"))
        assertEquals("Canon EOS R5", cameraDeviceLabel("Canon", "EOS R5"))
        assertEquals("NIKON D750", cameraDeviceLabel("nikon", "NIKON D750"))
        assertEquals("Sony", cameraDeviceLabel(" Sony ", null))
        assertNull(cameraDeviceLabel(null, " "))
    }
}

private val labels = MediaMetadataDetailLabels(
    title = "Title",
    date = "Date",
    dateTaken = "Date taken",
    resolution = "Resolution",
    size = "Size",
    uri = "URI",
    path = "Path",
    mimeType = "MIME type",
    extension = "Extension",
    aspectRatio = "Aspect ratio"
)

private fun List<MediaMetadataDetailRow>.valueFor(label: String): String? =
    firstOrNull { it.label == label }?.value
