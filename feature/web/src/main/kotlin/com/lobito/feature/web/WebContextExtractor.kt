package com.lobito.feature.web

import android.webkit.WebView

class WebContextExtractor {

    fun extractText(html: String): String {
        return html
            // 1. Eliminar todo lo que esté dentro de <script>...</script>
            .replace(Regex("<script[\\s\\S]*?</script>", RegexOption.IGNORE_CASE), " ")
            // 2. Eliminar todo lo que esté dentro de <style>...</style>
            .replace(Regex("<style[\\s\\S]*?</style>", RegexOption.IGNORE_CASE), " ")
            // 3. Eliminar el resto de etiquetas HTML
            .replace(Regex("<[^>]*>"), " ")
            // 4. Limpiar espacios múltiples y saltos de línea
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun extractTitle(html: String): String = 
        Regex("<title>(.*?)</title>", RegexOption.IGNORE_CASE).find(html)?.groupValues?.get(1) ?: ""

    fun extractContext(webView: WebView, callback: (String) -> Unit) {
        webView.evaluateJavascript("document.documentElement.outerHTML") { html ->
            if (html != null) {
                val cleanedText = extractText(html)
                // Enviamos solo los primeros 4000 caracteres limpios
                callback(if (cleanedText.length > 4000) cleanedText.take(4000) else cleanedText)
            }
        }
    }
}
