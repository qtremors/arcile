package dev.qtremors.arcile.feature.settings.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.ui.ArcileCardDropdownMenu
import dev.qtremors.arcile.core.ui.ArcileDropdownMenuItem
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.rememberArcileHaptics
import dev.qtremors.arcile.core.ui.settings.SettingsChoiceHeader
import dev.qtremors.arcile.core.ui.settings.SettingsConnectedChoices
import dev.qtremors.arcile.core.ui.settings.accentLabelRes
import dev.qtremors.arcile.core.ui.theme.CustomTheme
import dev.qtremors.arcile.core.ui.theme.CustomThemeDefaults
import dev.qtremors.arcile.core.ui.theme.LocalCategoryColors
import dev.qtremors.arcile.core.ui.theme.LocalReducedMotionEnabled
import dev.qtremors.arcile.core.ui.theme.ThemeCatalog
import dev.qtremors.arcile.core.ui.theme.ThemeFamily
import dev.qtremors.arcile.core.ui.theme.ThemeMode
import dev.qtremors.arcile.core.ui.theme.ThemePreset
import dev.qtremors.arcile.core.ui.theme.UiPreferences
import dev.qtremors.arcile.core.ui.theme.accentColor
import dev.qtremors.arcile.core.ui.theme.activeCustomThemeIdOr
import dev.qtremors.arcile.core.ui.theme.isDarkBackground
import dev.qtremors.arcile.core.ui.theme.isEffectivelyDark
import dev.qtremors.arcile.core.ui.theme.newCustomThemeId
import dev.qtremors.arcile.core.ui.theme.nextCustomThemeName
import dev.qtremors.arcile.core.ui.theme.parseHexColorOrNull
import dev.qtremors.arcile.core.ui.theme.readPhotoThemeColors
import dev.qtremors.arcile.core.ui.theme.readableOn
import dev.qtremors.arcile.core.ui.theme.resolveThemeColors
import dev.qtremors.arcile.core.ui.theme.savedCustomThemesOr
import dev.qtremors.arcile.core.ui.theme.toHexString
import dev.qtremors.arcile.core.ui.theme.withAppliedCustomTheme
import dev.qtremors.arcile.core.ui.theme.withDuplicatedCustomTheme
import dev.qtremors.arcile.core.ui.theme.withSavedCustomTheme
import dev.qtremors.arcile.core.ui.theme.withoutCustomTheme
import kotlinx.coroutines.launch

/** What the editor is open on: a saved theme, or a new one not saved until the editor closes. */
private data class CustomThemeEditing(val theme: CustomTheme, val isNew: Boolean)

// Three across on a phone: big enough to read each miniature as a screen.
private val MinTileWidth = 96.dp
private val TileSpacing = 12.dp
private const val MiniatureAspect = 0.72f
private val TileShape = RoundedCornerShape(22.dp)
private val MiniatureShape = RoundedCornerShape(18.dp)
private val PreviewShape = RoundedCornerShape(24.dp)

/**
 * The theme on screen, drawn as Arcile with its name under it. It is drawn from the live colors,
 * so it eases into each new theme along with the rest of the app.
 */
@Composable
internal fun ThemePreviewCard(uiPreferences: UiPreferences) {
    val summary = themeSummary(uiPreferences, isSystemInDarkTheme())
    val description = stringResource(R.string.theme_preview, summary)
    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ThemePreviewMiniature(
            scheme = MaterialTheme.colorScheme,
            categories = LocalCategoryColors.current,
            shape = PreviewShape,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.9f)
                .testTag("theme_preview")
                .semantics { contentDescription = description }
        )
        Text(
            summary,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().testTag("theme_summary")
        )
    }
}

