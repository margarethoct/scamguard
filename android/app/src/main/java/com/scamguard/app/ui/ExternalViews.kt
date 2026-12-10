package com.scamguard.app.ui

import com.scamguard.app.data.BreachResult
import com.scamguard.app.data.ExternalResult
import com.scamguard.app.data.RdapResult
import com.scamguard.app.domain.HybridRisk
import java.util.Locale

fun statusLabel(status: String?): String = when (status) {
    "AUTH_ERROR" -> "Provider authorization failed"
    "NO_MATCH" -> "No known threat match"
    "THREAT_FOUND" -> "Known threat match"
    null -> "Unavailable"
    else -> status.lowercase(Locale.ROOT).replace('_', ' ').replaceFirstChar(Char::uppercase)
}

fun externalLines(state: CheckState, localScore: Int, password: Boolean, domain: Boolean): List<String> = when (state) {
    CheckState.Idle -> listOf(when {
        password -> "Pwned Passwords · Check not performed."
        domain -> "RDAP lookup not performed."
        else -> "External reputation not checked."
    })
    CheckState.Loading -> listOf("Checking online…")
    is CheckState.Password -> listOf(when (val breach = state.result) {
        BreachResult.NotFound -> "Pwned Passwords · Not found in known breaches. This does not guarantee safety."
        BreachResult.Unavailable -> "Pwned Passwords · Check unavailable. Go back to retry."
        is BreachResult.Found -> "Pwned Passwords · Breach detected (${breach.count} occurrences). Replace this password wherever it is used."
    })
    is CheckState.UrlOrDomain -> when (val check = state.result) {
        is ExternalResult.Failed -> listOf("Online check · " + statusLabel(check.status) +
            if (domain) ". Registration unavailable." else ". Local assessment remains available.")
        is ExternalResult.Checked -> buildList {
            val data = check.data
            data.reputation?.let { reputation ->
                val hybrid = HybridRisk.evaluate(localScore, reputation.status, data.rdap?.status)
                add("Google Safe Browsing · " + statusLabel(reputation.status))
                add("Combined risk index · " + (hybrid.combined?.let { "$it/100 · ${hybrid.risk.label} risk" }
                    ?: "Unavailable · ${hybrid.risk.label}"))
                add("Coverage · " + statusLabel(hybrid.completeness))
                if (reputation.status == "THREAT_FOUND") add("Google Safe Browsing flagged this address. Avoid opening it. The service can miss threats or flag legitimate sites. " +
                    reputation.threats.orEmpty().joinToString { statusLabel(it) })
                if (reputation.status == "NO_MATCH") add("No known match does not guarantee safety.")
            }
            data.rdap?.let { addAll(domainLines(it)) }
            add("Provider check time · ${data.checkedAt}")
        }
    }
}

private fun domainLines(value: RdapResult): List<String> = buildList {
    add("RDAP · " + statusLabel(value.status))
    value.source?.let { add("Source · $it") }
    val record = value.registration ?: return@buildList
    val fields = linkedMapOf("Registered domain" to record.domain, "Registration" to record.registration,
        "Expiration" to record.expiration, "Last updated" to record.updated,
        "Domain age" to record.ageDays?.let { "$it days" }, "Registrar" to record.registrar,
        "Status" to record.statuses?.takeIf { it.isNotEmpty() }?.joinToString(),
        "Nameservers" to record.nameservers?.takeIf { it.isNotEmpty() }?.joinToString())
    fields.forEach { (name, content) -> add("$name · ${content ?: "Unavailable"}") }
}
