package com.scamguard.app.ui

import android.Manifest
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.os.Build
import android.os.SystemClock
import androidx.room.Room
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.NoMatchingViewException
import androidx.test.espresso.action.ViewActions.*
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.RootMatchers.isDialog
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.scamguard.app.BuildConfig
import com.scamguard.app.R
import com.scamguard.app.data.BreachQuery
import com.scamguard.app.data.BreachRepository
import com.scamguard.app.data.BreachResult
import com.scamguard.app.data.ScanDatabase
import com.scamguard.app.data.ScanRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.hamcrest.Matchers.containsString
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class OnlinePhaseTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext

    @Test fun migrationPreservesExistingRowAndSummaryDefaults() = runBlocking {
        val name = "migration-${UUID.randomUUID()}.db"
        try {
            context.openOrCreateDatabase(name, 0, null).use { prior: SQLiteDatabase ->
                prior.execSQL("CREATE TABLE scans (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, createdAt INTEGER NOT NULL, type TEXT NOT NULL, risk TEXT NOT NULL, score INTEGER NOT NULL, indicators TEXT NOT NULL, starred INTEGER NOT NULL)")
                prior.execSQL("CREATE INDEX index_scans_createdAt ON scans(createdAt)")
                prior.execSQL("CREATE INDEX index_scans_type_risk_createdAt ON scans(type, risk, createdAt)")
                prior.execSQL("INSERT INTO scans VALUES (1, 123, 'URL', 'LOW', 15, 'HTTP', 1)")
                prior.version = 1
            }
            val database = Room.databaseBuilder(context, ScanDatabase::class.java, name)
                .addMigrations(ScanDatabase.MIGRATION_1_2, ScanDatabase.MIGRATION_2_3).build()
            try {
                val saved = database.scans().get(1)!!
                assertEquals(15, saved.score)
                assertEquals("HTTP", saved.indicators)
                assertTrue(saved.starred)
                assertEquals("NOT_PERFORMED", saved.reputation)
                assertNull(saved.combined)
                assertEquals("NOT_PERFORMED", saved.breachStatus)
                assertNull(saved.breachCount)
                assertEquals("LEGACY", saved.messageMethod)
            } finally {
                database.close()
            }
        } finally {
            context.deleteDatabase(name)
        }
        Unit
    }

    @Test fun emulatorUsesRealBackendForDomainAndUrlChecks() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("verifyOnline") == "true")
        val requireSafeBrowsing = InstrumentationRegistry.getArguments().getString("verifySafeBrowsing") == "true"
        if (BuildConfig.DEBUG && Build.VERSION.SDK_INT >= 37) {
            instrumentation.uiAutomation.grantRuntimePermission(context.packageName, Manifest.permission.ACCESS_LOCAL_NETWORK)
        }
        val repository = ScanRepository.from(context)
        val prefs = com.scamguard.app.data.PreferenceRepository(context)
        val original = runBlocking { prefs.values.first().history }
        val before = runBlocking { repository.records.first().map { it.id }.toSet() }
        try {
            runBlocking { repository.setEnabled(true) }
            val fixture = InstrumentationRegistry.getArguments().getString("verifyDomain") ?: "example.org"
            for (tool in listOf(Tool.DOMAIN, Tool.URL)) {
                val intent = Intent(context, DetailActivity::class.java).putExtra("page", "tool").putExtra("item", tool.name)
                ActivityScenario.launch<DetailActivity>(intent).use {
                    onView(withId(R.id.entry)).perform(replaceText(if (tool == Tool.DOMAIN) fixture else "https://$fixture"),
                        closeSoftKeyboard())
                    onView(withId(R.id.submit)).perform(scrollTo(), click())
                    onView(withText(if (tool == Tool.DOMAIN) "Look up domain" else "Check online reputation")).perform(scrollTo(), click())
                    onView(withText("Check")).inRoot(isDialog()).perform(click())
                    awaitText("RDAP · Available")
                    if (tool == Tool.URL) {
                        awaitText(if (requireSafeBrowsing) "Google Safe Browsing · No known threat match"
                            else "Google Safe Browsing · Not configured")
                        if (requireSafeBrowsing) {
                            awaitText("Combined risk index · 0/100 · Low risk")
                            QaEvidence.capture("hybrid-result")
                        }
                    }
                }
            }
            val records = runBlocking { withTimeout(10_000) {
                repository.records.first { rows -> rows.count { it.id !in before && it.rdap == "AVAILABLE" } == 2 }
            } }
            val url = records.first { it.type == "URL" && it.id !in before }
            if (requireSafeBrowsing) {
                assertEquals("NO_MATCH", url.reputation)
                assertEquals("COMPLETE", url.completeness)
                assertEquals(0, url.combined)
                assertEquals("LOW", url.risk)
            } else {
                assertEquals("PARTIAL", url.completeness)
                assertNull(url.combined)
                assertEquals("UNKNOWN", url.risk)
            }
        } finally {
            runBlocking {
                repository.records.first().filter { it.id !in before }.forEach { repository.delete(it.id) }
                repository.setEnabled(original)
            }
        }
    }

    @Test fun pwnedPasswordsUsesLivePaddedRange() = runBlocking {
        assumeTrue(InstrumentationRegistry.getArguments().getString("verifyOnline") == "true")
        val result = BreachRepository().check(BreachQuery.forPassword("password"))
        assertTrue("Expected a known match for the public demo password", result is BreachResult.Found && result.count > 0)
    }

    @Test fun absentBackendKeepsLocalResultAndShowsLimitedRetry() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("verifyOffline") == "true")
        if (BuildConfig.DEBUG && Build.VERSION.SDK_INT >= 37) {
            instrumentation.uiAutomation.grantRuntimePermission(context.packageName, Manifest.permission.ACCESS_LOCAL_NETWORK)
        }
        val repository = ScanRepository.from(context)
        val preferences = com.scamguard.app.data.PreferenceRepository(context)
        val original = runBlocking { preferences.values.first().history }
        try {
            runBlocking { repository.setEnabled(false) }
            val intent = Intent(context, DetailActivity::class.java).putExtra("page", "tool").putExtra("item", Tool.URL.name)
            ActivityScenario.launch<DetailActivity>(intent).use {
                onView(withId(R.id.entry)).perform(replaceText("https://example.org"), closeSoftKeyboard())
                onView(withId(R.id.submit)).perform(scrollTo(), click())
                awaitText("Local risk index")
                repeat(2) { attempt ->
                    onView(withText(if (attempt == 0) "Check online reputation" else "Retry online check")).perform(scrollTo(), click())
                    onView(withText("Check")).inRoot(isDialog()).perform(click())
                    awaitText("Local assessment remains available")
                }
                onView(withText("Retry online check")).check(matches(org.hamcrest.Matchers.not(isEnabled())))
                awaitText("Local risk index")
            }
        } finally {
            runBlocking { repository.setEnabled(original) }
        }
    }

    private fun awaitText(text: String) {
        val deadline = SystemClock.uptimeMillis() + 12000
        val result = onView(withText(containsString(text)))
        while (true) {
            try {
                result.perform(scrollTo()).check(matches(isDisplayed()))
                return
            } catch (missing: NoMatchingViewException) {
                if (SystemClock.uptimeMillis() >= deadline) throw missing
                SystemClock.sleep(150)
            }
        }
    }
}
