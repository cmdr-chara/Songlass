package dev.cmdrchara.songlass.core.playlists

import dev.cmdrchara.songlass.core.model.Track
import kotlin.math.abs

internal data class M3uPath(val path: String? = null, val issue: M3uIssueKind? = null)

/** Decode file URIs once; percent signs and plus signs in ordinary paths remain literal. */
internal fun localM3uPath(raw: String): M3uPath {
    if (raw.isEmpty() || raw.length > M3u.MAX_PATH_LENGTH || raw.any { it == '\u0000' || it == '\r' || it == '\n' }) {
        return M3uPath(issue = M3uIssueKind.Malformed)
    }
    val classified = raw.trimStart()
    if (classified.startsWith("file:", ignoreCase = true)) {
        val body = classified.substring(5)
        val path = if (body.startsWith("//")) {
            val authority = body.drop(2).substringBefore('/')
            if (authority.isNotEmpty() && !authority.equals("localhost", ignoreCase = true)) {
                return M3uPath(issue = M3uIssueKind.Unsupported)
            }
            body.drop(2 + authority.length)
        } else body
        if (!path.startsWith('/') || path.contains('?') || path.contains('#')) return M3uPath(issue = M3uIssueKind.Malformed)
        val decoded = decodeFilePath(path) ?: return M3uPath(issue = M3uIssueKind.Malformed)
        return M3uPath(decoded)
    }
    val windowsDrive = classified.length >= 3 && classified[0].isLetter() && classified[1] == ':' && (classified[2] == '\\' || classified[2] == '/')
    val colon = classified.indexOf(':')
    if (!windowsDrive && colon > 0 && classified.take(colon).all { it.isLetterOrDigit() || it in "+-." }) {
        return M3uPath(issue = M3uIssueKind.Unsupported)
    }
    // UNC paths address another machine, not a local recording.
    if (classified.startsWith("\\\\") || classified.startsWith("//")) return M3uPath(issue = M3uIssueKind.Unsupported)
    return M3uPath(raw)
}

private fun decodeFilePath(path: String): String? {
    val bytes = ArrayList<Byte>(path.length)
    var index = 0
    while (index < path.length) {
        if (path[index] == '%') {
            if (index + 2 >= path.length) return null
            val high = path[index + 1].digitToIntOrNull(16) ?: return null
            val low = path[index + 2].digitToIntOrNull(16) ?: return null
            bytes += ((high shl 4) or low).toByte()
            index += 3
        } else {
            val end = path.indexOf('%', index).takeIf { it >= 0 } ?: path.length
            bytes.addAll(path.substring(index, end).encodeToByteArray().toList())
            index = end
        }
    }
    val decoded = try { bytes.toByteArray().decodeToString(throwOnInvalidSequence = true) } catch (_: CharacterCodingException) { return null }
    return decoded.takeUnless { it.any { char -> char == '\u0000' || char == '\r' || char == '\n' || char == '\\' } }
}

private fun segments(path: String): List<String> = buildList {
    for (part in path.replace('\\', '/').split('/')) when (part) {
        "", "." -> Unit
        ".." -> if (isNotEmpty() && last() != "..") removeAt(lastIndex) else add(part)
        else -> add(part)
    }
}

internal data class M3uMatch(val track: Track? = null, val issue: M3uIssueKind? = null)

/**
 * A track plus the normalised tag forms matching compares. [Track] is immutable, so computing
 * them once per index build replaces the historical per-candidate `joinToString`/`lowercase`.
 */
private class IndexedTrack(val track: Track) {
    private val artistTag: String? = track.artist?.takeIf { it.isNotBlank() }

    val id: String = track.id
    val durationMs: Long = track.durationMs
    val titleKnown: Boolean = track.title.isNotBlank()
    val normalizedTitle: String = track.title.normalized()
    val artistKnown: Boolean = artistTag != null
    val normalizedArtist: String? = artistTag?.normalized()

