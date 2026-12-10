package com.scamguard.app.ui

import android.graphics.Bitmap
import android.os.SystemClock
import android.content.res.Configuration
import androidx.appcompat.app.AppCompatDelegate
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.Espresso.pressBack
import androidx.test.espresso.Espresso
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.scamguard.app.R
import com.scamguard.app.data.Appearance
import com.scamguard.app.data.PreferenceRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class WorkspaceTest {
    private val inst = InstrumentationRegistry.getInstrumentation()
    private val repo = PreferenceRepository(inst.targetContext)

    private fun screen(title: Int) = onView(withText(title)).check(matches(isDisplayed()))
    private fun tap(label: Int) = onView(withText(label)).perform(scrollTo(), click())
    private fun nav(id: Int) = onView(withId(id)).perform(click())

    private fun snapshot(name: String) {
        if (InstrumentationRegistry.getArguments().getString("screenshots") != "true") return
        inst.waitForIdleSync()
        SystemClock.sleep(300) // Allow window transitions and ripple animations to finish.
        val image = checkNotNull(inst.uiAutomation.takeScreenshot())
        val dir = File(inst.targetContext.cacheDir, "phase2-captures").apply { mkdirs() }
        File(dir, name + ".png").outputStream().use { assertTrue(image.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        image.recycle()
    }

    private fun withWorkspace(appearance: Appearance, welcomed: Boolean = true, block: (ActivityScenario<MainActivity>) -> Unit) {
        val original = runBlocking { repo.values.first() }
        try {
            runBlocking { repo.appearance(appearance); repo.welcome(welcomed); repo.history(false) }
            inst.runOnMainSync { AppCompatDelegate.setDefaultNightMode(appearance.nightMode) }
            ActivityScenario.launch(MainActivity::class.java).use(block)
        } finally {
            runBlocking { repo.appearance(original.appearance); repo.history(original.history); repo.welcome(original.welcomed) }
            inst.runOnMainSync { AppCompatDelegate.setDefaultNightMode(original.appearance.nightMode) }
        }
    }

    @Test fun lightModeWalkthrough() = tour(Appearance.LIGHT)
    @Test fun darkModeWalkthrough() = tour(Appearance.DARK)

    private fun tour(mode: Appearance) = withWorkspace(mode, false) { scenario ->
        val prefix = mode.name.lowercase() + "-"
        scenario.onActivity {
            val night = it.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
            assertEquals(if (mode == Appearance.DARK) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO, night)
        }
        screen(R.string.on1_title); snapshot(prefix + "onboarding-1")
        tap(R.string.next)
        screen(R.string.on2_title); snapshot(prefix + "onboarding-2")
        tap(R.string.start)
        screen(R.string.dash); snapshot(prefix + "dashboard")
        for (tool in Tool.entries) {
            tap(tool.title)
            screen(tool.title); snapshot(prefix + tool.name.lowercase())
            if (tool == Tool.URL) {
                onView(withId(R.id.entry)).perform(replaceText("https://example.org"), closeSoftKeyboard())
                tap(R.string.analyze_local)
                screen(R.string.result); snapshot(prefix + "result")
                tap(R.string.back_tool)
                screen(R.string.url)
            }
            pressBack()
        }
        nav(R.id.nav_history)
        screen(R.string.history_empty); snapshot(prefix + "history")
        nav(R.id.nav_learn)
        screen(R.string.learn_title); snapshot(prefix + "education")
        tap(R.string.article1)
        screen(R.string.article1_guidance); snapshot(prefix + "article")
        pressBack()
        nav(R.id.nav_settings)
        onView(withId(R.id.heading)).check(matches(withText(R.string.settings_title))); snapshot(prefix + "settings")
        tap(R.string.service_title)
        screen(R.string.check); snapshot(prefix + "connection")
        pressBack()
        tap(R.string.about)
        screen(R.string.about); snapshot(prefix + "about")
        pressBack()
        pressBack()
        screen(R.string.dash)
        scenario.recreate()
        screen(R.string.dash)
    }

    @Test fun validatesInputsAndDoesNotSaveScanResults() = withWorkspace(Appearance.SYSTEM) {
        val errors = mapOf(Tool.URL to R.string.url_invalid, Tool.MESSAGE to R.string.message_invalid,
            Tool.DOMAIN to R.string.domain_invalid, Tool.PASSWORD to R.string.password_invalid)
        for ((tool, error) in errors) {
            tap(tool.title)
            tap(if (tool == Tool.DOMAIN) R.string.review_avail else R.string.analyze_local)
            onView(withText(error)).check(matches(isDisplayed()))
            Espresso.closeSoftKeyboard()
            pressBack()
        }
        nav(R.id.nav_history)
        screen(R.string.history_empty)
    }

    @Test fun preferencesSurviveRecreation() = withWorkspace(Appearance.LIGHT) { scenario ->
        nav(R.id.nav_settings)
        tap(R.string.dark)
        onView(withId(R.id.dark)).check(matches(isChecked()))
        tap(R.string.follow)
        onView(withId(R.id.follow)).check(matches(isChecked()))
        val before = runBlocking { repo.values.first().history }
        tap(R.string.history_pref)
        scenario.recreate()
        onView(withId(R.id.follow)).check(matches(isChecked()))
        assertEquals(!before, runBlocking { repo.values.first().history })
    }

    @Test fun passwordClearsOnLeavingAndHistoryRemainsEmpty() = withWorkspace(Appearance.SYSTEM) {
        tap(R.string.password)
        onView(withId(R.id.entry)).perform(replaceText("sample-input"), closeSoftKeyboard())
        tap(R.string.analyze_local)
        screen(R.string.result)
        tap(R.string.back_tool)
        onView(withId(R.id.entry)).check(matches(withText("")))
        pressBack()
        nav(R.id.nav_history)
        screen(R.string.history_empty)
    }
}
