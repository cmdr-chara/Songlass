package dev.cmdrchara.songlass.theme.miuix

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.highlight.BloomStroke
import top.yukonga.miuix.kmp.blur.highlight.Highlight
import top.yukonga.miuix.kmp.blur.highlight.LightPosition
import top.yukonga.miuix.kmp.blur.highlight.LightSource
import top.yukonga.miuix.kmp.blur.sensor.rememberDeviceTilt
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** Paints multiple backdrop planes into one scene so a single lens pass refracts all of them. */
internal class NavigationScene(private val planes: List<Backdrop>) : Backdrop {
    override val isCoordinatesDependent get() = planes.any { it.isCoordinatesDependent }
    override val offsetResidualX get() = planes.firstOrNull()?.offsetResidualX ?: 0f
    override val offsetResidualY get() = planes.firstOrNull()?.offsetResidualY ?: 0f

    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?,
        downscaleFactor: Int,
    ) {
        val destination = this
        planes.forEach { plane ->
            with(plane) { destination.drawBackdrop(density, coordinates, layerBlock, downscaleFactor) }
        }
    }
}

/** Dual-peak rim (key light + fill), rotated by device tilt in 3° steps. */
private val SpecularBase = Highlight(
    width = 1.dp,
    alpha = 1f,
    style = BloomStroke(
        color = Color.White.copy(alpha = 0.12f),
        innerBlurRadius = 2.dp,
        dualPeak = true,
        primaryLight = LightSource(
            position = LightPosition(0.5f, -0.3f, -0.05f),
            color = Color.White,
            intensity = 1f,
        ),
        secondaryLight = LightSource(
            position = LightPosition(0.5f, 0.8f, -0.5f),
            color = Color.White,
            intensity = 0.4f,
        ),
    ),
)

private const val LightAnchorX = 0.5f
private const val LightAnchorY = 0.7f
private const val TiltThresholdSquared = 0.01f
private val TiltStepRadians = (3.0 * PI / 180.0).toFloat()
private val RestingLightAngle = (-PI / 2).toFloat()
private val DegreesToRadians = (PI / 180.0).toFloat()

/** Rim highlight rotated by device tilt (quantized to 3°); flat phone falls back to upright. */
@Composable
internal fun rememberTiltedSpecular(extraDegrees: Float): State<Highlight> {
    val tilt = rememberDeviceTilt()
    return remember(tilt, extraDegrees) {
        derivedStateOf {
            val sample = tilt.value
            val squared = sample.gravityX * sample.gravityX + sample.gravityY * sample.gravityY
            val angle = if (squared > TiltThresholdSquared) {
                (atan2(sample.gravityY, sample.gravityX) / TiltStepRadians).roundToInt() * TiltStepRadians
            } else {
                RestingLightAngle
            }
            val radians = angle + extraDegrees * DegreesToRadians
            val style = SpecularBase.style as BloomStroke
            val key = style.primaryLight
            SpecularBase.copy(
                style = style.copy(
                    primaryLight = key.copy(
                        position = LightPosition(
                            x = LightAnchorX + cos(radians),
                            y = LightAnchorY + sin(radians),
                            z = key.position.z,
                        ),
                    ),
                ),
            )
        }
    }
}
