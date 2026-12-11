package com.scamguard.app.ui

import android.os.Bundle
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.net.Uri
import android.widget.LinearLayout
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.scamguard.app.BuildConfig
import com.scamguard.app.data.ExternalResult
import com.scamguard.app.domain.HybridRisk
import com.scamguard.app.databinding.BodyTextBinding
import android.content.ActivityNotFoundException
import android.content.Intent
import com.google.android.material.snackbar.Snackbar
import java.text.DateFormat
import java.util.Date
import com.scamguard.app.domain.IncomingText
import com.scamguard.app.domain.ShareSummary
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.scamguard.app.R
import com.scamguard.app.data.ScanRecord
import com.scamguard.app.domain.Assessment
import com.scamguard.app.domain.Risk
import com.scamguard.app.domain.MessageCategory
import com.scamguard.app.domain.MessageMethod
import com.scamguard.app.domain.ScanType
import com.scamguard.app.domain.Signal
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class ScanSession : ViewModel() {
    var links: List<String> = emptyList()
    var nextInput: String? = null
    var incoming: IncomingText? = null
    var online: OnlineInput? = null
    var breach: BreachInput? = null
}

class LocalResultPage : UiPage() {
    private val model by lazy { ViewModelProvider(requireActivity())[ScanModel::class.java] }
    private val session by lazy { ViewModelProvider(requireActivity())[ScanSession::class.java] }

