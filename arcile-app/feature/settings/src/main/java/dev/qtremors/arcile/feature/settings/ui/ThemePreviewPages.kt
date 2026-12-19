package dev.qtremors.arcile.feature.settings.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.ui.theme.CategoryColors
import kotlin.math.cos
import kotlin.math.sin

/**
 * The preview: Home, a folder in Browse and the storage Usage Map, drawn from the real screens
 * in this window's own proportions and with the layouts Arcile uses at its width: phone pages,
 * the navigation rail on medium windows (open foldables, portrait tablets), and two panes on
 * expanded ones.
 */
@Composable
internal fun ThemePreviewPages(
    scheme: ColorScheme,
    categories: CategoryColors,
    modifier: Modifier = Modifier
) {
    val window = LocalWindowInfo.current.containerSize
    val screen = with(LocalDensity.current) {
        PreviewScreen.of(window.width.toDp().value, window.height.toDp().value)
    }
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val gap = 16.dp
        val aspect = screen.h / screen.w
        // Three pages always; as tall as reads well, narrower windows give taller pages.
        val pageWidth = minOf(PageMaxHeight / aspect, (maxWidth - gap * 2) / 3)
        val page = Modifier.size(pageWidth, pageWidth * aspect)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally)
        ) {
            PreviewPage(scheme, screen, page) { homePage(scheme, categories) }
            PreviewPage(scheme, screen, page) { browsePage(scheme) }
            PreviewPage(scheme, screen, page) { usageMapPage(scheme) }
        }
    }
}

private val PageShape = RoundedCornerShape(14.dp)
private val PageMaxHeight = 200.dp

/** Arcile's window classes, with the same breakpoints its own layouts switch at. */
private enum class WindowClass { COMPACT, MEDIUM, EXPANDED }

/**
 * The screen a page stands for, in dp. Layout positions below come from real captures:
 * a 432 dp phone, an 800 dp portrait tablet and a 1280 dp landscape one.
 */
private class PreviewScreen(val w: Float, val h: Float) {
    val windowClass = when {
        w < 600f -> WindowClass.COMPACT
        w < 840f -> WindowClass.MEDIUM
        else -> WindowClass.EXPANDED
    }
    val rail = windowClass != WindowClass.COMPACT
    val expanded = windowClass == WindowClass.EXPANDED

    /** Center line of the top bar buttons; landscape windows have a shorter status bar. */
    val barY = when {
        expanded && w > h -> 55f
        rail -> 90f
        else -> 78f
    }

    /** Where page content starts: after the rail when there is one. */
    val left = if (rail) RailX + 64f else 16f
    val right = w - 16f

    /** Expanded panes set their titles in from the content edge. */
    val headerInset = if (expanded) 58f else 0f

    companion object {
        const val RailX = 48f

        /** A window that reports no size (tests, first frame) is drawn as a phone. */
        fun of(width: Float, height: Float): PreviewScreen {
            if (width <= 0f || height <= 0f) return PreviewScreen(432f, 984f)
            return PreviewScreen(width, width * (height / width).coerceIn(0.4f, 2.4f))
        }
    }
}

@Composable
private fun PreviewPage(
    scheme: ColorScheme,
    screen: PreviewScreen,
    modifier: Modifier,
    draw: ScreenScope.() -> Unit
) {
    Canvas(
        modifier = modifier
            .clip(PageShape)
            .background(scheme.surface)
            .border(1.dp, scheme.outlineVariant, PageShape)
    ) {
        ScreenScope(this, size.width / screen.w, screen).draw()
    }
}

/** Drawing in the real screen's dp: [k] turns one of them into pixels on the page. */
private class ScreenScope(val scope: DrawScope, val k: Float, val screen: PreviewScreen) {
    fun box(color: Color, x: Float, y: Float, w: Float, h: Float, r: Float = 0f) =
        scope.drawRoundRect(color, Offset(x * k, y * k), Size(w * k, h * k), CornerRadius(r * k))

    /** A line of text, centered on [cy]. */
    fun text(color: Color, x: Float, cy: Float, w: Float, h: Float = 10f) = box(color, x, cy - h / 2, w, h, h / 2)

    fun circle(color: Color, cx: Float, cy: Float, r: Float) = scope.drawCircle(color, r * k, Offset(cx * k, cy * k))

    fun ring(color: Color, cx: Float, cy: Float, r: Float, width: Float) =
        scope.drawCircle(color, r * k, Offset(cx * k, cy * k), style = Stroke(width * k))

