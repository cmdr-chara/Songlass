package dev.cmdrchara.songlass.theme.miuix

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.innerShadow
import androidx.compose.ui.geometry.Offset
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
 * The dock's glass. The panel is a blurred page surface with a rim light and a fixed
 * footprint. The selection lens ([bubble]) is the same recipe tuned for a small, thick
 * capsule: a tighter blur, a stronger accent bend, a specular rim and an inner shadow.
 * Neither branch ever changes the size of its node; press feedback lives in the caller.
 */
@Composable
internal fun miuixNavigationGlass(
    modifier: Modifier,
    shape: RoundedCornerShape,
    bubble: Boolean = false,
    source: Backdrop? = null,
    pressure: () -> Float = { 0f },
    rim: () -> Highlight? = { null },
): Modifier {
    val colors = AppTheme.colors
    // Off skips the recorded backdrop entirely and uses the plain native surface below.
    val blurStrength = LocalBlurStrength.current
    val backdrop = if (AppTheme.accessibility.reduceTransparency || !blurStrength.blurred) null
        else source ?: LocalMiuixBackdrop.current
    // Reference lens: a neutral light film over the refracted page, not an accent tint.
    val fill = if (bubble) {
        if (colors.isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.08f)
    } else colors.secondaryBackground
    val panelSheen = remember(colors.isDark) {
        Brush.verticalGradient(listOf(
            Color.White.copy(alpha = if (colors.isDark) 0.045f else 0.16f),
            Color.Transparent,
            Color.Black.copy(alpha = if (colors.isDark) 0.05f else 0.025f),
        ))
    }
    val bubbleSheen = remember(colors.isDark) {
        Brush.verticalGradient(listOf(
            Color.White.copy(alpha = if (colors.isDark) 0.16f else 0.30f),
            Color.Transparent,
            Color.Black.copy(alpha = if (colors.isDark) 0.10f else 0.035f),
        ))
    }
    val layer: GraphicsLayerScope.() -> Unit = {
        this.shape = shape
        // Clip the optical recording itself: its padded samples must not leak below the node.
        clip = true
    }
    if (backdrop == null) {
        val stroke = if (bubble) Color.White.copy(alpha = if (colors.isDark) 0.22f else 0.35f)
            else colors.label.copy(alpha = if (colors.isDark) 0.14f else 0.08f)
        val solid = modifier.graphicsLayer(layer).clip(shape).background(fill)
            .border(0.8.dp, stroke, shape)
        return if (bubble) solid.innerShadow(shape) {
            radius = 6.dp.toPx()
            offset = Offset(0f, 2.dp.toPx())
            color = Color.Black.copy(alpha = 0.18f)
            alpha = 1f
        } else solid
    }
    // Light surfaces use an outer shadow so the dock reads as floating. In dark mode the rim
    // defines depth without a second silhouette. The lens never casts a second shadow.
    val panel = if (!bubble && !colors.isDark) modifier.dropShadow(shape, Shadow(
        radius = 10.dp, offset = DpOffset(0.dp, 3.dp),
        color = Color.Black.copy(alpha = 0.10f),
    )) else modifier
    val optics = panel.drawBackdrop(
        backdrop = backdrop, shape = { shape }, layerBlock = layer,
        effects = {
            padding = maxOf(padding, if (bubble) 18.dp.toPx() else 22.dp.toPx())
            // The panel diffuses page edges; the smaller lens keeps some page texture while
            // the accent ink behind it stays saturated enough to read as selection.
            blur(blurStrength.scale(if (bubble) 12.dp else 16.dp).toPx())
            colorControls(
                contrast = if (bubble) 0.98f else 0.90f,
                saturation = if (bubble) 1.12f else 1.10f,
            )
            val scale = downscaleFactor.toFloat().coerceAtLeast(1f)
            val band = (if (bubble) 12.dp else 6.dp).toPx() / scale
            // Keep the rim sampling monotonic. A larger bend folds the page back onto itself.
            val bend = band * (if (bubble) 0.50f else 0.35f)
            // A small red/blue split and inward zoom sell the lens thickness. The panel
            // keeps both at zero because its whole surface is seen through a wide rim.
            // The pressed bubble thickens its lens: stronger chromatic fringe and inward zoom.
            val press = if (bubble) pressure().coerceIn(0f, 1f) else 0f
            val dispersion = if (bubble) (0.7.dp.toPx() * (1f + 2.2f * press)) / scale else 0f
            val zoom = if (bubble) 0.015f + 0.03f * press else 0f
            runtimeShaderEffect("SonglassNavOpticsV2", CapsuleRefraction, "page") {
                setFloatUniform("bounds", size.width / scale, size.height / scale)
                setFloatUniform("padding", padding / scale)
                setFloatUniform("bend", bend)
                setFloatUniform("band", band)
                setFloatUniform("dispersion", dispersion)
                setFloatUniform("zoom", zoom)
            }
        },
        highlight = { rim()?.copy(alpha = if (bubble) 0.85f else 0.65f) },
        onDrawSurface = {
            val p = pressure().coerceIn(0f, 1f)
            if (bubble) {
                drawRect(fill)
                drawRect(bubbleSheen)
                // The pressed lens darkens slightly; the footprint and the rim stay put.
                drawRect(Color.Black.copy(alpha = 0.055f * p))
            } else {
                drawRect(fill.copy(alpha = if (colors.isDark) 0.68f else 0.74f))
                // Shape-bound light gives the resting panel depth without another blur layer.
                drawRect(panelSheen)
            }
        },
    )
    return if (!bubble) optics else optics.innerShadow(shape) {
        radius = 6.dp.toPx()
        offset = Offset(0f, 2.dp.toPx())
        color = Color.Black.copy(alpha = 0.16f)
        alpha = 1f
    }.border(0.7.dp, Color.White.copy(alpha = if (colors.isDark) 0.22f else 0.52f), shape)
}

// Original Songlass distance-field rim refractive pass for the floating dock and its lens.
private const val CapsuleRefraction = """
uniform shader page;
uniform float2 bounds;
uniform float padding;
uniform float bend;
uniform float band;
uniform float dispersion;
uniform float zoom;
half4 main(float2 coord) {
    if (bend < 0.001 && zoom < 0.001) return page.eval(coord);
    float2 center = bounds * 0.5 + float2(padding);
    float2 p = coord - center;
    float2 halfSize = bounds * 0.5;
    float radius = min(halfSize.x, halfSize.y);
    float2 q = abs(p) - (halfSize - float2(radius));
    float2 outside = max(q, float2(0.0));
    float distanceToRim = length(outside) + min(max(q.x, q.y), 0.0) - radius;
    float edge = smoothstep(-max(band, 0.001), 0.0, distanceToRim);
    float2 normal = sign(p) * outside / max(length(outside), 0.001);
    float2 uv = coord - p * zoom - normal * bend * edge * edge;
    half4 color = page.eval(uv);
    float2 fringe = normal * dispersion * edge;
    if (dispersion > 0.001) {
        color.r = page.eval(uv + fringe).r;
        color.b = page.eval(uv - fringe).b;
    }
    return color;
}
"""
