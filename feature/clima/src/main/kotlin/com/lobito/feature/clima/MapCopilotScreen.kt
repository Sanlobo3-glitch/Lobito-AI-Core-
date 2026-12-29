package com.lobito.feature.clima

import com.lobito.core.ui.theme.LobitoColors

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import org.osmdroid.views.MapView

private val Fondo = LobitoColors.NavyDeep
private val Panel = LobitoColors.NavyCard
private val Acento = LobitoColors.CyanSoft
private val Texto = LobitoColors.IceText
private val Suave = LobitoColors.TextDim

@Composable
fun MapCopilotScreen(
    mapView: MapView,
    tel: SicpTelemetry?,
    lat: Double, lon: Double,
    estado: String, prediccion: String,
    pregunta: String,
    onPregunta: (String) -> Unit,
    onEnviar: () -> Unit, onMic: () -> Unit,
    onTts: () -> Unit, onCopiar: () -> Unit, onCompartir: () -> Unit
) {
    Column(Modifier.fillMaxSize().background(Fondo)) {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Chip("🌡", tel?.let { "${it.temperatura.toInt()}°" } ?: "--°")
            Chip("⛰", tel?.let { "${it.elevacion}m" } ?: "--m")
            Chip("🌧", tel?.let { "${it.precipitacion}mm" } ?: "0.0mm")
            Chip("💨", tel?.let { "${it.viento}m/s" } ?: "0.0m/s")
            Chip("⚠", tel?.riesgo ?: "--")
            Chip("📍", "%.4f, %.4f".format(lat, lon))
            Chip("📦", tel?.zonaAltitudinal ?: "SICP")
        }
        AndroidView(factory = { mapView }, modifier = Modifier.fillMaxWidth().weight(1f))
        Column(
            Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)).padding(12.dp)
        ) {
            Text(estado, color = Acento, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Box(Modifier.fillMaxWidth().heightIn(min = 72.dp, max = 150.dp).verticalScroll(rememberScrollState())) {
                Text(prediccion, color = Texto, fontSize = 14.sp)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onTts) { Text("🔊 Escuchar", color = Acento) }
                TextButton(onClick = onCopiar) { Text("📋 Copiar", color = Acento) }
                TextButton(onClick = onCompartir) { Text("↗ Compartir", color = Acento) }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = pregunta, onValueChange = onPregunta,
                    placeholder = { Text("Consulta científica...", color = Suave) },
                    modifier = Modifier.weight(1f), singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Texto, unfocusedTextColor = Texto,
                        focusedBorderColor = Acento, unfocusedBorderColor = Suave
                    )
                )
                IconButton(onClick = onMic) { Text("🎙", fontSize = 20.sp) }
                IconButton(onClick = onEnviar) { Text("➤", color = Acento, fontSize = 20.sp) }
            }
        }
    }
}

@Composable
private fun Chip(icono: String, valor: String) {
    Surface(color = Panel, shape = RoundedCornerShape(50)) {
        Text("$icono $valor", color = Texto, fontSize = 12.sp,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
    }
}
