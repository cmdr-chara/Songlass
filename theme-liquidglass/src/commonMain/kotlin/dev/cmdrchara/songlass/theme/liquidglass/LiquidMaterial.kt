package dev.cmdrchara.songlass.theme.liquidglass

import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalWindowInfo
import dev.cmdrchara.songlass.designsystem.foundation.DecorativeFrameCadence
import dev.cmdrchara.songlass.designsystem.theme.AppTheme
import kotlin.math.PI

enum class LiquidFinish { Glass, Metal }
val LocalLiquidFinish = staticCompositionLocalOf { LiquidFinish.Glass }

/** A covered scaffold opts out while an overlay owns the visible controls. */
internal val LocalMetalMotionVisible = staticCompositionLocalOf { true }

/** Measured foreground zones opt out of the generic surface's conservative ink footprint. */
internal val LocalMetalInkProtection = staticCompositionLocalOf { true }

/** One clock per theme/window, allocated independently of any platform singleton. */
internal class MetalMotionClock {
    var subscribers by mutableIntStateOf(0)
    /** Set while the page moves: the phase holds, so the material neither snaps nor redraws. */
    var frozen by mutableStateOf(false)
    val phase = mutableFloatStateOf(0f)
}

internal val LocalMetalMotionClock = staticCompositionLocalOf<MetalMotionClock?> { null }

/** Composed materials share a draw-only clock. No subscribers means no frame callbacks. */
@Composable
internal fun ProvideLiquidMetalMotion(content: @Composable () -> Unit) {
    val clock = remember { MetalMotionClock() }
    AnimateMetalPhase(clock.phase, clock.subscribers > 0 && !clock.frozen && metalMotionEnabled())
    CompositionLocalProvider(LocalMetalMotionClock provides clock, content = content)
}

@Composable
private fun metalMotionEnabled(): Boolean =
    LocalLiquidFinish.current == LiquidFinish.Metal &&
        !AppTheme.accessibility.reduceMotion &&
        LocalWindowInfo.current.isWindowFocused

@Composable
private fun AnimateMetalPhase(phase: MutableFloatState, enabled: Boolean) {
    LaunchedEffect(enabled) {
        if (!enabled) return@LaunchedEffect
        // Re-anchor after focus changes rather than integrating time spent in the background.
        val cadence = DecorativeFrameCadence(withFrameNanos { it })
        while (true) {
            // One shared vsync callback; timestamp rounding never drops a 60/120 Hz
            // display to 20/24 material updates per second.
            val elapsed = cadence.elapsedSeconds(withFrameNanos { it }) ?: continue
            phase.floatValue = ((phase.floatValue + elapsed * 0.32f) % (2 * PI)).toFloat()
        }
    }
}

/** Callers keep the State object and read its value only in their draw callback. */
@Composable
internal fun rememberMetalPhase(): State<Float> {
    val clock = LocalMetalMotionClock.current
    val subscribed = LocalLiquidFinish.current == LiquidFinish.Metal &&
        LocalMetalMotionVisible.current
    if (clock != null) {
        DisposableEffect(clock, subscribed) {
            if (subscribed) clock.subscribers++
            onDispose { if (subscribed) clock.subscribers-- }
        }
        // An obscured material must not keep observing the shared phase while a visible
        // sheet has its own subscribers. It receives a stable state until shown again.
        val hiddenPhase = remember { mutableFloatStateOf(0f) }
        return if (subscribed) clock.phase else hiddenPhase
    }
    // Preview or isolated components outside LiquidGlassTheme remain self-contained.
    val phase = remember { mutableFloatStateOf(0f) }
    AnimateMetalPhase(phase, subscribed && metalMotionEnabled())
    return phase
}

internal interface MetalSurfaceShader {
    fun brush(width: Float, height: Float, corners: FloatArray, density: Float, phase: Float): Brush
}
internal expect fun createMetalSurfaceShader(): MetalSurfaceShader?

/** Static ink feather for measured foreground bounds; it never observes a frame clock. */
internal interface MetalInkShader {
    fun brush(width: Float, height: Float, density: Float, dark: Boolean): Brush
}
internal expect fun createMetalInkShader(): MetalInkShader?

/**
 * Ink protection for Metal: a static near-opaque feather (MetalInkProgram)
 * behind the measured foreground, so the animated rim never washes the glyph
 * contrast. Zones that measure their own bounds opt out via
 * [LocalMetalInkProtection]. Drawn onDrawBehind of an innermost modifier, so
 * it lands after the glass surface but before the content above it.
 */
@Composable
internal fun Modifier.metalInkGuard(shape: RoundedCornerShape): Modifier {
    if (LocalLiquidFinish.current != LiquidFinish.Metal || !LocalMetalInkProtection.current) return this
    val shader = remember { createMetalInkShader() } ?: return this
    val dark = AppTheme.colors.isDark
    return drawWithCache {
        val width = size.width
        val height = size.height
        val outline = shape.createOutline(size, layoutDirection, this)
        val fallbackClip = Path().apply {
            when (outline) {
                is Outline.Rounded -> addRoundRect(outline.roundRect)
                is Outline.Rectangle -> addRect(outline.rect)
                is Outline.Generic -> addPath(outline.path)
            }
        }
        val fallbackColor = if (dark) Color(0xFF1E1E20) else Color(0xFFF2F2F2)
        val fallbackBrush = Brush.horizontalGradient(listOf(fallbackColor, fallbackColor))
        onDrawBehind {
            val material = shader.brush(width, height, density, dark)
            // MetalInkProgram is a static feather; the solid fallback covers a
            // shader failure without changing the measured glyph zone.
            clipPath(fallbackClip) { drawRect(material ?: fallbackBrush) }
        }
    }
}


