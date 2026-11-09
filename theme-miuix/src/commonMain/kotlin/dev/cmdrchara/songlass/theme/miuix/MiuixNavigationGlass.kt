// Adapted from Kyant0/AndroidLiquidGlass (Apache-2.0), mirrored from the compose-miuix-ui sample.

package dev.cmdrchara.songlass.theme.miuix

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.ui.unit.LayoutDirection
import top.yukonga.miuix.kmp.blur.BackdropEffectScope
import top.yukonga.miuix.kmp.blur.colorControls
import top.yukonga.miuix.kmp.blur.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.blur.runtimeShaderEffect
import kotlin.math.min

/**
 * Rounded-rectangle lens optics for the floating dock and its selection pill.
 *
 * The near edge of a glass shape bends the backdrop inward: the first [refractionHeight] pixels
 * of the shape are sampled along an SDF gradient, and the bend follows a circular falloff so the
 * rim never folds the page back onto itself. A pill can additionally ask for a stronger inner
 * gradient ([depthEffect]) and a seven-tap spectral split ([chromaticAberration]).
 *
 * Values are set in backdrop-sample pixels, so the same dp recipe stays consistent at every
 * device scale and after Miuix downscales the source layer.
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
    val dispersive = chromaticAberration > 0f
    val factor = downscaleFactor.coerceAtLeast(1).toFloat()
    val scaledCorners = FloatArray(corners.size) { corners[it] / factor }

    runtimeShaderEffect(
        if (dispersive) "SonglassLiquidLensDispersion" else "SonglassLiquidLens",
        if (dispersive) LensWithDispersion else LensOnly,
        "content",
    ) {
        setFloatUniform("surfaceSize", size.width / factor, size.height / factor)
        setFloatUniform("surfaceOffset", -padding / factor, -padding / factor)
        setFloatUniform("cornerRadii", scaledCorners)
        setFloatUniform("refractionHeight", refractionHeight / factor)
        // Negative because the gradient points inward; the sample must run opposite to it.
        setFloatUniform("refractionAmount", -refractionAmount / factor)
        setFloatUniform("depthEffect", if (depthEffect) 1f else 0f)
        if (dispersive) setFloatUniform("chromaticAberration", chromaticAberration)
    }
}

/** Saturation boost over the sampled page, the reference's vibrancy recipe. */
internal fun BackdropEffectScope.liquidVibrancy() {
    colorControls(
        brightness = 0f,
        contrast = 1f,
        saturation = 1.5f,
    )
}

/** Corner radii in pixels, clamped so a capsule reports a true half-height radius. */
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

private const val LensSdf = """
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
    return 1.0 - sqrt(1.0 - t * t);
}
"""

private const val LensOnly = """
uniform shader content;

uniform float2 surfaceSize;
uniform float2 surfaceOffset;
uniform float4 cornerRadii;
uniform float refractionHeight;
uniform float refractionAmount;
uniform float depthEffect;

$LensSdf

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
        depthEffect * normalize(p)
    );
    return content.eval(coord + bend * direction);
}
"""

private const val LensWithDispersion = """
uniform shader content;

uniform float2 surfaceSize;
uniform float2 surfaceOffset;
uniform float4 cornerRadii;
uniform float refractionHeight;
uniform float refractionAmount;
uniform float depthEffect;
uniform float chromaticAberration;

$LensSdf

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
        depthEffect * normalize(p)
    );
    float2 sampleAt = coord + bend * direction;

    // Split the bend into seven spectral taps. Red and blue separate the most; the summed
    // weights keep overall luminance close to the unsplit sample while tinting the rim.
    float split = chromaticAberration * ((p.x * p.y) / (halfSize.x * halfSize.y));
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
