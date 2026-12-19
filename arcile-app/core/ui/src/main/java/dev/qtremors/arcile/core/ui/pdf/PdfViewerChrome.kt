package dev.qtremors.arcile.core.ui.pdf

import dev.qtremors.arcile.core.ui.FileSelectionMenuActions
import dev.qtremors.arcile.core.ui.FileSelectionMoreMenu
import dev.qtremors.arcile.core.ui.SelectionMenuItem

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.ScreenLockPortrait
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.presentation.formatFileSize
import dev.qtremors.arcile.core.ui.ArcileDropdownMenuItem
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.SplitButtonGroup
import dev.qtremors.arcile.core.ui.ToolbarAction
import dev.qtremors.arcile.core.ui.rememberArcileHaptics
import kotlin.math.roundToInt
import dev.qtremors.arcile.core.ui.viewer.ViewerFileAction
import dev.qtremors.arcile.core.ui.ArcileSlider

@Composable
internal fun PdfTopChrome(
    title: String,
    page: Int,
    pageCount: Int,
    marqueeEnabled: Boolean,
    onNavigateBack: () -> Unit,
    onSearch: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButtonSurface(
            icon = Icons.AutoMirrored.Filled.ArrowBack,
            description = stringResource(R.string.back),
            onClick = onNavigateBack
        )
        Spacer(Modifier.width(12.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(20.dp))
                .background(Color.Black.copy(alpha = 0.62f))
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                text = title,
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = if (marqueeEnabled) TextOverflow.Clip else TextOverflow.Ellipsis,
                modifier = if (marqueeEnabled) Modifier.basicMarquee() else Modifier
            )
            if (pageCount > 0) {
                Text(
                    text = stringResource(R.string.pdf_page_position, page + 1, pageCount),
                    color = Color.White.copy(alpha = 0.72f),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        if (onSearch != null) {
            Spacer(Modifier.width(8.dp))
            IconButtonSurface(
                icon = Icons.Default.Search,
                description = stringResource(R.string.pdf_search),
                onClick = onSearch
            )
        }
    }
}

@Composable
internal fun PdfBottomChrome(
    page: Int,
    pageCount: Int,
    /** False when the PDF failed to open: only the menu shows. */
    documentOpen: Boolean = true,
    zoom: Float,
    onZoomOut: () -> Unit,
    onZoomIn: () -> Unit,
    onFit: () -> Unit,
    onPageChange: (Int) -> Unit,
    onInfo: () -> Unit,
    onShare: () -> Unit,
    onOpenWith: () -> Unit,
    keepScreenOn: Boolean,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onPrint: (() -> Unit)?,
    viewerActions: Set<ViewerFileAction> = emptySet(),
    onViewerAction: (ViewerFileAction) -> Unit = {}
) {
    var sliderPage by remember(page) { mutableFloatStateOf(page.toFloat()) }
    // Controls float on their own pills over the pages, as in the image viewer.
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (pageCount > 1) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.Black.copy(alpha = 0.5f))
                    .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ArcileSlider(
                    value = sliderPage,
                    onValueChange = { sliderPage = it },
                    onValueChangeFinished = { onPageChange(sliderPage.roundToInt()) },
                    valueRange = 0f..(pageCount - 1).toFloat(),
                    steps = (pageCount - 2).coerceIn(0, 100),
                    modifier = Modifier.weight(1f)
                )
                // Follows the slider while it moves, so it shows the page a release lands on.
                Text(
                    text = "${sliderPage.roundToInt() + 1}/$pageCount",
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (documentOpen) SplitButtonGroup(
                actions = listOf(
                    ToolbarAction(
                        icon = Icons.Default.ZoomOut,
                        contentDescription = stringResource(R.string.pdf_zoom_out),
                        tint = if (zoom > MIN_ZOOM) {
                            Color.White
                        } else {
                            Color.White.copy(alpha = 0.35f)
                        },
                        onClick = {
                            if (zoom > MIN_ZOOM) onZoomOut()
                        }
                    ),
                    ToolbarAction(
                        icon = Icons.Default.FitScreen,
                        contentDescription = stringResource(R.string.pdf_fit_page),
                        tint = Color.White,
                        onClick = onFit
                    ),
                    ToolbarAction(
                        icon = Icons.Default.ZoomIn,
                        contentDescription = stringResource(R.string.pdf_zoom_in),
                        tint = if (zoom < MAX_ZOOM) {
                            Color.White
                        } else {
                            Color.White.copy(alpha = 0.35f)
                        },
                        onClick = {
                            if (zoom < MAX_ZOOM) onZoomIn()
                        }
                    )
                ),
                containerColor = Color.Black.copy(alpha = 0.5f),
                contentColor = Color.White,
                height = 48.dp,
                minWidth = 48.dp,
                iconSize = 24.dp
            )
            if (documentOpen) Spacer(Modifier.width(8.dp))
            if (documentOpen) Box(
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.Black.copy(alpha = 0.5f))
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${(zoom * 100).roundToInt()}%",
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge
                )
            }
            Spacer(Modifier.weight(1f))
            PdfOverflowMenu(
                documentOpen = documentOpen,
                onInfo = onInfo,
                onShare = onShare,
                onOpenWith = onOpenWith,
                keepScreenOn = keepScreenOn,
                onKeepScreenOnChange = onKeepScreenOnChange,
                onPrint = onPrint,
                viewerActions = viewerActions,
                onViewerAction = onViewerAction
            )
        }
    }
}

