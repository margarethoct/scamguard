package com.scamguard.app.domain

import java.text.Normalizer
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException

class MessageAnalysis(private val classifier: (() -> MessageClassifier?)? = null) {
    fun analyze(input: String): Assessment {
        val clauses = MessageRules.clauses(input)
        val rules = MessageRules.indicators(input, clauses)
        val model = try { classifier?.invoke() }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { null }
        val eligible = rules.sumOf(Signal::points) < 25 &&
            Signal.INTIMIDATION !in rules && clauses.none { it.excluded } &&
            MessageRules.hasSolicitationContext(clauses)
        val score = try { model?.score(input) }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { null }
        val learnedMatch = score != null && model != null && score >= model.threshold
        val merged = if (eligible && learnedMatch) rules + Signal.LEARNED_SOLICITATION else rules
        return Assessment(ScanType.MESSAGE, merged, if (score == null) MessageMethod.RULES else MessageMethod.HYBRID)
    }
}

enum class MessageCategory(val label: String, val advice: String) {
    PHISHING("Potential phishing", "Use the official website or app to check the request."),
    INVESTMENT("Potential investment scam", "Verify the offer and provider independently before depositing money."),
    FINANCIAL("Potential financial fraud", "Confirm the recipient and reason using a contact you already trust."),
    GIVEAWAY("Potential fake giveaway", "Verify the promotion directly with the organizer. Avoid advance fees."),
    IMPERSONATION("Possible impersonation", "Contact the claimed person or organization through a known channel."),
    CREDENTIAL("Credential theft indicators", "Keep passwords and account information private."),
    OTP("OTP scam indicators", "Do not share one-time codes with another person."),
    ACCOUNT("Account suspension pressure", "Open account settings directly to verify account status."),
    ENGINEERING("Social engineering indicators", "Pause and verify the request before taking action."),
    EMPLOYMENT("Potential employment scam", "Verify the employer independently. Avoid paying upfront for a role."),
    ROMANCE("Potential romance scam", "Check the person's identity independently and avoid sending money under pressure."),
    EXTORTION("Potential extortion or blackmail", "Preserve the evidence and seek support before responding."),
    PAYMENT("Suspicious payment request", "Verify any required fee directly with the service."),
    LINK("Potentially malicious link", "Inspect the destination separately before opening it."),
    VIOLENCE("Potential violence or intimidation", "If you are in immediate danger, move to safety and contact local emergency services."),
    OTHER("Other suspicious message", "Check the sender and their request through a trusted channel."),
    CLEAR("No recognized risk indicators", "The available analysis is inconclusive and does not establish safety.");

    companion object {
        fun from(signals: List<Signal>): List<MessageCategory> = buildList {
            val evidence = signals.toSet()
            if (Signal.INTIMIDATION in evidence) add(VIOLENCE)
            if (Signal.BLACKMAIL in evidence) add(EXTORTION)
            if (Signal.EXAGGERATED_RETURN in evidence && Signal.INVESTMENT_OFFER in evidence) add(INVESTMENT)
            if (Signal.JOB_FEE in evidence) add(EMPLOYMENT)
            if (Signal.ROMANCE_PAYMENT in evidence) add(ROMANCE)
            if (Signal.PAYMENT_PRESSURE in evidence) {
                add(PAYMENT)
                if (Signal.PRIZE in evidence) add(GIVEAWAY)
                if (Signal.JOB_FEE !in evidence && Signal.PRIZE !in evidence) add(FINANCIAL)
            }
            if (Signal.OTP in evidence) add(OTP)
            if (Signal.PASSWORD in evidence || Signal.PERSONAL in evidence) add(CREDENTIAL)
            if (Signal.BLOCKED in evidence) add(ACCOUNT)
            if (Signal.INSTITUTION in evidence) add(IMPERSONATION)
            if (Signal.LINK in evidence) {
                add(LINK)
                if (any { it in setOf(ACCOUNT, CREDENTIAL, OTP, IMPERSONATION) }) add(PHISHING)
            }
            if (Signal.PRESSURE in evidence) add(ENGINEERING)
            if (isEmpty()) add(if (signals.isEmpty()) CLEAR else OTHER)
        }
    }
}

