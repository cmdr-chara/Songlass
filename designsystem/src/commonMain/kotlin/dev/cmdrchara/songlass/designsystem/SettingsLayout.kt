package dev.cmdrchara.songlass.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.cmdrchara.songlass.designsystem.foundation.AppText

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
