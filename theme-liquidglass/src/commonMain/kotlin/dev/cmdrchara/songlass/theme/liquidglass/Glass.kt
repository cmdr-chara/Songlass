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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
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

/** Same backdrop as the page; also read by the recording pass. */
val LocalAccentBackdrop = staticCompositionLocalOf<LayerBackdrop?> { null }

/** When true, surfaces sample the accent recording. */
val LocalAccentRecording = staticCompositionLocalOf<Boolean> { false }

/** Navigation-layer glass (tab bar, mini player). Never for content-layer elements. */
@Composable
internal fun Modifier.liquidGlass(
    shape: RoundedCornerShape,
    interactionSource: InteractionSource? = null,
    edges: Boolean = true,
): Modifier = LocalGlassLook.current.navigationSurface(this, shape, interactionSource, edges)

/** The tab bar can tune its lens without changing other navigation-layer controls. */
@Composable
internal fun Modifier.navigationBarGlass(
    shape: RoundedCornerShape,
    interactionSource: InteractionSource? = null,
    edges: Boolean = true,
): Modifier = LocalGlassLook.current.navigationBarSurface(this, shape, interactionSource, edges)

/** Songlass's Liquid Glass approximation, the default [GlassLook.navigationSurface]. */
@Composable
internal fun Modifier.appleGlass(
    shape: RoundedCornerShape,
    interactionSource: InteractionSource?,
    edges: Boolean,
    navigationBar: Boolean = false,
    forceGlass: Boolean = false,
): Modifier {
    val colors = AppTheme.colors
    val accessibility = AppTheme.accessibility
    // The selection pill samples page + accent ink together, so both surfaces share one
    // refractive pass. Surfaces outside the pill read the page alone.
    val source = if (LocalAccentRecording.current) LocalAccentBackdrop.current else LocalGlassSource.current
    val pageSource = LocalGlassSource.current
    // Off removes the blur layer instead of keeping a zero-radius lens: the opaque page surface is
    // the readable baseline, exactly like Reduce Transparency.
    val blur = LocalBlurStrength.current
    if (!forceGlass && LocalLiquidFinish.current == LiquidFinish.Metal) {
        return liquidMetal(shape, interactionSource, edges, navigationBar)
    }
    if (accessibility.reduceTransparency || !blur.blurred || source == null || pageSource == null) {
        return clip(shape).background(colors.secondaryBackground)
    }
    // One lighting profile for the capsule and connecting waist, with a narrow rim
    // and a restrained body reflection. Keep the mini player's separate recipe.
    val rimBrush = remember(colors.isDark, navigationBar) {
        if (navigationBar) liquidNavigationRim(colors.isDark)
        else Brush.verticalGradient(listOf(
            Color.White.copy(alpha = if (colors.isDark) 0.12f else 0.38f),
            Color.White.copy(alpha = if (colors.isDark) 0.04f else 0.08f),
        ))
    }
    val sheen = remember(colors.isDark, navigationBar) {
        Brush.verticalGradient(
            0f to Color.White.copy(alpha = if (navigationBar) {
                if (colors.isDark) 0.05f else 0.10f
            } else if (colors.isDark) 0.035f else 0.07f),
            0.55f to Color.Transparent,
        )
    }
    val tintAlpha = if (navigationBar) { if (colors.isDark) 0.52f else 0.34f } else { if (colors.isDark) 0.44f else 0.60f }
    val rim = if (colors.isDark) Highlight.GlassStrokeMiddleDark else Highlight.GlassStrokeMiddleLight
    // Nav bar uses the shared 12 dp blur; the mini player keeps 20 dp below.
    val density = LocalDensity.current
    val backdropBlur = with(density) {
        if (navigationBar) blur.scale(NavigationBackdropBlurDp.dp).toPx() else blur.scale(20.dp).toPx()
    }
    val tintColor = if (navigationBar) colors.secondaryBackground else colors.background
    val glass = clip(shape).drawBackdrop(
        backdrop = requireNotNull(source),
        shape = { shape },
        effects = {
            blur(backdropBlur)
            // Bends the backdrop at the shape contour; applied only near the edge.
            if (navigationBar) {
                // Behind the selected icon: centred disc with a label-free lane below.
                liquidLens(
                    refractionHeight = with(density) { 14.dp.toPx() },
                    refractionAmount = with(density) { 12.dp.toPx() },
                )
            }
            colorControls(saturation = if (colors.isDark) 1.20f else 1.30f)
        },
        onDrawSurface = { drawRect(tintColor.copy(alpha = tintAlpha)) },
        highlight = { rim },
    ).background(sheen, shape)
    return if (edges) glass.border(0.5.dp, rimBrush, shape) else glass
}