    fun line(color: Color, x1: Float, y1: Float, x2: Float, y2: Float, width: Float = 2.5f) =
        scope.drawLine(color, Offset(x1 * k, y1 * k), Offset(x2 * k, y2 * k), width * k)

    /** A filled slice of a ring around ([cx], [cy]). */
    fun slice(color: Color, cx: Float, cy: Float, inner: Float, outer: Float, start: Float, sweep: Float) {
        val path = Path().apply {
            arcTo(Rect(Offset(cx * k, cy * k), outer * k), start, sweep, forceMoveTo = true)
            arcTo(Rect(Offset(cx * k, cy * k), inner * k), start + sweep, -sweep, forceMoveTo = false)
            close()
        }
        scope.drawPath(path, color)
    }

    /** A rounded rectangle with its own top and bottom radii, for connected rows. */
    fun segment(color: Color, x: Float, y: Float, w: Float, h: Float, top: Float, bottom: Float) {
        val path = Path().apply {
            addRoundRect(
                RoundRect(
                    Rect(Offset(x * k, y * k), Size(w * k, h * k)),
                    topLeft = CornerRadius(top * k), topRight = CornerRadius(top * k),
                    bottomLeft = CornerRadius(bottom * k), bottomRight = CornerRadius(bottom * k)
                )
            )
        }
        scope.drawPath(path, color)
    }
}

/** Round top bar buttons, as the screens have them: a glyph on a surfaceContainer circle. */
private fun ScreenScope.barButton(scheme: ColorScheme, cx: Float) {
    circle(scheme.surfaceContainer, cx, screen.barY, 24f)
    circle(scheme.onSurface, cx, screen.barY, 4f)
}

private fun ScreenScope.backArrow(scheme: ColorScheme, cx: Float) {
    val y = screen.barY
    line(scheme.onSurface, cx - 10f, y, cx + 10f, y)
    line(scheme.onSurface, cx - 10f, y, cx - 2f, y - 8f)
    line(scheme.onSurface, cx - 10f, y, cx - 2f, y + 8f)
}

/** The profile button: a picture in a ring. */
private fun ScreenScope.profile(scheme: ColorScheme, cx: Float) {
    circle(scheme.tertiaryContainer, cx, screen.barY, 22f)
    ring(scheme.onSurface, cx, screen.barY, 23f, 2.5f)
}

/** The navigation rail: the menu button at the top, Home and Browse centered, one selected. */
private fun ScreenScope.rail(scheme: ColorScheme, homeSelected: Boolean) {
    val x = PreviewScreen.RailX
    repeat(3) { line(scheme.onSurface, x - 10f, screen.barY + 28f + it * 7f, x + 10f, screen.barY + 28f + it * 7f, 2f) }
    listOf(true, false).forEachIndexed { index, home ->
        val cy = screen.h / 2f - 34f + index * 68f
        val selected = home == homeSelected
        if (selected) box(scheme.secondaryContainer, x - 28f, cy - 16f, 56f, 32f, 16f)
        box(if (selected) scheme.onSecondaryContainer else scheme.onSurfaceVariant, x - 9f, cy - 8f, 18f, 16f, 3f)
        text(scheme.onSurface, x - 18f, cy + 28f, 36f, 8f)
    }
}

/**
 * Home: storage card, categories, Quick Access, Utilities and recent files, in one column, or
 * on expanded windows in two (storage, Quick Access and recents left; categories and Utilities
 * right), as the real Home lays them out.
 */
private fun ScreenScope.homePage(scheme: ColorScheme, categories: CategoryColors) {
    val s = screen
    if (s.rail) rail(scheme, homeSelected = true)
    profile(scheme, s.right - 124f)
    barButton(scheme, s.right - 72f)
    barButton(scheme, s.right - 20f)
    text(scheme.onSurface, s.left + s.headerInset, s.barY + 49f, 86f, 18f)
    if (s.expanded) {
        val middle = s.left + (s.right - s.left) * 0.48f
        val cardBottom = storageCard(scheme, categories, s.left, middle, s.barY + 105f)
        val quickAccess = cardBottom + 41f
        quickAccess(scheme, s.left, middle, quickAccess)
        recentFiles(scheme, categories, s.left, middle, quickAccess + 240f)
        val categoriesTop = s.barY + 129f
        categoryGrid(scheme, categories, middle + 40f, s.right, categoriesTop)
        utilities(scheme, middle + 40f, s.right, categoriesTop + 312f)
    } else {
        val cardBottom = storageCard(scheme, categories, s.left, s.right, s.barY + 106f)
        val categoriesTop = cardBottom + 60f
        categoryGrid(scheme, categories, s.left, s.right, categoriesTop)
        utilities(scheme, s.left, s.right, categoriesTop + 552f)
        quickAccess(scheme, s.left, s.right, categoriesTop + 312f)
        recentFiles(scheme, categories, s.left, s.right, categoriesTop + 712f)
    }
}

