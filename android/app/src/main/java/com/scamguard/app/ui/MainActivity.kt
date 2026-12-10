package com.scamguard.app.ui

import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.scamguard.app.R
import kotlinx.coroutines.launch

class MainActivity : ShellActivity() {
    private val model: PreferencesModel by viewModels()
    private var ready = false
    private var selectedTab = R.id.nav_home
    private lateinit var backHome: OnBackPressedCallback

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        splash.setKeepOnScreenCondition { !ready }
        backHome = object : OnBackPressedCallback(false) {
            override fun handleOnBackPressed() = home()
        }
        onBackPressedDispatcher.addCallback(this, backHome)
        selectedTab = savedInstanceState?.getInt("selectedTab", R.id.nav_home) ?: R.id.nav_home
        shell.nav.selectedItemId = selectedTab
        shell.nav.setOnItemSelectedListener { selectedTab = it.itemId; showTab(selectedTab); true }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                model.settings.collect { prefs ->
                    if (prefs == null) return@collect
                    if (AppCompatDelegate.getDefaultNightMode() != prefs.appearance.nightMode) {
                        AppCompatDelegate.setDefaultNightMode(prefs.appearance.nightMode)
                    }
                    shell.nav.isVisible = prefs.welcomed
                    val current = supportFragmentManager.findFragmentById(R.id.page)
                    if (!prefs.welcomed) {
                        if (current !is IntroductionPage) supportFragmentManager.beginTransaction()
                            .replace(R.id.page, IntroductionPage()).commitNow()
                    } else {
                        showTab(selectedTab)
                    }
                    ready = true
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt("selectedTab", selectedTab)
        super.onSaveInstanceState(outState)
    }

    fun home() { shell.nav.selectedItemId = R.id.nav_home }
    fun selectHistory() { shell.nav.selectedItemId = R.id.nav_history }

    private fun showTab(tab: Int) {
        if (model.settings.value?.welcomed != true) return
        backHome.isEnabled = tab != R.id.nav_home
        val current = supportFragmentManager.findFragmentById(R.id.page)
        if (current is HubPage && current.tab == tab) return
        supportFragmentManager.beginTransaction().replace(R.id.page, HubPage.new(tab)).commitNow()
    }
}