/** Original navigation lighting shared by the capsule and its connecting waist. */
internal fun liquidNavigationRim(isDark: Boolean): Brush = Brush.verticalGradient(
    0f to Color.White.copy(alpha = if (isDark) 0.40f else 0.60f),
    0.36f to Color.White.copy(alpha = if (isDark) 0.06f else 0.10f),
    0.70f to Color.White.copy(alpha = if (isDark) 0.03f else 0.05f),
    1f to Color.White.copy(alpha = if (isDark) 0.08f else 0.12f),
)

/** Travelling lens pill: small refractive disc behind the icon, label outside it. */
@Composable
internal fun Modifier.navigationLens(shape: RoundedCornerShape): Modifier {
    val colors = AppTheme.colors
    val pageSource = LocalGlassSource.current
    val accentSource = LocalAccentBackdrop.current
    val source: top.yukonga.miuix.kmp.blur.Backdrop? = when {
        pageSource == null -> null
        accentSource != null -> NavigationScene(listOf(pageSource, accentSource))
        else -> pageSource
    }
    val blur = LocalBlurStrength.current
    if (AppTheme.accessibility.reduceTransparency || !blur.blurred || source == null) {
        return clip(shape).background(
            androidx.compose.ui.graphics.lerp(colors.secondaryBackground, colors.accent, 0.18f),
        )
    }
    // The pill is brighter and more saturated than the capsule so it lifts off it:
    // same 12 dp blur, stronger rim, restrained tint.
    val rim = if (colors.isDark) Highlight.GlassStrokeSmallDark else Highlight.GlassStrokeSmallLight
    val lensDensity = LocalDensity.current
    return shadow(4.dp, shape, clip = false,
        ambientColor = Color.Black.copy(alpha = 0.10f),
        spotColor = Color.Black.copy(alpha = 0.14f))
        .clip(shape).drawBackdrop(
            backdrop = requireNotNull(source),
            shape = { shape },
            effects = {
                blur(with(lensDensity) { blur.scale(NavigationBackdropBlurDp.dp).toPx() })
                liquidLens(
                    refractionHeight = with(lensDensity) { 10.dp.toPx() },
                    refractionAmount = with(lensDensity) { 10.dp.toPx() },
                    depthEffect = true,
                )
                colorControls(saturation = if (colors.isDark) 1.25f else 1.35f)
            },
            onDrawSurface = {
                drawRect(colors.secondaryBackground.copy(alpha = if (colors.isDark) 0.30f else 0.38f))
                // Accent wash concentrated toward the disc centre so the icon reads tinted.
                drawCircle(
                    colors.accent.copy(alpha = if (colors.isDark) 0.22f else 0.16f),
                    radius = (size.minDimension / 2f) * 0.62f,
                )
            },
            highlight = { rim },
        )
        .background(
            Brush.verticalGradient(listOf(
                Color.White.copy(alpha = if (colors.isDark) 0.10f else 0.16f),
                Color.Transparent,
                Color.Black.copy(alpha = if (colors.isDark) 0.08f else 0.03f),
            )), shape)
        .border(1.dp, colors.label.copy(alpha = if (colors.isDark) 0.22f else 0.16f), shape)
}

/** Flat wash behind the selected slot; used when the pill is not glass. */
@Composable
internal fun Modifier.navigationWash(shape: RoundedCornerShape): Modifier {
    val colors = AppTheme.colors
    return background(colors.accent.copy(alpha = if (colors.isDark) 0.26f else 0.20f), shape)
}

/**
 * Edge refraction: bends the backdrop inward near the contour. Parameters are in
 * backdrop-sample pixels (dp.toPx() at the call site).
 */
internal fun BackdropEffectScope.liquidLens(
    refractionHeight: Float,
    refractionAmount: Float,
    depthEffect: Boolean = false,
) {
    if (!isRuntimeShaderSupported()) return
    if (refractionHeight <= 0f || refractionAmount <= 0f) return
    if (padding < refractionAmount) padding = refractionAmount
    val corners = cornerRadiiPx() ?: return
    val factor = downscaleFactor.coerceAtLeast(1).toFloat()
    val scaledCorners = FloatArray(corners.size) { corners[it] / factor }
    runtimeShaderEffect("SonglassLiquidLens", LiquidLensShader, "content") {
        setFloatUniform("surfaceSize", size.width / factor, size.height / factor)
        setFloatUniform("surfaceOffset", -padding / factor, -padding / factor)
        setFloatUniform("cornerRadii", scaledCorners)
        setFloatUniform("refractionHeight", refractionHeight / factor)
        // Negative because the gradient points inward; the sample runs opposite to it.
        setFloatUniform("refractionAmount", -refractionAmount / factor)
        setFloatUniform("depthEffect", if (depthEffect) 1f else 0f)
    }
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

private const val LiquidLensShader = """
uniform shader content;

uniform float2 surfaceSize;
uniform float2 surfaceOffset;
uniform float4 cornerRadii;
uniform float refractionHeight;
uniform float refractionAmount;
uniform float depthEffect;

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
