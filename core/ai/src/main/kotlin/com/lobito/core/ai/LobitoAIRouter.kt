package com.lobito.core.ai

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

object LobitoAIRouter {
    const val OFFLINE_MSG = "Sin conexion. Revisa tu internet e intentalo de nuevo."

    fun isNetworkAvailable(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork ?: return false) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    suspend fun ask(context: Context, prompt: String, userName: String = "Usuario"): String =
        if (isNetworkAvailable(context)) AIModelService(context).generate(prompt) else OFFLINE_MSG

    suspend fun askLocal(context: Context, prompt: String, userName: String = "Usuario"): String =
        OFFLINE_MSG
}
