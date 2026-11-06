package dev.cmdrchara.songlass.ui

import androidx.compose.runtime.Composable

/** The native chooser owns discovery and connection. Null where Google Cast is unavailable. */
@Composable
expect fun rememberCastPicker(): (() -> Unit)?
