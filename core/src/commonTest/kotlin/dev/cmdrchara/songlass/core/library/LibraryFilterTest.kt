package dev.cmdrchara.songlass.core.library

import dev.cmdrchara.songlass.core.track
import dev.cmdrchara.songlass.core.settings.AppSettings
import dev.cmdrchara.songlass.core.storage.InMemoryKeyValueStore
import kotlin.test.*

class LibraryFilterTest {
    private val a = track("a").copy(folder = "Music/Voice", durationMs = 29_999)
    private val b = track("b").copy(folder = "Music/Voice/Child", durationMs = 30_000)
    private val c = track("c").copy(folder = "Music/Voiceover", durationMs = 0)

    @Test fun folderExclusionsRespectSegmentBoundaries() {
        assertEquals(listOf(c), LibraryFilter(setOf("Music/Voice")).apply(listOf(a, b, c)))
    }
    @Test fun durationIncludesBoundaryAndUnknown() {
        assertEquals(listOf(b, c), LibraryFilter(minimumDurationMs = 30_000).apply(listOf(a, b, c)))
    }
    @Test fun theVoteThresholdIsNotAppliedByIncludesBecauseATrackCannotKnowItsRating() {
        val filter = LibraryFilter(minimumRating = 4)
        // The vote part is applied where the ratings are known (LibraryIndex, smart playlists):
        // a plain track list has no votes, so nothing can be excluded by rating here.
        assertEquals(listOf(a, b, c), filter.apply(listOf(a, b, c)))
        assertTrue(filter.includes(a))
    }
    @Test fun foldersIncludeAncestorsOnce() {
        assertEquals(listOf("Music", "Music/Voice", "Music/Voice/Child", "Music/Voiceover"), LibraryFilter.foldersIn(listOf(a, b, c)))
    }
    @Test fun settingsSurviveRestartAndRestoreExcludedTracks() {
        val store = InMemoryKeyValueStore()
        val settings = AppSettings(store)
        settings.setMinimumDuration(30_000)
        settings.setFolderExcluded("Music/Voice", true)
        val restarted = AppSettings(store)
        assertEquals(LibraryFilter.defaultExclusions + "Music/Voice", restarted.state.value.libraryFilter.excludedFolders)
        assertEquals(30_000, restarted.state.value.libraryFilter.minimumDurationMs)
        restarted.setFolderExcluded("Music/Voice", false)
        assertEquals(LibraryFilter.defaultExclusions, restarted.state.value.libraryFilter.excludedFolders)
        val subset = LibraryFilter(excludedFolders = setOf("Music/Voice")).apply(listOf(a, b, c))
        assertEquals(listOf(c), subset)
    }
    @Test fun folderPickerKeepsHierarchyCountsAndUnavailableExclusions() {
        val roots = LibraryFilter.folderTree(listOf(a, b, c), setOf("Other/Missing"))
        val music = roots.first { it.path == "Music" }
        assertEquals(3, music.trackCount)
        assertEquals(listOf("Voice", "Voiceover"), music.children.map { it.name })
        assertEquals(2, music.children.first().trackCount)
        assertEquals("Child", music.children.first().children.single().name)
        assertEquals(0, roots.first { it.path == "Other" }.children.single().trackCount)
    }
    @Test fun malformedPreferencesFallBackAndRootCannotBeExcluded() {
        val store = InMemoryKeyValueStore()
        store.putString("library.minimum_duration_ms", "-1")
        store.putString("library.excluded_folders", "/")
        val settings = AppSettings(store)
        settings.setFolderExcluded("/", true)
        // A malformed stored list is dropped, so the fresh-install defaults return.
        assertEquals(LibraryFilter(), settings.state.value.libraryFilter)
    }

    @Test fun freshInstallHidesVoiceNotesAndAnEmptyChoiceShowsEverything() {
        val fresh = AppSettings(InMemoryKeyValueStore())
        val voice = track("v").copy(folder = "WhatsApp/Media/WhatsApp Voice Notes")
        val scopedVoice = track("sv").copy(folder = "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Voice Notes/202645")
        val businessVoice = track("bv").copy(folder = "Android/media/com.whatsapp.w4b/WhatsApp Business/Media/WhatsApp Business Voice Notes")
        val recorder = track("rec").copy(folder = "Recordings/Voice Recorder")
        val tone = track("r").copy(folder = "Ringtones")
        val music = track("m").copy(folder = "Music")
        assertEquals(LibraryFilter.defaultExclusions, fresh.state.value.libraryFilter.excludedFolders)
        assertEquals(listOf(music), fresh.state.value.libraryFilter.apply(listOf(voice, scopedVoice, businessVoice, recorder, tone, music)))
        fresh.setFolderExcluded("WhatsApp/Media/WhatsApp Voice Notes", false)
        assertEquals(listOf(voice, music), fresh.state.value.libraryFilter.apply(listOf(voice, scopedVoice, tone, music)))
        val store = InMemoryKeyValueStore()
        val setup = AppSettings(store)
        LibraryFilter.defaultExclusions.forEach { setup.setFolderExcluded(it, false) }
        // Every default explicitly removed: the choice is stored as a real (empty) value.
        assertEquals("", store.getString(AppSettings.EXCLUDED_FOLDERS_KEY))
        assertEquals(emptySet(), AppSettings(store).state.value.libraryFilter.excludedFolders)
    }
}
