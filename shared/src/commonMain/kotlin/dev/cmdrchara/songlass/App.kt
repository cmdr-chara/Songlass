package dev.cmdrchara.songlass

import dev.cmdrchara.songlass.ui.rememberPersonalFont
import dev.cmdrchara.songlass.ui.LocalPersonalFont
import dev.cmdrchara.songlass.ui.PlayerImmersiveMode
import dev.cmdrchara.songlass.designsystem.foundation.asStable
import dev.cmdrchara.songlass.designsystem.theme.LocalPersonalFontFamily
import dev.cmdrchara.songlass.shared.resources.player_return

import dev.cmdrchara.songlass.designsystem.Artwork
import dev.cmdrchara.songlass.designsystem.LocalWindowLayout
import dev.cmdrchara.songlass.designsystem.WindowLayout
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import dev.cmdrchara.songlass.designsystem.theme.LocalNavigationTint
import dev.cmdrchara.songlass.designsystem.theme.LocalSheetTint
import dev.cmdrchara.songlass.designsystem.foundation.rememberArtworkTint
import dev.cmdrchara.songlass.designsystem.foundation.LocalArtworkPresentation
import dev.cmdrchara.songlass.designsystem.foundation.ArtworkPresentation
import dev.cmdrchara.songlass.core.settings.AppPreferences
import dev.cmdrchara.songlass.core.settings.ArtworkStyle
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Density
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.cmdrchara.songlass.core.settings.AppFontScale
import dev.cmdrchara.songlass.theme.liquidglass.LiquidFinish
import dev.cmdrchara.songlass.theme.liquidglass.LocalLiquidFinish
import dev.cmdrchara.songlass.core.settings.LiquidMaterial
import dev.cmdrchara.songlass.core.settings.BlurIntensity
import dev.cmdrchara.songlass.designsystem.theme.BlurStrength
import dev.cmdrchara.songlass.designsystem.theme.LocalBlurStrength
import dev.cmdrchara.songlass.core.settings.AppearanceMode
import dev.cmdrchara.songlass.designsystem.theme.UiAccessibility
import dev.cmdrchara.songlass.designsystem.NavigationDirection
import dev.cmdrchara.songlass.designsystem.ScreenTransition
import dev.cmdrchara.songlass.designsystem.AppScaffold
import dev.cmdrchara.songlass.designsystem.LocalNowPlayingHeader
import dev.cmdrchara.songlass.designsystem.NowPlayingHeaderModel
import dev.cmdrchara.songlass.designsystem.MiniPlayer
import dev.cmdrchara.songlass.designsystem.MiniPlayerState
import dev.cmdrchara.songlass.designsystem.NowPlayingSheet
import dev.cmdrchara.songlass.designsystem.TabItem
import dev.cmdrchara.songlass.designsystem.foundation.ArtworkImageLoader
import dev.cmdrchara.songlass.designsystem.foundation.LARGE_ARTWORK_PX
import dev.cmdrchara.songlass.designsystem.foundation.LocalArtworkImageLoader
import dev.cmdrchara.songlass.designsystem.foundation.PrefetchArtwork
import dev.cmdrchara.songlass.designsystem.icons.AppIcons
import dev.cmdrchara.songlass.shared.resources.Res
import dev.cmdrchara.songlass.shared.resources.playback_close
import dev.cmdrchara.songlass.shared.resources.playback_artwork
import dev.cmdrchara.songlass.shared.resources.playback_expand_artwork
import dev.cmdrchara.songlass.shared.resources.playback_close_artwork
import dev.cmdrchara.songlass.shared.resources.playback_song_info
import dev.cmdrchara.songlass.shared.resources.player_up_next_count
import dev.cmdrchara.songlass.shared.resources.output_mode_title
import dev.cmdrchara.songlass.shared.resources.action_more
import dev.cmdrchara.songlass.ui.LocalMusicLibrary
import dev.cmdrchara.songlass.ui.PlayerPage
import dev.cmdrchara.songlass.ui.SongInformation
import dev.cmdrchara.songlass.shared.resources.tab_home
import dev.cmdrchara.songlass.shared.resources.tab_library
import dev.cmdrchara.songlass.shared.resources.tab_search
import dev.cmdrchara.songlass.theme.liquidglass.LiquidGlassTheme
import dev.cmdrchara.songlass.theme.liquidglass.LocalGlassLook
import dev.cmdrchara.songlass.ui.AlbumScreen
import dev.cmdrchara.songlass.ui.AutomaticTrackArtwork
import dev.cmdrchara.songlass.ui.LocalOnlineArtwork
import dev.cmdrchara.songlass.ui.OnlineArtworkScreen
import dev.cmdrchara.songlass.ui.rememberAlbumCoverView
import dev.cmdrchara.songlass.ui.rememberTrackCoverView
import dev.cmdrchara.songlass.ui.rememberOnlineArtworkController
import dev.cmdrchara.songlass.ui.rememberOnlineArtworkImageLoader
import dev.cmdrchara.songlass.ui.AppState
import dev.cmdrchara.songlass.ui.ArtistScreen
import dev.cmdrchara.songlass.ui.HomeScreen
import dev.cmdrchara.songlass.ui.LibraryScreen
import dev.cmdrchara.songlass.ui.SystemBarAppearance
import dev.cmdrchara.songlass.ui.SettingsScreen
import dev.cmdrchara.songlass.shared.resources.settings_title
import dev.cmdrchara.songlass.shared.resources.lastfm_connected_as
import dev.cmdrchara.songlass.shared.resources.lastfm_disabled
import dev.cmdrchara.songlass.shared.resources.lastfm_no_key
import dev.cmdrchara.songlass.shared.resources.lastfm_not_connected
import dev.cmdrchara.songlass.shared.resources.stats_title
import dev.cmdrchara.songlass.ui.EqualizerScreen
import dev.cmdrchara.songlass.ui.rememberSystemAccessibility
import dev.cmdrchara.songlass.ui.NowPlayingContent
import dev.cmdrchara.songlass.ui.PlatformBackHandler
import dev.cmdrchara.songlass.ui.restoreInputBarrier
import dev.cmdrchara.songlass.ui.FolderScreen
import dev.cmdrchara.songlass.ui.SleepTimerMenu
import dev.cmdrchara.songlass.ui.PlaylistSheets
import dev.cmdrchara.songlass.ui.UserPlaylistScreen
import dev.cmdrchara.songlass.ui.rememberPlaylistExporter
import dev.cmdrchara.songlass.core.settings.InterfaceStyle
import dev.cmdrchara.songlass.designsystem.theme.LocalAmbientArtwork
import dev.cmdrchara.songlass.theme.materialglass.MaterialGlassLayer
import dev.cmdrchara.songlass.ui.LibraryCategoryScreen
import dev.cmdrchara.songlass.ui.RatingsScreen
import dev.cmdrchara.songlass.ui.Route
import dev.cmdrchara.songlass.ui.SearchScreen
import dev.cmdrchara.songlass.ui.Tab
import dev.cmdrchara.songlass.ui.TrackMenu
import dev.cmdrchara.songlass.ui.artistName
import dev.cmdrchara.songlass.ui.artwork
import dev.cmdrchara.songlass.ui.playbackLabels
import org.jetbrains.compose.resources.stringResource

