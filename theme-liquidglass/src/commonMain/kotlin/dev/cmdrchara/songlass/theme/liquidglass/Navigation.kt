package dev.cmdrchara.songlass.theme.liquidglass

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.cmdrchara.songlass.designsystem.MiniPlayerState
import dev.cmdrchara.songlass.designsystem.PlaybackLabels
import dev.cmdrchara.songlass.designsystem.TabItem
import dev.cmdrchara.songlass.designsystem.LocalWindowLayout
import dev.cmdrchara.songlass.designsystem.WindowBarEdge
import dev.cmdrchara.songlass.designsystem.WindowLayout
import dev.cmdrchara.songlass.designsystem.WindowRect
import dev.cmdrchara.songlass.designsystem.foundation.AppIcon
import dev.cmdrchara.songlass.designsystem.foundation.AppText
import dev.cmdrchara.songlass.designsystem.icons.AppIcons
import dev.cmdrchara.songlass.designsystem.theme.AppTheme
import dev.cmdrchara.songlass.designsystem.theme.ArtworkTint
import dev.cmdrchara.songlass.designsystem.theme.LocalNavigationTint
import dev.cmdrchara.songlass.designsystem.theme.LocalSearchInNavigationBar
import dev.cmdrchara.songlass.designsystem.theme.LocalContentColor
import dev.cmdrchara.songlass.designsystem.theme.LocalBlurStrength
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.ui.semantics.onClick
import top.yukonga.miuix.kmp.blur.blur as backdropBlur
import top.yukonga.miuix.kmp.blur.colorControls
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.drawBackdrop

private val Capsule = RoundedCornerShape(percent = 50)
private val BarHorizontalMargin = 16.dp
private val BarSpacing = 8.dp
private val TabAccessoryGap = 10.dp
private val PillInset = 4.dp
private val MinimizedHeight = 56.dp
private val MiniArtInset = 4.dp
private val MinimizeScrollThreshold = 24.dp

/** Fallback hold time after the last scroll event. */
private const val ScrollFallbackMillis = 400L
private const val FlingFallbackMillis = 1_200L

/**
 * Content is the glass source; the nav layer floats over it. Liquid folds the
 * mini player inline on scroll; Material keeps it above the bar.
 */
