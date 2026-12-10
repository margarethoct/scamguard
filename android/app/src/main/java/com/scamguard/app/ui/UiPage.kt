package com.scamguard.app.ui

import android.content.Context
import android.os.Bundle
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.core.view.ViewCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import com.scamguard.app.R
import com.scamguard.app.databinding.*

class PageColumn(context: Context, attrs: AttributeSet?) : LinearLayout(context, attrs) {
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = minOf(MeasureSpec.getSize(widthMeasureSpec), (640 * resources.displayMetrics.density).toInt())
        super.onMeasure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY), heightMeasureSpec)
    }
}

abstract class UiPage : Fragment(R.layout.page_scroll) {
    protected lateinit var column: LinearLayout
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        column = PageScrollBinding.bind(view).content
        render()
    }
    protected abstract fun render()
    protected fun add(view: View, space: Int = 0, parent: LinearLayout = column) {
        val params = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        params.topMargin = dp(space)
        parent.addView(view, params)
    }
    protected fun dp(value: Int) = (resources.displayMetrics.density * value + 0.5f).toInt()
    protected fun heading(title: Int, subtitle: Int? = null) {
        val binding = PageHeadingBinding.inflate(layoutInflater, column, false)
        binding.heading.setText(title)
        ViewCompat.setAccessibilityHeading(binding.heading, true)
        binding.subtitle.isVisible = subtitle != null
        subtitle?.let(binding.subtitle::setText)
        add(binding.root)
    }
    protected fun section(title: Int) {
        val binding = SectionHeadingBinding.inflate(layoutInflater, column, false)
        binding.root.setText(title)
        ViewCompat.setAccessibilityHeading(binding.root, true)
        add(binding.root)
    }
    protected fun note(title: Int, description: Int, icon: Int) {
        val b = InfoCardBinding.inflate(layoutInflater, column, false)
        b.label.setText(title); b.detail.setText(description); b.icon.setImageResource(icon)
        add(b.root, 8)
    }
    protected fun row(title: Int, detail: Int, icon: Int, open: () -> Unit) {
        row(getString(title), getString(detail), icon, column, open)
    }

    protected fun row(title: String, detail: String, icon: Int, parent: LinearLayout, open: () -> Unit) {
        val b = ItemRowBinding.inflate(layoutInflater, parent, false)
        b.label.text = title
        b.detail.text = detail
        b.icon.setImageResource(icon)
        b.root.setOnClickListener { open() }
        add(b.root, 6, parent)
    }
    protected fun feature(kicker: Int, title: Int, body: Int, action: Int, open: () -> Unit) {
        val b = FeatureCardBinding.inflate(layoutInflater, column, false)
        b.eyebrow.setText(kicker); b.label.setText(title); b.detail.setText(body); b.action.setText(action)
        b.root.setOnClickListener { open() }
        add(b.root)
    }
    protected fun action(label: Int, onClick: () -> Unit) = action(getString(label), onClick)

    protected fun action(label: CharSequence, onClick: () -> Unit): com.google.android.material.button.MaterialButton {
        val button = ActionButtonBinding.inflate(layoutInflater, column, false).root
        button.text = label
        button.setOnClickListener { onClick() }
        column.addView(button, LinearLayout.LayoutParams(-2, -2).apply { topMargin = dp(12) })
        return button
    }
    protected fun body(text: String) {
        val label = BodyTextBinding.inflate(layoutInflater, column, false).root
        label.text = text
        add(label, 8)
    }
    protected fun detail(page: String, item: String = "") = DetailActivity.open(requireContext(), page, item)
}
