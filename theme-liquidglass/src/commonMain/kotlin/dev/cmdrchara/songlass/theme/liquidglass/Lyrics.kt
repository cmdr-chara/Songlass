package dev.cmdrchara.songlass.theme.liquidglass

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.cmdrchara.songlass.designsystem.LocalLyricLineFocus
import dev.cmdrchara.songlass.designsystem.LocalLyricsPlaybackPosition
import dev.cmdrchara.songlass.designsystem.LocalLyricsTextScale
import dev.cmdrchara.songlass.designsystem.LyricWordTiming
import dev.cmdrchara.songlass.designsystem.theme.AppTheme
import dev.cmdrchara.songlass.designsystem.theme.LocalContentColor
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** Scoped to the player: other text and controls retain their normal appearance colors. */
internal val LocalLyricsTint = staticCompositionLocalOf { Color.Unspecified }

@Composable
internal fun LiquidGlassLyricLine(
    text: String,
    active: Boolean,
    subdued: Boolean,
    progress: Float?,
    isPlaying: Boolean,
    seekLabel: String,
    onSeek: (() -> Unit)?,
    modifier: Modifier,
    words: List<LyricWordTiming>,
    positionMs: Long,
) {
    val accessibility = AppTheme.accessibility
    val reduceMotion = accessibility.reduceMotion
    val reduceTransparency = accessibility.reduceTransparency
    val presentation = LocalGlassLook.current.lyricsPresentation
    val textScale = LocalLyricsTextScale.current
    val focus = LocalLyricLineFocus.current
    val playbackPosition = LocalLyricsPlaybackPosition.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val density = LocalDensity.current

    val tint = when {
        LocalLyricsTint.current.isSpecified -> LocalLyricsTint.current
        LocalContentColor.current.isSpecified -> LocalContentColor.current
        AppTheme.colors.isDark -> Color.White
        else -> Color(0xFF19191D)
    }

    val depthBlurTarget = when {
        reduceMotion || reduceTransparency || !subdued || active || !focus.autoFollowing -> 0f
        else -> {
            val d = abs(focus.distanceFromActive).coerceIn(1, 4)
            with(density) { (d * 1.15f).dp.toPx() }
        }
    }
    val depthBlurPx by animateFloatAsState(
        targetValue = depthBlurTarget,
        animationSpec = if (reduceMotion) snap() else tween(220),
        label = "lyricDepthBlur",
    )
    val lineScale by animateFloatAsState(
        targetValue = when {
            reduceMotion || !subdued -> 1f
            active -> 1f
            else -> 0.962f
        },
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.85f, stiffness = 360f),
        label = "lyricLineScale",
    )

    val depthLayer = Modifier.graphicsLayer {
        transformOrigin = TransformOrigin(if (rtl) 1f else 0f, 0.5f)
        scaleX = lineScale
        scaleY = lineScale
        renderEffect = if (depthBlurPx > 0.5f) {
            BlurEffect(depthBlurPx, depthBlurPx, TileMode.Decal)
        } else {
            null
        }
    }

    if (focus.isInstrumentalGap) {
        InstrumentalInterludeDots(
            active = active,
            tint = tint,
            gapStartMs = focus.gapStartMs,
            gapEndMs = focus.gapEndMs,
            fallbackProgress = progress ?: 0f,
            positionMs = positionMs,
            playbackPosition = playbackPosition,
            reduceMotion = reduceMotion,
            onSeek = onSeek,
            seekLabel = seekLabel,
            modifier = modifier.then(depthLayer),
        )
        return
    }

    val sizeFactor = if (focus.isBackgroundOnly) 0.74f else 1f
    val mainStyle = AppTheme.typography.title1.copy(
        fontSize = (presentation.fontSize * sizeFactor * textScale).sp,
        lineHeight = (presentation.lineHeight * sizeFactor * textScale).sp,
        fontWeight = FontWeight(if (focus.isBackgroundOnly) (presentation.weight - 100).coerceAtLeast(500) else presentation.weight),
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .semantics { selected = active }
            .then(if (onSeek == null) Modifier else Modifier.clickable(role = Role.Button, onClickLabel = seekLabel, onClick = onSeek))
            .padding(vertical = presentation.verticalPadding.dp)
            .then(depthLayer),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        SweptLyricRun(
            text = text,
            style = mainStyle,
            tint = tint,
            active = active,
            subdued = subdued,
            unsungAlpha = if (focus.isBackgroundOnly) 0.34f else 0.40f,
            sungAlpha = if (focus.isBackgroundOnly) 0.86f else 1f,
            liftDp = if (focus.isBackgroundOnly) 1f else 1.6f,
            words = words,
            positionMs = positionMs,
            playbackPosition = playbackPosition,
            reduceMotion = reduceMotion,
        )

        val bg = focus.backgroundVocal
        if (bg != null && bg.text.isNotBlank()) {
            val bgText = if (bg.text.startsWith("(") && bg.text.endsWith(")")) bg.text else "(${bg.text})"
            val shift = if (bgText.length == bg.text.length) 0 else 1
            val shiftedWords = remember(bg.words, shift, bgText.length) {
                if (shift == 0) bg.words
                else bg.words.map { w ->
                    w.copy(
                        start = (w.start + shift).coerceIn(0, bgText.length),
                        end = (w.end + shift).coerceIn(0, bgText.length),
                    )
                }
            }
            val bgStyle = AppTheme.typography.title2.copy(
                fontSize = (presentation.fontSize * 0.62f * textScale).sp,
                lineHeight = (presentation.lineHeight * 0.64f * textScale).sp,
                fontWeight = FontWeight((presentation.weight - 100).coerceAtLeast(500)),
            )
            SweptLyricRun(
                text = bgText,
                style = bgStyle,
                tint = tint,
                active = active,
                subdued = subdued,
                unsungAlpha = 0.32f,
                sungAlpha = 0.84f,
                liftDp = 1f,
                words = shiftedWords,
                positionMs = positionMs,
                playbackPosition = playbackPosition,
                reduceMotion = reduceMotion,
            )
        }
    }
}

