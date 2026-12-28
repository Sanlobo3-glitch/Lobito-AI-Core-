package com.lobito.feature.chat

import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import com.lobito.core.ai.LobitoAIRouter

class VoiceCallWebSearchController(
    private val ghostWebView: WebView,
    private val cardGhostMonitor: FrameLayout,
    private val statusController: VoiceCallStatusController,
    private val onScrapingDone: (String) -> Unit,
    private val onSearchTimeout: () -> Unit
) {

    var isWebSearchPending = false
    var pendingUserText = ""

    private var isScraping = false
    private var isProcessingWebResult = false
    private val webSearchHandler = Handler(Looper.getMainLooper())

    private val webSearchTimeout = Runnable {
        if (isWebSearchPending) {
            isWebSearchPending = false
            cardGhostMonitor.visibility = View.GONE
            statusController.setStatus("Búsqueda lenta - Respondiendo sin datos web", 1.0f)
            onSearchTimeout()
        }
    }

    private val webViewVisualTimeout = Runnable {
        cardGhostMonitor.visibility = View.GONE
    }

    fun setup() {
        ghostWebView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            userAgentString = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
        }
    }

    fun startSearch(query: String, userText: String) {
        isWebSearchPending = true
        pendingUserText = userText

        statusController.setStatus("Buscando información web...", 1.4f)
        cardGhostMonitor.visibility = View.VISIBLE

        Log.d("LOBITO_VOICE", "Iniciando captura web de contingencia por voz para: $query")

        webSearchHandler.postDelayed(webSearchTimeout, 45000L)
        webSearchHandler.removeCallbacks(webViewVisualTimeout)
        webSearchHandler.postDelayed(webViewVisualTimeout, 7000L)

        iniciarMetodoGhost("https://www.google.com/search?q=${query.replace(" ", "+")}&hl=es")
    }

    private fun iniciarMetodoGhost(url: String) {
        isScraping = true
        isProcessingWebResult = false

        ghostWebView.webViewClient = object : WebViewClient() {
            private var scrapeTask: Runnable? = null

            override fun onPageFinished(view: WebView?, url: String?) {
                if (isProcessingWebResult) return
                scrapeTask?.let { view?.removeCallbacks(it) }

                scrapeTask = Runnable {
                    if (isProcessingWebResult) return@Runnable
                    view?.evaluateJavascript("(function() { return document.body.innerText; })();") { data ->
                        val clean = data?.trim()
                            ?.replace("\\n", "\n")
                            ?.replace("\"", "") ?: ""

                        if (clean.length > 200 && !isProcessingWebResult) {
                            isProcessingWebResult = true
                            Log.d("LOBITO_VOICE", "Scraping completado en llamada: ${clean.length} caracteres")

                            onScrapingDone(clean)

                            isScraping = false
                            isWebSearchPending = false
                            webSearchHandler.removeCallbacks(webSearchTimeout)
                            webSearchHandler.removeCallbacks(webViewVisualTimeout)
                            view?.postDelayed({ cardGhostMonitor.visibility = View.GONE }, 1000)

                        } else if (url?.contains("google") == true && !isProcessingWebResult) {
                            Log.w("LOBITO_VOICE", "Google insuficiente en llamada, saltando a DuckDuckGo...")
                            view?.loadUrl("https://html.duckduckgo.com/html/?q=${pendingUserText.replace(" ", "+")}")
                        }
                    }
                }
                view?.postDelayed(scrapeTask, 4000)
            }
        }
        ghostWebView.loadUrl(url)
    }

    fun removeCallbacks() {
        webSearchHandler.removeCallbacksAndMessages(null)
    }
}
