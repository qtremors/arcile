package dev.qtremors.arcile.feature.onboarding.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.qtremors.arcile.core.ui.R
import dev.qtremors.arcile.core.ui.theme.ArcileMotion
import dev.qtremors.arcile.core.ui.theme.ExpressiveShapes
import dev.qtremors.arcile.core.ui.theme.spacing
import dev.qtremors.arcile.core.ui.withTapHaptic
import dev.qtremors.arcile.feature.onboarding.OnboardingStep
import dev.qtremors.arcile.feature.onboarding.OnboardingUiState

/** Back (from the second page) and the page dots, in a row as tall as the app's top bars. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun OnboardingHeader(
    state: OnboardingUiState,
    stepsCount: Int,
    currentPage: Int,
    onBack: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .height(64.dp)
            .padding(horizontal = 4.dp)
    ) {
        if (state.step == OnboardingStep.SetupPermissions) {
            IconButton(
                onClick = withTapHaptic(onBack),
                shapes = IconButtonDefaults.shapes(),
                modifier = Modifier.align(Alignment.CenterStart)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
            }
        }
        Row(
            modifier = Modifier.align(Alignment.Center),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(stepsCount) { index ->
                val isSelected = index == currentPage
                val width by animateDpAsState(
                    targetValue = if (isSelected) 24.dp else 8.dp,
                    animationSpec = ArcileMotion.spring(dampingRatio = Spring.DampingRatioNoBouncy),
                    label = "indicator_width"
                )
                val color by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                    label = "indicator_color"
                )
                Box(
                    modifier = Modifier
                        .height(8.dp)
                        .width(width)
                        .clip(CircleShape)
                        .background(color)
                        .testTag("onboardingStepIndicator")
                )
            }
        }
    }
}

/**
 * The page's one main action: Continue, then Finish. Until storage access is granted, the second
 * page's button asks for it instead of sitting disabled.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun OnboardingBottomBar(
    state: OnboardingUiState,
    onNext: () -> Unit,
    onAllowStorage: () -> Unit
) {
    val onSetup = state.step == OnboardingStep.SetupPermissions || state.step == OnboardingStep.Done
    val needsStorage = onSetup && !state.hasStoragePermission
    val (label, icon) = when {
        needsStorage -> stringResource(R.string.onboarding_allow_storage) to Icons.Default.Storage
        onSetup -> stringResource(R.string.onboarding_finish) to Icons.Default.Check
        else -> stringResource(R.string.onboarding_continue) to Icons.AutoMirrored.Filled.ArrowForward
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
            .padding(horizontal = MaterialTheme.spacing.large, vertical = MaterialTheme.spacing.space12),
        contentAlignment = Alignment.Center
    ) {
        Button(
            onClick = withTapHaptic(if (needsStorage) onAllowStorage else onNext),
            enabled = !state.isCompleting,
            shapes = ButtonDefaults.shapes(shape = ExpressiveShapes.medium),
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .defaultMinSize(minHeight = 56.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(label)
        }
    }
}
