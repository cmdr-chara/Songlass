package dev.cmdrchara.songlass.ui


import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.contentDescription
import dev.cmdrchara.songlass.core.settings.AppSettings
import dev.cmdrchara.songlass.core.equalizer.EqualizerTuning
import dev.cmdrchara.songlass.core.equalizer.GraphicEqLayout
import dev.cmdrchara.songlass.core.equalizer.FilterType
import dev.cmdrchara.songlass.core.equalizer.gainsFor
import dev.cmdrchara.songlass.designsystem.FilterChips
import dev.cmdrchara.songlass.designsystem.LocalSettingsGroupContentInset
import dev.cmdrchara.songlass.designsystem.LocalSettingsGroupsFlat
import dev.cmdrchara.songlass.theme.liquidglass.LocalGlassLook
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.Alignment
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.cmdrchara.songlass.core.equalizer.EqChain
import dev.cmdrchara.songlass.core.equalizer.EqPreset
import dev.cmdrchara.songlass.core.equalizer.Equalizer
import dev.cmdrchara.songlass.core.equalizer.EqualizerProfileImport
import dev.cmdrchara.songlass.core.equalizer.EqualizerProfileImportResult
import dev.cmdrchara.songlass.core.equalizer.GraphicEq
import dev.cmdrchara.songlass.core.settings.SettingsTarget
import dev.cmdrchara.songlass.designsystem.EqBand
import dev.cmdrchara.songlass.designsystem.ActionButton
import dev.cmdrchara.songlass.designsystem.EqualizerEditor
import dev.cmdrchara.songlass.designsystem.ListRow
import dev.cmdrchara.songlass.designsystem.InfoRow
import dev.cmdrchara.songlass.designsystem.InfoSheet
import dev.cmdrchara.songlass.designsystem.SettingsChoiceRow
import dev.cmdrchara.songlass.designsystem.SettingsGroup
import dev.cmdrchara.songlass.designsystem.SettingsGroupHint
import dev.cmdrchara.songlass.designsystem.SettingsNavChevron
import dev.cmdrchara.songlass.designsystem.SettingsGroupPosition
import dev.cmdrchara.songlass.designsystem.SettingsToggleRow
import dev.cmdrchara.songlass.designsystem.foundation.AppIcon
import dev.cmdrchara.songlass.designsystem.foundation.AppText
import dev.cmdrchara.songlass.designsystem.icons.AppIcons
import dev.cmdrchara.songlass.designsystem.theme.AppTheme
import dev.cmdrchara.songlass.shared.resources.*
import dev.cmdrchara.songlass.shared.resources.Res
import dev.cmdrchara.songlass.shared.resources.eq_custom
import dev.cmdrchara.songlass.shared.resources.eq_decimal_separator
import dev.cmdrchara.songlass.shared.resources.eq_headphones
import dev.cmdrchara.songlass.shared.resources.eq_headphones_delete
import dev.cmdrchara.songlass.shared.resources.eq_headphones_hint
import dev.cmdrchara.songlass.shared.resources.eq_headphones_import
import dev.cmdrchara.songlass.shared.resources.eq_headphones_none
import dev.cmdrchara.songlass.shared.resources.eq_hint
import dev.cmdrchara.songlass.shared.resources.eq_import_failed
import dev.cmdrchara.songlass.shared.resources.eq_preset_flat
import dev.cmdrchara.songlass.shared.resources.eq_preset_less_bass
import dev.cmdrchara.songlass.shared.resources.eq_preset_less_treble
import dev.cmdrchara.songlass.shared.resources.eq_preset_low_volume
import dev.cmdrchara.songlass.shared.resources.eq_preset_more_bass
import dev.cmdrchara.songlass.shared.resources.eq_preset_more_treble
import dev.cmdrchara.songlass.shared.resources.eq_preset_voice
import dev.cmdrchara.songlass.shared.resources.eq_presets
import dev.cmdrchara.songlass.shared.resources.eq_title
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.roundToInt

