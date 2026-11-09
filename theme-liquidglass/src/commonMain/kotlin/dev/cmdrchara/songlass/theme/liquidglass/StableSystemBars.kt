package dev.cmdrchara.songlass.theme.liquidglass

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.Composable

/**
 * System-bar insets that keep their space while immersive bars are hidden.
 *
 * Android can report the bars' size regardless of their current visibility, and the player needs
 * that stable value so the artwork destination does not reflow as the bars fade. iOS has no
 * armable system bars, so its regular system-bar insets are already stable.
 */
@Composable
internal expect fun stableSystemBars(): WindowInsets
