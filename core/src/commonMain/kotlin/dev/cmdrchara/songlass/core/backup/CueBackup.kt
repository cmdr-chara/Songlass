package dev.cmdrchara.songlass.core.backup

import dev.cmdrchara.songlass.core.cue.CueSheets

/**
 * CUE state restored from a backup, limited like the interactive importer instead of trusting
 * arbitrary `library.cue.*` values. At most [MAX_SHEETS] sheets are kept, each needs a valid
 * name and a text within the importer's size bound that the CUE parser accepts. Invalid,
 * unindexed and over-limit sheets are skipped whole - never truncated - so a refresh reparses at
 * most what the importer itself could have produced, not unreviewed state. [Plan.entries] is the
 * complete store replacement for the CUE part: keys outside this namespace pass through untouched.
 */
internal object CueBackup {
    const val INDEX_KEY = "library.cue.index"
    const val PREFIX = "library.cue."
    const val NAME_SUFFIX = ".name"
    const val TEXT_SUFFIX = ".text"

    /** Mirrors `CueCatalog.save`, so a legitimate backup never loses a sheet. */
    const val MAX_SHEETS = 64
    const val MAX_NAME_CHARS = 256
    const val MAX_TEXT_CHARS = CueSheets.MAX_CHARS

    /** `CueCatalog` reads ids with at most 20 digits. */
    private const val MAX_ID_CHARS = 20

    /**
     * The index is scanned lazily and only this many non-empty tokens are examined. A store
     * written by `CueCatalog` never holds more than [MAX_SHEETS], so a crafted multi-megabyte
     * index cannot make the preview allocate millions of substrings.
     */
    private const val MAX_INDEX_TOKENS = MAX_SHEETS
    private const val UNIT = '\u001F'

    data class Plan(
        /** Original entries without skipped CUE keys, with a canonical index for the kept sheets. */
        val entries: Map<String, String>,
        val restoredSheets: Int,
        /** Sheets present in the backup but left out because they are invalid or over a limit. */
        val skippedSheets: Int,
    )

    fun plan(entries: Map<String, String>): Plan {
        val indexIds = LinkedHashSet<String>()
        var examined = 0
        for (token in entries[INDEX_KEY].orEmpty().splitToSequence(UNIT)) {
            if (token.isEmpty()) continue
            if (examined++ >= MAX_INDEX_TOKENS) break
            indexIds += token
        }
        // Ids without a usable index entry are never expanded, so they are reported as skipped
        // rather than installed as invisible state.
        val candidates = LinkedHashSet<String>(indexIds)
        entries.keys.mapNotNullTo(candidates, ::idOfSheetKey)

        val kept = LinkedHashMap<String, String>()
        val restoredIds = ArrayList<String>()
        for (id in indexIds) {
            if (restoredIds.size >= MAX_SHEETS) break
            if (!isSheetId(id)) continue
            val name = entries[PREFIX + id + NAME_SUFFIX] ?: continue
            val text = entries[PREFIX + id + TEXT_SUFFIX] ?: continue
            if (name.isBlank() || name.length > MAX_NAME_CHARS) continue
            if (text.length > MAX_TEXT_CHARS || CueSheets.parse(text) == null) continue
            kept[PREFIX + id + NAME_SUFFIX] = name
            kept[PREFIX + id + TEXT_SUFFIX] = text
            restoredIds += id
        }

        val filtered = LinkedHashMap<String, String>(entries.size)
        for ((key, value) in entries) if (!key.startsWith(PREFIX)) filtered[key] = value
        if (restoredIds.isNotEmpty()) {
            filtered[INDEX_KEY] = restoredIds.joinToString(UNIT.toString())
        } else if (INDEX_KEY in entries) {
            // Removing the last sheet leaves an empty index in a legitimate store; keep that
            // shape instead of making a valid backup restore to a different key set.
            filtered[INDEX_KEY] = ""
        }
        filtered.putAll(kept)
        return Plan(filtered, restoredIds.size, (candidates.size - restoredIds.size).coerceAtLeast(0))
    }

    private fun isSheetId(id: String): Boolean =
        id.isNotEmpty() && id.length <= MAX_ID_CHARS && id.all { it.isDigit() }

    private fun idOfSheetKey(key: String): String? {
        if (!key.startsWith(PREFIX)) return null
        val rest = key.removePrefix(PREFIX)
        return when {
            rest.endsWith(NAME_SUFFIX) -> rest.removeSuffix(NAME_SUFFIX).takeIf { it.isNotEmpty() }
            rest.endsWith(TEXT_SUFFIX) -> rest.removeSuffix(TEXT_SUFFIX).takeIf { it.isNotEmpty() }
            else -> null
        }
    }
}
