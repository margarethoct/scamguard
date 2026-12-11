package com.scamguard.app.ui

import android.content.Intent
import android.graphics.Bitmap
import android.os.Debug
import android.os.Process
import android.os.SystemClock
import android.widget.TextView
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.core.view.ViewCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.*
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.scamguard.app.R
import com.scamguard.app.data.BreachResult
import com.scamguard.app.data.PreferenceRepository
import com.scamguard.app.data.ScanRepository
import com.scamguard.app.domain.LocalAnalysis
import com.scamguard.app.domain.MessageAnalysis
import com.scamguard.app.domain.MessageClassifier
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.hamcrest.Matchers.containsString
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.security.MessageDigest

@RunWith(AndroidJUnit4::class)
class MessageUpdateTest {
    private val inst = InstrumentationRegistry.getInstrumentation()
    private val context = inst.targetContext

    @Test fun offlineResultsShowAccessibleHeadingsInBothThemes() {
        val original = AppCompatDelegate.getDefaultNightMode()
        try {
            for ((mode, suffix) in listOf(AppCompatDelegate.MODE_NIGHT_NO to "light",
                AppCompatDelegate.MODE_NIGHT_YES to "dark")) {
                inst.runOnMainSync { AppCompatDelegate.setDefaultNightMode(mode) }
                displayMessage("Selamat pagi, sudah makan?", "Inconclusive Risk", R.color.result_unknown, "inconclusive-$suffix")
            }
            displayMessage("Saya akan membunuh kamu", "Potential Safety Threat", R.color.result_high, "safety-threat")
            displayMessage("Depo skrg dijamin cuan", "High Risk", R.color.result_high, "investment")
        } finally {
            inst.runOnMainSync { AppCompatDelegate.setDefaultNightMode(original) }
        }
    }

    @Test fun savedPasswordShowsOnlyGenericStrengthAndBreachSummary() {
        val repository = ScanRepository.from(context)
        val preferences = PreferenceRepository(context)
        val original = runBlocking { preferences.values.first().history }
        var id: Long? = null
        try {
            id = runBlocking {
                repository.setEnabled(true)
                repository.save(LocalAnalysis.password("password123"))!!.also {
                    repository.updateBreach(it, BreachResult.Found(42))
                }
            }
            ActivityScenario.launch<DetailActivity>(Intent(context, DetailActivity::class.java)
                .putExtra("page", "saved").putExtra("record", id!!)).use {
                onView(withText("Password strength: Weak")).perform(scrollTo()).check(matches(isDisplayed()))
                onView(withText(containsString("Breach detected (42 occurrences)"))).perform(scrollTo()).check(matches(isDisplayed()))
                capture("password-history-detail")
            }
        } finally {
            runBlocking {
                id?.let { repository.delete(it) }
                repository.setEnabled(original)
            }
        }
    }

    @Test fun installedReleaseHistoryExcludesScannedPasswordAndHash() {
        val fixture = InstrumentationRegistry.getArguments().getString("verifyReleaseHistory")
        assumeTrue("Run after scanning a dummy password through the release UI", !fixture.isNullOrEmpty())
        val sample = checkNotNull(fixture)
        val records = runBlocking { ScanRepository.from(context).records.first() }
        val passwordRows = records.filter { it.type == "PASSWORD" }
        assertTrue("Expected a saved password summary from the UI", passwordRows.isNotEmpty())
        assertTrue(passwordRows.all { it.indicators.isEmpty() })

        val sha1 = MessageDigest.getInstance("SHA-1").digest(sample.toByteArray())
            .joinToString("") { "%02x".format(it) }
        val database = context.getDatabasePath("scan-history.db")
        assertTrue(database.isFile)
        val forbidden = listOf(sample.lowercase(), sha1, sha1.take(5), sha1.drop(5))
        listOf(database, File(database.path + "-wal"), File(database.path + "-shm"))
            .filter(File::isFile)
            .forEach { file ->
                val content = file.readBytes().toString(Charsets.ISO_8859_1).lowercase()
                assertTrue("Sensitive fixture or SHA-1 component saved to Room", forbidden.none(content::contains))
            }
    }

    @Test fun packagedModelLoadsAndRunsRepeatedlyWithBoundedInput() {
        val start = SystemClock.elapsedRealtimeNanos()
        val model = context.assets.open(MessageClassifier.ASSET).use(MessageClassifier::load)
        val loadMicros = (SystemClock.elapsedRealtimeNanos() - start) / 1000
        val input = "Pencairan saldo ditahan hingga biaya aktivasi dilunasi."
        assertTrue(model.score(input) >= model.threshold)
        val analysis = MessageAnalysis { model }
        val inputs = listOf(input, "Your account will be suspended unless you verify your password.",
            "Tolong transfer uang makan tadi.", "aman ".repeat(1600))
        repeat(60) { analysis.analyze(inputs[it % inputs.size]) }
        val memory = Debug.MemoryInfo()
        Debug.getMemoryInfo(memory)
        val initialPss = memory.totalPss
        val startCpu = Process.getElapsedCpuTime()
        val measurements = List(240) { index ->
            val before = SystemClock.elapsedRealtimeNanos()
            analysis.analyze(inputs[index % inputs.size])
            (SystemClock.elapsedRealtimeNanos() - before) / 1000
        }.sorted()
        val cpuMillis = Process.getElapsedCpuTime() - startCpu
        Debug.getMemoryInfo(memory)
        println("SCAMGUARD_MODEL_BENCH load_us=$loadMicros hybrid_p50_us=${measurements[120]} " +
            "hybrid_p95_us=${measurements[228]} cpu_ms=$cpuMillis pss_kib=$initialPss/${memory.totalPss}")
    }

    private fun displayMessage(message: String, heading: String, color: Int, captureName: String) {
        ActivityScenario.launch<DetailActivity>(Intent(context, DetailActivity::class.java)
            .putExtra("page", "tool").putExtra("item", "MESSAGE")).use {
            onView(withId(R.id.entry)).perform(replaceText(message), closeSoftKeyboard())
            onView(withId(R.id.submit)).perform(scrollTo(), click())
            val deadline = SystemClock.uptimeMillis() + 6000
            while (true) {
                try {
                    onView(withText(heading)).check { found, error ->
                        if (error != null) throw error
                        val label = found as TextView
                        assertTrue(label.typeface.isBold)
                        assertTrue(ViewCompat.isAccessibilityHeading(label))
                        assertEquals(ContextCompat.getColor(label.context, color), label.currentTextColor)
                        val canvas = ContextCompat.getColor(label.context, R.color.sg_canvas)
                        assertTrue(ColorUtils.calculateContrast(label.currentTextColor, canvas) >= 4.5)
                    }
                    break
                } catch (missing: androidx.test.espresso.NoMatchingViewException) {
                    if (SystemClock.uptimeMillis() >= deadline) throw missing
                    SystemClock.sleep(100)
                }
            }
            capture(captureName)
        }
    }

    private fun capture(name: String) {
        if (InstrumentationRegistry.getArguments().getString("updateEvidence") != "true") return
        val folder = checkNotNull(context.getExternalFilesDir("evidence"))
        val screenshot = checkNotNull(inst.uiAutomation.takeScreenshot())
        try {
            File(folder, "$name.png").outputStream().use { assertTrue(screenshot.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        } finally {
            screenshot.recycle()
        }
    }
}
