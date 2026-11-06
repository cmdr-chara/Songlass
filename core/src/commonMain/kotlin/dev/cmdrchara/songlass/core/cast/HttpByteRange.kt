package dev.cmdrchara.songlass.core.cast

/** Only a single byte range is served. Invalid and multi-range requests fail closed. */
sealed interface HttpByteRange {
    data object Full : HttpByteRange
    data class Partial(val first: Long, val last: Long) : HttpByteRange {
        val length: Long get() = last - first + 1
    }
    data object Unsatisfiable : HttpByteRange

    companion object {
        fun parse(header: String?, length: Long): HttpByteRange {
            if (length < 0) return Unsatisfiable
            if (header == null) return Full
            if (length == 0L || header.length > 100 || !header.startsWith("bytes=", ignoreCase = true)) return Unsatisfiable
            val match = Regex("([0-9]*)-([0-9]*)").matchEntire(header.substring(6).trim()) ?: return Unsatisfiable
            val (start, end) = match.destructured
            if (start.isEmpty()) {
                val suffix = end.toLongOrNull()?.takeIf { it > 0 } ?: return Unsatisfiable
                return Partial((length - suffix).coerceAtLeast(0), length - 1)
            }
            val first = start.toLongOrNull()?.takeIf { it in 0 until length } ?: return Unsatisfiable
            val last = if (end.isEmpty()) length - 1 else end.toLongOrNull()?.coerceAtMost(length - 1) ?: return Unsatisfiable
            return if (last < first) Unsatisfiable else Partial(first, last)
        }
    }
}
