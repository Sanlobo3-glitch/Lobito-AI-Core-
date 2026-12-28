package com.lobito.feature.web

import android.content.Context
import android.view.View
import android.webkit.WebChromeClient.CustomViewCallback
import java.lang.ref.WeakReference

object CinemaBridge {

    private var videoViewRef: WeakReference<View>? = null
    private var callbackRef: WeakReference<CustomViewCallback>? = null

    val videoView: View? get() = videoViewRef?.get()

    fun setVideoView(view: View, cb: CustomViewCallback) {
        videoViewRef = WeakReference(view)
        callbackRef  = WeakReference(cb)
    }

    fun exitCinemaMode(context: Context) {
        callbackRef?.get()?.onCustomViewHidden()
        videoViewRef?.clear()
        callbackRef?.clear()
        videoViewRef = null
        callbackRef  = null
    }

    fun isActive(): Boolean = videoViewRef?.get() != null
}
