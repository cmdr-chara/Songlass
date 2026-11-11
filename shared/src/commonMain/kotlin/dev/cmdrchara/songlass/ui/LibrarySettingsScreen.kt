package dev.cmdrchara.songlass.ui

import dev.cmdrchara.songlass.designsystem.foundation.asStable
import dev.cmdrchara.songlass.designsystem.foundation.StableList
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.cmdrchara.songlass.AppGraph
import dev.cmdrchara.songlass.core.history.PlayCountRule
import dev.cmdrchara.songlass.core.library.LibraryFilter
import dev.cmdrchara.songlass.core.library.LibraryFolderOption
import dev.cmdrchara.songlass.core.library.Ratings
import dev.cmdrchara.songlass.core.settings.SettingsTarget
import dev.cmdrchara.songlass.core.settings.AlbumLayout
import dev.cmdrchara.songlass.designsystem.*
import dev.cmdrchara.songlass.designsystem.foundation.AppIcon
import dev.cmdrchara.songlass.designsystem.foundation.AppText
import dev.cmdrchara.songlass.designsystem.icons.AppIcons
import dev.cmdrchara.songlass.designsystem.theme.AppTheme
import dev.cmdrchara.songlass.shared.resources.*
import org.jetbrains.compose.resources.pluralStringResource
import dev.cmdrchara.songlass.theme.liquidglass.LocalGlassLook
import org.jetbrains.compose.resources.stringResource

