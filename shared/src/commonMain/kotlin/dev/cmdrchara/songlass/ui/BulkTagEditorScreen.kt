package dev.cmdrchara.songlass.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.cmdrchara.songlass.AppGraph
import dev.cmdrchara.songlass.core.model.Track
import dev.cmdrchara.songlass.core.tags.BulkTagEditor
import dev.cmdrchara.songlass.core.tags.BulkTagField
import dev.cmdrchara.songlass.core.tags.BulkTagItem
import dev.cmdrchara.songlass.core.tags.BulkTagItemStatus
import dev.cmdrchara.songlass.core.tags.BulkTagPatch
import dev.cmdrchara.songlass.core.tags.BulkTagPhase
import dev.cmdrchara.songlass.designsystem.ActionButton
import dev.cmdrchara.songlass.designsystem.FormField
import dev.cmdrchara.songlass.designsystem.ListRow
import dev.cmdrchara.songlass.designsystem.SearchField
import dev.cmdrchara.songlass.designsystem.SettingsGroup
import dev.cmdrchara.songlass.designsystem.SettingsToggleRow
import dev.cmdrchara.songlass.designsystem.foundation.AppText
import dev.cmdrchara.songlass.designsystem.theme.AppTheme
import dev.cmdrchara.songlass.shared.resources.*
import dev.cmdrchara.songlass.theme.liquidglass.LocalGlassLook
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Select a subset, opt into fields, review exact values, then run verified per-file transactions. */
@Composable
fun BulkTagEditorScreen(
    tracks: List<Track>,
    graph: AppGraph,
    backLabel: String,
    onBack: () -> Unit,
    contentPadding: PaddingValues,
    isActive: Boolean = true,
) {
    val editor = graph.bulkTagEditor ?: return
    val nativeEditor = graph.tagEditor ?: return
    val batch by editor.state.collectAsState()
    val listState = rememberLazyListState()
    val candidates = remember(tracks) { tracks.filterNot { it.isCueTrack }.distinctBy { it.id }.distinctBy { it.uri } }
    var query by rememberSaveable { mutableStateOf("") }
    var selectedIds by rememberSaveable(tracks) { mutableStateOf(emptyList<String>()) }
    var selectionFailed by remember { mutableStateOf(false) }
    val shown = remember(candidates, query) {
        val text = query.trim()
        if (text.isEmpty()) candidates else candidates.filter {
            it.title.contains(text, ignoreCase = true) || it.artist.orEmpty().contains(text, ignoreCase = true) ||
                it.path.orEmpty().contains(text, ignoreCase = true)
        }
    }
    val selected = remember(candidates, selectedIds) { candidates.filter { it.id in selectedIds } }
    val fields = batch.patch?.values.orEmpty()
    fun back() {
        when (batch.phase) {
            BulkTagPhase.Review -> editor.editFields()
            BulkTagPhase.Editing -> editor.reset()
            else -> onBack()
        }
    }
    PlatformBackHandler(isActive && batch.phase in listOf(BulkTagPhase.Editing, BulkTagPhase.Review), ::back)
    LaunchedEffect(batch.phase, batch.sessionId) { listState.scrollToItem(0) }
    LocalGlassLook.current.SettingsToolPage {
        LazyColumn(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars).imePadding(),
            state = listState,
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "header") { SettingsPageHeader(stringResource(Res.string.bulk_tags_title), backLabel, ::back) }
            if (batch.phase == BulkTagPhase.Idle) {
                item { FeatureHint(stringResource(Res.string.bulk_tags_select_hint, BulkTagEditor.MAX_TRACKS)) }
                item {
                    SearchField(query, { query = it }, stringResource(Res.string.bulk_tags_search),
                        stringResource(Res.string.search_clear), Modifier.padding(horizontal = pageInset))
                }
                item {
                    SettingsGroup(Modifier.padding(horizontal = pageInset)) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            AppText(pluralStringResource(Res.plurals.bulk_tags_selected, selected.size, selected.size),
                                AppTheme.typography.headline, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                            val union = (selectedIds + shown.map { it.id }).distinct()
                            ActionButton(stringResource(Res.string.bulk_tags_select_shown, shown.size), {
                                selectedIds = union
                                selectionFailed = false
                            }, Modifier.fillMaxWidth(), enabled = shown.isNotEmpty() && union.size <= BulkTagEditor.MAX_TRACKS && union != selectedIds)
                            if (union.size > BulkTagEditor.MAX_TRACKS) AppText(
                                stringResource(Res.string.bulk_tags_select_limit, BulkTagEditor.MAX_TRACKS),
                                AppTheme.typography.footnote, color = AppTheme.colors.secondaryLabel)
                            if (selectedIds.isNotEmpty()) ActionButton(stringResource(Res.string.bulk_tags_select_none), {
                                selectedIds = emptyList()
                            }, Modifier.fillMaxWidth())
                            ActionButton(stringResource(Res.string.bulk_tags_read), {
                                selectionFailed = !editor.prepare(selected)
                            }, Modifier.fillMaxWidth(), enabled = selected.isNotEmpty())
                            if (selectionFailed) AppText(stringResource(Res.string.bulk_tags_selection_changed), AppTheme.typography.body)
                        }
                    }
                }
                if (shown.isEmpty()) item { FeatureHint(stringResource(Res.string.bulk_tags_empty)) }
                items(shown, key = { "choose-${it.id}" }) { track ->
                    val checked = track.id in selectedIds
                    SettingsGroup(Modifier.padding(horizontal = pageInset)) {
                        SettingsToggleRow(track.title, checked, { value ->
                            selectedIds = if (value) (selectedIds + track.id).distinct() else selectedIds - track.id
                            selectionFailed = false
                        }, subtitle = listOfNotNull(track.artist, track.path).joinToString("\n"),
                            enabled = checked || selected.size < BulkTagEditor.MAX_TRACKS)
                    }
                }
            } else {
                item {
                    SettingsGroup(Modifier.padding(horizontal = pageInset)) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            val heading = when (batch.phase) {
                                BulkTagPhase.Reading -> Res.string.bulk_tags_reading
                                BulkTagPhase.Editing -> Res.string.bulk_tags_fields
                                BulkTagPhase.Review -> Res.string.bulk_tags_review
                                BulkTagPhase.Saving -> Res.string.bulk_tags_saving
                                BulkTagPhase.AwaitingPermission -> Res.string.bulk_tags_permission
                                else -> Res.string.bulk_tags_results
                            }
                            AppText(stringResource(heading), AppTheme.typography.title3,
                                modifier = Modifier.semantics { heading(); liveRegion = LiveRegionMode.Polite })
                            when (batch.phase) {
                                BulkTagPhase.Reading, BulkTagPhase.Saving, BulkTagPhase.AwaitingPermission -> {
                                    val complete = batch.items.count { row ->
                                        row.status !in listOf(BulkTagItemStatus.Pending, BulkTagItemStatus.Reading, BulkTagItemStatus.Saving) &&
                                            (batch.phase == BulkTagPhase.Reading || row.status != BulkTagItemStatus.Ready)
                                    }
                                    AppText(stringResource(Res.string.bulk_tags_progress, complete, batch.items.size), AppTheme.typography.body)
                                    AppText(stringResource(Res.string.bulk_tags_background_hint), AppTheme.typography.footnote,
                                        color = AppTheme.colors.secondaryLabel)
                                    ActionButton(stringResource(if (batch.stopRequested) Res.string.bulk_tags_stopping else Res.string.bulk_tags_stop),
                                        editor::stop, Modifier.fillMaxWidth(), enabled = !batch.stopRequested)
                                }
                                BulkTagPhase.Editing -> {
                                    AppText(stringResource(Res.string.bulk_tags_fields_hint), AppTheme.typography.body)
                                    ActionButton(stringResource(Res.string.bulk_tags_review), { editor.review(BulkTagPatch(fields)) },
                                        Modifier.fillMaxWidth(), enabled = fields.isNotEmpty())
                                }
                                BulkTagPhase.Review -> {
                                    AppText(stringResource(Res.string.bulk_tags_review_hint), AppTheme.typography.body)
                                    AppText(stringResource(Res.string.bulk_tags_review_summary, batch.readyCount, batch.unchangedCount,
                                        batch.items.size - batch.readyCount - batch.unchangedCount), AppTheme.typography.subheadline)
                                    if (batch.items.any { it.status == BulkTagItemStatus.Invalid }) {
                                        AppText(stringResource(Res.string.tags_invalid), AppTheme.typography.body)
                                    }
                                    if (batch.readyCount == 0 && batch.unchangedCount == batch.items.size) {
                                        AppText(stringResource(Res.string.bulk_tags_no_changes), AppTheme.typography.body)
                                    }
                                    ActionButton(pluralStringResource(Res.plurals.bulk_tags_save, batch.readyCount, batch.readyCount),
                                        { editor.confirm() }, Modifier.fillMaxWidth(), enabled = batch.canSave)
                                    ActionButton(stringResource(Res.string.bulk_tags_edit_fields), { editor.editFields() }, Modifier.fillMaxWidth())
                                }
                                BulkTagPhase.Finished -> {
                                    AppText(stringResource(Res.string.bulk_tags_result_summary, batch.savedCount, batch.unchangedCount,
                                        batch.items.size - batch.savedCount - batch.unchangedCount), AppTheme.typography.body)
                                    ActionButton(stringResource(Res.string.bulk_tags_new), { editor.reset() }, Modifier.fillMaxWidth())
                                }
                                else -> Unit
                            }
                        }
                    }
                }
                if (batch.recoveryRequired) item {
                    TagRecoveryPanel(nativeEditor, refreshKey = batch.sessionId.toInt(), onRecoveryArchived = { editor.reset() })
                }
                if (batch.phase == BulkTagPhase.Editing) {
                    items(BulkTagField.entries, key = { "field-${it.name}" }) { field ->
                        val checked = field in fields
                        val originals = batch.items.mapNotNull { it.original }.map(field::valueOf).distinct()
                        val common = originals.singleOrNull()
                        SettingsGroup(Modifier.padding(horizontal = pageInset)) {
                            Column(Modifier.fillMaxWidth()) {
                                val label = stringResource(field.label)
                                SettingsToggleRow(label, checked, { value ->
                                    editor.setFields(BulkTagPatch(if (value) fields + (field to common.orEmpty()) else fields - field))
                                }, subtitle = stringResource(if (checked) Res.string.bulk_tags_apply_value else Res.string.bulk_tags_keep_value))
                                if (checked) {
                                    FormField(fields[field].orEmpty(), { editor.setFields(BulkTagPatch(fields + (field to it))) }, label,
                                        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp))
                                    if (common == null) AppText(stringResource(Res.string.bulk_tags_mixed), AppTheme.typography.footnote,
                                        color = AppTheme.colors.secondaryLabel, modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp))
                                }
                            }
                        }
                    }
                    item {
                        ActionButton(stringResource(Res.string.bulk_tags_review), { editor.review(BulkTagPatch(fields)) },
                            Modifier.fillMaxWidth().padding(horizontal = pageInset, vertical = 8.dp), enabled = fields.isNotEmpty())
                    }
                }
                val rows = if (batch.phase == BulkTagPhase.Editing) batch.items.filter { it.status != BulkTagItemStatus.Ready } else batch.items
                items(rows, key = { "result-${it.track.id}" }) { row ->
                    BulkTagResultRow(row, batch.phase, fields.keys)
                }
            }
        }
    }
}

