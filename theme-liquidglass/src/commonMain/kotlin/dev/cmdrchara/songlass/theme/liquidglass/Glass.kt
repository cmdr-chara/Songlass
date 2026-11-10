package dev.cmdrchara.songlass.theme.liquidglass

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.cmdrchara.songlass.designsystem.theme.AppTheme
import dev.cmdrchara.songlass.designsystem.theme.LocalBlurStrength
import top.yukonga.miuix.kmp.blur.BackdropEffectScope
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.blur
import top.yukonga.miuix.kmp.blur.colorControls
import top.yukonga.miuix.kmp.blur.drawBackdrop
import top.yukonga.miuix.kmp.blur.highlight.Highlight
import top.yukonga.miuix.kmp.blur.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.blur.runtimeShaderEffect
import kotlin.math.min

/** The recorded content layer glass samples; null outside the scaffold. */
val LocalGlassSource = staticCompositionLocalOf<LayerBackdrop?> { null }

/** Navigation-layer glass (tab bar, mini player). Never for content-layer elements. */
@Composable
internal fun Modifier.liquidGlass(
    shape: RoundedCornerShape,
    interactionSource: InteractionSource? = null,
    edges: Boolean = true,
): Modifier = LocalGlassLook.current.navigationSurface(this, shape, interactionSource, edges)

/** Tab-bar glass with dedicated lens and lighting profile. */
@Composable
internal fun Modifier.navigationBarGlass(
    shape: RoundedCornerShape,
    interactionSource: InteractionSource? = null,
    edges: Boolean = true,
): Modifier = LocalGlassLook.current.navigationBarSurface(this, shape, interactionSource, edges)

/** Liquid Glass surface for navigation chrome. */
@Composable
internal fun Modifier.appleGlass(
    shape: RoundedCornerShape,
    interactionSource: InteractionSource?,
    edges: Boolean,
    navigationBar: Boolean = false,
    forceGlass: Boolean = false,
    castShadow: Boolean = edges && navigationBar,
): Modifier {
    val colors = AppTheme.colors
    val accessibility = AppTheme.accessibility
    val source = LocalGlassSource.current
    val blur = LocalBlurStrength.current
    if (!forceGlass && LocalLiquidFinish.current == LiquidFinish.Metal) {
        return liquidMetal(shape, interactionSource, edges, navigationBar)
    }
    val shadowModifier = if (castShadow) {
        dropShadow(
            shape = shape,
            shadow = Shadow(
                radius = 14.dp,
                color = Color.Black,
                alpha = if (colors.isDark) 0.26f else 0.09f,
                offset = DpOffset(0.dp, 4.dp),
            ),
        )
    } else {
        Modifier
    }
    if (accessibility.reduceTransparency || !blur.blurred || source == null) {
        val solid = shadowModifier.clip(shape).background(colors.secondaryBackground)
        return if (edges) solid.border(0.5.dp, colors.label.copy(alpha = 0.10f), shape) else solid
    }
    val rimBrush = remember(colors.isDark, navigationBar) {
        if (navigationBar) liquidNavigationRim(colors.isDark)
        else Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = if (colors.isDark) 0.14f else 0.40f),
                Color.White.copy(alpha = if (colors.isDark) 0.04f else 0.08f),
            ),
        )
    }
    val sheen = remember(colors.isDark, navigationBar) {
        Brush.verticalGradient(
            0f to Color.White.copy(
                alpha = if (navigationBar) {
                    if (colors.isDark) 0.045f else 0.12f
                } else {
                    if (colors.isDark) 0.035f else 0.07f
                },
            ),
            0.50f to Color.Transparent,
        )
    }
    // Dark bar uses a low-alpha smoked neutral so text peaks behind it pass cleanly without turning opaque.
    val tintColor = if (navigationBar) {
        if (colors.isDark) lerp(Color(0xFF343438), colors.secondaryBackground, 0.45f)
        else lerp(Color(0xFFFAFAFC), colors.secondaryBackground, 0.45f)
    } else {
        colors.background
    }
    val tintAlpha = if (navigationBar) {
        if (colors.isDark) 0.40f else 0.50f
    } else {
        if (colors.isDark) 0.44f else 0.60f
    }
    val rim = if (colors.isDark) Highlight.GlassStrokeMiddleDark else Highlight.GlassStrokeMiddleLight
    val density = LocalDensity.current
    val backdropBlur = with(density) {
        if (navigationBar) blur.scale(NavigationBackdropBlurDp.dp).toPx() else blur.scale(20.dp).toPx()
    }
    val glass = shadowModifier.clip(shape).drawBackdrop(
        backdrop = source,
        shape = { shape },
        effects = {
            if (navigationBar) padding = maxOf(padding, 28.dp.toPx())
            blur(backdropBlur)
            if (navigationBar) {
                liquidLens(
                    refractionHeight = with(density) { 16.dp.toPx() },
                    refractionAmount = with(density) { 15.dp.toPx() },
                )
            }
            colorControls(saturation = if (colors.isDark) 1.28f else 1.38f)
        },
        onDrawSurface = { drawRect(tintColor.copy(alpha = tintAlpha)) },
        highlight = { rim },
    ).background(sheen, shape)
    return if (edges) glass.border(0.6.dp, rimBrush, shape) else glass
}

