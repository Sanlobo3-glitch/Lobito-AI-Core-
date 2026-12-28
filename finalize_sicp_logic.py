import os

K_FILE = "feature/clima/src/main/kotlin/com/lobito/feature/clima/ClimaActivity.kt"

final_code = """package com.lobito.feature.clima

import android.os.Bundle
import android.widget.TextView
import android.speech.tts.TextToSpeech
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.lobito.feature.clima.R
import kotlinx.coroutines.launch
import java.util.Locale

class ClimaActivity : AppCompatActivity(), TextToSpeech.OnInitListener {
    private val repository = ClimaRepository()
    private var tts: TextToSpeech? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_clima)
        
        // Inicializar Voz de Lobito
        tts = TextToSpeech(this, this)

        // Por ahora cargamos Libertador por defecto (Soberanía Central)
        cargarDatos("Libertador")
    }

    private fun cargarDatos(municipio: String) {
        lifecycleScope.launch {
            val datos = repository.obtenerPrediccion(municipio)
            
            val temp = datos["temp"] ?: "--"
            val desc = datos["desc"] ?: "Sin conexión"
            val riesgo = datos["riesgo"] ?: "BAJO"
            val hum = datos["hum"] ?: "0%"

            // Enlazar con los IDs del layout profesional
            findViewById<TextView>(R.id.tv_city).text = municipio
            findViewById<TextView>(R.id.tv_temp).text = "${temp}°C"
            findViewById<TextView>(R.id.tv_desc).text = desc
            findViewById<TextView>(R.id.tv_hum).text = hum
            
            // Estética de riesgo según el motor de IA
            val colorRiesgo = when(riesgo) {
                "ALTO" -> 0xFFFF4444.toInt() // Rojo Alerta
                "MEDIO" -> 0xFFFFBB33.toInt() // Naranja Precaución
                else -> 0xFF00C851.toInt()    // Verde Seguro
            }
            findViewById<TextView>(R.id.tv_desc).setTextColor(colorRiesgo)

            // Alerta audible si el Decision Tree detecta peligro
            if (riesgo == "ALTO") {
                hablar("Richard, el sistema S I C P detecta riesgo crítico en el municipio $municipio. Revise telemetría.")
            }
        }
    }

    private fun hablar(texto: String) {
        tts?.speak(texto, TextToSpeech.QUEUE_FLUSH, null, null)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.setLanguage(Locale("es", "VE"))
        }
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
"""

with open(K_FILE, "w") as f:
    f.write(final_code)
print("[OK] ClimaActivity sincronizada con R.id y SICP.")
