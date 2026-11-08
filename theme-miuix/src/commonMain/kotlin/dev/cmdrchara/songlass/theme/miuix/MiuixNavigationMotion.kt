package dev.cmdrchara.songlass.theme.miuix

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import dev.cmdrchara.songlass.designsystem.foundation.SpringFollower
import kotlinx.coroutines.flow.first

/**
 * One pursuit spring for every input path. The finger, taps and external selection all move
 * the same destination, so a new gesture interrupts the previous travel instead of restarting it.
 */
@Stable
internal class NavigationMotion(initial: Int) {
    val location = SpringFollower(initial.toFloat())
    var destination by mutableFloatStateOf(initial.toFloat())
    var touching by mutableStateOf(false)
}

@Composable
internal fun rememberNavigationMotion(initial: Int, count: Int, reduced: Boolean): NavigationMotion {
    val motion = remember(count) { NavigationMotion(initial.coerceIn(0, count - 1)) }
    LaunchedEffect(motion, reduced) {
        // Reduced motion reads the committed selection directly and never animates the capsule.
        if (reduced) {
            motion.location.snapTo(motion.destination)
            return@LaunchedEffect
        }
        // Start from the committed position so turning an accommodation back off cannot
        // replay a travel that began before it was enabled.
        motion.location.snapTo(motion.destination)
        while (true) {
            // Wake only when there is distance to cover; otherwise the bar idles without frames.
            snapshotFlow { motion.destination }.first { it != motion.location.value || motion.location.velocity != 0f }
            motion.location.follow(
                target = { motion.destination },
                dampingRatio = 0.90f,
                stiffness = 780f,
                threshold = 0.001f,
            )
        }
    }
    return motion
}
