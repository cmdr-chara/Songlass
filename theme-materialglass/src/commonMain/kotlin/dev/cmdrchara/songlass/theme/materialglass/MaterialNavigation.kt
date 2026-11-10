package dev.cmdrchara.songlass.theme.materialglass

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.cmdrchara.songlass.designsystem.TabItem
import dev.cmdrchara.songlass.designsystem.foundation.AppIcon
import dev.cmdrchara.songlass.designsystem.foundation.AppText
import dev.cmdrchara.songlass.designsystem.foundation.SpringFollower
import dev.cmdrchara.songlass.designsystem.theme.AppTheme
import dev.cmdrchara.songlass.theme.liquidglass.LocalGlassLook
import kotlinx.coroutines.flow.first
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt

/** Inline horizontal toolbar at standard text sizes; ShortNavigationBar vertical layout at large text. */
@Composable
internal fun materialNavigationBarHeight() = with(LocalDensity.current) {
    if (fontScale <= 1.25f) maxOf(64.dp, 38.dp + 18.sp.toDp())
    else maxOf(76.dp, 46.dp + 22.sp.toDp())
}

@Composable
internal fun MaterialNavigationBar(
    tabs: List<TabItem>,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier,
) {
    if (tabs.isEmpty()) return
    val look = LocalGlassLook.current
    val density = LocalDensity.current
    val inlineLabels = density.fontScale <= 1.25f
    val preferredWidth = with(density) { maxOf(328.dp, 160.dp + 14.sp.toDp() * 12) }
    val barShape = if (inlineLabels) CircleShape else RoundedCornerShape(MaterialShapes.ExtraLarge)
    val palette = currentPalette()
    val indicatorColor = remember(palette.primaryContainer, palette.primary, palette.dark) {
        lerp(palette.primaryContainer, palette.primary, if (palette.dark) 0.08f else 0.10f)
    }

    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val reduced = AppTheme.accessibility.reduceMotion
    val safeSelected = selectedTab.coerceIn(tabs.indices)

    var goal by remember { mutableFloatStateOf(safeSelected.toFloat()) }
    var touching by remember { mutableStateOf(false) }
    var activePressed by remember { mutableStateOf(false) }
    var rowWidth by remember { mutableFloatStateOf(0f) }
    val slotLefts = remember(tabs.size) { FloatArray(tabs.size) }
    val slotRights = remember(tabs.size) { FloatArray(tabs.size) }
    var layoutGeneration by remember(tabs.size) { mutableIntStateOf(0) }
    var initialized by remember(tabs.size, inlineLabels) { mutableStateOf(false) }

    val leftEdge = remember(tabs.size) { SpringFollower(0f) }
    val rightEdge = remember(tabs.size) { SpringFollower(0f) }

    val latestSelected by rememberUpdatedState(safeSelected)
    val latestActivate by rememberUpdatedState(onTabSelected)

    val preview by remember(tabs.size) {
        derivedStateOf { if (touching) goal.roundToInt().coerceIn(tabs.indices) else latestSelected }
    }

    val inlinePadPx = with(density) { 2.dp.toPx() }
    val verticalPillHalfWidthPx = with(density) { 28.dp.toPx() }
    val pressExpandPx = with(density) { 3.dp.toPx() }

    fun targetBounds(at: Float): Pair<Float, Float> {
        val clamped = at.coerceIn(0f, (tabs.size - 1).toFloat())
        val lo = floor(clamped).toInt().coerceIn(tabs.indices)
        val hi = ceil(clamped).toInt().coerceIn(tabs.indices)
        val t = clamped - lo
        fun boundsForSlot(i: Int): Pair<Float, Float> {
            val l = slotLefts[i]
            val r = slotRights[i]
            if (r <= l) return 0f to 0f
            return if (inlineLabels) {
                (l + inlinePadPx) to (r - inlinePadPx).coerceAtLeast(l + inlinePadPx + 1f)
            } else {
                val center = (l + r) * 0.5f
                val half = min(verticalPillHalfWidthPx, (r - l) * 0.44f)
                (center - half) to (center + half)
            }
        }
        val (l0, r0) = boundsForSlot(lo)
        val (l1, r1) = boundsForSlot(hi)
        return (l0 + (l1 - l0) * t) to (r0 + (r1 - r0) * t)
    }

    LaunchedEffect(safeSelected) {
        if (!touching) goal = safeSelected.toFloat()
    }

    LaunchedEffect(leftEdge, rightEdge, reduced, inlineLabels) {
        while (true) {
            snapshotFlow { Triple(goal, layoutGeneration, rowWidth) }.first { (g, gen, w) ->
                if (gen == 0 || w <= 0f) return@first false
                val (tl, tr) = targetBounds(g)
                !initialized ||
                    abs(tl - leftEdge.value) > 0.25f ||
                    abs(tr - rightEdge.value) > 0.25f ||
                    abs(leftEdge.velocity) > 1f ||
                    abs(rightEdge.velocity) > 1f
            }
            val (initL, initR) = targetBounds(goal)
            if (!initialized || reduced) {
                leftEdge.snapTo(initL)
                rightEdge.snapTo(initR)
                initialized = true
                if (reduced) continue
            }
            var lastNanos = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                val dt = (now - lastNanos) / 1_000_000_000f
                lastNanos = now
                val (tl, tr) = targetBounds(goal)
                val movingRight = (tl + tr) >= (leftEdge.value + rightEdge.value)
                val leftMoving = leftEdge.step(
                    target = tl,
                    seconds = dt,
                    dampingRatio = if (movingRight) MaterialMotion.SpatialDamping else 0.66f,
                    stiffness = if (movingRight) MaterialMotion.SpatialStiffness else 700f,
                    threshold = 0.25f,
                )
                val rightMoving = rightEdge.step(
                    target = tr,
                    seconds = dt,
                    dampingRatio = if (movingRight) 0.66f else MaterialMotion.SpatialDamping,
                    stiffness = if (movingRight) 700f else MaterialMotion.SpatialStiffness,
                    threshold = 0.25f,
                )
                if (!leftMoving && !rightMoving) break
            }
        }
    }

    val held = (touching || activePressed) && !reduced
    val restCorner = if (inlineLabels) 26.dp else 16.dp
    val pressedCorner = if (inlineLabels) 14.dp else 10.dp
    val indicatorCorner by animateDpAsState(
        targetValue = if (held) pressedCorner else restCorner,
        animationSpec = if (reduced) snap() else MaterialMotion.fastSpatial(),
        label = "materialIndicatorCorner",
    )
    val pressProgress by animateFloatAsState(
        targetValue = if (held) 1f else 0f,
        animationSpec = if (reduced) snap() else MaterialMotion.fastSpatial(),
        label = "materialIndicatorPress",
    )

    Box(
        modifier
            .fillMaxWidth()
            .wrapContentWidth(Alignment.CenterHorizontally)
            .widthIn(max = preferredWidth)
            .fillMaxWidth()
            .height(look.navigationBarHeight()),
    ) {
        Box(look.navigationBarSurface(Modifier.matchParentSize(), barShape, null, edges = true))
        Box(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 6.dp)
                .onSizeChanged { rowWidth = it.width.toFloat() }
                .pointerInput(tabs.size, rtl) {
                    fun targetAt(x: Float): Float {
                        if (size.width <= 0) return latestSelected.toFloat()
                        var bestIndex = 0
                        var bestDist = Float.MAX_VALUE
                        for (i in 0 until tabs.size) {
                            val center = (slotLefts[i] + slotRights[i]) * 0.5f
                            val d = abs(x - center)
                            if (d < bestDist) {
                                bestDist = d
                                bestIndex = i
                            }
                        }
                        val slotW = (slotRights[bestIndex] - slotLefts[bestIndex]).coerceAtLeast(1f)
                        val offsetSlots = (x - (slotLefts[bestIndex] + slotRights[bestIndex]) * 0.5f) / slotW
                        val signedOffset = if (rtl) -offsetSlots else offsetSlots
                        return (bestIndex + signedOffset).coerceIn(0f, (tabs.size - 1).toFloat())
                    }
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        goal = latestSelected.toFloat()
                        touching = targetAt(down.position.x).roundToInt() == latestSelected
                        var dragged = false
                        var released = false
                        try {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    released = !change.isConsumed &&
                                        change.position.y in -viewConfiguration.touchSlop..(size.height + viewConfiguration.touchSlop)
                                    if (dragged) {
                                        goal = targetAt(change.position.x)
                                        change.consume()
                                    }
                                    break
                                }
                                val dx = abs(change.position.x - down.position.x)
                                val dy = abs(change.position.y - down.position.y)
                                if (!dragged && dy > viewConfiguration.touchSlop && dy > dx) break
                                if (!dragged && dx > viewConfiguration.touchSlop) {
                                    dragged = true
                                    touching = true
                                }
                                if (dragged) {
                                    goal = targetAt(change.position.x)
                                    change.consume()
                                }
                            }
                        } finally {
                            val destination = if (released && dragged) goal.roundToInt().coerceIn(tabs.indices) else latestSelected
                            touching = false
                            goal = destination.toFloat()
                            if (released && dragged) latestActivate(destination)
                        }
                    }
                },
        ) {
            // Caterpillar spatial indicator: morphs corners on press and stretches between slots.
            if (initialized && rowWidth > 0f) {
                val indicatorShape = RoundedCornerShape(indicatorCorner.coerceAtLeast(8.dp))
                val rawL = if (reduced) targetBounds(goal).first else leftEdge.value
                val rawR = if (reduced) targetBounds(goal).second else rightEdge.value
                val expand = pressExpandPx * pressProgress
                val drawLeft = (minOf(rawL, rawR) - expand).coerceAtLeast(0f)
                val drawRight = (maxOf(rawL, rawR) + expand).coerceAtMost(rowWidth)
                val pillWidthDp = with(density) { (drawRight - drawLeft).coerceAtLeast(1f).toDp() }
                if (inlineLabels) {
                    Box(
                        Modifier
                            .offset { IntOffset(drawLeft.roundToInt(), 0) }
                            .width(pillWidthDp)
                            .fillMaxHeight()
                            .clip(indicatorShape)
                            .background(indicatorColor, indicatorShape),
                    )
                } else {
                    Box(
                        Modifier
                            .offset { IntOffset(drawLeft.roundToInt(), 2.dp.roundToPx()) }
                            .width(pillWidthDp)
                            .height(32.dp)
                            .clip(indicatorShape)
                            .background(indicatorColor, indicatorShape),
                    )
                }
            }

            Row(
                Modifier.fillMaxSize().selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEachIndexed { index, tab ->
                    val isPreview = index == preview
                    val itemWeight by animateFloatAsState(
                        targetValue = if (inlineLabels && isPreview) 1.18f else 1f,
                        animationSpec = if (reduced) snap() else MaterialMotion.spatial(),
                        label = "materialNavSlotWeight",
                    )
                    MaterialNavigationItem(
                        tab = tab,
                        selected = index == safeSelected,
                        highlighted = isPreview,
                        inlineLabel = inlineLabels,
                        onActivePressedChange = { if (index == safeSelected) activePressed = it },
                        onClick = { onTabSelected(index) },
                        modifier = Modifier
                            .weight(itemWeight)
                            .onPlaced { coords ->
                                val x = coords.positionInParent().x
                                val w = coords.size.width.toFloat()
                                if (slotLefts[index] != x || slotRights[index] != x + w) {
                                    slotLefts[index] = x
                                    slotRights[index] = x + w
                                    layoutGeneration++
                                }
                            },
                    )
                }
            }
        }
    }
}

