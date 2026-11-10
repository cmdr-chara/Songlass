package dev.cmdrchara.songlass.theme.liquidglass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import dev.cmdrchara.songlass.designsystem.TabItem
import dev.cmdrchara.songlass.designsystem.foundation.SpringFollower
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

private const val PressedPillScaleX = 1.14f
private const val PressedPillScaleY = 1.24f
private const val PillStretchX = 0.65f
private const val PillStretchY = 0.24f
private const val PillStretchLimit = 0.18f

/** Continuous pursuit and lift state for the Liquid Glass selection pill. */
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
    private val driftAnimation = Animatable(0f, 0.01f)

    private var pressJob: Job? = null
    private var releaseJob: Job? = null

    private val formSpring = spring<Float>(dampingRatio = 0.96f, stiffness = 1100f, visibilityThreshold = 0.001f)
    private val subsideSpring = spring<Float>(dampingRatio = 0.88f, stiffness = 380f, visibilityThreshold = 0.001f)
    private val scaleXSpring = spring<Float>(dampingRatio = 0.66f, stiffness = 320f, visibilityThreshold = 0.001f)
    private val scaleYSpring = spring<Float>(dampingRatio = 0.72f, stiffness = 340f, visibilityThreshold = 0.001f)
    private val driftSpring = spring<Float>(dampingRatio = 0.92f, stiffness = 340f, visibilityThreshold = 0.5f)

    val lastIndex: Int get() = (tabCount - 1).coerceAtLeast(0)
    val location: Float get() = pill.value
    val velocity: Float get() = pill.velocity
    val pressProgress: Float get() = if (reducedMotion) 0f else pressAnimation.value

    fun moveTo(index: Int, keepVelocity: Boolean = false) {
        destination = index.toFloat().coerceIn(0f, lastIndex.toFloat())
        if (!keepVelocity) {
            pill.snapTo(pill.value, velocity = 0f)
        }
    }

    fun attachToDestination(index: Int) {
        destination = index.toFloat().coerceIn(0f, lastIndex.toFloat())
    }

    fun snapTo(index: Float) {
        pill.snapTo(index)
    }

    fun dragTo(slotsFloat: Float) {
        destination = slotsFloat.coerceIn(0f, lastIndex.toFloat())
    }

    fun dragPlate(deltaPx: Float) {
        if (reducedMotion || deltaPx == 0f) return
        scope.launch { driftAnimation.snapTo(driftAnimation.value + deltaPx) }
    }

    fun settlePlate() {
        scope.launch {
            if (reducedMotion) driftAnimation.snapTo(0f) else driftAnimation.animateTo(0f, driftSpring)
        }
    }

    fun plateOffsetPx(barWidthPx: Float, rubberBandPx: Float): Float {
        if (reducedMotion || barWidthPx <= 0f) return 0f
        val fraction = (driftAnimation.value / barWidthPx).coerceIn(-1f, 1f)
        return rubberBandPx * sign(fraction) * EaseOut.transform(abs(fraction))
    }

    fun press() {
        pressJob?.cancel()
        releaseJob?.cancel()
        pressJob = scope.launch {
            if (reducedMotion) {
                pressAnimation.snapTo(0f)
            } else {
                launch { pressAnimation.animateTo(1f, formSpring) }
                launch { scaleXAnimation.animateTo(PressedPillScaleX, scaleXSpring) }
                launch { scaleYAnimation.animateTo(PressedPillScaleY, scaleYSpring) }
            }
        }
    }

    fun releaseAfterTravel() {
        releaseJob?.cancel()
        releaseJob = scope.launch {
            if (!reducedMotion) {
                withFrameNanos { }
                val settledThreshold = lastIndex.coerceAtLeast(1) * 0.03f
                snapshotFlow { pill.value to destination }
                    .first { (position, target) -> abs(position - target) < settledThreshold }
            }
            if (reducedMotion) {
                pressAnimation.snapTo(0f)
                scaleXAnimation.snapTo(1f)
                scaleYAnimation.snapTo(1f)
            } else {
                launch { pressAnimation.animateTo(0f, subsideSpring) }
                launch { scaleXAnimation.animateTo(1f, scaleXSpring) }
                launch { scaleYAnimation.animateTo(1f, scaleYSpring) }
            }
        }
    }

    suspend fun followDestination() {
        pill.follow(
            target = { destination },
            dampingRatio = 0.94f,
            stiffness = 900f,
            threshold = 0.001f,
        )
    }

    fun stretchedScaleX(): Float {
        if (reducedMotion) return 1f
        val stretch = (normalizedVelocity() * PillStretchX).coerceIn(-PillStretchLimit, PillStretchLimit)
        return scaleXAnimation.value / (1f - abs(stretch))
    }

    fun stretchedScaleY(): Float {
        if (reducedMotion) return 1f
        val stretch = (normalizedVelocity() * PillStretchY).coerceIn(-PillStretchLimit, PillStretchLimit)
        return scaleYAnimation.value * (1f - abs(stretch))
    }

    private fun normalizedVelocity(): Float {
        val span = lastIndex.coerceAtLeast(1).toFloat()
        return pill.velocity / span / 9f
    }

    companion object {
        fun applyInitialScale(modifier: Modifier, motion: DockPillMotion) = modifier.graphicsLayer {
            scaleX = motion.stretchedScaleX()
            scaleY = motion.stretchedScaleY()
        }
    }
}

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
            initialIndex = selected.coerceIn(0, (tabCount - 1).coerceAtLeast(0)),
            tabCount = tabCount,
            reducedMotion = reduceMotion,
        )
    }
    LaunchedEffect(motion) {
        if (motion.reducedMotion) {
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

@Composable
internal fun rememberTabPillMotion(
    tabs: List<TabItem>,
    selectedTab: Int,
    includeSearch: Boolean,
    reduceMotion: Boolean,
): DockPillMotion {
    val slots = remember(tabs, includeSearch) {
        if (includeSearch) tabs.indices.toList() else tabs.indices.filterNot { tabs[it].isSearch }
    }
    val selectedSlot = slots.indexOf(selectedTab)
    return rememberDockPillMotion(selectedSlot.coerceIn(0, slots.lastIndex.coerceAtLeast(0)), slots.size, reduceMotion)
}