/**
 * Root composable shared by Android and iOS. [graph] outlives the UI; [onRequestLibraryAccess]
 * asks the platform for permission to read music (null where no permission is needed);
 * [artworkLoader] reads real cover art (null: placeholders only).
 */
@Composable
fun App(
    graph: AppGraph,
    onRequestLibraryAccess: (() -> Unit)? = null,
    artworkLoader: ArtworkImageLoader? = null,
    navigationState: AppState? = null,
    windowLayout: WindowLayout = WindowLayout(),
) {
    val state = remember(graph, navigationState) { navigationState ?: AppState(graph) }
    graph.bulkTagEditor?.let { dev.cmdrchara.songlass.ui.BulkTagPermissionHost(it) }
    val preferences by graph.settings.state.collectAsState()
    val personalFont = rememberPersonalFont(preferences.customFont, graph.settings::setCustomFont)
    PlayerImmersiveMode(preferences.fullscreenPlayer && state.isNowPlayingOpen && !state.hasOverlay)
    val presentation = when (preferences.artworkStyle) {
        ArtworkStyle.FullBleed -> ArtworkPresentation.FullBleed
        ArtworkStyle.Square -> ArtworkPresentation.Square
    }
    // The app text size scales sp only: density is preserved, so dp targets and layouts keep
    // their physical size. The platform font scale and the preference are multiplied and clamped
    // (see AppFontScale), which keeps the largest combinations inside the existing layouts.
    val density = LocalDensity.current
    val fontScale = AppFontScale.resolve(density.fontScale, preferences.textScale)
    // Online covers: the controller exists only where the platform can reach a provider, and it
    // decorates the platform image loader so a downloaded cover draws like any other cover.
    val onlineArtwork = rememberOnlineArtworkController()
    val resolvedArtworkLoader = rememberOnlineArtworkImageLoader(onlineArtwork, artworkLoader)
    CompositionLocalProvider(
        LocalPersonalFont provides personalFont,
        LocalPersonalFontFamily provides personalFont?.family,
        LocalDensity provides Density(density.density, fontScale),
        LocalWindowLayout provides windowLayout,
        LocalArtworkImageLoader provides resolvedArtworkLoader,
        LocalOnlineArtwork provides onlineArtwork,
        LocalArtworkPresentation provides presentation,
        LocalBlurStrength provides preferences.blurIntensity.toBlurStrength(),
        LocalLiquidFinish provides if (preferences.liquidMaterial == LiquidMaterial.Metal) LiquidFinish.Metal else LiquidFinish.Glass,
    ) { AppContent(graph, onRequestLibraryAccess, preferences, state) }
}

