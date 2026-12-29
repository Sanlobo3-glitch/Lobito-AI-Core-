package com.lobito.feature.web

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.print.PrintAttributes
import android.print.PrintManager
import android.util.Log
import android.util.Rational
import android.webkit.WebView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class WebActionController(
    private val activity: AppCompatActivity,
    private val drawerLayout: DrawerLayout,
    private val getCurrentWebView: () -> WebView?
) {
    private val TAG = "WebActionController"

    fun shareUrl() {
        val url = getCurrentWebView()?.url ?: return
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, url)
        }
        activity.startActivity(Intent.createChooser(intent, "Compartir"))
    }

    fun printPage() {
        try { drawerLayout.closeDrawer(GravityCompat.START) } catch (_: Exception) { android.util.Log.w("Lobito", "Error no critico") }
        Handler(Looper.getMainLooper()).postDelayed({
            try {
                val webView = getCurrentWebView()
                if (webView == null) {
                    toast("No hay página para imprimir"); return@postDelayed
                }
                val url = webView.url ?: ""
                if (url.isBlank() || url == "about:blank") {
                    toast("La página aún no cargó"); return@postDelayed
                }
                val jobName = "Lobito_" + (webView.title?.take(30) ?: "página")
                val pm = activity.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                    ?: run { toast("Servicio de impresión no disponible"); return@postDelayed }
                pm.print(jobName, webView.createPrintDocumentAdapter(jobName),
                    PrintAttributes.Builder().build())
            } catch (e: Exception) { toast("Error al imprimir: ${e.message}") }
        }, 900)
    }

    fun injectReader() {
        try {
            activity.assets.open("scripts/reader_mode.js").bufferedReader().use {
                getCurrentWebView()?.evaluateJavascript(it.readText(), null)
            }
        } catch (e: Exception) { Log.e(TAG, "Error Reader", e) }
    }

    fun enterPipMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                activity.enterPictureInPictureMode(
                    android.app.PictureInPictureParams.Builder()
                        .setAspectRatio(Rational(16, 9)).build()
                )
            } catch (e: Exception) { toast("PiP no disponible: ${e.message}") }
        } else {
            toast("PiP requiere Android 8.0+")
        }
    }

    fun addCurrentToBookmarks() {
        val url   = getCurrentWebView()?.url ?: return
        val title = getCurrentWebView()?.title ?: url
        if (url.startsWith("file:///")) return
        activity.lifecycleScope.launch(Dispatchers.IO) {
            val repo = BookmarkRepository(activity)
            if (repo.isBookmarked(url)) {
                withContext(Dispatchers.Main) { toast("Marcador ya existe") }
            } else {
                repo.addBookmark(url, title)
                withContext(Dispatchers.Main) { toast("Marcador guardado") }
            }
        }
    }

    fun downloadImage(url: String) = DownloadFacade.start(activity, url)

    private fun toast(msg: String) =
        Toast.makeText(activity, msg, Toast.LENGTH_SHORT).show()
}
