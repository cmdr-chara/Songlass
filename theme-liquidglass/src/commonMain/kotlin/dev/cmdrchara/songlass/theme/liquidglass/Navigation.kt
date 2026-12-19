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
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop

private val Capsule = RoundedCornerShape(percent = 50)
private val BarHorizontalMargin = 16.dp
private val BarSpacing = 8.dp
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
    // Accent ink recorded on the same backdrop plane, read by the selection pill's backdrop.
    // Invisible by alpha, visible through the pill lens.
    val accentBackdrop = if (glassBackdrop != null) rememberLayerBackdrop() else null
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
            LocalAccentBackdrop provides accentBackdrop,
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
                    GlassCircleButton(current.icon, current.label, selected = true, size = MinimizedHeight, onClick = onExpand)
                    Box(Modifier.weight(1f)) { accessory?.invoke() }
                    if (searchIndex >= 0 && searchIndex != selectedTab) {
                        GlassCircleButton(AppIcons.Search, tabs[searchIndex].label, selected = false, size = MinimizedHeight) {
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

/** iOS 26 tab capsule: glass vessel with a travelling lens pill behind the selected icon. */
@Composable
internal fun LiquidNavigationBar(tabs: List<TabItem>, selectedTab: Int, onTabSelected: (Int) -> Unit, modifier: Modifier) {
    val searchInBar = LocalSearchInNavigationBar.current
    val searchIndex = tabs.indexOfFirst { it.isSearch }
    val separateSearch = searchIndex >= 0 && !searchInBar
    val barHeight = LocalGlassLook.current.navigationBarHeight()
    val link = remember { LiquidLink() }
    // One preview owner for the pill and separate Search, on every rendering backend.
    val tabTouching = remember { mutableStateOf(false) }
    // Capsule and pill are two drawBackdrop surfaces over the same recorded page, so the
    // pill lens refracts the page directly. The accent ink behind it is recorded into the
    // pill's own backdrop, never into the page plane.
    val preferredWidth = with(LocalDensity.current) { maxOf(212.dp, 152.dp + 58.sp.toDp()) }
    // Travel container spans one slot; the lens pill inside hugs the icon with
    // the label below it. Pill motion lives in slot space (Search excluded when
    // separate), not raw tab indices.
    val pillMotion = rememberTabPillMotion(tabs, selectedTab, includeSearch = searchInBar,
        reduceMotion = AppTheme.accessibility.reduceMotion)
    Box(
        modifier.fillMaxWidth().wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = preferredWidth).fillMaxWidth(),
        contentAlignment = Alignment.CenterEnd,
    ) {
        if (separateSearch) LiquidBridge(link)
        Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(BarSpacing), verticalAlignment = Alignment.CenterVertically) {
            TabPill(tabs, selectedTab, onTabSelected, Modifier.weight(1f), link,
                includeSearch = searchInBar, touchingState = tabTouching, pillMotion = pillMotion)
            if (separateSearch) {
                val search = tabs[searchIndex]
                GlassCircleButton(search.icon, search.label, selected = selectedTab == searchIndex,
                    size = barHeight, link = link,
                    highlighted = selectedTab == searchIndex && !tabTouching.value) {
                    onTabSelected(searchIndex)
                }
            }
        }
    }
}

/**
 * The tab capsule. The selection pill slides between tabs; it can be
 * grabbed and dragged along the bar, and selects the tab it is dropped on.
 * Taps still select directly.
 */
