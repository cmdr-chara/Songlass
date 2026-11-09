package dev.cmdrchara.songlass.ui

import androidx.compose.runtime.Composable

@Composable
actual fun rememberPersonalFont(id: String?, onImported: (String) -> Unit): PersonalFont? = null

@Composable
actual fun PlayerImmersiveMode(enabled: Boolean) = Unit

actual val supportsPlayerImmersiveMode: Boolean = false
