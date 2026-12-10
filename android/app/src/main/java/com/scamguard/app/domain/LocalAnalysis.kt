package com.scamguard.app.domain

import java.net.IDN
import java.net.URI
import java.security.SecureRandom
import java.util.Locale

enum class ScanType { URL, MESSAGE, PASSWORD, DOMAIN }

enum class Risk(val label: String) {
    LOW("Low"), MEDIUM("Medium"), HIGH("High"), UNKNOWN("Inconclusive");

    companion object {
        fun classify(score: Int) = when {
            score >= 55 -> HIGH
            score >= 25 -> MEDIUM
            else -> LOW
        }
    }
}

enum class Signal(val points: Int, val explanation: String) {
    HTTP(15, "HTTP does not encrypt traffic between the device and the site."),
    STRUCTURE(20, "User information, an unusual port, encoding or excessive length obscures the address."),
    IP(25, "An IP address is used in place of a named host."),
    SHORTENER(20, "A known shortening host may conceal the final destination."),
    IDN(20, "The internationalized hostname warrants comparison with the expected spelling."),
    SUBDOMAINS(15, "The host has several labels and may obscure the domain you expected."),
    BRAND(35, "A familiar brand appears in an unexpected hostname."),
    URL_KEYWORDS(15, "The address contains terms associated with account, payment or credential requests."),
    URGENCY(15, "The message pressures you to act quickly."),
    PRIZE(20, "The message offers a prize or reward."),
    BLOCKED(20, "The message threatens an account restriction."),
    OTP(40, "The message asks for a one-time verification code."),
    PASSWORD(40, "The message asks for a password or PIN."),
    TRANSFER(30, "The message asks you to send money."),
    PRESSURE(20, "The message uses secrecy, intimidation or pressure to bypass normal checks."),
    INSTITUTION(15, "The message claims to represent an institution. Its identity needs independent verification."),
    PERSONAL(25, "The message asks for personal or financial information."),
    LINK(25, "At least one link has meaningful local URL risk indicators."),
    SHORT_PASSWORD(35, "Use at least 15 characters for a password used on its own."),
    COMMON_PASSWORD(65, "Avoid common passwords and predictable words."),
    REPEATED(30, "Avoid repeated characters or repeated blocks."),
    SEQUENCE(25, "Avoid keyboard runs and obvious letter or number sequences."),
    LIMITED_VARIETY(10, "Use a longer passphrase or a generated password to improve variety.")
}

data class Assessment(val type: ScanType, val signals: List<Signal>) {
    val score: Int get() = signals.sumOf(Signal::points).coerceAtMost(100)
    val risk: Risk get() = if (type == ScanType.DOMAIN || type == ScanType.MESSAGE && signals.isEmpty()) Risk.UNKNOWN else Risk.classify(score)
}