/** Graphic equalizer, presets and headphone corrections; values and persistence live in core. */
@Composable
fun EqualizerScreen(equalizer: Equalizer, settings: AppSettings, backLabel: String, onBack: () -> Unit, onOpenAutoEq: () -> Unit, contentPadding: PaddingValues, searchFocus: SettingsFocusRequest? = null, returnToPlayer: Boolean = false, supportsTuning: Boolean = true) {
    val state by equalizer.state.collectAsState()
    val preferences by settings.state.collectAsState()
    val listState = rememberLazyListState()
    val outputProfilesOffset = if (state.outputProfiles.isNotEmpty()) 1 else 0
    val parametricOffset = 2 + (state.profile?.takeIf { it.id.startsWith("manual:") }?.let { it.filters.size + if (!preferences.equalizerLocked && it.filters.size < dev.cmdrchara.songlass.core.equalizer.AutoEq.MAX_FILTERS) 1 else 0 } ?: 0)
    val targetIndex = when (searchFocus?.target) {
        SettingsTarget.Equalizer -> 1
        SettingsTarget.OutputProfiles -> 3
        SettingsTarget.EqualizerBass -> 7 + outputProfilesOffset
        SettingsTarget.EqualizerTreble -> 8 + outputProfilesOffset
        SettingsTarget.EqualizerBands -> 9 + outputProfilesOffset
        SettingsTarget.EqualizerLock -> 5 + outputProfilesOffset
        SettingsTarget.EqualizerPresets -> 12 + outputProfilesOffset
        SettingsTarget.ParametricEqualizer -> 14 + outputProfilesOffset
        SettingsTarget.HeadphoneCorrection -> 14 + outputProfilesOffset + parametricOffset
        else -> null
    }
    val searchReveal = SettingsSearchScroll(searchFocus, listState, targetIndex)
    val scope = rememberCoroutineScope()
    var importing by remember { mutableStateOf(false) }
    var importFailure by remember { mutableStateOf<ProfileImportFailure?>(null) }
    var importPreview by remember { mutableStateOf<EqualizerProfileImport?>(null) }
    var saveFailed by remember { mutableStateOf(false) }
    fun saveChange(change: () -> Unit) {
        try { change(); saveFailed = false }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { saveFailed = true }
    }
    val restoration by equalizer.mutations.state.collectAsState()
    val importTicket = remember(restoration) { equalizer.mutations.ticket() }
    LaunchedEffect(restoration.revision) {
        if (importPreview != null) { importPreview = null; importFailure = ProfileImportFailure.Changed }
    }
    val importer = key(importTicket) { rememberTextFileImporter(TextFileKind.EqualizerProfile) { fileName, text ->
        importFailure = null
        if (!equalizer.mutations.accepts(importTicket)) importFailure = ProfileImportFailure.Changed
        else if (text == null) importFailure = ProfileImportFailure.Invalid
        else if (!importing) {
            // The parser only sees this immutable revision. Persisting/applying stays on the
            // owner thread after a separate, explicit review of the destination and filters.
            val expectedState = equalizer.state.value
            importing = true
            scope.launch {
                try {
                    val parsed = withContext(Dispatchers.Default) {
                        equalizer.prepareProfileImport(fileName ?: "AutoEQ", text, expectedState, importTicket)
                    }
                    if (!equalizer.mutations.accepts(importTicket)) importFailure = ProfileImportFailure.Changed
                    else if (parsed == null) importFailure = ProfileImportFailure.Invalid
                    else importPreview = parsed
                } catch (cancelled: CancellationException) { throw cancelled }
                catch (_: Exception) { importFailure = ProfileImportFailure.Failed }
                finally { importing = false }
            }
        }
    } }
    val separator = stringResource(Res.string.eq_decimal_separator)
    val bands = remember(state.gains, state.tuning.layout, separator) {
        state.tuning.layout.frequencies.zip(state.gains) { f, g -> EqBand(f.toFloat(), frequencyLabel(f, separator), g.toFloat()) }
    }
    // The curve the user shapes, without the automatic preamp (it would only shift everything down).
    val curve = remember(state.gains, state.profile, state.tuning) {
        EqChain(state.profile?.filters.orEmpty() + GraphicEq.filters(state.gains, state.tuning.layout) + state.tuning.toneFilters, 0.0).curve(CURVE_POINTS).map { it.toFloat() }
    }

    LocalGlassLook.current.SettingsToolPage {
        LazyColumn(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars).then(searchReveal), state = listState, contentPadding = contentPadding) {
            item { SettingsPageHeader(stringResource(Res.string.eq_title),
                if (returnToPlayer || searchFocus == null) backLabel else stringResource(Res.string.settings_search_results), onBack) }
            item {
                SettingsGroup(Modifier.padding(horizontal = pageInset)) {
                    SettingsSearchAnchor(SettingsTarget.Equalizer, searchFocus) {
                        SettingsToggleRow(stringResource(Res.string.eq_title), state.enabled, { saveChange { equalizer.setEnabled(it) } })
                    }
                }
            }
            item { SettingsPageSection(stringResource(Res.string.eq_outputs)) }
            item {
                LocalGlassLook.current.SettingsGroupFragment(
                    if (state.outputProfiles.isNotEmpty()) SettingsGroupPosition.First else SettingsGroupPosition.Single,
                    Modifier.padding(horizontal = pageInset),
                ) {
                    SettingsSearchAnchor(SettingsTarget.OutputProfiles, searchFocus) {
                        SettingsToggleRow(stringResource(Res.string.eq_outputs_auto), state.automaticOutputs, { saveChange { equalizer.setAutomaticOutputs(it) } })
                    }
                    state.output?.let { output ->
                        val name = if (output.id.startsWith("builtin:")) stringResource(Res.string.output_this_phone) else output.name
                        ListRow(fullText = true, title = name, subtitle = stringResource(if (state.usesOutputProfile) Res.string.eq_outputs_bound else Res.string.eq_outputs_manual), onClick = null)
                        ListRow(
                            fullText = true,
                            title = stringResource(if (state.outputProfile == null) Res.string.eq_outputs_save else Res.string.audio_eq_update_binding),
                            subtitle = if (state.automaticOutputs) null else stringResource(Res.string.audio_eq_saved_auto_off),
                            onClick = { saveChange(equalizer::saveForCurrentOutput) },
                        )
                    } ?: ListRow(fullText = true, title = stringResource(Res.string.audio_eq_unknown_route), onClick = null)
                    ListRow(
                        fullText = true,
                        title = stringResource(Res.string.audio_eq_configured),
                        subtitle = equalizerCurveLabel(state.enabled, state.preset, state.profile?.name),
                        onClick = null,
                    )
                    if (state.usesOutputProfile) state.manualCurve.let { manual ->
                        ListRow(
                            fullText = true,
                            title = stringResource(Res.string.audio_eq_manual_fallback),
                            subtitle = equalizerCurveLabel(manual.enabled, EqPreset.entries.firstOrNull { it.gainsFor(state.tuning.layout) == manual.gainsFor(state.tuning.layout) }, state.profiles.firstOrNull { it.id == manual.profileId }?.name),
                            onClick = null,
                        )
                    }
                }
            }
            if (state.outputProfiles.isNotEmpty()) item {
                LocalGlassLook.current.SettingsGroupFragment(SettingsGroupPosition.Last, Modifier.padding(horizontal = pageInset)) {
                    state.outputProfiles.forEach { binding ->
                        val active = state.usesOutputProfile && state.output?.id == binding.output.id
                        val status = stringResource(if (active) Res.string.audio_eq_saved_active else Res.string.audio_eq_saved_inactive)
                        val preset = EqPreset.entries.firstOrNull { it.gainsFor(state.tuning.layout) == binding.gainsFor(state.tuning.layout) }
                        val description = equalizerCurveLabel(binding.enabled, preset, state.profiles.firstOrNull { it.id == binding.profileId }?.name)
                        ListRow(fullText = true, title = if (binding.output.id.startsWith("builtin:")) stringResource(Res.string.output_this_phone) else binding.output.name,
                            subtitle = "$status · $description", trailing = {
                            dev.cmdrchara.songlass.designsystem.IconButton(AppIcons.Close, stringResource(Res.string.eq_outputs_remove), { saveChange { equalizer.removeOutputProfile(binding.output.id) } })
                        }, onClick = null)
                    }
                    SettingsGroupHint(stringResource(Res.string.eq_outputs_hint))
                }
            }
            item {
                key(state.tuning.layout) {
                    Column {
                        SettingsSearchAnchor(SettingsTarget.EqualizerLock, searchFocus) {
                            SettingsGroup(Modifier.padding(horizontal = pageInset, vertical = 12.dp)) {
                                SettingsToggleRow(
                                    stringResource(Res.string.eq_lock_title),
                                    preferences.equalizerLocked,
                                    { saveChange { settings.setEqualizerLocked(it) } },
                                    subtitle = stringResource(Res.string.eq_lock_subtitle),
                                )
                                if (preferences.equalizerLocked) SettingsGroupHint(stringResource(Res.string.eq_lock_hint))
                            }
                        }
                        BoxWithConstraints(Modifier.fillMaxWidth().padding(start = pageInset, end = pageInset, top = 12.dp)) {
                            // Dense layouts keep readable labels and touch targets by scrolling horizontally.
                            val width = if (bands.size > 10) maxOf(maxWidth, (bands.size * 48 + 50).dp) else maxWidth
                            Box(Modifier.horizontalScroll(rememberScrollState())) {
                                EqualizerEditor(bands, curve, GraphicEq.MAX_GAIN_DB.toFloat(), state.enabled, preferences.equalizerLocked,
                                    { formatGain(it, separator) }, { band, gain ->
                                        saveChange { equalizer.setGain(band, gain.toDouble(), enable = true) }
                                    }, Modifier.width(width))
                            }
                        }
                        Hint(stringResource(Res.string.audio_eq_headroom_hint))
                    }
                }
            }
            item(key = "tone-bass") {
                SettingsSearchAnchor(SettingsTarget.EqualizerBass, searchFocus) {
                    LocalGlassLook.current.SettingsGroupFragment(
                        SettingsGroupPosition.First, Modifier.padding(horizontal = pageInset),
                    ) {
                        ToneControl(stringResource(Res.string.eq_tone_bass), preferences.equalizerTuning.bassDb, separator, supportsTuning) {
                            saveChange { settings.setEqualizerBass(it) }
                        }
                    }
                }
            }
            item(key = "tone-treble") {
                SettingsSearchAnchor(SettingsTarget.EqualizerTreble, searchFocus) {
                    LocalGlassLook.current.SettingsGroupFragment(
                        SettingsGroupPosition.Middle, Modifier.padding(horizontal = pageInset),
                    ) {
                        ToneControl(stringResource(Res.string.eq_tone_treble), preferences.equalizerTuning.trebleDb, separator, supportsTuning) {
                            saveChange { settings.setEqualizerTreble(it) }
                        }
                    }
                }
            }
            item(key = "band-count") {
                SettingsSearchAnchor(SettingsTarget.EqualizerBands, searchFocus) {
                    LocalGlassLook.current.SettingsGroupFragment(
                        SettingsGroupPosition.Last, Modifier.padding(horizontal = pageInset),
                    ) {
                        Column(Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
                            AppText(stringResource(Res.string.eq_band_count), AppTheme.typography.body, modifier = Modifier.padding(horizontal = LocalSettingsGroupContentInset))
                            if (supportsTuning) FilterChips(GraphicEqLayout.entries.map { it.count.toString() },
                                GraphicEqLayout.entries.indexOf(preferences.equalizerTuning.layout), {
                                    saveChange { settings.setEqualizerLayout(GraphicEqLayout.entries[it]) }
                                }, Modifier.padding(horizontal = LocalSettingsGroupContentInset))
                            else AppText(preferences.equalizerTuning.layout.count.toString(), AppTheme.typography.body, modifier = Modifier.padding(horizontal = LocalSettingsGroupContentInset, vertical = 16.dp))
                            SettingsGroupHint(stringResource(Res.string.eq_tuning_hint))
                        }
                    }
                }
            }
            item { SettingsPageSection(stringResource(Res.string.eq_presets)) }
            item {
                SettingsSearchAnchor(SettingsTarget.EqualizerPresets, searchFocus) {
                    SettingsGroup(Modifier.padding(horizontal = pageInset).selectableGroup()) {
                        EqPreset.entries.forEach { preset ->
                            SettingsChoiceRow(stringResource(preset.label), selected = state.preset == preset, onClick = {
                                saveChange { equalizer.applyPreset(preset, enable = preset != EqPreset.Flat) }
                            })
                        }
                        if (state.preset == null) SettingsChoiceRow(stringResource(Res.string.eq_custom), selected = true, onClick = {})
                    }
                }
            }
            item { SettingsPageSection(stringResource(Res.string.eq_parametric_title)) }
            item {
                val name = stringResource(Res.string.eq_parametric_name)
                SettingsSearchAnchor(SettingsTarget.ParametricEqualizer, searchFocus) {
                SettingsGroup(Modifier.padding(horizontal = pageInset)) {
                    ListRow(fullText = true, title = stringResource(Res.string.eq_parametric_create),
                        subtitle = stringResource(Res.string.eq_parametric_hint),
                        onClick = if (preferences.equalizerLocked) null else ({ saveChange { equalizer.createEditableProfile(name) } }))
                }
                }
            }
            state.profile?.takeIf { it.id.startsWith("manual:") }?.let { profile ->
                items(profile.filters.size, key = { "parametric-${profile.id}-${profile.structureVersion}-$it" }) { index ->
                    val filter = profile.filters[index]
                    SettingsGroup(Modifier.padding(horizontal = pageInset, vertical = 4.dp)) {
                        Column(Modifier.fillMaxWidth().padding(horizontal = LocalSettingsGroupContentInset, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            AppText(stringResource(Res.string.eq_parametric_filter, index + 1), AppTheme.typography.headline)
                            if (!preferences.equalizerLocked) {
                                FilterChips(FilterType.entries.map { stringResource(it.label) },
                                    FilterType.entries.indexOf(filter.type), { type ->
                                        saveChange { equalizer.editProfileFilter(profile, index) {
                                            val selected = FilterType.entries[type]
                                            it.copy(type = selected, gainDb = if (selected.supportsGain) it.gainDb else 0.0)
                                        } }
                                    })
                            } else AppText(stringResource(filter.type.label), AppTheme.typography.body)
                            if (!filter.type.supportsGain) AppText(
                                stringResource(if (filter.type == FilterType.AllPass) Res.string.eq_filter_phase_hint else Res.string.eq_filter_no_gain_hint),
                                AppTheme.typography.footnote, color = AppTheme.colors.secondaryLabel)
                            ParametricFilterControls(filter, preferences.equalizerLocked) { change ->
                                saveChange { equalizer.editProfileFilter(profile, index, change) }
                            }
                            if (!preferences.equalizerLocked && profile.filters.size > 1) ListRow(fullText = true,
                                title = stringResource(Res.string.eq_parametric_remove), onClick = {
                                    saveChange { equalizer.updateEditableProfile(profile, profile.filters.filterIndexed { n, _ -> n != index }) }
                                })
                        }
                    }
                }
                if (!preferences.equalizerLocked && profile.filters.size < dev.cmdrchara.songlass.core.equalizer.AutoEq.MAX_FILTERS) item {
                    SettingsGroup(Modifier.padding(horizontal = pageInset)) {
                        ListRow(fullText = true, title = stringResource(Res.string.eq_parametric_add), onClick = {
                            saveChange { equalizer.updateEditableProfile(profile, profile.filters + dev.cmdrchara.songlass.core.equalizer.EqFilter(
                                dev.cmdrchara.songlass.core.equalizer.FilterType.Peaking, 1000.0, 0.0, 1.0)) }
                        })
                    }
                }
            }
            item { SettingsPageSection(stringResource(Res.string.eq_headphones)) }
            item {
                SettingsSearchAnchor(SettingsTarget.HeadphoneCorrection, searchFocus) {
                    LocalGlassLook.current.SettingsGroupFragment(
                        SettingsGroupPosition.First, Modifier.padding(horizontal = pageInset).selectableGroup(),
                    ) {
                        SettingsChoiceRow(stringResource(Res.string.eq_headphones_none), selected = state.profileId == null, onClick = { saveChange { equalizer.selectProfile(null) } })
                        state.profiles.forEach { profile ->
                            SettingsChoiceRow(profile.name, selected = state.profileId == profile.id, onClick = { saveChange { equalizer.selectProfile(profile.id) } })
                        }
                    }
                }
            }
            item {
                LocalGlassLook.current.SettingsGroupFragment(SettingsGroupPosition.Last, Modifier.padding(horizontal = pageInset)) {
                    ListRow(
                        fullText = true,
                        title = stringResource(Res.string.autoeq_browse),
                        leading = { AppIcon(AppIcons.Search, contentDescription = null, size = 22.dp, tint = AppTheme.colors.accent) },
                        trailing = { SettingsNavChevron() },
                        onClick = onOpenAutoEq,
                    )
                    if (importer != null) {
                        ListRow(
                            fullText = true,
                            title = stringResource(Res.string.eq_headphones_import),
                            leading = { AppIcon(AppIcons.ImportFile, contentDescription = null, size = 22.dp, tint = AppTheme.colors.accent) },
                            onClick = if (importing) null else ({
                                if (equalizer.mutations.accepts(importTicket)) { importFailure = null; importer() }
                                else importFailure = ProfileImportFailure.Changed
                            }),
                        )
                    }
                    state.profile?.let { profile ->
                        ListRow(
                            fullText = true,
                            title = stringResource(Res.string.eq_headphones_delete, profile.name),
                            leading = { AppIcon(AppIcons.Close, contentDescription = null, size = 22.dp, tint = AppTheme.colors.accent) },
                            onClick = { saveChange { equalizer.deleteProfile(profile.id) } },
                        )
                    }
                    SettingsGroupHint(stringResource(Res.string.eq_headphones_hint))
                }
            }
            if (importing) item { Hint(stringResource(Res.string.eq_import_reading)) }
            importFailure?.let { failure -> item { Hint(stringResource(when (failure) {
                ProfileImportFailure.Invalid -> Res.string.eq_import_failed
                ProfileImportFailure.Changed -> Res.string.eq_import_changed
                ProfileImportFailure.Failed -> Res.string.eq_import_save_failed
            }), Modifier.semantics { liveRegion = LiveRegionMode.Polite }) } }
        }
    }
    importPreview?.let { preview ->
        ProfileImportReview(preview, onDismiss = { importPreview = null }, onConfirm = {
            importFailure = when (equalizer.confirmProfileImport(preview)) {
                is EqualizerProfileImportResult.Saved -> null
                EqualizerProfileImportResult.Changed -> ProfileImportFailure.Changed
                EqualizerProfileImportResult.Invalid -> ProfileImportFailure.Invalid
                EqualizerProfileImportResult.Failed -> ProfileImportFailure.Failed
            }
            importPreview = null
        })
    }
    InfoSheet(visible = saveFailed, title = stringResource(Res.string.ordinary_save_failed_title),
        rows = listOf(InfoRow(stringResource(Res.string.eq_title), stringResource(Res.string.ordinary_eq_save_failed))),
        closeLabel = stringResource(Res.string.action_close), onDismiss = { saveFailed = false })
}

