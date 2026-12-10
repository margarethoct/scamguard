package com.scamguard.app.ui

import com.scamguard.app.domain.LocalAnalysis
import com.scamguard.app.domain.ScanType
import android.text.InputFilter
import android.text.InputType
import android.view.WindowManager
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModel
import com.google.android.material.textfield.TextInputLayout
import com.scamguard.app.R
import com.scamguard.app.databinding.GalleryPanelBinding
import com.scamguard.app.databinding.InputPanelBinding

// Lives only as long as the tool screen, including configuration changes.
class ToolDraft : ViewModel() {
    var text = ""
    var imageSelected = false
}

class ToolPage : UiPage() {
    private val tool get() = Tool.valueOf(requireArguments().getString("item")!!)
    private val draft: ToolDraft by lazy { ViewModelProvider(this)[ToolDraft::class.java] }
    private val session by lazy { ViewModelProvider(requireActivity())[ScanSession::class.java] }
    private val model by lazy { ViewModelProvider(requireActivity())[ScanModel::class.java] }
    private val local get() = tool == Tool.URL || tool == Tool.MESSAGE || tool == Tool.PASSWORD
    private val chooseImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            draft.imageSelected = true
            view?.findViewById<android.widget.TextView>(R.id.selected)?.setText(R.string.image_selected)
        }
    }

    override fun render() {
        heading(tool.title, tool.description)
        if (tool == Tool.QR) {
            val b = GalleryPanelBinding.inflate(layoutInflater, column, false)
            b.selected.setText(if (draft.imageSelected) R.string.image_selected else R.string.image_none)
            b.choose.setOnClickListener { chooseImage.launch("image/*") }
            add(b.root)
        } else {
            form()
        }
        if (!local) {
            section(R.string.availability)
            note(R.string.unavailable_title, tool.pending, R.drawable.ic_info)
        }
        if (tool == Tool.QR) action(R.string.view_result) { detail("result", tool.name) }
    }
    private fun form() {
        val b = InputPanelBinding.inflate(layoutInflater, column, false)
        val hint = when (tool) {
            Tool.URL -> R.string.url_hint
            Tool.DOMAIN -> R.string.domain_hint
            Tool.MESSAGE -> R.string.message_hint
            else -> R.string.password_hint
        }
        val type = when (tool) {
            Tool.URL, Tool.DOMAIN -> InputType.TYPE_TEXT_VARIATION_URI
            Tool.PASSWORD -> InputType.TYPE_TEXT_VARIATION_PASSWORD
            else -> InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        b.field.hint = getString(hint)
        b.entry.inputType = InputType.TYPE_CLASS_TEXT or type or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        b.entry.minLines = if (tool == Tool.MESSAGE) 3 else 1
        b.entry.maxLines = if (tool == Tool.MESSAGE) 8 else 1
        val limit = when (tool) {
            Tool.URL -> 2048
            Tool.DOMAIN -> 253
            Tool.PASSWORD -> 256
            else -> 8000
        }
        b.entry.filters = arrayOf(InputFilter.LengthFilter(limit))
        if (tool == Tool.PASSWORD) {
            b.field.endIconMode = TextInputLayout.END_ICON_PASSWORD_TOGGLE
            b.entry.imeOptions = b.entry.imeOptions or android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
        } else {
            if (requireArguments().getBoolean("extracted")) {
                session.nextUrl?.let { draft.text = it }
                session.nextUrl = null
            }
            b.entry.setText(draft.text)
        }
        b.entry.doAfterTextChanged {
            if (tool != Tool.PASSWORD) draft.text = it.toString()
            b.field.error = null
        }
        b.submit.setOnClickListener {
            val input = b.entry.text?.toString().orEmpty()
            val error = tool.validationError(input)
            if (error != null) {
                b.field.error = getString(error)
                b.entry.requestFocus()
                return@setOnClickListener
            }
            val assessment = if (local) model.analyze(ScanType.valueOf(tool.name), input) else null
            if (assessment == null) {
                detail("result", tool.name)
                return@setOnClickListener
            }
            if (tool == Tool.MESSAGE) session.links = LocalAnalysis.links(input)
            androidx.core.view.WindowInsetsControllerCompat(requireActivity().window, b.entry)
                .hide(androidx.core.view.WindowInsetsCompat.Type.ime())
            b.submit.isEnabled = false
            model.save(assessment)
            (requireActivity() as DetailActivity).push(LocalResultPage.new(assessment))
        }
        if (local) b.submit.setText(R.string.analyze_local)
        add(b.root)
        if (tool == Tool.PASSWORD) action(R.string.generate_password) {
            b.entry.setText(LocalAnalysis.generatePassword())
        }
    }
    override fun onStop() {
        clearPassword()
        super.onStop()
    }

    override fun onDestroyView() {
        clearPassword()
        super.onDestroyView()
    }

    private fun clearPassword() {
        if (tool == Tool.PASSWORD) view?.findViewById<android.widget.EditText>(R.id.entry)?.text?.clear()
    }
    override fun onResume() {
        super.onResume()
        // Only protect populated password screens; the empty interface can be documented.
        if (tool == Tool.PASSWORD) view?.findViewById<android.widget.EditText>(R.id.entry)?.let { entry ->
            if (entry.getTag(R.id.entry) == null) {
                entry.setTag(R.id.entry, true)
                entry.doAfterTextChanged {
                    val window = requireActivity().window
                    if (it.isNullOrEmpty()) window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    else window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }
        }
    }
}
