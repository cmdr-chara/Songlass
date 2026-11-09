package dev.cmdrchara.songlass.core.backup

import dev.cmdrchara.songlass.core.cue.CueCatalog
import dev.cmdrchara.songlass.core.cue.CueSheets
import dev.cmdrchara.songlass.core.cue.ImportedCueSheet
import dev.cmdrchara.songlass.core.storage.InMemoryKeyValueStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CueBackupTest {
    private val unit = '\u001F'
    private val library = listOf(song("1"))

    private fun cue(path: String = "Music/1.mp3") =
        "FILE \"$path\" WAVE\n  TRACK 01 AUDIO\n    INDEX 01 00:00:00\n"

    private fun sheets(
        ids: List<Int>,
        name: (Int) -> String = { "Album $it" },
        text: (Int) -> String = { cue() },
    ): LinkedHashMap<String, String> {
        val entries = LinkedHashMap<String, String>()
        entries[CueBackup.INDEX_KEY] = ids.joinToString(unit.toString())
        for (id in ids) {
            entries["${CueBackup.PREFIX}$id${CueBackup.NAME_SUFFIX}"] = name(id)
            entries["${CueBackup.PREFIX}$id${CueBackup.TEXT_SUFFIX}"] = text(id)
        }
        return entries
    }

    @Test
    fun aSheetSavedByTheImporterPassesUnchanged() {
        val store = InMemoryKeyValueStore()
        assertTrue(CueCatalog(store).save("Album", cue()))
        val before = store.snapshot()
        val plan = CueBackup.plan(before)
        assertEquals(before, plan.entries)
        assertEquals(1, plan.restoredSheets)
        assertEquals(0, plan.skippedSheets)
    }

    @Test
    fun removingTheLastSheetKeepsTheEmptyIndexInsteadOfDroppingTheKey() {
        val store = InMemoryKeyValueStore()
        assertTrue(CueCatalog(store).save("Album", cue()))
        assertTrue(CueCatalog(store).remove("1"))
        assertEquals("", store.getString(CueBackup.INDEX_KEY))
        val plan = CueBackup.plan(store.snapshot())
        assertEquals("", plan.entries[CueBackup.INDEX_KEY])
        assertEquals(0, plan.restoredSheets)
        assertEquals(0, plan.skippedSheets)
    }

    @Test
    fun anOversizedSheetIsSkippedWholeInsteadOfBeingTruncated() {
        val oversized = cue() + "REM " + "a".repeat(CueSheets.MAX_CHARS)
        assertTrue(oversized.length > CueBackup.MAX_TEXT_CHARS)
        val plan = CueBackup.plan(sheets(listOf(1), text = { oversized }))
        assertEquals(0, plan.restoredSheets)
        assertEquals(1, plan.skippedSheets)
        assertEquals("", plan.entries[CueBackup.INDEX_KEY])
        assertNull(plan.entries["${CueBackup.PREFIX}1.name"])
        assertNull(plan.entries["${CueBackup.PREFIX}1.text"])
        assertTrue(plan.entries.values.none { it == oversized })
    }

    @Test
    fun sheetsTheImporterWouldRefuseAreSkippedWithoutTouchingOtherData() {
        val entries = LinkedHashMap<String, String>()
        entries["favorites"] = "1"
        entries["settings.appearance"] = "dark"
        entries[CueBackup.INDEX_KEY] = listOf("1", "2", "x", "3").joinToString(unit.toString())
        entries["${CueBackup.PREFIX}1.name"] = "Good"
        entries["${CueBackup.PREFIX}1.text"] = cue()
        entries["${CueBackup.PREFIX}2.name"] = "Broken"
        entries["${CueBackup.PREFIX}2.text"] = "not a cue at all\n"
        entries["${CueBackup.PREFIX}3.name"] = " "
        entries["${CueBackup.PREFIX}3.text"] = cue()
        entries["${CueBackup.PREFIX}x.name"] = "Letters"
        entries["${CueBackup.PREFIX}x.text"] = cue()

        val plan = CueBackup.plan(entries)
        assertEquals(1, plan.restoredSheets)
        assertEquals(3, plan.skippedSheets)
        assertEquals("1", plan.entries[CueBackup.INDEX_KEY])
        assertEquals("1", plan.entries["favorites"])
        assertEquals("dark", plan.entries["settings.appearance"])
        assertNull(plan.entries["${CueBackup.PREFIX}2.text"])
        assertNull(plan.entries["${CueBackup.PREFIX}3.name"])
        assertNull(plan.entries["${CueBackup.PREFIX}x.text"])
    }

    @Test
    fun atMostSixtyFourSheetsAreRestoredAndTheIndexIsCanonical() {
        val plan = CueBackup.plan(sheets((1..65).toList()))
        assertEquals(64, plan.restoredSheets)
        assertEquals(1, plan.skippedSheets)
        assertEquals((1..64).joinToString(unit.toString()), plan.entries[CueBackup.INDEX_KEY])
        assertNull(plan.entries["${CueBackup.PREFIX}65.name"])
        assertNull(plan.entries["${CueBackup.PREFIX}65.text"])
    }

    @Test
    fun sheetsMissingFromTheIndexAreNotInstalledAsInvisibleState() {
        val entries = LinkedHashMap<String, String>()
        entries[CueBackup.INDEX_KEY] = "1"
        entries["${CueBackup.PREFIX}1.name"] = "Indexed"
        entries["${CueBackup.PREFIX}1.text"] = cue()
        entries["${CueBackup.PREFIX}2.name"] = "Hidden"
        entries["${CueBackup.PREFIX}2.text"] = cue()
        entries["${CueBackup.PREFIX}9.text"] = cue()

        val plan = CueBackup.plan(entries)
        assertEquals(1, plan.restoredSheets)
        assertEquals(2, plan.skippedSheets)
        assertEquals("1", plan.entries[CueBackup.INDEX_KEY])
        assertNull(plan.entries["${CueBackup.PREFIX}2.name"])
        assertNull(plan.entries["${CueBackup.PREFIX}9.text"])
    }

    @Test
    fun repeatedIndexIdsAndEmptyTokensCollapseIntoACanonicalIndex() {
        val entries = sheets(listOf(1))
        entries[CueBackup.INDEX_KEY] = listOf("1", "", "1").joinToString(unit.toString())
        val plan = CueBackup.plan(entries)
        assertEquals(1, plan.restoredSheets)
        assertEquals(0, plan.skippedSheets)
        assertEquals("1", plan.entries[CueBackup.INDEX_KEY])
    }

    @Test
    fun aCraftedIndexOnlyGetsItsFirstAllowedTokensExamined() {
        // A real store never has more than 64 index tokens, so tokens after the window are not
        // even allocated during preview; the invisible sheet key is still counted as skipped.
        val junk = (1..CueBackup.MAX_SHEETS).joinToString(unit.toString()) { "junk$it" }
        val entries = sheets(listOf(1))
        entries[CueBackup.INDEX_KEY] = junk + unit + "1"
        val plan = CueBackup.plan(entries)
        assertEquals(0, plan.restoredSheets)
        assertEquals(CueBackup.MAX_SHEETS + 1, plan.skippedSheets)
        assertEquals("", plan.entries[CueBackup.INDEX_KEY])
        assertNull(plan.entries["${CueBackup.PREFIX}1.text"])
    }

    @Test
    fun backupsWithoutCueStateKeepZeroCounts() {
        val text = DataBackup(storeOf("favorites" to "1")) { NOW }.export(library).text
        val preview = DataBackup(InMemoryKeyValueStore()).preview(text, library)
        assertEquals(0, preview.cueSheetsRestored)
        assertEquals(0, preview.cueSheetsSkipped)
    }

    @Test
    fun previewReportsAndAppliesOnlyValidCueState() {
        val text = handBuilt(
            listOf(
                "library.cue.index" to listOf("1", "2").joinToString(unit.toString()),
                "library.cue.1.name" to "Good",
                "library.cue.1.text" to cue(),
                "library.cue.2.name" to "Broken",
                "library.cue.2.text" to "TRACK 01 AUDIO\n",
            ),
        )
        val target = InMemoryKeyValueStore()
        val backup = DataBackup(target) { NOW }
        val preview = backup.preview(text, library)
        assertEquals(1, preview.cueSheetsRestored)
        assertEquals(1, preview.cueSheetsSkipped)
        assertEquals("1", preview.entries[CueBackup.INDEX_KEY])
        assertEquals(cue(), preview.entries["library.cue.1.text"])
        assertNull(preview.entries["library.cue.2.text"])
        assertTrue(target.snapshot().isEmpty(), "preview must not write")

        backup.apply(preview)
        assertEquals(listOf(ImportedCueSheet("1", "Good")), CueCatalog(target).entries())
    }
}