/** The storage card, its bar split into category colors; returns its bottom edge. */
private fun ScreenScope.storageCard(scheme: ColorScheme, categories: CategoryColors, l: Float, r: Float, top: Float): Float {
    box(scheme.primaryContainer, l, top, r - l, 132f, 28f)
    text(scheme.onPrimaryContainer, l + 25f, top + 34f, 157f, 14f)
    box(scheme.onPrimaryContainer, r - 45f, top + 27f, 20f, 14f, 3f)
    val barWidth = r - l - 48f
    box(scheme.surfaceVariant, l + 25f, top + 63f, barWidth, 10f, 5f)
    var x = l + 25f
    listOf(categories.audio to 5f, categories.images to 5f, categories.videos to 4f, categories.apks to 3f).forEach { (color, w) ->
        box(color, x, top + 63f, w + 5f, 10f, 5f)
        x += w
    }
    box(scheme.onPrimaryContainer.copy(alpha = 0.4f), x + 2f, top + 63f, barWidth * 0.3f, 10f, 5f)
    text(scheme.onPrimaryContainer, l + 25f, top + 93f, 74f, 11f)
    text(scheme.onPrimaryContainer, r - 85f, top + 93f, 62f, 11f)
    var left = l + 28f
    listOf(
        categories.audio to 60f, categories.images to 58f, categories.videos to 70f,
        categories.apks to 54f, categories.archives to 62f, categories.docs to 54f
    ).forEach { (color, w) ->
        if (left + w > r - 24f) return@forEach
        circle(color, left, top + 121f, 3.5f)
        text(scheme.onPrimaryContainer.copy(alpha = 0.8f), left + 8f, top + 121f, w, 7f)
        left += w + 24f
    }
    return top + 132f
}

/** Category circles in three columns, each with its name and size under it. */
private fun ScreenScope.categoryGrid(scheme: ColorScheme, categories: CategoryColors, l: Float, r: Float, top: Float) {
    text(scheme.onSurface, l, top, 80f, 14f)
    val w = r - l
    listOf(categories.images, categories.videos, categories.audio, categories.docs, categories.archives, categories.apks)
        .forEachIndexed { index, color ->
            val cx = l + w * listOf(0.153f, 0.5f, 0.845f)[index % 3]
            val cy = top + if (index < 3) 70f else 190f
            circle(color.copy(alpha = 0.22f), cx, cy, 32f)
            box(color, cx - 11f, cy - 11f, 22f, 22f, 5f)
            text(scheme.onSurface, cx - 22f, cy + 46f, 44f, 10f)
            text(scheme.onSurfaceVariant, cx - 17f, cy + 63f, 34f, 8f)
        }
}

/** Quick Access chips, three to a row. */
private fun ScreenScope.quickAccess(scheme: ColorScheme, l: Float, r: Float, top: Float) {
    text(scheme.onSurface, l, top, 112f, 14f)
    text(scheme.onSurface, r - 50f, top, 50f, 12f)
    val chip = (r - l - 24f) / 3f
    listOf(3, 3, 1).forEachIndexed { row, count ->
        val y = top + 31f + row * 60f
        repeat(count) { column ->
            val x = l + column * (chip + 12f)
            box(scheme.surfaceContainer, x, y, chip, 48f, 22f)
            box(scheme.onSurface, x + 20f, y + 17f, 14f, 14f, 3f)
            text(scheme.onSurface, x + 44f, y + 24f, (chip - 68f).coerceAtMost(72f), 10f)
        }
    }
}

/** Utility tiles in a row that runs off the edge. */
private fun ScreenScope.utilities(scheme: ColorScheme, l: Float, r: Float, top: Float) {
    text(scheme.onSurface, l, top, 76f, 14f)
    text(scheme.onSurface, r - 54f, top, 54f, 12f)
    repeat(5) {
        val x = l + it * 152f
        box(scheme.surfaceContainer, x, top + 32f, 140f, 88f, 24f)
        box(scheme.onSurface, x + 61f, top + 52f, 18f, 20f, 3f)
        text(scheme.onSurface, x + 34f, top + 96f, 72f, 10f)
    }
}

