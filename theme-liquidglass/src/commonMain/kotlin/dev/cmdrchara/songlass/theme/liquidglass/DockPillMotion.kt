package dev.cmdrchara.songlass.theme.liquidglass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Modifier
import dev.cmdrchara.songlass.designsystem.TabItem
import dev.cmdrchara.songlass.designsystem.foundation.SpringFollower
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.abs

/** Press lift that inflates and deflates where the pill lands, instead of shrinking mid-flight. */
private const val PillLiftStiffness = 740f

/** Held bubble inflates to 1.06x; the lift supplies the rest of the motion. */
private const val PressedBubbleScale = 1.06f

/** Pill position state: one follower per bar, read from draw callbacks so motion never recomposes. */
@Stable
internal class DockPillMotion(
    private val scope: CoroutineScope,
    initialIndex: Int,
    private val tabCount: Int,
    val reducedMotion: Boolean,
) {
    private val pill = SpringFollower(initialIndex.toFloat())
    var destination by mutableFloatStateOf(initialIndex.toFloat())
        private set

    private val pressAnimation = Animatable(0f, 0.001f)
    private val scaleXAnimation = Animatable(1f, 0.001f)
    private val scaleYAnimation = Animatable(1f, 0.001f)

    private var pressJob: Job? = null
    private var releaseJob: Job? = null

    private val pressSpring = spring<Float>(1f, 1000f, 0.001f)
    private val scaleXSpring = spring<Float>(0.6f, 250f, 0.001f)
    private val scaleYSpring = spring<Float>(0.7f, 250f, 0.001f)

    val lastIndex: Int get() = (tabCount - 1).coerceAtLeast(0)
    val location: Float get() = pill.value
    val velocity: Float get() = pill.velocity

    /** Sets the destination; unless [keepVelocity] is set, stale velocity is dropped. */
    fun moveTo(index: Int, keepVelocity: Boolean = false) {
        destination = index.toFloat().coerceIn(0f, lastIndex.toFloat())
        if (!keepVelocity) {
            pill.snapTo(pill.value, velocity = 0f)
        }
    }

    /** Sets the destination without touching position or velocity. */
    fun attachToDestination(index: Int) {
        destination = index.toFloat().coerceIn(0f, lastIndex.toFloat())
    }

    fun snapTo(index: Float) {
        pill.snapTo(index)
    }

    fun dragTo(slotsFloat: Float) {
        destination = slotsFloat.coerceIn(0f, lastIndex.toFloat())
    }

    /** Deepens the press while the finger is down and inflates the pill. */
    fun press() {
        pressJob?.cancel()
        releaseJob?.cancel()
        pressJob = scope.launch {
            if (reducedMotion) {
                pressAnimation.snapTo(1f)
            } else {
                launch { pressAnimation.animateTo(1f, pressSpring) }
                launch { scaleXAnimation.animateTo(PressedBubbleScale, scaleXSpring) }
                launch { scaleYAnimation.animateTo(PressedBubbleScale, scaleYSpring) }
            }
        }
    }

    /** Deflates the press only after the pill reaches its destination. */
    fun releaseAfterTravel() {
        releaseJob?.cancel()
        releaseJob = scope.launch {
            if (!reducedMotion) {
                withFrameNanos { }
                val settledThreshold = lastIndex.coerceAtLeast(1) * 0.025f
                snapshotFlow { pill.value to destination }
                    .first { (position, target) -> abs(position - target) < settledThreshold }
            }
            if (reducedMotion) {
                pressAnimation.snapTo(0f)
                scaleXAnimation.snapTo(1f)
                scaleYAnimation.snapTo(1f)
            } else {
                launch { pressAnimation.animateTo(0f, pressSpring) }
                launch { scaleXAnimation.animateTo(1f, scaleXSpring) }
                launch { scaleYAnimation.animateTo(1f, scaleYSpring) }
            }
        }
    }

    /** Critically-damped follower: settles without oscillation. */
    suspend fun followDestination() {
        pill.follow(
            target = { destination },
            dampingRatio = 1.0f,
            stiffness = 1000f,
            threshold = 0.001f,
        )
    }

    fun pressedScaleX(): Float = if (reducedMotion) 1f else scaleXAnimation.value

    fun pressedScaleY(): Float = if (reducedMotion) 1f else scaleYAnimation.value

    companion object {
        fun applyInitialScale(modifier: Modifier, motion: DockPillMotion) = modifier.graphicsLayer {
            scaleX = motion.pressedScaleX()
            scaleY = motion.pressedScaleY()
        }
    }
}

/** Shared lifecycle-safe holder: one motion per bar composition. */
@Composable
internal fun rememberDockPillMotion(
    selected: Int,
    tabCount: Int,
    reduceMotion: Boolean,
): DockPillMotion {
    val scope = rememberCoroutineScope()
    val motion = remember(tabCount, reduceMotion) {
        DockPillMotion(
            scope = scope,
            initialIndex = selected.coerceIn(0, tabCount - 1),
            tabCount = tabCount,
            reducedMotion = reduceMotion,
        )
    }
    LaunchedEffect(motion) {
        if (motion.reducedMotion) {
            // Reduced motion still updates position and selection, just without a travel.
            snapshotFlow { motion.destination }.collect { motion.snapTo(it) }
            return@LaunchedEffect
        }
        while (true) {
            snapshotFlow { motion.destination }
                .first { it != motion.location || motion.velocity != 0f }
            motion.followDestination()
        }
    }
    return motion
}

/** Convenience: a remembered motion shared by the pill subtree. */
@Composable
internal fun rememberTabPillMotion(
    tabs: List<TabItem>,
    selectedTab: Int,
    includeSearch: Boolean,
    reduceMotion: Boolean,
): DockPillMotion {
    val slots = remember(tabs, includeSearch) { if (includeSearch) tabs.indices.toList() else tabs.indices.filterNot { tabs[it].isSearch } }
    val selectedSlot = slots.indexOf(selectedTab)
    return rememberDockPillMotion(selectedSlot.coerceIn(0, slots.lastIndex.coerceAtLeast(0)), slots.size, reduceMotion)
}
