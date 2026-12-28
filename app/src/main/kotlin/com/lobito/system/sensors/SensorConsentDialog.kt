package com.lobito.system.sensors

import android.content.Context
import androidx.appcompat.app.AlertDialog
import android.widget.*
import android.view.LayoutInflater
import android.view.View
import android.graphics.Color
import android.widget.LinearLayout

object SensorConsentDialog {

    fun show(context: Context, onResult: (accepted: Boolean) -> Unit) {
        val layout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 32, 48, 16)
        }

        val desc = TextView(context).apply {
            text = "Lobito puede observar tu dispositivo para darte contexto inteligente. " +
                   "Activa solo lo que quieras compartir:"
            textSize = 13f
            setTextColor(Color.parseColor("#CCCCCC"))
            setPadding(0, 0, 0, 24)
        }
        layout.addView(desc)

        val sensors = listOf(
            Triple(SensorConsentManager.SENSOR_CLIPBOARD, "📋 Portapapeles",
                   "Lee cambios para contextualizar respuestas"),
            Triple(SensorConsentManager.SENSOR_APPS, "📱 Apps en uso",
                   "Detecta app activa para asistencia contextual"),
            Triple(SensorConsentManager.SENSOR_SCREEN, "🖥️ Estado de pantalla",
                   "Sabe si la pantalla está encendida"),
            Triple(SensorConsentManager.SENSOR_NETWORK, "🌐 Red",
                   "Monitorea conectividad para modo offline"),
        )

        val switches = mutableMapOf<String, Switch>()
        sensors.forEach { (key, title, detail) ->
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, 8, 0, 8)
            }
            val texts = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            texts.addView(TextView(context).apply {
                text = title; textSize = 14f; setTextColor(Color.WHITE)
            })
            texts.addView(TextView(context).apply {
                text = detail; textSize = 11f; setTextColor(Color.parseColor("#888888"))
            })
            val sw = Switch(context).apply {
                isChecked = SensorConsentManager.isEnabled(context, key)
            }
            switches[key] = sw
            row.addView(texts)
            row.addView(sw)
            layout.addView(row)
        }

        AlertDialog.Builder(context)
            .setTitle("🐺 Sensores de Lobito")
            .setView(layout)
            .setPositiveButton("Guardar") { _, _ ->
                switches.forEach { (key, sw) ->
                    SensorConsentManager.setEnabled(context, key, sw.isChecked)
                }
                SensorConsentManager.markConsentShown(context)
                onResult(SensorConsentManager.anyEnabled(context))
            }
            .setNegativeButton("Omitir") { _, _ ->
                SensorConsentManager.markConsentShown(context)
                onResult(false)
            }
            .setCancelable(false)
            .show()
    }
}
