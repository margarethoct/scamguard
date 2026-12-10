package com.scamguard.app.data

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class QrDecoder : AutoCloseable {
    private val scanner = BarcodeScanning.getClient(BarcodeScannerOptions.Builder()
        .setBarcodeFormats(Barcode.FORMAT_QR_CODE).build())

    fun scan(image: InputImage): Task<List<Barcode>> = scanner.process(image)

    suspend fun read(resolver: ContentResolver, uri: Uri): List<String> {
        require(uri.scheme == ContentResolver.SCHEME_CONTENT)
        val bitmap = withContext(Dispatchers.IO) { boundedBitmap(resolver, uri) }
        return suspendCancellableCoroutine { continuation ->
            try {
                scan(InputImage.fromBitmap(bitmap, 0)).addOnCompleteListener { task ->
                    bitmap.recycle()
                    if (task.isSuccessful) continuation.resume(task.result.mapNotNull(Barcode::getRawValue))
                    else continuation.resumeWithException(task.exception ?: IOException("QR recognition failed"))
                }
            } catch (error: Exception) {
                bitmap.recycle()
                continuation.resumeWithException(error)
            }
        }
    }

    override fun close() = scanner.close()

    private fun boundedBitmap(resolver: ContentResolver, uri: Uri): Bitmap {
        if (Build.VERSION.SDK_INT >= 28) {
            return ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { decoder, info, _ ->
                val width = info.size.width
                val height = info.size.height
                require(width in 1..50_000 && height in 1..50_000)
                val scale = minOf(1.0, 2048.0 / maxOf(width, height))
                decoder.setTargetSize((width * scale).toInt().coerceAtLeast(1), (height * scale).toInt().coerceAtLeast(1))
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        }
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
        require(options.outWidth in 1..50_000 && options.outHeight in 1..50_000)
        options.inSampleSize = 1
        while (maxOf(options.outWidth, options.outHeight) / options.inSampleSize > 2048) options.inSampleSize *= 2
        options.inJustDecodeBounds = false
        return resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            ?: throw IOException("Could not read selected image")
    }
}
