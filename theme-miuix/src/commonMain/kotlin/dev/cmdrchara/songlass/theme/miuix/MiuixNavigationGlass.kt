package dev.cmdrchara.songlass.theme.miuix

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import dev.cmdrchara.songlass.designsystem.theme.AppTheme
import dev.cmdrchara.songlass.designsystem.theme.LocalBlurStrength
import top.yukonga.miuix.kmp.blur.*
import top.yukonga.miuix.kmp.blur.highlight.Highlight

/**
 * The floating dock's glass panel: page backdrop, a soft sheen and a rim light. It has no
 * press transform of its own; the bar must keep the exact same footprint in every state.
 */
@Composable
internal fun miuixNavigationGlass(
    modifier: Modifier,
    shape: RoundedCornerShape,
    source: Backdrop? = null,
    rim: () -> Highlight? = { null },
): Modifier {
    val colors = AppTheme.colors
    // Off skips the recorded backdrop entirely and uses the plain native surface below.
    val blurStrength = LocalBlurStrength.current
    val backdrop = if (AppTheme.accessibility.reduceTransparency || !blurStrength.blurred) null
        else source ?: LocalMiuixBackdrop.current
    val fill = colors.secondaryBackground
    val panelSheen = remember(colors.isDark) {
        Brush.verticalGradient(listOf(
            Color.White.copy(alpha = if (colors.isDark) 0.045f else 0.16f),
            Color.Transparent,
            Color.Black.copy(alpha = if (colors.isDark) 0.05f else 0.025f),
        ))
    }
    val layer: GraphicsLayerScope.() -> Unit = {
        this.shape = shape
        // Clip the optical recording itself: its padded samples must not leak below the bar.
        clip = true
    }
    if (backdrop == null) {
        return modifier.graphicsLayer(layer).clip(shape).background(fill)
            .border(0.8.dp, colors.label.copy(alpha = if (colors.isDark) 0.14f else 0.08f), shape)
    }
    // Light surfaces use an outer shadow so the dock reads as floating. In dark mode the rim
    // defines depth without a second silhouette.
    val panel = if (!colors.isDark) modifier.dropShadow(shape, Shadow(
        radius = 10.dp, offset = DpOffset(0.dp, 3.dp),
        color = Color.Black.copy(alpha = 0.10f),
    )) else modifier
    return panel.drawBackdrop(
        backdrop = backdrop, shape = { shape }, layerBlock = layer,
        effects = {
            padding = maxOf(padding, 22.dp.toPx())
            // Music covers contain much stronger edges than settings pages: diffuse them in the
            // panel while keeping the coverage wide enough for the capsule rim to sample.
            blur(blurStrength.scale(16.dp).toPx())
            colorControls(contrast = 0.90f, saturation = 1.10f)
            val scale = downscaleFactor.toFloat().coerceAtLeast(1f)
            val band = 6.dp.toPx() / scale
            // Keep the rim sampling monotonic. A larger bend folds the page back onto itself.
            val bend = band * 0.35f
            runtimeShaderEffect("SonglassNavOpticsV2", CapsuleRefraction, "page") {
                setFloatUniform("bounds", size.width / scale, size.height / scale)
                setFloatUniform("padding", padding / scale)
                setFloatUniform("bend", bend)
                setFloatUniform("band", band)
            }
        },
        highlight = { rim()?.copy(alpha = 0.65f) },
        onDrawSurface = {
            drawRect(fill.copy(alpha = if (colors.isDark) 0.68f else 0.74f))
            // Shape-bound light gives the resting panel depth without another blur layer.
            drawRect(panelSheen)
        },
    )
}

// Original Songlass distance-field rim refractive pass for the floating dock.
private const val CapsuleRefraction = """
uniform shader page;
uniform float2 bounds;
uniform float padding;
uniform float bend;
uniform float band;
half4 main(float2 coord) {
    if (bend < 0.001) return page.eval(coord);
    float2 center = bounds * 0.5 + float2(padding);
    float2 p = coord - center;
    float2 halfSize = bounds * 0.5;
    float radius = min(halfSize.x, halfSize.y);
    float2 q = abs(p) - (halfSize - float2(radius));
    float2 outside = max(q, float2(0.0));
    float distanceToRim = length(outside) + min(max(q.x, q.y), 0.0) - radius;
    float edge = smoothstep(-max(band, 0.001), 0.0, distanceToRim);
    float2 normal = sign(p) * outside / max(length(outside), 0.001);
    return page.eval(coord - normal * bend * edge * edge);
}
"""
