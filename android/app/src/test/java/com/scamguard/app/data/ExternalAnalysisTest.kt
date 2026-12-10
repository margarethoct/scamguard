package com.scamguard.app.data

import com.scamguard.app.domain.HybridRisk
import com.scamguard.app.domain.Risk
import java.io.IOException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import retrofit2.Response

class ExternalAnalysisTest {
    @Test fun providerThreatCannotBeHiddenByLowLocalScore() {
        assertEquals(HybridRisk(95, Risk.HIGH, "PARTIAL"), HybridRisk.evaluate(0, "THREAT_FOUND", "TIMEOUT"))
        assertEquals(100, HybridRisk.evaluate(100, "THREAT_FOUND", "AVAILABLE").combined)
    }

    @Test fun noMatchPreservesLocalSignalsAndUnknownHasNoCombinedScore() {
        assertEquals(HybridRisk(80, Risk.HIGH, "COMPLETE"), HybridRisk.evaluate(80, "NO_MATCH", "AVAILABLE"))
        assertEquals(HybridRisk(null, Risk.UNKNOWN, "PARTIAL"), HybridRisk.evaluate(0, "NOT_CONFIGURED", "AVAILABLE"))
        assertEquals(Risk.HIGH, HybridRisk.evaluate(75, "TIMEOUT", "UNAVAILABLE").risk)
    }

    @Test fun matchesRangeSuffixAndIgnoresPadding() {
        val suffix = "A".repeat(35)
        val other = "B".repeat(35)
        assertEquals(BreachResult.Found(450), BreachRepository.parseRange("$other:0\r\n$suffix:450\r\n", suffix))
        assertEquals(BreachResult.NotFound, BreachRepository.parseRange("$suffix:0", suffix))
        assertEquals(BreachResult.Unavailable, BreachRepository.parseRange("not a range result", suffix))
    }

    @Test fun knownPublicDemoPasswordHasFiveCharacterPrefix() {
        val query = BreachQuery.forPassword("password")
        assertEquals("5BAA6", query.prefix)
        assertEquals(35, query.suffix.length)
    }

    @Test fun repositoryDistinguishesMissingServiceInvalidPayloadAndNetworkFailure() = runBlocking {
        assertEquals(ExternalResult.Failed("NOT_CONFIGURED"), SecurityRepository(null).inspect("example.org", true))
        val invalid = object : SecurityApi {
            override suspend fun url(request: UrlRequest): Response<SecurityEnvelope> =
                Response.success(SecurityEnvelope(SecurityData(Reputation("NO_MATCH", listOf("MALWARE")), null, null)))
            override suspend fun domain(request: DomainRequest): Response<SecurityEnvelope> = throw IOException()
        }
        val repository = SecurityRepository(invalid)
        assertEquals(ExternalResult.Failed("INVALID_RESPONSE"), repository.inspect("https://example.org", false))
        assertEquals(ExternalResult.Failed("UNAVAILABLE"), repository.inspect("example.org", true))
    }
}