/** Recent files: a carousel of pictures under its heading, cut off at its column's edge. */
private fun ScreenScope.recentFiles(scheme: ColorScheme, categories: CategoryColors, l: Float, r: Float, top: Float) {
    text(scheme.onSurface, l, top, 100f, 14f)
    text(scheme.onSurface, r - 54f, top, 54f, 12f)
    listOf(categories.images, categories.videos, categories.images, categories.audio, categories.videos)
        .forEachIndexed { index, color ->
            val x = l + index * 162f
            if (x < r) box(color.copy(alpha = 0.45f), x, top + 33f, minOf(150f, r - x), 190f, 24f)
        }
}

/** Browse: one folder, or on expanded windows two side by side with a hairline between. */
private fun ScreenScope.browsePage(scheme: ColorScheme) {
    val s = screen
    if (s.rail) rail(scheme, homeSelected = false)
    if (s.expanded) {
        val middle = (s.left + s.right) / 2f
        browsePane(scheme, s.left, middle - 17f)
        box(scheme.outlineVariant, middle, 0f, 1f, s.h)
        browsePane(scheme, middle + 17f, s.right)
    } else {
        browsePane(scheme, s.left, s.right)
    }
}

/** A folder: path, then flat rows of folders with their counts and dates, and the add button. */
private fun ScreenScope.browsePane(scheme: ColorScheme, l: Float, r: Float) {
    val s = screen
    val header = l + s.headerInset
    backArrow(scheme, header + 12f)
    profile(scheme, r - 174f)
    barButton(scheme, r - 122f)
    barButton(scheme, r - 72f)
    barButton(scheme, r - 20f)
    text(scheme.onSurface, header, s.barY + 49f, 198f, 18f)

    val crumbs = s.barY + 112f
    text(scheme.onSurfaceVariant, l, crumbs, 104f, 10f)
    chevron(scheme, l + 125f, crumbs)
    text(scheme.onSurfaceVariant, l + 152f, crumbs, 64f, 10f)
    chevron(scheme, l + 238f, crumbs)
    text(scheme.onSurface, l + 265f, crumbs, 42f, 10f)

    val names = listOf(48f, 52f, 62f, 66f, 70f, 80f, 40f, 76f, 72f, 52f, 48f, 60f, 58f)
    val details = listOf(74f, 30f, 150f, 94f, 98f, 30f, 66f, 30f, 86f, 76f, 30f, 92f, 70f)
    var index = 0
    var cy = s.barY + 180f
    while (cy - 24f < s.h) {
        circle(scheme.surfaceContainerHigh, l + 24f, cy, 24f)
        box(scheme.onSurfaceVariant, l + 14f, cy - 7f, 20f, 14f, 3f)
        text(scheme.onSurface, l + 64f, cy - 10f, names[index % names.size], 11f)
        text(scheme.onSurfaceVariant, l + 64f, cy + 10f, details[index % details.size], 8f)
        text(scheme.onSurfaceVariant, r - 116f, cy + 10f, 116f, 8f)
        cy += 72f
        index++
    }

    box(scheme.primaryContainer, r - 72f, s.h - 112f, 56f, 56f, 16f)
    box(scheme.onPrimaryContainer, r - 54f, s.h - 85.5f, 20f, 3f, 1.5f)
    box(scheme.onPrimaryContainer, r - 45.5f, s.h - 94f, 3f, 20f, 1.5f)
}

private fun ScreenScope.chevron(scheme: ColorScheme, x: Float, cy: Float) {
    line(scheme.onSurfaceVariant, x - 2f, cy - 5f, x + 3f, cy, 1.5f)
    line(scheme.onSurfaceVariant, x + 3f, cy, x - 2f, cy + 5f, 1.5f)
}

/**
 * The storage Usage Map: folders as rings around the drive, each branch in the next of the
 * theme's colors and deeper rings fading toward the neutral, as the real map paints them. Wide
 * windows put the chart on the left and the folder and its segments on the right.
 */
private fun ScreenScope.usageMapPage(scheme: ColorScheme) {
    val s = screen
    backArrow(scheme, 28f)
    barButton(scheme, s.right - 20f)
    text(scheme.onSurface, 16f, s.barY + 49f, 238f, 18f)

    text(scheme.onSurfaceVariant, s.w / 4f - 30f, s.barY + 112f, 60f, 10f)
    text(scheme.primary, s.w * 3f / 4f - 36f, s.barY + 112f, 72f, 10f)
    box(scheme.primary, s.w * 3f / 4f - 36f, s.barY + 131f, 72f, 3f, 1.5f)
    box(scheme.outlineVariant, 0f, s.barY + 135f, s.w, 1f)

    val cardTop = s.barY + 148f
    if (s.expanded) {
        val area = s.w - 16f
        val cardLeft = area * 0.0916f
        val cardSize = area * 0.428f
        mapCard(scheme, cardLeft, cardTop, cardSize)
        val listLeft = area * 0.67f
        segmentList(scheme, listLeft, s.right, cardTop + 2f)
    } else {
        val cardSize = s.right - 16f
        mapCard(scheme, 16f, cardTop, cardSize)
        segmentList(scheme, 16f, s.right, cardTop + cardSize + 12f)
    }
}

