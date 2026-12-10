package com.scamguard.app.ui

import android.os.Bundle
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
import com.scamguard.app.domain.ScanType
import com.scamguard.app.domain.Signal
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class ScanSession : ViewModel() {
    var links: List<String> = emptyList()
    var nextInput: String? = null
    var incoming: IncomingText? = null
}

class LocalResultPage : UiPage() {
    private val model by lazy { ViewModelProvider(requireActivity())[ScanModel::class.java] }
    private val session by lazy { ViewModelProvider(requireActivity())[ScanSession::class.java] }

    override fun render() {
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
            display(Assessment(type, signals))
        }
    }

    private fun display(result: Assessment, record: ScanRecord? = null) {
        val tool = Tool.valueOf(result.type.name)
        val score = record?.score ?: result.score
        val risk = record?.let { Risk.valueOf(it.risk) } ?: result.risk
        body(getString(R.string.result_for, getString(tool.title)))
        if (record != null) body(record.displaySummary())
        if (result.type == ScanType.PASSWORD) {
            val strength = when (risk) {
                Risk.HIGH -> "Weak"
                Risk.MEDIUM -> "Fair"
                else -> "Strong"
            }
            body("Estimated strength: $strength · ${100 - score}/100")
            body("This estimate is based on length, variety and predictable patterns. Breach check not performed.")
        } else {
            body("${risk.label} risk · $score/100")
            body("This score is a local indicator index. It does not estimate the probability of phishing.")
            if (result.type == ScanType.URL) {
                val transport = if (Signal.HTTP in result.signals) "HTTP" else "HTTPS"
                body("$transport · External reputation not checked.")
            }
        }
        if (result.signals.isEmpty()) body("No configured warning indicators matched.")
        else result.signals.forEach { body("+${it.points} · ${it.explanation}") }

        body(ShareSummary.recommendation(result.type))
        val time = record?.createdAt ?: requireArguments().getLong("time")
        if (time > 0) {
            action(R.string.safe_share_title) { previewShare(ShareSummary(result.type, score, risk, result.signals, time)) }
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

    private fun ScanRecord.result() = Assessment(ScanType.valueOf(type), signals())

    companion object {
        fun new(result: Assessment) = LocalResultPage().apply {
            arguments = Bundle().apply {
                putString("type", result.type.name)
                putLong("time", System.currentTimeMillis())
                putStringArrayList("signals", ArrayList(result.signals.map { it.name }))
            }
        }
    }
}
