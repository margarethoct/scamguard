package com.scamguard.app.ui

import android.app.Activity
import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.net.Uri
import android.provider.MediaStore
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import androidx.test.espresso.intent.matcher.IntentMatchers.hasExtra
import androidx.test.espresso.intent.matcher.IntentMatchers.hasType
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.platform.app.InstrumentationRegistry.getInstrumentation
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import com.scamguard.app.R
import com.scamguard.app.data.QrDecoder
import com.scamguard.app.data.ScanRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.hamcrest.Matchers.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AdvancedFeaturesTest {
    private val context = getInstrumentation().targetContext
    private val resolver = context.contentResolver

    private fun qr(value: String): Bitmap {
        val matrix = QRCodeWriter().encode(value, BarcodeFormat.QR_CODE, 420, 420)
        val pixels = IntArray(420 * 420) { if (matrix[it % 420, it / 420]) Color.BLACK else Color.WHITE }
        return Bitmap.createBitmap(pixels, 420, 420, Bitmap.Config.ARGB_8888)
    }

    private fun image(bitmap: Bitmap): Uri {
        val uri = checkNotNull(resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "scamguard-test-${System.nanoTime()}.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        }))
        checkNotNull(resolver.openOutputStream(uri)).use { assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        bitmap.recycle()
        return uri
    }

    @Test fun bundledDecoderReadsLargeImagesWithMultipleCodesAndRejectsBlank() = runBlocking {
        val large = Bitmap.createBitmap(2600, 1400, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(large)
        canvas.drawColor(Color.WHITE)
        qr("https://example.org/qr").also { canvas.drawBitmap(it, 250f, 450f, null); it.recycle() }
        qr("Safe sample text").also { canvas.drawBitmap(it, 1700f, 450f, null); it.recycle() }
        val uri = image(large)
        val blank = image(Bitmap.createBitmap(200, 200, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.WHITE) })
        try {
            QrDecoder().use {
                assertEquals(setOf("https://example.org/qr", "Safe sample text"), it.read(resolver, uri).toSet())
                assertTrue(it.read(resolver, blank).isEmpty())
            }
        } finally {
            resolver.delete(uri, null, null)
            resolver.delete(blank, null, null)
        }
    }

    @Test fun pickerResultIsDecodedAndReviewedWithoutOpeningUrl() {
        val uri = image(qr("https://example.org/qr"))
        Intents.init()
        try {
            Intents.intending(hasAction(MediaStore.ACTION_PICK_IMAGES))
                .respondWith(android.app.Instrumentation.ActivityResult(Activity.RESULT_OK, Intent().setData(uri)))
            val launch = Intent(context, DetailActivity::class.java).putExtra("page", "tool").putExtra("item", Tool.QR.name)
            ActivityScenario.launch<DetailActivity>(launch).use { scenario ->
                onView(withId(R.id.choose)).perform(scrollTo(), click())
                awaitText("https://example.org/qr")
                scenario.recreate()
                awaitText("https://example.org/qr")
                QaEvidence.capture("image-based-qr")
                onView(withText(R.string.review_url)).perform(scrollTo(), click())
                onView(withId(R.id.entry)).check(matches(withText("https://example.org/qr")))
            }
        } finally {
            Intents.release()
            resolver.delete(uri, null, null)
        }
    }

    @Test fun sharedUrlCanBeReviewedThenSharesOnlySanitizedSummary() {
        val original = "https://example.org/phase-four?token=synthetic-private-value"
        val repo = ScanRepository.from(context)
        val prior = runBlocking { repo.records.first().map { it.id }.toSet() }
        Intents.init()
        try {
            Intents.intending(hasAction(Intent.ACTION_CHOOSER))
                .respondWith(android.app.Instrumentation.ActivityResult(Activity.RESULT_CANCELED, null))
            ActivityScenario.launch<ShareReceiverActivity>(share("text/plain", original)).use { scenario ->
                onView(withText(R.string.review_shared)).check(matches(isDisplayed()))
                scenario.recreate()
                onView(withText(original)).check(matches(isDisplayed()))
                onView(withText(R.string.review_url)).perform(scrollTo(), click())
                onView(withId(R.id.entry)).check(matches(withText(original)))
                onView(withText(R.string.analyze_local)).perform(scrollTo(), click())
                onView(withText(R.string.safe_share_title)).perform(scrollTo(), click())
                onView(withText(containsString("Risk index:"))).check(matches(isDisplayed()))
                onView(withText(R.string.safe_share_continue)).perform(click())
                val allowed = allOf(hasAction(Intent.ACTION_SEND), hasType("text/plain"),
                    hasExtra(equalTo(Intent.EXTRA_TEXT), allOf(containsString("Recommendation:"), not(containsString("synthetic-private-value")))))
                Intents.intended(allOf(hasAction(Intent.ACTION_CHOOSER), hasExtra(equalTo(Intent.EXTRA_INTENT), allowed)))
            }
        } finally {
            Intents.release()
            runBlocking { repo.records.first().filter { it.id !in prior }.forEach { repo.delete(it.id) } }
        }
    }

    @Test fun invalidSharedContentIsRejectedAndMessageProvidesLinkReview() {
        listOf(share("text/html", "bad"), share("text/plain", " "), share("text/plain", "a".repeat(8001))).forEach { input ->
            ActivityScenario.launch<ShareReceiverActivity>(input).use {
                onView(withText(R.string.review_shared_error)).check(matches(isDisplayed()))
            }
        }
        ActivityScenario.launch<ShareReceiverActivity>(share("text/plain", "Check https://example.org/ now")).use {
            onView(withText(R.string.review_message)).check(matches(isDisplayed()))
            onView(withText(context.getString(R.string.inspect_extracted_link, 1))).perform(scrollTo(), click())
            onView(withId(R.id.entry)).check(matches(withText("https://example.org/")))
        }
    }

    private fun share(type: String, body: String) = Intent(context, ShareReceiverActivity::class.java)
        .setAction(Intent.ACTION_SEND).setType(type).putExtra(Intent.EXTRA_TEXT, body)

    private fun awaitText(value: String) {
        val view = onView(withText(value))
        val deadline = android.os.SystemClock.uptimeMillis() + 10_000
        while (true) {
            try {
                view.check(matches(isDisplayed()))
                return
            } catch (missing: androidx.test.espresso.NoMatchingViewException) {
                if (android.os.SystemClock.uptimeMillis() >= deadline) throw missing
                android.os.SystemClock.sleep(100)
            }
        }
    }
}