/** "Catppuccin · Mocha · Mauve · Pure black": what is on screen, in the words the page uses. */
@Composable
private fun themeSummary(prefs: UiPreferences, systemDark: Boolean): String {
    val dark = prefs.isEffectivelyDark(systemDark)
    val parts = mutableListOf<String>()
    val family = ThemeCatalog.family(prefs.themePreset)
    when {
        prefs.themePreset == ThemePreset.CUSTOM -> {
            val themes = prefs.savedCustomThemesOr(stringResource(R.string.custom_theme_default_name, 1))
            val activeId = prefs.activeCustomThemeIdOr(themes)
            parts += themes.firstOrNull { it.id == activeId }?.name ?: stringResource(R.string.custom_theme_name_base)
        }
        family != null -> {
            val flavor = family.flavor(dark, prefs.themeDarkStyles[family.preset])
            parts += family.name
            if (flavor.name != family.name) parts += flavor.name
            parts += family.accentIdOrDefault(prefs.themeAccents[family.preset]).replaceFirstChar { it.uppercase() }
        }
        else -> {
            parts += stringResource(R.string.theme_preset_none)
            parts += stringResource(accentLabelRes(prefs.accentColor))
        }
    }
    if (dark && prefs.pureBlack) parts += stringResource(R.string.settings_pure_black)
    return parts.joinToString(" · ")
}

/**
 * Default and the named themes, each a miniature Arcile in its own colors and the current mode.
 * A selected named theme opens a panel under its row with its dark styles and accents, so its
 * options sit with it; Default's accents are the accent card above.
 */
@Composable
internal fun BuiltInThemes(uiPreferences: UiPreferences, onThemeChange: (UiPreferences) -> Unit) {
    val haptics = rememberArcileHaptics()
    val reduceMotion = LocalReducedMotionEnabled.current
    val presets = listOf(ThemePreset.NONE) + ThemeCatalog.families.map { it.preset }
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
        SettingsChoiceHeader(title = stringResource(R.string.settings_theme_preset), icon = Icons.Default.Style)
        TileGrid(
            count = presets.size,
            modifier = Modifier.testTag("theme_gallery"),
            rowFooter = { indices ->
                val rowFamily = indices.map { presets[it] }.firstOrNull { it == uiPreferences.themePreset }
                    ?.let(ThemeCatalog::family)
                // Kept while the panel folds away, so it closes showing what it showed.
                val shown = remember { arrayOfNulls<ThemeFamily>(1) }
                if (rowFamily != null) shown[0] = rowFamily
                AnimatedVisibility(
                    visible = rowFamily != null,
                    enter = if (reduceMotion) EnterTransition.None else expandVertically() + fadeIn(),
                    exit = if (reduceMotion) ExitTransition.None else shrinkVertically() + fadeOut()
                ) {
                    shown[0]?.let { family -> ThemeOptionsPanel(uiPreferences, family, onThemeChange) }
                }
            }
        ) { index ->
            val preset = presets[index]
            val family = ThemeCatalog.family(preset)
            val prefs = uiPreferences.copy(themePreset = preset)
            val selected = uiPreferences.themePreset == preset
            val dark = prefs.isEffectivelyDark(isSystemInDarkTheme())
            val detail = if (family == null) {
                stringResource(accentLabelRes(prefs.accentColor))
            } else {
                family.flavor(dark, prefs.themeDarkStyles[preset]).name.takeIf { it != family.name }
            }
            ThemeTile(
                label = family?.name ?: stringResource(R.string.theme_preset_none),
                detail = detail,
                preferences = prefs,
                selected = selected,
                badge = if (selected) Icons.Default.Check else null,
                tag = "theme_option_preset_${preset.name}",
                onClick = {
                    if (!selected) {
                        haptics.toggleMenu()
                        onThemeChange(prefs)
                    }
                }
            )
        }
    }
}

