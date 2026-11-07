package dev.cmdrchara.songlass.theme.liquidglass

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemBarsIgnoringVisibility
import androidx.compose.runtime.Composable

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal actual fun stableSystemBars(): WindowInsets = WindowInsets.systemBarsIgnoringVisibility
