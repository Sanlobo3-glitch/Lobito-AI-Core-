import os
K_DIR = "feature/clima/src/main/kotlin/com/lobito/feature/clima"
PATH = f"{K_DIR}/ClimaActivity.kt"

fixed_code = """package com.lobito.feature.clima

import android.os.Bundle
import android.widget.TextView
import android.speech.tts.TextToSpeech
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import java.util.Locale

class ClimaActivity : AppCompatActivity(), TextToSpeech.OnInitListener {
    private val repository = ClimaRepository()
    private var tts: TextToSpeech? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_clima)
        tts = TextToSpeech(this, this)

        val municipio = intent.getStringExtra("municipio_inicial") ?: "Libertador"
        cargarDatos(municipio)
    }

    private fun cargarDatos(municipio: String) {
        lifecycleScope.launch {
            val datos = repository.obtenerPrediccion(municipio)
            
            val temp = datos["temp"] ?: "N/A"
            val desc = datos["desc"] ?: "Sin datos"
            val riesgo = datos["riesgo"] ?: "BAJO"
            val hum = datos["hum"] ?: "0%"

            // Corrección de referencias usando R.id
            findViewById<TextView>(R.id.tv_city).text = municipio
            findViewById<TextView>(R.id.tv_temp).text = "${temp}°C"
            findViewById<TextView>(R.id.tv_desc).text = desc
            findViewById<TextView>(R.id.tv_hum).text = hum
            
            val colorRiesgo = when(riesgo) {
                "ALTO" -> 0xFFFF4444.toInt()
                "MEDIO" -> 0xFFFFBB33.toInt()
                else -> 0xFF00C851.toInt()
            }
            findViewById<TextView>(R.id.tv_desc).setTextColor(colorRiesgo)

            if (riesgo == "ALTO") {
                hablar("Atención Richard, el sistema S I C P detecta riesgo alto en $municipio por $desc")
            }
        }
    }

    private fun hablar(texto: String) {
        tts?.speak(texto, TextToSpeech.QUEUE_FLUSH, null, null)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) tts?.setLanguage(Locale("es", "VE"))
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
"""

with open(PATH, "w") as f:
    f.write(fixed_code)
print("[OK] Referencias R.id corregidas en ClimaActivity.")
