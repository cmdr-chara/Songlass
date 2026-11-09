package dev.cmdrchara.songlass.theme.liquidglass

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import dev.cmdrchara.songlass.designsystem.ActionButton
import dev.cmdrchara.songlass.designsystem.LocalSettingsGroupContentInset
import dev.cmdrchara.songlass.designsystem.SettingsValueText
import dev.cmdrchara.songlass.designsystem.foundation.AppText
import dev.cmdrchara.songlass.designsystem.theme.AppTheme

/** Shared geometry, with each look's own card, buttons, typography and slider. */
@Composable
fun SettingsAdjustmentContent(title: String, value: String, hint: String?, enabled: Boolean,
    lessLabel: String, moreLabel: String, resetLabel: String?, onLess: () -> Unit, onMore: () -> Unit,
    onReset: (() -> Unit)?, modifier: Modifier, titleStyle: TextStyle, resetEnabled: Boolean = true,
    slider: @Composable (Modifier) -> Unit,
) {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(modifier.fillMaxWidth().padding(horizontal = LocalSettingsGroupContentInset, vertical = 16.dp)) {
        val widestLabel = maxOf(measurer.measure(lessLabel, AppTheme.typography.headline).size.width,
            measurer.measure(moreLabel, AppTheme.typography.headline).size.width)
        // ActionButton rounds each 20 dp inset separately. Reserve the rounded pixels and a
        // glyph margin so the widest label does not ellipsize at fractional display densities.
        val buttonWidth = with(density) {
            maxOf(64.dp, (widestLabel + 20.dp.roundToPx() * 2 + 2).toDp())
        }
        val largeText = density.fontScale > 1.3f
        val inline = !largeText && maxWidth >= buttonWidth * 2 + 16.dp + 140.dp
        val hasReset = enabled && resetLabel != null && onReset != null
        val resetWidth = with(density) {
            measurer.measure(resetLabel.orEmpty(), AppTheme.typography.headline, softWrap = false).size.width.toDp() + 40.dp
        }
        val stackButtons = maxWidth < buttonWidth * 2 + 8.dp
        val resetInButtonRow = hasReset && !largeText && maxWidth >= buttonWidth * 2 + resetWidth + 16.dp
        @Composable fun reset(modifier: Modifier) {
            if (enabled && resetLabel != null && onReset != null) {
                ActionButton(resetLabel, onReset, modifier.semantics { contentDescription = "$title, $resetLabel" },
                    enabled = enabled && resetEnabled)
            }
        }
        @Composable fun step(text: String, action: () -> Unit, modifier: Modifier) {
            ActionButton(text, action, modifier.semantics { contentDescription = "$title, $text" })
        }
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (inline && hasReset) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) {
                    AppText(title, titleStyle)
                    AppText(value, AppTheme.typography.subheadline, color = AppTheme.colors.accent)
                }
                reset(Modifier)
            } else SettingsValueText(title, value, titleStyle, AppTheme.typography.subheadline,
                Modifier.fillMaxWidth(), valueColor = AppTheme.colors.accent)
            if (hint != null) AppText(hint, AppTheme.typography.footnote, color = AppTheme.colors.secondaryLabel)
            if (enabled) {
                if (inline) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    slider(Modifier.weight(1f))
                    step(lessLabel, onLess, Modifier.width(buttonWidth))
                    step(moreLabel, onMore, Modifier.width(buttonWidth))
                } else {
                    slider(Modifier.fillMaxWidth())
                    if (stackButtons) Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        step(lessLabel, onLess, Modifier.fillMaxWidth())
                        step(moreLabel, onMore, Modifier.fillMaxWidth())
                    } else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        step(lessLabel, onLess, Modifier.weight(1f))
                        if (resetInButtonRow) reset(Modifier.width(resetWidth))
                        step(moreLabel, onMore, Modifier.weight(1f))
                    }
                    if (hasReset && !resetInButtonRow) reset(Modifier.fillMaxWidth())
                }
            }
        }
    }
}
