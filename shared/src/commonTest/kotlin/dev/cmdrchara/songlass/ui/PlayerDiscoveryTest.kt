package dev.cmdrchara.songlass.ui

import dev.cmdrchara.songlass.AppGraph
import dev.cmdrchara.songlass.MusicSource
import dev.cmdrchara.songlass.core.equalizer.AutoEqEntry
import dev.cmdrchara.songlass.core.model.Track
import dev.cmdrchara.songlass.core.player.AudioPlayer
import dev.cmdrchara.songlass.core.player.FakeAudioPlayer
import dev.cmdrchara.songlass.core.queue.QueuePlaylistSnapshot
import dev.cmdrchara.songlass.core.settings.SettingsTarget
import dev.cmdrchara.songlass.core.storage.InMemoryKeyValueStore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertFailsWith

private val tracks = listOf(
    Track("probe-1", "One", "content://probe/1", "Probe artist", "Probe album", durationMs = 180_000),
    Track("probe-2", "Two", "content://probe/2", "Probe artist", "Probe album", durationMs = 200_000),
)

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerDiscoveryTest {
    @Test
    fun createPlaylistPersistsTrimmedNameAndTracks() = runTest {
        val fixture = Fixture(this)
        val prompt = PlaylistPrompt.Create(listOf("probe-1", "probe-2"))
        fixture.state.askPlaylistName(prompt)
        check(fixture.state.playlistPrompt === prompt)
        check(fixture.state.canConfirmPlaylistPrompt(prompt))
        check(fixture.state.confirmPlaylistName(prompt, "  Road trip  ") == PlaylistNameResult.Saved)
        val id = fixture.state.userPlaylists.playlists.value.single().id
        fixture.state.closePlaylistPrompt()
        check(fixture.state.userPlaylists.get(id)?.name == "Road trip")
        check(fixture.state.userPlaylists.get(id)?.trackIds == prompt.trackIds)
        check(fixture.state.playlistPrompt == null && !fixture.state.playlistMutationRejected)
        val saved = fixture.store.snapshot()
        check(!fixture.state.canConfirmPlaylistPrompt(prompt))
        check(fixture.store.snapshot() == saved && fixture.state.userPlaylists.playlists.value.size == 1)
    }

    @Test
    fun renamePreservesPlaylistIdentityAndTracks() = runTest {
        val fixture = Fixture(this)
        val id = fixture.state.userPlaylists.create("Before", listOf("probe-2", "probe-1"))
        val otherId = fixture.state.userPlaylists.create("Other", listOf("probe-1"))
        val before = checkNotNull(fixture.state.userPlaylists.get(id))
        val other = fixture.state.userPlaylists.get(otherId)
        val prompt = PlaylistPrompt.Rename(id, before.name)
        fixture.state.askPlaylistName(prompt)
        check(fixture.state.canConfirmPlaylistPrompt(prompt))
        check(fixture.state.confirmPlaylistName(prompt, "  After  ") == PlaylistNameResult.Saved)
        fixture.state.closePlaylistPrompt()
        check(fixture.state.userPlaylists.get(id) == before.copy(name = "After"))
        check(fixture.state.userPlaylists.get(otherId) == other)
    }

    @Test
    fun closedPromptCannotCreatePlaylist() = runTest {
        val fixture = Fixture(this)
        val prompt = PlaylistPrompt.Create(emptyList())
        fixture.state.askPlaylistName(prompt)
        val before = fixture.store.snapshot()
        fixture.state.closePlaylistPrompt()
        check(!fixture.state.canConfirmPlaylistPrompt(prompt))
        check(fixture.state.confirmPlaylistName(prompt, "Rejected") == null)
        check(fixture.state.playlistMutationRejected)
        check(fixture.store.snapshot() == before && fixture.state.userPlaylists.playlists.value.isEmpty())
    }

    @Test
    fun blankNameKeepsPromptOpen() = runTest {
        val fixture = Fixture(this)
        val prompt = PlaylistPrompt.Create(emptyList())
        fixture.state.askPlaylistName(prompt)
        val before = fixture.store.snapshot()
        check(fixture.state.confirmPlaylistName(prompt, "  \t\n  ") == null)
        check(fixture.state.playlistPrompt === prompt && !fixture.state.playlistMutationRejected)
        check(fixture.store.snapshot() == before && fixture.state.userPlaylists.playlists.value.isEmpty())
        check(fixture.state.canConfirmPlaylistPrompt(prompt))
    }

    @Test
    fun backInvalidatesPrompt() = runTest {
        val fixture = Fixture(this)
        val prompt = PlaylistPrompt.Create(emptyList())
        fixture.state.askPlaylistName(prompt)
        fixture.state.goBack()
        check(fixture.state.playlistPrompt == null)
        check(!fixture.state.canConfirmPlaylistPrompt(prompt))
    }

    @Test
    fun replacingPromptRejectsPreviousRequest() = runTest {
        val fixture = Fixture(this)
        val old = PlaylistPrompt.Create(emptyList())
        val current = PlaylistPrompt.Create(listOf("probe-1"))
        fixture.state.askPlaylistName(old)
        fixture.state.askPlaylistName(current)
        check(fixture.state.playlistPrompt === current)
        check(fixture.state.canConfirmPlaylistPrompt(current))
        check(!fixture.state.canConfirmPlaylistPrompt(old))
        check(fixture.state.userPlaylists.playlists.value.isEmpty())
    }

    @Test
    fun equalReplacementStillInvalidatesPreviousRequest() = runTest {
        val fixture = Fixture(this)
        val old = PlaylistPrompt.Create(emptyList())
        val current = PlaylistPrompt.Create(emptyList())
        check(old == current && old !== current)
        fixture.state.askPlaylistName(old)
        fixture.state.askPlaylistName(current)
        check(fixture.state.playlistPrompt === current) { "Structural Compose policy retained the stale prompt object" }
        check(fixture.state.canConfirmPlaylistPrompt(current))
        check(!fixture.state.canConfirmPlaylistPrompt(old))
        check(fixture.state.userPlaylists.playlists.value.isEmpty())
    }

    @Test
    fun restoreBlocksOpeningAndConfirmingPrompts() = runTest {
        val fixture = Fixture(this)
        val prompt = PlaylistPrompt.Create(emptyList())
        fixture.state.askPlaylistName(prompt)
        val before = fixture.store.snapshot()
        fixture.graph.restoreMutations.restoring {
            check(!fixture.state.canConfirmPlaylistPrompt(prompt))
            fixture.state.askPlaylistName(PlaylistPrompt.Create(listOf("probe-1")))
            check(fixture.state.playlistPrompt == null)
            check(fixture.store.snapshot() == before)
        }
    }

    @Test
    fun completedRestoreInvalidatesEarlierPrompt() = runTest {
        val fixture = Fixture(this)
        val prompt = PlaylistPrompt.Create(emptyList())
        fixture.state.askPlaylistName(prompt)
        fixture.graph.restoreMutations.restoring { }
        check(fixture.graph.restoreMutations.canMutate)
        check(!fixture.state.canConfirmPlaylistPrompt(prompt))
        val fresh = PlaylistPrompt.Create(emptyList())
        fixture.state.askPlaylistName(fresh)
        check(fixture.state.canConfirmPlaylistPrompt(fresh))
    }

    @Test
    fun failedRestoreInvalidatesEarlierPrompt() = runTest {
        val fixture = Fixture(this)
        val prompt = PlaylistPrompt.Create(emptyList())
        fixture.state.askPlaylistName(prompt)
        assertFailsWith<IllegalStateException> { fixture.graph.restoreMutations.restoring { error("Injected failure") } }
        check(fixture.graph.restoreMutations.canMutate)
        check(!fixture.state.canConfirmPlaylistPrompt(prompt))
        check(fixture.state.userPlaylists.playlists.value.isEmpty())
    }

    @Test
    fun saveQueuePreservesDistinctOrderAndPlayerContext() = runTest {
        val fixture = Fixture(this)
        fixture.establishPlayer(Tab.Library, PlayerPage.Queue)
        fixture.graph.controller.playTracks(listOf(tracks[0], tracks[1], tracks[1], tracks[0]))
        val beforeQueue = fixture.graph.controller.queue.value
        val beforeDestination = fixture.state.destination
        val snapshot = QueuePlaylistSnapshot.capture(beforeQueue)
        check(snapshot.duplicateCount == 1 && snapshot.tracks.map { it.id } == listOf("probe-2", "probe-1"))
        val prompt = PlaylistPrompt.CreateFromQueue(snapshot)
        fixture.state.askPlaylistName(prompt)
        check(fixture.state.confirmPlaylistName(prompt, "  Saved next  ") == PlaylistNameResult.Saved)
        fixture.state.closePlaylistPrompt()
        val saved = checkNotNull(fixture.state.savedQueuePlaylist)
        check(saved.name == "Saved next")
        check(fixture.state.userPlaylists.get(saved.id)?.trackIds == listOf("probe-2", "probe-1"))
        check(fixture.graph.controller.queue.value === beforeQueue)
        check(fixture.state.destination == beforeDestination && fixture.state.isNowPlayingOpen && fixture.state.playerPage == PlayerPage.Queue)
        fixture.state.openSavedQueuePlaylist()
        check(fixture.state.currentRoute == Route.UserPlaylistDetail(saved.id) && !fixture.state.isNowPlayingOpen)
        check(fixture.state.savedQueuePlaylist == null && fixture.graph.controller.queue.value === beforeQueue)
    }

    @Test
    fun replacedTrackInvalidatesQueueSelection() = runTest {
        val fixture = Fixture(this)
        fixture.establishPlayer(Tab.Library, PlayerPage.Queue)
        val snapshot = QueuePlaylistSnapshot.capture(fixture.graph.controller.queue.value)
        val prompt = PlaylistPrompt.CreateFromQueue(snapshot)
        fixture.state.askPlaylistName(prompt)
        fixture.sourceTracks = listOf(tracks[0], tracks[1].copy(uri = "content://probe/replaced-file"))
        fixture.graph.refreshLibrary()
        runCurrent()
        check(fixture.graph.hasCompleteLibraryScan.value)
        val before = fixture.store.snapshot()
        check(fixture.state.confirmPlaylistName(prompt, "Must not save") == PlaylistNameResult.QueueSelectionChanged)
        check(fixture.state.userPlaylists.playlists.value.isEmpty() && fixture.state.savedQueuePlaylist == null)
        check(fixture.store.snapshot() == before)
    }

    @Test
    fun lostPermissionInvalidatesQueueSelection() = runTest {
        val fixture = Fixture(this)
        fixture.establishPlayer(Tab.Library, PlayerPage.Queue)
        val prompt = PlaylistPrompt.CreateFromQueue(QueuePlaylistSnapshot.capture(fixture.graph.controller.queue.value))
        fixture.state.askPlaylistName(prompt)
        fixture.sourceAccess.value = false
        val before = fixture.store.snapshot()
        check(fixture.state.confirmPlaylistName(prompt, "Must not save") == PlaylistNameResult.QueueSelectionChanged)
        check(fixture.state.userPlaylists.playlists.value.isEmpty() && fixture.store.snapshot() == before)
    }

    @Test
    fun backFromAutoEqReturnsThroughCatalogAndEqualizerToLyrics() = runTest {
        val fixture = Fixture(this)
        fixture.establishPlayer(Tab.Library, PlayerPage.Lyrics)
        val origin = fixture.state.destination
        val session = fixture.state.settingsSearch
        val pane = fixture.state.settingsPane
        fixture.state.showSongInfo()
        fixture.state.openPlayerSettings(SettingsTarget.Equalizer)
        check(!fixture.state.isNowPlayingOpen && !fixture.state.isSongInfoVisible)
        check(fixture.state.currentRoute == Route.Equalizer && fixture.state.tab == origin.tab)
        check(fixture.state.settingsSearch !== session && fixture.state.settingsSearch.focus?.target == SettingsTarget.Equalizer)
        check(fixture.state.returnsToPlayerFrom(fixture.state.destination))
        fixture.state.open(Route.AutoEqCatalog)
        val detail = Route.AutoEqDetail(AutoEqEntry("Probe headphone", "Probe source", "probe/path", "probe-revision"))
        fixture.state.open(detail)
        check(!fixture.state.returnsToPlayerFrom(fixture.state.destination))
        fixture.state.goBack()
        check(fixture.state.currentRoute == Route.AutoEqCatalog && !fixture.state.isNowPlayingOpen)
        fixture.state.goBack()
        check(fixture.state.currentRoute == Route.Equalizer && !fixture.state.isNowPlayingOpen)
        fixture.state.goBack()
        check(fixture.state.destination == origin && fixture.state.isNowPlayingOpen)
        check(fixture.state.playerPage == PlayerPage.Lyrics && fixture.state.tab == Tab.Library)
        check(fixture.state.settingsSearch === session && fixture.state.settingsPane == pane)
        check(!fixture.state.returnsToPlayerFrom(fixture.state.destination))
    }

    @Test
    fun replayGainRestoresQueueFromSearch() = verifyPlaybackSetting(SettingsTarget.ReplayGain)

    @Test
    fun crossfadeRestoresQueueFromSearch() = verifyPlaybackSetting(SettingsTarget.Crossfade)

    private fun verifyPlaybackSetting(target: SettingsTarget) = runTest {
        val fixture = Fixture(this)
        fixture.establishPlayer(Tab.Search, PlayerPage.Queue)
        val origin = fixture.state.destination
        val session = fixture.state.settingsSearch
        val pane = fixture.state.settingsPane
        fixture.state.openPlayerSettings(target)
        check(fixture.state.currentRoute == Route.Settings && fixture.state.settingsPane == SettingsPane.Sound)
        check(fixture.state.settingsSearch.focus?.target == target)
        check(fixture.state.settingsFocusFor(Route.Settings)?.target == target)
        check(!fixture.state.isNowPlayingOpen && fixture.state.returnsToPlayerFrom(fixture.state.destination))
        fixture.state.goBack()
        check(fixture.state.destination == origin && fixture.state.tab == Tab.Search)
        check(fixture.state.isNowPlayingOpen && fixture.state.playerPage == PlayerPage.Queue)
        check(fixture.state.settingsSearch === session && fixture.state.settingsPane == pane)
    }

    @Test
    fun reopeningPlayerEndsSettingsVisit() = runTest {
        val fixture = Fixture(this)
        fixture.establishPlayer(Tab.Library, PlayerPage.Lyrics)
        val origin = fixture.state.destination
        val session = fixture.state.settingsSearch
        val pane = fixture.state.settingsPane
        fixture.state.openPlayerSettings(SettingsTarget.Equalizer)
        fixture.state.open(Route.AutoEqCatalog)
        fixture.state.openNowPlaying()
        check(fixture.state.isNowPlayingOpen && fixture.state.playerPage == PlayerPage.Lyrics)
        check(fixture.state.destination == origin && fixture.state.settingsSearch === session && fixture.state.settingsPane == pane)
        check(!fixture.state.returnsToPlayerFrom(fixture.state.destination))
        fixture.state.closeNowPlaying()
        fixture.state.goBack()
        check(fixture.state.currentRoute == null && !fixture.state.isNowPlayingOpen)
    }

    @Test
    fun switchingTabsClearsTemporarySettingsRoutes() = runTest {
        val fixture = Fixture(this)
        fixture.establishPlayer(Tab.Library, PlayerPage.Queue)
        val origin = fixture.state.destination
        val session = fixture.state.settingsSearch
        val pane = fixture.state.settingsPane
        fixture.state.openPlayerSettings(SettingsTarget.Equalizer)
        fixture.state.open(Route.AutoEqCatalog)
        fixture.state.selectTab(Tab.Home)
        check(fixture.state.tab == Tab.Home && fixture.state.currentRoute == null && !fixture.state.isNowPlayingOpen)
        check(fixture.state.settingsSearch === session && fixture.state.settingsPane == pane)
        fixture.state.selectTab(Tab.Library)
        check(fixture.state.destination == origin && !fixture.state.isNowPlayingOpen)
        check(!fixture.state.returnsToPlayerFrom(fixture.state.destination))
        fixture.state.goBack()
        check(fixture.state.currentRoute == null)
    }

    @Test
    fun removingAlbumKeepsAutoEqReturnBoundary() = runTest {
        val fixture = Fixture(this)
        fixture.establishPlayer(Tab.Library, PlayerPage.Queue)
        val base = fixture.state.destination
        fixture.state.updateLibrary(fixture.graph.library.value)
        fixture.state.open(Route.AlbumDetail(fixture.graph.library.value.albums.single()))
        fixture.state.openPlayerSettings(SettingsTarget.Equalizer)
        fixture.state.open(Route.AutoEqCatalog)
        fixture.sourceTracks = tracks.map { it.copy(album = "Replacement album") }
        fixture.graph.refreshLibrary()
        runCurrent()
        fixture.state.updateLibrary(fixture.graph.library.value)
        check(fixture.state.currentRoute == Route.AutoEqCatalog && !fixture.state.isNowPlayingOpen)
        fixture.state.goBack()
        check(fixture.state.currentRoute == Route.Equalizer && !fixture.state.isNowPlayingOpen)
        check(fixture.state.returnsToPlayerFrom(fixture.state.destination))
        fixture.state.goBack()
        check(fixture.state.destination == base && fixture.state.isNowPlayingOpen && fixture.state.playerPage == PlayerPage.Queue)
    }

    @Test
    fun clearingQueuePreventsPlayerFromReopening() = runTest {
        val fixture = Fixture(this)
        fixture.establishPlayer(Tab.Library, PlayerPage.Queue)
        val origin = fixture.state.destination
        fixture.state.openPlayerSettings(SettingsTarget.Equalizer)
        fixture.graph.controller.clearQueue()
        fixture.state.goBack()
        check(fixture.state.destination == origin)
        check(!fixture.state.isNowPlayingOpen && fixture.graph.controller.queue.value.current == null)
    }

    @Test
    fun closedPlayerCannotOpenPlayerSettings() = runTest {
        val fixture = Fixture(this)
        val origin = fixture.state.destination
        val session = fixture.state.settingsSearch
        fixture.state.openPlayerSettings(SettingsTarget.Equalizer)
        check(fixture.state.destination == origin && fixture.state.settingsSearch === session)
        check(!fixture.state.isNowPlayingOpen)
    }

    @Test
    fun restoreBlocksOpeningPlayerSettings() = runTest {
        val fixture = Fixture(this)
        fixture.establishPlayer(Tab.Library, PlayerPage.Queue)
        val origin = fixture.state.destination
        val session = fixture.state.settingsSearch
        fixture.graph.restoreMutations.restoring {
            fixture.state.openPlayerSettings(SettingsTarget.Crossfade)
            check(fixture.state.destination == origin && fixture.state.settingsSearch === session)
            check(fixture.state.isNowPlayingOpen && fixture.state.playerPage == PlayerPage.Queue)
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
private class Fixture(private val test: TestScope) {
    val store = InMemoryKeyValueStore()
    // Avoid AppGraph's automatic demo clock so only test actions advance playback.
    private val player = object : AudioPlayer by FakeAudioPlayer() {}
    var sourceTracks = tracks
    val sourceAccess = MutableStateFlow(true)
    private val source = object : MusicSource {
        override val hasAccess: StateFlow<Boolean> = sourceAccess
        override val hasStableTrackIds = true
        override suspend fun loadTracks(): List<Track> = sourceTracks
    }
    val graph = AppGraph(player, source, store, test.backgroundScope)
    val state = AppState(graph)

    suspend fun establishPlayer(tab: Tab, page: PlayerPage) {
        graph.refreshLibrary()
        test.runCurrent()
        graph.controller.playTracks(graph.allTracks.value)
        test.runCurrent()
        check(graph.controller.queue.value.current != null)
        state.selectTab(tab)
        state.open(Route.About)
        state.selectSettingsPane(SettingsPane.Appearance)
        state.settingsSearch.query = "original query"
        state.settingsSearch.select(SettingsTarget.ReduceMotion)
        state.openNowPlaying()
        when (page) {
            PlayerPage.Artwork -> Unit
            PlayerPage.Queue -> state.toggleQueue()
            PlayerPage.Lyrics -> state.toggleLyrics()
        }
        check(state.playerPage == page)
    }
}