    /**
     * The label the known-fact comparison used to rebuild for every candidate. It is only
     * needed when an entry carries a display label, so path-only users (CUE sheets) never pay
     * for it; the index is built and consumed on one thread, like the old local maps.
     */
    val normalizedLabel: String by lazy(LazyThreadSafetyMode.NONE) {
        listOfNotNull(artistTag, track.title).joinToString(" - ").singleLine().normalized()
    }
}

/**
 * A playlist entry with its normalised tag forms and duration limits, computed once per entry
 * instead of once per compared candidate.
 */
private class EntryFacts(entry: M3uEntry) {
    val normalizedTitle: String? = entry.title?.takeIf { it.isNotBlank() }?.normalized()
    val normalizedArtist: String? = entry.artist?.takeIf { it.isNotBlank() }?.normalized()
    val normalizedLabel: String? = entry.displayLabel?.normalized()
    val expectedDurationMs: Long? = entry.expectedDurationMs
    val durationToleranceMs: Long = entry.durationToleranceMs.coerceIn(1, 1_000)
}

/** Same known-fact comparison as before, now against precomputed normalised strings. */
private fun agrees(facts: EntryFacts, candidate: IndexedTrack): Boolean {
    val exactLabel = facts.normalizedLabel != null && facts.normalizedLabel == candidate.normalizedLabel
    if (!exactLabel) {
        if (facts.normalizedTitle != null && candidate.titleKnown &&
            facts.normalizedTitle != candidate.normalizedTitle) return false
        if (facts.normalizedArtist != null && candidate.artistKnown &&
            facts.normalizedArtist != candidate.normalizedArtist) return false
    }
    val expected = facts.expectedDurationMs
    return expected == null || candidate.durationMs <= 0 ||
        abs(expected - candidate.durationMs) <= facts.durationToleranceMs
}

/**
 * Ordered candidates with a lazily sorted duration view.
 *
 * The duration check is a necessary condition of [agrees], so an entry that declares a duration
 * only has to inspect tracks inside its tolerance window (plus path candidates whose duration is
 * unknown to the library). The matching outcome only distinguishes 0, 1 and 2+ compatible
 * candidates, so skipping the rest cannot change which track or issue is returned.
 */
private class CandidateBucket {
    private val all = mutableListOf<IndexedTrack>()
    private var sortedByDurationCache: List<IndexedTrack>? = null
    private var unknownDurationCache: List<IndexedTrack>? = null

    val isEmpty: Boolean get() = all.isEmpty()
    val size: Int get() = all.size

    fun add(track: IndexedTrack) {
        all.add(track)
    }

    fun single(): IndexedTrack = all.single()

    /** Up to two candidates that can still agree, in a deterministic duration order. */
    fun compatible(facts: EntryFacts): List<IndexedTrack> {
        val expected = facts.expectedDurationMs
        val compatible = ArrayList<IndexedTrack>(2)
        if (expected == null) {
            for (candidate in all) {
                if (agrees(facts, candidate)) {
                    compatible.add(candidate)
                    if (compatible.size == 2) break
                }
            }
            return compatible
        }
        val known = sortedByDuration()
        val lower = lowerBound(known, expected - facts.durationToleranceMs)
        val upper = upperBound(known, saturatedAdd(expected, facts.durationToleranceMs))
        for (index in lower until upper) {
            val candidate = known[index]
            if (agrees(facts, candidate)) {
                compatible.add(candidate)
                if (compatible.size == 2) return compatible
            }
        }
        for (candidate in unknownDuration()) {
            if (agrees(facts, candidate)) {
                compatible.add(candidate)
                if (compatible.size == 2) break
            }
        }
        return compatible
    }

    private fun sortedByDuration(): List<IndexedTrack> = sortedByDurationCache ?: all
        .filter { it.durationMs > 0 }
        .sortedBy { it.durationMs }
        .also { sortedByDurationCache = it }

    private fun unknownDuration(): List<IndexedTrack> = unknownDurationCache ?: all
        .filter { it.durationMs <= 0 }
        .also { unknownDurationCache = it }
}

