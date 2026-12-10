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

class HubPage : UiPage() {
    val tab get() = requireArguments().getInt("tab")
    private val prefs: PreferencesModel by lazy { ViewModelProvider(requireActivity())[PreferencesModel::class.java] }
    override fun render() {
        when (tab) {
            R.id.nav_history -> {
                heading(R.string.history_title, R.string.history_sub)
                note(R.string.history_empty, R.string.history_desc, R.drawable.ic_history)
                action(R.string.explore_tools) { (requireActivity() as MainActivity).home() }
            }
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
        section(R.string.recent)
        row(R.string.no_scans, R.string.no_scans_body, R.drawable.ic_history) {
            (requireActivity() as MainActivity).selectHistory()
        }
        section(R.string.tip_title)
        row(R.string.article1_guidance, R.string.tip, R.drawable.ic_learn) { detail("article", "PHISHING") }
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
