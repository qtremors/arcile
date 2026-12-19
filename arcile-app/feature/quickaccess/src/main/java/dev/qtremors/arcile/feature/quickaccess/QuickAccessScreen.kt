package dev.qtremors.arcile.feature.quickaccess

import dev.qtremors.arcile.core.ui.withTapHaptic
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import dev.qtremors.arcile.core.ui.ArcilePagerTabRow
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import dev.qtremors.arcile.core.ui.R
import androidx.compose.material3.IconButtonDefaults
import dev.qtremors.arcile.core.ui.ArcileLargeTopAppBar
import androidx.compose.material3.TopAppBarDefaults
import dev.qtremors.arcile.core.ui.arcileTopAppBarNestedScroll
import dev.qtremors.arcile.core.ui.arcileTopAppBarScrollBehavior

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun QuickAccessScreen(
    state: QuickAccessState,
    actions: QuickAccessActions
) {
    var showCustomDialog by rememberSaveable { mutableStateOf(false) }
    var tempPath by rememberSaveable { mutableStateOf("") }
    var tempLabel by rememberSaveable { mutableStateOf("") }

    var isFabExpanded by rememberSaveable { mutableStateOf(false) }
    val pagerState = rememberPagerState { QuickAccessTab.entries.size }
    // Files are pinned from Browse; the add button only adds folders.
    val showAddButton = QuickAccessTab.entries[pagerState.targetPage] != QuickAccessTab.FILES

    if (showCustomDialog) {
        QuickAccessCustomPathDialog(
            label = tempLabel,
            path = tempPath,
            onLabelChange = { tempLabel = it },
            onPathChange = { tempPath = it },
            onDismiss = { showCustomDialog = false },
            onConfirm = {
                actions.addCustomFolder(tempPath.trim(), tempLabel.trim())
                showCustomDialog = false
            }
        )
    }

    val topBarScrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.arcileTopAppBarNestedScroll(topBarScrollBehavior),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ArcileLargeTopAppBar(
                title = { Text(stringResource(R.string.quick_access_manage_title)) },
                navigationIcon = {
                    IconButton(
                        onClick = withTapHaptic(actions.navigateBack),
                        shapes = IconButtonDefaults.shapes()
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                scrollBehavior = arcileTopAppBarScrollBehavior(topBarScrollBehavior)
            )
        },
        floatingActionButton = {
            if (showAddButton) QuickAccessAddFab(
                expanded = isFabExpanded,
                onExpandedChange = { isFabExpanded = it },
                onRequestCustomPath = {
                    tempPath = ""
                    tempLabel = ""
                    showCustomDialog = true
                },
                actions = actions,
                existing = state.items
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                ArcilePagerTabRow(
                    pagerState = pagerState,
                    titles = listOf(
                        stringResource(R.string.quick_access_tab_folders),
                        stringResource(R.string.quick_access_tab_files),
                        stringResource(R.string.quick_access_tab_home)
                    )
                )
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.weight(1f),
                    beyondViewportPageCount = 1,
                    key = { QuickAccessTab.entries[it].name }
                ) { page ->
                    when (QuickAccessTab.entries[page]) {
                        QuickAccessTab.FOLDERS -> QuickAccessFoldersTab(state, actions)
                        QuickAccessTab.FILES -> QuickAccessFilesTab(state, actions)
                        QuickAccessTab.HOME -> QuickAccessHomeTab(state, actions)
                    }
                }
            }

            if (isFabExpanded) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { isFabExpanded = false }
                        )
                )
            }
        }
    }
}