/** Overhead directional rim: bright horizontal faces, dark/unlit vertical caps. */
internal fun liquidNavigationRim(isDark: Boolean): Brush = Brush.verticalGradient(
    0f to Color.White.copy(alpha = if (isDark) 0.46f else 0.72f),
    0.26f to Color.White.copy(alpha = if (isDark) 0.04f else 0.08f),
    0.50f to Color.Transparent,
    0.74f to Color.White.copy(alpha = if (isDark) 0.04f else 0.07f),
    1f to Color.White.copy(alpha = if (isDark) 0.24f else 0.36f),
)

/** Overhead specular rim for the lifted selection droplet. */
internal fun liquidLensRim(isDark: Boolean, lift: Float): Brush = Brush.verticalGradient(
    0f to Color.White.copy(alpha = (if (isDark) 0.62f else 0.85f) * lift),
    0.24f to Color.White.copy(alpha = (if (isDark) 0.06f else 0.12f) * lift),
    0.50f to Color.Black.copy(alpha = (if (isDark) 0.18f else 0.06f) * lift),
    0.76f to Color.White.copy(alpha = (if (isDark) 0.05f else 0.10f) * lift),
    1f to Color.White.copy(alpha = (if (isDark) 0.42f else 0.56f) * lift),
)

/** Resting inset wash for standalone selection surfaces (side rail, circle controls). */
@Composable
internal fun Modifier.navigationLens(shape: RoundedCornerShape): Modifier {
    val colors = AppTheme.colors
    val insetColor = if (colors.isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.085f)
    return clip(shape).background(insetColor)
}

/** Flat wash behind the selected slot when glass is disabled. */
@Composable
internal fun Modifier.navigationWash(shape: RoundedCornerShape): Modifier {
    val colors = AppTheme.colors
    return background(colors.accent.copy(alpha = if (colors.isDark) 0.22f else 0.15f), shape)
}

/**
 * Rounded-rectangle edge refraction with optional 7-tap spectral dispersion.
 * Parameters are in backdrop-sample pixels.
 */
internal fun BackdropEffectScope.liquidLens(
    refractionHeight: Float,
    refractionAmount: Float,
    depthEffect: Boolean = false,
    chromaticAberration: Float = 0f,
) {
    if (!isRuntimeShaderSupported()) return
    if (refractionHeight <= 0f || refractionAmount <= 0f) return
    if (padding < refractionAmount) padding = refractionAmount
    val corners = cornerRadiiPx() ?: return
    val dispersive = chromaticAberration > 0.001f
    val factor = downscaleFactor.coerceAtLeast(1).toFloat()
    val scaledCorners = FloatArray(corners.size) { corners[it] / factor }
    runtimeShaderEffect(
        if (dispersive) "SonglassLiquidLensDispersion" else "SonglassLiquidLens",
        if (dispersive) LiquidLensDispersionShader else LiquidLensShader,
        "content",
    ) {
        setFloatUniform("surfaceSize", size.width / factor, size.height / factor)
        setFloatUniform("surfaceOffset", -padding / factor, -padding / factor)
        setFloatUniform("cornerRadii", scaledCorners)
        setFloatUniform("refractionHeight", refractionHeight / factor)
        setFloatUniform("refractionAmount", -refractionAmount / factor)
        setFloatUniform("depthEffect", if (depthEffect) 1f else 0f)
        if (dispersive) setFloatUniform("chromaticAberration", chromaticAberration)
    }
}

private fun BackdropEffectScope.cornerRadiiPx(): FloatArray? {
    val rounded = shape as? CornerBasedShape ?: return null
    val bounds = size
    val cap = bounds.minDimension / 2f
    val ltr = layoutDirection == LayoutDirection.Ltr
    val topStart = rounded.topStart.toPx(bounds, this)
    val topEnd = rounded.topEnd.toPx(bounds, this)
    val bottomStart = rounded.bottomStart.toPx(bounds, this)
    val bottomEnd = rounded.bottomEnd.toPx(bounds, this)
    val topLeft = if (ltr) topStart else topEnd
    val topRight = if (ltr) topEnd else topStart
    val bottomRight = if (ltr) bottomEnd else bottomStart
    val bottomLeft = if (ltr) bottomStart else bottomEnd
    return floatArrayOf(
        min(topLeft, cap),
        min(topRight, cap),
        min(bottomRight, cap),
        min(bottomLeft, cap),
    )
}