@Composable
private fun BulkTagResultRow(row: BulkTagItem, phase: BulkTagPhase, fields: Set<BulkTagField>) {
    val status = stringResource(when (row.status) {
        BulkTagItemStatus.Pending -> Res.string.bulk_tags_status_waiting
        BulkTagItemStatus.Reading -> Res.string.bulk_tags_reading
        BulkTagItemStatus.Ready -> if (phase == BulkTagPhase.Reading) Res.string.bulk_tags_status_loaded else Res.string.bulk_tags_status_ready
        BulkTagItemStatus.Unchanged -> Res.string.bulk_tags_status_unchanged
        BulkTagItemStatus.Invalid -> Res.string.bulk_tags_status_invalid
        BulkTagItemStatus.Saving -> Res.string.tags_saving
        BulkTagItemStatus.Saved -> Res.string.bulk_tags_status_saved
        BulkTagItemStatus.ReadFailed -> Res.string.tags_read_failed
        BulkTagItemStatus.SourceChanged -> Res.string.bulk_tags_status_changed
        BulkTagItemStatus.PermissionDenied -> Res.string.bulk_tags_status_denied
        BulkTagItemStatus.RecoveryRequired -> Res.string.bulk_tags_status_recovery
        BulkTagItemStatus.Failed -> Res.string.bulk_tags_status_failed
        BulkTagItemStatus.NotAttempted -> Res.string.bulk_tags_status_skipped
        BulkTagItemStatus.Interrupted -> Res.string.bulk_tags_status_interrupted
    })
    val original = row.original
    val edited = row.edited
    val changes = if (phase == BulkTagPhase.Review && original != null && edited != null) {
        fields.mapNotNull { field ->
            val before = field.valueOf(original)
            val after = field.valueOf(edited)
            if (before == after) null else stringResource(Res.string.bulk_tags_change, stringResource(field.label),
                before.ifEmpty { stringResource(Res.string.bulk_tags_blank) }, after.ifEmpty { stringResource(Res.string.bulk_tags_remove_value) })
        }
    } else emptyList()
    SettingsGroup(Modifier.padding(horizontal = pageInset)) {
        ListRow(title = row.track.title, subtitle = (listOf(row.track.path ?: row.track.uri, status) + changes).joinToString("\n"),
            fullText = true, onClick = null)
    }
}

private val BulkTagField.label: StringResource
    get() = when (this) {
        BulkTagField.Title -> Res.string.tags_title
        BulkTagField.Artist -> Res.string.tags_artist
        BulkTagField.Album -> Res.string.tags_album
        BulkTagField.AlbumArtist -> Res.string.tags_album_artist
        BulkTagField.TrackNumber -> Res.string.tags_track
        BulkTagField.DiscNumber -> Res.string.tags_disc
        BulkTagField.Date -> Res.string.tags_date
    }
