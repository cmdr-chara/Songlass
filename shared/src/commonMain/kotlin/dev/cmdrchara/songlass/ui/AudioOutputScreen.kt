package dev.cmdrchara.songlass.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.cmdrchara.songlass.core.player.*
import dev.cmdrchara.songlass.designsystem.*
import dev.cmdrchara.songlass.designsystem.foundation.AppText
import dev.cmdrchara.songlass.designsystem.icons.AppIcons
import dev.cmdrchara.songlass.designsystem.theme.AppTheme
import dev.cmdrchara.songlass.shared.resources.*
import dev.cmdrchara.songlass.theme.liquidglass.LocalGlassLook
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Session-scoped output choices; observations and supported hardware are shown separately. */
@Composable
fun AudioOutputScreen(player: AudioPlayer, state: AppState, backLabel: String, padding: PaddingValues) {
    val output by player.outputStatus.collectAsState()
    val playback by player.state.collectAsState()
    val queue by state.controller.queue.collectAsState()
    val castPicker = rememberCastPicker()
    val outputPicker = rememberAudioOutputPicker()
    val colors = AppTheme.colors
    LocalGlassLook.current.SettingsToolPage {
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
            LazyColumn(Modifier.widthIn(max = 720.dp).fillMaxSize().align(Alignment.TopCenter),
                contentPadding = padding, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                item { SettingsPageHeader(stringResource(Res.string.output_mode_title), backLabel, state::goBack) }
                if (!player.isCasting) {
                    item {
                        SettingsGroup(Modifier.padding(horizontal = pageInset).selectableGroup()) {
                            AudioOutputMode.entries.forEach { mode ->
                                SettingsChoiceRow(outputModeName(mode), output.mode == mode, {
                                    state.controller.prepareForFileWrite()
                                    player.setOutputMode(mode)
                                })
                            }
                        }
                    }
                    item {
                        AppText(stringResource(when (output.mode) {
                            AudioOutputMode.Standard -> Res.string.output_mode_standard_note
                            AudioOutputMode.HighResolution -> Res.string.output_mode_hires_note
                            AudioOutputMode.UsbBitPerfect -> Res.string.output_mode_usb_note
                        }), AppTheme.typography.subheadline, Modifier.padding(horizontal = pageInset + 4.dp), color = colors.secondaryLabel)
                    }
                }
                item {
                    SettingsGroup(Modifier.padding(horizontal = pageInset)) {
                        ListRow(stringResource(Res.string.output_mode_status), subtitle = if (player.isCasting)
                            stringResource(Res.string.cast_playing) else outputStatusDescription(output), fullText = true,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                        if (!player.isCasting) output.activePcmFormat?.let { format ->
                            ListRow(stringResource(Res.string.output_mode_pcm), subtitle = stringResource(
                                if (format.encoding == OutputPcmEncoding.Float32) Res.string.output_mode_pcm_float else Res.string.output_mode_pcm_integer,
                                format.sampleRateHz, format.encoding.bitsPerSample,
                                pluralStringResource(Res.plurals.audio_channels, format.channelCount, format.channelCount)), fullText = true)
                        }
                        ListRow(stringResource(Res.string.audio_tools_output), subtitle =
                            output.deviceName.takeUnless { player.isCasting } ?: playback.outputRoute?.let { audioOutputName(it) }
                                ?: stringResource(Res.string.audio_output_unknown), fullText = true)
                    }
                }
                if (!player.isCasting) item {
                    AppText(stringResource(Res.string.output_mode_session_note), AppTheme.typography.footnote,
                        Modifier.padding(horizontal = pageInset + 4.dp), color = colors.secondaryLabel)
                }
                if (outputPicker != null || castPicker != null) item {
                    SettingsGroup(Modifier.padding(horizontal = pageInset)) {
                        outputPicker?.let { open ->
                            ListRow(stringResource(Res.string.audio_tools_output_volume), subtitle = stringResource(Res.string.audio_tools_output_change),
                                fullText = true, onClick = open)
                        }
                        castPicker?.let { open ->
                            ListRow(stringResource(Res.string.cast_title), subtitle = stringResource(
                                if (player.isCasting) Res.string.cast_manage else Res.string.cast_hint), fullText = true, onClick = open)
                        }
                    }
                }
                if (player.isCasting) item {
                    AppText(stringResource(Res.string.cast_processing_note), AppTheme.typography.footnote,
                        Modifier.padding(horizontal = pageInset + 4.dp), color = colors.secondaryLabel)
                }
                item {
                    ActionButton(stringResource(if (playback.isPlaying) Res.string.playback_pause else Res.string.playback_play),
                        state.controller::togglePlayPause, Modifier.fillMaxWidth().padding(horizontal = pageInset),
                        icon = if (playback.isPlaying) AppIcons.Pause else AppIcons.Play, enabled = queue.current != null)
                }
            }
        }
    }
}

@Composable
internal fun outputModeName(mode: AudioOutputMode): String = stringResource(when (mode) {
    AudioOutputMode.Standard -> Res.string.output_mode_standard
    AudioOutputMode.HighResolution -> Res.string.output_mode_hires
    AudioOutputMode.UsbBitPerfect -> Res.string.output_mode_usb
})

@Composable
internal fun outputStatusDescription(output: AudioOutputStatus): String = stringResource(when (output.issue) {
    null -> when (output.stage) {
        AudioOutputStage.SystemManaged -> Res.string.output_status_system
        AudioOutputStage.WaitingForAudio -> Res.string.output_status_waiting
        AudioOutputStage.DirectPcm -> Res.string.output_status_direct
        AudioOutputStage.UsbPreferenceAccepted -> Res.string.output_status_usb_accepted
        AudioOutputStage.UsbRouteConfirmed -> Res.string.output_status_usb_confirmed
        AudioOutputStage.Unavailable -> Res.string.output_issue_initialization
    }
    AudioOutputIssue.Android14Required -> Res.string.output_issue_android14
    AudioOutputIssue.UsbNotSelected -> Res.string.output_issue_usb_route
    AudioOutputIssue.AmbiguousRoute -> Res.string.output_issue_ambiguous
    AudioOutputIssue.UnsupportedPcm -> Res.string.output_issue_pcm
    AudioOutputIssue.UnsupportedChannelMap -> Res.string.output_issue_channels
    AudioOutputIssue.EncoderTrimmingRequired -> Res.string.output_issue_trimming
    AudioOutputIssue.DecoderFormatChanged -> Res.string.output_issue_decoder
    AudioOutputIssue.BitPerfectUnavailable -> Res.string.output_issue_bitperfect
    AudioOutputIssue.UnsupportedMixerFormat -> Res.string.output_issue_format
    AudioOutputIssue.MixerRequestRejected -> Res.string.output_issue_rejected
    AudioOutputIssue.MixerPreferenceLost -> Res.string.output_issue_preference_lost
    AudioOutputIssue.RouteNotConfirmed -> Res.string.output_issue_route_unconfirmed
    AudioOutputIssue.RouteChanged -> Res.string.output_issue_route_changed
    AudioOutputIssue.DeviceDisconnected -> Res.string.output_issue_disconnected
    AudioOutputIssue.ProcessingConflict -> Res.string.output_issue_processing
    AudioOutputIssue.OutputInitializationFailed -> Res.string.output_issue_initialization
    AudioOutputIssue.OutputWriteFailed -> Res.string.output_issue_write
    AudioOutputIssue.OutputBusy -> Res.string.output_issue_busy
})