@Composable
fun LibrarySettingsScreen(graph: AppGraph, onBack: () -> Unit, onPickDuration: () -> Unit, onRestoreDefaults: (dev.cmdrchara.songlass.core.settings.SettingsArea) -> Unit, contentPadding: PaddingValues, backLabel: String, searchFocus: SettingsFocusRequest? = null, searchResultOrigin: Boolean = true) {
    val preferences by graph.settings.state.collectAsState()
    val refreshFailure by graph.libraryRefreshFailure.collectAsState()
    val loading by graph.isLibraryLoading.collectAsState()
    val listState = rememberLazyListState()
    val tracks by graph.allTracks.collectAsState()
    val library by graph.library.collectAsState()
    val filter = preferences.libraryFilter
    val folders = remember(tracks, filter.excludedFolders) {
        LibraryFilter.folderTree(tracks, filter.excludedFolders - LibraryFilter.defaultExclusions)
    }
    var expanded by remember(tracks) { mutableStateOf(folders.map { it.path }.toSet()) }
    // Advanced stays collapsed until the user opens it or a settings search lands inside it.
    var advancedOpen by remember { mutableStateOf(false) }
    val advancedTargets = setOf(SettingsTarget.MinimumDuration, SettingsTarget.MinimumRating,
        SettingsTarget.PlayCountRule, SettingsTarget.AlbumLayout, SettingsTarget.ResumeOverrides)
    LaunchedEffect(searchFocus) { if (searchFocus != null && searchFocus.target in advancedTargets) advancedOpen = true }
    val targetIndex = when (searchFocus?.target) {
        SettingsTarget.ExcludedFolders -> 2
        SettingsTarget.MinimumDuration, SettingsTarget.MinimumRating -> 4
        SettingsTarget.PlayCountRule -> 5
        SettingsTarget.AlbumLayout -> 6
        SettingsTarget.ResumeOverrides -> 7
        else -> null
    }
    val durations = LibraryFilter.durationChoicesMs
    val durationLabels = durations.map { duration ->
        if (duration == 0L) stringResource(Res.string.library_all_durations)
        else stringResource(Res.string.library_duration_seconds, (duration / 1000).toInt())
    }
    val ratingLabels = (0..Ratings.MAX_STARS).map { stars ->
        if (stars == 0) stringResource(Res.string.min_rating_any)
        else pluralStringResource(Res.plurals.min_rating_stars, stars, stars)
    }
    var ratingPicker by remember { mutableStateOf(false) }
    val searchReveal = SettingsSearchScroll(searchFocus, listState, targetIndex)
LocalGlassLook.current.SettingsPage {
        LazyColumn(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars).then(searchReveal), state = listState, contentPadding = contentPadding) {
        item { LocalGlassLook.current.SettingsPageTitle(stringResource(Res.string.library_settings),
            if (searchFocus == null || !searchResultOrigin) backLabel else stringResource(Res.string.settings_search_results), onBack, Modifier) }
        item { LibraryHint(stringResource(Res.string.library_filter_count, library.tracks.size, tracks.size)) }
        item(key = "rescan") {
            LocalGlassLook.current.SettingsGroupFragment(SettingsGroupPosition.Single, Modifier.padding(horizontal = pageInset)) {
                ListRow(
                    title = stringResource(Res.string.library_rescan),
                    subtitle = if (loading) stringResource(Res.string.library_scanning) else null,
                    leading = { AppIcon(AppIcons.Library, contentDescription = null, size = 24.dp, tint = AppTheme.colors.accent) },
                    onClick = if (loading) null else graph::requestLibraryRefresh,
                )
            }
        }
        item {
            SettingsSearchAnchor(SettingsTarget.ExcludedFolders, searchFocus) {
                SettingsPageSection(stringResource(Res.string.library_excluded_folders))
            }
        }
        if (folders.isEmpty()) item {
            Column {
                LibraryHint(stringResource(Res.string.library_exclusions_hint))
                LibraryHint(stringResource(Res.string.library_no_folders))
            }
        }
        else item {
            SettingsGroup(Modifier.padding(horizontal = pageInset)) {
                SettingsGroupHint(stringResource(Res.string.library_exclusions_hint))
                @Composable fun folderRow(folder: LibraryFolderOption, depth: Int) {
                    val path = folder.path
                    val parentExcluded = filter.excludedFolders.any { path != it && path.startsWith("$it/") }
                    val count = pluralStringResource(Res.plurals.songs_count, folder.trackCount, folder.trackCount)
                    val children = if (folder.children.isNotEmpty()) pluralStringResource(Res.plurals.library_subfolders, folder.children.size, folder.children.size) else null
                    val subtitle = if (parentExcluded) stringResource(Res.string.library_parent_excluded)
                        else listOfNotNull(count, children).joinToString(" · ")
                    FolderChoiceRow(
                        FolderChoice(folder.name, subtitle, if (folder.children.isEmpty()) null else path in expanded,
                            parentExcluded || path in filter.excludedFolders, !parentExcluded,
                            stringResource(if (path in expanded) Res.string.library_collapse_folder else Res.string.library_expand_folder, folder.name),
                            stringResource(Res.string.library_exclude_folder, path)),
                        onExpand = { expanded = if (path in expanded) expanded - path else expanded + path },
                        onExcludedChange = { graph.settings.setFolderExcluded(path, it) },
                        modifier = Modifier.padding(start = (depth * 16).coerceAtMost(48).dp),
                    )
                    if (path in expanded) folder.children.forEach { folderRow(it, depth + 1) }
                }
                folders.forEach { folderRow(it, 0) }
            }
        }
        item(key = "advanced") {
            LocalGlassLook.current.SettingsGroupFragment(SettingsGroupPosition.Single, Modifier.padding(horizontal = pageInset)) {
                ListRow(
                    title = stringResource(Res.string.library_advanced),
                    subtitle = if (advancedOpen) null else stringResource(Res.string.library_advanced_hint),
                    leading = { AppIcon(AppIcons.More, contentDescription = null, size = 24.dp, tint = AppTheme.colors.accent) },
                    trailing = { SettingsNavChevron() },
                    onClick = { advancedOpen = !advancedOpen },
                )
            }
        }
        if (advancedOpen) {
        item {
            LocalGlassLook.current.SettingsGroupFragment(SettingsGroupPosition.First, Modifier.padding(horizontal = pageInset)) {
                SettingsSearchAnchor(SettingsTarget.MinimumDuration, searchFocus) {
                    ListRow(
                        title = stringResource(Res.string.library_minimum_duration),
                        subtitle = durationLabels[durations.indexOf(filter.minimumDurationMs)],
                        leading = { AppIcon(AppIcons.Clock, contentDescription = null, size = 24.dp, tint = AppTheme.colors.accent) },
                        trailing = { SettingsNavChevron() },
                        onClick = onPickDuration,
                    )
                }
                SettingsSearchAnchor(SettingsTarget.MinimumRating, searchFocus) {
                    ListRow(
                        title = stringResource(Res.string.min_rating_title),
                        subtitle = ratingLabels[filter.minimumRating.coerceIn(0, Ratings.MAX_STARS)],
                        leading = { AppIcon(AppIcons.StarFilled, contentDescription = null, size = 24.dp, tint = AppTheme.colors.accent) },
                        trailing = { SettingsNavChevron() },
                        onClick = { ratingPicker = true },
                    )
                }
            }
        }
        item { SettingsPageSection(stringResource(Res.string.library_counting_title)) }
        item {
            SettingsSearchAnchor(SettingsTarget.PlayCountRule, searchFocus) {
                SettingsGroup(Modifier.padding(horizontal = pageInset).selectableGroup()) {
                    PlayCountRule.entries.forEach { rule ->
                        SettingsChoiceRow(playCountRuleLabel(rule), preferences.playCountRule == rule,
                            { graph.settings.setPlayCountRule(rule) })
                    }
                    SettingsGroupHint(stringResource(Res.string.library_counting_hint))
                }
            }
        }
        item { SettingsPageSection(stringResource(Res.string.library_album_layout)) }
        item {
            SettingsSearchAnchor(SettingsTarget.AlbumLayout, searchFocus) {
                SegmentedControl(
                    AlbumLayout.entries.map { stringResource(if (it == AlbumLayout.Grid) Res.string.library_layout_grid else Res.string.library_layout_list) },
                    preferences.albumLayout.ordinal, { graph.settings.setAlbumLayout(AlbumLayout.entries[it]) },
                    Modifier.padding(horizontal = pageInset).heightIn(min = 48.dp))
            }
        }
        item { ResumeOverridesSettingsSection(graph, preferences, searchFocus) }
        }
        if (refreshFailure != null) item {
            LibraryRefreshNotice(refreshFailure, loading, graph::requestLibraryRefresh)
        }
        item(key = "restore-defaults") { RestoreDefaultsButton(dev.cmdrchara.songlass.core.settings.SettingsArea.Library, onRestoreDefaults) }
    }
    }
    // Drawn by the look in its own window, so it stays above the bottom bar without a global host.
    MinimumRatingMenu(
        visible = ratingPicker,
        selected = filter.minimumRating,
        labels = ratingLabels.asStable(),
        onSelect = graph.settings::setMinimumRating,
        onDismiss = { ratingPicker = false },
    )
}

