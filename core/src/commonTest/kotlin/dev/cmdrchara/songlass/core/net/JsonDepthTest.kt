package dev.cmdrchara.songlass.core.net

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class JsonDepthTest {
    @Test fun ordinaryDocumentsAreAccepted() {
        for (document in listOf(
            "{}",
            """{"status":200,"data":{"items":[{"id":"1","tags":[1,2,3]}]}}""",
            """{"text":"[[[ not nesting ]]]"}""",
            """{"escaped":"a \\" {{\\" quote"}""",
            """[{"a":{"b":{"c":1}}}]""",
        )) {
            assertFalse(JsonDepth.exceedsLimit(document), document)
        }
    }

    @Test fun depthAtTheLimitIsAccepted() {
        val atLimit = "[".repeat(JsonDepth.MAX_DEPTH) + "]".repeat(JsonDepth.MAX_DEPTH)
        assertFalse(JsonDepth.exceedsLimit(atLimit))
    }

    @Test fun documentsDeeperThanTheLimitAreRejected() {
        val tooDeep = "[".repeat(JsonDepth.MAX_DEPTH + 1) + "]".repeat(JsonDepth.MAX_DEPTH + 1)
        assertTrue(JsonDepth.exceedsLimit(tooDeep))

        val deeplyNestedObject = buildString {
            repeat(JsonDepth.MAX_DEPTH + 1) { append("{\"a\":") }
            append("1")
            repeat(JsonDepth.MAX_DEPTH + 1) { append('}') }
        }
        assertTrue(JsonDepth.exceedsLimit(deeplyNestedObject))
    }

    @Test fun bracketsInsideStringsDoNotCount() {
        val text = "\"" + "[".repeat(10_000) + "\""
        assertFalse(JsonDepth.exceedsLimit(text))
        val escaped = "\"" + "\\\"".repeat(10_000) + "\""
        assertFalse(JsonDepth.exceedsLimit(escaped))
    }

    @Test fun aLowerLimitCanBeRequested() {
        assertTrue(JsonDepth.exceedsLimit("[[[1]]]", maxDepth = 2))
        assertFalse(JsonDepth.exceedsLimit("[[1]]", maxDepth = 2))
    }
}
