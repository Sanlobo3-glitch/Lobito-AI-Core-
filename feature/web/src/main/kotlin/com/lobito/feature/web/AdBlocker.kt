package com.lobito.feature.web

import android.content.Context
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import com.lobito.core.utils.LobitoPrefs

class AdBlocker(private val context: Context) {

    private val blocked = setOf(
        "doubleclick.net", "googlesyndication.com", "adnxs.com",
        "ads.twitter.com", "googleadservices.com", "amazon-adsystem.com",
        "advertising.com", "scorecardresearch.com", "quantserve.com",
        "hotjar.com", "chartbeat.com", "facebook.net"
    )

    // ── Verificar si protección está activa mediante el gestor central ──
    fun isProtectionEnabled(): Boolean {
        return LobitoPrefs.getBoolean(context, "adblock_enabled", true, LobitoPrefs.SETTINGS)
    }

    fun shouldBlock(request: WebResourceRequest): Boolean {
        if (!isProtectionEnabled()) return false
        return blocked.any { request.url.toString().contains(it) }
    }

    fun isBlocked(url: String): Boolean {
        if (!isProtectionEnabled()) return false
        return blocked.any { url.contains(it) }
    }

    fun createEmptyResponse(): WebResourceResponse =
        WebResourceResponse("text/plain", "utf-8", "".byteInputStream())

    companion object {
        fun getCosmeticScript(url: String = ""): String = ""
        fun getBlockCount(): Int = 0
    }
}
