package com.scamguard.app.domain

import java.io.ByteArrayInputStream
import java.io.File
import org.junit.Assert.*
import org.junit.Test

class MessageAnalysisTest {
    @Test fun recognizesInformalInvestmentSolicitation() {
        for (message in listOf("Ｄｅｐｏ skrg, garansi profit miliyaran!", "Modal 80 ribu besok jadi 8 juta")) {
            val assessment = LocalAnalysis.message(message)
            assertTrue(MessageCategory.INVESTMENT in MessageCategory.from(assessment.signals))
            assertEquals(Risk.HIGH, assessment.risk)
        }
    }

    @Test fun keepsSafetyWarningSeparateFromFraud() {
        val assessment = LocalAnalysis.message("Aku bakal membunuh kmu")
        assertEquals(Risk.UNKNOWN, assessment.risk)
        assertEquals(listOf(MessageCategory.VIOLENCE), MessageCategory.from(assessment.signals))
        assertFalse(Signal.INTIMIDATION in LocalAnalysis.message("I won't kill you").signals)
    }

    @Test fun respectsAdviceAndDoesNotTreatEveryTransferAsFraud() {
        for (message in listOf("Jangan pernah kirim OTP kepada siapa saja",
            "Never send your verification code", "Boleh trf uang makan tadi?")) {
            assertEquals(Risk.UNKNOWN, LocalAnalysis.message(message).risk)
        }
        val mixed = LocalAnalysis.message("Jangan beri OTP. Kirim kata sandi sekarang.")
        assertTrue(Signal.PASSWORD in mixed.signals)
        assertFalse(Signal.OTP in mixed.signals)
    }

    @Test fun modelAddsBoundedSolicitationEvidence() {
        val model = File("src/main/assets/${MessageClassifier.ASSET}").inputStream().use(MessageClassifier::load)
        val input = "Biaya verifikasi saldo harus dikirim ke nomor rekening ini."
        assertTrue(model.score(input) >= model.threshold)
        val hybrid = MessageAnalysis { model }.analyze(input)
        assertEquals(MessageMethod.HYBRID, hybrid.messageMethod)
        assertEquals(listOf(Signal.LEARNED_SOLICITATION), hybrid.signals)
        assertEquals(25, hybrid.score)
    }

    @Test fun corruptModelFallsBackToRules() {
        val result = MessageAnalysis {
            MessageClassifier.load(ByteArrayInputStream("wrong model format".encodeToByteArray()))
        }.analyze("Depo sekarang dijamin cuan")
        assertEquals(MessageMethod.RULES, result.messageMethod)
        assertEquals(Risk.HIGH, result.risk)
    }
}