/** Page-local picker for the star threshold; the current value stays readable in the row. */
@Composable
private fun MinimumRatingMenu(
    visible: Boolean,
    selected: Int,
    labels: StableList<String>,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    ActionSheet(
        visible = visible,
        title = stringResource(Res.string.min_rating_title),
        subtitle = stringResource(Res.string.min_rating_hint),
        actions = labels.mapIndexed { stars, label ->
            SheetAction(label, if (stars == selected) AppIcons.Checkmark else null) {
                onSelect(stars)
                onDismiss()
            }
        },
        cancelLabel = stringResource(Res.string.action_cancel),
        onDismiss = onDismiss,
    )
}

@Composable
internal fun playCountRuleLabel(rule: PlayCountRule): String = stringResource(when (rule) {
    PlayCountRule.ThirtySecondsOrHalf -> Res.string.library_counting_default
    PlayCountRule.Half -> Res.string.library_counting_half
    PlayCountRule.NearlyAll -> Res.string.library_counting_nearly_all
})

/** Hosted above the scaffold so the bottom bar cannot cover sheet actions. */
@Composable
fun LibraryDurationMenu(state: AppState) {
    val preferences by state.settings.state.collectAsState()
    val durations = LibraryFilter.durationChoicesMs
    val durationLabels = durations.map { duration ->
        if (duration == 0L) stringResource(Res.string.library_all_durations)
        else stringResource(Res.string.library_duration_seconds, (duration / 1000).toInt())
    }
    ActionSheet(
        visible = state.isLibraryDurationPickerOpen,
        title = stringResource(Res.string.library_minimum_duration),
        subtitle = stringResource(Res.string.library_duration_hint),
        artwork = null,
        actions = durations.mapIndexed { index, duration ->
            SheetAction(durationLabels[index], if (preferences.libraryFilter.minimumDurationMs == duration) AppIcons.Checkmark else null) {
                state.settings.setMinimumDuration(duration)
            }
        },
        cancelLabel = stringResource(Res.string.action_cancel),
        onDismiss = state::closeLibraryDurationPicker,
    )
}

@Composable
private fun LibraryHint(text: String) {
    AppText(text, AppTheme.typography.footnote, color = AppTheme.colors.secondaryLabel,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp))
}
