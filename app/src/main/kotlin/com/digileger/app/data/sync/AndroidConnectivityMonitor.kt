package com.digileger.app.data.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.digileger.domain.ConnectivityState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AndroidConnectivityMonitor(context: Context) : AutoCloseable {
    private val connectivityManager = context.applicationContext
        .getSystemService(ConnectivityManager::class.java)
    private val mutableState = MutableStateFlow(readState())
    val state: StateFlow<ConnectivityState> = mutableState.asStateFlow()
    private var registered = false

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            refresh()
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            mutableState.value = networkCapabilities.toConnectivityState()
        }

        override fun onLost(network: Network) {
            refresh()
        }
    }

    @Synchronized
    fun start() {
        if (registered) return
        connectivityManager.registerDefaultNetworkCallback(callback)
        registered = true
        refresh()
    }

    @Synchronized
    override fun close() {
        if (!registered) return
        connectivityManager.unregisterNetworkCallback(callback)
        registered = false
    }

    private fun refresh() {
        val activeNetwork = connectivityManager.activeNetwork
        val capabilities = activeNetwork?.let(connectivityManager::getNetworkCapabilities)
        mutableState.value = capabilities?.toConnectivityState() ?: ConnectivityState(
            isConnected = false,
            isValidated = false,
        )
    }

    private fun readState(): ConnectivityState {
        val activeNetwork = connectivityManager.activeNetwork
        val capabilities = activeNetwork?.let(connectivityManager::getNetworkCapabilities)
        return capabilities?.toConnectivityState() ?: ConnectivityState(
            isConnected = false,
            isValidated = false,
        )
    }

    private fun NetworkCapabilities.toConnectivityState() = ConnectivityState(
        isConnected = hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET),
        isValidated = hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED),
    )
}
