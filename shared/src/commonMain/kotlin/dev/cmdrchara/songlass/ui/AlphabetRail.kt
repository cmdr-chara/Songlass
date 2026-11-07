package dev.cmdrchara.songlass.ui

import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.key
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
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
 * visible while the list scrolls and tapping one jumps to its section. It replaces the old button
 * that opened a sheet, which also sat above the Play/Shuffle controls.
 *
 * Letters are separate touch targets rather than one drag surface: with a handful of sections the
 * index stays a small pill and every jump lands where the label says.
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
    val jumpLabel = stringResource(Res.string.library_jump_letter)
    // A short fade/slide keeps the index from appearing abruptly over the list.
    val appear = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!reduceMotion) appear.animateTo(1f, tween(durationMillis = 180))
    }
    val currentItemIndex by rememberUpdatedState(itemIndex)
    var activeSection by remember { mutableStateOf<Int?>(null) }
    // The index shows the whole alphabet, like a contact list: letters without a section stay
    // visible but dimmed, so the rail keeps the same shape as the library grows.
    val sectionsByLabel = remember(sections) { sections.associateBy { it.label } }
    val letters = remember(sections) { buildList {
        ('A'..'Z').forEach { add(it.toString()) }
        if ("#" in sectionsByLabel) add("#")
    } }

    fun jump(label: String) {
        val section = sectionsByLabel[label] ?: return
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        activeSection = sections.indexOf(section)
        scope.launch {
            val item = currentItemIndex(section.firstIndex)
            if (item < 0) return@launch
            if (reduceMotion) listState.scrollToItem(item) else listState.animateScrollToItem(item)
        }
    }

    Column(
        modifier = modifier
            .width(24.dp)
            .padding(vertical = 4.dp)
            .graphicsLayer {
                alpha = appear.value
                translationX = (1f - appear.value) * 10.dp.toPx()
            }
            .semantics { contentDescription = jumpLabel },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        letters.forEach { letter ->
            key(letter) {
                val available = letter in sectionsByLabel
                val active = available && sectionsByLabel[letter] == sections.getOrNull(activeSection ?: -1)
                val interaction = remember { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                val scale by animateFloatAsState(
                    targetValue = when { pressed -> 0.78f; active -> 1.28f; else -> 1f },
                    animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.55f, stiffness = 900f),
                    label = "railLetterScale",
                )
                val color by animateColorAsState(
                    targetValue = when {
                        active -> colors.accent
                        available -> colors.secondaryLabel
                        else -> colors.tertiaryLabel.copy(alpha = 0.55f)
                    },
                    animationSpec = if (reduceMotion) snap() else tween(durationMillis = 140),
                    label = "railLetterColor",
                )
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .then(
                            if (available) {
                                Modifier.clickable(
                                    interactionSource = interaction,
                                    indication = null,
                                    role = Role.Button,
                                ) { jump(letter) }
                            } else Modifier,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    AppText(text = letter, style = AppTheme.typography.caption2, color = color)
                }
            }
        }
    }
}
