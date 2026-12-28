package com.lobito.feature.web
import android.content.Context
import android.webkit.WebView
class AccessibilityEnhancer(private val context: Context) {
    var isTalkBackEnabled: Boolean = false
    fun enhance(webView: WebView) {}
    fun start(webView: WebView) {}
    fun shouldBlock(url: String, extra: String? = null): Boolean = false
    fun injectAccessibilityScripts(webView: WebView) {}
    fun announceForAccessibility(message: String) {}
}