private const val LiquidLensSdf = """
float cornerRadiusAt(float2 p, float4 radii) {
    if (p.x >= 0.0) {
        if (p.y <= 0.0) return radii.y;
        return radii.z;
    }
    if (p.y <= 0.0) return radii.x;
    return radii.w;
}

float roundedRectDistance(float2 p, float2 halfSize, float radius) {
    float2 q = abs(p) - halfSize + radius;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - radius;
}

float2 outwardDirection(float2 p, float2 halfSize, float radius) {
    float2 q = abs(p) - halfSize + radius;
    if (q.x >= 0.0 || q.y >= 0.0) {
        return sign(p) * normalize(max(q, 0.0));
    }
    float horizontal = step(q.y, q.x);
    return sign(p) * float2(horizontal, 1.0 - horizontal);
}

float circularBend(float t) {
    return 1.0 - sqrt(max(1.0 - t * t, 0.0));
}
"""

private const val LiquidLensShader = """
uniform shader content;

uniform float2 surfaceSize;
uniform float2 surfaceOffset;
uniform float4 cornerRadii;
uniform float refractionHeight;
uniform float refractionAmount;
uniform float depthEffect;

$LiquidLensSdf

half4 main(float2 coord) {
    float2 halfSize = surfaceSize * 0.5;
    float2 p = (coord + surfaceOffset) - halfSize;
    float radius = cornerRadiusAt(p, cornerRadii);
    float edgeDistance = roundedRectDistance(p, halfSize, radius);
    if (-edgeDistance >= refractionHeight) return content.eval(coord);
    edgeDistance = min(edgeDistance, 0.0);

    float bend = circularBend(1.0 + edgeDistance / refractionHeight) * refractionAmount;
    float gradientRadius = min(radius * 1.5, min(halfSize.x, halfSize.y));
    float2 direction = normalize(
        outwardDirection(p, halfSize, gradientRadius) +
        depthEffect * normalize(max(abs(p), 0.001) * sign(p))
    );
    return content.eval(coord + bend * direction);
}
"""

private const val LiquidLensDispersionShader = """
uniform shader content;

uniform float2 surfaceSize;
uniform float2 surfaceOffset;
uniform float4 cornerRadii;
uniform float refractionHeight;
uniform float refractionAmount;
uniform float depthEffect;
uniform float chromaticAberration;

$LiquidLensSdf

half4 main(float2 coord) {
    float2 halfSize = surfaceSize * 0.5;
    float2 p = (coord + surfaceOffset) - halfSize;
    float radius = cornerRadiusAt(p, cornerRadii);
    float edgeDistance = roundedRectDistance(p, halfSize, radius);
    if (-edgeDistance >= refractionHeight) return content.eval(coord);
    edgeDistance = min(edgeDistance, 0.0);

    float bend = circularBend(1.0 + edgeDistance / refractionHeight) * refractionAmount;
    float gradientRadius = min(radius * 1.5, min(halfSize.x, halfSize.y));
    float2 direction = normalize(
        outwardDirection(p, halfSize, gradientRadius) +
        depthEffect * normalize(max(abs(p), 0.001) * sign(p))
    );
    float2 sampleAt = coord + bend * direction;

    float edgeWeight = 1.0 - clamp(-edgeDistance / max(refractionHeight, 1.0), 0.0, 1.0);
    float split = chromaticAberration * (0.45 + 0.55 * abs((p.x * p.y) / max(halfSize.x * halfSize.y, 1.0))) * edgeWeight;
    float2 fringe = bend * direction * split;
    half4 color = half4(0.0);
    half4 tap;

    tap = content.eval(sampleAt + fringe);
    color.r += tap.r / 3.5;
    color.a += tap.a / 7.0;

    tap = content.eval(sampleAt + fringe * 0.666667);
    color.r += tap.r / 3.5;
    color.g += tap.g / 7.0;
    color.a += tap.a / 7.0;

    tap = content.eval(sampleAt + fringe * 0.333333);
    color.r += tap.r / 3.5;
    color.g += tap.g / 3.5;
    color.a += tap.a / 7.0;

    tap = content.eval(sampleAt);
    color.g += tap.g / 3.5;
    color.a += tap.a / 7.0;

    tap = content.eval(sampleAt - fringe * 0.333333);
    color.g += tap.g / 3.5;
    color.b += tap.b / 3.0;
    color.a += tap.a / 7.0;

    tap = content.eval(sampleAt - fringe * 0.666667);
    color.b += tap.b / 3.0;
    color.a += tap.a / 7.0;

    tap = content.eval(sampleAt - fringe);
    color.r += tap.r / 7.0;
    color.b += tap.b / 3.0;
    color.a += tap.a / 7.0;

    return color;
}
"""
