package dev.cmdrchara.songlass.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.cmdrchara.songlass.core.library.AlphabetSection
import dev.cmdrchara.songlass.designsystem.foundation.AppText
import dev.cmdrchara.songlass.designsystem.theme.AppTheme
import dev.cmdrchara.songlass.shared.resources.Res
import dev.cmdrchara.songlass.shared.resources.library_jump_letter
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/**
 * A slim A–Z index on the trailing edge of a long list, after Apple Music: the letters stay
 * visible while the list scrolls and a tap or a vertical drag jumps between sections. It replaces
 * the old button that opened a sheet, which also sat above the Play/Shuffle controls.
 */
@Composable
internal fun AlphabetRail(
    sections: List<AlphabetSection>,
    listState: LazyListState,
    itemIndex: (Int) -> Int,
    modifier: Modifier = Modifier,
) {
    if (sections.size < 2) return
    val colors = AppTheme.colors
    val reduceMotion = AppTheme.accessibility.reduceMotion
    val scope = rememberCoroutineScope()
    val jumpLabel = stringResource(Res.string.library_jump_letter)
    val currentItemIndex by rememberUpdatedState(itemIndex)
    var railHeightPx by remember { mutableIntStateOf(1) }
    var activeSection by remember { mutableStateOf<Int?>(null) }
    val activeState = rememberUpdatedState(activeSection)

    fun select(section: Int) {
        val target = section.coerceIn(sections.indices)
        if (activeState.value == target) return
        activeSection = target
        scope.launch {
            val item = currentItemIndex(target.coerceIn(sections.indices))
            if (item < 0) return@launch
            if (reduceMotion) listState.scrollToItem(item) else listState.animateScrollToItem(item)
        }
    }

    Column(
        modifier = modifier
            .width(28.dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.fill.copy(alpha = 0.86f))
            .onSizeChanged { railHeightPx = it.height.coerceAtLeast(1) }
            .semantics { contentDescription = jumpLabel }
            .pointerInput(sections, listState) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    select(((down.position.y / railHeightPx) * sections.size).toInt())
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break
                        if (!change.pressed) break
                        select(((change.position.y / railHeightPx) * sections.size).toInt())
                        change.consume()
                    }
                }
            }
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        sections.forEachIndexed { index, section ->
            AppText(
                text = section.label.take(1),
                style = AppTheme.typography.caption2,
                color = if (activeSection == index) colors.accent else colors.secondaryLabel,
            )
        }
    }
}
