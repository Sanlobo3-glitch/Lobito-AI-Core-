package com.lobito.core.utils

import android.content.Context
import android.content.ClipboardManager
import android.content.ClipData
import android.os.Vibrator
import android.os.VibrationEffect
import android.os.Build
import android.widget.Toast

object AppUtils {
    fun showAppNotification(context: Context, message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    // Copiado global para todo el proyecto Lobito
    fun copyToClipboard(context: Context, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("Lobito AI", text)
        clipboard.setPrimaryClip(clip)
        showAppNotification(context, "Copiado al portapapeles")
    }

    // Respuesta háptica profesional
    fun vibrateResponse(context: Context) {
        val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            vibrator.vibrate(50)
        }
    }
}
