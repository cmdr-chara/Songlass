package dev.cmdrchara.songlass.theme.materialglass

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.cmdrchara.songlass.designsystem.TabItem
import dev.cmdrchara.songlass.designsystem.foundation.AppIcon
import dev.cmdrchara.songlass.designsystem.foundation.AppText
import dev.cmdrchara.songlass.designsystem.theme.AppTheme
import dev.cmdrchara.songlass.theme.liquidglass.LocalGlassLook

/** M3 Expressive anatomy in Songlass's floating glass enclosure, not a full-cell glass lens. */
@Composable
internal fun MaterialNavigationBar(tabs: List<TabItem>, selectedTab: Int, onTabSelected: (Int) -> Unit, modifier: Modifier) {
    if (tabs.isEmpty()) return
    val look = LocalGlassLook.current
    val preferredWidth = with(LocalDensity.current) { maxOf(304.dp, 196.dp + 108.sp.toDp()) }
    val shape = RoundedCornerShape(28.dp)
    Box(modifier.fillMaxWidth().wrapContentWidth(Alignment.CenterHorizontally)
        .widthIn(max = preferredWidth).fillMaxWidth().height(look.navigationBarHeight())) {
        // One stable optical panel. Indicators are ordinary tonal fills, with no extra blur.
        Box(look.navigationBarSurface(Modifier.matchParentSize(), shape, null, edges = true))
        Row(Modifier.fillMaxSize().padding(horizontal = 8.dp).selectableGroup(),
            verticalAlignment = Alignment.CenterVertically) {
            tabs.forEachIndexed { index, tab ->
                MaterialNavigationItem(tab, index == selectedTab, { onTabSelected(index) }, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MaterialNavigationItem(tab: TabItem, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val palette = currentPalette()
    val reduced = AppTheme.accessibility.reduceMotion
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val activation = animateFloatAsState(if (selected) 1f else 0f,
        if (reduced) snap() else spring(dampingRatio = 0.85f, stiffness = 650f), label = "materialNavActivation")
    val press = animateFloatAsState(if (pressed && !reduced) 0.94f else 1f,
        if (reduced) snap() else spring(dampingRatio = 0.8f, stiffness = 750f), label = "materialNavPress")
    val iconTint by animateColorAsState(if (selected) palette.onSecondaryContainer else palette.secondaryLabel,
        if (reduced) snap() else tween(150), label = "materialNavIcon")
    val labelTint by animateColorAsState(if (selected) palette.secondary else palette.secondaryLabel,
        if (reduced) snap() else tween(150), label = "materialNavLabel")
    Column(modifier.fillMaxHeight().clip(RoundedCornerShape(20.dp))
        .selectable(selected, interactionSource = interaction, indication = MaterialRipple, role = Role.Tab, onClick = onClick)
        .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)) {
        Box(Modifier.size(width = 56.dp, height = 32.dp).graphicsLayer {
            scaleX = press.value
            scaleY = press.value
        }, contentAlignment = Alignment.Center) {
            Box(Modifier.matchParentSize().graphicsLayer {
                alpha = activation.value.coerceIn(0f, 1f)
                scaleX = 0.65f + 0.35f * activation.value
            }.background(palette.secondaryContainer, CircleShape))
            Box(Modifier.matchParentSize(),
                contentAlignment = Alignment.Center) {
                AppIcon(tab.icon, contentDescription = null, size = 24.dp, tint = iconTint)
            }
        }
        // A fixed weight preserves the label's width when the selected destination changes.
        AppText(tab.label, AppTheme.typography.caption1.copy(fontSize = 12.sp,
            lineHeight = 16.sp, fontWeight = FontWeight.Medium), color = labelTint, maxLines = 1)
    }
}
