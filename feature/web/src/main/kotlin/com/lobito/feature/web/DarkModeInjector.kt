package com.lobito.feature.web
import android.webkit.WebView
object DarkModeInjector {
    fun applyTheme(webView: WebView, themeMode: Int) {
        val isDark = themeMode == 2
        val css = if (isDark) "html{filter:invert(1) hue-rotate(180deg)} img,video{filter:invert(1) hue-rotate(180deg)}" else ""
        webView.evaluateJavascript(
            "(function(){var s=document.getElementById('lobito-dark');if(!s){s=document.createElement('style');s.id='lobito-dark';document.head.appendChild(s);}s.textContent='$css';})()",
            null
        )
    }
}