@Composable
private fun SweptLyricRun(
    text: String,
    style: TextStyle,
    tint: Color,
    active: Boolean,
    subdued: Boolean,
    unsungAlpha: Float,
    sungAlpha: Float,
    liftDp: Float,
    words: List<LyricWordTiming>,
    positionMs: Long,
    playbackPosition: (() -> Long)?,
    reduceMotion: Boolean,
) {
    val wordTimed = words.isNotEmpty()
    val sweeping = active && wordTimed && !reduceMotion
    val baseColor by animateColorAsState(
        targetValue = tint.copy(
            alpha = when {
                subdued && (!active || sweeping) -> unsungAlpha
                active -> sungAlpha
                else -> sungAlpha
            },
        ),
        animationSpec = if (reduceMotion) snap() else tween(LiquidGlassMotion.FadeMillis),
        label = "lyricBaseEmphasis",
    )
    var layout by remember(text, style) { mutableStateOf<TextLayoutResult?>(null) }
    val glyphs = remember(layout) { layout?.sweepGlyphs().orEmpty() }
    val wordGlyphs = remember(glyphs, words, text) {
        words.map { word ->
            glyphs.filter { it.offset >= word.start && it.offset < word.end && it.offset < text.length && !text[it.offset].isWhitespace() }
                .distinctBy { it.bounds }
        }
    }
    val wordWidths = remember(wordGlyphs) { wordGlyphs.map { run -> run.sumOf { it.bounds.width.toDouble() }.toFloat() } }
    val completedMask = remember(layout, words) { Path() }
    val sungColor = tint.copy(alpha = sungAlpha)

    BasicText(
        text = text,
        style = style.copy(color = baseColor),
        onTextLayout = { layout = it },
        modifier = Modifier.fillMaxWidth().drawWithContent {
            drawContent()
            val measured = layout
            if (sweeping && measured != null && glyphs.isNotEmpty()) {
                val position = playbackPosition?.invoke() ?: positionMs
                val maxLiftPx = liftDp.dp.toPx()
                completedMask.reset()
                var hasCompleted = false

                wordGlyphs.forEachIndexed { wordIndex, range ->
                    if (range.isEmpty()) return@forEachIndexed
                    val wp = words[wordIndex].progressAt(position).coerceIn(0f, 1f)
                    if (wp <= 0f) return@forEachIndexed
                    if (wp >= 1f) {
                        hasCompleted = true
                        range.forEach { completedMask.addRect(it.bounds) }
                    } else {
                        drawFeatheredWordSweep(
                            measured = measured,
                            range = range,
                            totalWidth = wordWidths[wordIndex],
                            wordProgress = wp,
                            sungColor = sungColor,
                            liftPx = maxLiftPx * sin(wp * PI.toFloat()),
                        )
                    }
                }
                if (hasCompleted) {
                    clipPath(completedMask) {
                        drawText(measured, color = sungColor)
                    }
                }
            }
        },
    )
}

