package dev.cmdrchara.songlass.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.cmdrchara.songlass.core.player.AudioPlayer
import dev.cmdrchara.songlass.designsystem.*
import dev.cmdrchara.songlass.designsystem.foundation.AppText
import dev.cmdrchara.songlass.designsystem.icons.AppIcons
import dev.cmdrchara.songlass.designsystem.theme.AppTheme
import dev.cmdrchara.songlass.shared.resources.*
import dev.cmdrchara.songlass.theme.liquidglass.LocalGlassLook
import org.jetbrains.compose.resources.stringResource

/** Sampling follows the visible page. Nothing listens to the microphone or animates silent audio. */
@Composable
fun AudioVisualizerScreen(player: AudioPlayer, state: AppState, backLabel: String, padding: PaddingValues,
    isActive: Boolean) {
    val frame by player.visualization.collectAsState()
    val playback by player.state.collectAsState()
    val queue by state.controller.queue.collectAsState()
    var waveform by remember { mutableStateOf(false) }
    val colors = AppTheme.colors
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
    val running = isActive && lifecycle.isAtLeast(Lifecycle.State.RESUMED) && playback.positionAdvancing
    val hasSignal = running && frame.spectrum.isNotEmpty()
    val description = stringResource(when {
        !player.supportsVisualization -> Res.string.visualizer_unavailable
        !running -> Res.string.visualizer_paused
        !hasSignal -> Res.string.visualizer_waiting
        frame.rms < 0.00001f -> Res.string.visualizer_silence
        else -> Res.string.visualizer_live
    })
    LocalGlassLook.current.SettingsToolPage {
        LazyColumn(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars), contentPadding = padding,
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            item { SettingsPageHeader(stringResource(Res.string.visualizer_title), backLabel, state::goBack) }
            item {
                Column(Modifier.fillMaxWidth().padding(horizontal = pageInset), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    queue.current?.track?.let { track ->
                        AppText(track.title, AppTheme.typography.title2)
                        AppText(artistName(track.artist), AppTheme.typography.subheadline, color = colors.secondaryLabel)
                    }
                    FilterChips(listOf(stringResource(Res.string.visualizer_spectrum), stringResource(Res.string.visualizer_waveform)),
                        if (waveform) 1 else 0, { waveform = it == 1 })
                    Canvas(Modifier.fillMaxWidth().height(240.dp)
                        .background(colors.secondaryBackground, RoundedCornerShape(24.dp))
                        .padding(20.dp).semantics { contentDescription = description }) {
                        val middle = size.height / 2
                        if (waveform) {
                            val values = if (hasSignal) frame.waveform else emptyList()
                            if (values.size > 1) {
                                val path = Path()
                                values.forEachIndexed { index, value ->
                                    val x = index.toFloat() / (values.size - 1) * size.width
                                    val y = middle - value * middle * 0.92f
                                    if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                }
                                drawPath(path, colors.accent, style = Stroke(2.dp.toPx()))
                            } else drawLine(colors.separator, Offset(0f, middle), Offset(size.width, middle), 1.dp.toPx())
                        } else {
                            val values = if (hasSignal) frame.spectrum else List(36) { 0f }
                            val slot = size.width / values.size
                            values.forEachIndexed { index, value ->
                                val height = (value * size.height).coerceAtLeast(1.dp.toPx())
                                drawRoundRect(if (hasSignal && value > 0f) colors.accent else colors.separator,
                                    Offset(index * slot + slot * 0.15f, size.height - height),
                                    Size(slot * 0.7f, height), CornerRadius(slot * 0.35f))
                            }
                        }
                    }
                    AppText(description, AppTheme.typography.subheadline, color = colors.secondaryLabel)
                    AppText(stringResource(Res.string.visualizer_note), AppTheme.typography.footnote, color = colors.secondaryLabel)
                    ActionButton(stringResource(if (playback.isPlaying) Res.string.playback_pause else Res.string.playback_play),
                        state.controller::togglePlayPause, Modifier.fillMaxWidth(),
                        icon = if (playback.isPlaying) AppIcons.Pause else AppIcons.Play)
                }
            }
        }
    }
}