@Composable
private fun PdfOverflowMenu(
    documentOpen: Boolean,
    onInfo: () -> Unit,
    onShare: () -> Unit,
    onOpenWith: () -> Unit,
    keepScreenOn: Boolean,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onPrint: (() -> Unit)?,
    viewerActions: Set<ViewerFileAction>,
    onViewerAction: (ViewerFileAction) -> Unit
) {
    val haptics = rememberArcileHaptics()
    fun viewerItem(action: ViewerFileAction, label: String, icon: androidx.compose.ui.graphics.vector.ImageVector) =
        SelectionMenuItem(icon, label, { onViewerAction(action) }).takeIf { action in viewerActions }
    // The same grouped menu as the other viewers.
    FileSelectionMoreMenu(
        actions = FileSelectionMenuActions(
            openWith = onOpenWith.takeIf { ViewerFileAction.OpenWith in viewerActions },
            screenItems = if (!documentOpen) emptyList() else listOfNotNull(
                SelectionMenuItem(
                    icon = Icons.Default.ScreenLockPortrait,
                    label = stringResource(R.string.pdf_keep_screen_on),
                    onClick = { onKeepScreenOnChange(!keepScreenOn) },
                    selected = keepScreenOn
                ),
                onPrint?.let { SelectionMenuItem(Icons.Default.Print, stringResource(R.string.pdf_print), it) }
            ),
            fileItems = listOfNotNull(
                viewerItem(ViewerFileAction.Rename, stringResource(R.string.action_rename), Icons.Default.DriveFileRenameOutline),
                viewerItem(ViewerFileAction.Copy, stringResource(R.string.action_copy), Icons.Default.ContentCopy),
                viewerItem(ViewerFileAction.Cut, stringResource(R.string.action_cut), Icons.Default.ContentCut),
                viewerItem(ViewerFileAction.Delete, stringResource(R.string.action_delete), Icons.Default.Delete)
            ),
            createArchive = { onViewerAction(ViewerFileAction.CreateArchive) }
                .takeIf { ViewerFileAction.CreateArchive in viewerActions },
            share = onShare.takeIf { ViewerFileAction.Share in viewerActions },
            properties = onInfo.takeIf { ViewerFileAction.Properties in viewerActions }
        )
    ) { expanded, setExpanded ->
        FilledIconToggleButton(
            checked = expanded,
            onCheckedChange = {
                haptics.toggleMenu()
                setExpanded(it)
            },
            shapes = IconButtonDefaults.toggleableShapes(),
            colors = IconButtonDefaults.filledIconToggleButtonColors(
                containerColor = Color.Black.copy(alpha = 0.5f),
                contentColor = Color.White,
                checkedContainerColor = Color.White,
                checkedContentColor = Color.Black
            ),
            modifier = Modifier.size(48.dp)
        ) {
            Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.action_more_options))
        }
    }
}

@Composable
internal fun PdfInfoSheet(
    title: String,
    reference: String?,
    sizeBytes: Long,
    pageCount: Int
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = stringResource(R.string.pdf_details),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        PdfInfoRow(stringResource(R.string.pdf_name), title)
        if (pageCount > 0) PdfInfoRow(stringResource(R.string.pdf_pages), pageCount.toString())
        if (sizeBytes > 0L) {
            PdfInfoRow(stringResource(R.string.pdf_size), formatFileSize(androidx.compose.ui.platform.LocalContext.current, sizeBytes))
        }
        if (reference != null) {
            val label = if (reference.startsWith("content://")) R.string.viewer_metadata_label_uri
            else R.string.viewer_metadata_label_path
            PdfInfoRow(stringResource(label), reference)
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun PdfInfoRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

/** The same failure card as the other viewers; the platform's own error text is not shown. */
@Composable
internal fun PdfLoadFailure(
    onOpenWith: () -> Unit,
    modifier: Modifier = Modifier
) {
    dev.qtremors.arcile.core.ui.viewer.ViewerFailure(
        title = stringResource(R.string.pdf_cannot_open),
        onOpenWith = onOpenWith,
        modifier = modifier
    )
}

@Composable
private fun IconButtonSurface(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit
) {
    val haptics = rememberArcileHaptics()
    FilledIconButton(
        onClick = {
            haptics.tap()
            onClick()
        },
        shapes = IconButtonDefaults.shapes(),
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = Color.Black.copy(alpha = 0.62f),
            contentColor = Color.White
        ),
        modifier = Modifier.size(48.dp)
    ) {
        Icon(icon, contentDescription = description)
    }
}

internal const val MIN_ZOOM = 1f
internal const val MAX_ZOOM = 3f
internal const val ZOOM_STEP = 0.25f
internal const val PDF_SEARCH_DEBOUNCE_MILLIS = 250L

internal enum class PdfSearchStatus {
    Searching,
    NoResults,
    Unsupported,
    Failed
}
