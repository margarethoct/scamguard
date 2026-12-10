package com.scamguard.app.ui

import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.Espresso.pressBack
import androidx.test.espresso.action.ViewActions.*
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.scamguard.app.R
import com.scamguard.app.data.PreferenceRepository
import com.scamguard.app.data.ScanRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.hamcrest.Matchers.containsString
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LocalFlowTest {
    @Test fun messageLinkContinuesToUrlScannerAndHistoryUsesSummaries() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = PreferenceRepository(context)
        val repository = ScanRepository.from(context)
        val original = runBlocking { prefs.values.first() }
        val existing = runBlocking { repository.records.first().map { it.id }.toSet() }
        try {
            runBlocking {
                prefs.welcome()
                repository.setEnabled(true)
            }
            ActivityScenario.launch(MainActivity::class.java).use {
                onView(withText(R.string.message)).perform(scrollTo(), click())
                onView(withId(R.id.entry)).perform(replaceText("Segera kirim kode verifikasi. https://bit.ly/example"),
                    closeSoftKeyboard())
                onView(withText(R.string.analyze_local)).perform(scrollTo(), click())
                onView(withText(containsString("High risk"))).check(matches(isDisplayed()))
                onView(withText(context.getString(R.string.inspect_extracted_link, 1))).perform(scrollTo(), click())
                onView(withId(R.id.entry)).check(matches(withText("https://bit.ly/example")))
                onView(withText(R.string.analyze_local)).perform(scrollTo(), click())
                onView(withText(containsString("External reputation not checked"))).check(matches(isDisplayed()))
                repeat(4) { pressBack() }
                val records = runBlocking {
                    withTimeout(5000) { repository.records.first { list -> list.count { it.id !in existing } == 2 } }
                }
                val message = records.first { it.id !in existing && it.type == "MESSAGE" }
                onView(withId(R.id.nav_history)).perform(click())
                onView(withText(message.displaySummary())).perform(scrollTo(), click())
                onView(withText("Star assessment")).perform(scrollTo(), click())
                runBlocking { withTimeout(5000) { repository.records.first { list -> list.any { it.id == message.id && it.starred } } } }
                onView(withText("Delete assessment")).perform(scrollTo(), click())
                onView(withText(R.string.delete_scan)).perform(click())
                runBlocking { withTimeout(5000) { repository.records.first { list -> list.none { it.id == message.id } } } }
            }
        } finally {
            runBlocking {
                repository.records.first().filter { it.id !in existing }.forEach { repository.delete(it.id) }
                repository.setEnabled(original.history)
                prefs.welcome(original.welcomed)
            }
        }
    }
}
