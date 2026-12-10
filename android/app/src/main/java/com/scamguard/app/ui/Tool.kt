package com.scamguard.app.ui

import android.util.Patterns
import com.scamguard.app.R
import java.net.URI

enum class Tool(val title: Int, val description: Int, val short: Int, val icon: Int, val pending: Int) {
    URL(R.string.url, R.string.url_desc, R.string.url_short, R.drawable.ic_url, R.string.url_pending),
    MESSAGE(R.string.message, R.string.message_desc, R.string.message_short, R.drawable.ic_message, R.string.message_pending),
    QR(R.string.qr, R.string.qr_desc, R.string.qr_short, R.drawable.ic_qr, R.string.qr_pending),
    PASSWORD(R.string.password, R.string.password_desc, R.string.password_short, R.drawable.ic_password, R.string.password_pending),
    DOMAIN(R.string.domain, R.string.domain_desc, R.string.domain_short, R.drawable.ic_domain, R.string.domain_pending);

    fun validationError(value: String): Int? = when (this) {
        URL -> if (runCatching {
            val uri = URI(value.trim())
            uri.scheme?.lowercase() in setOf("https", "http") && !uri.host.isNullOrEmpty()
        }.getOrDefault(false)) null else R.string.url_invalid
        DOMAIN -> if (Patterns.DOMAIN_NAME.matcher(value.trim()).matches() &&
            value.trim().contains('.') && !Patterns.IP_ADDRESS.matcher(value.trim()).matches()) null else R.string.domain_invalid
        MESSAGE -> if (value.isBlank()) R.string.message_invalid else null
        PASSWORD -> if (value.isEmpty()) R.string.password_invalid else null
        QR -> null
    }
}
