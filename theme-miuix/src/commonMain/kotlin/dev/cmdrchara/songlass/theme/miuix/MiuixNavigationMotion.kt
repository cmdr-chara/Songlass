package dev.cmdrchara.songlass.theme.miuix

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import dev.cmdrchara.songlass.designsystem.foundation.SpringFollower
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign

private const val PressedPillScale = 78f / 56f
private const val PillStretchX = 0.75f
private const val PillStretchY = 0.25f
private const val StretchLimit = 0.2f

/** Continuous spring follower and press deformation for the Miuix floating dock. */
@Stable
internal class DockMotion(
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

    private val pressSpring = spring<Float>(1f, 1000f, 0.001f)
    private val scaleXSpring = spring<Float>(0.6f, 250f, 0.001f)
    private val scaleYSpring = spring<Float>(0.7f, 250f, 0.001f)
    private val driftSpring = spring<Float>(1f, 300f, 0.5f)

    val lastIndex: Int get() = (tabCount - 1).coerceAtLeast(0)
    val location: Float get() = pill.value
    val velocity: Float get() = pill.velocity
    val pressProgress: Float get() = if (reducedMotion) 0f else pressAnimation.value
    val driftPx: Float get() = driftAnimation.value
    val settledDestination: Int get() = destination.roundToInt().coerceIn(0, lastIndex)

    fun plateOffsetPx(barWidthPx: Float, rubberBandPx: Float): Float {
        if (reducedMotion || barWidthPx <= 0f) return 0f
        val fraction = (driftAnimation.value / barWidthPx).coerceIn(-1f, 1f)
        return rubberBandPx * sign(fraction) * EaseOut.transform(abs(fraction))
    }

    fun moveTo(index: Int) {
        destination = index.toFloat().coerceIn(0f, lastIndex.toFloat())
    }

    fun snapTo(index: Float) {
        pill.snapTo(index)
    }

    fun dragBySlots(delta: Float) {
        destination = (destination + delta).coerceIn(0f, lastIndex.toFloat())
    }

    fun stretchedScaleX(): Float {
        if (reducedMotion) return 1f
        val stretch = (normalizedVelocity() * PillStretchX).coerceIn(-StretchLimit, StretchLimit)
        return scaleXAnimation.value / (1f - abs(stretch))
    }

    fun stretchedScaleY(): Float {
        if (reducedMotion) return 1f
        val stretch = (normalizedVelocity() * PillStretchY).coerceIn(-StretchLimit, StretchLimit)
        return scaleYAnimation.value * (1f - abs(stretch))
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

    fun press() {
        pressJob?.cancel()
        releaseJob?.cancel()
        pressJob = scope.launch {
            if (reducedMotion) {
                pressAnimation.snapTo(0f)
            } else {
                launch { pressAnimation.animateTo(1f, pressSpring) }
                launch { scaleXAnimation.animateTo(PressedPillScale, scaleXSpring) }
                launch { scaleYAnimation.animateTo(PressedPillScale, scaleYSpring) }
            }
        }
    }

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

    suspend fun followDestination() {
        pill.follow(
            target = { destination },
            dampingRatio = 1f,
            stiffness = 1000f,
            threshold = 0.001f,
        )
    }

    private fun normalizedVelocity(): Float {
        val span = lastIndex.coerceAtLeast(1).toFloat()
        return pill.velocity / span / 10f
    }
}

@Composable
internal fun rememberDockMotion(selected: Int, tabCount: Int, reducedMotion: Boolean): DockMotion {
    val scope = rememberCoroutineScope()
    val motion = remember(tabCount, reducedMotion) {
        DockMotion(
            scope = scope,
            initialIndex = selected.coerceIn(0, (tabCount - 1).coerceAtLeast(0)),
            tabCount = tabCount,
            reducedMotion = reducedMotion,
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

/** Additive spotlight under the travelling pill while the dock is held. */
@Stable
internal class DockHighlight(
    private val scope: CoroutineScope,
    private val reducedMotion: Boolean,
) {
    private val glow = Animatable(0f, 0.001f)
    private val glowSpring = spring<Float>(0.5f, 300f, 0.001f)

    fun start() {
        scope.launch {
            if (reducedMotion) glow.snapTo(0f) else glow.animateTo(1f, glowSpring)
        }
    }

    fun stop() {
        scope.launch {
            if (reducedMotion) glow.snapTo(0f) else glow.animateTo(0f, glowSpring)
        }
    }

    fun drawModifier(spotX: (width: Float) -> Float): Modifier = Modifier.drawWithContent {
        val strength = glow.value
        if (strength > 0.001f) {
            drawRect(Color.White.copy(alpha = 0.06f * strength), blendMode = BlendMode.Plus)
            val spot = Color.White.copy(alpha = 0.12f * strength)
            drawRect(
                brush = Brush.radialGradient(
                    0f to spot,
                    0.5f to spot,
                    1f to Color.Transparent,
                    center = Offset(spotX(size.width).coerceIn(0f, size.width), size.height / 2f),
                    radius = (size.minDimension * 1.2f).coerceAtLeast(1f),
                ),
                blendMode = BlendMode.Plus,
            )
        }
        drawContent()
    }
}

internal suspend fun PointerInputScope.detectDockGestures(
    tabCount: Int,
    slotWidthPx: Float,
    barWidthPx: Float,
    insetPx: Float,
    isLtr: Boolean,
    onPress: (index: Int) -> Unit,
    onMove: (deltaX: Float, insideBar: Boolean) -> Unit,
    onRelease: () -> Unit,
    onCancel: () -> Unit,
) {
    if (tabCount <= 0 || slotWidthPx <= 0f || barWidthPx <= 0f) return

    fun indexAt(x: Float): Int {
        val logical = if (isLtr) x else barWidthPx - x
        return ((logical - insetPx) / slotWidthPx).toInt().coerceIn(0, tabCount - 1)
    }

    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        down.consume()
        onPress(indexAt(down.position.x))
        var pointer = down.id
        var previousX = down.position.x
        var totalDx = 0f
        var released = false
        var cancelled = false
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val change = event.changes.firstOrNull { it.id == pointer } ?: break
            if (!change.pressed) {
                val continuation = event.changes.firstOrNull { it.pressed && it.id != pointer }
                if (continuation == null) {
                    change.consume()
                    val slop = viewConfiguration.touchSlop
                    val inVerticalBounds = change.position.y in -slop..(size.height + slop)
                    if (abs(totalDx) > slop || inVerticalBounds) {
                        released = true
                        onRelease()
                    } else {
                        cancelled = true
                        onCancel()
                    }
                    break
                }
                change.consume()
                pointer = continuation.id
                previousX = continuation.position.x
                continue
            }
            val x = change.position.x
            change.consume()
            val dx = x - previousX
            if (dx != 0f) {
                totalDx += dx
                val inside = x in 0f..barWidthPx && previousX in 0f..barWidthPx
                onMove(dx, inside)
                previousX = x
            }
        }
        if (!released && !cancelled) onCancel()
    }
}
