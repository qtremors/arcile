package dev.qtremors.arcile.feature.activitylog.ui

import dev.qtremors.arcile.core.ui.TopBarActionGroup
import dev.qtremors.arcile.core.ui.ToolbarAction
import dev.qtremors.arcile.core.ui.withTapHaptic
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteSweep
import dev.qtremors.arcile.core.ui.dialogs.AlertDialog
import dev.qtremors.arcile.core.ui.theme.ExpressiveShapes
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.storage.domain.ActivityLogEntry
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.EmptyState
import dev.qtremors.arcile.core.ui.EmptyStateVariant
import dev.qtremors.arcile.core.ui.theme.spacing
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import androidx.compose.material3.IconButtonDefaults
import dev.qtremors.arcile.core.ui.ArcileLargeTopAppBar
import androidx.compose.material3.TopAppBarDefaults
import dev.qtremors.arcile.core.ui.arcileTopAppBarNestedScroll
import dev.qtremors.arcile.core.ui.arcileTopAppBarScrollBehavior
import androidx.compose.material3.ButtonDefaults
import dev.qtremors.arcile.core.ui.ReadableLazyColumn

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ActivityLogScreen(
    entries: List<ActivityLogEntry>,
    onNavigateBack: () -> Unit,
    onClearActivity: () -> Unit
) {
    var showClearConfirmation by rememberSaveable { mutableStateOf(false) }
    val todayLabel = stringResource(R.string.today)
    val yesterdayLabel = stringResource(R.string.yesterday)
    val activityGroups = remember(entries, todayLabel, yesterdayLabel) {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayStart = calendar.timeInMillis
        calendar.add(Calendar.DAY_OF_YEAR, -1)
        groupActivityByCalendarDay(
            entries = entries,
            todayStart = todayStart,
            yesterdayStart = calendar.timeInMillis,
            todayLabel = todayLabel,
            yesterdayLabel = yesterdayLabel,
            currentYearFormatter = SimpleDateFormat("MMMM d", Locale.getDefault()),
            olderYearFormatter = SimpleDateFormat("MMMM d, yyyy", Locale.getDefault())
        )
    }

    if (showClearConfirmation) {
        AlertDialog(
            onDismissRequest = { showClearConfirmation = false },
            title = { Text(stringResource(R.string.activity_log_clear_title)) },
            text = { Text(stringResource(R.string.activity_log_clear_message)) },
            confirmButton = {
                val onConfirmClick = {
                    showClearConfirmation = false
                    onClearActivity()
                }
                TextButton(
                    onClick = withTapHaptic(onConfirmClick),
                    shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium)
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.action_clear))
                }
            },
            dismissButton = {
                val onCancelClick = { showClearConfirmation = false }
                TextButton(
                    onClick = withTapHaptic(onCancelClick),
                    shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium)
                ) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    val topBarScrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.arcileTopAppBarNestedScroll(topBarScrollBehavior),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ArcileLargeTopAppBar(
                title = { Text(stringResource(R.string.activity_log_title)) },
                navigationIcon = {
                    IconButton(
                        onClick = withTapHaptic(onNavigateBack),
                        shapes = IconButtonDefaults.shapes()
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    TopBarActionGroup(
                        actions = listOf(
                            ToolbarAction(
                                icon = Icons.Default.DeleteSweep,
                                contentDescription = stringResource(R.string.activity_log_clear_action),
                                enabled = entries.isNotEmpty(),
                                onClick = { showClearConfirmation = true }
                            )
                        )
                    )
                },
                scrollBehavior = arcileTopAppBarScrollBehavior(topBarScrollBehavior)
            )
        }
    ) { padding ->
        if (entries.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                EmptyState(
                    variant = EmptyStateVariant.Recent,
                    title = stringResource(R.string.activity_log_empty_title),
                    description = stringResource(R.string.activity_log_empty_message)
                )
            }
            return@Scaffold
        }

        ReadableLazyColumn(
            modifier = Modifier.padding(padding),
            minHorizontalPadding = 0.dp,
            topPadding = 0.dp,
            bottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
                MaterialTheme.spacing.screenGutter,
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
        ) {
            activityGroups.forEach { group ->
                item(key = "date-${group.dayStartMillis}") {
                    ActivityDateHeader(group.label)
                }
                itemsIndexed(
                    items = group.entries,
                    key = { _, entry -> entry.id }
                ) { index, entry ->
                    ActivityLogRow(
                        entry = entry,
                        index = index,
                        count = group.entries.size,
                        modifier = Modifier
                            .padding(horizontal = MaterialTheme.spacing.screenGutter)
                            .animateItem()
                    )
                }
            }
        }
    }
}
