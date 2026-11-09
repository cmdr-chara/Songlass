package dev.cmdrchara.songlass.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.cmdrchara.songlass.core.library.AlphabetSection
import dev.cmdrchara.songlass.designsystem.foundation.AppText
import dev.cmdrchara.songlass.designsystem.theme.AppTheme
import dev.cmdrchara.songlass.shared.resources.Res
import dev.cmdrchara.songlass.shared.resources.library_jump_letter
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

/** Width of the trailing index, shared with the list gutter reserved while it is visible. */
internal val SectionIndexWidth = 26.dp

/**
 * The trailing A–Z section index, modelled on the iOS/UIKit indexed list: the strip owns the whole
 * trailing edge, so a press never falls through to the list row underneath. Dragging along it
 * scrubs the sections, the touched letter grows and highlights, and a large bubble with the current
 * letter sits to the left of the strip (the finger would otherwise cover it).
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
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val jumpLabel = stringResource(Res.string.library_jump_letter)
    val sectionsByLabel = remember(sections) { sections.associateBy { it.label } }
    val letters = remember(sections) {
        buildList {
            ('A'..'Z').forEach { add(it.toString()) }
            if ("#" in sectionsByLabel) add("#")
        }
    }
    val availableIndexes = remember(letters, sectionsByLabel) {
        letters.indices.filter { letters[it] in sectionsByLabel }
    }
    val currentItemIndex by rememberUpdatedState(itemIndex)
    val appear = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!reduceMotion) appear.animateTo(1f, tween(durationMillis = 180))
    }
    var stripHeightPx by remember { mutableIntStateOf(1) }
    var pressedIndex by remember { mutableStateOf<Int?>(null) }
    var pressedYPx by remember { mutableFloatStateOf(0f) }
    var lastJumpedLetter by remember { mutableStateOf<String?>(null) }

    fun nearestSectionLetter(index: Int): String? {
        if (availableIndexes.isEmpty()) return null
        letters.getOrNull(index)?.let { if (it in sectionsByLabel) return it }
        val nearest = availableIndexes.minByOrNull { abs(it - index) } ?: return null
        return letters[nearest]
    }

    fun select(index: Int, y: Float) {
        val bounded = index.coerceIn(letters.indices)
        pressedIndex = bounded
        pressedYPx = y
        val letter = nearestSectionLetter(bounded) ?: return
        if (letter == lastJumpedLetter) return
        lastJumpedLetter = letter
        val section = sectionsByLabel[letter] ?: return
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        scope.launch {
            val item = currentItemIndex(section.firstIndex)
            if (item < 0) return@launch
            // Scrubbing must track the finger: no animation that would lag behind the drag.
            listState.scrollToItem(item)
        }
    }

    val bubbleAlpha by animateFloatAsState(
        targetValue = if (pressedIndex != null) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else tween(durationMillis = 110),
        label = "indexBubbleAlpha",
    )
    val bubbleScale by animateFloatAsState(
        targetValue = if (pressedIndex != null) 1f else 0.86f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.6f, stiffness = 700f),
        label = "indexBubbleScale",
    )

    Box(
        modifier = modifier
            // Narrow enough to sit outside the row "…" controls: the old 44 dp strip painted the
            // letters on top of them and swallowed their taps.
            .width(SectionIndexWidth)
            .fillMaxHeight()
            .graphicsLayer {
                alpha = appear.value
                translationX = (1f - appear.value) * 12.dp.toPx()
            }
            .semantics { contentDescription = jumpLabel }
            .onSizeChanged { stripHeightPx = it.height.coerceAtLeast(1) }
            .pointerInput(letters, sections) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    select(indexAt(down.position.y, stripHeightPx, letters.size), down.position.y)
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull() ?: break
                            if (!change.pressed) break
                            change.consume()
                            select(indexAt(change.position.y, stripHeightPx, letters.size), change.position.y)
                        }
                    } finally {
                        pressedIndex = null
                        lastJumpedLetter = null
                    }
                }
            },
    ) {
        Column(
            Modifier.fillMaxHeight().padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            letters.forEachIndexed { index, letter ->
                key(letter) {
                    val available = letter in sectionsByLabel
                    val active = pressedIndex == index && available
                    val scale by animateFloatAsState(
                        targetValue = if (active) 1.4f else 1f,
                        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.55f, stiffness = 900f),
                        label = "indexLetterScale",
                    )
                    val color by animateColorAsState(
                        targetValue = when {
                            active -> colors.accent
                            available -> colors.secondaryLabel
                            else -> colors.tertiaryLabel.copy(alpha = 0.5f)
                        },
                        animationSpec = if (reduceMotion) snap() else tween(durationMillis = 120),
                        label = "indexLetterColor",
                    )
                    Box(
                        modifier = Modifier.size(20.dp).graphicsLayer { scaleX = scale; scaleY = scale },
                        contentAlignment = Alignment.Center,
                    ) {
                        AppText(text = letter, style = AppTheme.typography.caption2, color = color)
                    }
                }
            }
        }

        // Large bubble, placed left of the strip so the finger never covers it.
        pressedIndex?.let { index ->
            val bubbleSize = 58.dp
            val bubbleSizePx = with(density) { bubbleSize.toPx() }
            val gapPx = with(density) { 10.dp.toPx() }
            // Clear the row's trailing "…" control (a 48 dp touch target) as well as the strip:
            // the bubble used to sit on top of it and clipped the menu glyph.
            val trailingControlsPx = with(density) { 54.dp.toPx() }
            val topPx = (pressedYPx - bubbleSizePx / 2f)
                .coerceIn(0f, (stripHeightPx - bubbleSizePx).coerceAtLeast(0f))
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        alpha = bubbleAlpha
                        scaleX = bubbleScale
                        scaleY = bubbleScale
                        translationX = -bubbleSizePx - gapPx - trailingControlsPx
                        translationY = topPx
                    }
                    // requiredSize: the strip is only 26 dp wide, and a plain size() would be
                    // coerced to that width, squashing the bubble behind the letter.
                    .requiredSize(bubbleSize)
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.secondaryBackground.copy(alpha = 0.96f)),
                contentAlignment = Alignment.Center,
            ) {
                AppText(
                    text = letters.getOrElse(index) { "" }.take(1),
                    style = AppTheme.typography.title2.copy(fontSize = 30.sp),
                    color = colors.accent,
                )
            }
        }
    }
}

/** Splits the strip into equal bands, one per letter, as the contacts-style index does. */
private fun indexAt(y: Float, heightPx: Int, count: Int): Int {
    val safeHeight = heightPx.coerceAtLeast(1)
    val ratio = (y / safeHeight).coerceIn(0f, 0.9999f)
    return (ratio * count).toInt().coerceIn(0, count - 1)
}