@Composable
private fun TabPill(tabs: List<TabItem>, selectedTab: Int, onTabSelected: (Int) -> Unit, modifier: Modifier, link: LiquidLink? = null, includeSearch: Boolean = false, touchingState: MutableState<Boolean>, pillMotion: DockPillMotion) {
    val slots = remember(tabs, includeSearch) { if (includeSearch) tabs.indices.toList() else tabs.indices.filterNot { tabs[it].isSearch } }
    val barHeight = LocalGlassLook.current.navigationBarHeight()
    val selectedSlot = slots.indexOf(selectedTab)
    val settledSlot = selectedSlot.coerceAtLeast(0)
    val reduceMotion = AppTheme.accessibility.reduceMotion
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    var slotWidth by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    var touching by touchingState
    DisposableEffect(touchingState) {
        onDispose { touchingState.value = false }
    }
    val gestureVersion = remember { intArrayOf(0) }
    // 0 at rest, 1 while the bubble is held and lifted off the bar.
    val lift = remember { Animatable(0f) }
    val currentSelected by rememberUpdatedState(selectedTab)
    val currentOnSelected by rememberUpdatedState(onTabSelected)
    var handledSelection by remember { mutableStateOf(selectedTab) }

    // A selection coming from outside the bar (deep link, restoration, back stack)
    // travels the same spring; tapping the current tab still reaches the callback.
    // Guarded so the bar does not inflate the pill on first composition.
    LaunchedEffect(selectedSlot, selectedTab) {
        if (selectedTab == handledSelection) return@LaunchedEffect
        handledSelection = selectedTab
        if (slots.getOrNull(settledSlot) != selectedTab) return@LaunchedEffect
        pillMotion.press()
        pillMotion.moveTo(settledSlot)
        pillMotion.releaseAfterTravel()
        if (reduceMotion) lift.snapTo(0f)
    }

    fun pillLocation(): Float = pillMotion.location

    fun slotAt(x: Float): Int = if (slotWidth <= 0f) 0 else ((x + slotWidth / 2f) / slotWidth).toInt().coerceIn(slots.indices)

    // Search owns the separate circle, so hide this lens while that destination is selected.
    val bubbleAlphaState = animateFloatAsState(
        targetValue = if (selectedSlot >= 0 || touching || dragging) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else tween(LiquidGlassMotion.FeedbackMillis),
        label = "tabBubbleAlpha",
    )
    val bubbleAlpha by bubbleAlphaState
    val shownSlot by remember(slots, settledSlot) {
        derivedStateOf { if (dragging || touching) slotAt(pillLocation()) else settledSlot }
    }
    val inset = 6.dp
    // Accent glyph copy for the pill lens: the travelling lens refracts the
    // selected icon's accent tint through the same filtered page.
    val glassLens = LocalGlassLook.current.navigationPillUsesGlass()
    val accentBackdrop = if (glassLens) LocalAccentBackdrop.current else null
    val genericInkProtection = if (metalFinishSelected()) false else LocalMetalInkProtection.current
    CompositionLocalProvider(LocalMetalInkProtection provides genericInkProtection) {
        Box(
            modifier = modifier
                .height(barHeight)
                .liquidPress(grow = 0.015f, reach = 2.dp, link = link, side = LinkSide.Start)
                .pointerInput(slots, reduceMotion, rtl) {
                val insetPx = inset.toPx()
                    fun dragTargetAt(x: Float): Float {
                        val logicalX = if (rtl) size.width - x else x
                        return (logicalX - insetPx - slotWidth / 2f).coerceIn(0f, slotWidth * (slots.size - 1))
                    }
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        val version = ++gestureVersion[0]
                        touching = true
                        var dragged = false
                        var released = false
                        var lastDragX = dragTargetAt(down.position.x)
                        // Preview the touched destination immediately, without navigating until release.
                        // With the shared follower the preview is a retarget, never a restart.
                        val previewTarget = slotAt(lastDragX)
                        val preview = scope.launch {
                            pillMotion.moveTo(previewTarget, keepVelocity = true)
                        }
                        pillMotion.press()
                        if (!reduceMotion) scope.launch { lift.animateTo(1f, spring(dampingRatio = 0.86f, stiffness = 740f)) }
                        try {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    released = true
                                    if (dragged) {
                                        lastDragX = dragTargetAt(change.position.x)
                                        change.consume()
                                    }
                                    break
                                }
                                if (!dragged && abs(change.position.x - down.position.x) > viewConfiguration.touchSlop) {
                                    preview.cancel()
                                    dragged = true
                                    dragging = true
                                }
                                if (dragged) {
                                    change.consume()
                                    lastDragX = dragTargetAt(change.position.x)
                                    // Continuous pursuit: destination follows the finger
                                    // slot by slot without restart.
                                    pillMotion.dragTo(lastDragX / slotWidth.coerceAtLeast(1f))
                                }
                            }
                        } finally {
                            preview.cancel()
                            touching = false
                            dragging = false
                            // A cancelled pointer restores the committed tab, never a preview.
                            // Taps activate through the slot's selectable; a drag commits the
                            // slot under the finger on release.
                            val destination = if (released && dragged) slotAt(lastDragX) else slots.indexOf(currentSelected).coerceAtLeast(0)
                            if (released && dragged && slots.getOrNull(destination) != null) {
                                currentOnSelected(slots[destination])
                            }
                            scope.launch {
                                try {
                                    pillMotion.attachToDestination(destination)
                                    pillMotion.releaseAfterTravel()
                                } finally {
                                    // Position animation may be superseded by a newer selection.
                                    // Shape relaxation must still complete, unless a new gesture owns it.
                                    scope.launch {
                                        if (gestureVersion[0] == version) lift.animateTo(0f, if (reduceMotion) snap() else spring(dampingRatio = 0.86f, stiffness = 560f))
                                    }
                                }
                            }
                        }
                    }
                },
        ) {
            // Separate siblings: the bar never clips or filters the lens that lifts above it.
            Box(Modifier.matchParentSize().then(navigationContainerSurface(Capsule)))
            Box(Modifier.fillMaxSize().padding(inset).onSizeChanged {
                slotWidth = it.width / slots.size.coerceAtLeast(1).toFloat()
            }) {
                // Travel container spans one slot; the lens pill inside is centred
                // on the icon, and the label row sits clear below it. Pill is the
                // icon disc: top part of the slot, not the full height.
                Box(
                    Modifier
                        .offset { IntOffset((pillLocation() * slotWidth).roundToInt(), 0) }
                        .width(with(density) { slotWidth.toDp() })
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Box(
                        Modifier
                            .padding(top = 6.dp)
                            .width(
                                with(density) {
                                    (slotWidth - 8.dp.toPx()).coerceIn(1f, 52.dp.toPx()).toDp()
                                },
                            )
                            .height(36.dp)
                            .graphicsLayer {
                                val pressX = if (reduceMotion) 1f else pillMotion.pressedScaleX()
                                val pressY = if (reduceMotion) 1f else pillMotion.pressedScaleY()
                                val speed = if (reduceMotion || slotWidth <= 0f) 0f
                                    else (pillMotion.velocity / (slotWidth * 18f)).coerceIn(-0.09f, 0.09f)
                                val stretch = abs(speed)
                                val l = if (reduceMotion) 0f else lift.value.coerceIn(0f, 1f)
                                alpha = bubbleAlpha
                                scaleX = (1f + 0.03f * l) * pressX + stretch
                                scaleY = (1f + 0.06f * l) * pressY - stretch * 0.4f
                            }
                            .then(if (bubbleAlpha > 0f) fallbackNavigationSelectionSurface() else Modifier),
                    )
                }
            // Invisible accent-ink copy recorded for the pill lens to refract.
            if (accentBackdrop != null) {
                CompositionLocalProvider(LocalAccentRecording provides true) {
                    Row(
                        Modifier.fillMaxSize().clearAndSetSemantics {}
                            .graphicsLayer { alpha = 0f }
                            .layerBackdrop(accentBackdrop),
                    ) {
                        slots.forEach { index ->
                            val tab = tabs[index]
                            // Icon row: centred in the top half so it sits inside the lens disc.
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    Modifier.height(48.dp).fillMaxWidth(),
                                    contentAlignment = Alignment.TopCenter,
                                ) {
                                    AppIcon(
                                        icon = tab.icon,
                                        contentDescription = null,
                                        size = 24.dp,
                                        tint = if (index == selectedTab) AppTheme.colors.accent else AppTheme.colors.label,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxSize()) {
                slots.forEachIndexed { slot, index ->
                    val tab = tabs[index]
                    val selected = index == selectedTab
                    val accentWeight = when {
                        // The bubble drags the tint with itself: accent follows the pill cross
                        // between the previous and next slots, not the committed selection.
                        dragging || touching -> slotAt(pillLocation()).let { current ->
                            if (slot == current) 1f else 0f
                        }
                        else -> if (selected) 1f else 0f
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .graphicsLayer {
                                val magnification = if (slot == shownSlot && !reduceMotion) {
                                    1f + 0.035f * lift.value.coerceIn(0f, 1f)
                                } else 1f
                                scaleX = magnification
                                scaleY = magnification
                            }
                            .selectable(selected, interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Tab) { onTabSelected(index) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        // Icon floats in the lens zone; the label pins to the capsule floor
                        // so it never slides under the pill.
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Box(
                            Modifier.height(44.dp).fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            AppIcon(
                                icon = tab.icon,
                                contentDescription = null,
                                size = 24.dp,
                                tint = if (accentWeight >= 0.5f)
                                    androidx.compose.ui.graphics.lerp(AppTheme.colors.label, AppTheme.colors.accent, accentWeight)
                                else AppTheme.colors.label,
                            )
                        }
                        AppText(
                            text = tab.label,
                            style = AppTheme.typography.caption2.copy(
                                fontSize = 11.sp, lineHeight = 14.sp,
                                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal),
                            color = if (selected) AppTheme.colors.accent else AppTheme.colors.label,
                            maxLines = 1,
                        )
                        Spacer(Modifier.height(4.dp))
                    }
                }
            }
        }
            }
    }
}

/**
 * Glass bridge that joins the end of the tab pill and the search circle while they merge, like
 * neighbouring shapes in a Liquid Glass container. It sits beneath them and fills only the space
 * in between with the bare material (no rim light or lens), continuing their rims along the waist.
 */
@Composable
private fun LiquidBridge(link: LiquidLink) {
    val merging by remember(link) { derivedStateOf { link.merge() > 0.02f } }
    if (!merging) return
    val density = LocalDensity.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val dark = AppTheme.colors.isDark
    val barHeight = LocalGlassLook.current.navigationBarHeight()
    val width = barHeight / 2 + BarSpacing + barHeight + 8.dp
    val neck by remember(link, density, width, barHeight, rtl) {
        derivedStateOf {
            with(density) {
                val start = link.bodies[LinkSide.Start] ?: return@derivedStateOf null
                val end = link.bodies[LinkSide.End] ?: return@derivedStateOf null
                val w = width.toPx()
                val h = barHeight.toPx()
                val r = h / 2f
                // The pill scales around its own centre, which moves its end cap outwards.
                val s1 = start.scale()
                val o1 = start.offset(link, LinkSide.Start)
                val capX = w - h - BarSpacing.toPx() - r + (start.widthPx / 2f - r) * (s1 - 1f)
                val s2 = end.scale()
                val o2 = end.offset(link, LinkSide.End)
                // Mirror the resting/scaled geometry; body offsets are already physical.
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
    // Keep a fixed capture around the gap: changing its size/position with the path would
    // invalidate the retained blur on every move, even over a stationary page. The slot
    // and vertical gradient stay unchanged; the backdrop still samples its normal blur margins.
    val viewport by remember(link, density, width, barHeight, rtl) {
        derivedStateOf {
            val bounds = neck?.fill?.getBounds()
            val fullWidth = with(density) { width.roundToPx() }
            val height = with(density) { barHeight.roundToPx() }
            val inset = with(density) { (barHeight / 4).roundToPx() }
            val end = fullWidth - height / 2
            val left = if (rtl) fullWidth - end else inset
            val right = if (rtl) fullWidth - inset else end
            // Keep an AA pixel of padding. Unusual geometry always gets the complete slot.
            if (bounds != null && bounds.left >= left + 1 && bounds.right <= right - 1) {
                IntRect(left, 0, right, height)
            } else IntRect(0, 0, fullWidth, height)
        }
    }
    // Use the capsule's lighting across the complete slot. A separate white fill
    // would brighten only the waist and reveal the join over colourful content.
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
                    // Continue the rim of the two shapes along the waist.
                    drawPath(n.top, rim, style = Stroke(1.dp.toPx()))
                    drawPath(n.bottom, rim, style = Stroke(1.dp.toPx()))
                }
            },
    )
}

/**
 * Icon and label of one tab. Its own scope: the tint animation after the bubble crosses a slot
 * recomposes only this item, never the capsule with its glass modifiers.
 */
@Composable
private fun TabLabel(
    tab: TabItem,
    drawLabel: Boolean = true,
    accentWeight: Float? = null,
    highlighted: () -> Boolean,
) {
    val selected = highlighted()
    // accentWeight 0..1 blends accent over the neutral tint on the narrow slots the
    // traveling bubble is between: the tint follows the bubble continuously.
    val tint = when {
        accentWeight != null -> androidx.compose.ui.graphics.lerp(AppTheme.colors.label, AppTheme.colors.accent, accentWeight)
        else -> if (selected) AppTheme.colors.accent else AppTheme.colors.label
    }
    @Composable fun ink() {
        AppIcon(tab.icon, contentDescription = null, size = 24.dp, tint = tint)
        if (drawLabel) AppText(
            text = tab.label,
            style = AppTheme.typography.caption2.copy(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal),
            color = tint,
            maxLines = 1,
        )
    }
    ink()
}

@Composable
private fun metalFinishSelected(): Boolean =
    LocalGlassLook.current === LiquidLook && LocalLiquidFinish.current == LiquidFinish.Metal

/** Original Glass surface; Metal adds only its transparent rim. */
@Composable
private fun navigationContainerSurface(
    shape: RoundedCornerShape,
    interaction: InteractionSource? = null,
    edges: Boolean = true,
): Modifier = Modifier.navigationBarGlass(shape,interaction,edges)

/** Platforms without the unified shader use the same active-ring treatment. */
@Composable
private fun fallbackNavigationSelectionSurface(): Modifier {
    val glass = LocalGlassLook.current.navigationSelectionSurface(Modifier, Capsule)
    if (!metalFinishSelected()) return glass
    // Metal: animated rim over the glass lens, with ink protection between
    // the lens surface and the glyph above it.
    return Modifier.liquidMetalRim(Capsule).then(glass).metalInkGuard(Capsule)
}

/** The search icon, in its own scope for the same reason as [TabLabel]. */
@Composable
private fun TabIcon(icon: ImageVector, selected: Boolean) {
    AppIcon(icon, contentDescription = null, size = 26.dp, tint = tabTint(selected))
}

/** Selected tabs use the accent; others the label colour, full strength for legibility on glass. */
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
private fun GlassCircleButton(icon: ImageVector, label: String, selected: Boolean, size: Dp, link: LiquidLink? = null, highlighted: Boolean = selected, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val selectionAlphaState = animateFloatAsState(
        if (highlighted) 1f else 0f,
        if (AppTheme.accessibility.reduceMotion) snap() else tween(LiquidGlassMotion.FeedbackMillis),
        label = "circleSelection",
    )
    val selectionAlpha by selectionAlphaState
    // A fully transparent lens still costs a glass pass every frame the circle moves.
    val lensShown by remember { derivedStateOf { selectionAlphaState.value > 0f } }
    val genericInkProtection = if (metalFinishSelected()) false else LocalMetalInkProtection.current
    CompositionLocalProvider(LocalMetalInkProtection provides genericInkProtection) {
        Box(
            modifier = Modifier
                .size(size)
                .liquidPress(grow = 0.05f, reach = 3.dp, link = link, side = LinkSide.End)
                .then(navigationContainerSurface(Capsule, interaction))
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
                    Modifier.matchParentSize().padding(4.dp).graphicsLayer { alpha = selectionAlpha }
                        .then(fallbackNavigationSelectionSurface()),
                )
            }
            TabIcon(icon, highlighted)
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
