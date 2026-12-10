package com.scamguard.app.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.receiveAsFlow
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.Lifecycle
import com.google.android.material.snackbar.Snackbar
import com.scamguard.app.R
import com.scamguard.app.domain.ScanType

open class DetailActivity : ShellActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        shell.nav.isVisible = false
        shell.mark.isVisible = false
        shell.up.isVisible = true
        shell.up.setOnClickListener { onBackPressedDispatcher.onBackPressed() }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                ViewModelProvider(this@DetailActivity)[ScanModel::class.java].errors.receiveAsFlow().collect {
                    Snackbar.make(shell.root, R.string.history_error, Snackbar.LENGTH_LONG).show()
                }
            }
        }
        if (savedInstanceState != null) return
        val page = initialPage() ?: run { finish(); return }
        supportFragmentManager.beginTransaction().replace(R.id.page, page).commit()
    }

    protected open fun initialPage(): Fragment? {
        val page = when (intent.getStringExtra("page")) {
            "tool" -> if (intent.getStringExtra("item") == Tool.QR.name) QrPage() else ToolPage()
            "result" -> ResultPage()
            "article" -> ArticlePage()
            "saved" -> LocalResultPage()
            "about" -> AboutPage()
            else -> return null
        }
        page.arguments = Bundle(intent.extras)
        return page
    }

    fun review(type: ScanType, text: String) {
        ViewModelProvider(this)[ScanSession::class.java].nextInput = text
        push(ToolPage().apply {
            arguments = Bundle().apply {
                putString("item", type.name)
                putBoolean("prefill", true)
            }
        })
    }

    fun push(page: Fragment) {
        supportFragmentManager.beginTransaction().replace(R.id.page, page).addToBackStack(null).commit()
    }

    companion object {
        fun saved(context: Context, id: Long) {
            context.startActivity(Intent(context, DetailActivity::class.java)
                .putExtra("page", "saved").putExtra("record", id))
        }

        fun open(context: Context, page: String, item: String = "") {
            context.startActivity(Intent(context, DetailActivity::class.java)
                .putExtra("page", page).putExtra("item", item))
        }
    }
}
