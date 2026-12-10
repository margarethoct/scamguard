package com.scamguard.app.ui

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import android.widget.LinearLayout
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewModelScope
import com.google.android.material.snackbar.Snackbar
import com.scamguard.app.R
import com.scamguard.app.data.QrDecoder
import com.scamguard.app.databinding.BodyTextBinding
import com.scamguard.app.databinding.QrPanelBinding
import com.scamguard.app.domain.IncomingText
import com.scamguard.app.domain.ScanGate
import com.scamguard.app.domain.ScanType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

sealed interface QrState {
    data object Idle : QrState
    data object Reading : QrState
    data class Failed(val message: Int) : QrState
    data class Found(val codes: List<IncomingText>) : QrState
}

class QrModel(app: Application) : AndroidViewModel(app) {
    val state = MutableStateFlow<QrState>(QrState.Idle)
    private var gate = ScanGate()

    fun reset() {
        gate = ScanGate()
        state.value = QrState.Idle
    }

    fun live(values: List<String>): Boolean {
        val results = gate.take(values)
        if (results.isEmpty()) return false
        state.value = QrState.Found(results)
        return true
    }

    fun read(uri: Uri) {
        if (state.value == QrState.Reading) return
        state.value = QrState.Reading
        viewModelScope.launch {
            try {
                val resolver = getApplication<Application>().contentResolver
                val values = QrDecoder().use { it.read(resolver, uri) }
                val codes = ScanGate().take(values)
                state.value = if (codes.isEmpty()) QrState.Failed(R.string.qr_no_code) else QrState.Found(codes)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                state.value = QrState.Failed(R.string.qr_invalid_image)
            }
        }
    }
}

class QrPage : UiPage() {
    private val model by lazy { ViewModelProvider(this)[QrModel::class.java] }
    private var panel: QrPanelBinding? = null
    private var live: LiveQrCamera? = null
    private var active = false
    private var torchOn = false

    private val pick = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) model.read(uri) else panel?.let { renderState(it, model.state.value) }
    }
    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) openCamera() else {
            model.state.value = QrState.Failed(R.string.qr_camera_denied)
        }
    }

    override fun render() {
        heading(R.string.qr, R.string.qr_instructions)
        val b = QrPanelBinding.inflate(layoutInflater, column, false)
        panel = b
        b.preview.implementationMode = androidx.camera.view.PreviewView.ImplementationMode.COMPATIBLE
        b.camera.setOnClickListener {
            if (active) {
                releaseCamera()
                b.qrStatus.setText(R.string.qr_paused)
            } else if (!hasCameraHardware(requireContext())) {
                model.state.value = QrState.Failed(R.string.qr_camera_unavailable)
            } else if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                openCamera()
            } else permission.launch(Manifest.permission.CAMERA)
        }
        b.choose.setOnClickListener {
            releaseCamera()
            b.qrStatus.setText(R.string.qr_idle)
            try {
                pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            } catch (_: android.content.ActivityNotFoundException) {
                model.state.value = QrState.Failed(R.string.qr_picker_unavailable)
            }
        }
        b.cameraSettings.setOnClickListener {
            val appSettings = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", requireContext().packageName, null))
            try {
                startActivity(appSettings)
            } catch (_: android.content.ActivityNotFoundException) {
                Snackbar.make(b.root, R.string.qr_camera_denied, Snackbar.LENGTH_LONG).show()
            }
        }
        b.torch.setOnClickListener {
            val requested = !torchOn
            b.torch.isEnabled = false
            live?.torch(requested) { success ->
                if (success) {
                    torchOn = requested
                    b.torch.setText(if (torchOn) R.string.qr_torch_off else R.string.qr_torch_on)
                } else Snackbar.make(b.root, R.string.qr_torch_failed, Snackbar.LENGTH_LONG).show()
                b.torch.isEnabled = true
            }
        }
        add(b.root)
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) { model.state.collect { renderState(b, it) } }
        }
    }

    private fun openCamera() {
        val b = panel ?: return
        releaseCamera()
        model.reset()
        active = true
        b.cameraSettings.isVisible = false
        b.camera.setText(R.string.qr_stop)
        b.previewBox.isVisible = true
        b.qrStatus.setText(R.string.qr_starting)
        live = LiveQrCamera(requireContext(), viewLifecycleOwner, b.preview, onFrame = { values ->
            if (model.live(values)) {
                val feedback = if (android.os.Build.VERSION.SDK_INT >= 30)
                    HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY
                b.root.performHapticFeedback(feedback)
                releaseCamera()
            } else if (values.isNotEmpty() && b.qrStatus.text != getString(R.string.qr_unsupported)) {
                b.qrStatus.setText(R.string.qr_unsupported)
            }
        }, onReady = { flash ->
            b.torch.isVisible = flash
            b.qrStatus.setText(R.string.qr_scanning)
        }, onError = {
            releaseCamera()
            model.state.value = QrState.Failed(R.string.qr_camera_unavailable)
        }).also { it.start() }
    }

    private fun renderState(b: QrPanelBinding, state: QrState) {
        val busy = state == QrState.Reading
        b.progress.isVisible = busy
        b.camera.isEnabled = !busy
        b.choose.isEnabled = !busy
        b.qrResults.removeAllViews()
        when (state) {
            QrState.Idle -> if (!active) b.qrStatus.setText(R.string.qr_idle)
            QrState.Reading -> b.qrStatus.setText(R.string.qr_reading)
            is QrState.Failed -> {
                b.qrStatus.setText(state.message)
                b.cameraSettings.isVisible = state.message == R.string.qr_camera_denied &&
                    !shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)
            }
            is QrState.Found -> {
                b.qrStatus.text = resources.getQuantityString(R.plurals.qr_found, state.codes.size, state.codes.size)
                b.camera.setText(R.string.qr_rescan)
                b.cameraSettings.isVisible = false
                state.codes.forEach { addCode(b.qrResults, it) }
            }
        }
    }

    private fun addCode(parent: LinearLayout, code: IncomingText) {
        val label = BodyTextBinding.inflate(layoutInflater, parent, false).root
        label.text = code.value.safePreview()
        label.setTextIsSelectable(true)
        label.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO
        add(label, 12, parent)
        val button = com.scamguard.app.databinding.ActionButtonBinding.inflate(layoutInflater, parent, false).root
        button.setText(if (code.type == ScanType.URL) R.string.review_url else R.string.review_message)
        button.setOnClickListener { (requireActivity() as DetailActivity).review(code.type, code.value) }
        add(button, 4, parent)
    }

    private fun releaseCamera() {
        live?.stop()
        live = null
        active = false
        torchOn = false
        panel?.apply {
            previewBox.isVisible = false
            torch.isVisible = false
            torch.isEnabled = true
            torch.setText(R.string.qr_torch_on)
            camera.setText(R.string.qr_start)
        }
    }

    override fun onStop() {
        if (active) {
            releaseCamera()
            panel?.qrStatus?.setText(R.string.qr_paused)
        }
        super.onStop()
    }

    override fun onDestroyView() {
        releaseCamera()
        panel = null
        super.onDestroyView()
    }

    companion object {
        fun hasCameraHardware(context: Context) =
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
    }
}

internal fun String.safePreview(): String = map { character ->
    if (Character.getType(character) == Character.FORMAT.toInt()) '\uFFFD' else character
}.joinToString("")
