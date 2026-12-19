package dev.qtremors.arcile.core.ui

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle

/** True inside sheets, whose rows use smaller list text than full pages. */
internal val LocalCompactRows = staticCompositionLocalOf { false }

/** A row's title style: the list default on pages, body medium in sheets. */
@Composable
internal fun rowTitleStyle(): TextStyle =
    if (LocalCompactRows.current) MaterialTheme.typography.bodyMedium else LocalTextStyle.current

/** A row's supporting text style: the list default on pages, body small in sheets. */
@Composable
internal fun rowSupportingStyle(): TextStyle =
    if (LocalCompactRows.current) MaterialTheme.typography.bodySmall else LocalTextStyle.current