/** First index whose duration is not below [durationMs]. */
private fun lowerBound(known: List<IndexedTrack>, durationMs: Long): Int {
    var low = 0
    var high = known.size
    while (low < high) {
        val middle = low + (high - low) / 2
        if (known[middle].durationMs < durationMs) low = middle + 1 else high = middle
    }
    return low
}

/** First index whose duration is above [durationMs]. */
private fun upperBound(known: List<IndexedTrack>, durationMs: Long): Int {
    var low = 0
    var high = known.size
    while (low < high) {
        val middle = low + (high - low) / 2
        if (known[middle].durationMs <= durationMs) low = middle + 1 else high = middle
    }
    return low
}

/** Tolerance is at most one second, but a hostile entry can still declare a huge duration. */
private fun saturatedAdd(value: Long, delta: Long): Long =
    if (value > Long.MAX_VALUE - delta) Long.MAX_VALUE else value + delta

/**
 * Path/name indexes; a reversed trie is built only for a queried, ambiguous basename.
 *
 * Normalised track facts are computed once here and same-title/artist candidates are also
 * indexed by duration, so the relocation fallback inspects O(log bucket + 2) candidates instead
 * of re-normalising the whole duplicate bucket for every playlist entry. Path lookups keep
 * insertion order and still use the same known-fact comparison; they only skip candidates whose
 * duration cannot satisfy the entry.
 */
internal class M3uLibraryIndex(tracks: List<Track>) {
    private data class PathTrack(val track: IndexedTrack, val parts: List<String>)

    private class PathNode {
        val children = mutableMapOf<String, PathNode>()
        val tracks = CandidateBucket()
    }

    private val byName = mutableMapOf<String, MutableList<PathTrack>>()
    private val roots = mutableMapOf<String, PathNode>()
    private val exact = mutableMapOf<String, CandidateBucket>()
    private val absolute = mutableMapOf<String, CandidateBucket>()
    private val fingerprints = mutableMapOf<Pair<String, String>, CandidateBucket>()
    private val duplicateIds = tracks.groupingBy { it.id }.eachCount().filterValues { it > 1 }.keys

    init {
        for (track in tracks) {
            val indexed = IndexedTrack(track)
            val relativePath = track.path?.takeIf(M3u::exportablePath)
            val absolutePath = track.absoluteFilePath?.takeIf(M3u::absoluteFilePath)
            if (relativePath != null) {
                exact.getOrPut(segments(relativePath).joinToString("/")) { CandidateBucket() }.add(indexed)
            }
            if (absolutePath != null) {
                absolute.getOrPut(segments(absolutePath).joinToString("/")) { CandidateBucket() }.add(indexed)
            }
            val path = absolutePath ?: relativePath
            if (path != null) {
                val parts = segments(path)
                parts.lastOrNull()?.lowercase()?.let { name ->
                    byName.getOrPut(name) { mutableListOf() }.add(PathTrack(indexed, parts))
                }
            }
            val normalizedArtist = indexed.normalizedArtist
            if (indexed.titleKnown && normalizedArtist != null && indexed.durationMs > 0) {
                fingerprints.getOrPut(indexed.normalizedTitle to normalizedArtist) { CandidateBucket() }.add(indexed)
            }
        }
    }