/** Maps the stored preference to the presentation value the three looks read. */
private fun BlurIntensity.toBlurStrength(): BlurStrength = when (this) {
    BlurIntensity.Off -> BlurStrength.Off
    BlurIntensity.Low -> BlurStrength.Low
    BlurIntensity.Default -> BlurStrength.Default
    BlurIntensity.High -> BlurStrength.High
}

@Composable
private fun AppContent(graph: AppGraph, onRequestLibraryAccess: (() -> Unit)?, preferences: AppPreferences, state: AppState) {
    val onlineArtwork = LocalOnlineArtwork.current
    val systemAccessibility = rememberSystemAccessibility()
    val accessibility = UiAccessibility(
        reduceMotion = preferences.reduceMotion || systemAccessibility.reduceMotion,
        reduceTransparency = preferences.reduceTransparency || systemAccessibility.reduceTransparency,
    )
    val systemDarkTheme = isSystemInDarkTheme()
    val darkTheme = when (preferences.appearance) {
        AppearanceMode.System -> systemDarkTheme
        AppearanceMode.Light -> false
        AppearanceMode.Dark -> true
    }
    // Navigation state outlives a change of interface style.
    val restoration by graph.restoreMutations.state.collectAsState()
    val playingQueue by graph.controller.queue.collectAsState()
    val visibleLibrary by graph.library.collectAsState()
    val playingTrack = playingQueue.current?.track
    val ambientArtwork = playingTrack?.let { rememberTrackCoverView(it, visibleLibrary).artwork }
    // The player opens on the full-size cover: decode it while only the mini player shows.
    PrefetchArtwork(ambientArtwork, LARGE_ARTWORK_PX)
    CompositionLocalProvider(LocalAmbientArtwork provides ambientArtwork, LocalMusicLibrary provides visibleLibrary) {
    AutomaticTrackArtwork(playingTrack, preferences, isAvailable = { track ->
        val permit = graph.artworkAvailability.permitForId(track.id)
        graph.source.hasAccess.value && graph.hasCompleteLibraryScan.value &&
            !graph.isLibraryLoading.value && permit != null && graph.artworkAvailability.isCurrent(permit) &&
            permit.track == track
    }, active = !restoration.restoring)
    InterfaceTheme(preferences.interfaceStyle, darkTheme, accessibility) {
    val welcome by graph.onboarding.visible.collectAsState()
    if (welcome) {
        dev.cmdrchara.songlass.ui.WelcomeFlow(graph, onRequestLibraryAccess)
        return@InterfaceTheme
    }
    dev.cmdrchara.songlass.ui.LyricsImportHost(graph.lyrics, graph::requestLibraryRefresh) {
        val library by graph.library.collectAsState()
        val hasLibraryAccess by graph.source.hasAccess.collectAsState()
        LaunchedEffect(library) { state.updateLibrary(library) }
        LaunchedEffect(hasLibraryAccess) { graph.refreshLibrary() }
        PlatformBackHandler(enabled = restoration.restoring || state.canGoBack) {
            if (graph.restoreMutations.canMutate) state.goBack()
        }

        val queue by state.controller.queue.collectAsState()
        val player by state.controller.playerState.collectAsState()
        val favoriteIds by state.favorites.ids.collectAsState()
        val sleepTimer by state.sleepTimer.state.collectAsState()
        val labels = playbackLabels()
        val current = queue.current?.track
        val currentId = current?.id
        val currentArtwork = current?.let { rememberTrackCoverView(it, library).artwork }
        LaunchedEffect(currentId) { state.updateArtworkExpansion(false); state.closeSongInfo() }
        val nowPlayingVisible = state.isNowPlayingOpen && current != null
        val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
        val visualizing = state.currentRoute == Route.Visualizer && !nowPlayingVisible && !state.hasOverlay &&
            !restoration.restoring && lifecycle.isAtLeast(Lifecycle.State.RESUMED) && player.positionAdvancing
        // One owner above animated destinations: an outgoing visualizer cannot disable its successor.
        DisposableEffect(graph.player, visualizing) {
            graph.player.setVisualizationEnabled(visualizing)
            onDispose { graph.player.setVisualizationEnabled(false) }
        }
        // Page tints may follow artwork; playback controls always keep the selected appearance.
        val followArtwork = preferences.artworkStyle == ArtworkStyle.FullBleed
        val tintedArtwork = when {
            nowPlayingVisible -> currentArtwork
            else -> state.currentRoute.pageArtwork(state)
        }
        val contextTint = rememberArtworkTint(tintedArtwork, darkTheme, followArtwork && !nowPlayingVisible)
        val tintIsDark = contextTint.isDark
        val routeArtwork = state.currentRoute.pageArtwork(state)
        val routeTint = rememberArtworkTint(routeArtwork, darkTheme, followArtwork)
        var playerStatusBarLightIcons by remember { mutableStateOf<Boolean?>(null) }
        // Keep the composition-local read outside the changing player-override branch.
        val artworkHeaderCoversStatusBar = LocalGlassLook.current.artworkHeaderCoversStatusBar
        val collectionStatusBarLightIcons = state.collectionStatusBarAppearance
            ?.takeIf { it.destination == state.destination }?.lightIcons
        SystemBarAppearance(
            // Inset collection headers leave the theme canvas, rather than cover art, behind the status bar.
            lightIcons = playerStatusBarLightIcons ?: collectionStatusBarLightIcons ?: if (routeArtwork != null && artworkHeaderCoversStatusBar)
                routeTint.isDark else darkTheme,
            navigationLightIcons = if (tintedArtwork != null) tintIsDark else darkTheme,
        )
        val tabTitles = mapOf(
            Tab.Home to stringResource(Res.string.tab_home),
            Tab.Library to stringResource(Res.string.tab_library),
            Tab.Search to stringResource(Res.string.tab_search),
        )

        val accessory: (@Composable () -> Unit)? = if (current == null) null else {
            {
                MiniPlayer(
                    state = MiniPlayerState(
                        title = current.title,
                        subtitle = artistName(current.artist),
                        artwork = currentArtwork ?: current.artwork(),
                        isPlaying = player.isPlaying,
                        progress = if (player.durationMs > 0) player.positionMs.toFloat() / player.durationMs else 0f,
                    ),
                    labels = labels,
                    onClick = state::openNowPlaying,
                    onPlayPause = state.controller::togglePlayPause,
                    onNext = state.controller::skipToNext,
                    onPrevious = state.controller::skipToPreviousTrack,
                )
            }
        }

        CompositionLocalProvider(
            LocalNavigationTint provides routeArtwork?.let { routeTint },
            dev.cmdrchara.songlass.designsystem.theme.LocalSearchInNavigationBar provides preferences.searchInNavigationBar,
        ) {
        Box(Modifier.fillMaxSize().restoreInputBarrier(graph.restoreMutations)
            .then(if (restoration.restoring) Modifier.clearAndSetSemantics {} else Modifier)) {
            Box(Modifier.fillMaxSize().then(if (nowPlayingVisible || state.hasOverlay) Modifier.clearAndSetSemantics {} else Modifier)) {
                AppScaffold(
                    tabs = listOf(
                        TabItem(tabTitles.getValue(Tab.Home), AppIcons.Home, unselectedIcon = AppIcons.HomeOutlined),
                        TabItem(tabTitles.getValue(Tab.Library), AppIcons.Library, unselectedIcon = AppIcons.LibraryOutlined),
                        TabItem(tabTitles.getValue(Tab.Search), AppIcons.SearchSelected, isSearch = true, unselectedIcon = AppIcons.Search),
                    ),
                    selectedTab = state.tab.ordinal,
                    onTabSelected = { state.selectTab(Tab.entries[it]) },
                    accessory = accessory,
                ) { padding ->
                    ScreenTransition(
                        targetState = state.destination,
                        modifier = Modifier.fillMaxSize(),
                        direction = { from, to ->
                            when {
                                // Backup is presented by its themed sheet, over the same Settings
                                // canvas. A second page slide invents an intermediate destination.
                                from.route == Route.Backup || to.route == Route.Backup -> NavigationDirection.Crossfade
                                from.tab != to.tab -> NavigationDirection.Crossfade
                                to.depth > from.depth -> NavigationDirection.Forward
                                to.depth < from.depth -> NavigationDirection.Backward
                                else -> NavigationDirection.Crossfade
                            }
                        },
                    ) { destination ->
                        val backLabel = if (state.returnsToPlayerFrom(destination)) stringResource(Res.string.player_return) else when (destination.parentRoute) {
                            Route.Settings -> stringResource(Res.string.settings_title)
                            Route.ListeningStatistics -> stringResource(Res.string.stats_title)
                            else -> tabTitles.getValue(destination.tab)
                        }
                        val settingsPage: @Composable (Boolean) -> Unit = { active ->
                            // Each animated destination keeps its own session while leaving.
                            // A player shortcut can place Settings above another Settings page.
                            val pageSearch = remember(destination) { state.settingsSearch }
                            var pagePane by remember(destination) { mutableStateOf(state.settingsPane) }
                            val playerReturn = remember(destination) { state.returnsToPlayerFrom(destination) }
                            if (state.destination == destination) pagePane = state.settingsPane
                            val lastFmState by graph.lastFm.state.collectAsState()
                            val lastFmSummary = lastFmState.username?.let { name ->
                                stringResource(Res.string.lastfm_connected_as, name)
                            } ?: when {
                                !lastFmState.configured -> stringResource(Res.string.lastfm_no_key)
                                !lastFmState.enabled -> stringResource(Res.string.lastfm_disabled)
                                else -> stringResource(Res.string.lastfm_not_connected)
                            }
                            SettingsScreen(
                            pane = pagePane,
                            search = pageSearch,
                            onSearchResult = state::openSettingsResult,
                            onPaneChanged = state::selectSettingsPane,
                            isActive = active && state.destination == destination && !nowPlayingVisible && !state.hasOverlay,
                            settings = graph.settings,
                            preferences = preferences,
                            supportsAmllLyrics = graph.supportsAmllLyrics,
                            supportsOnlineLyrics = graph.supportsOnlineLyrics,
                            supportsCrossfade = graph.player.supportsCrossfade,
                            supportsTransportFades = graph.player.supportsTransportFades,
                            supportsReplayGainProcessing = graph.player.supportsReplayGainProcessing,
                            supportsAudioEffects = graph.player.supportsAudioEffects,
                            supportsAudioFocusSettings = graph.player.supportsAudioFocusSettings,
                            supportsHeadphoneSettings = graph.player.supportsHeadphoneSettings,
                            supportsAppIconChoice = graph.supportsAppIconChoice,
                            supportsOnlineArtwork = onlineArtwork?.downloadsAvailable == true,
                            supportsScrobbling = lastFmState.supported,
                            lastFmSummary = lastFmSummary,
                            systemAccessibility = systemAccessibility,
                            equalizer = graph.equalizer,
                            sleepTimer = sleepTimer,
                            onOpenSleepTimer = state::openSleepMenu,
                            onRestoreDefaults = state::askRestoreDefaults,
                            onOpenEqualizer = { state.open(Route.Equalizer) },
                            onOpenAudioOutput = if (graph.player.supportsAdvancedOutput || graph.player.isCasting) ({ state.open(Route.AudioOutput) }) else null,
                            onOpenVisualizer = if (graph.player.supportsVisualization) ({ state.open(Route.Visualizer) }) else null,
                            onOpenLibrary = { state.open(Route.LibrarySettings) },
                            onOpenAbout = { state.open(Route.About) },
                            onOpenHomeCustomization = { state.open(Route.HomeCustomization) },
                            onOpenBackup = { state.open(Route.Backup) },
                            onOpenLastFm = { state.open(Route.LastFm) },
                            backLabel = backLabel,
                            onBack = state::goBack,
                            contentPadding = padding,
                            returnToPlayer = playerReturn,
                            )
                        }
                        when (val route = destination.route) {
                            Route.Settings -> settingsPage(true)
                            Route.HomeCustomization -> dev.cmdrchara.songlass.ui.HomeCustomizationScreen(
                                state = state,
                                backLabel = stringResource(Res.string.settings_title), onBack = state::goBack, contentPadding = padding,
                                searchFocus = state.settingsFocusFor(Route.HomeCustomization),
                            )
                            Route.Backup -> dev.cmdrchara.songlass.ui.BackupScreen(
                                graph, state::goBack, padding, state.settingsFocusFor(Route.Backup),
                                background = { settingsPage(false) },
                                isActive = state.destination == destination && !nowPlayingVisible && !state.hasOverlay,
                            )
                            is Route.Bookmarks -> dev.cmdrchara.songlass.ui.BookmarksScreen(route.track, state, backLabel, padding,
                                isActive = { state.destination == destination && !state.isNowPlayingOpen && !state.hasOverlay })
                            Route.About -> dev.cmdrchara.songlass.ui.AboutScreen(graph, state::goBack, padding, state.settingsFocusFor(Route.About))
                            Route.LastFm -> dev.cmdrchara.songlass.ui.LastFmSettingsPage(
                                settings = graph.settings,
                                scrobbler = graph.lastFm,
                                backLabel = backLabel,
                                onBack = state::goBack,
                                // Forgetting also revokes the account session and drops queued listens.
                                onForget = { graph.lastFm.disconnect(); graph.settings.resetLastFm() },
                                contentPadding = padding,
                                searchFocus = state.settingsFocusFor(Route.LastFm),
                            )
                            Route.ListeningStatistics -> dev.cmdrchara.songlass.ui.ListeningStatsScreen(state, currentId, padding)
                            Route.Ratings -> RatingsScreen(state, currentId, backLabel, padding)
                            Route.Visualizer -> dev.cmdrchara.songlass.ui.AudioVisualizerScreen(graph.player, state, backLabel, padding,
                                isActive = state.destination == destination && !nowPlayingVisible && !state.hasOverlay)
                            Route.AudioOutput -> dev.cmdrchara.songlass.ui.AudioOutputScreen(graph.player, state, backLabel, padding)
                            Route.PossibleDuplicates -> dev.cmdrchara.songlass.ui.PossibleDuplicatesScreen(state, currentId, backLabel, padding)
                            Route.LibrarySettings -> dev.cmdrchara.songlass.ui.LibrarySettingsScreen(
                                graph, state::goBack, state::openLibraryDurationPicker, state::askRestoreDefaults, padding,
                                backLabel, state.settingsFocusFor(Route.LibrarySettings),
                                searchResultOrigin = destination.parentRoute == Route.Settings && state.settingsSearch.query.isNotBlank(),
                            )
                            is Route.SmartPlaylistDetail -> dev.cmdrchara.songlass.ui.SmartPlaylistScreen(route.id, state, currentId, backLabel, padding)
                            is Route.SmartPlaylistEditor -> dev.cmdrchara.songlass.ui.SmartPlaylistEditorScreen(route.id, state, backLabel, padding)
                            is Route.TagEditor -> dev.cmdrchara.songlass.ui.TagEditorScreen(route.track, graph, state, backLabel, padding)
                            is Route.BulkTagEditor -> dev.cmdrchara.songlass.ui.BulkTagEditorScreen(route.tracks, graph, backLabel,
                                state::goBack, padding, isActive = state.destination == destination && !nowPlayingVisible && !state.hasOverlay)
                            Route.Equalizer -> EqualizerScreen(graph.equalizer, graph.settings, if (state.returnsToPlayerFrom(destination)) backLabel else stringResource(Res.string.settings_title), state::goBack, { state.open(Route.AutoEqCatalog) }, padding, state.settingsFocusFor(Route.Equalizer), returnToPlayer = state.returnsToPlayerFrom(destination), supportsTuning = graph.player.supportsAudioEffects)
                            Route.AutoEqCatalog -> dev.cmdrchara.songlass.ui.AutoEqCatalogScreen(graph.autoEq, state, padding)
                            is Route.AutoEqDetail -> dev.cmdrchara.songlass.ui.AutoEqDetailScreen(route.entry, graph.autoEq, graph.equalizer,
                                state::goBack, { state.goBack(); state.goBack() }, padding)
                            is Route.AlbumDetail -> AlbumScreen(route.album, state, currentId, backLabel, padding)
                            is Route.OnlineArtwork -> OnlineArtworkScreen(route.album, state, backLabel, padding,
                                isActive = { state.destination == destination })
                            is Route.OnlineTrackArtwork -> OnlineArtworkScreen(route.track, state, backLabel, padding,
                                isActive = { state.destination == destination })
                            is Route.ArtistDetail -> ArtistScreen(route.artist, state, currentId, backLabel, padding)
                            is Route.FacetList -> dev.cmdrchara.songlass.ui.LibraryFacetListScreen(route.kind, state, backLabel, padding)
                            is Route.FacetDetail -> dev.cmdrchara.songlass.ui.LibraryFacetScreen(route.context, state, currentId, backLabel, padding)
                            is Route.FolderDetail -> FolderScreen(route.folder, state, currentId, backLabel, padding)
                            is Route.UserPlaylistDetail -> UserPlaylistScreen(route.id, state, currentId, backLabel, padding)
                            is Route.LibraryPage -> LibraryCategoryScreen(route.category, state, currentId, favoriteIds.asStable(),
                                hasLibraryAccess, onRequestLibraryAccess, backLabel, padding)
                            null -> when (destination.tab) {
                                Tab.Home -> HomeScreen(state, currentId, favoriteIds.asStable(), hasLibraryAccess, onRequestLibraryAccess, padding)
                                Tab.Library -> LibraryScreen(state, currentId, favoriteIds.asStable(), hasLibraryAccess, onRequestLibraryAccess, padding)
                                Tab.Search -> SearchScreen(state, currentId, hasLibraryAccess, onRequestLibraryAccess, padding)
                            }
                        }
                    }
                }
            }
            Box(Modifier.fillMaxSize().then(if (state.hasOverlay) Modifier.clearAndSetSemantics {} else Modifier)) {
                val castPicker = dev.cmdrchara.songlass.ui.rememberCastPicker()
                val headerModel = current?.let { activeTrack ->
                    val upcoming = queue.upNext
                    val nextEntry = upcoming.firstOrNull { it.isAvailable } ?: upcoming.firstOrNull()
                    val outputAction: (() -> Unit)? = when {
                        castPicker != null -> castPicker
                        graph.player.supportsAdvancedOutput || graph.player.isCasting -> { { state.openPlayerTool(Route.AudioOutput) } }
                        else -> null
                    }
                    NowPlayingHeaderModel(
                        upNextTitle = if (upcoming.isNotEmpty()) {
                            stringResource(Res.string.player_up_next_count, upcoming.size)
                        } else null,
                        upNextSubtitle = nextEntry?.track?.title,
                        queueActive = state.isQueueVisible,
                        onUpNextClick = state::toggleQueue,
                        infoLabel = stringResource(Res.string.playback_song_info),
                        onInfoClick = state::showSongInfo,
                        outputLabel = if (outputAction != null) stringResource(Res.string.output_mode_title) else null,
                        outputActive = graph.player.isCasting,
                        onOutputClick = outputAction,
                        moreLabel = stringResource(Res.string.action_more),
                        onMoreClick = { state.openMenu(activeTrack) },
                    )
                }
                CompositionLocalProvider(LocalNowPlayingHeader provides headerModel) {
                    NowPlayingSheet(
                        visible = nowPlayingVisible,
                        artwork = currentArtwork,
                        artworkVisible = state.playerPage == PlayerPage.Artwork,
                        artworkExpanded = state.isArtworkExpanded,
                        artworkLabel = stringResource(Res.string.playback_artwork),
                        expandArtworkLabel = stringResource(Res.string.playback_expand_artwork),
                        closeArtworkLabel = stringResource(Res.string.playback_close_artwork),
                        onArtworkExpandedChange = state::updateArtworkExpansion,
                        dismissLabel = stringResource(Res.string.playback_close),
                        onDismiss = state::closeNowPlaying,
                        onStatusBarAppearanceChange = { playerStatusBarLightIcons = it },
                    ) { onArtworkTap ->
                        NowPlayingContent(state, queue, player, favoriteIds.asStable(), labels, onArtworkTap)
                    }
                }
            }
            // Sheets take the tint of the screen they open from (player, album or playlist page).
            CompositionLocalProvider(LocalSheetTint provides tintedArtwork?.let { contextTint }) {
                if (current != null) SongInformation(state, current, player)
                TrackMenu(state, favoriteIds.asStable())
                SleepTimerMenu(state)
                dev.cmdrchara.songlass.ui.RestoreDefaultsSheet(state)
                dev.cmdrchara.songlass.ui.LibraryDurationMenu(state)
                PlaylistSheets(state, rememberPlaylistExporter())
                dev.cmdrchara.songlass.ui.SmartPlaylistDeleteSheet(state)
            }
        }
        }
    }
    dev.cmdrchara.songlass.ui.RestoreProgressHost(restoration.restoring)
    }
    }
}

