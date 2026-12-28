package com.lobito.core.ui

import android.content.Context
import androidx.appcompat.app.AppCompatActivity

/**
 * 🐺 BaseActivity — Base para todas las Activities de Lobito
 * Gestiona locale y comportamiento común.
 */
open class BaseActivity : AppCompatActivity() {

    override fun attachBaseContext(newBase: Context) {
        // Aplicar idioma guardado si LocaleHelper está disponible
        val context = try {
            com.lobito.core.utils.LocaleHelper.onAttach(newBase)
        } catch (e: Exception) {
            newBase
        }
        super.attachBaseContext(context)
    }
}
