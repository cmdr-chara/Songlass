package dev.cmdrchara.songlass.theme.liquidglass

// The unified glass renderer is retired: nav chrome samples the shared Miuix backdrop.
internal actual val unifiedNavigationSupported: Boolean = false
internal actual fun createNavigationShader(): NavigationShader? = null

internal actual fun createNavigationInkShader(): NavigationInkShader? = null
