package com.lobito.feature.clima

import com.lobito.core.ui.theme.LobitoColors
import com.lobito.core.ui.R as CoreR

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class ClimaUiState(
    val ciudad: String = "⟳ SINCRONIZANDO CORE...",
    val sincronizando: Boolean = true,
    val temp: String = "--°",
    val desc: String = "ESTADO: ESCANEANDO",
    val lat: String = "0.000000",
    val lon: String = "0.000000",
    val riesgo: String = "CALCULANDO",
    val hum: String = "--%",
    val lluvia: String = "0.0 mm",
    val viento: String = "0.0 m/s",
    val elevacion: String = "⟳ consultando..."
)

private val Bg = LobitoColors.BlackPure
private val Cyan = LobitoColors.CyanNeon
private val Card = LobitoColors.BlackSoft
private val Card2 = LobitoColors.GithubDark
private val Blanco80 = LobitoColors.White80

@Composable
fun ClimaScreen(state: ClimaUiState, onSettings: () -> Unit, onMapa: () -> Unit) {
    val transicion = rememberInfiniteTransition(label = "pulse")
    val pulso by transicion.animateFloat(
        initialValue = 1f, targetValue = 0.3f,
        animationSpec = infiniteRepeatable(tween(500), RepeatMode.Reverse),
        label = "alpha"
    )
    Column(Modifier.fillMaxSize().background(Bg).padding(24.dp)) {
        Box(Modifier.fillMaxWidth().padding(top = 16.dp)) {
            Text("SICP // LOBITO AI CORE", color = Cyan, fontSize = 11.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 3.sp,
                textAlign = TextAlign.Center, modifier = Modifier.align(Alignment.Center))
            IconButton(onClick = onSettings, modifier = Modifier.align(Alignment.CenterEnd)) {
                Icon(painterResource(CoreR.drawable.ic_bolt), "Configuración SICP",
                    tint = Cyan, modifier = Modifier.size(24.dp))
            }
        }
        Text(state.ciudad, color = Blanco80, fontSize = 13.sp, fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                .alpha(if (state.sincronizando) pulso else 1f))

        Column(Modifier.weight(1f).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center) {
            Text(state.temp, color = Color.White, fontSize = 110.sp, fontWeight = FontWeight.Thin)
            Text(state.desc, color = Blanco80, fontSize = 14.sp, letterSpacing = 1.sp)
        }

        Fila2 { Celda("LAT", state.lat, Modifier.weight(1f)); Celda("LON", state.lon, Modifier.weight(1f)) }
        Fila2 {
            Celda("RIESGO", state.riesgo, Modifier.weight(1f), colorValor = when {
                state.riesgo.contains("ALTO") -> LobitoColors.RedNeon
                state.riesgo.contains("MEDIO") -> LobitoColors.YellowNeon
                else -> Cyan
            })
            Celda("HUMEDAD", state.hum, Modifier.weight(1f))
        }
        Fila2 { Celda("LLUVIA (1H)", state.lluvia, Modifier.weight(1f)); Celda("VIENTO", state.viento, Modifier.weight(1f)) }

        Row(Modifier.fillMaxWidth().padding(2.dp).background(Card2).padding(10.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text("▲ ELEVACIÓN  ", color = Cyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Text(state.elevacion, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
        Row(Modifier.fillMaxWidth().padding(2.dp).background(Card2)
                .clickable { onMapa() }.padding(4.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(android.R.drawable.ic_menu_mapmode), "Ver mapa SICP",
                tint = Cyan, modifier = Modifier.size(48.dp).padding(12.dp))
            Text("VER MAPA SICP", color = Cyan, fontSize = 12.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun Fila2(content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth(), content = content)
}

@Composable
private fun Celda(titulo: String, valor: String, modifier: Modifier, colorValor: Color = Color.White) {
    Column(modifier.padding(2.dp).background(Card).padding(10.dp)) {
        Text(titulo, color = Cyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        Text(valor, color = colorValor, fontSize = 14.sp)
    }
}
