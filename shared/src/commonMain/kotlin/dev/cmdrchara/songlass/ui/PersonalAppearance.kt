package dev.cmdrchara.songlass.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.font.FontFamily

data class PersonalFont(
    val family: FontFamily?,
    val name: String?,
    val busy: Boolean,
    val failed: Boolean,
    val import: () -> Unit,
)

val LocalPersonalFont = staticCompositionLocalOf<PersonalFont?> { null }

@Composable
expect fun rememberPersonalFont(id: String?, onImported: (String) -> Unit): PersonalFont?

@Composable
expect fun PlayerImmersiveMode(enabled: Boolean)

expect val supportsPlayerImmersiveMode: Boolean
