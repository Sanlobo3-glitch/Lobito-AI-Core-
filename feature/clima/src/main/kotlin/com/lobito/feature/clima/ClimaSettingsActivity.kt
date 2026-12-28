package com.lobito.feature.clima

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.lobito.core.ui.theme.LobitoTheme

class ClimaSettingsActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val settings = ClimaSettingsManager(this)

        setContent {
            LobitoTheme {
                ClimaSettingsScreen(
                    ttsInicial = settings.ttsActivo,
                    fahrenheitInicial = settings.unidadTemp == "F",
                    refreshMinInicial = settings.autoRefreshSegundos / 60,
                    onBack = { finish() },
                    onSave = { tts, fahrenheit, refreshMin ->
                        settings.ttsActivo = tts
                        settings.unidadTemp = if (fahrenheit) "F" else "C"
                        settings.autoRefreshSegundos = refreshMin * 60
                        val testRiesgo = settings.calcularRiesgoPersonalizado(32.0f)
                        Toast.makeText(
                            this,
                            "SICP: Manager sincronizado (Riesgo 32°C: $testRiesgo)",
                            Toast.LENGTH_LONG
                        ).show()
                        finish()
                    }
                )
            }
        }
    }
}
