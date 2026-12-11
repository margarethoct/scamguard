package com.scamguard.app.ui

import android.content.Intent
import android.os.Bundle
import android.widget.LinearLayout
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.scamguard.app.R
import com.scamguard.app.data.Appearance
import com.scamguard.app.databinding.PrivacyPanelBinding
import com.scamguard.app.databinding.ThemePanelBinding
import com.scamguard.app.databinding.ToolTileBinding
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.scamguard.app.databinding.InfoCardBinding
import com.scamguard.app.databinding.InputPanelBinding
import com.scamguard.app.domain.ScanType
import com.scamguard.app.domain.Risk
import com.scamguard.app.data.ScanRecord

class HubPage : UiPage() {
    val tab get() = requireArguments().getInt("tab")
    private val prefs: PreferencesModel by lazy { ViewModelProvider(requireActivity())[PreferencesModel::class.java] }
    private val scans by lazy { ViewModelProvider(requireActivity())[ScanModel::class.java] }

    override fun render() {
        observe {
            scans.errors.receiveAsFlow().collect {
                Snackbar.make(column, R.string.history_error, Snackbar.LENGTH_LONG).show()
            }
        }
        when (tab) {
            R.id.nav_history -> history()
            R.id.nav_learn -> {
                heading(R.string.learn_title, R.string.learn_sub)
                feature(R.string.guide, R.string.article1, R.string.article1_sub, R.string.education_cta) {
                    detail("article", "PHISHING")
                }
                section(R.string.articles)
                for (article in Guide.entries.drop(1)) {
                    row(article.title, article.subtitle, article.icon) { detail("article", article.name) }
                }
            }
            R.id.nav_settings -> settings()
            else -> dashboard()
        }
    }
    private fun dashboard() {
        heading(R.string.dash)
        feature(R.string.featured_tool, R.string.url, R.string.url_short, R.string.open_url) {
            detail("tool", Tool.URL.name)
        }
        section(R.string.tools)
        // Stacked rows keep labels readable with narrow windows or large text.
        val config = resources.configuration
        if (config.screenWidthDp < 350 || config.fontScale > 1.25f) {
            Tool.entries.drop(1).forEach { tool ->
                row(tool.title, tool.short, tool.icon) { detail("tool", tool.name) }
            }
        } else {
            for (pair in Tool.entries.drop(1).chunked(2)) {
                val strip = LinearLayout(requireContext())
                strip.isBaselineAligned = false
                pair.forEachIndexed { index, tool ->
                    val tile = ToolTileBinding.inflate(layoutInflater, strip, false)
                    tile.label.setText(tool.title); tile.detail.setText(tool.short)
                    tile.icon.setImageResource(tool.icon)
                    tile.root.setOnClickListener { detail("tool", tool.name) }
                    strip.addView(tile.root, LinearLayout.LayoutParams(0, -1, 1f).apply {
                        if (index > 0) marginStart = dp(10)
                    })
                }
                add(strip, 6)
            }
        }
        val stats = InfoCardBinding.inflate(layoutInflater, column, false)
        stats.icon.setImageResource(R.drawable.ic_result)
        stats.label.setText(R.string.saved_scan_activity)
        stats.detail.setText(R.string.loading_scan_activity)
        add(stats.root, 16)
        section(R.string.recent)
        val recent = container()
        observe {
            scans.records.collect { records ->
                if (records == null) return@collect
                stats.detail.text = buildString {
                    val assessments = records.filter { it.type != ScanType.PASSWORD.name && it.type != ScanType.DOMAIN.name }
                    append("Total: ${records.size}  ·  Risk scans: ${assessments.size}")
                    append("  ·  Password analyses: ${records.count { it.type == ScanType.PASSWORD.name }}")
                    Risk.entries.forEach { risk ->
                        append("  ·  ${risk.label}: ${assessments.count { it.risk == risk.name }}")
                    }
                }
                recent.removeAllViews()
                if (records.isEmpty()) {
                    row(getString(R.string.no_scans), "Saved assessments will appear here.",
                        R.drawable.ic_history, recent) { (requireActivity() as MainActivity).selectHistory() }
                } else records.take(3).forEach { recordRow(it, recent) }
            }
        }
        section(R.string.tip_title)
        row(R.string.article1_guidance, R.string.tip, R.drawable.ic_learn) { detail("article", "PHISHING") }
    }
    private fun history() {
        heading(R.string.history_title, R.string.history_sub)
        val search = InputPanelBinding.inflate(layoutInflater, column, false)
        search.field.hint = "Search type, risk, or indicator"
        search.entry.maxLines = 1
        search.entry.setText(scans.filter.value.search)
        search.entry.doAfterTextChanged { value -> scans.filter.update { it.copy(search = value.toString()) } }
        search.submit.visibility = android.view.View.GONE
        search.root.getChildAt(0).visibility = android.view.View.GONE
        add(search.root)
        val types = listOf(null) + ScanType.entries
        val risks = listOf(null) + Risk.entries
        val typeButton = action("Scan type") {
            choose("Scan type", types.map { it?.let { type -> getString(Tool.valueOf(type.name).title) } ?: "All types" },
                types.indexOf(scans.filter.value.type)) { selection ->
                scans.filter.update { it.copy(type = types[selection]) }
            }
        }
        val riskButton = action("Risk level") {
            choose("Risk level", risks.map { it?.label ?: "All levels" }, risks.indexOf(scans.filter.value.risk)) { selection ->
                scans.filter.update { it.copy(risk = risks[selection]) }
            }
        }
        val sort = action("Newest first") {
            scans.filter.update { it.copy(newest = !it.newest) }
        }
        observe {
            scans.filter.collect { filter ->
                typeButton.text = filter.type?.let { getString(Tool.valueOf(it.name).title) } ?: "All scan types"
                riskButton.text = filter.risk?.let { "${it.label} risk" } ?: "All risk levels"
                sort.text = if (filter.newest) "Newest first" else "Oldest first"
            }
        }
        val list = container()
        var visible = 40
        var current: List<ScanRecord>? = null
        fun show() {
            list.removeAllViews()
            val items = current
            val shown = items.orEmpty().take(visible)
            if (items == null || items.isEmpty()) {
                val b = InfoCardBinding.inflate(layoutInflater, list, false)
                b.icon.setImageResource(R.drawable.ic_history)
                b.label.setText(when {
                    items == null -> R.string.loading_history
                    scans.records.value.isNullOrEmpty() -> R.string.history_empty
                    else -> R.string.no_matching_assessments
                })
                b.detail.setText(R.string.history_summary_privacy)
                add(b.root, 12, list)
            } else {
                shown.forEach { recordRow(it, list) }
                if (items.size > shown.size) {
                    val button = com.scamguard.app.databinding.ActionButtonBinding.inflate(layoutInflater, list, false).root
                    button.setText(R.string.history_show_more)
                    button.setOnClickListener { visible += 40; show() }
                    add(button, 8, list)
                }
            }
        }
        show()
        observe { scans.filtered.collect { current = it; visible = 40; show() } }
        action(R.string.clear_scan_history) { confirmHistoryClear(requireContext(), scans::clear) }
    }

