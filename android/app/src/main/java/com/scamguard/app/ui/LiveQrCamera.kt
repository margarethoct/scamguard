package com.scamguard.app.ui

import android.content.Context
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.CameraState
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.google.mlkit.vision.common.InputImage
import com.scamguard.app.data.QrDecoder

class LiveQrCamera(
    context: Context,
    private val owner: LifecycleOwner,
    private val previewView: PreviewView,
    private val onFrame: (List<String>) -> Unit,
    private val onReady: (Boolean) -> Unit,
    private val onError: () -> Unit
) {
    private val app = context.applicationContext
    private val executor = ContextCompat.getMainExecutor(app)
    private var provider: ProcessCameraProvider? = null
    private var preview: Preview? = null
    private var analysis: ImageAnalysis? = null
    private var decoder: QrDecoder? = null
    private var camera: Camera? = null
    private var generation = 0

    fun start() {
        stop()
        val current = generation
        val future = ProcessCameraProvider.getInstance(app)
        future.addListener({
            if (current != generation) return@addListener
            try {
                val manager = future.get()
                provider = manager
                val selector = listOf(CameraSelector.DEFAULT_BACK_CAMERA, CameraSelector.DEFAULT_FRONT_CAMERA)
                    .firstOrNull(manager::hasCamera) ?: error("No camera")
                val newPreview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
                val newAnalysis = ImageAnalysis.Builder().setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build()
                val scanner = QrDecoder()
                decoder = scanner
                preview = newPreview
                analysis = newAnalysis
                val bound = manager.bindToLifecycle(owner, selector, newPreview, newAnalysis)
                camera = bound
                newAnalysis.setAnalyzer(executor) { frame -> decode(frame, scanner, current) }
                onReady(bound.cameraInfo.hasFlashUnit())
                bound.cameraInfo.cameraState.observe(owner) { state ->
                    if (current == generation && state.error != null && state.type != CameraState.Type.CLOSING) fail()
                }
            } catch (_: Exception) {
                fail()
            }
        }, executor)
    }

    @androidx.annotation.OptIn(ExperimentalGetImage::class)
    private fun decode(frame: ImageProxy, scanner: QrDecoder, current: Int) {
        val media = frame.image
        if (media == null || current != generation) {
            frame.close()
            return
        }
        try {
            scanner.scan(InputImage.fromMediaImage(media, frame.imageInfo.rotationDegrees))
                .addOnCompleteListener(executor) { task ->
                    frame.close()
                    if (current == generation) {
                        if (task.isSuccessful) onFrame(task.result.mapNotNull { it.rawValue })
                        else fail()
                    }
                }
        } catch (_: Exception) {
            frame.close()
            if (current == generation) fail()
        }
    }

    fun torch(enabled: Boolean, onChanged: (Boolean) -> Unit) {
        val control = camera?.cameraControl ?: return
        val current = generation
        val future = control.enableTorch(enabled)
        future.addListener({
            if (generation == current) onChanged(runCatching { future.get() }.isSuccess)
        }, executor)
    }

    private fun fail() {
        stop()
        onError()
    }

    fun stop() {
        generation++
        analysis?.clearAnalyzer()
        camera?.cameraInfo?.cameraState?.removeObservers(owner)
        val useCases = listOfNotNull(preview, analysis)
        if (useCases.isNotEmpty()) provider?.unbind(*useCases.toTypedArray())
        decoder?.close()
        decoder = null
        camera = null
        preview = null
        analysis = null
        provider = null
    }
}
