package com.scamguard.app.ui

import android.os.Bundle
import androidx.core.view.ViewCompat
import androidx.core.view.isVisible
import androidx.lifecycle.ViewModelProvider
import com.scamguard.app.R
import com.scamguard.app.databinding.OnboardPageBinding

class IntroductionPage : UiPage() {
    private val model: PreferencesModel by lazy { ViewModelProvider(requireActivity())[PreferencesModel::class.java] }
    private var step = 1
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        step = savedInstanceState?.getInt("step", 1) ?: 1
    }
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("step", step)
    }
    override fun render() {
        val b = OnboardPageBinding.inflate(layoutInflater, column, false)
        fun update() {
            val first = step == 1
            b.step.text = getString(R.string.step, step)
            b.heading.setText(if (first) R.string.on1_title else R.string.on2_title)
            b.body.setText(if (first) R.string.on1_body else R.string.on2_body)
            b.advance.setText(if (first) R.string.next else R.string.start)
            b.skip.isVisible = first
        }
        b.advance.setOnClickListener {
            if (step == 1) { step++; update(); b.heading.announceForAccessibility(b.heading.text) }
            else model.finishIntroduction()
        }
        b.skip.setOnClickListener { model.finishIntroduction() }
        ViewCompat.setAccessibilityHeading(b.heading, true)
        update()
        add(b.root)
    }
}
