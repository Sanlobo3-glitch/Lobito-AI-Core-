package com.lobito.feature.chat

import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.HapticFeedbackConstants
import android.view.View
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import com.google.android.material.card.MaterialCardView
import com.google.android.material.navigation.NavigationView
import java.util.concurrent.atomic.AtomicBoolean

class ChatGhostController(
    private val activity:             AppCompatActivity,
    private val ghostWebView:         WebView,
    private val cardGhostMonitor:     MaterialCardView,
    private val welcomeContainer:     View,
    private val drawerLayout:         DrawerLayout,
    private val onGhostModeChanged:   (Boolean) -> Unit,
    private val onWebContentReady:    (String)  -> Unit,
    private val showOverlay:          (String, Int) -> Unit,
    private val onProcessScrapedData: (String)  -> Unit,
    private val onSearchStateChanged: (Boolean) -> Unit,
    private val searchChain: SearchProviderChain = SearchProviderChain()
) {
    var isGhostChatMode = false
    var isScraping      = false
    val isProcessingWebResult = AtomicBoolean(false)
    val webSearchHandler      = Handler(Looper.getMainLooper())

    val webSearchTimeout = Runnable {
        if (isScraping) {
            Log.w("LOBITO_DEBUG", "Timeout búsqueda web")
            isScraping = false
            onSearchStateChanged(false)
            cardGhostMonitor.visibility = View.GONE
        }
    }

    val processingGuardRunnable = Runnable {
        isProcessingWebResult.set(false)
        Log.w("LOBITO_DEBUG", "processingGuard reset tras 15s")
    }

    fun setupGhostWebView() {
        ghostWebView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            userAgentString   = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
        }
    }

    fun setupGhostChatMode() {
        val nav         = activity.findViewById<NavigationView>(R.id.nav_view) ?: return
        val hdr         = nav.getHeaderView(0) ?: return
        val btnGhost    = hdr.findViewById<View>(R.id.btn_ghost_chat_mode) ?: return
        val switchGhost = hdr.findViewById<SwitchCompat>(R.id.switch_ghost_chat) ?: return
        val tvStatus    = hdr.findViewById<TextView>(R.id.tv_ghost_status) ?: return

        switchGhost.setOnCheckedChangeListener { _, isChecked ->
            isGhostChatMode = isChecked
            if (isChecked) {
                tvStatus.text = "🟡 Activo · sin rastro"
                btnGhost.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                showOverlay("🕵️ Modo Fantasma activo", 3000)
                onGhostModeChanged(true)
                welcomeContainer.visibility = View.VISIBLE
                drawerLayout.closeDrawer(GravityCompat.START)
            } else {
                tvStatus.text = "Sin historial · Sin memoria"
                showOverlay("👁️ Modo Fantasma desactivado", 2000)
                onGhostModeChanged(false)
            }
        }
        btnGhost.setOnClickListener { switchGhost.isChecked = !switchGhost.isChecked }
    }

    fun startGhostScraping(url: String, pendingQuery: String) {
        isScraping = true
        isProcessingWebResult.set(false)
        activity.runOnUiThread {
            ghostWebView.webViewClient = object : WebViewClient() {
                private var scrapeTask: Runnable? = null
                override fun onPageFinished(view: WebView?, url: String?) {
                    if (isProcessingWebResult.get()) return
                    activity.findViewById<View>(R.id.web_loading_overlay)?.visibility = View.GONE
                    scrapeTask?.let { view?.removeCallbacks(it) }
                    scrapeTask = Runnable {
                        if (isProcessingWebResult.get()) return@Runnable
                        view?.evaluateJavascript("(function() { return document.body.innerText; })();") { raw ->
                            val clean = raw?.trim()?.replace("\\n", "\n")?.replace("\"", "") ?: ""
                            if (clean.length > 200 && !isProcessingWebResult.get()) {
                                isProcessingWebResult.set(true)
                                webSearchHandler.removeCallbacks(processingGuardRunnable)
                                webSearchHandler.postDelayed(processingGuardRunnable, 15_000)
                                Log.d("LOBITO_DEBUG", "Scraping exitoso: ${clean.length} caracteres")
                                onProcessScrapedData(clean)
                                isScraping = false
                                onSearchStateChanged(false)
                                webSearchHandler.removeCallbacks(webSearchTimeout)
                                webSearchHandler.removeCallbacks(processingGuardRunnable)
                                isProcessingWebResult.set(false)
                                view?.postDelayed({ cardGhostMonitor.visibility = View.GONE }, 1000)
                            } else if (!isProcessingWebResult.get()) {
                                val fallback = url?.let { searchChain.fallbackFor(it) }
                                if (fallback != null) {
                                    Log.w("LOBITO_DEBUG", "Insuficiente, saltando a ${fallback.name}...")
                                    isProcessingWebResult.set(false)
                                    view?.loadUrl(fallback.buildUrl(pendingQuery))
                                } else {
                                    Log.w("LOBITO_DEBUG", "Sin más proveedores disponibles")
                                    isProcessingWebResult.set(false)
                                }
                            } else {
                                isProcessingWebResult.set(false)
                            }
                        }
                    }
                    view?.postDelayed(scrapeTask, 4000)
                }
            }
            ghostWebView.loadUrl(url)
        }
    }

    fun cancelSearch() {
        webSearchHandler.removeCallbacks(webSearchTimeout)
        webSearchHandler.removeCallbacks(processingGuardRunnable)
        isScraping = false
    }
}
