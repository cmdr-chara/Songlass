package dev.cmdrchara.songlass.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.LayoutDirection

/**
 * Adds [extra] to the trailing inset. Lists use it to reserve a gutter for the section index so
 * the index never paints over (or steals taps from) row menus and the play/shuffle controls.
 */
fun PaddingValues.withTrailingExtra(extra: Dp, layoutDirection: LayoutDirection): PaddingValues {
    if (extra == 0.dp) return this
    return PaddingValues(
        start = calculateStartPadding(layoutDirection),
        top = calculateTopPadding(),
        end = calculateEndPadding(layoutDirection) + extra,
        bottom = calculateBottomPadding(),
    )
}
