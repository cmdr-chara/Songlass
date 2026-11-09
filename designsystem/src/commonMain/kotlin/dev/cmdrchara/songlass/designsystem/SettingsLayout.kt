package dev.cmdrchara.songlass.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.cmdrchara.songlass.designsystem.foundation.AppIcon
import dev.cmdrchara.songlass.designsystem.foundation.AppText
import dev.cmdrchara.songlass.designsystem.icons.AppIcons
import dev.cmdrchara.songlass.designsystem.theme.AppTheme

/**
 * True while the active look draws grouped settings as flat sections instead of inset cards.
 * Flat looks own the horizontal page inset through their rows, so content placed inside a group
 * must not repeat it; card looks keep the content inset of the surface.
 */
val LocalSettingsGroupsFlat = compositionLocalOf { false }

/** Trailing navigation chevron for settings rows; flat list styles omit it like the platform app. */
@Composable
fun SettingsNavChevron(size: Dp = 16.dp) {
    if (!LocalSettingsGroupsFlat.current) {
        AppIcon(AppIcons.ChevronRight, contentDescription = null, size = size, tint = AppTheme.colors.tertiaryLabel)
    }
}

/** Horizontal inset for custom content placed inside a grouped settings surface. */
val LocalSettingsGroupContentInset: Dp
    @Composable get() = if (LocalSettingsGroupsFlat.current) 0.dp else 16.dp

/**
 * Guidance attached to a settings group: the look draws it under the controls it explains, so the
 * note stays inside the group instead of floating between groups. Every style uses the same
 * typography and colour roles, so the three interfaces keep the same reading pattern.
 */
@Composable
fun SettingsGroupHint(text: String, modifier: Modifier = Modifier) {
    AppText(
        text,
        AppTheme.typography.footnote,
        color = AppTheme.colors.secondaryLabel,
        modifier = modifier.fillMaxWidth().padding(horizontal = LocalSettingsGroupContentInset, vertical = 8.dp),
    )
}

/** Keep preferences readable on a wide window without changing their scroll or navigation state. */
@Composable
fun SettingsContentFrame(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.widthIn(max = 720.dp).fillMaxWidth().fillMaxHeight()) { content() }
    }
}

/**
 * A preference keeps both its label and current value. Measure their real fonts and language
 * before putting them on one baseline; long translations and larger text grow vertically.
 * Themes retain ownership of typography, surfaces, icons, and the enclosing row's padding.
 */
@Composable
fun SettingsValueText(
    title: String,
    value: String,
    titleStyle: TextStyle,
    valueStyle: TextStyle,
    modifier: Modifier = Modifier,
    titleColor: Color = Color.Unspecified,
    valueColor: Color = Color.Unspecified,
    stackedValueStyle: TextStyle = valueStyle,
) {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(modifier) {
        val titleWidth = measurer.measure(title, titleStyle, softWrap = false).size.width
        val valueWidth = measurer.measure(value, valueStyle, softWrap = false).size.width
        val stack = value.isNotEmpty() && (title.contains('\n') || value.contains('\n') ||
            shouldStackSettingsValue(constraints.maxWidth, titleWidth, valueWidth,
                with(density) { 12.dp.roundToPx() }, density.fontScale))
        if (stack) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                AppText(title, titleStyle, color = titleColor)
                AppText(value, stackedValueStyle, color = valueColor)
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                AppText(title, titleStyle, Modifier.weight(1f).alignByBaseline(), color = titleColor)
                if (value.isNotEmpty()) {
                    AppText(value, valueStyle, Modifier.alignByBaseline(), color = valueColor,
                        textAlign = TextAlign.End)
                }
            }
        }
    }
}

internal fun shouldStackSettingsValue(
    availableWidthPx: Int,
    titleWidthPx: Int,
    valueWidthPx: Int,
    gapWidthPx: Int,
    fontScale: Float,
): Boolean = fontScale > 1.3f ||
    titleWidthPx.toLong() + valueWidthPx + gapWidthPx > availableWidthPx