/** A named theme's dark styles and accents, each kept per theme so switching back finds them. */
@Composable
private fun ThemeOptionsPanel(uiPreferences: UiPreferences, family: ThemeFamily, onThemeChange: (UiPreferences) -> Unit) {
    val haptics = rememberArcileHaptics()
    val dark = uiPreferences.copy(themePreset = family.preset).isEffectivelyDark(isSystemInDarkTheme())
    val flavor = family.flavor(dark, uiPreferences.themeDarkStyles[family.preset])
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = TileSpacing)
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .padding(vertical = 16.dp)
            .testTag("theme_options_panel"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (family.darks.size > 1) {
            PanelLabel(stringResource(R.string.theme_dark_style))
            val selectedDark = family.dark(uiPreferences.themeDarkStyles[family.preset]).id
            SettingsConnectedChoices(
                options = family.darks.map { it.name },
                isSelected = { family.darks[it].id == selectedDark },
                onSelectionChanged = { index, checked ->
                    if (checked) {
                        haptics.toggleMenu()
                        onThemeChange(uiPreferences.copy(themeDarkStyles = uiPreferences.themeDarkStyles + (family.preset to family.darks[index].id)))
                    }
                },
                rowTag = "theme_dark_style_choices",
                dynamicExpand = true,
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
        }
        PanelLabel(stringResource(R.string.theme_accent))
        val ids = family.accentIds
        val selected = family.accentIdOrDefault(uiPreferences.themeAccents[family.preset])
        // Two even rows for the longer palettes, one row for the rest.
        val columns = if (ids.size > AccentColumns) (ids.size + 1) / 2 else AccentColumns
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ids.chunked(columns).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { id ->
                        AccentSwatch(
                            color = flavor.accentColor(id),
                            label = id.replaceFirstChar { it.uppercase() },
                            selected = id == selected,
                            onClick = {
                                haptics.toggleMenu()
                                onThemeChange(uiPreferences.copy(themeAccents = uiPreferences.themeAccents + (family.preset to id)))
                            },
                            modifier = Modifier.weight(1f).testTag("theme_accent_$id")
                        )
                    }
                    repeat(columns - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun PanelLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

private const val AccentColumns = 7

@Composable
private fun AccentSwatch(color: Color, label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val ring by animateDpAsState(if (selected) 3.dp else 1.dp, label = "accentRing")
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(CircleShape)
            .background(color)
            .border(
                width = ring,
                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant,
                shape = CircleShape
            )
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Icon(Icons.Default.Check, contentDescription = null, tint = readableOn(color), modifier = Modifier.size(18.dp))
        }
    }
}

/**
 * Saved themes, which follow light, dark and pure black like every other theme. Tapping the one
 * in use edits it; a long press offers edit, duplicate and delete; the last tile starts a new one
 * from the colors on screen, from scratch, or from a photo.
 */
@Composable
internal fun YourThemes(uiPreferences: UiPreferences, onThemeChange: (UiPreferences) -> Unit) {
    val haptics = rememberArcileHaptics()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val systemDark = isSystemInDarkTheme()
    val firstName = stringResource(R.string.custom_theme_default_name, 1)
    val nameBase = stringResource(R.string.custom_theme_name_base)
    val customThemes = uiPreferences.savedCustomThemesOr(firstName)
    val activeId = uiPreferences.activeCustomThemeIdOr(customThemes)
    val isCustom = uiPreferences.themePreset == ThemePreset.CUSTOM
    var editing by remember { mutableStateOf<CustomThemeEditing?>(null) }
    var deleting by remember { mutableStateOf<CustomTheme?>(null) }
    var photoFailed by remember { mutableStateOf(false) }
    val currentScheme = MaterialTheme.colorScheme

    fun startNew(accent: Color, background: Color) {
        photoFailed = false
        editing = CustomThemeEditing(
            CustomTheme(
                id = newCustomThemeId(customThemes),
                name = nextCustomThemeName(customThemes, nameBase),
                accentHex = accent.toHexString(),
                backgroundHex = background.toHexString()
            ),
            isNew = true
        )
    }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val colors = readPhotoThemeColors(context, uri)
                if (colors == null) photoFailed = true else startNew(colors.accent, colors.background)
            }
        }
    }

    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
        SettingsChoiceHeader(title = stringResource(R.string.theme_section_yours), icon = Icons.Default.Palette)
        TileGrid(count = customThemes.size + 1, modifier = Modifier.testTag("custom_theme_gallery")) { index ->
            if (index == customThemes.size) {
                NewThemeTile(
                    onFromCurrent = { startNew(currentScheme.primary, currentScheme.surface) },
                    onFromScratch = { startNew(CustomThemeDefaults.Accent, CustomThemeDefaults.Background) },
                    onFromPhoto = {
                        photoFailed = false
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                )
                return@TileGrid
            }
            val theme = customThemes[index]
            val selected = isCustom && theme.id == activeId
            var menuOpen by remember { mutableStateOf(false) }
            Box {
                ThemeTile(
                    label = theme.name,
                    detail = null,
                    preferences = uiPreferences.withAppliedCustomTheme(theme),
                    selected = selected,
                    badge = if (selected) Icons.Default.Edit else null,
                    tag = "theme_option_custom_${theme.id}",
                    selectedDescription = stringResource(R.string.custom_theme_edit, theme.name),
                    onLongClick = {
                        haptics.selectionStart()
                        menuOpen = true
                    },
                    onClick = {
                        haptics.toggleMenu()
                        if (selected) editing = CustomThemeEditing(theme, isNew = false)
                        else onThemeChange(uiPreferences.withAppliedCustomTheme(theme))
                    }
                )
                ArcileCardDropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                    items = listOf(
                        {
                            ArcileDropdownMenuItem(
                                text = stringResource(R.string.custom_theme_edit_action),
                                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                                onClick = {
                                    menuOpen = false
                                    editing = CustomThemeEditing(theme, isNew = false)
                                }
                            )
                        },
                        {
                            ArcileDropdownMenuItem(
                                text = stringResource(R.string.custom_theme_duplicate),
                                leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                                onClick = {
                                    menuOpen = false
                                    val name = context.getString(R.string.custom_theme_copy_name, theme.name)
                                    onThemeChange(uiPreferences.withDuplicatedCustomTheme(theme, name, customThemes))
                                }
                            )
                        },
                        {
                            ArcileDropdownMenuItem(
                                text = stringResource(R.string.custom_theme_delete),
                                leadingIcon = { Icon(Icons.Default.DeleteOutline, contentDescription = null) },
                                onClick = {
                                    menuOpen = false
                                    deleting = theme
                                }
                            )
                        }
                    )
                )
            }
        }
        if (photoFailed) {
            Text(
                stringResource(R.string.custom_theme_photo_failed),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp)
            )
        }
    }
    deleting?.let { theme ->
        DeleteCustomThemeDialog(
            name = theme.name,
            onConfirm = {
                deleting = null
                onThemeChange(uiPreferences.withoutCustomTheme(theme.id, customThemes))
            },
            onDismiss = { deleting = null }
        )
    }
    editing?.let { (theme, isNew) ->
        CustomThemeSheet(
            initialName = theme.name,
            initialAccent = parseHexColorOrNull(theme.accentHex) ?: CustomThemeDefaults.Accent,
            initialBackground = parseHexColorOrNull(theme.backgroundHex) ?: CustomThemeDefaults.Background,
            canDelete = !isNew,
            onApply = { name, accentHex, backgroundHex ->
                val saved = uiPreferences.withSavedCustomTheme(
                    theme.copy(name = name.ifBlank { theme.name }, accentHex = accentHex, backgroundHex = backgroundHex),
                    customThemes
                )
                onThemeChange(saved.matchingModeFor(backgroundHex, systemDark))
            },
            onDelete = { onThemeChange(uiPreferences.withoutCustomTheme(theme.id, customThemes)) },
            onDismiss = { editing = null }
        )
    }
}

