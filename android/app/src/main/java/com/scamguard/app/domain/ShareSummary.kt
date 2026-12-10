package com.scamguard.app.domain

data class ShareSummary(
    val type: ScanType,
    val score: Int,
    val risk: Risk,
    val indicators: List<Signal>,
    val timeMillis: Long
) {
    fun format(time: String): String = buildString {
        val tool = when (type) {
            ScanType.URL -> "URL Scanner"
            ScanType.MESSAGE -> "Message Analyzer"
            ScanType.PASSWORD -> "Password Analyzer"
        }
        appendLine("ScamGuard · $tool")
        if (type == ScanType.PASSWORD) {
            appendLine("Estimated strength: ${100 - score}/100")
            appendLine("Breach check not performed.")
        } else {
            appendLine("Risk level: ${risk.label}")
            appendLine("Risk index: $score/100")
            if (type == ScanType.URL) appendLine("External reputation not checked.")
        }
        appendLine("Checked: $time")
        appendLine("Indicators:")
        if (indicators.isEmpty()) appendLine("• No configured indicators matched.")
        indicators.forEach { appendLine("• ${it.explanation}") }
        appendLine("Recommendation: ${recommendation(type)}")
        append("Local assessment based on configured rules.")
    }

    companion object {
        fun recommendation(type: ScanType): String = when (type) {
            ScanType.URL -> "Verify the domain through a trusted source before opening the address or entering information."
            ScanType.MESSAGE -> "Verify the request through a separate trusted channel. Keep passwords and verification codes private."
            ScanType.PASSWORD -> "Use a unique password for each account. Save generated passwords in a trusted password manager."
        }
    }
}
