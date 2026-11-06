package dev.cmdrchara.songlass.core.cast

import kotlin.test.Test
import kotlin.test.assertEquals

class HttpByteRangeTest {
    @Test fun supportsSeekOpenEndAndSuffix() {
        assertEquals(HttpByteRange.Full, HttpByteRange.parse(null, 100))
        assertEquals(HttpByteRange.Partial(20, 39), HttpByteRange.parse("bytes=20-39", 100))
        assertEquals(HttpByteRange.Partial(20, 99), HttpByteRange.parse("bytes=20-", 100))
        assertEquals(HttpByteRange.Partial(80, 99), HttpByteRange.parse("bytes=-20", 100))
        assertEquals(HttpByteRange.Partial(0, 99), HttpByteRange.parse("bytes=-200", 100))
        assertEquals(HttpByteRange.Partial(90, 99), HttpByteRange.parse("bytes=90-900", 100))
    }

    @Test fun rejectsMalformedOverflowAndMultipartRanges() {
        for (value in listOf("bytes=100-", "bytes=40-20", "bytes=-0", "bytes=-", "bytes=0-1,4-8", "items=1-3",
            "bytes=9223372036854775808-", "bytes=0-9223372036854775808", "bytes=+1-4", "bytes=0-1\r\nX: y")) {
            assertEquals(HttpByteRange.Unsatisfiable, HttpByteRange.parse(value, 100), value)
        }
        assertEquals(HttpByteRange.Unsatisfiable, HttpByteRange.parse("bytes=0-", 0))
    }

    @Test fun representsLargeFilesWithoutIntegerTruncation() {
        val length = 6_000_000_000L
        assertEquals(HttpByteRange.Partial(5_000_000_000L, length - 1), HttpByteRange.parse("bytes=5000000000-", length))
    }
}
