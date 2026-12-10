package com.scamguard.app.ui

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import com.scamguard.app.databinding.ActivityShellBinding

abstract class ShellActivity : AppCompatActivity() {
    protected lateinit var shell: ActivityShellBinding
    private val connectivity by lazy { getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager }
    private val listener = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) = refreshNetwork()
        override fun onLost(network: Network) = refreshNetwork()
        override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) = refreshNetwork()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        shell = ActivityShellBinding.inflate(layoutInflater)
        setContentView(shell.root)
        ViewCompat.setOnApplyWindowInsetsListener(shell.root) { view, insets ->
            val edges = insets.getInsets(WindowInsetsCompat.Type.systemBars() or
                WindowInsetsCompat.Type.displayCutout() or WindowInsetsCompat.Type.ime())
            view.updatePadding(edges.left, edges.top, edges.right, edges.bottom)
            insets
        }
    }
    override fun onStart() {
        super.onStart()
        connectivity.registerDefaultNetworkCallback(listener)
        refreshNetwork()
    }
    override fun onStop() {
        connectivity.unregisterNetworkCallback(listener)
        super.onStop()
    }
    private fun refreshNetwork() = runOnUiThread {
        val active = connectivity.getNetworkCapabilities(connectivity.activeNetwork)
        shell.offline.isVisible = active?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) != true
    }
}
