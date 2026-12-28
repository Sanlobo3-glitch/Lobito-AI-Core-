package com.lobito.core.utils

import android.content.Context
import androidx.appcompat.app.AlertDialog

object PermissionManager {
    fun showExplanation(context: Context, title: String, message: String, onRetry: () -> Unit) {
        AlertDialog.Builder(context)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("Reintentar") { _, _ -> onRetry() }
            .setNegativeButton("Cancelar", null)
            .show()
    }
}