@Composable
internal fun LiquidGlassScaffold(
    tabs: List<TabItem>,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    accessory: (@Composable () -> Unit)?,
    content: @Composable (PaddingValues) -> Unit,
) {
    // Moving between bottom chrome and a system-requested side rail must not dispose forms,
    // lazy-list state, or mini-player state held by the content's existing composition.
    val latestContent by rememberUpdatedState(content)
    val retainedContent = remember { movableContentOf<PaddingValues> { padding -> latestContent(padding) } }
    val latestAccessory by rememberUpdatedState(accessory)
    val retainedAccessory = remember { movableContentOf { latestAccessory?.invoke() } }
    val visibleAccessory: (@Composable () -> Unit)? = if (accessory == null) null else retainedAccessory
    val morph = LocalPlayerMorph.current
    val accessibility = AppTheme.accessibility
    val look = LocalGlassLook.current
    // A moving page forces every glass surface to resample the backdrop on each frame. While the
    // user scrolls, draw the same chrome with its opaque, readable fallback instead: nothing can
    // inspect a backdrop in motion, and the capture layer stops costing frames. The bars return to
    // glass shortly after the page settles.
    var scrolling by remember { mutableStateOf(false) }
    var scrollActivityToken by remember { mutableStateOf(0) }
    val scrollScope = rememberCoroutineScope()
    // The metal shimmer lives above this scaffold, so it is frozen through its own clock. It also
    // stays frozen while the page settles: resuming the animation between two flicks would redraw
    // the bars exactly when the next gesture starts.
    val metalClock = LocalMetalMotionClock.current
    var metalFrozen by remember { mutableStateOf(false) }
    var metalActivityToken by remember { mutableStateOf(0) }
    fun markMetalActivity() {
        metalFrozen = true
        val token = ++metalActivityToken
        scrollScope.launch {
            delay(1_200L)
            if (token == metalActivityToken) metalFrozen = false
        }
    }
    LaunchedEffect(metalFrozen) { metalClock?.frozen = metalFrozen }
    DisposableEffect(metalClock) { onDispose { metalClock?.frozen = false } }
    fun markScrollActivity(holdMillis: Long) {
        scrolling = true
        val token = ++scrollActivityToken
        scrollScope.launch {
            delay(holdMillis)
            if (token == scrollActivityToken) scrolling = false
        }
    }
    // No source is recorded at all when the blur is off: every glass surface then uses its opaque,
    // readable fallback, and the scaffold does not pay for a backdrop nobody samples.
    val glassBackdrop = if (accessibility.reduceTransparency || !LocalBlurStrength.current.blurred ||
        !look.requiresBackdrop()) {
        null
    } else rememberLayerBackdrop()
    val density = LocalDensity.current
    val windowLayout = LocalWindowLayout.current
    val hasReservedContent = windowLayout.specified && windowLayout.regions.any {
        it.bounds.intersection(windowLayout.safeBounds) != null
    }
    if (windowLayout.specified && (windowLayout.barEdge != WindowBarEdge.Bottom || hasReservedContent)) {
        ReservedWindowScaffold(windowLayout, tabs, selectedTab, onTabSelected, visibleAccessory, glassBackdrop, retainedContent)
        return
    }
    val navigationBarInset = with(density) { WindowInsets.navigationBars.getBottom(this).toDp() }
    var expandedBarsHeightPx by remember { mutableIntStateOf(0) }
    var navigationHeightPx by remember { mutableIntStateOf(0) }
    val footerColor = look.navigationContentFadeColor()
    var minimizeRequested by remember { mutableStateOf(false) }
    LaunchedEffect(accessibility.reduceMotion) {
        if (accessibility.reduceMotion) minimizeRequested = false
    }
    val scrollConnection = remember(density, accessibility.reduceMotion) {
        MinimizeOnScroll(
            thresholdPx = with(density) { MinimizeScrollThreshold.toPx() },
            onMinimizedChange = { minimizeRequested = it },
            // A fling keeps moving after the gesture, so its fallback outlives the drag.
            onScroll = { fling ->
                markScrollActivity(if (fling) FlingFallbackMillis else ScrollFallbackMillis)
                markMetalActivity()
            },
        )
    }
    // Without an accessory there is nothing to show inline, so the bar stays expanded.
    // Large text keeps the accessory at full width instead of squeezing it between two
    // circles. Use the actual scaled line heights (including nonlinear Android scaling).
    val minimized = look.minimizesOnScroll && !accessibility.reduceMotion && minimizeRequested &&
        accessory != null && with(density) {
            // Miuix shares this scaffold but does not minimize; its native line heights may
            // be Unspecified. Only explicit sp metrics can prove that the compact text fits.
            val titleLine = AppTheme.typography.subheadline.lineHeight
            val subtitleLine = AppTheme.typography.footnote.lineHeight
            titleLine.isSp && subtitleLine.isSp &&
                titleLine.toDp() + subtitleLine.toDp() + MiniArtInset * 2 <= MinimizedHeight
        }
    val colors = AppTheme.colors

    // App opening, after the launch splash: the page settles in from slightly larger while the
    // floating bars rise into place a beat later, like an iOS app zooming open. Fade only with
    // Reduce Motion.
    val entrance = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        entrance.animateTo(1f, if (accessibility.reduceMotion) tween(LiquidGlassMotion.ReducedMillis) else spring(dampingRatio = 0.9f, stiffness = 180f))
    }
    val barsRise = with(density) { 72.dp.toPx() }
    // Behind the page there is black, visible around it while it recedes under the player.
    Box(Modifier.fillMaxSize().background(Color.Black)) {
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                // Like a card stacked under a sheet: smaller, rounded and darker as the player opens.
                val r = if (look.recedesUnderPlayer) morph.recede else 0f
                val transform = if (accessibility.reduceMotion) 0f else r
                scaleX = 1f - 0.08f * transform
                scaleY = 1f - 0.08f * transform
                shape = RoundedCornerShape(28.dp * transform)
                clip = transform > 0f
            }
            .drawWithContent {
                drawContent()
                if (look.recedesUnderPlayer) drawRect(Color.Black.copy(alpha = 0.35f * morph.recede))
            }
            .background(colors.background),
    ) {
        // The background must be recorded for the glass to sample it; without the
        // recording the glass would sample transparent pixels.
        Box(
            Modifier
                .fillMaxSize()
                .then(if (accessibility.reduceMotion) Modifier else Modifier.nestedScroll(scrollConnection))
                .then(look.contentSource(Modifier))
                .then(if (glassBackdrop != null) Modifier.layerBackdrop(glassBackdrop) else Modifier)
                .background(colors.background)
                .drawWithCache {
                    val fadeHeight = (navigationHeightPx + 8.dp.toPx()).coerceAtMost(size.height)
                    val top = size.height - fadeHeight
                    val fade = Brush.verticalGradient(
                        0f to footerColor.copy(alpha = 0f),
                        0.35f to footerColor.copy(alpha = 0.90f),
                        1f to footerColor,
                        startY = top, endY = size.height,
                    )
                    onDrawWithContent {
                        drawContent()
                        if (navigationHeightPx > 0) drawRect(fade, Offset(0f, top), Size(size.width, fadeHeight))
                    }
                },
        ) {
            Box(
                Modifier.fillMaxSize().graphicsLayer {
                    val e = entrance.value
                    alpha = (e * 1.6f).coerceAtMost(1f)
                    if (!accessibility.reduceMotion) {
                        scaleX = 1.05f - 0.05f * e
                        scaleY = 1.05f - 0.05f * e
                    }
                },
            ) {
                // Keep the content inset at the expanded height while the floating bars animate.
                // Measuring the animated container would make the list jump during expansion.
                retainedContent(PaddingValues(bottom = with(density) { expandedBarsHeightPx.toDp() } + navigationBarInset + BarSpacing * 2))
            }
        }
        val navigationTint = if (look.tintsNavigation) LocalNavigationTint.current else null
        // Fully covered chrome must not request frames behind the expanded player.
        val metalVisible by remember(morph) { derivedStateOf { morph.recede < 0.999f } }
        CompositionLocalProvider(
            LocalGlassSource provides glassBackdrop,
            LocalMetalMotionVisible provides metalVisible,
        ) {
            NavigationTintScope(navigationTint) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .graphicsLayer {
                        // The bars follow the page with a short delay.
                        val e = ((entrance.value - 0.15f) / 0.85f).coerceIn(0f, 1f)
                        alpha = e
                        if (!accessibility.reduceMotion) translationY = (1f - e) * barsRise
                    }
                    .fillMaxWidth()
                    .onSizeChanged { navigationHeightPx = it.height }
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = BarHorizontalMargin)
                    .padding(bottom = BarSpacing),
            ) {
                NavigationLayer(
                    tabs = tabs,
                    selectedTab = selectedTab,
                    onTabSelected = { index ->
                        minimizeRequested = false
                        onTabSelected(index)
                    },
                    onExpand = { minimizeRequested = false },
                    accessory = visibleAccessory,
                    minimized = minimized,
                    scrolling = scrolling,
                    onExpandedHeightChanged = { expandedBarsHeightPx = it },
                )
            }
            }
        }
    }
    }
}

/**
 * The same three looks, placed inside the current window's unobstructed pane. Standard phones
 * never take this branch. A system-requested vertical bar stays on its semantic leading/trailing
 * edge; a partial fold never runs through a list row, mini-player, or navigation target.
 */
