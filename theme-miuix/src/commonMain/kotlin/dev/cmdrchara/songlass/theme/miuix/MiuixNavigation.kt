package dev.cmdrchara.songlass.theme.miuix

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.innerShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import dev.cmdrchara.songlass.designsystem.TabItem
import dev.cmdrchara.songlass.designsystem.foundation.AppIcon
import dev.cmdrchara.songlass.designsystem.foundation.AppText
import dev.cmdrchara.songlass.designsystem.theme.AppTheme
import dev.cmdrchara.songlass.designsystem.theme.LocalBlurStrength
import top.yukonga.miuix.kmp.blur.blur
import top.yukonga.miuix.kmp.blur.drawBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val DockHeight = 64.dp
private val DockInset = 4.dp
private val SlotWidth = 76.dp
private val SelectionHeight = 56.dp

/** Scale applied to the accent ink while the pill is held; 1 at rest, 1.2 at full press. */
private val LocalAccentInkScale = staticCompositionLocalOf<() -> Float> { { 1f } }

/** Miuix floating bar (SukiSU Ultra geometry). Three tabs, no badges — Songlass content, not the reference's four tabs. */
@Composable
internal fun MiuixNavigation(
    tabs: List<TabItem>,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier,
) {
    if (tabs.isEmpty()) return
    val colors = AppTheme.colors
    val dark = colors.isDark
    val reducedMotion = AppTheme.accessibility.reduceMotion
    val selected = selectedTab.coerceIn(tabs.indices)
    val contentColor = MiuixTheme.colorScheme.onSurface
    val accentColor = colors.accent

    // The page backdrop is the same recorded source used by every Songlass glass surface.
    // When blur or transparency is unavailable the bar falls back to the reference's solid
    // surface and accent-tinted capsule.
    val blurStrength = LocalBlurStrength.current
    val pageBackdrop = LocalMiuixBackdrop.current.takeIf {
        !AppTheme.accessibility.reduceTransparency && blurStrength.blurred
    }
    val blurred = pageBackdrop != null
    val surfaceContainer = MiuixTheme.colorScheme.surfaceContainer
    val containerColor = if (blurred) surfaceContainer.copy(alpha = 0.40f) else surfaceContainer

    val scope = rememberCoroutineScope()
    val motion = rememberDockMotion(selected, tabs.size, reducedMotion)
    val highlight = remember(scope, reducedMotion) { DockHighlight(scope, reducedMotion) }
    var currentIndex by remember(tabs.size) { mutableIntStateOf(selected) }
    val latestActivate by rememberUpdatedState(onTabSelected)

    val barSpecular = rememberTiltedSpecular(extraDegrees = -45f)
    val pillSpecular = rememberTiltedSpecular(extraDegrees = 90f)
    // The selection pill samples the page plus an invisible accent-ink copy of the row.
    // That copy gives the lens an accent refraction while the sharp row above stays legible.
    // Invisible means fully transparent alpha (still recorded), not a missing layer: a null
    // alpha layer would sample nothing and the pill would show plain page glass.
    val accentLayer = if (blurred) rememberLayerBackdrop() else null
    val pillBackdrop = remember(pageBackdrop, accentLayer) {
        if (pageBackdrop != null && accentLayer != null) {
            NavigationScene(listOf(pageBackdrop, accentLayer))
        } else {
            null
        }
    }

    // A selection coming from outside the bar (deep link, restoration, back stack) travels the
    // same spring; tapping the current tab still reaches the callback for Search refocus.
    LaunchedEffect(selected, motion) {
        if (selected != currentIndex) {
            currentIndex = selected
            motion.press()
            motion.moveTo(selected)
            motion.releaseAfterTravel()
        }
    }

    fun activate(index: Int) {
        val target = index.coerceIn(tabs.indices)
        currentIndex = target
        motion.moveTo(target)
        // Repeated activation of the current tab is meaningful in Songlass Search.
        latestActivate(target)
        motion.settlePlate()
        motion.releaseAfterTravel()
    }

    BoxWithConstraints(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        // Reference outer margins: 28 dp on each side, or 8 dp plus the bottom
        // navigation inset when the system supplies one. The bar hugs its
        // content between the margins instead of stretching full-width.
        val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val sideMargin = 28.dp
        val availableWidth = maxWidth - sideMargin * 2
        val requestedWidth = SlotWidth * tabs.size + DockInset * 2
        val barWidth = minOf(requestedWidth, availableWidth)
        val slotWidth = ((barWidth - DockInset * 2) / tabs.size).coerceAtLeast(1.dp)
        val contentWidth = slotWidth * tabs.size
        val density = LocalDensity.current
        val barWidthPx = with(density) { barWidth.toPx() }
        val slotWidthPx = with(density) { slotWidth.toPx() }
        val insetPx = with(density) { DockInset.toPx() }
        val rubberBandPx = with(density) { 4.dp.toPx() }
        val inkTopPx = with(density) { ((DockHeight - SelectionHeight) / 2).toPx() }
        val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr

        Box(
            Modifier
                .width(barWidth)
                .height(DockHeight)
                .pointerInput(tabs.size, slotWidthPx, barWidthPx, insetPx, isLtr) {
                    detectDockGestures(
                        tabCount = tabs.size,
                        slotWidthPx = slotWidthPx,
                        barWidthPx = barWidthPx,
                        insetPx = insetPx,
                        isLtr = isLtr,
                        onPress = { index, position ->
                            motion.press()
                            motion.moveTo(index)
                            highlight.start(position - Offset(0f, inkTopPx))
                        },
                        onMove = { deltaX, position ->
                            highlight.track(position - Offset(0f, inkTopPx))
                            motion.dragBySlots(deltaX / slotWidthPx * (if (isLtr) 1f else -1f))
                            motion.dragPlate(deltaX)
                        },
                        onRelease = {
                            activate(motion.settledDestination)
                            highlight.stop()
                        },
                        onCancel = {
                            motion.moveTo(selected)
                            motion.settlePlate()
                            motion.releaseAfterTravel()
                            highlight.stop()
                        },
                    )
                },
        ) {
            val plateDrift: () -> Float = { motion.plateOffsetPx(barWidthPx, rubberBandPx) }

            Row(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { translationX = plateDrift() }
                    .dropShadow(
                        shape = CircleShape,
                        shadow = Shadow(
                            radius = 10.dp,
                            color = Color.Black,
                            alpha = if (dark) 0.2f else 0.1f,
                        ),
                    )
                    .then(
                        if (pageBackdrop != null) {
                            Modifier.drawBackdrop(
                                backdrop = requireNotNull(pageBackdrop),
                                shape = { CircleShape },
                                effects = {
                                    padding = maxOf(padding, 40.dp.toPx())
                                    liquidVibrancy()
                                    blur(blurStrength.scale(4.dp).toPx(), blurStrength.scale(4.dp).toPx())
                                    liquidLens(
                                        refractionHeight = 24.dp.toPx(),
                                        refractionAmount = 24.dp.toPx(),
                                    )
                                },
                                highlight = { barSpecular.value.copy(alpha = 0.6f) },
                                layerBlock = {
                                    // The dock grows by exactly 16 dp across the press; nothing
                                    // else on screen moves. The crisp row scales with the glass.
                                    if (!reducedMotion) {
                                        val growth = lerp(
                                            1f,
                                            1f + 16.dp.toPx() / size.width.coerceAtLeast(1f),
                                            motion.pressProgress,
                                        )
                                        scaleX = growth
                                        scaleY = growth
                                    }
                                },
                                onDrawSurface = { drawRect(containerColor) },
                            ).then(highlight.drawModifier(0f))
                        } else {
                            Modifier.background(containerColor, CircleShape)
                        },
                    )
                    .padding(DockInset),
                verticalAlignment = Alignment.CenterVertically,
            ) {}

            // Invisible accent-ink copy of the row: recorded into accentLayer so the pill
            // samples it, drawn fully transparent so it never shows on screen itself.
            // The tints stay real (selected in accent): transparency comes only from the
            // container alpha, so the recorded layer still carries the accent glyph.
            if (accentLayer != null) {
                NavigationRow(
                    tabs = tabs,
                    selected = selected,
                    tint = contentColor,
                    selectedTint = accentColor,
                    slotWidth = slotWidth,
                    interactive = false,
                    onActivate = {},
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = DockInset)
                        .graphicsLayer { alpha = 0f }
                        .layerBackdrop(requireNotNull(accentLayer))
                        .clearAndSetSemantics {},
                )
            }

            if (pillBackdrop != null) {
                // The pill is exactly one slot wide and sits on the dock inset: its screen
                // x is inset + travel, so it stays glued to its slot on every tab, including
                // the last one. Only the y offset is a layout offset; x travels in the layer
                // so the spring never recomposes the bar.
                Box(
                    Modifier
                        .offset(y = (DockHeight - SelectionHeight) / 2)
                        .graphicsLayer {
                            val travel = motion.location * slotWidthPx
                            translationX = (if (isLtr) insetPx + travel else barWidthPx - insetPx - slotWidthPx - travel) + plateDrift()
                        }
                        .drawBackdrop(
                            backdrop = requireNotNull(pillBackdrop),
                            shape = { CircleShape },
                            effects = {
                                val press = motion.pressProgress
                                liquidLens(
                                    refractionHeight = 10.dp.toPx() * press,
                                    refractionAmount = 14.dp.toPx() * press,
                                    depthEffect = true,
                                    chromaticAberration = 0.10f,
                                )
                            },
                            // A resting rim keeps the pill readable over flat pages,
                            // where there is no backdrop detail to refract.
                            highlight = { pillSpecular.value.copy(alpha = 0.45f + 0.35f * motion.pressProgress) },
                            layerBlock = {
                                // Held pill thickness plus the trailing stretch that reads the
                                // spring velocity; scale is centred on the slot.
                                scaleX = motion.stretchedScaleX()
                                scaleY = motion.stretchedScaleY()
                            },
                            onDrawSurface = {
                                val press = motion.pressProgress
                                // Reference recipe: a dark/light wash at rest that fades as
                                // the lens opens onto the page.
                                drawRect(
                                    color = if (dark) Color.White.copy(alpha = 0.10f)
                                    else Color.Black.copy(alpha = 0.13f),
                                    alpha = 1f - press,
                                )
                                drawRect(Color.Black.copy(alpha = 0.03f * press))
                            },
                        )
                        .innerShadow(CircleShape) {
                            val press = motion.pressProgress
                            val shadowRadius = 8.dp.toPx() * press
                            radius = shadowRadius
                            offset = Offset(0f, shadowRadius)
                            color = Color.Black.copy(alpha = 0.15f)
                            alpha = press
                        }
                        .height(SelectionHeight)
                        .width(slotWidth),
                )
            } else {
                // No recorded backdrop: the reference's plain accent capsule with the accent
                // row translated inside it. No blur, rim or lens is invented for this path.
                Box(
                    Modifier
                        .offset(y = (DockHeight - SelectionHeight) / 2)
                        .graphicsLayer {
                            val travel = motion.location * slotWidthPx
                            translationX = (if (isLtr) insetPx + travel else barWidthPx - insetPx - slotWidthPx - travel) + plateDrift()
                        }
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.15f), CircleShape)
                        .height(SelectionHeight)
                        .width(slotWidth),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    CompositionLocalProvider(
                        LocalAccentInkScale provides {
                            if (reducedMotion) 1f else lerp(1f, 1.2f, motion.pressProgress)
                        },
                    ) {
                        NavigationRow(
                            tabs = tabs,
                            selected = selected,
                            tint = accentColor,
                            selectedTint = accentColor,
                            slotWidth = slotWidth,
                            interactive = false,
                            onActivate = {},
                            modifier = Modifier
                                .clearAndSetSemantics {}
                                .requiredWidth(contentWidth)
                                .height(SelectionHeight)
                                .graphicsLayer {
                                    val travel = motion.location * slotWidthPx
                                    translationX = if (isLtr) -travel else travel
                                },
                        )
                    }
                }
            }
            // One row only, always above the capsule: the glass can never duplicate it.
            NavigationRow(
                tabs = tabs,
                selected = selected,
                tint = contentColor,
                selectedTint = accentColor,
                slotWidth = slotWidth,
                interactive = true,
                onActivate = ::activate,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = DockInset)
                    .selectableGroup(),
            )
        }
    }
}

