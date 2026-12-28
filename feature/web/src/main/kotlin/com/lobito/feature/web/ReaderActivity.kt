package com.lobito.feature.web

import android.content.Intent
import android.graphics.Color
import android.view.WindowInsetsController
import android.view.WindowInsets
import android.os.Build
import android.os.Bundle
import android.view.View
import android.webkit.WebView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.text.HtmlCompat

class ReaderActivity : AppCompatActivity() {

    companion object { var tempContent: String? = null }

    private lateinit var readerWebView: WebView
    private var titleText = "Modo Lector"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            insetsController?.setSystemBarsAppearance(0, WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS)
        } else {
            @Suppress("DEPRECATION")
            decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN)
        }
            statusBarColor = Color.parseColor("#E6D5B8")
            navigationBarColor = Color.parseColor("#F0E6D2")
        }
        titleText = intent.getStringExtra("EXTRA_READER_TITLE") ?: "Modo Lector"
        val content = tempContent ?: "Contenido no disponible."

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#F0E6D2"))
        }
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor("#E6D5B8"))
            setPadding(24, 48, 24, 16)
        }
        val tvTitle = TextView(this).apply {
            text = titleText; textSize = 18f
            setTextColor(Color.parseColor("#3E2723"))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val btnClose = TextView(this).apply {
            text = "✕"; textSize = 20f
            setTextColor(Color.parseColor("#3E2723"))
            setPadding(16, 0, 8, 0)
            setOnClickListener { finish() }
        }
        val btnShare = TextView(this).apply {
            text = "↗"; textSize = 20f
            setTextColor(Color.parseColor("#5D4037"))
            setPadding(8, 0, 8, 0)
            setOnClickListener { shareContent(titleText, content) }
        }
        bar.addView(tvTitle); bar.addView(btnShare); bar.addView(btnClose)
        readerWebView = WebView(this).apply {
            settings.apply {
                javaScriptEnabled = false; setSupportZoom(true)
                builtInZoomControls = true; displayZoomControls = false; textZoom = 135
            }
            setBackgroundColor(Color.parseColor("#F0E6D2"))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        root.addView(bar); root.addView(readerWebView)
        setContentView(root)
        loadContent(content)
    }

    private fun loadContent(html: String) {
        val styled = "<html><head><meta name=\"viewport\" content=\"width=device-width,initial-scale=1.0\">" +
            "<style>body{font-family:serif;line-height:1.8;color:#3E2723;background:#F0E6D2;padding:30px 25px;text-align:justify;}" +
            "h1{font-size:1.5em;color:#5D4037;margin-bottom:20px;border-bottom:1px solid #E6D5B8;}" +
            "p{margin-bottom:1.5em;}img,.infobox,.navbox{display:none!important;}</style></head><body>" +
            "<h1>" + titleText + "</h1>" + html + "</body></html>"
        readerWebView.loadDataWithBaseURL(null, styled, "text/html", "UTF-8", null)
    }

    private fun shareContent(title: String, html: String) {
        val plain = HtmlCompat.fromHtml(html, HtmlCompat.FROM_HTML_MODE_LEGACY).toString()
        startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"; putExtra(Intent.EXTRA_TEXT, "$title\n\n$plain")
        }, "Compartir via Lobito"))
    }

    override fun onDestroy() { super.onDestroy(); tempContent = null }
}