internal object MessageRules {
    data class Clause(val text: String, val excluded: Boolean, val hasLink: Boolean)
    private val clauses = Regex("[!?;\\n\\r]+|\\.(?=\\s|$)|[,、]\\s*(?=tetapi\\b|tapi\\b|but\\b)")
    private val tokens = Regex("[\\p{L}\\p{N}]+")
    private val urls = Regex("(?i)https?://[^\\s<>]+|(?<![\\w@])www\\.[^\\s<>]+")
    private val aliases = mapOf("depo" to "deposit", "depositt" to "deposit", "trf" to "transfer", "tf" to "transfer",
        "skrg" to "sekarang", "skrng" to "sekarang", "sekrang" to "sekarang", "cuan" to "untung",
        "keuntungan" to "untung", "miliaran" to "miliar", "miliyaran" to "miliar", "milyaran" to "miliar",
        "milyar" to "miliar", "jt" to "juta", "rb" to "ribu", "kmu" to "kamu", "nggak" to "tidak",
        "gak" to "tidak", "ga" to "tidak", "dijmin" to "dijamin")
    private val fuzzy = listOf("deposit", "transfer", "miliaran", "verifikasi", "dijamin")
    private val advice = Regex("\\b(?:jangan|do not|don t|never)\\s+(?:(?:pernah|ever)\\s+)?(?:kirim|berikan|bagikan|masukkan|transfer|bayar|klik|share|send|give|enter|pay|click|provide)\\b|\\b(?:contoh|example of|edukasi|security training|for training|simulasi|video game|in the game)\\b")
    private val disclaimReturns = Regex("\\b(?:tidak|bukan|tanpa) (?:ada )?(?:janji|jaminan|dijamin|garansi|untung|profit)\\b|\\b(?:no|not) (?:guaranteed|guarantee|promised)\\b")

    private fun normalize(value: String) = tokens.findAll(value).joinToString(" ") {
        val word = it.value
        aliases[word] ?: fuzzy.firstOrNull { candidate ->
            word.length >= 5 && word.first() == candidate.first() && near(word, candidate)
        }?.let { aliases[it] ?: it } ?: word
    }

    private fun near(word: String, target: String): Boolean {
        if (kotlin.math.abs(word.length - target.length) > 1) return false
        val i = word.indices.takeWhile { it < target.length && word[it] == target[it] }.size
        if (i == minOf(word.length, target.length)) return true
        return when {
            word.length == target.length -> word.substring(i + 1) == target.substring(i + 1)
            word.length > target.length -> word.substring(i + 1) == target.substring(i)
            else -> word.substring(i) == target.substring(i + 1)
        }
    }

    fun clauses(input: String): List<Clause> {
        val normalized = Normalizer.normalize(input, Normalizer.Form.NFKC).lowercase(Locale.ROOT)
            .replace(Regex("\\p{Cf}"), "")
        return clauses.split(normalized).mapNotNull { part ->
            val text = normalize(urls.replace(part, " "))
            val hasLink = urls.containsMatchIn(part)
            if (text.isBlank() && !hasLink) null else Clause(text, advice.containsMatchIn(text), hasLink)
        }
    }