@Composable
private fun NavigationRow(
    tabs: List<TabItem>,
    selected: Int,
    tint: Color,
    selectedTint: Color,
    slotWidth: Dp,
    interactive: Boolean,
    onActivate: (Int) -> Unit,
    modifier: Modifier,
) {
    // Reference metrics: 24 dp icons, 11 sp labels with a 14 sp line, one dp between them.
    val labelStyle = AppTheme.typography.caption1.copy(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Normal,
    )
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        tabs.forEachIndexed { index, tab ->
            NavigationSlot(
                index = index,
                tab = tab,
                isSelected = index == selected,
                tint = tint,
                selectedTint = selectedTint,
                slotWidth = slotWidth,
                labelStyle = labelStyle,
                interactive = interactive,
                onActivate = onActivate,
            )
        }
    }
}

@Composable
private fun NavigationSlot(
    index: Int,
    tab: TabItem,
    isSelected: Boolean,
    tint: Color,
    selectedTint: Color,
    slotWidth: Dp,
    labelStyle: TextStyle,
    interactive: Boolean,
    onActivate: (Int) -> Unit,
) {
    val inkScale = LocalAccentInkScale.current
    val effectiveTint = if (isSelected) selectedTint else tint
    val activation = if (interactive) {
        Modifier
            .semantics(mergeDescendants = true) {
                this.selected = isSelected
                role = Role.Tab
                onClick {
                    onActivate(index)
                    true
                }
            }
            .onKeyEvent { event ->
                val activates = event.key == Key.Enter ||
                    event.key == Key.NumPadEnter ||
                    event.key == Key.Spacebar
                if (activates) {
                    if (event.type == KeyEventType.KeyUp) onActivate(index)
                    true
                } else {
                    false
                }
            }
            .focusable()
    } else {
        Modifier
    }
    Column(
        Modifier
            .width(slotWidth)
            .fillMaxHeight()
            .then(activation)
            .graphicsLayer {
                val scale = inkScale()
                scaleX = scale
                scaleY = scale
            },
        verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AppIcon(tab.icon, contentDescription = null, size = 24.dp, tint = effectiveTint)
        AppText(tab.label, labelStyle, color = effectiveTint, maxLines = 1)
    }
}
