package com.lobito.system.sensors

import android.util.Log
import com.lobito.core.ai.EventBus
import com.lobito.core.ai.LobitoEvent

object WebPageSensor {
    private const val TAG = "WebPageSensor"

    fun onPageLoaded(url: String, title: String = "") {
        if (url.startsWith("about:") || url.isBlank()) return
        EventBus.publishBlocking(LobitoEvent.PageLoaded(url, title))
        Log.d(TAG, "Página: $url")
    }

    fun onDownloadStarted(url: String, userAgent: String = "") {
        val filename = url.substringAfterLast("/").take(60)
        EventBus.publishBlocking(LobitoEvent.DownloadStarted(url, filename))
        Log.d(TAG, "Descarga: $url")
    }

    private fun extractDomain(url: String) = try { java.net.URL(url).host } catch (e: Exception) { url }
}
