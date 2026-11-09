package dev.cmdrchara.songlass.theme.liquidglass

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.cmdrchara.songlass.designsystem.SettingsContentFrame
import dev.cmdrchara.songlass.designsystem.SettingsValueText
import dev.cmdrchara.songlass.designsystem.foundation.AppIcon
import dev.cmdrchara.songlass.designsystem.foundation.AppText
import dev.cmdrchara.songlass.designsystem.icons.AppIcons
import dev.cmdrchara.songlass.designsystem.theme.AppTheme
import dev.cmdrchara.songlass.designsystem.theme.LocalAppColors

/** Grouped content: grey canvas and white cells in light mode, black and raised grey in dark mode. */
@Composable
internal fun LiquidSettingsPage(content: @Composable () -> Unit) {
    val base = AppTheme.colors
    val colors = remember(base) { base.copy(
        background = if (base.isDark) base.background else base.secondaryBackground,
        secondaryBackground = if (base.isDark) base.secondaryBackground else base.background,
    ) }
    CompositionLocalProvider(LocalAppColors provides colors) {
        Box(Modifier.fillMaxSize().background(colors.background)) { SettingsContentFrame(content) }
    }
}

@Composable
internal fun LiquidSettingsPageTitle(title: String, backLabel: String, onBack: () -> Unit, modifier: Modifier) {
    val colors = AppTheme.colors
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val interaction = remember { MutableInteractionSource() }
    val pressed = liquidSettingsPressedColor(interaction)
    Box(modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 20.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
        AppText(title, AppTheme.typography.headline, modifier = Modifier.padding(horizontal = 60.dp).semantics { heading() },
            color = colors.label, textAlign = TextAlign.Center)
        Box(Modifier.align(Alignment.CenterStart).size(48.dp).clip(CircleShape)
            .background(colors.secondaryBackground).background(pressed)
            .border(.5.dp, colors.separator.copy(alpha = .35f), CircleShape)
            .liquidFocusIndicator(interaction, CircleShape)
            .clickable(interaction, indication = null, role = Role.Button, onClick = onBack), contentAlignment = Alignment.Center) {
            AppIcon(AppIcons.ChevronLeft, backLabel, tint = colors.label, size = 22.dp,
                modifier = Modifier.graphicsLayer { scaleX = if (rtl) -1f else 1f })
        }
    }
}

/**
 * iOS grouped header: an uppercase footnote in the secondary label, aligned with the leading edge
 * of the inset group below it. Settings forms use this instead of the playlist-form heading.
 */
@Composable
internal fun LiquidSettingsSectionTitle(title: String) {
    AppText(
        text = title.uppercase(),
        style = AppTheme.typography.footnote.copy(letterSpacing = 0.6.sp),
        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 32.dp, bottom = 8.dp)
            .semantics { heading() },
        color = AppTheme.colors.secondaryLabel,
    )
}

/** Light and dark variants of the iOS system colors used by the category badges. */
private fun systemColor(isDark: Boolean, light: Long, dark: Long): Color = Color(if (isDark) dark else light)

/** Badge keeps its Liquid rounded square; only the palette moves to the iOS system colors. */
@Composable
internal fun LiquidSettingsCategoryIcon(icon: ImageVector, modifier: Modifier) {
    val dark = AppTheme.colors.isDark
    val tint = when (icon) {
        AppIcons.Home -> systemColor(dark, 0xFFFF9500, 0xFFFF9F0A) // orange
        AppIcons.Equalizer -> systemColor(dark, 0xFF34C759, 0xFF30D158) // green
        AppIcons.Library -> systemColor(dark, 0xFFFF3B30, 0xFFFF453A) // red
        AppIcons.Lyrics -> systemColor(dark, 0xFFAF52DE, 0xFFBF5AF2) // purple
        AppIcons.Person -> systemColor(dark, 0xFF007AFF, 0xFF0A84FF) // blue
        AppIcons.ImportFile -> systemColor(dark, 0xFF30B0C7, 0xFF40C8E0) // teal
        AppIcons.InfoCircle -> Color(0xFF8E8E93) // grey
        else -> AppTheme.colors.accent
    }
    Box(modifier.size(28.dp).clip(RoundedCornerShape(6.dp)).background(tint), contentAlignment = Alignment.Center) {
        AppIcon(icon, null, size = 19.dp, tint = Color.White)
    }
}

/** Mask the final separator at the rounded group edge, with no extra optical layer. */
@Composable
internal fun LiquidSettingsPageGroup(modifier: Modifier, content: @Composable () -> Unit) {
    val surface = AppTheme.colors.secondaryBackground
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(surface).drawWithContent {
        drawContent()
        val edge = 1.dp.toPx()
        drawRect(surface, Offset(0f, size.height - edge), Size(size.width, edge))
    }) { content() }
}

