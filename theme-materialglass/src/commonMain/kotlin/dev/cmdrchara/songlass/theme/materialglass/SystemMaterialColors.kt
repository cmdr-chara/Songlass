package dev.cmdrchara.songlass.theme.materialglass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** A fixed tonal pair, used for category badges that keep their colour in light and dark. */
@Immutable
internal data class TonalBadge(val container: Color, val content: Color)

/** Semantic colors supplied by the OS, kept intact instead of rebuilding them from one hue. */
@Immutable
internal data class SystemMaterialColors(
    val background: Color,
    val container: Color,
    val containerLow: Color,
    val containerHigh: Color,
    val containerHighest: Color,
    val surfaceBright: Color,
    val containerLowest: Color,
    val outlineVariant: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color,
    val primaryBadge: TonalBadge,
    val secondaryBadge: TonalBadge,
    val tertiaryBadge: TonalBadge,
    val label: Color,
    val secondaryLabel: Color,
)

/** Reads configuration-aware native resources; null where dynamic colors are unavailable. */
@Composable
internal expect fun platformMaterialColors(dark: Boolean): SystemMaterialColors?
