package dev.cmdrchara.songlass.theme.miuix

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.LayoutDirection
import dev.cmdrchara.songlass.designsystem.SettingsValueText
import dev.cmdrchara.songlass.designsystem.foundation.AppIcon
import dev.cmdrchara.songlass.designsystem.foundation.AppText
import dev.cmdrchara.songlass.designsystem.icons.AppIcons
import dev.cmdrchara.songlass.designsystem.theme.AppTheme
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.RadioButton

@Composable
internal fun MiuixSettingsSectionTitle(title: String) {
    val root = LocalMiuixSettingsRoot.current
    val typography = AppTheme.typography
    val colors = AppTheme.colors
    // Root cards sit 12 dp inside the page edge with the same 16 dp cell inset, so 28 dp keeps the
    // visible heading on the category-icon rail; subpages already offset their groups by 16 dp.
    AppText(title, typography.footnote, color = colors.secondaryLabel,
        modifier = Modifier.padding(start = if (root) 28.dp else 32.dp, end = 32.dp, top = 24.dp, bottom = 8.dp)
            .semantics { heading() })
}

@Composable
internal fun MiuixSettingsDestinationGroup(modifier: Modifier, content: @Composable () -> Unit) {
    val root = LocalMiuixSettingsRoot.current
    val colors = AppTheme.colors
    val surface = if (root) {
        if (colors.isDark) Color(0xFF242424) else Color(0xFFF2F2F2)
    } else colors.secondaryBackground
    Card(modifier.fillMaxWidth(), cornerRadius = 24.dp, insideMargin = PaddingValues(0.dp),
        colors = CardDefaults.defaultColors(color = surface)) { content() }
}

@Composable
internal fun MiuixSettingsDestination(title: String, summary: String, icon: ImageVector, summaryIsValue: Boolean, onClick: () -> Unit) {
    val colors = AppTheme.colors
    val typography = AppTheme.typography
    val root = LocalMiuixSettingsRoot.current
    val titleStyle = if (root) typography.body.copy(fontSize = 17.sp, lineHeight = 24.sp,
        fontWeight = FontWeight.Medium) else typography.body
    BasicComponent(
        modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).semantics(mergeDescendants = true) { },
        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        // BasicComponent contributes 8 dp between its slots; add only the remaining clearance.
        startAction = { Box(Modifier.padding(end = 8.dp)) { MiuixSettingsCategoryIcon(icon, Modifier) } },
        endActions = { MiuixSettingsChevron(Modifier.padding(start = 4.dp)) },
        role = Role.Button,
        onClick = onClick,
    ) {
        if (summaryIsValue) {
            SettingsValueText(title, summary, titleStyle, typography.subheadline,
                titleColor = colors.label, valueColor = colors.secondaryLabel)
        } else {
            // A non-value summary is the row's description: it reads under the title, like the other
            // native settings rows, and keeps its own two lines without squeezing the chevron.
            AppText(title, titleStyle, color = colors.label)
            if (summary.isNotBlank()) {
                AppText(summary, typography.subheadline, color = colors.secondaryLabel, maxLines = 2,
                    modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}

@Composable
internal fun MiuixSettingsSearchResult(title: String, path: String, value: String?, onClick: () -> Unit, modifier: Modifier) {
    val colors = AppTheme.colors
    Card(modifier.fillMaxWidth(), cornerRadius = 24.dp, insideMargin = PaddingValues(0.dp),
        colors = CardDefaults.defaultColors(color = colors.secondaryBackground)) {
        BasicComponent(
            modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).semantics(mergeDescendants = true) { role = Role.Button },
            insideMargin = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            endActions = { MiuixSettingsChevron(Modifier.padding(start = 4.dp)) },
            onClick = onClick,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                AppText(title, AppTheme.typography.body, color = colors.label)
                AppText(path, AppTheme.typography.subheadline, color = colors.secondaryLabel)
                value?.let { AppText(it, AppTheme.typography.subheadline, color = colors.accent) }
            }
        }
    }
}

@Composable
internal fun MiuixSettingsChevron(modifier: Modifier = Modifier) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    AppIcon(AppIcons.ChevronRight, null, size = 16.dp, tint = AppTheme.colors.tertiaryLabel,
        modifier = modifier.graphicsLayer { scaleX = if (rtl) -1f else 1f })
}

@Composable
internal fun MiuixSettingsCategoryIcon(icon: ImageVector, modifier: Modifier) {
    val root = LocalMiuixSettingsRoot.current
    val color = if (root) when (icon) {
        AppIcons.Settings -> Color(0xFF3487F8)
        AppIcons.Home -> Color(0xFF8C6EF2)
        AppIcons.SpeakerLow -> Color(0xFFFA5546)
        AppIcons.Equalizer -> Color(0xFF20C645)
        AppIcons.AudioOutput -> Color(0xFF3487F8)
        AppIcons.Queue -> Color(0xFFF5AA00)
        AppIcons.Library -> Color(0xFF20A4C5)
        AppIcons.InfoCircle -> Color(0xFF91A3B0)
        AppIcons.Lyrics -> Color(0xFF39A9BB)
        AppIcons.Person -> Color(0xFF4D9CF0)
        AppIcons.ImportFile -> Color(0xFF4AA788)
        else -> Color(0xFF83838D)
    } else when (icon) {
        AppIcons.Settings -> Color(0xFF4C85F5)
        AppIcons.Home -> Color(0xFF8C6EF2)
        AppIcons.Equalizer -> Color(0xFF55A473)
        AppIcons.Library -> Color(0xFFDF9B35)
        AppIcons.Lyrics -> Color(0xFF39A9BB)
        AppIcons.Person -> Color(0xFF4D9CF0)
        AppIcons.ImportFile -> Color(0xFF4AA788)
        else -> Color(0xFF83838D)
    }
    Box(modifier.size(28.dp).clip(RoundedCornerShape(9.dp)).background(color), contentAlignment = Alignment.Center) {
        AppIcon(icon, null, size = 19.dp, tint = Color.White)
    }
}

@Composable
internal fun MiuixSettingsPreviewChoice(title: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier, preview: @Composable () -> Unit) {
    val colors = AppTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(20.dp)
    Card(modifier.clip(shape)
        .border(if (selected) 1.5.dp else 0.dp, if (selected) colors.accent else Color.Transparent, shape)
        .semantics(mergeDescendants = true) { }
        .selectable(selected, interaction, LocalIndication.current, role = Role.RadioButton, onClick = onClick),
        cornerRadius = 20.dp, insideMargin = PaddingValues(12.dp),
        colors = CardDefaults.defaultColors(color = if (selected) colors.accent.copy(alpha = .08f).compositeOver(colors.secondaryBackground) else colors.secondaryBackground)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            preview()
            Row(Modifier.fillMaxWidth().heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AppText(title, AppTheme.typography.footnote, modifier = Modifier.weight(1f), color = colors.label)
                Box(Modifier.clearAndSetSemantics { }) {
                    RadioButton(selected = selected, onClick = null)
                }
            }
        }
    }
}
