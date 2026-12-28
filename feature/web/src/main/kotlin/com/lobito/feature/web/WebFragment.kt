package com.lobito.feature.web

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.webkit.*
import androidx.fragment.app.Fragment
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewFeature
import androidx.core.content.ContextCompat

class WebFragment : Fragment() {
    var webView: WebView? = null
    private var webHandler: WebHandler? = null
    private var isIncognito = false
    private var initialUrl: String? = null
    private lateinit var adBlocker: AdBlocker
    private val blockedDomainsInSession = mutableListOf<String>()

    companion object {
        fun newInstance(id: String, incognito: Boolean, url: String, desktop: Boolean) = WebFragment().apply {
            arguments = Bundle().apply {
                putString("tab_id", id)
                putBoolean("is_incognito", incognito)
                putString("initial_url", url)
                putBoolean("is_desktop_mode", desktop)
            }
        }
    }

    override fun onAttach(context: Context) {
        super.onAttach(context)
        webHandler = context as? WebHandler
        adBlocker = AdBlocker(context)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let {
            isIncognito = it.getBoolean("is_incognito", false)
            initialUrl = it.getString("initial_url")
        }
    }

    @SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val view = inflater.inflate(R.layout.fragment_web, container, false)
        webView = view.findViewById(R.id.fragment_webview)
        
        val bgColor = ContextCompat.getColor(requireContext(), R.color.app_background)
        webView?.setBackgroundColor(bgColor)
        
        setupWebView()
        return view
    }

    private fun setupWebView() {
        webView?.settings?.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled   = true
            setGeolocationEnabled(true)
            // Bloquear mixed content HTTP en páginas HTTPS
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW

            // ── Hardening ───────────────────────────────────
            allowFileAccess    = false
            allowContentAccess = false
            @Suppress("DEPRECATION")
            allowFileAccessFromFileURLs = false
            @Suppress("DEPRECATION")
            allowUniversalAccessFromFileURLs = false
            setSupportMultipleWindows(false)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                safeBrowsingEnabled = true
            }
            
            applyNightModeLogic(this)
        }

        webView?.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                webHandler?.onProgressChanged(newProgress)
                if (newProgress > 50) {
                    webView?.evaluateJavascript(AdBlocker.getCosmeticScript(), null)
                }
            }

            override fun onReceivedTitle(view: WebView?, title: String?) {
                super.onReceivedTitle(view, title)
                title?.let { webHandler?.updateCurrentTabTitle(it) }
            }

            override fun onReceivedIcon(view: WebView?, icon: Bitmap?) {
                super.onReceivedIcon(view, icon)
                webHandler?.updateCurrentTabFavicon(icon)
            }
        }

        webView?.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
                if (request != null && adBlocker.shouldBlock(request!!)) {
                    val host = request?.url?.host ?: "unknown"
                    synchronized(blockedDomainsInSession) {
                        blockedDomainsInSession.add(host)
                    }
                    webHandler?.onBlockedCountChanged(blockedDomainsInSession.size, blockedDomainsInSession.toList())
                    return adBlocker.createEmptyResponse()
                }
                return super.shouldInterceptRequest(view, request)
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                blockedDomainsInSession.clear()
                webHandler?.onBlockedCountChanged(0, emptyList())
                webHandler?.handlePageLoadStarted(view, url, favicon)
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                webHandler?.handlePageLoadFinished(view, url)
            }
        }

        webView?.loadUrl(initialUrl ?: "https://www.google.com")
    }

    private fun applyNightModeLogic(settings: WebSettings) {
        val nightModeFlags = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        val isNightMode = nightModeFlags == Configuration.UI_MODE_NIGHT_YES

        // Soporte para Force Dark (Android 10+)
        if (WebViewFeature.isFeatureSupported(WebViewFeature.FORCE_DARK)) {
            val forceDarkState = if (isNightMode) {
                WebSettingsCompat.FORCE_DARK_ON
            } else {
                WebSettingsCompat.FORCE_DARK_OFF
            }
            WebSettingsCompat.setForceDark(settings, forceDarkState)
        }

        // Oscurecimiento Algorítmico (Android 13+)
        // Usamos la validación por string para evitar errores de compilación si la librería es antigua
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (WebViewFeature.isFeatureSupported("ALGORITHMIC_DARKENING")) {
                WebSettingsCompat.setAlgorithmicDarkeningAllowed(settings, isNightMode)
            }
        }
    }

    override fun onDestroyView() {
        webView?.destroy()
        webView = null
        super.onDestroyView()
    }
}
