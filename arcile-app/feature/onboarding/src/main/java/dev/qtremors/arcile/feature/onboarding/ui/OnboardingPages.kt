package dev.qtremors.arcile.feature.onboarding.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DonutLarge
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.theme.expressiveSegmentedShapes
import dev.qtremors.arcile.core.ui.theme.spacing

/** One onboarding page: a centered title block, then the page's own sections. */
@Composable
internal fun OnboardingPage(
    title: String,
    description: String?,
    hero: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = MaterialTheme.spacing.large)
            .padding(bottom = MaterialTheme.spacing.large),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 560.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (hero != null) {
                hero()
                Spacer(Modifier.height(8.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (description != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(24.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(24.dp),
                content = content
            )
        }
    }
}

/**
 * A row that only informs, drawn like the app's settings rows: a primary icon, a title and one
 * supporting line on a connected card. [trailing] holds an action or a status, if any.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun OnboardingRow(
    index: Int,
    count: Int,
    icon: ImageVector,
    title: String,
    supporting: String,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    Surface(
        shape = expressiveSegmentedShapes(index = index, count = count).shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 72.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = supporting,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            trailing?.invoke(this)
        }
    }
}

/** A group of [OnboardingRow]s, connected like a settings section. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun OnboardingRowGroup(content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap), content = content)
}

private data class Highlight(val icon: ImageVector, val titleRes: Int, val descriptionRes: Int)

// Add, drop or reorder highlights here; the rows connect themselves.
private val highlights = listOf(
    Highlight(Icons.Default.Storage, R.string.onboarding_highlight_storage, R.string.onboarding_highlight_storage_description),
    Highlight(Icons.Default.PlayCircle, R.string.onboarding_highlight_viewers, R.string.onboarding_highlight_viewers_description),
    Highlight(Icons.Default.DonutLarge, R.string.onboarding_highlight_space, R.string.onboarding_highlight_space_description),
    Highlight(Icons.Default.Lock, R.string.onboarding_highlight_vaults, R.string.onboarding_highlight_vaults_description),
    Highlight(Icons.Default.CloudOff, R.string.onboarding_highlight_offline, R.string.onboarding_highlight_offline_description)
)

@Composable
internal fun OnboardingWelcomeAndFeatures() {
    OnboardingPage(
        title = stringResource(R.string.onboarding_welcome_title),
        description = stringResource(R.string.onboarding_intro_description),
        hero = {
            MorphingBackgroundIcon {
                val context = LocalContext.current
                val launcherIconResId = remember(context) {
                    context.applicationInfo.icon.takeIf { it != 0 } ?: android.R.drawable.sym_def_app_icon
                }
                AsyncImage(
                    model = launcherIconResId,
                    contentDescription = stringResource(R.string.app_name),
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    ) {
        OnboardingRowGroup {
            highlights.forEachIndexed { index, highlight ->
                OnboardingRow(
                    index = index,
                    count = highlights.size,
                    icon = highlight.icon,
                    title = stringResource(highlight.titleRes),
                    supporting = stringResource(highlight.descriptionRes)
                )
            }
        }
    }
}
