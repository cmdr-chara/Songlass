package dev.cmdrchara.songlass.designsystem.foundation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.Dp
import dev.cmdrchara.songlass.designsystem.rememberWelcomeBeat
import dev.cmdrchara.songlass.designsystem.theme.AppTheme
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin

private const val Center = 54f
private const val BarWidth = 7.6f

private val BarXs = floatArrayOf(32.6f, 43.3f, 54.0f, 64.7f, 75.4f)
private val BarTops = floatArrayOf(39.80f, 34.50f, 41.20f, 34.50f, 39.80f)
private val BarBottoms = floatArrayOf(56.50f, 65.25f, 74.00f, 65.25f, 56.50f)

/**
 * The Songlass symbol: five vertical equalizer bars whose upper cleft and lower 45-degree V-tips trace a heart.
 * It is the launcher icon without its background, so a screen can put it on any surface. The bars breathe
 * like a level meter on the beat; with reduced motion they hold still.
 */
@Composable
fun SonglassMark(size: Dp, bars: Color, heart: Color, modifier: Modifier = Modifier, glyphScale: Float = 0.95f) {
    val beat = rememberWelcomeBeat()
    val animated = !AppTheme.accessibility.reduceMotion
    Canvas(modifier.size(size)) {
        val u = this.size.width / 72f * glyphScale
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        fun pt(x: Float, y: Float) = Offset(c.x + (x - Center) * u, c.y + (y - Center) * u)

        val phase = beat.value
        val r = BarWidth / 2f
        for (i in BarXs.indices) {
            val mid = (BarTops[i] + BarBottoms[i]) / 2f
            val baseHalf = (BarBottoms[i] - BarTops[i]) / 2f
            val wave = if (animated) 0.80f + 0.20f * sin(2.0 * PI * (phase + i * 0.14)).toFloat() else 1f
            val half = max(r + 0.05f, baseHalf * wave)
            drawLine(
                color = if (i == 2) heart else bars,
                start = pt(BarXs[i], mid - half + r),
                end = pt(BarXs[i], mid + half - r),
                strokeWidth = BarWidth * u,
                cap = StrokeCap.Round,
            )
        }
    }
}
