package com.scamguard.app.domain

data class HybridRisk(val combined: Int?, val risk: Risk, val completeness: String) {
    companion object {
        fun evaluate(local: Int, reputation: String?, rdap: String?): HybridRisk = when (reputation) {
            "THREAT_FOUND" -> HybridRisk(maxOf(local, 95), Risk.HIGH,
                if (rdap == "AVAILABLE") "COMPLETE" else "PARTIAL")
            "NO_MATCH" -> HybridRisk(local, Risk.classify(local),
                if (rdap == "AVAILABLE") "COMPLETE" else "PARTIAL")
            else -> HybridRisk(null, if (local >= 55) Risk.HIGH else Risk.UNKNOWN,
                if (rdap == "AVAILABLE") "PARTIAL" else "LOCAL_ONLY")
        }
    }
}
