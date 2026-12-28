package com.lobito.feature.web

import android.graphics.Bitmap
import android.net.Uri
import android.view.View
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebView

interface WebHandler {
    fun openAiPanel(contextText: String)
    fun onProgressChanged(progress: Int)
    fun handlePageLoadStarted(view: WebView?, url: String?, favicon: Bitmap?)
    fun handlePageLoadFinished(view: WebView?, url: String?)
    fun updateCurrentTabTitle(title: String)
    fun updateCurrentTabFavicon(favicon: Bitmap?)
    fun shouldOverrideUrl(url: String): Boolean
    fun stopRefreshing()
    fun requestPermissions(request: PermissionRequest)
    fun requestGeolocationPermission(origin: String, callback: GeolocationPermissions.Callback)
    fun handleFullScreenEnter(view: View, callback: WebChromeClient.CustomViewCallback)
    fun handleFullScreenExit()
    fun openFileChooser(callback: ValueCallback<Array<Uri>>?)
    fun updateUrlBar(url: String)
    fun setLoadingProgress(loading: Boolean)
    fun handleBackPress(): Boolean
    
    // 🛡️ Nuevo: Notificar cambios en el escudo de protección
    fun onBlockedCountChanged(count: Int, domains: List<String>)
}
