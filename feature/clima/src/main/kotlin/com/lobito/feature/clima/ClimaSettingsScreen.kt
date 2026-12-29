package com.lobito.feature.clima

import com.lobito.core.ui.theme.LobitoColors
import com.lobito.core.ui.R as CoreR

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val SicpBg = LobitoColors.BlackPure
private val SicpCyan = LobitoColors.CyanNeon
private val SicpCard = LobitoColors.GithubDark
private val SicpField = LobitoColors.White10

@Composable
fun ClimaSettingsScreen(
    ttsInicial: Boolean,
    fahrenheitInicial: Boolean,
    refreshMinInicial: Int,
    onBack: () -> Unit,
    onSave: (tts: Boolean, fahrenheit: Boolean, refreshMin: Int) -> Unit
) {
    var tts by remember { mutableStateOf(ttsInicial) }
    var fahrenheit by remember { mutableStateOf(fahrenheitInicial) }
    var refresh by remember { mutableStateOf(refreshMinInicial.toString()) }
    // TODO: en el XML existian pero nunca se guardaban. Se mantienen visuales.
    var umbralMedio by remember { mutableStateOf("") }
    var umbralAlto by remember { mutableStateOf("") }

    Column(
        Modifier.fillMaxSize().background(SicpBg).padding(24.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(painterResource(CoreR.drawable.ic_back), null, tint = SicpCyan, modifier = Modifier.size(24.dp))
            }
            Text(
                "SICP CORE SETTINGS", color = SicpCyan, fontSize = 12.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 2.sp,
                textAlign = TextAlign.Center, modifier = Modifier.weight(1f)
            )
            IconButton(onClick = {
                onSave(tts, fahrenheit, refresh.toIntOrNull() ?: 15)
            }) {
                Icon(painterResource(CoreR.drawable.ic_bolt), null, tint = SicpCyan, modifier = Modifier.size(24.dp))
            }
        }

        Column(Modifier.verticalScroll(rememberScrollState())) {
            Seccion("INTELIGENCIA DE VOZ")
            FilaSwitch("Alertas Lobito AI", tts) { tts = it }

            Seccion("UMBRALES DE RIESGO SICP (°C)")
            FilaNumero("Riesgo Medio:", umbralMedio, decimal = true) { umbralMedio = it }
            FilaNumero("Riesgo Alto:", umbralAlto, decimal = true) { umbralAlto = it }

            Seccion("MOTOR DE DATOS")
            FilaSwitch("Unidades Fahrenheit", fahrenheit) { fahrenheit = it }
            FilaNumero("Refresco GPS (min):", refresh, decimal = false) { refresh = it }
        }
    }
}

@Composable
private fun Seccion(texto: String) {
    Text(texto, color = SicpCyan, fontSize = 9.sp,
        modifier = Modifier.padding(top = 24.dp, bottom = 4.dp))
}

@Composable
private fun FilaSwitch(texto: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(SicpCard).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(texto, color = Color.White, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun FilaNumero(texto: String, valor: String, decimal: Boolean, onChange: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(top = 4.dp).background(SicpCard).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(texto, color = Color.White, modifier = Modifier.weight(1f))
        TextField(
            value = valor, onValueChange = onChange,
            modifier = Modifier.width(70.dp),
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number
            ),
            colors = TextFieldDefaults.colors(
                focusedTextColor = SicpCyan, unfocusedTextColor = SicpCyan,
                focusedContainerColor = SicpField, unfocusedContainerColor = SicpField,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent
            )
        )
    }
}