@Composable
private fun MaterialNavigationItem(
    tab: TabItem,
    selected: Boolean,
    highlighted: Boolean,
    inlineLabel: Boolean,
    onActivePressedChange: (Boolean) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val palette = currentPalette()
    val reduced = AppTheme.accessibility.reduceMotion
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    LaunchedEffect(pressed, selected) {
        if (selected) onActivePressedChange(pressed)
    }

    val iconScale = animateFloatAsState(
        targetValue = when {
            reduced -> 1f
            pressed -> 0.92f
            highlighted -> 1.06f
            else -> 1f
        },
        animationSpec = if (reduced) snap() else MaterialMotion.fastSpatial(),
        label = "materialNavIconScale",
    )
    val iconTint = animateColorAsState(
        targetValue = if (highlighted) palette.onPrimaryContainer else palette.secondaryLabel,
        animationSpec = if (reduced) snap() else MaterialMotion.effects(),
        label = "materialNavIconTint",
    )
    val labelTint = animateColorAsState(
        targetValue = when {
            highlighted && inlineLabel -> palette.onPrimaryContainer
            highlighted -> palette.primary
            else -> palette.secondaryLabel
        },
        animationSpec = if (reduced) snap() else MaterialMotion.effects(),
        label = "materialNavLabelTint",
    )
    val inactivePressAlpha by animateFloatAsState(
        targetValue = if (pressed && !highlighted) 0.08f else 0f,
        animationSpec = if (reduced) snap() else MaterialMotion.fastEffects(),
        label = "materialNavInactivePress",
    )
    val itemCorner by animateDpAsState(
        targetValue = if (pressed) 14.dp else 26.dp,
        animationSpec = if (reduced) snap() else MaterialMotion.fastSpatial(),
        label = "materialNavItemCorner",
    )
    val itemShape = RoundedCornerShape(itemCorner.coerceAtLeast(8.dp))
    val target = modifier
        .fillMaxHeight()
        .clip(itemShape)
        .then(
            if (inactivePressAlpha > 0.001f) {
                Modifier.background(palette.label.copy(alpha = inactivePressAlpha), itemShape)
            } else {
                Modifier
            },
        )
        .selectable(
            selected = selected,
            interactionSource = interaction,
            indication = MaterialNavigationIndication,
            role = Role.Tab,
            onClick = onClick,
        )

    if (inlineLabel) {
        Row(
            target.padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MaterialNavigationIcon(tab, highlighted, iconTint, iconScale)
            MaterialNavigationLabel(
                text = tab.label,
                highlighted = highlighted,
                inlineLabel = true,
                tint = labelTint,
                modifier = Modifier.weight(1f, fill = false),
            )
        }
    } else {
        Column(
            target.padding(top = 2.dp, bottom = 4.dp, start = 4.dp, end = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                Modifier.height(32.dp).fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                MaterialNavigationIcon(tab, highlighted, iconTint, iconScale)
            }
            Spacer(Modifier.height(4.dp))
            MaterialNavigationLabel(
                text = tab.label,
                highlighted = highlighted,
                inlineLabel = false,
                tint = labelTint,
            )
        }
    }
}

@Composable
private fun MaterialNavigationIcon(
    tab: TabItem,
    highlighted: Boolean,
    tint: State<Color>,
    scale: State<Float>,
) {
    AppIcon(
        icon = if (highlighted) tab.icon else tab.unselectedIcon,
        contentDescription = null,
        size = 22.dp,
        tint = tint.value,
        modifier = Modifier.graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        },
    )
}

@Composable
private fun MaterialNavigationLabel(
    text: String,
    highlighted: Boolean,
    inlineLabel: Boolean,
    tint: State<Color>,
    modifier: Modifier = Modifier,
) {
    val base = if (inlineLabel) AppTheme.typography.subheadline else AppTheme.typography.caption1
    AppText(
        text = text,
        style = base.copy(fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Medium),
        color = tint.value,
        maxLines = 1,
        modifier = modifier,
    )
}
