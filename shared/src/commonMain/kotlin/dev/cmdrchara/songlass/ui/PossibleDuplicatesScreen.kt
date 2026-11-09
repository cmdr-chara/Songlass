package dev.cmdrchara.songlass.ui

import kotlinx.coroutines.launch
import dev.cmdrchara.songlass.designsystem.icons.AppIcons
import dev.cmdrchara.songlass.designsystem.SheetAction
import dev.cmdrchara.songlass.designsystem.IconButton
import dev.cmdrchara.songlass.designsystem.ActionSheet
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.cmdrchara.songlass.core.library.PossibleDuplicates
import dev.cmdrchara.songlass.core.model.Track
import dev.cmdrchara.songlass.designsystem.BackPageTitle
import dev.cmdrchara.songlass.designsystem.foundation.AppText
import dev.cmdrchara.songlass.designsystem.foundation.formatDuration
import dev.cmdrchara.songlass.designsystem.theme.AppTheme
import dev.cmdrchara.songlass.shared.resources.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource

@Composable
fun PossibleDuplicatesScreen(state: AppState, currentTrackId: String?, backLabel: String, contentPadding: PaddingValues) {
    val library = state.library
    val deleter = LocalTrackDeleter.current
    val scope = rememberCoroutineScope()
    var deleteTarget by remember { mutableStateOf<Track?>(null) }
    var confirmingDelete by remember { mutableStateOf(false) }
    var deleteFailed by remember { mutableStateOf(false) }
    // Screen-owned work: a rescan replaces the snapshot; leaving cancels the result delivery.
    val groups by produceState<List<List<Track>>?>(null, library) {
        value = null
        value = withContext(Dispatchers.Default) { PossibleDuplicates.find(library.tracks) }
    }
    LazyColumn(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars), contentPadding = contentPadding) {
        item { BackPageTitle(stringResource(Res.string.duplicates_title), backLabel, state::goBack) }
        item {
            AppText(stringResource(Res.string.duplicates_hint), AppTheme.typography.subheadline,
                color = AppTheme.colors.secondaryLabel, modifier = Modifier.fillMaxWidth().padding(horizontal = pageInset, vertical = 12.dp))
        }
        val result = groups
        if (result.isNullOrEmpty()) item {
            AppText(stringResource(if (result == null) Res.string.duplicates_scanning else Res.string.duplicates_empty),
                AppTheme.typography.body, modifier = Modifier.padding(horizontal = pageInset, vertical = 24.dp))
        }
        result.orEmpty().forEach { group ->
            item(key = "duplicates.group.${group.first().id}") {
                SectionTitle(stringResource(Res.string.duplicates_copies, group.size))
            }
            itemsIndexed(group, key = { _, track -> track.id }) { index, track ->
                TrackRow(track, track.id == currentTrackId, onMore = { state.openMenu(track) }) {
                    state.tapTrack(group, index)
                }
                AppText(listOfNotNull(track.album, track.path ?: stringResource(Res.string.duplicates_unknown_path),
                    formatDuration(track.durationMs)).joinToString(" · "), AppTheme.typography.footnote,
                    color = AppTheme.colors.secondaryLabel,
                    modifier = Modifier.fillMaxWidth().padding(start = pageInset, end = pageInset, bottom = if (deleter == null) 12.dp else 0.dp))
                if (deleter != null) {
                    Box(Modifier.fillMaxWidth().padding(horizontal = pageInset, vertical = 2.dp)) {
                        IconButton(
                            icon = AppIcons.Trash,
                            contentDescription = stringResource(Res.string.duplicates_delete),
                            onClick = { deleteFailed = false; deleteTarget = track; confirmingDelete = true },
                            modifier = Modifier.align(Alignment.CenterEnd),
                        )
                    }
                }
            }
        }
        if (deleteFailed) item(key = "duplicates.delete-failed") {
            AppText(stringResource(Res.string.duplicates_delete_failed), AppTheme.typography.footnote,
                color = AppTheme.colors.accent,
                modifier = Modifier.fillMaxWidth().padding(horizontal = pageInset, vertical = 8.dp))
        }
    }
    ActionSheet(
        visible = confirmingDelete,
        title = stringResource(Res.string.duplicates_delete_title),
        subtitle = stringResource(Res.string.duplicates_delete_hint),
        actions = listOf(
            SheetAction(stringResource(Res.string.duplicates_delete), AppIcons.Trash, onClick = {
                // The host may dismiss (and clear confirmingDelete) before invoking this action, so
                // the pending track lives in its own state until the action consumes it.
                val track = deleteTarget
                confirmingDelete = false
                deleteTarget = null
                if (track != null) {
                    scope.launch {
                        if (deleter?.delete(listOf(track)) == true) state.requestLibraryRefresh() else deleteFailed = true
                    }
                }
            }),
        ),
        cancelLabel = stringResource(Res.string.action_cancel),
        // Keep the target: the sheet host may dismiss before invoking the action.
        onDismiss = { confirmingDelete = false },
    )
}