object LocalAnalysis {
    private val shorteners = setOf("bit.ly", "tinyurl.com", "t.co", "ow.ly", "is.gd", "cutt.ly", "s.id", "rebrand.ly")
    private val brands = mapOf("paypal" to "paypal.com", "google" to "google.com",
        "microsoft" to "microsoft.com", "apple" to "apple.com", "whatsapp" to "whatsapp.com",
        "tokopedia" to "tokopedia.com", "bca" to "bca.co.id")
    private val urlTerms = Regex("""(?:^|[^a-z])(?:login|signin|verify|verification|secure|account|update|billing|otp|password|verifikasi|hadiah|rekening)(?:[^a-z]|$)""")
    private val ipv4 = Regex("""(?:[0-9]{1,3}\.){3}[0-9]{1,3}""")
    private val webLink = Regex("""(?i)https?://[^\s<>"\p{Cf}]+|(?<![\w@])www\.[^\s<>"\p{Cf}]+""")
    private val rules = listOf(
        Signal.URGENCY to """\b(urgent|immediately|act now|limited time|within \d+ (hours?|minutes?)|segera|secepatnya|hari ini juga|batas waktu)\b""",
        Signal.PRIZE to """\b(prize|claim (your |the )?reward|lottery|giveaway|hadiah|undian|menang|klaim hadiah)\b""",
        Signal.BLOCKED to """\b(account.{0,28}(suspend|lock|blocked|closed)|akun.{0,28}(blokir|ditutup|dinonaktifkan))""",
        Signal.OTP to """\b(send|share|provide|enter|verify|kirim|berikan|masukkan|sebutkan|bagikan)\b.{0,55}\b(otp|one.time (code|password)|verification code|kode verifikasi)\b""",
        Signal.PASSWORD to """\b(send|share|provide|enter|confirm|kirim|berikan|masukkan|sebutkan|bagikan)\b.{0,55}\b(password|passcode|kata sandi|pin)\b""",
        Signal.TRANSFER to """\b(wire money|send money|bank transfer|transfer (uang|dana|ke)|kirim (uang|dana)|bayar sekarang|payment required)\b""",
        Signal.PRESSURE to """\b(keep (it |this )?secret|do not tell|don.t tell|do not contact|jangan (beri tahu|hubungi|ceritakan)|rahasia|percaya saya)\b""",
        Signal.INSTITUTION to """\b(this is (your bank|the police|customer support)|from (your bank|the tax office)|kami dari|atas nama|petugas (bank|pajak|polisi)|layanan pelanggan)\b""",
        Signal.PERSONAL to """\b(send|share|provide|confirm|verify|kirim|berikan|masukkan|unggah|konfirmasi)\b.{0,60}\b(ktp|nik|passport|paspor|ssn|card number|nomor kartu|nomor rekening|tanggal lahir|date of birth)\b"""
    ).map { (signal, pattern) -> signal to Regex(pattern, setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)) }

    fun url(input: String): Assessment? {
        val value = input.trim()
        if (value.length !in 1..2048 || value.any { it.isWhitespace() || it.isISOControl() }) return null
        val uri = try { URI(value) } catch (_: java.net.URISyntaxException) { return null }
        val scheme = uri.scheme?.lowercase(Locale.ROOT)
        if (scheme != "http" && scheme != "https") return null
        val authority = uri.rawAuthority ?: return null
        val hostPort = authority.substringAfterLast('@')
        val ipv6 = hostPort.startsWith('[')
        val rawHost = if (ipv6) uri.host ?: return null else hostPort.substringBefore(':')
        val port = hostPort.removePrefix(rawHost)
        if (port.isNotEmpty() && (!port.startsWith(':') || port.drop(1).toIntOrNull() !in 1..65535)) return null
        val host = if (ipv6) rawHost else try {
            IDN.toASCII(rawHost.removeSuffix("."), IDN.USE_STD3_ASCII_RULES).lowercase(Locale.ROOT)
        } catch (_: IllegalArgumentException) { return null }
        if (host.isEmpty() || host.length > 253) return null
        val labels = host.split('.')
        val ip = ipv6 || (ipv4.matches(host) && labels.all { it.toInt() <= 255 }) ||
            Regex("""(?:0x[0-9a-f]+|\d+)(?:\.(?:0x[0-9a-f]+|\d+)){0,3}""").matches(host)
        val signals = buildList {
            if (scheme == "http") add(Signal.HTTP)
            if ('@' in authority || port.isNotEmpty() && port != (if (scheme == "https") ":443" else ":80") ||
                '%' in (uri.rawPath ?: "") || value.length > 120 || !ip && labels.size < 2) add(Signal.STRUCTURE)
            if (ip) add(Signal.IP)
            if (shorteners.any { host == it || host.endsWith(".$it") }) add(Signal.SHORTENER)
            if (labels.any { it.startsWith("xn--") }) add(Signal.IDN)
            if (!ip && labels.size >= 5) add(Signal.SUBDOMAINS)
            if (brands.any { (brand, official) ->
                    host != official && !host.endsWith(".$official") &&
                        labels.any { label -> label == brand || label.startsWith("$brand-") || label.endsWith("-$brand") }
                }) add(Signal.BRAND)
            if (urlTerms.containsMatchIn((host + (uri.path ?: "") + " " + (uri.query ?: "")).lowercase(Locale.ROOT))) {
                add(Signal.URL_KEYWORDS)
            }
        }
        return Assessment(ScanType.URL, signals)
    }

    fun links(message: String): List<String> = webLink.findAll(message).map {
        val link = it.value.trimEnd('.', ',', ';', '!', '?', ')', ']', '}')
        if (link.startsWith("www.", ignoreCase = true)) "https://$link" else link
    }.filter { url(it) != null }.distinct().take(12).toList()

    fun message(input: String): Assessment {
        val signals = rules.filter { (_, pattern) -> pattern.containsMatchIn(input) }.map { it.first }
        return Assessment(ScanType.MESSAGE, if (links(input).any { (url(it)?.score ?: 0) >= 20 }) signals + Signal.LINK else signals)
    }

    fun password(input: String): Assessment {
        val normalized = input.lowercase(Locale.ROOT)
        val signals = buildList {
            val length = input.codePointCount(0, input.length)
            if (length < 15) add(Signal.SHORT_PASSWORD)
            if (Regex("""(?:password|passw0rd|qwerty|letmein|admin|iloveyou|welcome|sandi|rahasia|123456|111111)[0-9!@#$]*""")
                    .matches(normalized)) add(Signal.COMMON_PASSWORD)
            if (Regex("""(.)\1{3,}|^(.{1,8})\2{2,}$""").containsMatchIn(normalized)) add(Signal.REPEATED)
            val sequences = listOf("0123456789", "abcdefghijklmnopqrstuvwxyz", "qwertyuiop", "asdfghjkl", "zxcvbnm")
            if (normalized.windowed(4).any { chunk -> sequences.any { chunk in it || chunk.reversed() in it } }) add(Signal.SEQUENCE)
            if (length < 20 && input.toSet().size < 10) add(Signal.LIMITED_VARIETY)
        }
        return Assessment(ScanType.PASSWORD, signals)
    }

    fun generatePassword(random: SecureRandom = SecureRandom()): String {
        val groups = listOf("ABCDEFGHJKLMNPQRSTUVWXYZ", "abcdefghijkmnopqrstuvwxyz", "23456789", "!@#%+-_")
        val all = groups.joinToString("")
        val chars = groups.map { it[random.nextInt(it.length)] }.toMutableList()
        repeat(20) { chars.add(all[random.nextInt(all.length)]) }
        for (index in chars.lastIndex downTo 1) {
            val other = random.nextInt(index + 1)
            val value = chars[index]
            chars[index] = chars[other]
            chars[other] = value
        }
        return chars.joinToString("")
    }
}