@Composable
private fun ReservedWindowScaffold(
    window: WindowLayout,
    tabs: List<TabItem>,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    accessory: (@Composable () -> Unit)?,
    glassBackdrop: top.yukonga.miuix.kmp.blur.LayerBackdrop?,
    content: @Composable (PaddingValues) -> Unit,
) {
    val density = LocalDensity.current
    val look = LocalGlassLook.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val morph = LocalPlayerMorph.current
    val metalVisible by remember(morph) { derivedStateOf { morph.recede < 0.999f } }
    var barsHeight by remember { mutableIntStateOf(0) }
    val side = window.barEdge != WindowBarEdge.Bottom
    BoxWithConstraints(Modifier.fillMaxSize().background(AppTheme.colors.background), contentAlignment = AbsoluteAlignment.TopLeft) {
        val viewport = WindowRect(0f, 0f, maxWidth.value, maxHeight.value)
        val chrome = window.chrome(viewport, rtl = rtl) ?: return@BoxWithConstraints
        val pane = chrome.pane
        val rail = chrome.rail
        val mainLeft = chrome.content.left.dp
        val mainWidth = chrome.content.width.dp
        val safe = window.safeBounds
        val leftInset = safe.left.dp
        val rightInset = (window.width - safe.right).dp
        val consumed = PaddingValues(start = if (rtl) rightInset else leftInset,
            top = safe.top.dp, end = if (rtl) leftInset else rightInset,
            bottom = (window.height - safe.bottom).dp)
        Box(Modifier.fillMaxSize()
            .then(if (glassBackdrop != null) Modifier.layerBackdrop(glassBackdrop) else Modifier)
            .background(AppTheme.colors.background), contentAlignment = AbsoluteAlignment.TopLeft) {
            Box(Modifier.absoluteOffset(mainLeft, pane.top.dp).width(mainWidth).height(pane.height.dp)
                .consumeWindowInsets(consumed)) {
                content(PaddingValues(bottom = with(density) { barsHeight.toDp() } + BarSpacing * 2))
            }
        }
        CompositionLocalProvider(LocalGlassSource provides glassBackdrop, LocalMetalMotionVisible provides metalVisible) {
            NavigationTintScope(if (look.tintsNavigation) LocalNavigationTint.current else null) {
                if (side && rail != null) {
                    Column(Modifier.absoluteOffset(rail.left.dp, rail.top.dp)
                        .width(rail.width.dp).height(rail.height.dp)
                        .verticalScroll(rememberScrollState())
                        .selectableGroup()
                        .then(navigationContainerSurface(Capsule))
                        .padding(4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        tabs.forEachIndexed { index, tab ->
                            val selected = selectedTab == index
                            Column(Modifier.fillMaxWidth()
                                .then(if (selected) fallbackNavigationSelectionSurface() else Modifier)
                                .clip(RoundedCornerShape(24.dp))
                                .selectable(selected, role = Role.Tab, onClick = { onTabSelected(index) })
                                .padding(horizontal = 2.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                AppIcon(tab.icon, null, size = 26.dp, tint = tabTint(selected))
                                AppText(tab.label, AppTheme.typography.footnote, color = tabTint(selected), maxLines = 2)
                            }
                        }
                    }
                    if (accessory != null) Box(Modifier.absoluteOffset(mainLeft + 8.dp, pane.top.dp)
                        .width((mainWidth - 16.dp).coerceAtLeast(1.dp)).height(pane.height.dp)
                        .consumeWindowInsets(consumed), contentAlignment = Alignment.BottomCenter) {
                        Box(Modifier.padding(bottom = 8.dp).onSizeChanged { barsHeight = it.height }) { accessory() }
                    }
                } else {
                    Box(Modifier.absoluteOffset(pane.left.dp + BarHorizontalMargin, pane.top.dp)
                        .width((pane.width.dp - BarHorizontalMargin * 2).coerceAtLeast(1.dp)).height(pane.height.dp)
                        .consumeWindowInsets(consumed), contentAlignment = Alignment.BottomCenter) {
                        Column(Modifier.padding(bottom = BarSpacing).onSizeChanged { barsHeight = it.height },
                            verticalArrangement = Arrangement.spacedBy(BarSpacing)) {
                            accessory?.invoke()
                            look.NavigationBar(tabs, selectedTab, onTabSelected, Modifier)
                        }
                    }
                }
            }
        }
    }
}

/** Draws the navigation layer in the page's tint when there is one, so its glass matches. */
@Composable
private fun NavigationTintScope(tint: ArtworkTint?, content: @Composable () -> Unit) {
    if (tint == null) content() else ProvideArtworkTint(animateArtworkTint(tint), content)
}

/** Scroll down minimizes, scroll up expands without requiring the list's top. */
private class MinimizeOnScroll(
    private val thresholdPx: Float,
    private val onMinimizedChange: (Boolean) -> Unit,
    private val onScroll: (fling: Boolean) -> Unit,
) : NestedScrollConnection {
    private var travelled = 0f

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (available.y != 0f) onScroll(false)
        return Offset.Zero
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (consumed.y != 0f || available.y != 0f) onScroll(false)
        when {
            consumed.y < 0f -> {
                travelled = minOf(travelled, 0f) + consumed.y
                if (travelled < -thresholdPx) {
                    onMinimizedChange(true)
                    travelled = 0f
                }
            }
            consumed.y > 0f -> {
                travelled = maxOf(travelled, 0f) + consumed.y
                if (travelled > thresholdPx) {
                    onMinimizedChange(false)
                    travelled = 0f
                }
            }
        }
        if (available.y > 0f) {
            travelled = 0f
            onMinimizedChange(false)
        }
        return Offset.Zero
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        if (available.y != 0f || consumed.y != 0f) onScroll(true)
        if (available.y > 0f) onMinimizedChange(false)
        return Velocity.Zero
    }
}

@Composable
private fun NavigationLayer(
    tabs: List<TabItem>,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    onExpand: () -> Unit,
    accessory: (@Composable () -> Unit)?,
    minimized: Boolean,
    scrolling: Boolean,
    onExpandedHeightChanged: (Int) -> Unit,
) {
    val searchIndex = tabs.indexOfFirst { it.isSearch }
    val reduceMotion = AppTheme.accessibility.reduceMotion
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // Keep a useful title column after the cover, spacing and both 44 dp controls.
        val minimumAccessoryWidth = MinimizedHeight + 10.dp + 48.dp * 2 + 80.dp * LocalDensity.current.fontScale
        val circleCount = if (searchIndex >= 0 && searchIndex != selectedTab) 2 else 1
        val accessoryWidth = maxWidth - (MinimizedHeight + BarSpacing) * circleCount
        AnimatedContent(
            targetState = minimized && accessoryWidth >= minimumAccessoryWidth,
            transitionSpec = {
                // A page in motion cannot show this morph: animating it only lays the whole
                // scaffold out again on the scroll path, so it switches without a transition.
                if (reduceMotion || scrolling) {
                    fadeIn(tween(0)) togetherWith fadeOut(tween(0)) using null
                } else {
                    fadeIn(tween(LiquidGlassMotion.FadeMillis, delayMillis = 60)) togetherWith
                        fadeOut(tween(LiquidGlassMotion.FeedbackMillis)) using SizeTransform(clip = false) { _, _ ->
                            tween(LiquidGlassMotion.NavigationMillis, easing = LiquidGlassMotion.Emphasized)
                        }
                }
            },
            contentAlignment = Alignment.BottomCenter,
            label = "tabBarMinimize",
        ) { isMinimized ->
            if (isMinimized) {
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = MinimizedHeight),
                    horizontalArrangement = Arrangement.spacedBy(BarSpacing),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val current = tabs[selectedTab]
                    GlassCircleButton(
                        icon = current.icon,
                        unselectedIcon = current.unselectedIcon,
                        label = current.label,
                        selected = true,
                        size = MinimizedHeight,
                        onClick = onExpand,
                    )
                    Box(Modifier.weight(1f)) { accessory?.invoke() }
                    if (searchIndex >= 0 && searchIndex != selectedTab) {
                        val search = tabs[searchIndex]
                        GlassCircleButton(
                            icon = search.icon,
                            unselectedIcon = search.unselectedIcon,
                            label = search.label,
                            selected = false,
                            size = MinimizedHeight,
                        ) {
                            onTabSelected(searchIndex)
                        }
                    }
                }
            } else {
                Column(
                    // Sizes reported mid-morph are intermediate frames; forwarding them
                    // relaid out the page on every animation frame.
                    modifier = Modifier.onSizeChanged { if (!transition.isRunning) onExpandedHeightChanged(it.height) },
                    verticalArrangement = Arrangement.spacedBy(BarSpacing),
                ) {
                    accessory?.invoke()
                    LocalGlassLook.current.NavigationBar(tabs, selectedTab, onTabSelected, Modifier)
                }
            }
        }
    }
}

