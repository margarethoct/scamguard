package com.scamguard.app.ui

import com.scamguard.app.data.ScanRecord
import com.scamguard.app.domain.Risk
import com.scamguard.app.domain.ScanType
import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryFilterTest {
    private val url = ScanRecord(id = 2, createdAt = 200, type = "URL", risk = "HIGH", score = 15,
        indicators = "HTTP", combined = 95)
    private val message = ScanRecord(id = 1, createdAt = 100, type = "MESSAGE", risk = "MEDIUM", score = 40,
        indicators = "OTP")
    private val newestFirst = listOf(url, message)

    @Test fun searchesTheCombinedScoreShownInHistory() {
        assertEquals(listOf(url), HistoryFilter(search = "95").apply(newestFirst))
    }

    @Test fun typeRiskAndIndicatorFiltersCombine() {
        assertEquals(listOf(message), HistoryFilter(search = "verification code", type = ScanType.MESSAGE,
            risk = Risk.MEDIUM).apply(newestFirst))
        assertEquals(emptyList<ScanRecord>(), HistoryFilter(type = ScanType.URL, risk = Risk.MEDIUM).apply(newestFirst))
    }

    @Test fun ascendingOrderPreservesRecords() {
        assertEquals(listOf(message, url), HistoryFilter(newest = false).apply(newestFirst))
    }
}