/** The chosen interface style's tokens and components around [content]. */
@Composable
private fun InterfaceTheme(style: InterfaceStyle, darkTheme: Boolean, accessibility: UiAccessibility, content: @Composable () -> Unit) {
    // One tree for every style: only the provided values change (see MaterialGlassLayer).
    LiquidGlassTheme(darkTheme = darkTheme, accessibility = accessibility) {
        dev.cmdrchara.songlass.theme.miuix.MiuixLayer(enabled = style == InterfaceStyle.Miuix, darkTheme = darkTheme) {
            MaterialGlassLayer(enabled = style == InterfaceStyle.MaterialGlass, darkTheme = darkTheme, content = content)
        }
    }
}

/** The cover a page is tinted with (album, folder, artist, playlist), so the bars match it. */
@Composable
private fun Route?.pageArtwork(state: AppState): Artwork? = when (this) {
    is Route.AlbumDetail -> rememberAlbumCoverView(album).artwork
    is Route.FolderDetail -> folder.artwork()
    is Route.ArtistDetail -> artist.albums.firstOrNull()?.artwork() ?: artist.tracks.firstOrNull()?.artwork()
    is Route.FacetDetail -> state.library.facet(context)?.tracks?.firstOrNull()?.artwork()
    is Route.UserPlaylistDetail -> state.userPlaylists.get(id)?.let { it.artwork(it.tracksIn(state.library)) }
    is Route.SmartPlaylistDetail -> {
        val playlists by state.smartPlaylists.playlists.collectAsState()
        val history by state.history.state.collectAsState()
        val favorites by state.favorites.ids.collectAsState()
        val ratings by state.ratings.values.collectAsState()
        val now = dev.cmdrchara.songlass.ui.rememberPlaylistTime()
        // Playback position ticks must not repeatedly sort the smart playlist for its tint.
        remember(id, playlists, state.library, history, favorites, ratings, now) {
            playlists.firstOrNull { it.id == id }?.rules?.resolve(state.library, history, favorites.toSet(), now, ratings)
                ?.firstOrNull()?.artwork()
        }
    }
    else -> null
}