    private fun phrase(values: String) = Regex("\\b(?:$values)\\b")
    private val urgency = phrase("urgent|immediately|act now|limited time|segera|secepatnya|hari ini juga|batas waktu|sekarang|right now")
    private val prize = phrase("prize|claim (?:your |the )?reward|lottery|giveaway|hadiah|undian|menang|reward")
    private val suspended = phrase("akun.{0,28}(?:blokir|ditutup|dinonaktifkan)|account.{0,32}(?:suspend\\w*|lock\\w*|blocked|closed)")
    private val request = "(?:send|share|provide|enter|verify|confirm|kirim|berikan|masukkan|sebutkan|bagikan|kirimkan|bagi)"
    private val otp = phrase("$request.{0,55}(?:otp|one time (?:code|password)|verification code|kode (?:verifikasi|keamanan))")
    private val password = phrase("$request.{0,55}(?:password|passcode|kata sandi|pin)")
    private val personal = phrase("$request.{0,60}(?:ktp|nik|passport|paspor|ssn|card number|nomor kartu|nomor rekening|tanggal lahir|date of birth)")
    private val pressure = phrase("keep (?:it |this )?secret|do not tell|don t tell|do not contact|jangan (?:beri tahu|hubungi|ceritakan)|rahasia|percaya saya")
    private val institution = phrase("this is (?:your bank|the police|customer support)|from (?:your bank|the tax office)|kami dari|atas nama|petugas (?:bank|pajak|polisi)|layanan pelanggan")
    private val pay = phrase("deposit|transfer|wire money|send money|payment required|kirim (?:uang|dana)|bayar|pay|top up|setor|remit")
    private val finance = phrase("deposit|modal|investasi|invest|capital|top up|setor|profit")
    private val profit = phrase("untung|profit|returns?|imbal hasil|jadi \\d+|becomes? \\d+")
    private val exceptional = phrase("miliar|kelipatan|lipat|dijamin|garansi|guaranteed|double|triples?|overnight|(?:jadi|becomes?) \\d+.{0,12}(?:juta|million)")
    private val condition = phrase("biaya (?:admin|administrasi|pendaftaran)|upfront|processing fee|fee first|terlebih dahulu|biaya aktivasi|unlock|activation fee|before.{0,18}(?:release|claim)|deposit to claim")
    private val job = phrase("loker|lowongan|pekerjaan|job offer|hiring|commission|komisi|online task|kerja")
    private val romance = phrase("sayang|cinta|romantic|my love|darling|sweetheart")
    private val extort = phrase("blackmail|(?:expose|leak|post).{0,30}(?:photos|pictures|private)|(?:sebar|sebarkan|bocorkan|unggah).{0,30}(?:foto|video|rahasia|aib)")
    private val threat = phrase("(?:i (?:will|shall|am going to|ll)|we will).{0,22}(?:kill|hurt|attack|beat).{0,20}(?:you|your)|(?:saya|aku|gue|gua|kami) (?:akan|bakal|mau).{0,22}(?:bunuh|membunuh|hajar|habisi|melukai).{0,19}(?:kamu|anda|lu|kau|keluarga)|(?:you ll regret|kamu akan menyesal)")

    private val moneyContext = phrase("fee|biaya|dana|saldo|funds|payout|uang|rekening")

    fun hasSolicitationContext(clauses: List<Clause>): Boolean =
        clauses.any { pay.containsMatchIn(it.text) || finance.containsMatchIn(it.text) ||
            moneyContext.containsMatchIn(it.text) }

    fun indicators(input: String, clauses: List<Clause>): List<Signal> {
        val active = clauses.filterNot { it.excluded }
        val text = active.joinToString(" . ") { it.text }
        fun has(rule: Regex) = active.any { rule.containsMatchIn(it.text) }
        val solicitation = has(pay)
        val investment = has(finance) && active.any { profit.containsMatchIn(it.text) &&
            exceptional.containsMatchIn(it.text) && !disclaimReturns.containsMatchIn(it.text) }
        val fee = solicitation && has(condition)
        val reward = has(prize)
        val role = has(institution)
        return buildList {
            if (has(urgency)) add(Signal.URGENCY)
            if (reward) add(Signal.PRIZE)
            if (has(suspended)) add(Signal.BLOCKED)
            if (has(otp)) add(Signal.OTP)
            if (active.any { c -> password.containsMatchIn(c.text) &&
                    !(otp.containsMatchIn(c.text) && "one time password" in c.text) }) add(Signal.PASSWORD)
            if (has(personal)) add(Signal.PERSONAL)
            if (role) add(Signal.INSTITUTION)
            if (has(pressure)) add(Signal.PRESSURE)
            if (investment) {
                add(Signal.INVESTMENT_OFFER)
                add(Signal.EXAGGERATED_RETURN)
            }
            if (fee) add(Signal.PAYMENT_PRESSURE)
            if (fee && has(job)) add(Signal.JOB_FEE)
            if (solicitation && has(romance)) add(Signal.ROMANCE_PAYMENT)
            if (has(extort) && (solicitation || "unless" in text || "kalau" in text)) add(Signal.BLACKMAIL)
            if (has(threat)) add(Signal.INTIMIDATION)
            if (solicitation && !fee && !investment &&
                (has(pressure) || has(suspended) || role || reward || has(personal))) add(Signal.TRANSFER)
            if (active.any { it.hasLink } &&
                LocalAnalysis.links(input).any { (LocalAnalysis.url(it)?.score ?: 0) >= 20 }) add(Signal.LINK)
        }
    }
}
