package com.scamguard.app.domain

import org.junit.Assert.*
import org.junit.Test

class IncomingTextTest {
    @Test fun standaloneUrlAndWwwOpenUrlReview() {
        assertEquals(ScanType.URL, IncomingText.parse(" https://example.org/ ")?.type)
        assertEquals("https://www.example.org", IncomingText.parse("www.example.org")?.value)
    }

    @Test fun mixedMessageStaysTextAndProvidesLinks() {
        val item = IncomingText.parse("Check https://example.org/ and visit us.")!!
        assertEquals(ScanType.MESSAGE, item.type)
        assertEquals(listOf("https://example.org/"), item.links)
        assertEquals(ScanType.MESSAGE, IncomingText.parse("tel:1234")?.type)
    }

    @Test fun rejectsEmptyOversizeAndControlCharacters() {
        listOf(null, "", "  ", "a".repeat(8001), "text\u0000bad").forEach { assertNull(IncomingText.parse(it)) }
    }

    @Test fun oneCapturePerLiveSessionAndUniqueCodesPerFrame() {
        val gate = ScanGate()
        assertTrue(gate.take(listOf(" ")).isEmpty())
        assertEquals(2, gate.take(listOf("https://example.org", "Hello", "Hello")).size)
        assertTrue(gate.take(listOf("A different code")).isEmpty())
        assertEquals(1, ScanGate().take(listOf("A different code")).size)
    }

    @Test fun shareIsBuiltFromAssessmentMetadataOnly() {
        val assessment = LocalAnalysis.url("https://example.org/?token=synthetic-fixture")!!
        val content = ShareSummary(assessment.type, assessment.score, assessment.risk, assessment.signals, 1)
            .format("test timestamp")
        assertTrue(content.contains("Risk index:"))
        assertTrue(content.contains("Recommendation:"))
        assertTrue(content.contains("test timestamp"))
        assertFalse(content.contains("example.org"))
        assertFalse(content.contains("synthetic-fixture"))
    }
}
