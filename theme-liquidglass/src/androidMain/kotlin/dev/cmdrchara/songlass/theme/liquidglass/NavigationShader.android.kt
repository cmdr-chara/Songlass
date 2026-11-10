package dev.cmdrchara.songlass.theme.liquidglass

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import androidx.compose.ui.graphics.asComposeRenderEffect

internal actual fun createNavigationInkShader(): NavigationInkShader? = runCatching {
    val program = RuntimeShader(NavigationInkProgram)
    object : NavigationInkShader {
        override fun effect(bounds: androidx.compose.ui.geometry.Rect, pressure: Float, opacity: Float, density: Float): androidx.compose.ui.graphics.RenderEffect {
            program.setFloatUniform("lens", bounds.center.x, bounds.center.y,
                ((bounds.width-bounds.height)/2f).coerceAtLeast(0f), bounds.height/2f)
            program.setFloatUniform("pressure", pressure)
            program.setFloatUniform("opacity", opacity)
            program.setFloatUniform("px", density)
            return RenderEffect.createRuntimeShaderEffect(program, "ink").asComposeRenderEffect()
        }
    }
}.onFailure { android.util.Log.w("NavigationGlass", "Ink shader unavailable; using clipped scene", it) }.getOrNull()
