package com.lobito.feature.web

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.webkit.WebView
import kotlinx.coroutines.*
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

class FaviconExtractor(private val context: Context) {
    private val defaultIconSize = 128

    suspend fun extractFromWebView(webView: WebView): ByteArray? = withContext(Dispatchers.Main) {
        try {
            val iconUrl = suspendCancellableCoroutine<String?> { continuation ->
                webView.evaluateJavascript("""
                    (function() {
                        var icons = [
                            document.querySelector('link[rel="apple-touch-icon"]')?.href,
                            document.querySelector('link[rel="apple-touch-icon-precomposed"]')?.href,
                            document.querySelector('link[rel="icon"][sizes="192x192"]')?.href,
                            document.querySelector('link[rel="icon"]')?.href,
                            '/favicon.ico'
                        ].filter(function(url) { return url != null; });
                        return icons.length > 0 ? new URL(icons[0], document.baseURI).href : null;
                    })();
                """.trimIndent()) { result ->
                    continuation.resume(result?.trim('"')?.takeIf { it != "null" }) { }
                }
            }
            iconUrl?.let { downloadAndResize(it) }
                ?: generateDefaultIcon(webView.title ?: "?", extractDomain(webView.url))
        } catch (e: Exception) { null }
    }

    suspend fun getFromGoogleService(domain: String): ByteArray? = withContext(Dispatchers.IO) {
        downloadAndResize("https://www.google.com/s2/favicons?domain=$domain&sz=$defaultIconSize")
            ?: downloadAndResize("https://icons.duckduckgo.com/ip3/$domain.ico")
    }

    fun generateDefaultIcon(title: String, domain: String): ByteArray {
        val initials = (title.takeIf { it.length >= 2 && it[0].isLetter() } ?: domain).take(2).uppercase()
        val colors = intArrayOf(0xFFE53935.toInt(), 0xFF8E24AA.toInt(), 0xFF1E88E5.toInt(),
            0xFF00897B.toInt(), 0xFF43A047.toInt(), 0xFFF4511E.toInt())
        val color = colors[kotlin.math.abs(domain.hashCode()) % colors.size]
        val bitmap = Bitmap.createBitmap(defaultIconSize, defaultIconSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = android.graphics.Paint().apply { this.color = color; isAntiAlias = true }
        canvas.drawCircle(defaultIconSize / 2f, defaultIconSize / 2f, defaultIconSize / 2f, paint)
        val textPaint = android.graphics.Paint().apply {
            this.color = android.graphics.Color.WHITE
            textSize = defaultIconSize * 0.4f
            textAlign = android.graphics.Paint.Align.CENTER
            isAntiAlias = true
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        val yPos = (canvas.height / 2f) - ((textPaint.descent() + textPaint.ascent()) / 2f)
        canvas.drawText(initials, canvas.width / 2f, yPos, textPaint)
        return ByteArrayOutputStream().use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            bitmap.recycle()
            stream.toByteArray()
        }
    }

    private suspend fun downloadAndResize(url: String): ByteArray? = withContext(Dispatchers.IO) {
        try {
            val connection = URL(url).openConnection() as HttpURLConnection
            connection.apply { connectTimeout = 3000; readTimeout = 3000
                setRequestProperty("User-Agent", "Mozilla/5.0 (LobitoAI)") }
            val bytes = connection.inputStream.readBytes()
            val opts = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            val bitmap = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size,
                android.graphics.BitmapFactory.Options().apply {
                    inSampleSize = calculateInSampleSize(opts, defaultIconSize, defaultIconSize)
                }) ?: return@withContext null
            val resized = Bitmap.createScaledBitmap(bitmap, defaultIconSize, defaultIconSize, true)
            if (resized != bitmap) bitmap.recycle()
            ByteArrayOutputStream().use { stream ->
                resized.compress(Bitmap.CompressFormat.PNG, 100, stream)
                resized.recycle()
                stream.toByteArray()
            }
        } catch (e: Exception) { null }
    }

    private fun calculateInSampleSize(options: android.graphics.BitmapFactory.Options, rw: Int, rh: Int): Int {
        var s = 1
        val h = options.outHeight; val w = options.outWidth
        if (h > rh || w > rw) { val hh = h/2; val hw = w/2
            while (hh/s >= rh && hw/s >= rw) s *= 2 }
        return s
    }

    private fun extractDomain(url: String?): String =
        try { URL(url).host.removePrefix("www.") } catch (e: Exception) { "unknown" }
}