/**
 * A theme just designed is shown the way it was designed: a dark background switches the mode to
 * dark, a light one to light. Saved themes picked later follow the mode as it is.
 */
private fun UiPreferences.matchingModeFor(backgroundHex: String, systemDark: Boolean): UiPreferences {
    val dark = parseHexColorOrNull(backgroundHex)?.isDarkBackground() ?: return this
    return if (isEffectivelyDark(systemDark) == dark) this else copy(themeMode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT)
}

/**
 * Tiles in as many columns as fit, at least three, with [rowFooter] under each row for a panel
 * that belongs to that row.
 */
@Composable
private fun TileGrid(
    count: Int,
    modifier: Modifier = Modifier,
    rowFooter: @Composable (List<Int>) -> Unit = {},
    tile: @Composable (Int) -> Unit
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp)) {
        val columns = ((maxWidth + TileSpacing) / (MinTileWidth + TileSpacing)).toInt().coerceAtLeast(3)
        Column(verticalArrangement = Arrangement.spacedBy(TileSpacing)) {
            (0 until count).chunked(columns).forEach { row ->
                Column {
                    Row(horizontalArrangement = Arrangement.spacedBy(TileSpacing)) {
                        row.forEach { index -> Box(modifier = Modifier.weight(1f)) { tile(index) } }
                        repeat(columns - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                    }
                    rowFooter(row)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ThemeTile(
    label: String,
    detail: String?,
    preferences: UiPreferences,
    selected: Boolean,
    badge: androidx.compose.ui.graphics.vector.ImageVector?,
    tag: String,
    onClick: () -> Unit,
    selectedDescription: String? = null,
    onLongClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val colors = remember(preferences, systemDark) { resolveThemeColors(context, preferences, systemDark) }
    ThemeTileFrame(
        label = label,
        detail = detail,
        selected = selected,
        modifier = Modifier
            .testTag(tag)
            .combinedClickable(role = Role.RadioButton, onClick = onClick, onLongClick = onLongClick)
            .semantics {
                this.selected = selected
                if (selected && selectedDescription != null) contentDescription = selectedDescription
            }
    ) {
        ThemeMiniature(colors.scheme, colors.categories, MiniatureShape, Modifier.fillMaxSize())
        if (badge != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(badge, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(14.dp))
            }
        }
    }
}

/** The last of your themes: a menu of where a new theme starts. */
@Composable
private fun NewThemeTile(onFromCurrent: () -> Unit, onFromScratch: () -> Unit, onFromPhoto: () -> Unit) {
    val haptics = rememberArcileHaptics()
    var menuOpen by remember { mutableStateOf(false) }
    Box {
        ThemeTileFrame(
            label = stringResource(R.string.custom_theme_new),
            detail = null,
            selected = false,
            modifier = Modifier
                .testTag("custom_theme_new")
                .selectable(selected = false, role = Role.Button) {
                    haptics.toggleMenu()
                    menuOpen = true
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(MiniatureShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MiniatureShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                }
            }
        }
        fun item(text: Int, icon: androidx.compose.ui.graphics.vector.ImageVector, tag: String, action: () -> Unit): @Composable () -> Unit = {
            ArcileDropdownMenuItem(
                text = stringResource(text),
                leadingIcon = { Icon(icon, contentDescription = null) },
                modifier = Modifier.testTag(tag),
                onClick = {
                    menuOpen = false
                    action()
                }
            )
        }
        ArcileCardDropdownMenu(
            expanded = menuOpen,
            onDismissRequest = { menuOpen = false },
            items = listOf(
                item(R.string.custom_theme_from_current, Icons.Default.FormatColorFill, "custom_theme_from_current", onFromCurrent),
                item(R.string.custom_theme_from_photo, Icons.Default.Image, "custom_theme_from_photo", onFromPhoto),
                item(R.string.custom_theme_from_scratch, Icons.Default.AutoAwesome, "custom_theme_from_scratch", onFromScratch)
            )
        )
    }
}

/** A miniature with its name, and its variant under that; the selected one gets a ring. */
@Composable
private fun ThemeTileFrame(
    label: String,
    detail: String?,
    selected: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val ring by animateColorAsState(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent, label = "tileRing")
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(TileShape)
            .then(modifier)
            .padding(bottom = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(MiniatureAspect)
                .border(2.dp, ring, TileShape)
                .padding(4.dp),
            content = content
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            if (detail != null) {
                Text(
                    detail,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
