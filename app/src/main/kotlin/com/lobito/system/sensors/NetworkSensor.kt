package com.lobito.system.sensors

import android.content.Context
import android.net.*
import android.os.Build
import com.lobito.core.ai.LobitoEvent

class NetworkSensor(context: Context) : BaseSensor(context) {
    private val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            val caps = cm.getNetworkCapabilities(network)
            val transport = when {
                caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)     == true -> "WIFI"
                caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true -> "CELLULAR"
                else -> "OTHER"
            }
            emit(LobitoEvent.UserInteraction("NETWORK_CONNECTED", transport))
        }
        override fun onLost(network: Network) {
            emit(LobitoEvent.UserInteraction("NETWORK_DISCONNECTED", ""))
        }
    }
    override fun start() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N)
            cm.registerDefaultNetworkCallback(callback)
        else
            cm.registerNetworkCallback(NetworkRequest.Builder().build(), callback)
        android.util.Log.d(TAG, "NetworkSensor activo")
    }
    override fun stop() = try { cm.unregisterNetworkCallback(callback) } catch (e: Exception) { android.util.Log.w("Lobito", "Error no critico", e); Unit }
}
