package com.lobito.feature.web
import android.content.Context
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse

class OfflineManager(private val context: Context) {
    fun isAvailableOffline(url: String): Boolean = false
    fun saveForOffline(url: String, content: String) {}
    fun getOfflineContent(url: String): String? = null
    fun shouldInterceptRequest(request: WebResourceRequest): WebResourceResponse? = null
}
