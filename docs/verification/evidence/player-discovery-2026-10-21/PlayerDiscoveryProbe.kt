import dev.cmdrchara.songlass.AppGraph
import dev.cmdrchara.songlass.MusicSource
import dev.cmdrchara.songlass.core.equalizer.AutoEqEntry
import dev.cmdrchara.songlass.core.model.Track
import dev.cmdrchara.songlass.core.player.AudioPlayer
import dev.cmdrchara.songlass.core.player.FakeAudioPlayer
import dev.cmdrchara.songlass.core.queue.QueuePlaylistSnapshot
import dev.cmdrchara.songlass.core.settings.SettingsTarget
import dev.cmdrchara.songlass.core.storage.InMemoryKeyValueStore
import dev.cmdrchara.songlass.ui.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.time.Duration.Companion.seconds

private val tracks = listOf(
    Track("probe-1", "One", "content://probe/1", "Probe artist", "Probe album", durationMs = 180_000),
    Track("probe-2", "Two", "content://probe/2", "Probe artist", "Probe album", durationMs = 200_000),
)

@OptIn(ExperimentalCoroutinesApi::class)
fun main() {
    val failures = mutableListOf<String>()
    var passed = 0
    fun probe(name: String, block: suspend TestScope.() -> Unit) {
        try {
            runTest(timeout = 15.seconds) { block() }
            println("PASS $name")
            passed++
        } catch (failure: Throwable) {
            println("FAIL $name: ${failure::class.simpleName}: ${failure.message}")
            failure.printStackTrace(System.out)
            failures += name
        }
    }

    probe("current create is authorized until close; real repository persists trimmed name and tracks") {
        val f = Fixture(this)
        val prompt = PlaylistPrompt.Create(listOf("probe-1", "probe-2"))
        f.state.askPlaylistName(prompt)
        check(f.state.playlistPrompt === prompt)
        check(f.state.canConfirmPlaylistPrompt(prompt))
        check(f.state.confirmPlaylistName(prompt, "  Road trip  ") == PlaylistNameResult.Saved)
        val id = f.state.userPlaylists.playlists.value.single().id
        f.state.closePlaylistPrompt()
        check(f.state.userPlaylists.get(id)?.name == "Road trip")
        check(f.state.userPlaylists.get(id)?.trackIds == prompt.trackIds)
        check(f.state.playlistPrompt == null && !f.state.playlistMutationRejected)
        val saved = f.store.snapshot()
        check(!f.state.canConfirmPlaylistPrompt(prompt))
        check(f.store.snapshot() == saved && f.state.userPlaylists.playlists.value.size == 1)
    }

    probe("current rename preserves playlist ID tracks and unrelated playlists") {
        val f = Fixture(this)
        val id = f.state.userPlaylists.create("Before", listOf("probe-2", "probe-1"))
        val otherId = f.state.userPlaylists.create("Other", listOf("probe-1"))
        val before = checkNotNull(f.state.userPlaylists.get(id))
        val other = f.state.userPlaylists.get(otherId)
        val prompt = PlaylistPrompt.Rename(id, before.name)
        f.state.askPlaylistName(prompt)
        check(f.state.canConfirmPlaylistPrompt(prompt))
        check(f.state.confirmPlaylistName(prompt, "  After  ") == PlaylistNameResult.Saved)
        f.state.closePlaylistPrompt()
        check(f.state.userPlaylists.get(id) == before.copy(name = "After"))
        check(f.state.userPlaylists.get(otherId) == other)
    }

    probe("close before confirmation rejects without repository mutation") {
        val f = Fixture(this)
        val prompt = PlaylistPrompt.Create(emptyList())
        f.state.askPlaylistName(prompt)
        val before = f.store.snapshot()
        f.state.closePlaylistPrompt()
        check(!f.state.canConfirmPlaylistPrompt(prompt))
        check(f.state.confirmPlaylistName(prompt, "Rejected") == null)
        check(f.state.playlistMutationRejected)
        check(f.store.snapshot() == before && f.state.userPlaylists.playlists.value.isEmpty())
    }

    probe("blank name is rejected without dismissal mutation or stale-state notice") {
        val f = Fixture(this)
        val prompt = PlaylistPrompt.Create(emptyList())
        f.state.askPlaylistName(prompt)
        val before = f.store.snapshot()
        check(f.state.confirmPlaylistName(prompt, "  \t\n  ") == null)
        check(f.state.playlistPrompt === prompt && !f.state.playlistMutationRejected)
        check(f.store.snapshot() == before && f.state.userPlaylists.playlists.value.isEmpty())
        check(f.state.canConfirmPlaylistPrompt(prompt))
    }

    probe("Back cancellation invalidates the captured prompt") {
        val f = Fixture(this)
        val prompt = PlaylistPrompt.Create(emptyList())
        f.state.askPlaylistName(prompt)
        f.state.goBack()
        check(f.state.playlistPrompt == null)
        check(!f.state.canConfirmPlaylistPrompt(prompt))
    }

    probe("replacement with different payload rejects old prompt identity") {
        val f = Fixture(this)
        val old = PlaylistPrompt.Create(emptyList())
        val current = PlaylistPrompt.Create(listOf("probe-1"))
        f.state.askPlaylistName(old)
        f.state.askPlaylistName(current)
        check(f.state.playlistPrompt === current)
        check(f.state.canConfirmPlaylistPrompt(current))
        check(!f.state.canConfirmPlaylistPrompt(old))
        check(f.state.userPlaylists.playlists.value.isEmpty())
    }

    probe("replacement with equal payload still replaces authorization identity") {
        val f = Fixture(this)
        val old = PlaylistPrompt.Create(emptyList())
        val current = PlaylistPrompt.Create(emptyList())
        check(old == current && old !== current)
        f.state.askPlaylistName(old)
        f.state.askPlaylistName(current)
        check(f.state.playlistPrompt === current) { "Structural Compose policy retained the stale prompt object" }
        check(f.state.canConfirmPlaylistPrompt(current))
        check(!f.state.canConfirmPlaylistPrompt(old))
        check(f.state.userPlaylists.playlists.value.isEmpty())
    }

    probe("active restore rejects current prompt and blocks opening another") {
        val f = Fixture(this)
        val prompt = PlaylistPrompt.Create(emptyList())
        f.state.askPlaylistName(prompt)
        val before = f.store.snapshot()
        f.graph.restoreMutations.restoring {
            check(!f.state.canConfirmPlaylistPrompt(prompt))
            f.state.askPlaylistName(PlaylistPrompt.Create(listOf("probe-1")))
            check(f.state.playlistPrompt == null)
            check(f.store.snapshot() == before)
        }
    }

    probe("completed restore permanently invalidates earlier prompt ticket") {
        val f = Fixture(this)
        val prompt = PlaylistPrompt.Create(emptyList())
        f.state.askPlaylistName(prompt)
        f.graph.restoreMutations.restoring { }
        check(f.graph.restoreMutations.canMutate)
        check(!f.state.canConfirmPlaylistPrompt(prompt))
        val fresh = PlaylistPrompt.Create(emptyList())
        f.state.askPlaylistName(fresh)
        check(f.state.canConfirmPlaylistPrompt(fresh))
    }

    probe("failed restore permanently invalidates earlier prompt ticket") {
        val f = Fixture(this)
        val prompt = PlaylistPrompt.Create(emptyList())
        f.state.askPlaylistName(prompt)
        runCatching { f.graph.restoreMutations.restoring { error("Injected failure") } }
        check(f.graph.restoreMutations.canMutate)
        check(!f.state.canConfirmPlaylistPrompt(prompt))
        check(f.state.userPlaylists.playlists.value.isEmpty())
    }

    probe("queue save uses captured available distinct order and keeps player context") {
        val f = Fixture(this)
        f.establishPlayer(Tab.Library, PlayerPage.Queue)
        f.graph.controller.playTracks(listOf(tracks[0], tracks[1], tracks[1], tracks[0]))
        val beforeQueue = f.graph.controller.queue.value
        val beforeDestination = f.state.destination
        val snapshot = QueuePlaylistSnapshot.capture(beforeQueue)
        check(snapshot.duplicateCount == 1 && snapshot.tracks.map { it.id } == listOf("probe-2", "probe-1"))
        val prompt = PlaylistPrompt.CreateFromQueue(snapshot)
        f.state.askPlaylistName(prompt)
        check(f.state.confirmPlaylistName(prompt, "  Saved next  ") == PlaylistNameResult.Saved)
        f.state.closePlaylistPrompt()
        val saved = checkNotNull(f.state.savedQueuePlaylist)
        check(saved.name == "Saved next")
        check(f.state.userPlaylists.get(saved.id)?.trackIds == listOf("probe-2", "probe-1"))
        check(f.graph.controller.queue.value === beforeQueue)
        check(f.state.destination == beforeDestination && f.state.isNowPlayingOpen && f.state.playerPage == PlayerPage.Queue)
        f.state.openSavedQueuePlaylist()
        check(f.state.currentRoute == Route.UserPlaylistDetail(saved.id) && !f.state.isNowPlayingOpen)
        check(f.state.savedQueuePlaylist == null && f.graph.controller.queue.value === beforeQueue)
    }

    probe("queue save rejects captured file replacement after a fresh scan") {
        val f = Fixture(this)
        f.establishPlayer(Tab.Library, PlayerPage.Queue)
        val snapshot = QueuePlaylistSnapshot.capture(f.graph.controller.queue.value)
        val prompt = PlaylistPrompt.CreateFromQueue(snapshot)
        f.state.askPlaylistName(prompt)
        f.sourceTracks = listOf(tracks[0], tracks[1].copy(uri = "content://probe/replaced-file"))
        f.graph.refreshLibrary()
        runCurrent()
        check(f.graph.hasCompleteLibraryScan.value)
        val before = f.store.snapshot()
        check(f.state.confirmPlaylistName(prompt, "Must not save") == PlaylistNameResult.QueueSelectionChanged)
        check(f.state.userPlaylists.playlists.value.isEmpty() && f.state.savedQueuePlaylist == null)
        check(f.store.snapshot() == before)
    }

    probe("queue save rejects permission loss before confirmation") {
        val f = Fixture(this)
        f.establishPlayer(Tab.Library, PlayerPage.Queue)
        val prompt = PlaylistPrompt.CreateFromQueue(QueuePlaylistSnapshot.capture(f.graph.controller.queue.value))
        f.state.askPlaylistName(prompt)
        f.sourceAccess.value = false
        val before = f.store.snapshot()
        check(f.state.confirmPlaylistName(prompt, "Must not save") == PlaylistNameResult.QueueSelectionChanged)
        check(f.state.userPlaylists.playlists.value.isEmpty() && f.store.snapshot() == before)
    }

    probe("EQ nested AutoEQ detail returns one level at a time then restores player context") {
        val f = Fixture(this)
        f.establishPlayer(Tab.Library, PlayerPage.Lyrics)
        val origin = f.state.destination
        val session = f.state.settingsSearch
        val pane = f.state.settingsPane
        f.state.showSongInfo()
        f.state.openPlayerSettings(SettingsTarget.Equalizer)
        check(!f.state.isNowPlayingOpen && !f.state.isSongInfoVisible)
        check(f.state.currentRoute == Route.Equalizer && f.state.tab == origin.tab)
        check(f.state.settingsSearch !== session && f.state.settingsSearch.focus?.target == SettingsTarget.Equalizer)
        check(f.state.returnsToPlayerFrom(f.state.destination))
        f.state.open(Route.AutoEqCatalog)
        val detail = Route.AutoEqDetail(AutoEqEntry("Probe headphone", "Probe source", "probe/path", "probe-revision"))
        f.state.open(detail)
        check(!f.state.returnsToPlayerFrom(f.state.destination))
        f.state.goBack()
        check(f.state.currentRoute == Route.AutoEqCatalog && !f.state.isNowPlayingOpen)
        f.state.goBack()
        check(f.state.currentRoute == Route.Equalizer && !f.state.isNowPlayingOpen)
        f.state.goBack()
        check(f.state.destination == origin && f.state.isNowPlayingOpen)
        check(f.state.playerPage == PlayerPage.Lyrics && f.state.tab == Tab.Library)
        check(f.state.settingsSearch === session && f.state.settingsPane == pane)
        check(!f.state.returnsToPlayerFrom(f.state.destination))
    }

    for (target in listOf(SettingsTarget.ReplayGain, SettingsTarget.Crossfade)) {
        probe("$target opens Playback setting with focus and restores Queue Search origin") {
            val f = Fixture(this)
            f.establishPlayer(Tab.Search, PlayerPage.Queue)
            val origin = f.state.destination
            val session = f.state.settingsSearch
            val pane = f.state.settingsPane
            f.state.openPlayerSettings(target)
            check(f.state.currentRoute == Route.Settings && f.state.settingsPane == SettingsPane.Playback)
            check(f.state.settingsSearch.focus?.target == target)
            check(f.state.settingsFocusFor(Route.Settings)?.target == target)
            check(!f.state.isNowPlayingOpen && f.state.returnsToPlayerFrom(f.state.destination))
            f.state.goBack()
            check(f.state.destination == origin && f.state.tab == Tab.Search)
            check(f.state.isNowPlayingOpen && f.state.playerPage == PlayerPage.Queue)
            check(f.state.settingsSearch === session && f.state.settingsPane == pane)
        }
    }

    probe("mini-player reopen ends nested settings visit and restores original page and session") {
        val f = Fixture(this)
        f.establishPlayer(Tab.Library, PlayerPage.Lyrics)
        val origin = f.state.destination
        val session = f.state.settingsSearch
        val pane = f.state.settingsPane
        f.state.openPlayerSettings(SettingsTarget.Equalizer)
        f.state.open(Route.AutoEqCatalog)
        f.state.openNowPlaying()
        check(f.state.isNowPlayingOpen && f.state.playerPage == PlayerPage.Lyrics)
        check(f.state.destination == origin && f.state.settingsSearch === session && f.state.settingsPane == pane)
        check(!f.state.returnsToPlayerFrom(f.state.destination))
        f.state.closeNowPlaying()
        f.state.goBack()
        check(f.state.currentRoute == null && !f.state.isNowPlayingOpen)
    }

    probe("tab switch ends nested settings visit without leaving temporary routes in original tab") {
        val f = Fixture(this)
        f.establishPlayer(Tab.Library, PlayerPage.Queue)
        val origin = f.state.destination
        val session = f.state.settingsSearch
        val pane = f.state.settingsPane
        f.state.openPlayerSettings(SettingsTarget.Equalizer)
        f.state.open(Route.AutoEqCatalog)
        f.state.selectTab(Tab.Home)
        check(f.state.tab == Tab.Home && f.state.currentRoute == null && !f.state.isNowPlayingOpen)
        check(f.state.settingsSearch === session && f.state.settingsPane == pane)
        f.state.selectTab(Tab.Library)
        check(f.state.destination == origin && !f.state.isNowPlayingOpen)
        check(!f.state.returnsToPlayerFrom(f.state.destination))
        f.state.goBack()
        check(f.state.currentRoute == null)
    }

    probe("library refresh removing ancestor keeps nested AutoEQ return boundary aligned") {
        val f = Fixture(this)
        f.establishPlayer(Tab.Library, PlayerPage.Queue)
        val base = f.state.destination
        f.state.updateLibrary(f.graph.library.value)
        f.state.open(Route.AlbumDetail(f.graph.library.value.albums.single()))
        f.state.openPlayerSettings(SettingsTarget.Equalizer)
        f.state.open(Route.AutoEqCatalog)
        f.sourceTracks = tracks.map { it.copy(album = "Replacement album") }
        f.graph.refreshLibrary()
        runCurrent()
        f.state.updateLibrary(f.graph.library.value)
        check(f.state.currentRoute == Route.AutoEqCatalog && !f.state.isNowPlayingOpen)
        f.state.goBack()
        check(f.state.currentRoute == Route.Equalizer && !f.state.isNowPlayingOpen)
        check(f.state.returnsToPlayerFrom(f.state.destination))
        f.state.goBack()
        check(f.state.destination == base && f.state.isNowPlayingOpen && f.state.playerPage == PlayerPage.Queue)
    }

    probe("empty queue during settings visit does not resurrect player on Back") {
        val f = Fixture(this)
        f.establishPlayer(Tab.Library, PlayerPage.Queue)
        val origin = f.state.destination
        f.state.openPlayerSettings(SettingsTarget.Equalizer)
        f.graph.controller.clearQueue()
        f.state.goBack()
        check(f.state.destination == origin)
        check(!f.state.isNowPlayingOpen && f.graph.controller.queue.value.current == null)
    }

    probe("closed player cannot start a borrowed settings visit") {
        val f = Fixture(this)
        val origin = f.state.destination
        val session = f.state.settingsSearch
        f.state.openPlayerSettings(SettingsTarget.Equalizer)
        check(f.state.destination == origin && f.state.settingsSearch === session)
        check(!f.state.isNowPlayingOpen)
    }

    probe("restore gate blocks player settings navigation without changing context") {
        val f = Fixture(this)
        f.establishPlayer(Tab.Library, PlayerPage.Queue)
        val origin = f.state.destination
        val session = f.state.settingsSearch
        f.graph.restoreMutations.restoring {
            f.state.openPlayerSettings(SettingsTarget.Crossfade)
            check(f.state.destination == origin && f.state.settingsSearch === session)
            check(f.state.isNowPlayingOpen && f.state.playerPage == PlayerPage.Queue)
        }
    }

    println("RESULT $passed passed, ${failures.size} failed")
    check(failures.isEmpty()) { failures.joinToString("; ") }
}

@OptIn(ExperimentalCoroutinesApi::class)
private class Fixture(private val test: TestScope) {
    val store = InMemoryKeyValueStore()
    val fake = FakeAudioPlayer()
    private val player = object : AudioPlayer by fake {}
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
        state.selectSettingsPane(SettingsPane.Accessibility)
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
