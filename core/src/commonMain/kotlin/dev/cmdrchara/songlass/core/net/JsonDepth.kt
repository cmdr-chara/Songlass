package dev.cmdrchara.songlass.core.net

/**
 * Depth check for JSON produced by remote services, run before a recursive parser sees it.
 *
 * Android's `org.json` tokenizer is recursive: a deeply nested but otherwise valid document can
 * exhaust the thread stack with a `StackOverflowError`. That is an `Error`, so the `catch (Exception)`
 * guards around network parsing do not see it and the process dies. This scan is linear,
 * allocation-free and rejects over-deep documents before they reach the parser.
 */
object JsonDepth {
    /**
     * Far above any provider payload the app uses (lyrics envelopes are ~10 levels) and far below
     * the depth that endangers the stack on an Android app thread.
     */
    const val MAX_DEPTH = 64

    /** True when the document nests deeper than [maxDepth]; brackets inside strings are ignored. */
    fun exceedsLimit(text: String, maxDepth: Int = MAX_DEPTH): Boolean {
        require(maxDepth >= 0) { "maxDepth must not be negative" }
        var depth = 0
        var inString = false
        var escaped = false
        for (character in text) {
            if (inString) {
                when {
                    escaped -> escaped = false
                    character == '\\' -> escaped = true
                    character == '"' -> inString = false
                }
                continue
            }
            when (character) {
                '"' -> inString = true
                '{', '[' -> {
                    depth++
                    if (depth > maxDepth) return true
                }
                '}', ']' -> if (depth > 0) depth--
            }
        }
        return false
    }
}
