package com.livetracker.app

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest

object NetworkMonitor {
    const val TYPE_NONE = "NONE"
    const val TYPE_DATA = "DATA"
    const val TYPE_WIFI = "WIFI"

    fun currentType(context: Context): String {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return TYPE_NONE
        val caps = cm.getNetworkCapabilities(network) ?: return TYPE_NONE
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> TYPE_WIFI
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> TYPE_DATA
            else -> TYPE_NONE
        }
    }

    fun isConnected(context: Context): Boolean = currentType(context) != TYPE_NONE

    fun register(context: Context, onChange: (String) -> Unit): ConnectivityManager.NetworkCallback {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { onChange(currentType(context)) }
            override fun onLost(network: Network) { onChange(currentType(context)) }
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                onChange(currentType(context))
            }
        }
        cm.registerNetworkCallback(NetworkRequest.Builder().build(), cb)
        return cb
    }

    fun unregister(context: Context, cb: ConnectivityManager.NetworkCallback) {
        try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            cm.unregisterNetworkCallback(cb)
        } catch (_: Exception) {
        }
    }
}
