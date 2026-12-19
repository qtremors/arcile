package dev.qtremors.arcile.feature.quickaccess

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.storage.domain.QuickAccessItem
import dev.qtremors.arcile.core.storage.domain.QuickAccessType
import dev.qtremors.arcile.core.ui.EmptyState
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.ReadableLazyColumn
import dev.qtremors.arcile.core.ui.settings.SettingsConnectedChoices
import dev.qtremors.arcile.core.ui.theme.spacing

internal enum class QuickAccessTab { FOLDERS, FILES, HOME }

private enum class PinnedFileSort { NAME, NEWEST, LARGEST }

/** Every folder shortcut, grouped by kind, each with its Home switch. */
@Composable
internal fun QuickAccessFoldersTab(state: QuickAccessState, actions: QuickAccessActions) {
    val sections = remember(state.items) {
        state.items.filter { it.type != QuickAccessType.FILE }.toQuickAccessSections()
    }
    val storageTitle = stringResource(R.string.quick_access_section_storage)
    val customTitle = stringResource(R.string.quick_access_section_custom)
    val systemTitle = stringResource(R.string.quick_access_section_system)
    val appsTitle = stringResource(R.string.quick_access_section_apps)
    val externalTitle = stringResource(R.string.quick_access_section_files)
    QuickAccessTabList {
        quickAccessSection(storageTitle, sections.storage, actions)
        quickAccessSection(customTitle, sections.custom, actions)
        quickAccessSection(systemTitle, sections.system, actions)
        quickAccessSection(appsTitle, sections.apps, actions)
        quickAccessSection(externalTitle, sections.external, actions)
    }
}

/**
 * Pinned files, by name. There can be many, so a search pill filters them once the list gets
 * long; a file that moved or was deleted says so instead of disappearing.
 */
@Composable
internal fun QuickAccessFilesTab(state: QuickAccessState, actions: QuickAccessActions) {
    val files = remember(state.items) {
        state.items.filter { it.type == QuickAccessType.FILE }.sortedBy { it.label.lowercase() }
    }
    if (files.isEmpty()) {
        EmptyState(
            modifier = Modifier.fillMaxSize(),
            icon = Icons.AutoMirrored.Filled.InsertDriveFile,
            title = stringResource(R.string.quick_access_files_empty_title),
            description = stringResource(R.string.quick_access_files_empty_description)
        )
        return
    }
    var query by rememberSaveable { mutableStateOf("") }
    var sort by rememberSaveable { mutableStateOf(PinnedFileSort.NAME) }
    val shown = remember(files, query, sort, state.fileDetails) {
        val matching = if (query.isBlank()) files else files.filter { it.label.contains(query.trim(), ignoreCase = true) }
        when (sort) {
            PinnedFileSort.NAME -> matching
            PinnedFileSort.NEWEST -> matching.sortedByDescending { state.fileDetails[it.targetReference]?.lastModified ?: 0L }
            PinnedFileSort.LARGEST -> matching.sortedByDescending { state.fileDetails[it.targetReference]?.size ?: 0L }
        }
    }
    val sortLabels = listOf(
        stringResource(R.string.quick_access_files_sort_name),
        stringResource(R.string.quick_access_files_sort_newest),
        stringResource(R.string.quick_access_files_sort_largest)
    )
    QuickAccessTabList {
        if (files.size > 1) {
            item(key = "files_sort") {
                SettingsConnectedChoices(
                    options = sortLabels,
                    isSelected = { it == sort.ordinal },
                    onSelectionChanged = { index, _ -> sort = PinnedFileSort.entries[index] },
                    dynamicExpand = true,
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 8.dp)
                )
            }
        }
        if (files.size > SearchThreshold) {
            item(key = "files_search") {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(R.string.quick_access_files_search)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 8.dp)
                )
            }
        }
        quickAccessSection(
            title = null,
            items = shown,
            actions = actions,
            state = state
        )
    }
}

/** What Home shows, in Home's order. */
@Composable
internal fun QuickAccessHomeTab(state: QuickAccessState, actions: QuickAccessActions) {
    val onHome = remember(state.items) { state.items.filter(QuickAccessItem::isPinned) }
    if (onHome.isEmpty()) {
        EmptyState(
            modifier = Modifier.fillMaxSize(),
            icon = Icons.Default.Home,
            title = stringResource(R.string.quick_access_home_empty_title),
            description = stringResource(R.string.quick_access_home_empty_description)
        )
        return
    }
    QuickAccessTabList {
        quickAccessSection(
            title = null,
            items = onHome,
            actions = actions,
            orderedPinnedCount = onHome.size,
            state = state
        )
    }
}

@Composable
private fun QuickAccessTabList(content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit) {
    ReadableLazyColumn(
        modifier = Modifier.fillMaxSize(),
        minHorizontalPadding = 0.dp,
        topPadding = 8.dp,
        bottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
            MaterialTheme.spacing.toolbarBottomGap,
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        content = content
    )
}

private const val SearchThreshold = 8
