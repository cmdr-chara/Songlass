package dev.cmdrchara.songlass.ui

import androidx.compose.runtime.Composable

internal data class CollectionStatusBarAppearance(val destination: ScreenDestination, val lightIcons: Boolean)

/** Keeps system bar icons legible over the current appearance and modal backdrop. */
@Composable
expect fun SystemBarAppearance(lightIcons: Boolean, navigationLightIcons: Boolean = lightIcons)
