package com.scamguard.app.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import com.google.android.material.snackbar.Snackbar
import com.scamguard.app.BuildConfig
import com.scamguard.app.R

enum class Guide(val title: Int, val subtitle: Int, val heading: Int, val body: Int, val source: Int, val icon: Int, val url: String) {
    PHISHING(R.string.article1, R.string.article1_sub, R.string.article1_guidance, R.string.article1_body,
        R.string.article1_source, R.drawable.ic_message, "https://consumer.ftc.gov/articles/how-recognize-and-avoid-phishing-scams"),
    PASSWORDS(R.string.article2, R.string.article2_sub, R.string.article2_guidance, R.string.article2_body,
        R.string.article2_source, R.drawable.ic_password, "https://www.cisa.gov/secure-our-world/use-strong-passwords"),
    QR(R.string.article3, R.string.article3_sub, R.string.article3_guidance, R.string.article3_body,
        R.string.article3_source, R.drawable.ic_qr, "https://consumer.ftc.gov/consumer-alerts/2023/12/scammers-hide-harmful-links-qr-codes-steal-your-information")
}

class ArticlePage : UiPage() {
    override fun render() {
        val guide = Guide.valueOf(requireArguments().getString("item")!!)
        heading(guide.title, guide.subtitle)
        note(guide.heading, guide.body, guide.icon)
        section(R.string.source)
        row(guide.source, R.string.guide_link, R.drawable.ic_learn) {
            try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(guide.url))) }
            catch (_: ActivityNotFoundException) { Snackbar.make(column, R.string.no_browser, Snackbar.LENGTH_SHORT).show() }
        }
        action(R.string.share_guide) {
            val share = Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, getString(guide.title) + "\n" + guide.url)
            startActivity(Intent.createChooser(share, getString(R.string.share_guide)))
        }
    }
}

class ResultPage : UiPage() {
    override fun render() {
        val tool = Tool.valueOf(requireArguments().getString("item")!!)
        heading(R.string.result)
        body(getString(R.string.result_for, getString(tool.title)))
        note(R.string.result_empty, R.string.result_body, R.drawable.ic_result)
        section(R.string.availability)
        body(getString(tool.pending))
        action(R.string.back_tool) { requireActivity().finish() }
    }
}

class AboutPage : UiPage() {
    override fun render() {
        heading(R.string.about)
        body(getString(R.string.version, BuildConfig.VERSION_NAME))
        note(R.string.app_name, R.string.about_text, R.drawable.ic_shield)
        note(R.string.privacy, R.string.privacy_text, R.drawable.ic_password)
    }
}
