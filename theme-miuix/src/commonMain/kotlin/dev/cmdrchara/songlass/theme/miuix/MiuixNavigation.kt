package dev.cmdrchara.songlass.theme.miuix

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.cmdrchara.songlass.designsystem.TabItem
import dev.cmdrchara.songlass.designsystem.foundation.AppIcon
import dev.cmdrchara.songlass.designsystem.foundation.AppText
import dev.cmdrchara.songlass.designsystem.theme.AppTheme
import top.yukonga.miuix.kmp.basic.NavigationBarDefaults
import kotlin.math.roundToInt

/** A floating glass dock with a stable selection capsule that slides between tabs. */
@Composable
internal fun MiuixNavigation(tabs: List<TabItem>, selectedTab: Int, onTabSelected: (Int) -> Unit, modifier: Modifier) {
    if (tabs.isEmpty()) return
    val reduced = AppTheme.accessibility.reduceMotion
    val density = LocalDensity.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val selected = selectedTab.coerceIn(tabs.indices)
    val latestSelection by rememberUpdatedState(selected)
    val latestActivate by rememberUpdatedState(onTabSelected)
    val motion = rememberNavigationMotion(selected, tabs.size, reduced)
    // The capsule previews the tab under the finger while it travels, then the committed
    // selection takes over. Deriving the index keeps a drag from recomposing the bar per frame.
    val highlighted by remember(motion) {
        derivedStateOf { motion.destination.roundToInt().coerceIn(tabs.indices) }
    }
    val shownSelection = if (reduced) selected else highlighted
    var pressedIndex by remember { mutableIntStateOf(-1) }
    val root = LocalMiuixBackdrop.current.takeUnless { AppTheme.accessibility.reduceTransparency }
    val lighting = rememberNavigationLighting(root != null && !reduced)
    LaunchedEffect(selected) { if (!motion.touching) motion.destination = selected.toFloat() }
    val activate: (Int) -> Unit = { index ->
        motion.destination = index.toFloat()
        latestActivate(index) // Repeated Search activation is meaningful in Songlass.
    }
    BoxWithConstraints(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        // The scaffold already reserves 16 dp at each side; 12 dp here gives the dock a
        // 28 dp screen margin and a stable 360 dp ceiling.
        val width = minOf((maxWidth - 24.dp).coerceAtLeast(1.dp), 360.dp)
        val height = MiuixLook.navigationBarHeight()
        val edge = 4.dp
        val slot = ((width - edge * 2) / tabs.size).coerceAtLeast(1.dp)
        val slotPx = with(density) { slot.toPx() }
        val fullPx = with(density) { width.toPx() }
        val edgePx = with(density) { edge.toPx() }
        fun indexAt(x: Float): Int {
            val logical = if (rtl) fullPx - x else x
            return ((logical - edgePx) / slotPx).toInt().coerceIn(tabs.indices)
        }
        Box(Modifier.width(width).height(height)
            .pointerInput(tabs.size, slotPx, fullPx, edgePx, rtl) {
                fun isWithinVerticalBounds(y: Float): Boolean =
                    y in -viewConfiguration.touchSlop..(size.height + viewConfiguration.touchSlop)
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    if (!isWithinVerticalBounds(down.position.y)) return@awaitEachGesture
                    down.consume()
                    motion.touching = true
                    val downIndex = indexAt(down.position.x)
                    pressedIndex = downIndex
                    motion.destination = downIndex.toFloat()
                    var activePointer = down.id
                    var previousX = down.position.x
                    var committed = false
                    try {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == activePointer } ?: break
                            // Leaving vertically cancels this gesture, including a release outside.
                            if (!isWithinVerticalBounds(change.position.y)) break
                            if (!change.pressed) {
                                val continuation = event.changes.firstOrNull { it.pressed && it.id != activePointer }
                                if (continuation != null) {
                                    if (!isWithinVerticalBounds(continuation.position.y)) break
                                    change.consume()
                                    activePointer = continuation.id
                                    previousX = continuation.position.x
                                    pressedIndex = indexAt(continuation.position.x)
                                    continue
                                }
                                change.consume()
                                committed = true
                                motion.touching = false
                                pressedIndex = -1
                                activate(motion.destination.roundToInt().coerceIn(tabs.indices))
                                break
                            }
                            val x = change.position.x
                            if (x in 0f..fullPx) {
                                if (previousX in 0f..fullPx) {
                                    val delta = x - previousX
                                    motion.destination = (motion.destination + (if (rtl) -delta else delta) / slotPx)
                                        .coerceIn(0f, tabs.lastIndex.toFloat())
                                }
                                pressedIndex = indexAt(x)
                            }
                            previousX = x
                            change.consume()
                        }
                    } finally {
                        motion.touching = false
                        pressedIndex = -1
                        if (!committed) motion.destination = latestSelection.toFloat()
                    }
                }
            }) {
            // The panel is the only glass layer: it no longer scales, pulls or refracts a lens.
            Box(miuixNavigationGlass(
                Modifier.matchParentSize(),
                RoundedCornerShape(percent = 50),
                source = root,
                rim = { lighting.value },
            ))
            NavigationSelectionPill(
                pressed = { pressedIndex >= 0 },
                modifier = Modifier
                    .absoluteOffset(x = edge, y = 3.dp)
                    .width(slot)
                    .height((height - 6.dp).coerceAtLeast(1.dp))
                    .graphicsLayer {
                        // Sliding is a transform of a fixed-size capsule, so it never grows.
                        val position = (if (reduced) selected.toFloat() else motion.location.value)
                            .coerceIn(0f, tabs.lastIndex.toFloat())
                        translationX = (if (rtl) tabs.lastIndex - position else position) * slotPx
                    },
            )
            NavigationItems(
                tabs = tabs,
                selected = selected,
                highlighted = shownSelection,
                pressedIndex = pressedIndex,
                reduceMotion = reduced,
                activate = activate,
                modifier = Modifier.fillMaxSize().padding(horizontal = edge).selectableGroup(),
            )
        }
    }
}

