import os
K_DIR = "feature/clima/src/main/kotlin/com/lobito/feature/clima"

activity_logic = """package com.lobito.feature.clima

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class ClimaActivity : AppCompatActivity() {
    private val repository = ClimaRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_clima)

        val municipio = intent.getStringExtra("municipio_inicial") ?: "Libertador"
        cargarDatos(municipio)
    }

    private fun cargarDatos(municipio: String) {
        lifecycleScope.launch {
            val datos = repository.obtenerPrediccion(municipio)
            findViewById<TextView>(R.id.tv_city).text = municipio
            findViewById<TextView>(R.id.tv_temp).text = "${datos["temp"]}°C"
            findViewById<TextView>(R.id.tv_desc).text = datos["desc"]
            findViewById<TextView>(R.id.tv_hum).text = datos["hum"]
            
            // Color según riesgo del SICP
            val colorRiesgo = when(datos["riesgo"]) {
                "ALTO" -> 0xFFFF4444.toInt()
                "MEDIO" -> 0xFFFFBB33.toInt()
                else -> 0xFF00C851.toInt()
            }
            findViewById<TextView>(R.id.tv_desc).setTextColor(colorRiesgo)
        }
    }
}
"""
with open(f"{K_DIR}/ClimaActivity.kt", "w") as f: f.write(activity_logic)
print("[OK] Activity vinculada a la IA del SICP.")
