package com.lobito.feature.web

import android.graphics.Bitmap
import android.webkit.*
import com.lobito.feature.web.OfflineManager
import com.lobito.feature.web.WebContextExtractor
import com.lobito.feature.web.AccessibilityEnhancer

class LobitoWebViewClient(
    private val activity: WebViewActivity,
    private val adBlocker: AdBlocker,
    private val offlineManager: OfflineManager,
    private val contextExtractor: WebContextExtractor,
    private val accessibilityEnhancer: AccessibilityEnhancer
) : WebViewClient() {

    override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
        if (adBlocker.shouldBlock(request)) {
            val host = request.url.host ?: "Tracker"
            activity.addBlockedDomain(host)
            return adBlocker.createEmptyResponse()
        }
        return offlineManager.shouldInterceptRequest(request) ?: super.shouldInterceptRequest(view, request)
    }

    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
        val url = request?.url?.toString() ?: return false
        val extension = MimeTypeMap.getFileExtensionFromUrl(url).lowercase()
        val downloadableExts = setOf(
            "mp3", "wav", "ogg", "flac", "aac", "m4a", "opus", "wma",
            "mp4", "mkv", "avi", "mov", "webm", "flv", "3gp",
            "zip", "rar", "7z", "tar", "gz", "bz2",
            "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx",
            "apk", "exe", "dmg", "msi",
            "jpg", "jpeg", "png", "gif", "webp", "svg", "bmp", "ico"
        )
        val isDownloadUrl = extension in downloadableExts
                || url.contains("download", ignoreCase = true)
                || url.contains("dl=1", ignoreCase = true)
                || url.contains("/dl/", ignoreCase = true)
                || url.contains("attachment", ignoreCase = true)
                || request?.requestHeaders?.get("Content-Disposition")?.contains("attachment") == true

        if (isDownloadUrl) {
            try {
                DownloadFacade.start(
                    activity,
                    url,
                    view?.settings?.userAgentString ?: "LobitoApp-Download-Agent",
                    request?.requestHeaders?.get("Content-Disposition") ?: "",
                    MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension) ?: "*/*"
                )
            } catch (e: Exception) {
                android.util.Log.e("LobitoWebViewClient", "Download error: ${e.message}")
            }
            return true
        }

        if (activity.shouldOverrideUrl(url)) return true
        return !(url.startsWith("http://") || url.startsWith("https://"))
    }

    override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
        if (request?.isForMainFrame == true) {
            val errorCode = error?.errorCode
            if (errorCode == ERROR_HOST_LOOKUP || errorCode == ERROR_CONNECT || errorCode == ERROR_TIMEOUT) {
                view?.loadUrl("file:///android_asset/errors/error_404.html")
            }
        }
    }

    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
        super.onPageStarted(view, url, favicon)
        if (url != null && !url.contains("error_404.html")) {
            activity.handlePageLoadStarted(view, url, favicon)
        }
    }

    override fun onPageFinished(view: WebView?, url: String?) {
        super.onPageFinished(view, url)
        activity.handlePageLoadFinished(view, url)
        view?.let { webView ->
            val currentUrl = webView.url ?: ""
            if (currentUrl.contains("error_404.html") || currentUrl.startsWith("file:///")) return@let

            webView.evaluateJavascript(AdBlocker.getCosmeticScript(), null)
            
            // Richard: Corregido para pasar el callback con el texto limpio de 4000 chars
            contextExtractor.extractContext(webView) { cleanedText ->
                // Opcional: Podrías enviar este texto a la IA aquí si la Activity tiene un método
                // activity.onContextExtracted(cleanedText)
            }

            accessibilityEnhancer.injectAccessibilityScripts(webView)
            if (accessibilityEnhancer.isTalkBackEnabled) {
                accessibilityEnhancer.announceForAccessibility("LOBITO AI: ${webView.title} cargado")
            }
            activity.updateCurrentTabTitle(webView.title ?: "Nueva pestaña")
        }
    }
}
