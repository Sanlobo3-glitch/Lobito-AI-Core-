package com.lobito.system.sensors

import android.content.ClipboardManager
import android.content.Context
import com.lobito.core.ai.LobitoEvent

class ClipboardSensor(context: Context) : BaseSensor(context) {
    private val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    private val listener = ClipboardManager.OnPrimaryClipChangedListener {
        val content = try {
            clipboard.primaryClip?.getItemAt(0)?.text?.toString() ?: return@OnPrimaryClipChangedListener
        } catch (e: Exception) { return@OnPrimaryClipChangedListener }
        if (content.isBlank()) return@OnPrimaryClipChangedListener
        emit(LobitoEvent.UserInteraction("CLIPBOARD_CHANGED", content.take(60)))
    }
    override fun start() {
        clipboard.addPrimaryClipChangedListener(listener)
        android.util.Log.d(TAG, "ClipboardSensor activo")
    }
    override fun stop() = clipboard.removePrimaryClipChangedListener(listener)
}
