package dev.cmdrchara.songlass.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import dev.cmdrchara.songlass.AppGraph
import dev.cmdrchara.songlass.LibrarySnapshotUnavailableException
import dev.cmdrchara.songlass.core.backup.BackupPreview
import dev.cmdrchara.songlass.core.backup.BackupPreviewChangedException
import dev.cmdrchara.songlass.core.backup.PrivacySetting
import dev.cmdrchara.songlass.core.settings.SettingsTarget
import dev.cmdrchara.songlass.designsystem.*
import dev.cmdrchara.songlass.designsystem.icons.AppIcons
import dev.cmdrchara.songlass.designsystem.foundation.AppText
import dev.cmdrchara.songlass.designsystem.theme.AppTheme
import dev.cmdrchara.songlass.shared.resources.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import dev.cmdrchara.songlass.theme.liquidglass.LocalGlassLook
import org.jetbrains.compose.resources.stringResource

private enum class BackupNotice { None, Saved, Restored, Failed, Invalid, PreviewChanged, LibraryUnavailable, Interrupted }

/** The file is validated and previewed before an explicit replacement of app data. */
@Composable
fun BackupScreen(
    graph: AppGraph,
    onBack: () -> Unit,
    contentPadding: PaddingValues,
    searchFocus: SettingsFocusRequest? = null,
    background: (@Composable () -> Unit)? = null,
    isActive: Boolean = true,
) {
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val searchReveal = SettingsSearchScroll(searchFocus, listState, if (searchFocus?.target == SettingsTarget.Backup) 0 else null)
    val restoring by graph.isRestoringBackup.collectAsState()
    val scanning by graph.isLibraryLoading.collectAsState()
    val completeScan by graph.hasCompleteLibraryScan.collectAsState()
    val libraryFailure by graph.libraryRefreshFailure.collectAsState()
    val hasAccess by graph.source.hasAccess.collectAsState()
    val libraryReady = !scanning && completeScan && libraryFailure == null && hasAccess && graph.isLibraryReadyForBackup()
    var busy by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf(BackupNotice.None) }
    var preview by remember { mutableStateOf<BackupPreview?>(null) }
    var source by remember { mutableStateOf<String?>(null) }
    var confirming by remember { mutableStateOf(false) }
    var omittedLyrics by remember { mutableStateOf(false) }
    LaunchedEffect(libraryReady) { if (!libraryReady) confirming = false }
    fun readPreview(text: String) {
        busy = true
        source = text
        confirming = false
        scope.launch {
            try {
                preview = withContext(Dispatchers.Default) { graph.previewBackup(text) }
                notice = BackupNotice.None
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: LibrarySnapshotUnavailableException) {
                notice = BackupNotice.LibraryUnavailable
                preview = null
                // Keep the selected document so it can be reviewed once a complete scan succeeds.
            } catch (_: Exception) { notice = BackupNotice.Invalid; preview = null; source = null }
            finally { busy = false }
        }
    }
    val importer = rememberBackupImporter { result ->
        when (result) {
            is BackupFileImport.Loaded -> readPreview(result.text)
            BackupFileImport.Cancelled -> busy = false
            is BackupFileImport.Failed -> { busy = false; notice = BackupNotice.Invalid }
        }
    }
    val exporter = rememberBackupExporter { result ->
        busy = false
        notice = when (result) {
            BackupFileExport.Saved -> BackupNotice.Saved
            BackupFileExport.Cancelled -> BackupNotice.None
            BackupFileExport.Interrupted -> BackupNotice.Interrupted
            BackupFileExport.Failed -> BackupNotice.Failed
        }
    }
    val working = busy || restoring
    // Keep this owner and both document launchers composed throughout chooser and IO work.
    PlatformBackHandler(isActive && working) { }
    fun startExport() {
        if (!isActive || busy || restoring) return
        val export = exporter ?: return
        if (!graph.isLibraryReadyForBackup()) { notice = BackupNotice.LibraryUnavailable; return }
        busy = true; notice = BackupNotice.None
        scope.launch {
            try {
                val archive = withContext(Dispatchers.Default) { graph.exportBackup() }
                omittedLyrics = archive.omittedLyrics > 0
                export("Songlass-backup.songlass", archive.text)
            } catch (cancelled: CancellationException) { busy = false; throw cancelled }
            catch (_: LibrarySnapshotUnavailableException) { busy = false; notice = BackupNotice.LibraryUnavailable }
            catch (_: Exception) { busy = false; notice = BackupNotice.Failed }
        }
    }
    fun startImport() {
        if (!isActive || busy || restoring) return
        val requestImport = importer ?: return
        if (!graph.isLibraryReadyForBackup()) { notice = BackupNotice.LibraryUnavailable; return }
        busy = true; notice = BackupNotice.None
        preview = null; source = null; confirming = false
        requestImport()
    }
    // Presentation is stable while the first scan/Activity-result registration completes.
    // Loading disables actions inside the sheet instead of flashing a different page.
    val compact = background != null &&
        notice == BackupNotice.None && !omittedLyrics && preview == null && source == null && !confirming
    if (compact) {
        Box(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize().clearAndSetSemantics { }) { background?.invoke() }
            PlaybackToolsSheet(
                visible = isActive,
                title = stringResource(Res.string.backup_title),
                subtitle = when {
                    working -> stringResource(Res.string.backup_busy)
                    !libraryReady -> stringResource(if (scanning) Res.string.backup_library_loading else Res.string.backup_library_unavailable)
                    importer == null || exporter == null -> stringResource(Res.string.backup_unavailable)
                    else -> null
                },
                groups = listOf(PlaybackToolGroup(null, listOf(
                    PlaybackToolRow(stringResource(Res.string.backup_export),
                        stringResource(Res.string.backup_export_summary), AppIcons.Folder, if (!working && libraryReady && exporter != null) ::startExport else null),
                    PlaybackToolRow(stringResource(Res.string.backup_import),
                        stringResource(Res.string.backup_import_summary), AppIcons.ImportFile, if (!working && libraryReady && importer != null) ::startImport else null),
                ))),
                closeLabel = stringResource(Res.string.action_cancel),
                backLabel = null,
                onBack = null,
                // Read current state: a stale dismiss callback after a row tap must not leave.
                onDismiss = { if (isActive && !busy && !restoring) onBack() },
            )
        }
    } else LocalGlassLook.current.SettingsPage {
        LazyColumn(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars).then(searchReveal), state = listState, contentPadding = contentPadding) {
        item {
            SettingsSearchAnchor(SettingsTarget.Backup, searchFocus) {
                LocalGlassLook.current.SettingsPageTitle(stringResource(Res.string.backup_title),
                    stringResource(if (searchFocus == null) Res.string.settings_title else Res.string.settings_search_results), { if (!working) onBack() }, Modifier)
            }
        }
        item { FeatureHint(stringResource(Res.string.backup_intro)) }
        if (!libraryReady) item {
            FeatureHint(stringResource(if (scanning) Res.string.backup_library_loading else Res.string.backup_library_unavailable))
            LibraryRefreshNotice(libraryFailure, scanning, graph::requestLibraryRefresh)
        }
        if (working) item { FeatureHint(stringResource(Res.string.backup_busy)) }
        if (notice != BackupNotice.None && (notice != BackupNotice.LibraryUnavailable || libraryReady)) item {
            FeatureHint(stringResource(when (notice) {
                BackupNotice.Saved -> Res.string.backup_export_success
                BackupNotice.Restored -> Res.string.backup_restore_success
                BackupNotice.Interrupted -> Res.string.backup_export_interrupted
                BackupNotice.Invalid -> Res.string.backup_invalid
                BackupNotice.PreviewChanged -> Res.string.backup_preview_changed
                BackupNotice.LibraryUnavailable -> Res.string.backup_library_unavailable
                else -> Res.string.backup_failed
            }))
        }
        if (omittedLyrics) item { FeatureHint(stringResource(Res.string.backup_omitted_lyrics)) }
        if (importer == null || exporter == null) item { FeatureHint(stringResource(Res.string.backup_unavailable)) }
        if (!working && libraryReady) {
            if (exporter != null) item {
                ActionButton(stringResource(Res.string.backup_export), ::startExport,
                    Modifier.fillMaxWidth().padding(horizontal = pageInset, vertical = 6.dp))
            }
            if (importer != null) item {
                ActionButton(stringResource(Res.string.backup_import), ::startImport,
                    Modifier.fillMaxWidth().padding(horizontal = pageInset, vertical = 6.dp))
            }
            if (preview == null && source != null) item {
                ActionButton(stringResource(Res.string.backup_review_again), { source?.let(::readPreview) },
                    Modifier.fillMaxWidth().padding(horizontal = pageInset, vertical = 6.dp))
            }
        }
        val checked = preview
        if (checked != null) {
            item { SettingsPageSection(stringResource(Res.string.backup_preview)) }
            item { FeatureHint(stringResource(Res.string.backup_preview_hint)) }
            item {
                SettingsGroup(Modifier.padding(horizontal = pageInset)) {
                    BackupCountRow(stringResource(Res.string.library_favorites), checked.counts.favorites)
                    BackupCountRow(stringResource(Res.string.backup_playlists), checked.counts.userPlaylists + checked.counts.smartPlaylists)
                    BackupCountRow(stringResource(Res.string.backup_history), checked.counts.datedPlays)
                    BackupCountRow(stringResource(Res.string.backup_profiles), checked.counts.headphoneProfiles + checked.counts.outputProfiles)
                    BackupCountRow(stringResource(Res.string.bookmark_backup_progress), checked.counts.trackProgress)
                    if (checked.unavailableTrackProgress > 0) BackupCountRow(
                        stringResource(Res.string.backup_unavailable_progress), checked.unavailableTrackProgress)
                    BackupCountRow(stringResource(Res.string.bookmark_open), checked.counts.bookmarks)
                    if (checked.unavailableBookmarks > 0) BackupCountRow(
                        stringResource(Res.string.backup_unavailable_bookmarks), checked.unavailableBookmarks)
                    BackupCountRow(stringResource(Res.string.lyrics_identity_backup_count), checked.counts.importedLyrics)
                    if (checked.unavailableImportedLyrics > 0) BackupCountRow(
                        stringResource(Res.string.lyrics_identity_backup_unavailable), checked.unavailableImportedLyrics)
                    if (checked.cueSheetsRestored > 0) BackupCountRow(
                        stringResource(Res.string.backup_cue_sheets), checked.cueSheetsRestored)
                    BackupCountRow(stringResource(Res.string.backup_matched), checked.tracks.unchanged + checked.tracks.remapped)
                    BackupCountRow(stringResource(Res.string.backup_missing), checked.tracks.missing)
                    if (checked.tracks.conflicting > 0) BackupCountRow(stringResource(Res.string.backup_conflicting), checked.tracks.conflicting)
                }
            }
            if (checked.unavailableTrackProgress > 0 || checked.unavailableBookmarks > 0) item {
                FeatureHint(stringResource(Res.string.backup_unavailable_markers_hint))
            }
            if (checked.unavailableImportedLyrics > 0) item {
                FeatureHint(stringResource(Res.string.lyrics_identity_backup_hint))
            }
            if (checked.tracks.missing > 0) item { FeatureHint(stringResource(Res.string.backup_missing_hint)) }
            if (checked.tracks.conflicting > 0) item { FeatureHint(stringResource(Res.string.backup_conflict_hint)) }
            if (checked.cueSheetsSkipped > 0) item {
                FeatureHint(stringResource(Res.string.backup_cue_skipped, checked.cueSheetsSkipped))
            }
            // A hostile backup must not silently reverse a privacy opt-out: name every changed
            // network feature before the restore button and its confirmation. One list item keeps
            // the warning compact so it cannot push the restore action below the fold by itself.
            if (checked.privacyRelevantChanges.isNotEmpty()) item {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    FeatureHint(stringResource(Res.string.backup_privacy_hint))
                    checked.privacyRelevantChanges.forEach { change ->
                        val feature = stringResource(when (change.setting) {
                            PrivacySetting.AmllLyrics -> Res.string.backup_privacy_amll
                            PrivacySetting.LrclibLyrics -> Res.string.backup_privacy_lrclib
                            PrivacySetting.OnlineArtwork -> Res.string.backup_privacy_artwork
                            PrivacySetting.OnlineArtworkWifiOnly -> Res.string.backup_privacy_artwork_wifi_only
                        })
                        BackupPrivacyBullet(stringResource(
                            if (change.restoredEnabled) Res.string.backup_privacy_enabled
                            else Res.string.backup_privacy_disabled,
                            feature,
                        ))
                    }
                }
            }
            if (!working && libraryReady) {
                if (!confirming) item {
                    ActionButton(stringResource(Res.string.backup_restore), { confirming = true },
                        Modifier.fillMaxWidth().padding(horizontal = pageInset, vertical = 6.dp))
                } else {
                    item { SettingsPageSection(stringResource(Res.string.backup_confirm_title)) }
                    item { FeatureHint(stringResource(Res.string.backup_confirm_hint)) }
                    item {
                        ActionButton(stringResource(Res.string.backup_restore), {
                            val text = source ?: return@ActionButton
                            if (!graph.isLibraryReadyForBackup()) {
                                confirming = false; notice = BackupNotice.LibraryUnavailable
                                return@ActionButton
                            }
                            busy = true; confirming = false; notice = BackupNotice.None
                            scope.launch {
                                try { graph.restoreBackup(text, checked); notice = BackupNotice.Restored; preview = null; source = null }
                                catch (cancelled: CancellationException) { throw cancelled }
                                catch (changed: BackupPreviewChangedException) {
                                    preview = changed.preview
                                    notice = BackupNotice.PreviewChanged
                                }
                                catch (_: LibrarySnapshotUnavailableException) { notice = BackupNotice.LibraryUnavailable }
                                catch (_: Exception) { notice = BackupNotice.Failed }
                                finally { busy = false }
                            }
                        }, Modifier.fillMaxWidth().padding(horizontal = pageInset, vertical = 6.dp))
                    }
                    item {
                        ActionButton(stringResource(Res.string.backup_cancel), { confirming = false },
                            Modifier.fillMaxWidth().padding(horizontal = pageInset, vertical = 6.dp))
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun BackupCountRow(title: String, count: Int) {
    ListRow(title, trailing = { AppText(count.toString(), AppTheme.typography.body) })
}

/**
 * One compact line under the privacy lead-in. The bullet is decorative, not copy, so it is
 * excluded from semantics and keeps wrapped lines aligned with the sentence above.
 */
@Composable
private fun BackupPrivacyBullet(text: String) {
    Row(
        Modifier.fillMaxWidth().padding(
            start = pageInset + 4.dp, end = pageInset + 4.dp, top = 2.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        AppText("•", AppTheme.typography.footnote, color = AppTheme.colors.secondaryLabel,
            modifier = Modifier.clearAndSetSemantics { })
        AppText(text, AppTheme.typography.footnote, color = AppTheme.colors.secondaryLabel,
            modifier = Modifier.weight(1f))
    }
}