/** Compact destinations reflow their current value when the real label/value pair cannot fit. */
@Composable
internal fun LiquidSettingsDestination(title: String, summary: String, icon: ImageVector, summaryIsValue: Boolean, onClick: () -> Unit) {
    val colors = AppTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    // Title-only rows stay a 48 dp target; a subtitle or description keeps the taller two-line cell.
    val rowHeight = if (summary.isBlank()) 48.dp else 56.dp
    Row(Modifier.fillMaxWidth().heightIn(min = rowHeight)
        .background(if (pressed) colors.fill else Color.Transparent)
        .liquidFocusIndicator(interaction)
        .clickable(interaction, indication = null, role = Role.Button, onClick = onClick)
        .padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        LiquidSettingsCategoryIcon(icon, Modifier)
        Spacer(Modifier.width(12.dp))
        Row(Modifier.weight(1f).heightIn(min = rowHeight).drawBehind {
            val stroke = .5.dp.toPx()
            drawLine(colors.separator.copy(alpha = .6f), Offset(0f, size.height - stroke / 2), Offset(size.width, size.height - stroke / 2), stroke)
        }.padding(end = 16.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (summaryIsValue) {
                SettingsValueText(title, summary, AppTheme.typography.body,
                    AppTheme.typography.subheadline, Modifier.weight(1f), titleColor = colors.label,
                    valueColor = colors.secondaryLabel, stackedValueStyle = AppTheme.typography.subheadline)
            } else {
                // A description is supporting copy, not a right-aligned value: it sits under the title
                // with the same subtitle voice as the other list rows and wraps to two lines at most.
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    AppText(title, AppTheme.typography.body, color = colors.label)
                    if (summary.isNotBlank()) {
                        AppText(summary, AppTheme.typography.subheadline, color = colors.secondaryLabel, maxLines = 2)
                    }
                }
            }
            AppIcon(AppIcons.ChevronRight, null, size = 13.dp, tint = colors.tertiaryLabel,
                modifier = Modifier.graphicsLayer { scaleX = if (rtl) -1f else 1f })
        }
    }
}

@Composable
internal fun LiquidSettingsSearchResult(title: String, path: String, value: String?, onClick: () -> Unit, modifier: Modifier) {
    val colors = AppTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    LiquidSettingsPageGroup(modifier) {
        Row(Modifier.fillMaxWidth().heightIn(min = 64.dp)
            .background(if (pressed) colors.fill else Color.Transparent)
            .liquidFocusIndicator(interaction)
            .semantics(mergeDescendants = true) { }
            .clickable(interaction, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                AppText(title, AppTheme.typography.body, color = colors.label)
                AppText(path, AppTheme.typography.footnote, color = colors.secondaryLabel)
                value?.let { AppText(it, AppTheme.typography.subheadline, color = colors.accent) }
            }
            AppIcon(AppIcons.ChevronRight, null, size = 13.dp, tint = colors.tertiaryLabel,
                modifier = Modifier.graphicsLayer { scaleX = if (rtl) -1f else 1f })
        }
    }
}

/** The other looks keep their existing subtitle rows, shapes, padding and indication. */
@Composable
fun StandardSettingsDestination(title: String, summary: String, icon: ImageVector, onClick: () -> Unit) {
    val look = LocalGlassLook.current
    look.ListRow(title, summary, { look.SettingsCategoryIcon(icon, Modifier) },
        { AppIcon(AppIcons.ChevronRight, null, size = 16.dp, tint = AppTheme.colors.tertiaryLabel) }, false, onClick, Modifier)
}

/** One grouped preview surface with a radio beneath each illustration, rather than outlined tiles. */
@Composable
internal fun LiquidSettingsPreviewChoice(title: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier, preview: @Composable () -> Unit) {
    val colors = AppTheme.colors
    val interaction = remember { MutableInteractionSource() }
    Column(modifier.semantics(mergeDescendants = true) { }
        .liquidFocusIndicator(interaction, RoundedCornerShape(12.dp))
        .selectable(selected, interaction, LocalGlassLook.current.pressIndication(), role = Role.RadioButton, onClick = onClick)
        .padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.width(54.dp), contentAlignment = Alignment.Center) { preview() }
        Box(Modifier.fillMaxWidth().heightIn(min = 36.dp), contentAlignment = Alignment.Center) {
            AppText(title, AppTheme.typography.footnote, color = colors.label, textAlign = TextAlign.Center)
        }
        Box(Modifier.size(20.dp).clip(CircleShape)
            .background(if (selected) colors.accent else Color.Transparent)
            .border(if (selected) 0.dp else 1.dp, if (selected) Color.Transparent else colors.separator, CircleShape), contentAlignment = Alignment.Center) {
            if (selected) AppIcon(AppIcons.Checkmark, null, size = 13.dp, tint = if (colors.isDark) Color.Black else Color.White)
        }
    }
}
