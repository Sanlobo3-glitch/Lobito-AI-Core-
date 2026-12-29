package com.lobito.feature.web
import com.lobito.core.ui.R as CoreR

import android.graphics.Bitmap
import android.util.Base64
import android.view.View
import android.view.animation.AnimationUtils
import android.webkit.WebView
import android.widget.EditText
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.lobito.core.ui.LobitoOverlayManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

class WebPageLoadController(
    private val activity: AppCompatActivity,
    private val telemetry: com.lobito.core.database.LobitoTelemetryManager,
    private val tabViewModel: TabManagerViewModel,
    private val progressContainer: View,
    private val progressFill: View,
    private val progressShield: ImageView,
    private val addressBar: EditText,
    private val isIncognito: () -> Boolean,
    private val isSilentMode: Boolean,
    private val homeUrl: String,
    private val onCaptureScreenshot: (WebView) -> Unit
) {
    private var pageStartTime: Long = 0

    fun onPageLoadStarted(view: WebView?, url: String?) {
        pageStartTime = System.currentTimeMillis()
        setLoadingProgress(true)
        updateUrlBar(url ?: "")
        if (!isSilentMode && url != null && url != homeUrl) {
            LobitoOverlayManager.startStreaming(
                activity,
                activity.getString(CoreR.string.overlay_navigating_to,
                    android.net.Uri.parse(url).host ?: "")
            )
        }
        if (!isIncognito() && url != null &&
            !url.startsWith("file:///") && !url.contains("error_404.html")) {
                val pageTitle = view?.title ?: url
            activity.lifecycleScope.launch(Dispatchers.IO) {
                HistoryRepository(activity).addToHistory(url, pageTitle, isIncognito())
            }
        }
        LobitoSensorManagerWeb.track(
            LobitoSensorManagerWeb.EventType.NETWORK_SECURITY, "page_load_started", url ?: "unknown")
    }

    fun onPageLoadFinished(view: WebView?, url: String?) {
        if (pageStartTime > 0) {
            val duration = System.currentTimeMillis() - pageStartTime
            telemetry.logBuffered("WEBVIEW", "PageLoad", duration, metadata = url)
            LobitoSensorManagerWeb.track(
                LobitoSensorManagerWeb.EventType.AI_PERFORMANCE, "page_load_duration", duration)
            pageStartTime = 0
        }
        setLoadingProgress(false)
        LobitoOverlayManager.hide(activity)
        val tabId = view?.tag as? String
        if (tabId != null) {
            tabViewModel.updateTabState(tabId) { copy(title = view?.title ?: "Lobito", url = url ?: "") }
            onCaptureScreenshot(view)
        }
        when {
            url == homeUrl                           -> injectHomeData(view)
            url?.contains("incognito.html") == true  -> injectIncognitoStrings(view)
            url?.contains("error_404.html") == true  -> injectErrorStrings(view)
        }
    }

    fun updateUrlBar(url: String) {
        if (!isSilentMode)
            addressBar.setText(
                if (url.contains("error_404.html") || url == homeUrl) "" else url)
    }

    fun setLoadingProgress(isLoading: Boolean) {
        if (isSilentMode) return
        progressContainer.visibility = if (isLoading) View.VISIBLE else View.GONE
        if (isLoading) progressShield.startAnimation(
            AnimationUtils.loadAnimation(activity, R.anim.rotate_shield))
        else progressShield.clearAnimation()
    }

    fun onProgressChanged(p: Int) {
        if (isSilentMode) return
        progressFill.layoutParams.width = (progressContainer.width * p) / 100
        progressFill.requestLayout()
        progressShield.translationX =
            (progressContainer.width * p / 100).toFloat() - (progressShield.width / 2)
    }

    fun onUpdateCurrentTabTitle(title: String, currentUrl: String) {
        if (!isIncognito() && currentUrl.isNotEmpty() &&
            !currentUrl.startsWith("file:///") && !currentUrl.contains("error_404.html")) {
            activity.lifecycleScope.launch(Dispatchers.IO) {
                HistoryRepository(activity).addToHistory(currentUrl, title, isIncognito())
            }
        }
    }

    fun onUpdateCurrentTabFavicon(favicon: Bitmap?, currentUrl: String, tabId: String?) {
        if (isIncognito() || favicon == null || currentUrl.isEmpty()) return
        activity.lifecycleScope.launch(Dispatchers.IO) {
            val stream = ByteArrayOutputStream()
            favicon.compress(Bitmap.CompressFormat.PNG, 100, stream)
            val bytes = stream.toByteArray()
            HistoryRepository(activity).updateFavicon(currentUrl, bytes)
            BookmarkRepository(activity).updateFavicon(currentUrl, bytes)
            tabId?.let { id ->
                withContext(Dispatchers.Main) {
                    tabViewModel.updateTabState(id) { copy(faviconByteArray = bytes) }
                }
            }
        }
    }

    // ── Inyecciones JS privadas ───────────────────────────────────

    private fun injectHomeData(view: WebView?) {
        activity.lifecycleScope.launch(Dispatchers.IO) {
            val firstName  = ProfileBridge.getUserFirstName(activity)
                ?: activity.getString(CoreR.string.user_default)
            val userPhoto  = ProfileBridge.getUserPhoto(activity) ?: ""
            val topSites   = HistoryRepository(activity).getRecentHistory(8)
            val jsonSites  = "[" + topSites.joinToString(",") { item ->
                val cleanTitle    = item.title.replace("\"", "").replace("'", "")
                val base64Favicon = if (item.faviconBytes != null)
                    Base64.encodeToString(item.faviconBytes, Base64.NO_WRAP) else ""
                """{"title":"$cleanTitle","url":"${item.url}","favicon":"$base64Favicon"}"""
            } + "]"
            val welcomeLabel = activity.getString(CoreR.string.home_welcome)
            val deleteText   = activity.getString(CoreR.string.home_delete_confirm)
            withContext(Dispatchers.Main) {
                addressBar.hint = activity.getString(CoreR.string.address_bar_hint, firstName)
                view?.evaluateJavascript(
                    "if(typeof setupHome==='function') setupHome(\"$firstName\",\"$userPhoto\",'$jsonSites',\"$welcomeLabel\",\"$deleteText\")",
                    null)
            }
        }
    }

    private fun injectIncognitoStrings(view: WebView?) {
        val title       = activity.getString(CoreR.string.incognito_title)
        val subtitle    = activity.getString(CoreR.string.incognito_subtitle)
        val btn         = activity.getString(CoreR.string.incognito_btn)
        val placeholder = activity.getString(CoreR.string.incognito_placeholder)
        view?.evaluateJavascript("""
            document.getElementById('incognito_title').innerText = '$title';
            document.getElementById('incognito_subtitle').innerText = '$subtitle';
            document.getElementById('incognito_btn').innerText = '$btn';
            document.getElementById('searchInput').placeholder = '$placeholder';
        """.trimIndent(), null)
    }

    private fun injectErrorStrings(view: WebView?) {
        val title = activity.getString(CoreR.string.error_404_title)
        val desc  = activity.getString(CoreR.string.error_404_desc)
        val btn   = activity.getString(CoreR.string.error_404_retry)
        view?.evaluateJavascript("""
            document.getElementById('error_title').innerText = '$title';
            document.getElementById('error_desc').innerText = '$desc';
            document.getElementById('error_btn').innerText = '$btn';
        """.trimIndent(), null)
    }
}
