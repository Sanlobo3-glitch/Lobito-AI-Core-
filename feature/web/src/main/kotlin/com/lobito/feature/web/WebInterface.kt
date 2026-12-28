package com.lobito.feature.web



import android.webkit.JavascriptInterface
import com.lobito.feature.web.HistoryRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class WebInterface(private val activity: WebViewActivity) {

    @JavascriptInterface
    fun openAiPanel(webContent: String) {
        activity.runOnUiThread {
            // Corregido: La función en AiAssistant es showIntelligencePanel
            AiAssistantWeb.showIntelligencePanel(activity, webContent)
        }
    }

    @JavascriptInterface
    fun changeProfilePhoto() {
        activity.runOnUiThread {
            activity.showProfileImageOptions()
        }
    }

    @JavascriptInterface
    fun changeProfileName() {
        activity.runOnUiThread {
            activity.showEditNameDialog()
        }
    }

    @JavascriptInterface
    fun deleteTopSite(url: String) {
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            val repository = HistoryRepository(activity)
            repository.deleteByUrl(url)
            
            activity.runOnUiThread {
                activity.findViewById<android.view.ViewGroup>(R.id.web_view_container)?.let { container ->
                    for (i in 0 until container.childCount) {
                        val child = container.getChildAt(i)
                        if (child is android.webkit.WebView) {
                            child.reload()
                            break
                        }
                    }
                }
            }
        }
    }

    @JavascriptInterface
    fun openReaderMode(title: String, content: String) {
        activity.runOnUiThread {
            ReaderActivity.tempContent = content
            val intent = android.content.Intent(activity, ReaderActivity::class.java).apply {
                putExtra("EXTRA_READER_TITLE", title)
            }
            activity.startActivity(intent)
        }
    }

    @JavascriptInterface
    fun returnContextToAi(rawHtml: String, originalQuery: String) {
        val cleanContent = cleanHtmlForAi(rawHtml)
        activity.runOnUiThread {
            val resultIntent = android.content.Intent()
            resultIntent.putExtra("WEB_CONTEXT", cleanContent)
            resultIntent.putExtra("ORIGINAL_QUERY", originalQuery)
            activity.setResult(android.app.Activity.RESULT_OK, resultIntent)
            activity.finish()
        }
    }

    private fun cleanHtmlForAi(html: String): String {
        return html.replace(Regex("<script[\\s\\S]*?</script>"), "")
            .replace(Regex("<style[\\s\\S]*?</style>"), "")
            .replace(Regex("<[^>]*>"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
