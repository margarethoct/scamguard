package com.scamguard.app.domain

data class ShareSummary(
    val type: ScanType,
    val score: Int,
    val risk: Risk,
    val indicators: List<Signal>,
    val timeMillis: Long,
    val reputation: String? = null,
    val threats: List<String> = emptyList()
) {
    fun format(time: String): String = buildString {
        val tool = when (type) {
            ScanType.URL -> "URL Scanner"
            ScanType.MESSAGE -> "Message Analyzer"
            ScanType.PASSWORD -> "Password Analyzer"
            ScanType.DOMAIN -> "Domain Inspector"
        }
        appendLine("ScamGuard · $tool")
        if (type == ScanType.PASSWORD) {
            appendLine("Estimated strength: ${100 - score}/100")
        } else if (type != ScanType.DOMAIN) {
            appendLine("Risk level: ${risk.label}")
            if (risk != Risk.UNKNOWN) appendLine("Risk index: $score/100")
            if (type == ScanType.MESSAGE && Signal.INTIMIDATION in indicators) {
                appendLine("Safety warning: Potential violence or intimidation.")
            }
            if (type == ScanType.URL) {
                appendLine("Google Safe Browsing: " + (reputation?.replace('_', ' ') ?: "Check not performed"))
                if (threats.isNotEmpty()) {
                    appendLine("Potential threat types: " + threats.joinToString())
                    appendLine("Advisory provided by Google: https://developers.google.com/safe-browsing/v4/advisory")
                }
            }
        }
        appendLine("Checked: $time")
        appendLine("Indicators:")
        if (indicators.isEmpty()) appendLine("• No configured indicators matched.")
        indicators.forEach { appendLine("• ${it.explanation}") }
        appendLine("Recommendation: ${recommendation(type)}")
        append("On-device assessment. Verify important requests independently.")
    }

    companion object {
        fun recommendation(type: ScanType): String = when (type) {
            ScanType.URL -> "Verify the domain through a trusted source before opening the address or entering information."
            ScanType.MESSAGE -> "Verify the request through a separate trusted channel. Keep passwords and verification codes private."
            ScanType.PASSWORD -> "Use a unique password for each account. Save generated passwords in a trusted password manager."
            ScanType.DOMAIN -> "Verify the domain independently. Registration details alone do not establish safety."
        }
    }
}