    fun match(entry: M3uEntry): M3uMatch {
        // parseDetailed has already decoded URIs; manually constructed entries still get bounds.
        if (entry.path.isEmpty() || entry.path.length > M3u.MAX_PATH_LENGTH || entry.path.any { it == '\u0000' || it == '\r' || it == '\n' }) {
            return M3uMatch(issue = M3uIssueKind.Malformed)
        }
        val parts = segments(entry.path)
        val joinedPath = parts.joinToString("/")
        // Equal storage-relative names on two volumes are different files. A real absolute
        // address can identify one without relying on tags or arbitrary scan ordering.
        val absoluteMatch = if (entry.path.startsWith('/')) absolute[joinedPath] else null
        if (absoluteMatch != null) return choosePath(entry, absoluteMatch)
        val direct = exact[joinedPath]
        if (direct != null) return choosePath(entry, direct)
        val name = parts.lastOrNull()?.lowercase()
        val sameName = name?.let { byName[it] }.orEmpty()
        var depth = 0
        if (sameName.size == 1) {
            val candidate = sameName.single()
            while (depth < parts.size && depth < candidate.parts.size &&
                parts[parts.lastIndex - depth].equals(candidate.parts[candidate.parts.lastIndex - depth], ignoreCase = true)) depth++
            if (depth >= 2 || depth == 1 && parts.size == 1) return chooseSingle(entry, candidate.track)
        } else if (sameName.isNotEmpty() && name != null) {
            var node = roots.getOrPut(name) {
                val root = PathNode()
                for (candidate in sameName) {
                    var branch = root
                    branch.tracks.add(candidate.track)
                    for (part in candidate.parts.asReversed().drop(1)) {
                        branch = branch.children.getOrPut(part.lowercase()) { PathNode() }
                        branch.tracks.add(candidate.track)
                    }
                }
                root
            }
            depth = 1
            for (part in parts.asReversed().drop(1)) {
                node = node.children[part.lowercase()] ?: break
                depth++
            }
            if (depth >= 2 || parts.size == 1) return choosePath(entry, node.tracks)
        }
        // A common basename alone cannot override a conflicting folder. Tags must prove a
        // unique plausible relocation, including the precision supplied by EXTINF.
        if (entry.title.isNullOrBlank() || entry.artist.isNullOrBlank() || entry.expectedDurationMs == null) {
            return M3uMatch(issue = if (depth > 0) M3uIssueKind.Ambiguous else M3uIssueKind.Missing)
        }
        val facts = EntryFacts(entry)
        val title = facts.normalizedTitle ?: return M3uMatch(issue = M3uIssueKind.Missing)
        val artist = facts.normalizedArtist ?: return M3uMatch(issue = M3uIssueKind.Missing)
        val candidates = fingerprints[title to artist]
        val compatible = candidates?.compatible(facts).orEmpty()
        return when {
            compatible.size == 1 && compatible.single().id !in duplicateIds -> M3uMatch(compatible.single().track)
            compatible.size > 1 || compatible.any { it.id in duplicateIds } -> M3uMatch(issue = M3uIssueKind.Ambiguous)
            candidates?.isEmpty == false -> M3uMatch(issue = M3uIssueKind.Conflict)
            else -> M3uMatch(issue = M3uIssueKind.Missing)
        }
    }

    private fun choosePath(entry: M3uEntry, candidates: CandidateBucket): M3uMatch {
        if (candidates.size == 1) return chooseSingle(entry, candidates.single())
        // Duplicate paths and equally long suffixes remain uncertain unless all competitors
        // have known conflicting metadata. Unknown fields do not disprove another candidate.
        if (entry.title.isNullOrBlank() || entry.artist.isNullOrBlank() || entry.expectedDurationMs == null) {
            return M3uMatch(issue = M3uIssueKind.Ambiguous)
        }
        val compatible = candidates.compatible(EntryFacts(entry))
        val only = compatible.singleOrNull()
        return when {
            only != null && only.durationMs > 0 && only.titleKnown && only.normalizedArtist != null &&
                only.id !in duplicateIds -> M3uMatch(only.track)
            compatible.isEmpty() -> M3uMatch(issue = M3uIssueKind.Conflict)
            else -> M3uMatch(issue = M3uIssueKind.Ambiguous)
        }
    }

    private fun chooseSingle(entry: M3uEntry, candidate: IndexedTrack): M3uMatch {
        if (candidate.id in duplicateIds) return M3uMatch(issue = M3uIssueKind.Ambiguous)
        return if (agrees(EntryFacts(entry), candidate)) M3uMatch(candidate.track)
        else M3uMatch(issue = M3uIssueKind.Conflict)
    }
}

private fun String.normalized(): String = trim().singleLine().lowercase()
