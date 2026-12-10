package com.scamguard.app.ui

import android.Manifest
import android.os.Build
import android.widget.TextView
import androidx.test.platform.app.InstrumentationRegistry
import androidx.core.widget.doAfterTextChanged
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.scamguard.app.BuildConfig
import com.scamguard.app.R
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ConnectionTest {
    // The debug variant needs the local backend on port 3000.
    @Test fun reachesLocalBackendAndRetainsStatusAfterRecreation() {
        if (BuildConfig.DEBUG && Build.VERSION.SDK_INT >= 37) {
            val instrumentation = InstrumentationRegistry.getInstrumentation()
            instrumentation.uiAutomation.grantRuntimePermission(
                instrumentation.targetContext.packageName, Manifest.permission.ACCESS_LOCAL_NETWORK
            )
        }
        ActivityScenario.launch(ConnectionActivity::class.java).use { scenario ->
            onView(withId(R.id.status)).check(matches(withText(R.string.idle)))
            val completed = CountDownLatch(1)
            scenario.onActivity { activity ->
                val success = activity.getString(R.string.online)
                activity.findViewById<TextView>(R.id.status).doAfterTextChanged {
                    if (it.toString() == success) completed.countDown()
                }
            }
            onView(withId(R.id.check)).perform(click())
            assertTrue("Backend did not respond with a healthy status", completed.await(15, TimeUnit.SECONDS))
            scenario.recreate()
            onView(withId(R.id.status)).check(matches(withText(R.string.online)))
        }
    }
}
