package dev.cmdrchara.songlass.theme.miuix

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import dev.cmdrchara.songlass.designsystem.theme.AppTheme
import dev.cmdrchara.songlass.designsystem.theme.LocalAppColors

/** Only the Settings index adopts the native root card surface. */
internal val LocalMiuixSettingsRoot = staticCompositionLocalOf { false }

/** Root styling: index cards sit on a stronger surface than subpage cards. */
@Composable
internal fun MiuixSettingsRootChrome(
    enabled: Boolean,
    title: String,
    listState: LazyListState,
    content: @Composable () -> Unit,
) {
    val colors = AppTheme.colors
    val canvas = colors.background
    val surface = if (colors.isDark) Color(0xFF242424) else Color(0xFFF2F2F2)
    val rootColors = if (enabled) {
        colors.copy(background = canvas, secondaryBackground = surface, fill = surface)
    } else {
        colors
    }
    Box(Modifier.fillMaxSize().background(canvas)) {
        CompositionLocalProvider(LocalMiuixSettingsRoot provides enabled, LocalAppColors provides rootColors) {
            content()
        }
    }
}

/** Same header row as every settings subpage. */
@Composable
internal fun MiuixSettingsRootTitle(title: String, backLabel: String, onBack: () -> Unit, modifier: Modifier) =
    MiuixHeading(title, backLabel, onBack, modifier = modifier, maxTitleLines = Int.MAX_VALUE)