    private val remote by lazy { ViewModelProvider(this)[ExternalCheckModel::class.java] }
    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) remote.runOnline(model::saveExternal)
        else view?.let { Snackbar.make(it, "Allow nearby device access or use local analysis.", Snackbar.LENGTH_LONG).show() }
    }

    override fun render() {
        session.online?.let { remote.input = it }
        session.online = null
        session.breach?.let { remote.runBreach(it, model::saveBreach) }
        session.breach = null
        heading(R.string.result)
        if (requireArguments().containsKey("record")) {
            body("Loading saved assessment…")
            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    val record = model.get(requireArguments().getLong("record"))
                    column.removeAllViews()
                    heading(R.string.result)
                    if (record == null) body("This assessment is no longer in history.")
                    else display(record.result(), record)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    body("Could not read scan history.")
                }
            }
        } else {
            val args = requireArguments()
            val type = ScanType.valueOf(args.getString("type")!!)
            val signals = args.getStringArrayList("signals").orEmpty().mapNotNull { name ->
                Signal.entries.find { it.name == name }
            }
            display(Assessment(type, signals, readMethod(args.getString("messageMethod"))))
        }
    }

    private fun display(result: Assessment, record: ScanRecord? = null) {
        val tool = Tool.valueOf(result.type.name)
        val score = record?.score ?: result.score
        val risk = record?.let { Risk.valueOf(it.risk) } ?: result.risk
        body(getString(R.string.result_for, getString(tool.title)))
        if (result.type == ScanType.PASSWORD) {
            statusHeading("Password strength: ${risk.passwordStrength()}", risk)
            body("Estimated strength: ${100 - score}/100")
            body("This estimate is based on length, variety and predictable patterns.")
        } else if (result.type != ScanType.DOMAIN) {
            val safetyOnly = result.type == ScanType.MESSAGE && result.score == 0 && Signal.INTIMIDATION in result.signals
            val status = if (safetyOnly) {
                statusHeading("Potential Safety Threat", Risk.HIGH)
            } else statusHeading("${risk.label} Risk", risk)
            if (result.type == ScanType.URL && record == null) {
                viewLifecycleOwner.lifecycleScope.launch {
                    viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                        remote.state.collect { state ->
                            val checked = (state as? CheckState.UrlOrDomain)?.result as? ExternalResult.Checked
                            val level = checked?.data?.let {
                                HybridRisk.evaluate(score, it.reputation?.status, it.rdap?.status).risk
                            } ?: risk
                            setStatus(status, "${level.label} Risk", level)
                        }
                    }
                }
            }
            if (result.type == ScanType.URL) body("Local risk index · $score/100 · ${result.risk.label} risk")
            else if (risk != Risk.UNKNOWN) body("Local risk index · $score/100")
            if (risk != Risk.UNKNOWN || result.type == ScanType.URL) {
                body("This score is a local indicator index. It does not estimate the probability of phishing.")
            }
            if (result.type == ScanType.URL) {
                val transport = if (Signal.HTTP in result.signals) "HTTP" else "HTTPS"
                body("$transport · Local transport assessment")
            }
        }
        if (record != null) body(record.displaySummary())
        if (result.type != ScanType.DOMAIN && result.signals.isEmpty() && (record == null || result.type != ScanType.PASSWORD)) body("No configured warning indicators matched.")
        else result.signals.forEach { signal ->
            body(if (signal.points == 0) signal.explanation else "+${signal.points} · ${signal.explanation}")
        }
        if (result.type == ScanType.MESSAGE) {
            section(R.string.detected_message_categories)
            MessageCategory.from(result.signals).forEach { category ->
                body(category.label)
                body(category.advice)
            }
            val method = when (result.messageMethod) {
                MessageMethod.HYBRID -> "On-device classifier and contextual rules"
                MessageMethod.RULES -> "On-device contextual rules"
                MessageMethod.LEGACY -> "Saved local analysis"
            }
            body("Analysis: $method. Subtle or unfamiliar patterns can be missed. Message analysis does not contact an external service.")
            if (Signal.INTIMIDATION in result.signals && result.score == 0) {
                body("Fraud assessment is inconclusive. The safety warning is separate.")
            }
        }

        body(ShareSummary.recommendation(result.type))
        if (result.type in setOf(ScanType.URL, ScanType.DOMAIN, ScanType.PASSWORD)) showExternal(result, record)
        val time = record?.createdAt ?: requireArguments().getLong("time")
        if (time > 0) {
            action(R.string.safe_share_title) {
                val latest = (remote.state.value as? CheckState.UrlOrDomain)?.result
                val data = (latest as? ExternalResult.Checked)?.data
                val reputation = data?.reputation?.status ?: record?.reputation
                val hybrid = HybridRisk.evaluate(result.score, reputation, data?.rdap?.status ?: record?.rdap)
                val summaryScore = if (result.type == ScanType.URL) hybrid.combined ?: result.score else score
                val summaryRisk = if (result.type == ScanType.URL && reputation != null && reputation != "NOT_PERFORMED")
                    hybrid.risk else risk
                previewShare(ShareSummary(result.type, summaryScore, summaryRisk, result.signals, time,
                    reputation, data?.reputation?.threats ?: record?.threats.orEmpty().split(',').filter(String::isNotBlank)))
            }
        }
        if (record == null) {
            if (result.type == ScanType.MESSAGE) {
                session.links.forEachIndexed { index, link ->
                    action(getString(R.string.inspect_extracted_link, index + 1)) {
                        (requireActivity() as DetailActivity).review(ScanType.URL, link)
                    }
                }
            }
            action(R.string.back_tool) { requireActivity().onBackPressedDispatcher.onBackPressed() }
        } else {
            var starred = record.starred
            val star = action(if (starred) "Remove star" else "Star assessment") {}
            star.setOnClickListener {
                starred = !starred
                model.star(record.id, starred)
                star.text = if (starred) "Remove star" else "Star assessment"
            }
            action("Delete assessment") {
                MaterialAlertDialogBuilder(requireContext()).setTitle("Delete assessment?")
                    .setMessage("This assessment will be removed from the device.")
                    .setNegativeButton(android.R.string.cancel, null)
                    .setPositiveButton(R.string.delete_scan) { _, _ ->
                        viewLifecycleOwner.lifecycleScope.launch {
                            try {
                                model.delete(record.id)
                                requireActivity().finish()
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (_: Exception) {
                                com.google.android.material.snackbar.Snackbar.make(column, R.string.history_error,
                                    com.google.android.material.snackbar.Snackbar.LENGTH_LONG).show()
                            }
                        }
                    }.show()
            }
        }
    }

    private fun setStatus(view: android.widget.TextView, label: String, risk: Risk) {
        view.text = label
        val color = when (risk) {
            Risk.LOW -> R.color.result_low
            Risk.MEDIUM -> R.color.result_medium
            Risk.HIGH -> R.color.result_high
            Risk.UNKNOWN -> R.color.result_unknown
        }
        view.setTextColor(ContextCompat.getColor(requireContext(), color))
    }

    private fun statusHeading(label: String, risk: Risk): android.widget.TextView {
        val view = BodyTextBinding.inflate(layoutInflater, column, false).root
        view.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 28f)
        view.setTypeface(view.typeface, android.graphics.Typeface.BOLD)
        androidx.core.view.ViewCompat.setAccessibilityHeading(view, true)
        view.accessibilityLiveRegion = android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE
        setStatus(view, label, risk)
        add(view, 12)
        return view
    }

    private fun showExternal(result: Assessment, record: ScanRecord?) {
        val panel = LinearLayout(requireContext()).apply { orientation = LinearLayout.VERTICAL }
        add(panel, 8)
        fun line(text: String) {
            val label = BodyTextBinding.inflate(layoutInflater, panel, false).root
            label.text = text
            label.accessibilityLiveRegion = android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE
            add(label, 6, panel)
        }
        fun advisory() {
            val button = com.scamguard.app.databinding.ActionButtonBinding.inflate(layoutInflater, panel, false).root
            button.setText(R.string.google_advisory)
            button.setOnClickListener {
                try {
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://developers.google.com/safe-browsing/v4/advisory")))
                } catch (_: ActivityNotFoundException) {
                    Snackbar.make(panel, R.string.no_browser, Snackbar.LENGTH_SHORT).show()
                }
            }
            add(button, 4, panel)
        }
        if (record != null) {
            if (result.type == ScanType.PASSWORD) {
                line(when (record.breachStatus) {
                    "FOUND" -> "Pwned Passwords · Breach detected (${record.breachCount ?: 0} occurrences)."
                    "NOT_FOUND" -> "Pwned Passwords · Not found in known breaches."
                    "UNAVAILABLE" -> "Pwned Passwords · Check unavailable."
                    else -> "Pwned Passwords · Check not performed."
                })
                return
            }
            if (result.type == ScanType.URL) {
                line("Saved Google Safe Browsing result · " + statusLabel(record.reputation))
                if (record.threats.isNotBlank()) line("Threat types: " + record.threats.replace(',', ' '))
                if (record.reputation == "THREAT_FOUND") line("Historical result. Run a new scan to check current reputation.")
            }
            line("RDAP · " + statusLabel(record.rdap))
            line("Coverage · " + statusLabel(record.completeness))
            record.combined?.let { line("Combined risk index · $it/100") }
            return
        }
        val domain = result.type == ScanType.DOMAIN
        val password = result.type == ScanType.PASSWORD
        val online = if (!password && remote.input != null)
            action(if (domain) "Look up domain" else "Check online reputation") { askOnline(domain) }
        else null
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                remote.state.collect { state ->
                    panel.removeAllViews()
                    online?.isEnabled = state != CheckState.Loading && remote.attempts < 2
                    if (state is CheckState.UrlOrDomain) online?.setText(R.string.retry_online_check)
                    externalLines(state, result.score, password, domain).forEach(::line)
                    val checked = (state as? CheckState.UrlOrDomain)?.result as? ExternalResult.Checked
                    if (checked?.data?.reputation?.status == "THREAT_FOUND") advisory()
                }
            }
        }
    }

    private fun askOnline(domain: Boolean) {
        val details = if (domain)
            "ScamGuard sends the domain to its backend and the authoritative RDAP provider. Registration details do not establish website safety."
        else "The ScamGuard backend receives this URL including its query string. Google Safe Browsing receives hash prefixes only, and RDAP receives only the registrable domain. Safe Browsing can miss threats or flag legitimate sites. Avoid URLs containing private tokens."
        MaterialAlertDialogBuilder(requireContext()).setTitle("Run online check?")
            .setMessage(details).setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton("Check") { _, _ ->
                val needsLocalPermission = BuildConfig.DEBUG && Build.VERSION.SDK_INT >= 37 &&
                    ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_LOCAL_NETWORK) != PackageManager.PERMISSION_GRANTED
                if (needsLocalPermission) permission.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
                else remote.runOnline(model::saveExternal)
            }.show()
    }

    private fun previewShare(summary: ShareSummary) {
        val time = DateFormat.getDateTimeInstance().format(Date(summary.timeMillis))
        val preview = summary.format(time)
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.safe_share_title)
            .setMessage(preview)
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(R.string.safe_share_continue) { _, _ ->
                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, preview)
                try {
                    startActivity(Intent.createChooser(send, getString(R.string.safe_share_title)))
                } catch (_: ActivityNotFoundException) {
                    Snackbar.make(column, R.string.safe_share_unavailable, Snackbar.LENGTH_LONG).show()
                }
            }.show()
    }

    private fun readMethod(value: String?) =
        MessageMethod.entries.firstOrNull { it.name == value } ?: MessageMethod.LEGACY

    private fun ScanRecord.result() = Assessment(ScanType.valueOf(type), signals(), readMethod(messageMethod))

    companion object {
        fun new(result: Assessment) = LocalResultPage().apply {
            arguments = Bundle().apply {
                putString("type", result.type.name)
                putString("messageMethod", result.messageMethod.name)
                putLong("time", System.currentTimeMillis())
                putStringArrayList("signals", ArrayList(result.signals.map { it.name }))
            }
        }
    }
}
