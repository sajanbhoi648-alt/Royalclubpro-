package com.example.data.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class NetworkMonitor(context: Context) {

    private val connectivityManager: ConnectivityManager? = try {
        (context.applicationContext ?: context)
            .getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    } catch (t: Throwable) {
        Log.w(TAG, "ConnectivityManager unavailable: ${t.message}")
        null
    }

    private val _isOnline = MutableStateFlow(checkCurrentConnectivity())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _isOnline.value = true
        }

        override fun onLost(network: Network) {
            _isOnline.value = checkCurrentConnectivity()
        }

        override fun onCapabilitiesChanged(
            network: Network,
            networkCapabilities: NetworkCapabilities
        ) {
            val reachesInternet = try {
                networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) ||
                    networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            } catch (_: Throwable) {
                true
            }
            // A single network losing internet capability must not mark the whole device offline
            // (e.g. Wi-Fi with a captive portal while mobile data is still usable).
            _isOnline.value = reachesInternet || checkCurrentConnectivity()
        }
    }

    init {
        try {
            val cm = connectivityManager
            if (cm != null) {
                val request = NetworkRequest.Builder()
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    .build()
                cm.registerNetworkCallback(request, callback)
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Failed to register network callback: ${t.message}")
            _isOnline.value = checkCurrentConnectivity()
        }
    }

    fun refreshConnectivity(): Boolean {
        val online = checkCurrentConnectivity()
        _isOnline.value = online
        return online
    }

    private fun checkCurrentConnectivity(): Boolean {
        val cm = connectivityManager ?: return true
        return try {
            val activeNetwork = cm.activeNetwork
            if (activeNetwork != null && networkReachesInternet(cm, activeNetwork)) return true
            // Phones often keep a Wi-Fi network (captive portal / no internet) as the default
            // network while mobile data works fine. Accept any internet-capable network so a
            // false "offline" reading never blocks a login or data request.
            cm.allNetworks.any { network -> networkReachesInternet(cm, network) }
        } catch (t: Throwable) {
            Log.w(TAG, "Connectivity check failed: ${t.message}")
            true
        }
    }

    private fun networkReachesInternet(cm: ConnectivityManager, network: Network): Boolean {
        val capabilities = try {
            cm.getNetworkCapabilities(network)
        } catch (_: Throwable) {
            null
        } ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) ||
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    fun unregister() {
        try {
            connectivityManager?.unregisterNetworkCallback(callback)
        } catch (_: Throwable) {
        }
    }

    private companion object {
        const val TAG = "NetworkMonitor"
    }
}