/** Miuix's selection capsule: accent tint, top light and a hairline, without any growth. */
@Composable
private fun NavigationSelectionPill(pressed: () -> Boolean, modifier: Modifier) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(percent = 50)
    val accent = colors.accent
    val fill = remember(accent, colors.isDark) {
        Brush.verticalGradient(listOf(
            accent.copy(alpha = if (colors.isDark) 0.18f else 0.17f),
            accent.copy(alpha = if (colors.isDark) 0.15f else 0.14f),
        ))
    }
    val gloss = remember(colors.isDark) {
        Brush.verticalGradient(listOf(
            Color.White.copy(alpha = if (colors.isDark) 0.08f else 0.12f),
            Color.Transparent,
        ))
    }
    val hairline = accent.copy(alpha = if (colors.isDark) 0.30f else 0.22f)
    val pressShade = Color.Black.copy(alpha = if (colors.isDark) 0.06f else 0.04f)
    Box(modifier.clip(shape)) {
        Box(Modifier.matchParentSize().background(fill))
        Box(Modifier.matchParentSize().background(gloss))
        Box(Modifier.matchParentSize().border(0.8.dp, hairline, shape))
        // Darkening is read in the layer so the capsule does not recompose while pressed.
        Box(Modifier.matchParentSize()
            .graphicsLayer { alpha = if (pressed()) 1f else 0f }
            .background(pressShade))
    }
}

@Composable
private fun NavigationItems(
    tabs: List<TabItem>,
    selected: Int,
    highlighted: Int,
    pressedIndex: Int,
    reduceMotion: Boolean,
    activate: (Int) -> Unit,
    modifier: Modifier,
) {
    val colors = AppTheme.colors
    // Miuix typography defaults: 12 sp labels, bold only on the selected item.
    val label = AppTheme.typography.caption1.copy(
        fontSize = NavigationBarDefaults.LabelFontSize,
        lineHeight = 15.sp,
    )
    Row(modifier) {
        tabs.forEachIndexed { index, tab ->
            val isSelected = index == selected
            val isHighlighted = index == highlighted
            val pressed = pressedIndex == index
            val interaction = remember { MutableInteractionSource() }
            // Only the pressed content answers, by shrinking slightly in place. The bar and
            // the selection capsule stay fixed. Reduced motion drops the movement.
            val pressScale = animateFloatAsState(
                targetValue = if (pressed && !reduceMotion) 0.97f else 1f,
                animationSpec = if (reduceMotion) snap() else tween(
                    durationMillis = 160,
                    easing = CubicBezierEasing(0.23f, 1f, 0.32f, 1f),
                ),
                label = "navItemPressScale",
            )
            val base = if (isHighlighted) colors.accent
                else colors.label.copy(alpha = NavigationBarDefaults.UnselectedAlpha)
            val tint = when {
                pressed && isHighlighted -> base.copy(alpha = base.alpha * NavigationBarDefaults.SelectedPressedAlpha)
                pressed -> base.copy(alpha = base.alpha * NavigationBarDefaults.UnselectedPressedAlpha)
                else -> base
            }
            Column(
                Modifier.weight(1f).fillMaxHeight()
                    .selectable(
                        selected = isSelected,
                        interactionSource = interaction,
                        indication = null,
                        role = Role.Tab,
                        onClick = { activate(index) },
                    )
                    .graphicsLayer {
                        scaleX = pressScale.value
                        scaleY = pressScale.value
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                AppIcon(tab.icon, null, size = NavigationBarDefaults.IconSize, tint = tint)
                Spacer(Modifier.height(2.dp))
                AppText(
                    tab.label,
                    label.copy(fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Normal),
                    color = tint,
                    maxLines = 1,
                )
            }
        }
    }
}
