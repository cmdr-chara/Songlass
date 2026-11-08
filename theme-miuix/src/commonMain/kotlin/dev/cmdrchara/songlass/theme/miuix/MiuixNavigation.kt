package dev.cmdrchara.songlass.theme.miuix

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.cmdrchara.songlass.designsystem.TabItem
import dev.cmdrchara.songlass.designsystem.foundation.AppIcon
import dev.cmdrchara.songlass.designsystem.foundation.AppText
import dev.cmdrchara.songlass.designsystem.theme.AppTheme
import dev.cmdrchara.songlass.designsystem.theme.LocalBlurStrength
import top.yukonga.miuix.kmp.basic.NavigationBarDefaults
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import kotlin.math.roundToInt

private val DockPadding = 4.dp
private val ItemWidth = 76.dp
private val BubbleHeight = 56.dp

/**
 * A compact floating glass dock with a large fixed-size selection lens.
 *
 * The dock itself never scales or slides. Only the lens travels, by one [ItemWidth] per slot,
 * and the accent copy above it stays glued to the page row so the selected icon and label read
 * as crisp accent ink inside the glass.
 */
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
    // The lens previews the tab under the finger while it travels, then the committed
    // selection takes over. Deriving the index keeps a drag from recomposing the bar per frame.
    val highlighted by remember(motion) {
        derivedStateOf { motion.destination.roundToInt().coerceIn(tabs.indices) }
    }
    val shownSelection = if (reduced) selected else highlighted
    var pressedIndex by remember { mutableIntStateOf(-1) }
    val blurStrength = LocalBlurStrength.current
    val root = LocalMiuixBackdrop.current.takeUnless {
        AppTheme.accessibility.reduceTransparency || !blurStrength.blurred
    }
    // The lens samples page content plus an invisible accent-ink copy of the row. That copy
    // gives the glass an accent refraction while the sharp copy above it stays legible.
    val accentLayer = if (root != null) rememberLayerBackdrop() else null
    val scene = remember(root, accentLayer) {
        if (root != null && accentLayer != null) NavigationScene(listOf(root, accentLayer)) else null
    }
    val lighting = rememberNavigationLighting(root != null && !reduced)
    val press = animateFloatAsState(
        targetValue = if (pressedIndex >= 0) 1f else 0f,
        animationSpec = if (reduced) snap() else tween(
            durationMillis = 160,
            easing = CubicBezierEasing(0.23f, 1f, 0.32f, 1f),
        ),
        label = "navBubblePress",
    )
    LaunchedEffect(selected) { if (!motion.touching) motion.destination = selected.toFloat() }
    val activate: (Int) -> Unit = { index ->
        motion.destination = index.toFloat()
        latestActivate(index) // Repeated Search activation is meaningful in Songlass.
    }
    BoxWithConstraints(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        // The reference pill is exactly one tab wide; no overhang past the slot.
        val bubbleWidth = ItemWidth
        // Hug the three slots plus the 4 dp side padding, and never exceed the pane.
        val dockWidth = minOf(ItemWidth * tabs.size.toFloat() + DockPadding * 2f, maxWidth)
            .coerceAtLeast(1.dp)
        // Miuix's height contract is 64 dp at the default text scale and grows with it.
        val dockHeight = maxOf(MiuixLook.navigationBarHeight(), BubbleHeight + DockPadding * 2f)
        val slotPx = with(density) { ItemWidth.toPx() }
        val dockWidthPx = with(density) { dockWidth.toPx() }
        val paddingPx = with(density) { DockPadding.toPx() }
        val bubbleLeftPx = with(density) { DockPadding.toPx() }
        val bubbleTopPx = with(density) { ((dockHeight - BubbleHeight) / 2).toPx() }

        /** Physical x of the lens centred on a slot; RTL mirrors the slot order. */
        fun slidePx(position: Float): Float {
            val clamped = position.coerceIn(0f, tabs.lastIndex.toFloat())
            val visual = if (rtl) tabs.lastIndex - clamped else clamped
            return visual * slotPx
        }

        fun indexAt(x: Float): Int {
            val logical = if (rtl) dockWidthPx - x else x
            return ((logical - paddingPx) / slotPx).toInt().coerceIn(tabs.indices)
        }

        Box(Modifier.width(dockWidth).height(dockHeight)
            .pointerInput(tabs.size, slotPx, dockWidthPx, paddingPx, rtl) {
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
                            if (x in 0f..dockWidthPx) {
                                if (previousX in 0f..dockWidthPx) {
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
            // The panel keeps its footprint at rest. A small press-only scale matches the
            // reference's press response without ever growing while the capsule travels.
            Box(Modifier.matchParentSize().graphicsLayer {
                if (!reduced) {
                    val s = 1f + 0.03f * press.value
                    scaleX = s
                    scaleY = s
                }
            }.then(miuixNavigationGlass(
                Modifier,
                CircleShape,
                source = root,
                rim = { lighting.value },
            )))
            // Invisible accent ink for the lens. It records the same row at the same positions;
            // drawing it with alpha zero keeps it out of the visible bar.
            if (accentLayer != null) {
                Box(Modifier.matchParentSize()
                    .graphicsLayer { alpha = 0f }
                    .layerBackdrop(accentLayer)
                    .clearAndSetSemantics {},
                ) {
                    NavigationItems(
                        tabs = tabs,
                        selected = selected,
                        highlighted = shownSelection,
                        pressedIndex = -1,
                        reduceMotion = reduced,
                        itemWidth = ItemWidth,
                        unselectedColor = AppTheme.colors.label,
                        selectedColor = AppTheme.colors.label,
                        activate = null,
                        modifier = Modifier.fillMaxSize().padding(DockPadding),
                    )
                }
            }
            NavigationItems(
                tabs = tabs,
                selected = selected,
                highlighted = shownSelection,
                pressedIndex = pressedIndex,
                reduceMotion = reduced,
                itemWidth = ItemWidth,
                unselectedColor = AppTheme.colors.label,
                selectedColor = AppTheme.colors.label,
                activate = activate,
                modifier = Modifier.fillMaxSize().padding(DockPadding).selectableGroup(),
            )
            // The lens is one fixed 86x56 layer. Layout offset, not a draw translation, keeps
            // the recorded backdrop sampling at the lens position on every frame.
            Box(Modifier
                .offset {
                    val position = if (reduced) selected.toFloat() else motion.location.value
                    IntOffset((bubbleLeftPx + slidePx(position)).roundToInt(), bubbleTopPx.roundToInt())
                }
                .width(bubbleWidth)
                .height(BubbleHeight),
            ) {
                Box(Modifier.matchParentSize()
                    .graphicsLayer {
                        // The reference lens swells into a large bubble while pressed; the
                        // content above stays crisp and unscaled.
                        if (!reduced) {
                            val swell = 1f + 0.45f * press.value
                            scaleX = swell
                            scaleY = swell
                        }
                    }
                    .then(miuixNavigationGlass(
                        Modifier,
                        CircleShape,
                        bubble = true,
                        source = scene,
                        pressure = { press.value },
                        rim = { lighting.value },
                    )),
                )
                // A single crisp accent item above the glass: the glass lens already refracts
                // the accent ink below, this layer keeps the selected glyph readable. Drawing one
                // tab instead of a translated row removes the off-by-one alignment entirely.
                Box(Modifier.matchParentSize().clip(CircleShape).clearAndSetSemantics {}) {
                    val tab = tabs.getOrNull(shownSelection) ?: return@Box

                    Column(
                        Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        AppIcon(tab.icon, null, size = 24.dp, tint = AppTheme.colors.label)
                        Spacer(Modifier.height(2.dp))
                        AppText(
                            tab.label,
                            AppTheme.typography.caption1.copy(
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                fontWeight = FontWeight.Normal,
                            ),
                            color = AppTheme.colors.label,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NavigationItems(
    tabs: List<TabItem>,
    selected: Int,
    highlighted: Int,
    pressedIndex: Int,
    reduceMotion: Boolean,
    itemWidth: Dp,
    unselectedColor: Color,
    selectedColor: Color,
    activate: ((Int) -> Unit)?,
    modifier: Modifier,
) {
    // Floating-bar metrics from the reference: 11 sp labels, normal weight on every item.
    val label = AppTheme.typography.caption1.copy(
        fontSize = 11.sp,
        lineHeight = 14.sp,
    )
    Row(modifier) {
        tabs.forEachIndexed { index, tab ->
            val isSelected = index == selected
            val isHighlighted = index == highlighted
            val pressed = pressedIndex == index
            val interaction = remember { MutableInteractionSource() }
            // Content answers the finger in place with a 160 ms strong ease-out. Reduced
            // motion keeps the colour feedback but drops the movement.
            val pressScale by animateFloatAsState(
                targetValue = if (pressed && !reduceMotion) 1.15f else 1f,
                animationSpec = if (reduceMotion) snap() else tween(
                    durationMillis = 160,
                    easing = CubicBezierEasing(0.23f, 1f, 0.32f, 1f),
                ),
                label = "navItemPressScale",
            )
            val base = if (isHighlighted) selectedColor
                else unselectedColor
            val tint = when {
                pressed && isHighlighted -> base.copy(alpha = base.alpha * NavigationBarDefaults.SelectedPressedAlpha)
                pressed -> base.copy(alpha = base.alpha * NavigationBarDefaults.UnselectedPressedAlpha)
                else -> base
            }
            Column(
                Modifier.width(itemWidth).fillMaxHeight()
                    .then(
                        if (activate == null) Modifier
                        else Modifier.selectable(
                            selected = isSelected,
                            interactionSource = interaction,
                            indication = null,
                            role = Role.Tab,
                            onClick = { activate(index) },
                        ),
                    )
                    .graphicsLayer {
                        scaleX = pressScale
                        scaleY = pressScale
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                AppIcon(tab.icon, null, size = 24.dp, tint = tint)
                Spacer(Modifier.height(2.dp))
                AppText(
                    tab.label,
                    label.copy(fontWeight = FontWeight.Normal),
                    color = tint,
                    maxLines = 1,
                )
            }
        }
    }
}
