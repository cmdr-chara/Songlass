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

/**
 * Root styling for the Settings index: the index cards sit on a slightly stronger surface than
 * subpage cards. The title is drawn by [MiuixSettingsRootTitle] inside the page content, so the
 * index keeps the same scrolling header behaviour as every other screen.
 *
 * [title] and [listState] are part of the shared `GlassLook.SettingsRootChrome` contract; the
 * index header no longer needs them because it is composed in the list like subpage headers.
 */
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

/**
 * The Settings index uses the same header as every Miuix settings subpage: one row with the back
 * control and the large title. The previous expanded-title recipe reserved a 72 dp band above the
 * title and swapped in a compact centred overlay while scrolling, which made the index look unlike
 * the rest of the app and left the space above the title empty.
 */
@Composable
internal fun MiuixSettingsRootTitle(title: String, backLabel: String, onBack: () -> Unit, modifier: Modifier) =
    MiuixHeading(title, backLabel, onBack, modifier = modifier, maxTitleLines = Int.MAX_VALUE)