private fun DrawScope.drawFeatheredWordSweep(
    measured: TextLayoutResult,
    range: List<SweepGlyph>,
    totalWidth: Float,
    wordProgress: Float,
    sungColor: Color,
    liftPx: Float,
) {
    var remaining = wordProgress * totalWidth
    for (glyph in range) {
        val box = glyph.bounds
        val w = box.width.coerceAtLeast(0.001f)
        val fraction = (remaining / w).coerceIn(0f, 1f)
        remaining -= box.width
        if (fraction <= 0f) break
        val padY = liftPx + 2f
        if (fraction >= 1f) {
            clipRect(box.left, box.top - padY, box.right, box.bottom + 2f) {
                translate(top = -liftPx) {
                    drawText(measured, color = sungColor)
                }
            }
        } else {
            // Soft 3-band feather across the active character edge so letters never cut harshly.
            val slices = 3
            val edgeSpan = (w * 0.48f).coerceAtLeast(1f)
            val center = if (glyph.rtl) box.right - w * fraction else box.left + w * fraction
            if (glyph.rtl) {
                val solidStart = (center + edgeSpan * 0.5f).coerceIn(box.left, box.right)
                if (solidStart < box.right) {
                    clipRect(solidStart, box.top - padY, box.right, box.bottom + 2f) {
                        translate(top = -liftPx) { drawText(measured, color = sungColor) }
                    }
                }
                val featherLeft = (center - edgeSpan * 0.5f).coerceIn(box.left, solidStart)
                val step = (solidStart - featherLeft) / slices
                if (step > 0.2f) {
                    for (s in 0 until slices) {
                        val l = featherLeft + s * step
                        val r = l + step
                        val a = sungColor.alpha * ((s + 1f) / (slices + 1f))
                        clipRect(l, box.top - padY, r, box.bottom + 2f) {
                            translate(top = -liftPx * 0.7f) { drawText(measured, color = sungColor.copy(alpha = a)) }
                        }
                    }
                }
            } else {
                val solidEnd = (center - edgeSpan * 0.5f).coerceIn(box.left, box.right)
                if (solidEnd > box.left) {
                    clipRect(box.left, box.top - padY, solidEnd, box.bottom + 2f) {
                        translate(top = -liftPx) { drawText(measured, color = sungColor) }
                    }
                }
                val featherRight = (center + edgeSpan * 0.5f).coerceIn(solidEnd, box.right)
                val step = (featherRight - solidEnd) / slices
                if (step > 0.2f) {
                    for (s in 0 until slices) {
                        val l = solidEnd + s * step
                        val r = l + step
                        val a = sungColor.alpha * (1f - (s + 0.5f) / slices)
                        clipRect(l, box.top - padY, r, box.bottom + 2f) {
                            translate(top = -liftPx * 0.7f) { drawText(measured, color = sungColor.copy(alpha = a)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InstrumentalInterludeDots(
    active: Boolean,
    tint: Color,
    gapStartMs: Long,
    gapEndMs: Long,
    fallbackProgress: Float,
    positionMs: Long,
    playbackPosition: (() -> Long)?,
    reduceMotion: Boolean,
    onSeek: (() -> Unit)?,
    seekLabel: String,
    modifier: Modifier,
) {
    val visibilityAlpha by animateFloatAsState(
        targetValue = if (active) 1f else 0.30f,
        animationSpec = if (reduceMotion) snap() else tween(220),
        label = "interludeAlpha",
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .semantics { selected = active }
            .then(if (onSeek == null) Modifier else Modifier.clickable(role = Role.Button, onClickLabel = seekLabel, onClick = onSeek)),
        contentAlignment = Alignment.CenterStart,
    ) {
        Canvas(Modifier.fillMaxWidth().height(28.dp)) {
            val now = playbackPosition?.invoke() ?: positionMs
            val span = (gapEndMs - gapStartMs).coerceAtLeast(1L)
            val gapProgress = if (gapEndMs > gapStartMs) {
                ((now - gapStartMs).toFloat() / span.toFloat()).coerceIn(0f, 1f)
            } else {
                fallbackProgress.coerceIn(0f, 1f)
            }
            val baseRadius = 4.5.dp.toPx()
            val spacing = 16.dp.toPx()
            val cy = size.height / 2f
            val startX = baseRadius + 2.dp.toPx()
            for (i in 0..2) {
                val thresholdStart = i / 3f
                val thresholdEnd = (i + 1) / 3f
                val dotFill = if (!active) 0f else ((gapProgress - thresholdStart) / (thresholdEnd - thresholdStart)).coerceIn(0f, 1f)
                val pulse = if (active && !reduceMotion && dotFill > 0f && dotFill < 1f) {
                    1f + 0.30f * sin(dotFill * PI.toFloat())
                } else {
                    1f + 0.12f * dotFill
                }
                val alpha = visibilityAlpha * (0.32f + 0.68f * dotFill)
                drawCircle(
                    color = tint.copy(alpha = alpha.coerceIn(0f, 1f)),
                    radius = baseRadius * pulse,
                    center = Offset(startX + i * spacing, cy),
                )
            }
        }
    }
}

private data class SweepGlyph(val bounds: Rect, val rtl: Boolean, val offset: Int)

private fun TextLayoutResult.sweepGlyphs(): List<SweepGlyph> {
    val text = layoutInput.text.text
    val glyphs = mutableListOf<SweepGlyph>()
    var offset = 0
    while (offset < text.length) {
        val character = text[offset]
        if (character != '\n' && character != '\r') {
            glyphs += SweepGlyph(getBoundingBox(offset), getBidiRunDirection(offset) == ResolvedTextDirection.Rtl, offset)
        }
        offset += if (character.isHighSurrogate() && offset + 1 < text.length && text[offset + 1].isLowSurrogate()) 2 else 1
    }
    return glyphs
}

/** Fade only the viewport edges; lines remain sharp and touch/scroll coordinates are unchanged. */
@Composable
internal fun LiquidGlassLyricsViewport(modifier: Modifier, content: @Composable () -> Unit) {
    val fade = if (AppTheme.accessibility.reduceTransparency) Modifier else Modifier
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            if (size.height > 0f) {
                val edge = (24.dp.toPx() / size.height).coerceAtMost(0.5f)
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to Color.Transparent,
                        edge to Color.Black,
                        (1f - edge) to Color.Black,
                        1f to Color.Transparent,
                    ),
                    blendMode = BlendMode.DstIn,
                )
            }
        }
    Box(modifier.then(fade)) { content() }
}
