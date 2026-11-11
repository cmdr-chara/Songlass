package dev.cmdrchara.songlass.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.cmdrchara.songlass.core.history.PlayContext
import dev.cmdrchara.songlass.core.library.Album
import dev.cmdrchara.songlass.core.library.Artist
import dev.cmdrchara.songlass.designsystem.AlbumArt
import dev.cmdrchara.songlass.designsystem.ArtworkHeader
import dev.cmdrchara.songlass.designsystem.ArtworkShelf
import dev.cmdrchara.songlass.designsystem.ArtworkTintedPage
import dev.cmdrchara.songlass.designsystem.FloatingBackButton
import dev.cmdrchara.songlass.designsystem.IconButton
import dev.cmdrchara.songlass.designsystem.InfoRow
import dev.cmdrchara.songlass.designsystem.InfoSheet
import dev.cmdrchara.songlass.designsystem.ListRow
import dev.cmdrchara.songlass.designsystem.ProminentButton
import dev.cmdrchara.songlass.designsystem.ShelfItem
import dev.cmdrchara.songlass.designsystem.ShelfStyle
import dev.cmdrchara.songlass.designsystem.foundation.AppIcon
import dev.cmdrchara.songlass.designsystem.foundation.AppText
import dev.cmdrchara.songlass.designsystem.foundation.ArtworkPresentation
import dev.cmdrchara.songlass.designsystem.foundation.LocalArtworkPresentation
import dev.cmdrchara.songlass.designsystem.foundation.asStable
import dev.cmdrchara.songlass.designsystem.foundation.formatDuration
import dev.cmdrchara.songlass.designsystem.foundation.prefetchArtworkOnPress
import dev.cmdrchara.songlass.designsystem.foundation.rememberArtworkTint
import dev.cmdrchara.songlass.designsystem.icons.AppIcons
import dev.cmdrchara.songlass.designsystem.theme.AppTheme
import dev.cmdrchara.songlass.designsystem.theme.ArtworkTint
import dev.cmdrchara.songlass.shared.resources.*
import dev.cmdrchara.songlass.theme.liquidglass.LocalGlassLook
import dev.cmdrchara.songlass.theme.liquidglass.collectionArtworkFadeAlpha
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private data class SpotlightRelease(val album: Album, val plays: Int, val isPinned: Boolean, val year: Int?)