/** The chart card: three rings of folders around the drive's disc. */
private fun ScreenScope.mapCard(scheme: ColorScheme, l: Float, top: Float, size: Float) {
    box(scheme.surfaceContainer, l, top, size, size, 28f)
    val cx = l + size / 2f
    val cy = top + size / 2f
    val chart = size - 20f
    val center = chart * 0.18f
    val ringWidth = (chart / 2f - center - 8f) / 5f
    // The map's own palette: accents in turn, surfaceVariant as the neutral they fade into.
    val accents = listOf(
        scheme.primary, scheme.tertiary, scheme.secondary, scheme.error,
        scheme.primaryContainer, scheme.tertiaryContainer
    )
    val neutral = scheme.surfaceVariant
    val shares = listOf(0.36f, 0.25f, 0.2f, 0.1f, 0.09f)
    var start = -90f
    shares.forEachIndexed { index, share ->
        val sweep = share * 360f
        slice(accents[index], cx, cy, center, center + ringWidth, start, sweep)
        var childStart = start
        listOf(0.55f, 0.3f, 0.15f).forEachIndexed { childIndex, childShare ->
            val childSweep = sweep * childShare
            val branch = accents[(childIndex + index) % accents.size]
            slice(lerp(branch, neutral, 0.1f), cx, cy, center + ringWidth, center + ringWidth * 2, childStart, childSweep)
            // A third ring under the bigger folders: a subfolder, then files, faded further.
            if (childIndex == 0) {
                val folder = lerp(branch, neutral, 0.2f)
                slice(folder, cx, cy, center + ringWidth * 2, center + ringWidth * 3, childStart, childSweep * 0.6f)
                slice(
                    lerp(folder, neutral, 0.58f), cx, cy, center + ringWidth * 2, center + ringWidth * 3,
                    childStart + childSweep * 0.6f, childSweep * 0.4f
                )
            }
            childStart += childSweep
        }
        start += sweep
    }
    // Hairline gaps between the slices, in the card's color, as the real map separates them.
    var edge = -90f
    val outer = center + ringWidth * 3
    shares.forEach { share ->
        val angle = Math.toRadians(edge.toDouble())
        val dx = cos(angle).toFloat()
        val dy = sin(angle).toFloat()
        line(scheme.surfaceContainer, cx + center * dx, cy + center * dy, cx + outer * dx, cy + outer * dy, 2f)
        edge += share * 360f
    }
    ring(scheme.surfaceContainer, cx, cy, center + ringWidth, 2f)
    ring(scheme.surfaceContainer, cx, cy, center + ringWidth * 2, 2f)
    circle(scheme.surfaceContainerHighest, cx, cy, center)
    text(scheme.onSurface, cx - 46f, cy - 6f, 92f, 11f)
    text(scheme.onSurfaceVariant, cx - 16f, cy + 12f, 32f, 8f)
}

/** The current folder's chip, then its segments as connected rows. */
private fun ScreenScope.segmentList(scheme: ColorScheme, l: Float, r: Float, top: Float) {
    box(scheme.primary, l, top, 158f, 44f, 22f)
    box(scheme.onPrimary, l + 18f, top + 16f, 14f, 12f, 2f)
    text(scheme.onPrimary, l + 40f, top + 22f, 98f, 10f)
    text(scheme.onSurface, l, top + 67f, 138f, 13f)
    var rowTop = top + 89f
    var index = 0
    while (rowTop < screen.h) {
        segment(scheme.surfaceContainer, l, rowTop, r - l, 72f, if (index == 0) 24f else 4f, 4f)
        val cy = rowTop + 36f
        box(scheme.onSurface, l + 18f, cy - 7f, 20f, 14f, 3f)
        text(scheme.onSurface, l + 50f, cy - 9f, listOf(56f, 46f, 52f, 70f, 60f)[index % 5], 11f)
        text(scheme.onSurfaceVariant, l + 50f, cy + 9f, 40f, 8f)
        text(scheme.onSurface, r - 56f, cy, 44f, 10f)
        rowTop += 74f
        index++
    }
}
