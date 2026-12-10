package com.scamguard.app.domain

import org.junit.Assert.*
import org.junit.Test

class LocalAnalysisTest {
    @Test fun rejectsMalformedOrUnsupportedUrls() {
        listOf("javascript:void(0)", "https://", "https://example.org:65536", "https://ex ample.org",
            "https://example.org/%ZZ").forEach { assertNull(it, LocalAnalysis.url(it)) }
    }

    @Test fun acceptsOrdinaryHttps() {
        val result = LocalAnalysis.url("https://example.org/")!!
        assertEquals(0, result.score)
        assertEquals(Risk.LOW, result.risk)
    }

    @Test fun identifiesNetworkAndStructureIndicators() {
        val result = LocalAnalysis.url("http://name@192.0.2.20:8080/verify")!!
        assertEquals(setOf(Signal.HTTP, Signal.STRUCTURE, Signal.IP, Signal.URL_KEYWORDS), result.signals.toSet())
        assertEquals(75, result.score)
        assertTrue(Signal.IP in LocalAnalysis.url("https://[2001:db8::1]/")!!.signals)
    }

    @Test fun distinguishesShortenerFromSimilarHost() {
        assertTrue(Signal.SHORTENER in LocalAnalysis.url("https://bit.ly/a")!!.signals)
        assertFalse(Signal.SHORTENER in LocalAnalysis.url("https://bit.ly.example.org/a")!!.signals)
    }

    @Test fun recognizesIdnAndSuffixBoundary() {
        assertTrue(Signal.IDN in LocalAnalysis.url("https://bücher.example/")!!.signals)
        assertTrue(Signal.BRAND in LocalAnalysis.url("https://login.paypal.example.org/")!!.signals)
        assertFalse(Signal.BRAND in LocalAnalysis.url("https://login.paypal.com/")!!.signals)
    }

    @Test fun classificationBoundaries() {
        assertEquals(Risk.LOW, Risk.classify(24))
        assertEquals(Risk.MEDIUM, Risk.classify(25))
        assertEquals(Risk.MEDIUM, Risk.classify(54))
        assertEquals(Risk.HIGH, Risk.classify(55))
    }

    @Test fun scoresIndonesianMessageAndCapsAtHundred() {
        val result = LocalAnalysis.message("Kami dari bank. Segera kirim kode verifikasi. Akun diblokir. Transfer dana dan berikan nomor kartu.")
        assertTrue(result.signals.containsAll(listOf(Signal.INSTITUTION, Signal.URGENCY, Signal.OTP, Signal.BLOCKED,
            Signal.TRANSFER, Signal.PERSONAL)))
        assertEquals(100, result.score)
    }

    @Test fun scoresEnglishMessageAndExtractsDistinctLinks() {
        val message = "Act now. Claim your reward and share your password. (https://bit.ly/demo). https://bit.ly/demo"
        assertEquals(listOf("https://bit.ly/demo"), LocalAnalysis.links(message))
        assertTrue(LocalAnalysis.message(message).signals.containsAll(listOf(Signal.URGENCY, Signal.PRIZE, Signal.PASSWORD, Signal.LINK)))
    }

    @Test fun noMessageEvidenceIsInconclusive() {
        assertEquals(Risk.UNKNOWN, LocalAnalysis.message("See you tomorrow.").risk)
    }

    @Test fun ratesCommonAndRepeatedPasswords() {
        assertTrue(Signal.COMMON_PASSWORD in LocalAnalysis.password("password123").signals)
        assertTrue(Signal.REPEATED in LocalAnalysis.password("abcabcabcabc").signals)
        assertTrue(Signal.SEQUENCE in LocalAnalysis.password("a!_a1234xyz").signals)
        assertTrue(Signal.SHORT_PASSWORD in LocalAnalysis.password("123").signals)
    }

    @Test fun generatorProducesStrongVariedValues() {
        val generated = List(20) { LocalAnalysis.generatePassword() }
        assertEquals(20, generated.toSet().size)
        generated.forEach {
            assertEquals(24, it.length)
            assertTrue(it.any(Char::isUpperCase))
            assertTrue(it.any(Char::isLowerCase))
            assertTrue(it.any(Char::isDigit))
            assertTrue(it.any { char -> !char.isLetterOrDigit() })
        }
    }
}
