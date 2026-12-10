package com.scamguard.app.domain

data class IncomingText(val value: String, val type: ScanType, val links: List<String>) {
    companion object {
        const val MAX_LENGTH = 8000

        fun parse(raw: CharSequence?): IncomingText? {
            if (raw == null || raw.length !in 1..MAX_LENGTH) return null
            val value = raw.toString().trim()
            if (value.isEmpty() || value.any { it.isISOControl() && it !in "\n\r\t" }) return null
            val candidate = if (value.startsWith("www.", ignoreCase = true)) "https://$value" else value
            if (LocalAnalysis.url(candidate) != null) return IncomingText(candidate, ScanType.URL, listOf(candidate))
            return IncomingText(value, ScanType.MESSAGE, LocalAnalysis.links(value))
        }
    }
}

class ScanGate {
    private var accepted = false

    fun take(values: List<String>): List<IncomingText> {
        if (accepted) return emptyList()
        val results = values.asSequence().mapNotNull(IncomingText::parse)
            .distinctBy(IncomingText::value).take(12).toList()
        accepted = results.isNotEmpty()
        return results
    }
}
