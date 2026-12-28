package com.lobito.feature.web

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.util.Log
import android.webkit.DownloadListener
import android.webkit.WebView
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

class WebTabController(
    private val activity: AppCompatActivity,
    private val container: FrameLayout,
    private val tabViewModel: TabManagerViewModel,
    private val adBlocker: AdBlocker,
    private val offlineManager: OfflineManager,
    private val contextExtractor: WebContextExtractor,
    private val accessibilityEnhancer: AccessibilityEnhancer,
    private val isIncognito: () -> Boolean,
    private val getSwipeRefresh: () -> SwipeRefreshLayout?,
    private val toggleBars: (Boolean) -> Unit,
    private val applyTheme: (WebView) -> Unit,
) {
    var currentWebView: WebView? = null
        private set

    private val cache = mutableMapOf<String, WebView>()

    fun observe() {
        tabViewModel.activeTab.observe(activity as LifecycleOwner) { state ->
            state?.let { tab ->
                (activity as? WebViewActivity)?.let { it.applyIncognitoUI(tab.isIncognito) }
                if (currentWebView?.tag != tab.id) switchToTab(tab)
            }
        }
    }

    fun switchToTab(tab: TabState) {
        currentWebView?.let { container.removeView(it) }
        val webView = cache.getOrPut(tab.id) {
            create(tab).also { if (it.url == null) it.loadUrl(tab.url) }
        }
        currentWebView = webView
        if (webView.parent == null) container.addView(webView)
        LobitoSensorManagerWeb.track(LobitoSensorManagerWeb.EventType.UI_INTERACTION, "tab_switch", tab.id)
    }

    fun evict(tabId: String) {
        cache.remove(tabId)?.let { it.stopLoading(); it.destroy() }
    }

    fun allWebViews(): Collection<WebView> = cache.values

    fun captureScreenshot(view: WebView?) {
        val webView = view ?: return
        val tabId   = webView.tag as? String ?: return
        webView.postDelayed({
            try {
                if (webView.width <= 0 || webView.height <= 0) return@postDelayed
                val bmp = Bitmap.createBitmap(webView.width, webView.height, Bitmap.Config.ARGB_8888)
                webView.draw(Canvas(bmp))
                activity.lifecycleScope.launch(Dispatchers.Default) {
                    val scaled = Bitmap.createScaledBitmap(bmp, webView.width / 4, webView.height / 4, true)
                    val out    = ByteArrayOutputStream()
                    scaled.compress(Bitmap.CompressFormat.JPEG, 60, out)
                    withContext(Dispatchers.Main) {
                        tabViewModel.updateTabState(tabId) { copy(screenshotByteArray = out.toByteArray()) }
                    }
                }
            } catch (e: Exception) { Log.e("WebTabController", "Screenshot: ${e.message}") }
        }, 1000)
    }

    private fun create(tab: TabState): WebView = WebView(activity).apply {
        tag          = tab.id
        layoutParams = FrameLayout.LayoutParams(-1, -1)
        addJavascriptInterface(WebInterface(activity as WebViewActivity), "LobitoBridge")
        activity.registerForContextMenu(this)
        settings.apply {
            javaScriptEnabled               = true
            domStorageEnabled               = true
            databaseEnabled                 = !tab.isIncognito
            allowFileAccess                 = true
            allowContentAccess              = true
            mediaPlaybackRequiresUserGesture = false
            setSupportZoom(true)
            builtInZoomControls             = true
            displayZoomControls             = false
            loadWithOverviewMode            = true
            useWideViewPort                 = true
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) safeBrowsingEnabled = true
        }
        applyTheme(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            setOnScrollChangeListener { _, _, scrollY, _, oldScrollY ->
                getSwipeRefresh()?.isEnabled = (scrollY == 0)
                val dy = scrollY - oldScrollY
                if (dy > 20 && scrollY > 150) toggleBars(false)
                else if (dy < -20 || scrollY < 100) toggleBars(true)
            }
        }
        setDownloadListener(DownloadListener { url, ua, cd, mime, _ ->
            try { DownloadFacade.start(activity, url, ua, cd, mime) }
            catch (e: Exception) { Log.e("WebTabController", "Download error: ${e.message}") }
        })
        webViewClient   = LobitoWebViewClient(activity as WebViewActivity, adBlocker, offlineManager, contextExtractor, accessibilityEnhancer)
        webChromeClient = LobitoWebChromeClient(activity as WebViewActivity)
    }
}