/** Floating Liquid Glass tab bar with optional detached trailing Search button. */
@Composable
internal fun LiquidNavigationBar(tabs: List<TabItem>, selectedTab: Int, onTabSelected: (Int) -> Unit, modifier: Modifier) {
    val searchInBar = LocalSearchInNavigationBar.current
    val searchIndex = tabs.indexOfFirst { it.isSearch }
    val separateSearch = searchIndex >= 0 && !searchInBar
    val barHeight = LocalGlassLook.current.navigationBarHeight()
    val link = remember { LiquidLink() }
    val tabTouching = remember { mutableStateOf(false) }
    val preferredWidth = with(LocalDensity.current) {
        if (separateSearch) maxOf(276.dp, 194.dp + 68.sp.toDp())
        else maxOf(292.dp, 202.dp + 86.sp.toDp())
    }
    val pillMotion = rememberTabPillMotion(
        tabs = tabs,
        selectedTab = selectedTab,
        includeSearch = searchInBar,
        reduceMotion = AppTheme.accessibility.reduceMotion,
    )
    Box(
        modifier
            .fillMaxWidth()
            .wrapContentWidth(Alignment.CenterHorizontally)
            .widthIn(max = preferredWidth)
            .fillMaxWidth(),
        contentAlignment = Alignment.CenterEnd,
    ) {
        if (separateSearch) LiquidBridge(link, gap = TabAccessoryGap)
        Row(
            Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(TabAccessoryGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TabPill(
                tabs = tabs,
                selectedTab = selectedTab,
                onTabSelected = onTabSelected,
                modifier = Modifier.weight(1f),
                link = link,
                includeSearch = searchInBar,
                touchingState = tabTouching,
                pillMotion = pillMotion,
            )
            if (separateSearch) {
                val search = tabs[searchIndex]
                GlassCircleButton(
                    icon = search.icon,
                    unselectedIcon = search.unselectedIcon,
                    label = search.label,
                    selected = selectedTab == searchIndex,
                    size = barHeight,
                    link = link,
                    highlighted = selectedTab == searchIndex && !tabTouching.value,
                ) {
                    onTabSelected(searchIndex)
                }
            }
        }
    }
}

/**
 * Capsule tab bar: resting inset indicator transforms into a lifted dispersive Liquid Glass
 * droplet on interaction, refracting the frosted dock and accent-tinted glyphs across slots.
 */
@Composable
private fun TabPill(
    tabs: List<TabItem>,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier,
    link: LiquidLink? = null,
    includeSearch: Boolean = false,
    touchingState: MutableState<Boolean>,
    pillMotion: DockPillMotion,
) {
    val slots = remember(tabs, includeSearch) {
        if (includeSearch) tabs.indices.toList() else tabs.indices.filterNot { tabs[it].isSearch }
    }
    if (slots.isEmpty()) return
    val colors = AppTheme.colors
    val isDark = colors.isDark
    val barHeight = LocalGlassLook.current.navigationBarHeight()
    val selectedSlot = slots.indexOf(selectedTab)
    val settledSlot = selectedSlot.coerceAtLeast(0)
    val reduceMotion = AppTheme.accessibility.reduceMotion
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    var barWidthPx by remember { mutableFloatStateOf(0f) }
    val insetPx = with(density) { PillInset.toPx() }
    val rubberBandPx = with(density) { 3.5.dp.toPx() }
    val slotWidth = if (barWidthPx <= 0f) 0f else ((barWidthPx - insetPx * 2f) / slots.size).coerceAtLeast(1f)
    var dragging by remember { mutableStateOf(false) }
    var touching by touchingState
    DisposableEffect(touchingState) {
        onDispose { touchingState.value = false }
    }
    val currentSelected by rememberUpdatedState(selectedTab)
    val currentOnSelected by rememberUpdatedState(onTabSelected)
    var handledSelection by remember { mutableStateOf(selectedTab) }

    LaunchedEffect(selectedSlot, selectedTab) {
        if (selectedTab == handledSelection) return@LaunchedEffect
        handledSelection = selectedTab
        if (slots.getOrNull(settledSlot) != selectedTab) return@LaunchedEffect
        pillMotion.press()
        pillMotion.moveTo(settledSlot)
        pillMotion.releaseAfterTravel()
    }

    fun slotAt(x: Float): Int =
        if (slotWidth <= 0f) 0 else ((x + slotWidth / 2f) / slotWidth).toInt().coerceIn(slots.indices)

    val bubbleAlphaState = animateFloatAsState(
        targetValue = if (selectedSlot >= 0 || touching || dragging) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else tween(LiquidGlassMotion.FeedbackMillis),
        label = "tabBubbleAlpha",
    )
    val bubbleAlpha by bubbleAlphaState

    val pageSource = LocalGlassSource.current
    val blur = LocalBlurStrength.current
    val glassActive = !AppTheme.accessibility.reduceTransparency &&
        blur.blurred &&
        pageSource != null &&
        LocalGlassLook.current.navigationPillUsesGlass()
    val tabsBackdrop = if (glassActive) rememberLayerBackdrop() else null
    val pillScene = remember(pageSource, tabsBackdrop) {
        if (pageSource != null && tabsBackdrop != null) NavigationScene(listOf(pageSource, tabsBackdrop)) else null
    }
    val metalRim = metalFinishSelected()
    val genericInkProtection = if (metalRim) false else LocalMetalInkProtection.current
    val plateDrift: () -> Float = { pillMotion.plateOffsetPx(barWidthPx, rubberBandPx) }

    val pressGlow = Modifier.drawWithContent {
        val lift = pillMotion.pressProgress
        if (lift > 0.005f && slotWidth > 0f) {
            drawRect(Color.White.copy(alpha = 0.04f * lift), blendMode = BlendMode.Plus)
            val logicalCenter = insetPx + (pillMotion.location + 0.5f) * slotWidth
            val cx = (if (rtl) size.width - logicalCenter else logicalCenter).coerceIn(0f, size.width)
            val spot = Color.White.copy(alpha = 0.09f * lift)
            drawRect(
                brush = Brush.radialGradient(
                    0f to spot,
                    0.5f to spot,
                    1f to Color.Transparent,
                    center = Offset(cx, size.height / 2f),
                    radius = (size.minDimension * 1.15f).coerceAtLeast(1f),
                ),
                blendMode = BlendMode.Plus,
            )
        }
        drawContent()
    }

    CompositionLocalProvider(LocalMetalInkProtection provides genericInkProtection) {
        Box(
            modifier = modifier
                .height(barHeight)
                .onSizeChanged { barWidthPx = it.width.toFloat() }
                .liquidPress(grow = 0.02f, reach = 2.dp, link = link, side = LinkSide.Start)
                .pointerInput(slots, reduceMotion, rtl) {
                    val padPx = PillInset.toPx()
                    fun currentSlotWidth(): Float = ((size.width - padPx * 2f) / slots.size).coerceAtLeast(1f)
                    fun dragTargetAt(x: Float): Float {
                        val sw = currentSlotWidth()
                        val logicalX = if (rtl) size.width - x else x
                        return (logicalX - padPx - sw / 2f).coerceIn(0f, sw * (slots.size - 1))
                    }
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        down.consume()
                        touching = true
                        var dragged = false
                        var released = false
                        var previousX = down.position.x
                        var lastDragX = dragTargetAt(down.position.x)
                        val sw0 = currentSlotWidth()
                        val previewTarget = ((lastDragX + sw0 / 2f) / sw0).toInt().coerceIn(slots.indices)
                        pillMotion.press()
                        pillMotion.moveTo(previewTarget, keepVelocity = true)
                        try {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    val slop = viewConfiguration.touchSlop
                                    released = dragged || (
                                        change.position.x in -slop..(size.width + slop) &&
                                            change.position.y in -slop..(size.height + slop)
                                        )
                                    lastDragX = dragTargetAt(change.position.x)
                                    change.consume()
                                    break
                                }
                                val dx = change.position.x - previousX
                                previousX = change.position.x
                                if (!dragged && abs(change.position.x - down.position.x) > viewConfiguration.touchSlop) {
                                    dragged = true
                                    dragging = true
                                }
                                if (dragged) {
                                    change.consume()
                                    val sw = currentSlotWidth()
                                    lastDragX = dragTargetAt(change.position.x)
                                    pillMotion.dragTo(lastDragX / sw)
                                    pillMotion.dragPlate(dx)
                                }
                            }
                        } finally {
                            touching = false
                            dragging = false
                            val sw = currentSlotWidth()
                            val destination = if (released) {
                                ((lastDragX + sw / 2f) / sw).toInt().coerceIn(slots.indices)
                            } else {
                                slots.indexOf(currentSelected).coerceAtLeast(0)
                            }
                            if (released && slots.getOrNull(destination) != null) {
                                handledSelection = slots[destination]
                                currentOnSelected(slots[destination])
                            }
                            pillMotion.attachToDestination(destination)
                            pillMotion.settlePlate()
                            pillMotion.releaseAfterTravel()
                        }
                    }
                },
        ) {
            val unselectedTint = colors.label.copy(alpha = if (isDark) 0.88f else 0.84f)
            // Layer 1: frosted vessel with neutral unselected slots and accessibility targets.
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer { translationX = plateDrift() }
                    .then(navigationContainerSurface(Capsule))
                    .then(pressGlow)
                    .padding(PillInset),
            ) {
                Row(Modifier.fillMaxSize()) {
                    slots.forEach { index ->
                        val tab = tabs[index]
                        val selected = index == selectedTab
                        LiquidTabSlot(
                            tab = tab,
                            icon = if (tab.isSearch) tab.unselectedIcon else tab.icon,
                            tint = unselectedTint,
                            fontWeight = FontWeight.Medium,
                            scale = { 1f },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .semantics(mergeDescendants = true) {
                                    this.selected = selected
                                    role = Role.Tab
                                    onClick {
                                        onTabSelected(index)
                                        true
                                    }
                                }
                                .onKeyEvent { event ->
                                    val activates = event.key == Key.Enter ||
                                        event.key == Key.NumPadEnter ||
                                        event.key == Key.Spacebar
                                    if (activates) {
                                        if (event.type == KeyEventType.KeyUp) onTabSelected(index)
                                        true
                                    } else {
                                        false
                                    }
                                }
                                .focusable(),
                        )
                    }
                }
            }

            // Layer 2: invisible frosted accent plane sampled by the lens at native resolution.
            if (pageSource != null && tabsBackdrop != null) {
                val barBlurPx = with(density) { blur.scale(NavigationBackdropBlurDp.dp).toPx() }
                val barTintColor = if (isDark) {
                    lerp(Color(0xFF343438), colors.secondaryBackground, 0.45f)
                } else {
                    lerp(Color(0xFFFAFAFC), colors.secondaryBackground, 0.45f)
                }
                val barTintAlpha = if (isDark) 0.40f else 0.50f
                Row(
                    Modifier
                        .fillMaxSize()
                        .clearAndSetSemantics {}
                        .graphicsLayer {
                            alpha = 0f
                            translationX = plateDrift()
                        }
                        .layerBackdrop(tabsBackdrop)
                        .drawBackdrop(
                            backdrop = pageSource,
                            shape = { Capsule },
                            effects = {
                                padding = maxOf(padding, 28.dp.toPx())
                                backdropBlur(barBlurPx)
                                liquidLens(
                                    refractionHeight = 16.dp.toPx(),
                                    refractionAmount = 15.dp.toPx(),
                                )
                                colorControls(saturation = if (isDark) 1.28f else 1.38f)
                            },
                            onDrawSurface = { drawRect(barTintColor.copy(alpha = barTintAlpha)) },
                        )
                        .then(pressGlow)
                        .padding(PillInset),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    slots.forEach { index ->
                        val tab = tabs[index]
                        LiquidTabSlot(
                            tab = tab,
                            icon = tab.icon,
                            tint = colors.accent,
                            fontWeight = FontWeight.SemiBold,
                            scale = { 1f + 0.08f * pillMotion.pressProgress },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
            }

            // Layer 3: selection indicator — calm inset at rest, elevated refractive lens on interaction.
            if (slotWidth > 0f && bubbleAlpha > 0.001f) {
                val slotWidthDp = with(density) { slotWidth.toDp() }
                val innerWidthDp = with(density) { (slotWidth * slots.size).toDp() }
                val pillHeight = (barHeight - PillInset * 2).coerceAtLeast(1.dp)
                if (pillScene != null) {
                    Box(
                        Modifier
                            .offset(y = PillInset)
                            .graphicsLayer {
                                val travel = pillMotion.location * slotWidth
                                translationX = (if (rtl) barWidthPx - insetPx - slotWidth - travel else insetPx + travel) + plateDrift()
                                alpha = bubbleAlpha
                            }
                            .dropShadow(
                                shape = Capsule,
                                shadow = Shadow(
                                    radius = 10.dp,
                                    color = Color.Black,
                                    alpha = (if (isDark) 0.28f else 0.14f) * pillMotion.pressProgress * bubbleAlpha,
                                    offset = DpOffset(0.dp, 3.dp),
                                ),
                            )
                            .drawBackdrop(
                                backdrop = pillScene,
                                shape = { Capsule },
                                effects = {
                                    val lift = pillMotion.pressProgress
                                    liquidLens(
                                        refractionHeight = 14.dp.toPx() * lift,
                                        refractionAmount = 20.dp.toPx() * lift,
                                        depthEffect = true,
                                        chromaticAberration = 0.42f * lift,
                                    )
                                },
                                layerBlock = {
                                    scaleX = pillMotion.stretchedScaleX()
                                    scaleY = pillMotion.stretchedScaleY()
                                },
                                onDrawSurface = {
                                    val lift = pillMotion.pressProgress
                                    drawRect(
                                        color = if (isDark) Color.White.copy(alpha = 0.115f)
                                        else Color.Black.copy(alpha = 0.08f),
                                        alpha = 1f - lift,
                                    )
                                    drawRect(Color.White.copy(alpha = (if (isDark) 0.05f else 0.12f) * lift))
                                },
                            )
                            .drawWithContent {
                                drawContent()
                                val lift = pillMotion.pressProgress
                                if (lift > 0.01f) {
                                    val outline = Capsule.createOutline(size, layoutDirection, this)
                                    drawOutline(
                                        outline = outline,
                                        brush = liquidLensRim(isDark, lift),
                                        style = Stroke(0.85.dp.toPx()),
                                    )
                                }
                            }
                            .then(if (metalRim) Modifier.liquidMetalRim(Capsule) else Modifier)
                            .height(pillHeight)
                            .width(slotWidthDp),
                    )
                } else {
                    val fallbackPillFill = lerp(colors.secondaryBackground, colors.accent, if (isDark) 0.22f else 0.14f)
                    Box(
                        Modifier
                            .offset(y = PillInset)
                            .width(slotWidthDp)
                            .height(pillHeight)
                            .graphicsLayer {
                                val travel = pillMotion.location * slotWidth
                                translationX = (if (rtl) barWidthPx - insetPx - slotWidth - travel else insetPx + travel) + plateDrift()
                                alpha = bubbleAlpha
                                scaleX = pillMotion.stretchedScaleX()
                                scaleY = pillMotion.stretchedScaleY()
                            }
                            .clip(Capsule)
                            .background(fallbackPillFill, Capsule)
                            .then(if (metalRim) Modifier.liquidMetalRim(Capsule) else Modifier),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Row(
                            Modifier
                                .clearAndSetSemantics {}
                                .requiredWidth(innerWidthDp)
                                .height(pillHeight)
                                .graphicsLayer {
                                    val travel = pillMotion.location * slotWidth
                                    translationX = if (rtl) travel else -travel
                                },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            slots.forEach { index ->
                                val tab = tabs[index]
                                LiquidTabSlot(
                                    tab = tab,
                                    icon = tab.icon,
                                    tint = colors.accent,
                                    fontWeight = FontWeight.SemiBold,
                                    scale = { 1f },
                                    modifier = Modifier.width(slotWidthDp).fillMaxHeight(),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiquidTabSlot(
    tab: TabItem,
    icon: ImageVector,
    tint: Color,
    fontWeight: FontWeight,
    scale: () -> Float,
    modifier: Modifier,
) {
    Column(
        modifier = modifier.graphicsLayer {
            val s = scale()
            scaleX = s
            scaleY = s
        },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        AppIcon(icon = icon, contentDescription = null, size = 23.dp, tint = tint)
        AppText(
            text = tab.label,
            style = AppTheme.typography.caption2.copy(
                fontSize = 11.sp,
                lineHeight = 13.sp,
                fontWeight = fontWeight,
            ),
            color = tint,
            maxLines = 1,
        )
    }
}

/** Metaball waist joining the tab capsule and detached Search circle during press. */
@Composable
private fun LiquidBridge(link: LiquidLink, gap: Dp = BarSpacing) {
    val merging by remember(link) { derivedStateOf { link.merge() > 0.02f } }
    if (!merging) return
    val density = LocalDensity.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val dark = AppTheme.colors.isDark
    val barHeight = LocalGlassLook.current.navigationBarHeight()
    val width = barHeight / 2 + gap + barHeight + 8.dp
    val neck by remember(link, density, width, barHeight, gap, rtl) {
        derivedStateOf {
            with(density) {
                val start = link.bodies[LinkSide.Start] ?: return@derivedStateOf null
                val end = link.bodies[LinkSide.End] ?: return@derivedStateOf null
                val w = width.toPx()
                val h = barHeight.toPx()
                val r = h / 2f
                val s1 = start.scale()
                val o1 = start.offset(link, LinkSide.Start)
                val capX = w - h - gap.toPx() - r + (start.widthPx / 2f - r) * (s1 - 1f)
                val s2 = end.scale()
                val o2 = end.offset(link, LinkSide.End)
                metaballNeck(
                    c1 = Offset((if (rtl) w - capX else capX) + o1.x, r + o1.y),
                    r1 = r * s1,
                    c2 = Offset((if (rtl) r else w - r) + o2.x, r + o2.y),
                    r2 = r * s2,
                    spread = 0.80f * link.merge(),
                    inset = 1.5.dp.toPx(),
                )
            }
        }
    }
    val viewport by remember(link, density, width, barHeight, rtl) {
        derivedStateOf {
            val bounds = neck?.fill?.getBounds()
            val fullWidth = with(density) { width.roundToPx() }
            val height = with(density) { barHeight.roundToPx() }
            val inset = with(density) { (barHeight / 4).roundToPx() }
            val end = fullWidth - height / 2
            val left = if (rtl) fullWidth - end else inset
            val right = if (rtl) fullWidth - inset else end
            if (bounds != null && bounds.left >= left + 1 && bounds.right <= right - 1) {
                IntRect(left, 0, right, height)
            } else IntRect(0, 0, fullWidth, height)
        }
    }
    val rim = remember(dark) { liquidNavigationRim(dark) }
    Box(
        Modifier
            .width(width)
            .height(barHeight)
            .layout { measurable, constraints ->
                val crop = viewport
                val child = measurable.measure(constraints.copy(minWidth = crop.width, maxWidth = crop.width))
                layout(constraints.maxWidth, child.height) { child.place(crop.left, 0) }
            }
            .graphicsLayer {
                val fill = neck?.fill
                val shift = Offset(-viewport.left.toFloat(), 0f)
                clip = true
                shape = GenericShape { _, _ -> if (fill != null) addPath(fill, shift) }
            }
            .then(navigationContainerSurface(RoundedCornerShape(0), edges = false))
            .drawWithContent {
                drawContent()
                val n = neck ?: return@drawWithContent
                translate(left = -viewport.left.toFloat()) {
                    drawPath(n.top, rim, style = Stroke(0.75.dp.toPx()))
                    drawPath(n.bottom, rim, style = Stroke(0.75.dp.toPx()))
                }
            },
    )
}

@Composable
private fun metalFinishSelected(): Boolean =
    LocalGlassLook.current === LiquidLook && LocalLiquidFinish.current == LiquidFinish.Metal

@Composable
private fun navigationContainerSurface(
    shape: RoundedCornerShape,
    interaction: InteractionSource? = null,
    edges: Boolean = true,
): Modifier = Modifier.navigationBarGlass(shape, interaction, edges)

@Composable
private fun fallbackNavigationSelectionSurface(): Modifier {
    val glass = LocalGlassLook.current.navigationSelectionSurface(Modifier, Capsule)
    if (!metalFinishSelected()) return glass
    return Modifier.liquidMetalRim(Capsule).then(glass)
}

@Composable
private fun TabIcon(icon: ImageVector, unselectedIcon: ImageVector, selected: Boolean) {
    AppIcon(
        icon = if (selected) icon else unselectedIcon,
        contentDescription = null,
        size = 24.dp,
        tint = tabTint(selected),
    )
}

@Composable
private fun tabTint(selected: Boolean): Color {
    val tint by animateColorAsState(
        targetValue = if (selected) AppTheme.colors.accent else AppTheme.colors.label,
        animationSpec = if (AppTheme.accessibility.reduceMotion) snap() else tween(LiquidGlassMotion.FeedbackMillis),
        label = "tabSelectionTint",
    )
    return tint
}

@Composable
private fun GlassCircleButton(
    icon: ImageVector,
    unselectedIcon: ImageVector = icon,
    label: String,
    selected: Boolean,
    size: Dp,
    link: LiquidLink? = null,
    highlighted: Boolean = selected,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val reduceMotion = AppTheme.accessibility.reduceMotion
    val pressLift by animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.86f, stiffness = 800f),
        label = "circlePressLift",
    )
    val selectionAlphaState = animateFloatAsState(
        if (highlighted || pressed) 1f else 0f,
        if (reduceMotion) snap() else tween(LiquidGlassMotion.FeedbackMillis),
        label = "circleSelection",
    )
    val selectionAlpha by selectionAlphaState
    val lensShown by remember { derivedStateOf { selectionAlphaState.value > 0f } }
    val isDark = AppTheme.colors.isDark
    val genericInkProtection = if (metalFinishSelected()) false else LocalMetalInkProtection.current
    CompositionLocalProvider(LocalMetalInkProtection provides genericInkProtection) {
        Box(
            modifier = Modifier
                .size(size)
                .liquidPress(grow = 0.08f, reach = 4.dp, link = link, side = LinkSide.End)
                .then(navigationContainerSurface(Capsule, interaction))
                .drawWithContent {
                    drawContent()
                    if (pressLift > 0.01f) {
                        drawCircle(Color.White.copy(alpha = 0.08f * pressLift), blendMode = BlendMode.Plus)
                        val outline = Capsule.createOutline(this.size, layoutDirection, this)
                        drawOutline(outline, liquidLensRim(isDark, pressLift), style = Stroke(0.85.dp.toPx()))
                    }
                }
                .clickable(interactionSource = interaction, indication = null, onClick = onClick)
                .semantics {
                    role = Role.Tab
                    this.selected = selected
                    contentDescription = label
                },
            contentAlignment = Alignment.Center,
        ) {
            if (lensShown) {
                Box(
                    Modifier
                        .matchParentSize()
                        .padding(PillInset)
                        .graphicsLayer { alpha = selectionAlpha * (1f - 0.35f * pressLift) }
                        .then(fallbackNavigationSelectionSurface()),
                )
            }
            TabIcon(icon, unselectedIcon, highlighted)
        }
    }
}

/**
 * Glass capsule shown above (or inline with) the tab bar while something is playing, as the
 * iOS 26 tab bar accessory. Swiping it sideways changes track.
 */
@Composable
internal fun LiquidGlassMiniPlayer(
    state: MiniPlayerState,
    labels: PlaybackLabels,
    onClick: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    modifier: Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val swipe = rememberTrackSwipe()
    // This accessory knows its actual foreground bounds; do not also matte its whole center.
    val genericInkProtection = if (metalFinishSelected()) false else LocalMetalInkProtection.current
    CompositionLocalProvider(LocalMetalInkProtection provides genericInkProtection) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = MinimizedHeight)
            // Where the Now Playing transition starts from and returns to.
            .miniPlayerFrame()
            .liquidPress(grow = 0.015f, reach = 2.dp)
            .liquidGlass(Capsule, interaction)
            .trackSwipe(swipe, onNext, onPrevious)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .trackSwipeActions(labels, onNext, onPrevious)
            .padding(start = MiniArtInset, end = 4.dp, top = MiniArtInset, bottom = MiniArtInset),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f).followTrackSwipe(swipe), verticalAlignment = Alignment.CenterVertically) {
            // The cover fills the leading end of the capsule, its rounded side concentric with it.
            Box(
                Modifier
                    .size(MinimizedHeight - MiniArtInset * 2)
                    .clip(RoundedCornerShape(topStartPercent = 50, bottomStartPercent = 50, topEndPercent = 20, bottomEndPercent = 20))
                    .miniPlayerCover(),
            ) {
                LiquidGlassAlbumArt(state.artwork, cornerRadius = 0.dp, modifier = Modifier.fillMaxSize())
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                @Composable fun metadata() {
                    AppText(state.title, AppTheme.typography.subheadline.copy(fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.miniPlayerTitleMotion(), maxLines = 1)
                    AppText(state.subtitle, AppTheme.typography.footnote, color = AppTheme.colors.secondaryLabel, maxLines = 1)
                }
                metadata()
                Spacer(Modifier.height(3.dp))
                MiniPlayerProgress(state.progress)
            }
        }
        LiquidGlassIconButton(
            icon = if (state.isPlaying) AppIcons.Pause else AppIcons.Play,
            contentDescription = if (state.isPlaying) labels.pause else labels.play,
            onClick = onPlayPause,
            selected = false,
            modifier = Modifier,
            hitSize = 48.dp,
        )
        LiquidGlassIconButton(AppIcons.Next, labels.next, onNext, selected = false, modifier = Modifier, hitSize = 48.dp)
    }
    }
}

/** Icon button: at least 48×48 dp for touch, with feedback confined to the visual layer. */
@Composable
internal fun LiquidGlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    selected: Boolean,
    modifier: Modifier,
    iconSize: Dp = 24.dp,
    hitSize: Dp = 48.dp,
    filled: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val content = LocalContentColor.current
    val reduceMotion = AppTheme.accessibility.reduceMotion
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) 0.92f else 1f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 1f, stiffness = 700f),
        label = "iconButtonPress",
    )
    // A selected filled button is a solid circle in the accent (the artwork tint in the player).
    val solid = filled && selected
    val background by animateColorAsState(
        targetValue = when {
            solid -> AppTheme.colors.accent.copy(alpha = if (pressed) 0.8f else 1f)
            filled -> content.copy(alpha = if (pressed) 0.24f else 0.14f)
            pressed -> content.copy(alpha = 0.1f)
            else -> Color.Transparent
        },
        animationSpec = if (reduceMotion) snap() else tween(LiquidGlassMotion.FeedbackMillis),
        label = "iconButtonBackground",
    )
    val tint by animateColorAsState(
        targetValue = when {
            solid -> AppTheme.colors.background
            selected -> AppTheme.colors.accent
            else -> content
        },
        animationSpec = if (reduceMotion) snap() else tween(LiquidGlassMotion.FeedbackMillis),
        label = "iconButtonTint",
    )
    // Only the visual layer scales: the touch and accessibility target stays at hitSize.
    Box(
        modifier = modifier
            .size(maxOf(48.dp, hitSize))
            .liquidFocusIndicator(interaction, CircleShape)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (filled) Modifier.padding(6.dp) else Modifier)
                .graphicsLayer { scaleX = scale; scaleY = scale }
                .let {
                    when {
                        filled -> LocalGlassLook.current.controlSurface(it, CircleShape, background, prominent = solid)
                        background.alpha > 0f -> it.clip(CircleShape).background(background)
                        else -> it
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            AppIcon(
                icon = icon,
                contentDescription = contentDescription,
                modifier = Modifier,
                size = if (filled) iconSize * 0.75f else iconSize,
                tint = tint,
            )
        }
    }
}
