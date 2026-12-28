package com.lobito.feature.web

import com.lobito.core.ui.BaseActivity

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.view.View
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebView
import androidx.appcompat.app.AppCompatActivity

class LobitoWebChromeClient(private val handler: WebHandler) : WebChromeClient() {

    override fun onProgressChanged(view: WebView?, newProgress: Int) {
        super.onProgressChanged(view, newProgress)
        handler.onProgressChanged(newProgress)
    }

    override fun onReceivedTitle(view: WebView?, title: String?) {
        super.onReceivedTitle(view, title)
        title?.let { handler.updateCurrentTabTitle(it) }
    }

    override fun onReceivedIcon(view: WebView?, icon: Bitmap?) {
        super.onReceivedIcon(view, icon)
        handler.updateCurrentTabFavicon(icon)
    }

    override fun onPermissionRequest(request: PermissionRequest?) {
        request?.let { handler.requestPermissions(it) }
    }

    override fun onGeolocationPermissionsShowPrompt(origin: String?, callback: GeolocationPermissions.Callback?) {
        if (origin != null && callback != null) {
            handler.requestGeolocationPermission(origin, callback)
        }
    }

    private fun getActivity(context: Context): BaseActivity? {
        var ctx = context
        while (ctx is ContextWrapper) {
            if (ctx is BaseActivity) return ctx
            ctx = ctx.baseContext
        }
        return null
    }

    override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
        if (view != null && callback != null) {
            CinemaBridge.setVideoView(view, callback)

            val activity = getActivity(view.context)
            if (activity != null) {
                val intent = Intent(activity, LobitoCinemaActivity::class.java)
                intent.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION)
                activity.startActivity(intent)
            } else {
                handler.handleFullScreenEnter(view, callback)
            }
        }
    }

    override fun onHideCustomView() {
        handler.handleFullScreenExit()
    }

    override fun onShowFileChooser(
        webView: WebView?,
        filePathCallback: ValueCallback<Array<Uri>>?,
        fileChooserParams: FileChooserParams?
    ): Boolean {
        handler.openFileChooser(filePathCallback)
        return true
    }
}