    private fun choose(title: String, choices: List<String>, current: Int, use: (Int) -> Unit) {
        MaterialAlertDialogBuilder(requireContext()).setTitle(title)
            .setSingleChoiceItems(choices.toTypedArray(), current) { dialog, index ->
                use(index)
                dialog.dismiss()
            }.setNegativeButton(android.R.string.cancel, null).show()
    }

    private fun container() = LinearLayout(requireContext()).apply {
        orientation = LinearLayout.VERTICAL
        add(this)
    }

    private fun recordRow(record: ScanRecord, parent: LinearLayout) {
        row(record.displayTitle(requireContext()), record.displaySummary(), R.drawable.ic_result, parent) {
            DetailActivity.saved(requireContext(), record.id)
        }
    }

    private fun observe(block: suspend () -> Unit) {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) { block() }
        }
    }

    private fun settings() {
        heading(R.string.settings_title, R.string.settings_sub)
        section(R.string.appearance)
        val themes = ThemePanelBinding.inflate(layoutInflater, column, false)
        add(themes.root)
        section(R.string.privacy)
        val privacy = PrivacyPanelBinding.inflate(layoutInflater, column, false)
        add(privacy.root)
        val choices = mapOf(R.id.follow to Appearance.SYSTEM, R.id.light to Appearance.LIGHT, R.id.dark to Appearance.DARK)
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                prefs.settings.collect { state ->
                    if (state == null) return@collect
                    themes.themes.setOnCheckedChangeListener(null)
                    privacy.history.setOnCheckedChangeListener(null)
                    themes.themes.check(choices.entries.first { it.value == state.appearance }.key)
                    privacy.history.isChecked = state.history
                    themes.themes.setOnCheckedChangeListener { _, id -> choices[id]?.let(prefs::setAppearance) }
                    privacy.history.setOnCheckedChangeListener { _, enabled -> prefs.setHistory(enabled) }
                }
            }
        }
        action(R.string.clear_scan_history) { confirmHistoryClear(requireContext(), scans::clear) }
        section(R.string.service_section)
        row(R.string.service_title, R.string.connection_sub, R.drawable.ic_wifi) {
            startActivity(Intent(requireContext(), ConnectionActivity::class.java))
        }
        row(R.string.about, R.string.about_sub, R.drawable.ic_info) { detail("about") }
    }
    companion object {
        fun new(tab: Int) = HubPage().apply { arguments = Bundle().apply { putInt("tab", tab) } }
    }
}