@Composable
internal fun ArtistSpotlightScreen(
    artist: Artist,
    state: AppState,
    currentTrackId: String?,
    backLabel: String,
    contentPadding: PaddingValues,
) {
    val context = PlayContext.Artist(artist.name)
    val albums = artist.albums
    val heroArtwork = albums.firstOrNull()?.artwork() ?: artist.tracks.first().artwork()
    val history by state.history.state.collectAsState()
    val playCounts = history.playCounts
    val pins by state.pins.contexts.collectAsState()
    val isArtistPinned = context in pins
    var showAllSongs by remember(artist.name) { mutableStateOf(false) }
    var showOverview by remember(artist.name) { mutableStateOf(false) }

    val featured = remember(albums, playCounts, pins) {
        if (albums.isEmpty()) null else {
            val pinnedAlbum = albums.firstOrNull { it.playContext() in pins }
            val topPlayedAlbum = albums.maxByOrNull { album -> album.tracks.sumOf { playCounts[it.id] ?: 0 } }
                ?.takeIf { album -> album.tracks.sumOf { playCounts[it.id] ?: 0 } > 0 }
            val newestAlbum = albums.maxByOrNull { album -> album.tracks.mapNotNull { it.releaseDate?.year }.maxOrNull() ?: 0 }
            val chosen = pinnedAlbum ?: topPlayedAlbum ?: newestAlbum ?: albums.first()
            SpotlightRelease(
                album = chosen,
                plays = chosen.tracks.sumOf { playCounts[it.id] ?: 0 },
                isPinned = chosen.playContext() in pins,
                year = chosen.tracks.mapNotNull { it.releaseDate?.year }.maxOrNull(),
            )
        }
    }

    val rankedTracks = remember(artist.tracks, playCounts) {
        artist.tracks.withIndex()
            .sortedWith(compareByDescending<IndexedValue<dev.cmdrchara.songlass.core.model.Track>> { playCounts[it.value.id] ?: 0 }.thenBy { it.index })
            .map { it.value }
    }
    val displayedTracks = remember(rankedTracks, showAllSongs) {
        if (showAllSongs || rankedTracks.size <= 5) rankedTracks else rankedTracks.take(5)
    }

    val albumItems = albums.map { album ->
        val year = album.tracks.mapNotNull { it.releaseDate?.year }.distinct().singleOrNull()
        ShelfItem(
            key = album.playContext().key,
            title = albumTitle(album.title),
            subtitle = year?.toString(),
            artwork = album.artwork(),
            onClick = { state.open(Route.AlbumDetail(album)) },
        )
    }

    val listState = rememberLazyListState()
    val destination = remember(context) { state.destination }
    val look = LocalGlassLook.current
    val headerCoversStatusBar = look.artworkHeaderCoversStatusBar
    val headerTint = rememberArtworkTint(heroArtwork, AppTheme.colors.isDark, followArtwork = true)
    PrefetchTrackRowArtwork(listState, displayedTracks.asStable())

    DisposableEffect(state, destination) {
        onDispose {
            if (state.collectionStatusBarAppearance?.destination == destination) {
                state.collectionStatusBarAppearance = null
            }
        }
    }

    CompositionLocalProvider(LocalArtworkPresentation provides ArtworkPresentation.FullBleed) {
        ArtworkTintedPage(heroArtwork, Modifier.fillMaxSize()) {
            val colors = AppTheme.colors
            val canvas = colors.background
            val headerStatus by remember(listState, canvas, headerTint, headerCoversStatusBar) {
                derivedStateOf {
                    val header = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == 0 }
                    val fadeAlpha = when {
                        !headerCoversStatusBar -> 1f
                        header != null -> collectionArtworkFadeAlpha(-header.offset.toFloat() / (header.size - 1).coerceAtLeast(1))
                        listState.firstVisibleItemIndex > 0 -> 1f
                        else -> 0f
                    }
                    val bg = canvas.copy(alpha = fadeAlpha).compositeOver(headerTint.background)
                    ArtworkTint.prefersLightContent(bg) to (fadeAlpha >= 1f)
                }
            }
            SideEffect {
                if (state.destination == destination) {
                    state.collectionStatusBarAppearance = if (headerCoversStatusBar) {
                        CollectionStatusBarAppearance(destination, headerStatus.first)
                    } else null
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = listState,
                contentPadding = contentPadding,
            ) {
                item(key = "hero") {
                    if (headerCoversStatusBar) {
                        Box(Modifier.fillMaxWidth()) {
                            ArtworkHeader(heroArtwork)
                            AppText(
                                text = artistName(artist.name),
                                style = AppTheme.typography.largeTitle.copy(fontWeight = FontWeight.Bold),
                                color = colors.label,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 12.dp)
                                    .semantics { heading() },
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            ArtworkHeader(heroArtwork)
                            AppText(
                                text = artistName(artist.name),
                                style = AppTheme.typography.largeTitle.copy(fontWeight = FontWeight.Bold),
                                color = colors.label,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 8.dp)
                                    .semantics { heading() },
                            )
                        }
                    }
                }

                item(key = "trio") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .offset(y = (-4).dp)
                            .padding(horizontal = 24.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            icon = AppIcons.InfoCircle,
                            contentDescription = stringResource(Res.string.artist_info_title),
                            onClick = { showOverview = true },
                            filled = true,
                        )
                        ProminentButton(
                            icon = AppIcons.Play,
                            contentDescription = stringResource(Res.string.action_play),
                            onClick = { state.controller.playTracks(artist.tracks, context = context) },
                        )
                        IconButton(
                            icon = if (isArtistPinned) AppIcons.StarFilled else AppIcons.Star,
                            contentDescription = stringResource(if (isArtistPinned) Res.string.action_unpin else Res.string.action_pin),
                            onClick = { state.pins.toggle(context) },
                            selected = isArtistPinned,
                            filled = true,
                        )
                    }
                }

                if (featured != null) {
                    item(key = "spotlight-release") {
                        SpotlightReleaseCard(
                            release = featured,
                            onClick = { state.open(Route.AlbumDetail(featured.album)) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = pageInset, vertical = 10.dp),
                        )
                    }
                }

                if (displayedTracks.isNotEmpty()) {
                    item(key = "top-songs-header") {
                        val expandable = rankedTracks.size > 5
                        val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (expandable) {
                                        Modifier.clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = look.pressIndication(),
                                            role = Role.Button,
                                            onClick = { showAllSongs = !showAllSongs },
                                        )
                                    } else Modifier,
                                )
                                .padding(horizontal = pageInset, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            AppText(
                                text = stringResource(if (showAllSongs) Res.string.artist_all_songs else Res.string.artist_top_songs),
                                style = AppTheme.typography.title2.copy(fontWeight = FontWeight.Bold),
                                color = colors.label,
                                modifier = Modifier.semantics { heading() },
                            )
                            if (expandable) {
                                AppIcon(
                                    icon = if (rtl) AppIcons.ChevronLeft else AppIcons.ChevronRight,
                                    contentDescription = null,
                                    size = 20.dp,
                                    tint = colors.secondaryLabel,
                                )
                            }
                        }
                    }

                    itemsIndexed(displayedTracks, key = { _, t -> "top-${t.id}" }) { _, track ->
                        val plays = playCounts[track.id] ?: 0
                        val albumName = track.album?.takeIf(String::isNotBlank)
                        val playLabel = if (plays > 0) pluralStringResource(Res.plurals.artist_song_plays, plays, plays) else null
                        val subtitle = listOfNotNull(albumName, playLabel).joinToString(" · ").ifBlank { null }
                        val originalIndex = artist.tracks.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
                        ListRow(
                            title = track.title,
                            subtitle = subtitle,
                            leading = {
                                AlbumArt(
                                    artwork = rememberTrackArtwork(track),
                                    modifier = Modifier.size(48.dp),
                                    cornerRadius = 8.dp,
                                )
                            },
                            trailing = { MoreButton { state.openMenu(track) } },
                            highlighted = track.id == currentTrackId,
                            modifier = Modifier.prefetchArtworkOnPress(track.artwork()),
                            onClick = { state.tapTrack(artist.tracks, originalIndex, context) },
                        )
                    }
                }

                if (albumItems.isNotEmpty()) {
                    item(key = "albums-header") {
                        SectionTitle(stringResource(Res.string.library_albums))
                    }
                    item(key = "albums-shelf") {
                        ArtworkShelf(albumItems, ShelfStyle.Carousel, 150.dp)
                    }
                }
            }

            if (headerCoversStatusBar && headerStatus.second) {
                Spacer(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(canvas))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FloatingBackButton(backLabel, onClick = state::goBack)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        icon = AppIcons.Shuffle,
                        contentDescription = stringResource(Res.string.action_shuffle),
                        onClick = { state.controller.shuffleTracks(artist.tracks, context) },
                        filled = true,
                    )
                    if (state.tagEditor != null && artist.tracks.any { !it.isCueTrack }) {
                        IconButton(
                            icon = AppIcons.Lyrics,
                            contentDescription = stringResource(Res.string.bulk_tags_title),
                            onClick = { state.open(Route.BulkTagEditor(artist.tracks)) },
                            filled = true,
                        )
                    }
                }
            }

            val totalPlays = remember(artist.tracks, playCounts) { artist.tracks.sumOf { playCounts[it.id] ?: 0 } }
            val totalDurationMs = remember(artist.tracks) { artist.tracks.sumOf { it.durationMs } }
            InfoSheet(
                visible = showOverview,
                title = artistName(artist.name),
                rows = buildList {
                    add(InfoRow(stringResource(Res.string.artist_info_plays), totalPlays.toString()))
                    add(InfoRow(stringResource(Res.string.library_albums), albums.size.toString()))
                    add(InfoRow(stringResource(Res.string.library_songs), artist.tracks.size.toString()))
                    add(InfoRow(stringResource(Res.string.artist_info_time), formatDuration(totalDurationMs)))
                },
                closeLabel = stringResource(Res.string.action_close),
                onDismiss = { showOverview = false },
            )
        }
    }
}

