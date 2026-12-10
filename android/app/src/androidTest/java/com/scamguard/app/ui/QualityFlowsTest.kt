package com.scamguard.app.ui

import android.content.Intent
import android.graphics.Bitmap
import android.os.SystemClock
import android.text.method.PasswordTransformationMethod
import android.widget.EditText
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.Espresso.pressBack
import androidx.test.espresso.NoMatchingViewException
import androidx.test.espresso.action.ViewActions.*
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.scamguard.app.R
import com.scamguard.app.data.PreferenceRepository
import com.scamguard.app.data.ScanRepository
import com.scamguard.app.domain.LocalAnalysis
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.hamcrest.Matchers.containsString
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

internal object QaEvidence {
    fun capture(name: String) {
        if (InstrumentationRegistry.getArguments().getString("qaEvidence") != "true") return
        val inst = InstrumentationRegistry.getInstrumentation()
        inst.waitForIdleSync()
        val image = checkNotNull(inst.uiAutomation.takeScreenshot())
        try {
            val folder = File(inst.targetContext.cacheDir, "phase6-evidence").apply { mkdirs() }
            File(folder, "$name.png").outputStream().use { assertTrue(image.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        } finally {
            image.recycle()
        }
    }
}

@RunWith(AndroidJUnit4::class)
class QualityFlowsTest {
    private val runtime = InstrumentationRegistry.getInstrumentation()
    private val context = runtime.targetContext
    private val history = ScanRepository.from(context)
    private val preferences = PreferenceRepository(context)

    @Test fun historySearchFiltersSortsAndRequiresConfirmationBeforeClearing() {
        // This test intentionally invokes Clear all. Skip if the device already has personal history.
        assumeTrue(runBlocking { history.records.first().isEmpty() })
        val original = runBlocking { preferences.values.first() }
        try {
            runBlocking {
                preferences.welcome()
                history.setEnabled(true)
                history.save(LocalAnalysis.url("https://example.org/")!!)
                history.save(LocalAnalysis.message("Urgent: send your OTP immediately."))
            }
            ActivityScenario.launch(MainActivity::class.java).use {
                waitFor("Total: 2")
                QaEvidence.capture("dashboard-counts")
                onView(withId(R.id.nav_history)).perform(click())
                waitFor("High")
                onView(withText("Newest first")).perform(scrollTo(), click())
                onView(withText("Oldest first")).check(matches(isDisplayed()))
                onView(withText("All scan types")).perform(scrollTo(), click())
                onView(withText(R.string.message)).inRoot(androidx.test.espresso.matcher.RootMatchers.isDialog()).perform(click())
                onView(withId(R.id.entry)).perform(replaceText("verification code"), closeSoftKeyboard())
                waitFor("High")
                onView(withId(R.id.entry)).perform(replaceText("nonexistent phrase"), closeSoftKeyboard())
                waitFor("No matching assessments")
                onView(withId(R.id.entry)).perform(replaceText(""), closeSoftKeyboard())
                waitFor("High")
                QaEvidence.capture("history-filter")
                clickLabel(context.getString(R.string.clear_scan_history))
                onView(withText(android.R.string.cancel)).perform(click())
                assertEquals(2, runBlocking { history.records.first().size })
                clickLabel(context.getString(R.string.clear_scan_history))
                onView(withText(R.string.delete_scan)).perform(click())
                runBlocking { withTimeout(5000) { history.records.first { rows -> rows.isEmpty() } } }
                waitFor(context.getString(R.string.history_empty))
                onView(withId(R.id.nav_home)).perform(click())
                waitFor("Total: 0")
            }
        } finally {
            runBlocking {
                history.clear()
                history.setEnabled(original.history)
                preferences.welcome(original.welcomed)
            }
        }
    }

    @Test fun passwordGeneratorVisibilityAndOnlineBreachUsePublicFixture() {
        val intent = Intent(context, DetailActivity::class.java).putExtra("page", "tool").putExtra("item", "PASSWORD")
        val online = InstrumentationRegistry.getArguments().getString("verifyOnline") == "true"
        ActivityScenario.launch<DetailActivity>(intent).use { scenario ->
            clickLabel(context.getString(R.string.generate_password))
            scenario.onActivity { activity ->
                val field = activity.findViewById<EditText>(R.id.entry)
                assertEquals(24, field.text.length)
                assertTrue(field.transformationMethod is PasswordTransformationMethod)
            }
            val eye = com.google.android.material.R.id.text_input_end_icon
            onView(withId(eye)).perform(click())
            scenario.onActivity { activity ->
                assertFalse(activity.findViewById<EditText>(R.id.entry).transformationMethod is PasswordTransformationMethod)
            }
            onView(withId(eye)).perform(click())
            if (online) {
                onView(withId(R.id.entry)).perform(replaceText("password"), closeSoftKeyboard())
                clickLabel("Analyze and check known breaches")
                onView(withText("Check")).perform(click())
                waitFor("Breach detected (")
                QaEvidence.capture("breach-result")
                pressBack()
                onView(withId(R.id.entry)).check(matches(withText("")))
            }
        }
    }

    private fun clickLabel(label: String) = onView(withText(label)).perform(scrollTo(), click())

    private fun waitFor(text: String) {
        val deadline = SystemClock.uptimeMillis() + 12_000
        val target = onView(withText(containsString(text)))
        while (true) {
            try {
                target.perform(scrollTo()).check(matches(isDisplayed()))
                return
            } catch (missing: NoMatchingViewException) {
                if (SystemClock.uptimeMillis() >= deadline) throw missing
                runtime.waitForIdleSync()
            }
        }
    }
}
