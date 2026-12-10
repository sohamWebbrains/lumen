package com.lumen.music.data.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

interface ConnectivityObserver {
    val isOnline: StateFlow<Boolean>
}

class NetworkConnectivityObserver(
    context: Context,
) : ConnectivityObserver {
    private val manager = context.getSystemService(ConnectivityManager::class.java)
    private val online = MutableStateFlow(currentlyOnline())
    private val networks = mutableSetOf<Network>()

    override val isOnline: StateFlow<Boolean> = online.asStateFlow()

    init {
        val request =
            NetworkRequest
                .Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
        manager?.registerNetworkCallback(
            request,
            object : ConnectivityManager.NetworkCallback() {
                override fun onCapabilitiesChanged(
                    network: Network,
                    capabilities: NetworkCapabilities,
                ) {
                    synchronized(networks) {
                        if (capabilities.isUsable()) networks += network else networks -= network
                        online.value = networks.isNotEmpty()
                    }
                }

                override fun onLost(network: Network) {
                    synchronized(networks) {
                        networks -= network
                        online.value = networks.isNotEmpty()
                    }
                }
            },
        )
    }

    private fun currentlyOnline(): Boolean {
        val capabilities = manager?.activeNetwork?.let { manager.getNetworkCapabilities(it) } ?: return false
        return capabilities.isUsable()
    }

    private fun NetworkCapabilities.isUsable(): Boolean =
        hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
}