private enum class ProfileImportFailure { Invalid, Changed, Failed }

/** A platform dialog sits above navigation; every visible control still uses the active look. */
@Composable
private fun ProfileImportReview(preview: EqualizerProfileImport, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val output = preview.output
    val outputName = output?.let { if (it.id.startsWith("builtin:")) stringResource(Res.string.output_this_phone) else it.name }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(pageInset), contentAlignment = Alignment.Center) {
            // The dialog needs its own card surface even when Material settings are a flat list.
            CompositionLocalProvider(LocalSettingsGroupsFlat provides false) {
                SettingsGroup(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        AppText(stringResource(Res.string.eq_import_review), AppTheme.typography.title3,
                            modifier = Modifier.semantics { heading() })
                        AppText(preview.name, AppTheme.typography.headline)
                        AppText(stringResource(Res.string.eq_import_filter_summary, preview.filters.size, preview.skipped),
                            AppTheme.typography.subheadline, color = AppTheme.colors.secondaryLabel)
                        AppText(if (outputName == null) stringResource(Res.string.eq_import_manual_target)
                            else stringResource(Res.string.eq_import_output_target, outputName), AppTheme.typography.body)
                        AppText(stringResource(Res.string.eq_import_review_hint), AppTheme.typography.subheadline,
                            color = AppTheme.colors.secondaryLabel)
                        ActionButton(stringResource(Res.string.eq_import_confirm), onConfirm, Modifier.fillMaxWidth())
                        ActionButton(stringResource(Res.string.action_cancel), onDismiss, Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

private const val CURVE_POINTS = 96

private val FilterType.label: StringResource
    get() = when (this) {
        FilterType.Peaking -> Res.string.eq_filter_peak
        FilterType.LowShelf -> Res.string.eq_filter_low
        FilterType.HighShelf -> Res.string.eq_filter_high
        FilterType.LowPass -> Res.string.eq_filter_low_pass
        FilterType.HighPass -> Res.string.eq_filter_high_pass
        FilterType.BandPass -> Res.string.eq_filter_band_pass
        FilterType.Notch -> Res.string.eq_filter_notch
        FilterType.AllPass -> Res.string.eq_filter_all_pass
    }

internal val EqPreset.label: StringResource
    get() = when (this) {
        EqPreset.Flat -> Res.string.eq_preset_flat
        EqPreset.MoreBass -> Res.string.eq_preset_more_bass
        EqPreset.LessBass -> Res.string.eq_preset_less_bass
        EqPreset.MoreTreble -> Res.string.eq_preset_more_treble
        EqPreset.LessTreble -> Res.string.eq_preset_less_treble
        EqPreset.Voice -> Res.string.eq_preset_voice
        EqPreset.LowVolume -> Res.string.eq_preset_low_volume
    }

/** 31 → "31", 1000 → "1k", 16000 → "16k". */
private fun frequencyLabel(hz: Double, separator: String): String {
    val value = if (hz >= 1000) hz / 1000 else hz
    return value.toString().removeSuffix(".0").replace(".", separator) + if (hz >= 1000) "k" else ""
}

/** "+3.5 dB", "−2 dB", "0 dB", with the locale's decimal separator. */
internal fun formatGain(db: Float, separator: String): String {
    val halves = (db * 2).roundToInt()
    val whole = abs(halves) / 2
    val number = if (halves % 2 == 0) "$whole" else "$whole${separator}5"
    val sign = when {
        halves > 0 -> "+"
        halves < 0 -> "−"
        else -> ""
    }
    return "$sign$number dB"
}

@Composable
private fun ToneControl(title: String, db: Double, separator: String, enabled: Boolean, change: (Double) -> Unit) {
    val value = formatGain(db.toFloat(), separator)
    val lessLabel = stringResource(Res.string.eq_tone_less)
    val moreLabel = stringResource(Res.string.eq_tone_more)
    val lessText = stringResource(Res.string.eq_tone_less_short)
    val moreText = stringResource(Res.string.eq_tone_more_short)
    val resetText = stringResource(Res.string.settings_effect_reset)
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val actionStyle = AppTheme.typography.headline
    val actionPadding = with(density) { 40.dp.roundToPx() }
    val lessWidth = measurer.measure(lessText, actionStyle, maxLines = 1).size.width + actionPadding
    val moreWidth = measurer.measure(moreText, actionStyle, maxLines = 1).size.width + actionPadding
    val resetWidth = measurer.measure(resetText, actionStyle, maxLines = 1).size.width + actionPadding
    Column(Modifier.fillMaxWidth().padding(horizontal = LocalSettingsGroupContentInset, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AppText(title, AppTheme.typography.body)
        AppText(value, AppTheme.typography.body, color = AppTheme.colors.accent)
        if (enabled) {
            LocalGlassLook.current.ValueSlider(((db + 12) / 24).toFloat(), { change(EqualizerTuning.gainFromSlider(it)) }, title,
                Modifier.fillMaxWidth().semantics { stateDescription = value })
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val available = (constraints.maxWidth - with(density) { 16.dp.roundToPx() }).coerceAtLeast(0)
                val unitWidth = available / 3.5f
                val reflow = density.fontScale > 1.3f || lessWidth > unitWidth || moreWidth > unitWidth || resetWidth > unitWidth * 1.5f
                if (reflow) {
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ActionButton(lessText, { change((db - .5).coerceAtLeast(-12.0)) }, Modifier.weight(1f).heightIn(min = 48.dp).semantics { contentDescription = lessLabel })
                            ActionButton(moreText, { change((db + .5).coerceAtMost(12.0)) }, Modifier.weight(1f).heightIn(min = 48.dp).semantics { contentDescription = moreLabel })
                        }
                        ActionButton(resetText, { change(0.0) }, Modifier.fillMaxWidth().heightIn(min = 48.dp))
                    }
                } else {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ActionButton(lessText, { change((db - .5).coerceAtLeast(-12.0)) }, Modifier.weight(1f).heightIn(min = 48.dp).semantics { contentDescription = lessLabel })
                        ActionButton(resetText, { change(0.0) }, Modifier.weight(1.5f).heightIn(min = 48.dp))
                        ActionButton(moreText, { change((db + .5).coerceAtMost(12.0)) }, Modifier.weight(1f).heightIn(min = 48.dp).semantics { contentDescription = moreLabel })
                    }
                }
            }
        }
    }
}

@Composable
private fun Hint(text: String, modifier: Modifier = Modifier) {
    AppText(
        text,
        AppTheme.typography.footnote,
        color = AppTheme.colors.label.copy(alpha = 0.7f),
        modifier = modifier.padding(horizontal = 24.dp, vertical = 8.dp),
    )
}

@Composable
private fun ParametricFilterControls(filter: dev.cmdrchara.songlass.core.equalizer.EqFilter, locked: Boolean,
    change: ((dev.cmdrchara.songlass.core.equalizer.EqFilter) -> dev.cmdrchara.songlass.core.equalizer.EqFilter) -> Unit) {
    val frequency = stringResource(Res.string.eq_parametric_frequency, filter.frequencyHz.roundToInt())
    val gain = stringResource(Res.string.eq_parametric_gain, (filter.gainDb * 10).roundToInt() / 10.0)
    val quality = stringResource(Res.string.eq_parametric_q, (filter.q * 100).roundToInt() / 100.0)
    if (locked) {
        AppText(if (filter.type.supportsGain) "$frequency · $gain · $quality" else "$frequency · $quality", AppTheme.typography.body)
    } else {
        AppText(frequency, AppTheme.typography.body)
        LocalGlassLook.current.ValueSlider((kotlin.math.ln(filter.frequencyHz / 10.0) / kotlin.math.ln(2200.0)).toFloat(),
            { value -> change { it.copy(frequencyHz = (10.0 * kotlin.math.exp(value * kotlin.math.ln(2200.0))).coerceIn(10.0, 22000.0)) } }, frequency, Modifier.fillMaxWidth())
        if (filter.type.supportsGain) {
            AppText(gain, AppTheme.typography.body)
            LocalGlassLook.current.ValueSlider(((filter.gainDb + 24) / 48).toFloat(),
                { value -> change { if (it.type.supportsGain) it.copy(gainDb = ((value * 48 - 24) * 10).roundToInt() / 10.0) else it } }, gain, Modifier.fillMaxWidth())
        }
        AppText(quality, AppTheme.typography.body)
        LocalGlassLook.current.ValueSlider(((filter.q - .1) / 9.9).toFloat(),
            { value -> change { it.copy(q = ((.1 + value * 9.9) * 100).roundToInt().div(100.0).coerceIn(.1, 10.0)) } }, quality, Modifier.fillMaxWidth())
    }
}
