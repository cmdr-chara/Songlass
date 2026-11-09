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

/** How much the held bubble inflates: 78/56 of its rest width. */
private const val PressedBubbleScale = 78f / 56f

/**
 * Shared dock-pursuit state for the Liquid tab pill — the Gesteur pattern.
 *
 * One press depth, one width/height press pair and one follower per bar. The pill
 * follows its destination via a frame-by-frame spring follower, so the finger can
 * retarget every frame without restarting the spring from rest. All values are
 * read from graphicsLayer and draw callbacks, so motion never recomposes the bar.
 */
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
    val pressProgress: Float get() = pressAnimation.value
    val settledDestination: Int get() = destination.toInt().coerceIn(0, lastIndex)

    /**
     * Retarget the pill to a slot without starting any intermediate or retarget
     * spring. The shared critically-damped follower in [followDestination] reads
     * [destination] on every frame, so the pill attaches directly to the new
     * destination and settles without first swinging left. [keepVelocity]
     * preserves the momentum born with a strong swipe; otherwise any stale
     * pointer velocity is dropped in place (position unchanged).
     */
    fun moveTo(index: Int, keepVelocity: Boolean = false) {
        destination = index.toFloat().coerceIn(0f, lastIndex.toFloat())
        if (!keepVelocity) {
            // Direct in-place retarget: clear stale velocity so the pure follower
            // does not carry the pill leftward before the destination applies.
            pill.snapTo(pill.value, velocity = 0f)
        }
        // Keep-velocity path preserves the momentum born with the press.
    }

    /**
     * Directly attaches a released drag to its destination: sets [destination]
     * and re-arms the pure follower without an intermediate spring bounce.
     * The pill continues from its current position and velocity, so no
     * retarget spring oscillates it left before it settles right.
     */
    fun attachToDestination(index: Int) {
        destination = index.toFloat().coerceIn(0f, lastIndex.toFloat())
    }

    /** Jumps the pill to an index without a spring, used by the reduced-motion path. */
    fun snapTo(index: Float) {
        pill.snapTo(index)
    }

    fun dragBySlots(delta: Float) {
        destination = (destination + delta).coerceIn(0f, lastIndex.toFloat())
    }

    /** Continuous drag: destination follows the finger in slot units, clamped to the range. */
    fun dragTo(slotsFloat: Float) {
        destination = slotsFloat.coerceIn(0f, lastIndex.toFloat())
    }

    /** Horizontal scale including the speed-based stretch applied to the pill. */
    fun stretchedScaleX(): Float {
        if (reducedMotion) return 1f
        val stretch = (normalizedVelocity() * 0.75f).coerceIn(-0.2f, 0.2f)
        return scaleXAnimation.value / (1f - stretch)
    }

    /** Vertical scale including the speed-based squash applied to the pill. */
    fun stretchedScaleY(): Float {
        if (reducedMotion) return 1f
        val stretch = (normalizedVelocity() * 0.25f).coerceIn(-0.2f, 0.2f)
        return scaleYAnimation.value * (1f - stretch)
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

    /**
     * Releases the press after the pill has essentially arrived. The pill therefore travels
     * inflated and deflates where it lands, instead of shrinking while still in flight.
     */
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

    /**
     * Pure critically-damped pursuit: the pill follows its destination frame by
     * frame with no intervening retarget spring. Damping 1.0 with stiffness 1000
     * and threshold 0.001 settles without oscillation, so a fast swipe right from
     * Library never overshoots left before arriving.
     */
    suspend fun followDestination() {
        pill.follow(
            target = { destination },
            dampingRatio = 1.0f,
            stiffness = 1000f,
            threshold = 0.001f,
        )
    }

    private fun normalizedVelocity(): Float {
        val span = lastIndex.coerceAtLeast(1).toFloat()
        return pill.velocity / span / 10f
    }

    companion object {
        fun applyInitialScale(modifier: Modifier, motion: DockPillMotion) = modifier.graphicsLayer {
            scaleX = motion.stretchedScaleX()
            scaleY = motion.stretchedScaleY()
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
