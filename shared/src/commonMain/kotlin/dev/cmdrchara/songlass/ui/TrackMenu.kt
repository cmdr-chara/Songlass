package dev.cmdrchara.songlass.ui

import dev.cmdrchara.songlass.designsystem.foundation.StableList
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.cmdrchara.songlass.core.library.Ratings
import dev.cmdrchara.songlass.core.model.Track
import dev.cmdrchara.songlass.core.playback.PlaybackController
import dev.cmdrchara.songlass.core.player.PlayerStatus
import dev.cmdrchara.songlass.designsystem.foundation.formatDuration
import dev.cmdrchara.songlass.core.sound.DefaultSoundTarget
import dev.cmdrchara.songlass.designsystem.ActionSheet
import dev.cmdrchara.songlass.designsystem.SheetAction
import dev.cmdrchara.songlass.designsystem.icons.AppIcons
import dev.cmdrchara.songlass.shared.resources.*
import org.jetbrains.compose.resources.stringResource

/** Frequent actions stay on the first page; secondary actions share the existing sheet host. */
@Composable
fun TrackMenu(state: AppState, favoriteIds: StableList<String>) {
    val supportsDefaultSounds = DefaultSoundSheet(state)
    // Keep the last track and page while the sheet animates out.
    var lastShown by remember { mutableStateOf<Track?>(null) }
    var lastPage by remember { mutableStateOf(TrackMenuPage.Main) }
    LaunchedEffect(state.menuTrack, state.trackMenuPage) {
        if (state.menuTrack != null) {
            lastShown = state.menuTrack
            lastPage = state.trackMenuPage
        }
    }
    val track = state.menuTrack ?: lastShown ?: return
    val page = if (state.menuTrack != null) state.trackMenuPage else lastPage
    val playlistId = state.menuPlaylistId
    val isFavorite = track.id in favoriteIds
    val storedRatings by state.ratings.values.collectAsState()
    val rating = storedRatings[track.id] ?: 0
    val queue by state.controller.queue.collectAsState()
    val player by state.controller.playerState.collectAsState()
    val loop by state.controller.abLoop.collectAsState()
    val currentLoop = loop?.takeIf { it.trackId == track.id }
    val duration = player.durationMs.takeIf { it > 0 } ?: track.durationMs
    val isCurrentTrack = queue.current?.track?.id == track.id
    val loopReady = isCurrentTrack && player.status == PlayerStatus.Ready && duration >= PlaybackController.MIN_LOOP_MS
    val loopTitle = when {
        currentLoop?.endMs != null -> stringResource(Res.string.ab_loop_active, formatDuration(currentLoop.startMs), formatDuration(currentLoop.endMs!!))
        currentLoop != null -> stringResource(Res.string.ab_loop_waiting, formatDuration(currentLoop.startMs))
        else -> stringResource(Res.string.ab_loop_title)
    }
    val categories = state.categoryTargets
    val back = stringResource(Res.string.back)
    val trackFolder = track.folder?.trim('/')?.takeIf { it.isNotEmpty() }
    val trackArtists = state.library.artistsOf(track)
    val primaryArtist = state.library.artistOf(track)
    fun navigate(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, destination: TrackMenuPage) =
        SheetAction(label, icon, onClick = { state.showTrackMenuPage(destination) }, dismissOnClick = false)
    val actions = when (page) {
        TrackMenuPage.Main -> buildList {
            add(SheetAction(stringResource(Res.string.action_play_next), AppIcons.PlayNext) { state.controller.playNext(listOf(track)) })
            add(SheetAction(stringResource(Res.string.queue_add_temporary), AppIcons.AddToQueue) { state.controller.addToQueue(listOf(track)) })
            add(SheetAction(stringResource(Res.string.playlist_add_to), AppIcons.Library) { state.openAddToPlaylist(listOf(track)) })
            add(SheetAction(stringResource(if (isFavorite) Res.string.action_unfavorite else Res.string.action_favorite),
                if (isFavorite) AppIcons.StarFilled else AppIcons.Star) { state.favorites.toggle(track.id) })
            if (state.library.albumOf(track) != null) {
                add(SheetAction(stringResource(Res.string.action_go_to_album), AppIcons.Library) { state.showAlbumOf(track) })
            }
            if (trackArtists.size > 1) {
                add(navigate(stringResource(Res.string.track_menu_artists), AppIcons.Person, TrackMenuPage.Artists))
            } else if (primaryArtist != null) {
                add(SheetAction(stringResource(Res.string.action_go_to_artist), AppIcons.Person) { state.showArtistOf(track) })
            }
            if (playlistId != null) {
                add(SheetAction(stringResource(Res.string.playlist_remove_song), AppIcons.Close) { state.userPlaylists.remove(playlistId, track.id) })
            }
            if (trackFolder != null) {
                val folderName = trackFolder.substringAfterLast('/')
                add(SheetAction(stringResource(Res.string.action_hide_folder, folderName), AppIcons.Folder) {
                    state.settings.setFolderExcluded(trackFolder, true)
                })
            }
            add(navigate(stringResource(Res.string.action_more), AppIcons.More, TrackMenuPage.More))
        }
        TrackMenuPage.AbLoop -> buildList {
            add(SheetAction(back, AppIcons.ChevronLeft, onClick = state::backTrackMenu, dismissOnClick = false, isBackAction = true))
            if (loopReady && player.positionMs in 0..(duration - PlaybackController.MIN_LOOP_MS)) {
                add(SheetAction(stringResource(Res.string.ab_loop_set_a), AppIcons.Repeat) { state.controller.markLoopStart(track.id) })
            }
            if (loopReady && currentLoop != null && player.positionMs <= duration &&
                player.positionMs - currentLoop.startMs >= PlaybackController.MIN_LOOP_MS) {
                add(SheetAction(stringResource(Res.string.ab_loop_set_b), AppIcons.Repeat) { state.controller.markLoopEnd(track.id) })
            }
            if (currentLoop != null) {
                add(SheetAction(stringResource(Res.string.ab_loop_clear), AppIcons.Close) { state.controller.clearAbLoop() })
            }
        }
        TrackMenuPage.Rating -> buildList {
            add(SheetAction(back, AppIcons.ChevronLeft, onClick = state::backTrackMenu, dismissOnClick = false, isBackAction = true))
            for (stars in 1..Ratings.MAX_STARS) {
                val label = stringResource(
                    when (stars) {
                        1 -> Res.string.rating_stars_1
                        2 -> Res.string.rating_stars_2
                        3 -> Res.string.rating_stars_3
                        4 -> Res.string.rating_stars_4
                        else -> Res.string.rating_stars_5
                    },
                )
                add(SheetAction(label, if (stars <= rating) AppIcons.StarFilled else AppIcons.Star) { state.ratings.set(track.id, stars) })
            }
            add(SheetAction(stringResource(Res.string.rating_none), AppIcons.Close) { state.ratings.set(track.id, 0) })
        }
        TrackMenuPage.More -> buildList {
            add(SheetAction(back, AppIcons.ChevronLeft, onClick = state::backTrackMenu, dismissOnClick = false, isBackAction = true))
            if (LocalOnlineArtwork.current != null) {
                add(SheetAction(stringResource(Res.string.feedback_find_cover), AppIcons.Search) { state.openArtworkSearch(track) })
            }
            if (trackFolder != null && state.library.folder(trackFolder) != null) {
                add(SheetAction(stringResource(Res.string.action_go_to_folder), AppIcons.Folder) { state.showFolderOf(track) })
            }
            add(navigate(stringResource(Res.string.rating_title), if (rating > 0) AppIcons.StarFilled else AppIcons.Star, TrackMenuPage.Rating))
            add(SheetAction(stringResource(Res.string.bookmark_open), AppIcons.Bookmark) { state.openBookmarks(track) })
            add(SheetAction(stringResource(Res.string.bookmark_from_start), AppIcons.Previous) { state.controller.playFromBeginning(track) })
            if (loopReady) add(navigate(loopTitle, AppIcons.Repeat, TrackMenuPage.AbLoop))
            categories.next?.let { target ->
                val label = target.title?.let { stringResource(Res.string.category_next_named, it) }
                    ?: stringResource(Res.string.category_next)
                add(SheetAction(label, AppIcons.Next) { state.switchCategory(forward = true) })
            }
            categories.previous?.let { target ->
                val label = target.title?.let { stringResource(Res.string.category_previous_named, it) }
                    ?: stringResource(Res.string.category_previous)
                add(SheetAction(label, AppIcons.Previous) { state.switchCategory(forward = false) })
            }
            if (state.tagEditor != null && !track.isCueTrack) {
                add(SheetAction(stringResource(Res.string.tags_edit), AppIcons.Lyrics) { state.openTagEditor(track) })
            }
            if (supportsDefaultSounds) {
                add(navigate(stringResource(Res.string.track_menu_use_as), AppIcons.MusicNote, TrackMenuPage.UseAs))
            }
        }
        TrackMenuPage.Artists -> listOf(
            SheetAction(back, AppIcons.ChevronLeft, onClick = state::backTrackMenu, dismissOnClick = false, isBackAction = true),
            SheetAction(stringResource(Res.string.action_go_to_artist), AppIcons.MusicNote) { state.showArtistOf(track) },
        ) + state.library.artistsOf(track).filter { it != state.library.artistOf(track) }.map { artist ->
            SheetAction(stringResource(Res.string.action_go_to_named_artist, artistName(artist.name)), AppIcons.Person) { state.showArtist(artist) }
        }
        TrackMenuPage.UseAs -> listOf(
            SheetAction(back, AppIcons.ChevronLeft, onClick = state::backTrackMenu, dismissOnClick = false, isBackAction = true),
            SheetAction(stringResource(Res.string.default_sound_ringtone), AppIcons.MusicNote) { state.askDefaultSound(track, DefaultSoundTarget.Ringtone) },
            SheetAction(stringResource(Res.string.default_sound_alarm), AppIcons.Timer) { state.askDefaultSound(track, DefaultSoundTarget.Alarm) },
        )
    }
    ActionSheet(
        visible = state.menuTrack != null,
        title = when (page) {
            TrackMenuPage.Main -> track.title
            TrackMenuPage.More -> stringResource(Res.string.action_more)
            TrackMenuPage.Artists -> stringResource(Res.string.track_menu_artists)
            TrackMenuPage.UseAs -> stringResource(Res.string.track_menu_use_as)
            TrackMenuPage.AbLoop -> loopTitle
            TrackMenuPage.Rating -> stringResource(Res.string.rating_title)
        },
        subtitle = when (page) {
            TrackMenuPage.Main -> artistName(track.artist)
            TrackMenuPage.AbLoop -> stringResource(Res.string.ab_loop_hint)
            TrackMenuPage.Rating -> if (rating > 0) stringResource(Res.string.rating_current, rating.toString())
                else stringResource(Res.string.rating_none)
            else -> track.title
        },
        artwork = rememberTrackArtwork(track).takeIf { page == TrackMenuPage.Main },
        cancelLabel = stringResource(Res.string.action_cancel),
        onDismiss = state::closeMenu,
        actions = actions,
    )
}
