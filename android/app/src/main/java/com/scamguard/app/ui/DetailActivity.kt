package com.scamguard.app.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.core.view.isVisible
import com.scamguard.app.R

class DetailActivity : ShellActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        shell.nav.isVisible = false
        shell.mark.isVisible = false
        shell.up.isVisible = true
        shell.up.setOnClickListener { finish() }
        if (savedInstanceState != null) return
        val page = when (intent.getStringExtra("page")) {
            "tool" -> ToolPage()
            "result" -> ResultPage()
            "article" -> ArticlePage()
            "about" -> AboutPage()
            else -> { finish(); return }
        }
        page.arguments = Bundle(intent.extras)
        supportFragmentManager.beginTransaction().replace(R.id.page, page).commit()
    }
    companion object {
        fun open(context: Context, page: String, item: String = "") {
            context.startActivity(Intent(context, DetailActivity::class.java)
                .putExtra("page", page).putExtra("item", item))
        }
    }
}
