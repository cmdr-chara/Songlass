package dev.cmdrchara.songlass.theme.miuix

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.unit.DpOffset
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

private val DockInset = 4.dp
private val OuterMargin = 20.dp

private val LocalAccentInkScale = staticCompositionLocalOf<() -> Float> { { 1f } }

/** HyperOS floating glass dock with SukiSU Ultra dispersive lens pill and tilt-reactive specular rims. */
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
    val unselectedColor = contentColor.copy(alpha = if (dark) 0.68f else 0.60f)
    val accentColor = colors.accent
    val barHeight = MiuixLook.navigationBarHeight()
    val selectionHeight = (barHeight - DockInset * 2).coerceAtLeast(1.dp)

    val blurStrength = LocalBlurStrength.current
    val pageBackdrop = LocalMiuixBackdrop.current.takeIf {
        !AppTheme.accessibility.reduceTransparency && blurStrength.blurred
    }
    val blurred = pageBackdrop != null
    val surfaceContainer = MiuixTheme.colorScheme.surfaceContainer
    val containerColor = if (blurred) {
        surfaceContainer.copy(alpha = if (dark) 0.44f else 0.46f)
    } else {
        surfaceContainer
    }

    val scope = rememberCoroutineScope()
    val motion = rememberDockMotion(selected, tabs.size, reducedMotion)
    val highlight = remember(scope, reducedMotion) { DockHighlight(scope, reducedMotion) }
    var currentIndex by remember(tabs.size) { mutableIntStateOf(selected) }
    val latestActivate by rememberUpdatedState(onTabSelected)

    val barSpecular = rememberTiltedSpecular(extraDegrees = -45f)
    val pillSpecular = rememberTiltedSpecular(extraDegrees = 90f)
    val accentLayer = if (blurred) rememberLayerBackdrop() else null
    val pillBackdrop = remember(pageBackdrop, accentLayer) {
        if (pageBackdrop != null && accentLayer != null) {
            NavigationScene(listOf(pageBackdrop, accentLayer))
        } else {
            null
        }
    }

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
        latestActivate(target)
        motion.settlePlate()
        motion.releaseAfterTravel()
    }

    BoxWithConstraints(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val density = LocalDensity.current
        val availableWidth = (maxWidth - OuterMargin * 2).coerceAtLeast(maxWidth * 0.80f)
        val preferredSlotWidth = with(density) { maxOf(84.dp, 54.dp + 11.sp.toDp() * 3) }
        val requestedWidth = preferredSlotWidth * tabs.size + DockInset * 2
        val barWidth = minOf(requestedWidth, availableWidth)
        val slotWidth = ((barWidth - DockInset * 2) / tabs.size).coerceAtLeast(1.dp)
        val contentWidth = slotWidth * tabs.size
        val barWidthPx = with(density) { barWidth.toPx() }
        val slotWidthPx = with(density) { slotWidth.toPx() }
        val insetPx = with(density) { DockInset.toPx() }
        val rubberBandPx = with(density) { 4.dp.toPx() }
        val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr

        Box(
            Modifier
                .width(barWidth)
                .height(barHeight)
                .pointerInput(tabs.size, slotWidthPx, barWidthPx, insetPx, isLtr) {
                    detectDockGestures(
                        tabCount = tabs.size,
                        slotWidthPx = slotWidthPx,
                        barWidthPx = barWidthPx,
                        insetPx = insetPx,
                        isLtr = isLtr,
                        onPress = { index ->
                            motion.press()
                            motion.moveTo(index)
                            highlight.start()
                        },
                        onMove = { deltaX, insideBar ->
                            if (insideBar) {
                                motion.dragBySlots(deltaX / slotWidthPx * (if (isLtr) 1f else -1f))
                            }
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
            val spotX: (Float) -> Float = { width ->
                val logical = insetPx + (motion.location + 0.5f) * slotWidthPx
                if (isLtr) logical else width - logical
            }
            val blurRadiusPx = with(density) { blurStrength.scale(8.dp).toPx() }

            // Layer 1: frosted HyperOS dock with unselected slots and accessibility semantics.
            Row(
                Modifier
                    .fillMaxSize()
                    .selectableGroup()
                    .graphicsLayer { translationX = plateDrift() }
                    .dropShadow(
                        shape = CircleShape,
                        shadow = Shadow(
                            radius = 12.dp,
                            color = Color.Black,
                            alpha = if (dark) 0.24f else 0.10f,
                            offset = DpOffset(0.dp, 3.dp),
                        ),
                    )
                    .then(
                        if (pageBackdrop != null) {
                            Modifier.drawBackdrop(
                                backdrop = pageBackdrop,
                                shape = { CircleShape },
                                effects = {
                                    padding = maxOf(padding, 40.dp.toPx())
                                    liquidVibrancy()
                                    blur(blurRadiusPx, blurRadiusPx)
                                    liquidLens(
                                        refractionHeight = 24.dp.toPx(),
                                        refractionAmount = 24.dp.toPx(),
                                    )
                                },
                                highlight = { barSpecular.value.copy(alpha = 0.75f) },
                                layerBlock = {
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
                            ).then(highlight.drawModifier(spotX))
                        } else {
                            Modifier
                                .background(containerColor, CircleShape)
                                .border(
                                    0.75.dp,
                                    if (dark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f),
                                    CircleShape,
                                )
                        },
                    )
                    .padding(DockInset),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NavigationRow(
                    tabs = tabs,
                    selected = selected,
                    tint = unselectedColor,
                    fontWeight = FontWeight.Medium,
                    useActiveIcon = false,
                    slotWidth = slotWidth,
                    interactive = true,
                    onActivate = ::activate,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            // Layer 2: invisible frosted accent dock sampled by the dispersive pill lens.
            if (pageBackdrop != null && accentLayer != null) {
                CompositionLocalProvider(
                    LocalAccentInkScale provides {
                        if (reducedMotion) 1f else lerp(1f, 1.18f, motion.pressProgress)
                    },
                ) {
                    Row(
                        Modifier
                            .fillMaxSize()
                            .clearAndSetSemantics {}
                            .graphicsLayer {
                                alpha = 0f
                                translationX = plateDrift()
                            }
                            .layerBackdrop(accentLayer)
                            .drawBackdrop(
                                backdrop = pageBackdrop,
                                shape = { CircleShape },
                                effects = {
                                    liquidVibrancy()
                                    blur(blurRadiusPx, blurRadiusPx)
                                    liquidLens(
                                        refractionHeight = 24.dp.toPx(),
                                        refractionAmount = 24.dp.toPx(),
                                    )
                                },
                                onDrawSurface = { drawRect(containerColor) },
                            )
                            .then(highlight.drawModifier(spotX))
                            .padding(DockInset),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        NavigationRow(
                            tabs = tabs,
                            selected = selected,
                            tint = accentColor,
                            fontWeight = FontWeight.SemiBold,
                            useActiveIcon = true,
                            slotWidth = slotWidth,
                            interactive = false,
                            onActivate = {},
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }

            // Layer 3: selection pill — calm tinted inset at rest, dispersive liquid lens on press.
            if (pillBackdrop != null) {
                Box(
                    Modifier
                        .offset(y = DockInset)
                        .graphicsLayer {
                            val travel = motion.location * slotWidthPx
                            translationX = (if (isLtr) insetPx + travel else barWidthPx - insetPx - slotWidthPx - travel) + plateDrift()
                        }
                        .drawBackdrop(
                            backdrop = pillBackdrop,
                            shape = { CircleShape },
                            effects = {
                                val press = motion.pressProgress
                                liquidLens(
                                    refractionHeight = 10.dp.toPx() * press,
                                    refractionAmount = 14.dp.toPx() * press,
                                    depthEffect = true,
                                    chromaticAberration = 0.5f,
                                )
                            },
                            highlight = { pillSpecular.value.copy(alpha = 0.30f + 0.70f * motion.pressProgress) },
                            layerBlock = {
                                scaleX = motion.stretchedScaleX()
                                scaleY = motion.stretchedScaleY()
                            },
                            onDrawSurface = {
                                val press = motion.pressProgress
                                drawRect(
                                    color = if (dark) Color.White.copy(alpha = 0.10f)
                                    else Color.Black.copy(alpha = 0.09f),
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
                        .height(selectionHeight)
                        .width(slotWidth),
                )
            } else {
                Box(
                    Modifier
                        .offset(y = DockInset)
                        .graphicsLayer {
                            val travel = motion.location * slotWidthPx
                            translationX = (if (isLtr) insetPx + travel else barWidthPx - insetPx - slotWidthPx - travel) + plateDrift()
                            scaleX = motion.stretchedScaleX()
                            scaleY = motion.stretchedScaleY()
                        }
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.15f), CircleShape)
                        .height(selectionHeight)
                        .width(slotWidth),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    CompositionLocalProvider(
                        LocalAccentInkScale provides {
                            if (reducedMotion) 1f else lerp(1f, 1.15f, motion.pressProgress)
                        },
                    ) {
                        NavigationRow(
                            tabs = tabs,
                            selected = selected,
                            tint = accentColor,
                            fontWeight = FontWeight.SemiBold,
                            useActiveIcon = true,
                            slotWidth = slotWidth,
                            interactive = false,
                            onActivate = {},
                            modifier = Modifier
                                .clearAndSetSemantics {}
                                .requiredWidth(contentWidth)
                                .height(selectionHeight)
                                .graphicsLayer {
                                    val travel = motion.location * slotWidthPx
                                    translationX = if (isLtr) -travel else travel
                                },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NavigationRow(
    tabs: List<TabItem>,
    selected: Int,
    tint: Color,
    fontWeight: FontWeight,
    useActiveIcon: Boolean,
    slotWidth: Dp,
    interactive: Boolean,
    onActivate: (Int) -> Unit,
    modifier: Modifier,
) {
    val labelStyle = AppTheme.typography.caption1.copy(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = fontWeight,
    )
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        tabs.forEachIndexed { index, tab ->
            NavigationSlot(
                index = index,
                tab = tab,
                isSelected = index == selected,
                tint = tint,
                useActiveIcon = useActiveIcon,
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
    useActiveIcon: Boolean,
    slotWidth: Dp,
    labelStyle: TextStyle,
    interactive: Boolean,
    onActivate: (Int) -> Unit,
) {
    val inkScale = LocalAccentInkScale.current
    val icon = if (!useActiveIcon && tab.isSearch) tab.unselectedIcon else tab.icon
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
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AppIcon(icon, contentDescription = null, size = 24.dp, tint = tint)
        AppText(tab.label, labelStyle, color = tint, maxLines = 1)
    }
}