@Composable
private fun SpotlightReleaseCard(
    release: SpotlightRelease,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val look = LocalGlassLook.current
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(look.corner(20.dp))
    val cover = rememberAlbumCoverView(release.album).artwork
    val kicker = when {
        release.isPinned -> stringResource(Res.string.artist_spotlight_pinned)
        release.plays > 0 -> stringResource(Res.string.artist_spotlight_most_played)
        release.year != null -> stringResource(Res.string.artist_spotlight_latest, release.year)
        else -> stringResource(Res.string.artist_spotlight_featured)
    }
    val countText = pluralStringResource(
        Res.plurals.songs_count,
        release.album.tracks.size,
        release.album.tracks.size,
    )
    Row(
        modifier = look.controlSurface(modifier, shape, colors.fill, prominent = false)
            .border(0.75.dp, colors.separator, shape)
            .prefetchArtworkOnPress(cover)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = look.pressIndication(),
                role = Role.Button,
                onClick = onClick,
            )
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AlbumArt(
            artwork = cover,
            modifier = Modifier.size(76.dp),
            cornerRadius = look.corner(12.dp),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            AppText(
                text = kicker,
                style = AppTheme.typography.footnote.copy(fontWeight = FontWeight.Medium),
                color = colors.secondaryLabel,
                maxLines = 1,
            )
            AppText(
                text = albumTitle(release.album.title),
                style = AppTheme.typography.headline.copy(fontWeight = FontWeight.Bold),
                color = colors.label,
                maxLines = 2,
            )
            AppText(
                text = countText,
                style = AppTheme.typography.subheadline,
                color = colors.secondaryLabel,
                maxLines = 1,
            )
        }
    }
}
