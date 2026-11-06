package dev.cmdrchara.songlass.designsystem.foundation

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import dev.cmdrchara.songlass.designsystem.theme.AppTheme
import kotlinx.coroutines.delay

/** Presentation-only handoff: native format data still clears immediately for the new source. */
@Composable
fun rememberSourceQualityLabel(label: String?): State<String?> {
    val current = label?.takeIf(String::isNotBlank)
    val reduceMotion = AppTheme.accessibility.reduceMotion
    return produceState(current, current, reduceMotion) {
        // A decoder can briefly report no format while preparing the next track. Preserve the
        // outgoing label's geometry, but never keep old information for an unknown source forever.
        if (current == null && value != null && !reduceMotion) delay(750)
        value = current
    }
}

/** Identical formats stay still; changed formats crossfade inside the existing timeline slot. */
@Composable
fun SourceQualityText(
    value: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color,
    textAlign: TextAlign,
    maxLines: Int = Int.MAX_VALUE,
    pending: Boolean,
) {
    val reduceMotion = AppTheme.accessibility.reduceMotion
    Crossfade(
        targetState = value,
        modifier = modifier.clearAndSetSemantics {
            // The outgoing visual is not a confirmed property of the incoming track.
            if (!pending) text = AnnotatedString(value)
        },
        animationSpec = if (reduceMotion) snap() else tween(180),
        label = "sourceQuality",
    ) { displayed ->
        AppText(displayed, style, Modifier.fillMaxWidth(), color, maxLines, textAlign)
    }
}
