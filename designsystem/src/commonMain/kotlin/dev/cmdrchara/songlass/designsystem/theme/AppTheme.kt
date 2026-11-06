package dev.cmdrchara.songlass.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color

/** Shortcut to the current style's tokens. */
object AppTheme {
    val colors: AppColors
        @Composable @ReadOnlyComposable get() = LocalAppColors.current

    val typography: AppTypography
        @Composable get() {
            val base = LocalAppTypography.current
            val family = LocalPersonalFontFamily.current
            return remember(base, family) { if (family == null) base else base.withFamily(family) }
        }

    val accessibility: UiAccessibility
        @Composable @ReadOnlyComposable get() = LocalUiAccessibility.current
}

/** Color for text and icons inside the current container (e.g. white on Now Playing). */
val LocalContentColor = compositionLocalOf { Color.Black }
