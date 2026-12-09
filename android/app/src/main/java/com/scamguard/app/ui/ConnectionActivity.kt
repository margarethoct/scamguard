package com.scamguard.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import com.scamguard.app.BuildConfig
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.scamguard.app.R
import com.scamguard.app.data.ServiceStatus
import com.scamguard.app.databinding.ActivityConnectionBinding
import kotlinx.coroutines.launch

class ConnectionActivity : AppCompatActivity() {
    private val model: ConnectionViewModel by viewModels()

    private val requestLocalAccess = registerForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        if (allowed) model.check() else model.localAccessDenied()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val binding = ActivityConnectionBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val safe = insets.getInsets(WindowInsetsCompat.Type.systemBars() or
                WindowInsetsCompat.Type.displayCutout())
            view.updatePadding(left = safe.left, top = safe.top, right = safe.right, bottom = safe.bottom)
            insets
        }
        ViewCompat.setAccessibilityHeading(binding.title, true)
        binding.check.setOnClickListener {
            if (BuildConfig.DEBUG && Build.VERSION.SDK_INT >= 37 &&
                checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK) != PackageManager.PERMISSION_GRANTED) {
                requestLocalAccess.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
            } else {
                model.check()
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                model.state.collect { state ->
                    binding.check.isEnabled = state != ConnectionState.Checking
                    binding.status.setText(when (state) {
                        ConnectionState.LocalAccessDenied -> R.string.local_access_denied
                        ConnectionState.Idle -> R.string.idle
                        ConnectionState.Checking -> R.string.checking
                        is ConnectionState.Result -> when (state.status) {
                            ServiceStatus.Connected -> R.string.online
                            ServiceStatus.Unavailable -> R.string.unavailable
                            ServiceStatus.Unconfigured -> R.string.unconfigured
                        }
                    })
                }
            }
        }
    }
}
