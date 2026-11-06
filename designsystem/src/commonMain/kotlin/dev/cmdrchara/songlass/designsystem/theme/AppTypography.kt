package dev.cmdrchara.songlass.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle

/**
 * Text styles named after the Apple HIG Dynamic Type styles. Every UI style maps them
 * to its own fonts and sizes, so screens only pick a role.
 */
@Immutable
data class AppTypography(
    val largeTitle: TextStyle,
    val title1: TextStyle,
    val title2: TextStyle,
    val title3: TextStyle,
    val headline: TextStyle,
    val body: TextStyle,
    val callout: TextStyle,
    val subheadline: TextStyle,
    val footnote: TextStyle,
    val caption1: TextStyle,
    val caption2: TextStyle,
)

val LocalAppTypography = staticCompositionLocalOf<AppTypography> { error("No AppTypography provided: wrap the UI in a theme") }

/** Optional user font; null preserves each theme's native typography. */
val LocalPersonalFontFamily = staticCompositionLocalOf<androidx.compose.ui.text.font.FontFamily?> { null }

internal fun AppTypography.withFamily(family: androidx.compose.ui.text.font.FontFamily): AppTypography = copy(
    largeTitle = largeTitle.copy(fontFamily = family), title1 = title1.copy(fontFamily = family),
    title2 = title2.copy(fontFamily = family), title3 = title3.copy(fontFamily = family),
    headline = headline.copy(fontFamily = family), body = body.copy(fontFamily = family),
    callout = callout.copy(fontFamily = family), subheadline = subheadline.copy(fontFamily = family),
    footnote = footnote.copy(fontFamily = family), caption1 = caption1.copy(fontFamily = family),
    caption2 = caption2.copy(fontFamily = family),
)
