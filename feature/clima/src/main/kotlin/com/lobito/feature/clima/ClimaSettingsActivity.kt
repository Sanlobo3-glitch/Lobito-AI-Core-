package com.lobito.feature.clima

import android.os.Bundle
import android.widget.EditText
import android.widget.ImageButton
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import android.view.View
import androidx.appcompat.app.AppCompatActivity

class ClimaSettingsActivity : AppCompatActivity() {

    private lateinit var settings: ClimaSettingsManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_clima_settings)

        settings = ClimaSettingsManager(this)

        // Vinculación de UI
        val btnBack = findViewById<ImageButton>(R.id.btn_back_settings)
        val btnSave = findViewById<ImageButton>(R.id.btn_save_settings)
        val swTts = findViewById<Switch>(R.id.sw_tts)
        val swUnits = findViewById<Switch>(R.id.sw_units)
        val etRefresh = findViewById<EditText>(R.id.et_refresh_rate)
        
        // Sincronización de datos del Manager de Claude
        swTts.isChecked = settings.ttsActivo
        swUnits.isChecked = (settings.unidadTemp == "F")
        etRefresh.setText((settings.autoRefreshSegundos / 60).toString())

        btnBack.setOnClickListener { finish() }

        btnSave.setOnClickListener {
            val refreshMin = etRefresh.text.toString().toIntOrNull() ?: 15
            
            // Aquí es donde el Manager (Cerebro) guarda la información
            settings.ttsActivo = swTts.isChecked
            settings.unidadTemp = if (swUnits.isChecked) "F" else "C"
            settings.autoRefreshSegundos = refreshMin * 60

            // Prueba de lógica del Manager:
            val testRiesgo = settings.calcularRiesgoPersonalizado(32.0f)
            
            Toast.makeText(this, "SICP: Manager sincronizado (Riesgo 32°C: $testRiesgo)", Toast.LENGTH_LONG).show()
            finish()
        }
    }
}