/** Glass keeps its original optics and shadow; metal decorates only its perimeter. */
@Composable
internal fun Modifier.liquidMetal(
    shape: RoundedCornerShape,
    interactionSource: InteractionSource? = null,
    edges: Boolean = true,
    navigationBar: Boolean = false,
): Modifier {
    if (!edges) return appleGlass(shape, interactionSource, edges, navigationBar, forceGlass = true)
    // The capsule stacks the static Fresnel/caustic bevel under the animated
    // metal rim; other surfaces carry the animated rim alone. Ink protection
    // is the innermost modifier: it paints after the glass surface and before
    // the foreground content.
    return (if (navigationBar) navigationMetalBevel(shape).then(liquidMetalRim(shape)) else liquidMetalRim(shape))
        .appleGlass(shape, interactionSource, edges, navigationBar, forceGlass = true)
        .metalInkGuard(shape)
}

/** Transparent draw overlay: preserve the base Glass centre, shadow and foreground ink. */
@Composable
internal fun Modifier.liquidMetalRim(shape: RoundedCornerShape): Modifier {
    val shader = remember { createMetalSurfaceShader() }
    val phase = if (shader != null) rememberMetalPhase() else null
    return drawWithCache {
        val width = size.width
        val height = size.height
        // Resolve relative/asymmetric corners with the same density and RTL as Glass.
        val outline = shape.createOutline(size, layoutDirection, this)
        val roundRect = (outline as? Outline.Rounded)?.roundRect
        val corners = floatArrayOf(
            roundRect?.topLeftCornerRadius?.x ?: 0f,
            roundRect?.topRightCornerRadius?.x ?: 0f,
            roundRect?.bottomRightCornerRadius?.x ?: 0f,
            roundRect?.bottomLeftCornerRadius?.x ?: 0f,
        )
        val fallbackClip = Path().apply {
            when (outline) {
                is Outline.Rounded -> addRoundRect(outline.roundRect)
                is Outline.Rectangle -> addRect(outline.rect)
                is Outline.Generic -> addPath(outline.path)
            }
        }
        val fallbackRim = Brush.linearGradient(
            listOf(Color(0xFF25262A), Color(0xFFF5F6FA), Color(0xFF767980), Color(0xFFE5E7EE), Color(0xFF303237)),
            start = Offset.Zero,
            end = Offset(width, height),
        )
        // A centred stroke clipped only during this overlay leaves 1.5 dp inside.
        val fallbackStroke = Stroke(3f * density)
        onDrawWithContent {
            drawContent()
            val material = shader?.brush(width, height, corners, density, phase?.value ?: 0f)
            if (material != null) drawRect(material)
            else clipPath(fallbackClip) { drawOutline(outline, fallbackRim, style = fallbackStroke) }
        }
    }
}

/** Premultiplied Paper reflection only in the inner 1.5 dp rim; no opaque face or ink mask. */
internal val MetalSurfaceProgram = """
    uniform float2 size;
    uniform float4 corners;
    uniform float px;
    uniform float phase;
    $NavigationMetalFunctions
    half4 main(float2 point) {
        float2 halfSize = size * 0.5;
        float2 local = point - halfSize;
        float radius = local.x < 0.0
            ? (local.y < 0.0 ? corners.x : corners.w)
            : (local.y < 0.0 ? corners.y : corners.z);
        radius = clamp(radius, 0.0, min(halfSize.x, halfSize.y));
        float2 q = abs(local) - halfSize + radius;
        float d = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - radius;
        float depth = -d;
        float ring = 1.5 * px;
        // Outside and the Glass centre cost no reflection/noise evaluation.
        if (depth <= 0.0 || depth >= ring + 0.5) return half4(0.0);
        float alpha = smoothstep(0.0, 1.0, depth)
                    * (1.0 - smoothstep(ring - 0.5, ring + 0.5, depth));
        if (alpha <= 0.0) return half4(0.0);
        float3 reflected = navigationMetal(point, halfSize, max(halfSize.x, halfSize.y), phase);
        // Fresnel lift: the rim brightens toward grazing angles so the ring
        // reads as a raised edge, not a flat band.
        float2 normal = (local + sign(local) * max(abs(q) - radius, 0.0)) / max(length(local), 0.001);
        float fresnel = pow(clamp(1.0 - abs(normal.y), 0.0, 1.0), 2.0);
        reflected += fresnel * 0.06;
        // Caustic: one thin refracted line just inside the crest splits the
        // rim from the bevel, like the unified shader's caustic.
        float caustic = exp(-pow((depth / px - 1.7) / 0.8, 2.0));
        float directional = pow(max(dot(normal, normalize(float2(-0.45, -1.0))), 0.0), 3.0);
        reflected += caustic * directional * 0.035;
        return half4(half3(clamp(reflected, 0.0, 1.0) * alpha), half(alpha));
    }
""".trimIndent()


/** One continuous premultiplied mask, avoiding joins between separate edge/corner fills. */
internal val MetalInkProgram = """
    uniform float2 size;
    uniform float px;
    uniform float dark;
    half4 main(float2 point) {
        float2 halfSize = size*0.5;
        float2 q = abs(point-halfSize)-halfSize-float2(0.5*px);
        float edgeDistance = length(max(q,float2(0.0)));
        float coverage = 1.0-smoothstep(0.0,4.0*px,edgeDistance);
        float alpha = mix(0.96,0.94,dark)*coverage;
        float3 ink = mix(float3(0.94),float3(0.12),dark);
        return half4(half3(ink*alpha),half(alpha));
    }
""".trimIndent()
