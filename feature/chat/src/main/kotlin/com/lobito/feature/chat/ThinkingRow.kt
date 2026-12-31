package com.lobito.feature.chat
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun ThinkingRow(monitor: Boolean) {
    val frases = if (monitor) listOf("Buscando en la web", "Leyendo fuentes", "Verificando datos")
        else listOf("Pensando", "Analizando", "Escribiendo tu respuesta")
    var i by remember { mutableIntStateOf(0) }
    var dots by remember { mutableIntStateOf(1) }
    LaunchedEffect(monitor) { while (true) { delay(2200); i = (i + 1) % frases.size } }
    LaunchedEffect(Unit) { while (true) { delay(400); dots = dots % 3 + 1 } }
    Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 16.dp, top = 6.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        LobitoOrb(active = true, modifier = Modifier.size(48.dp))
        Spacer(Modifier.width(10.dp))
        Column {
            Text("LOBITO AI", color = Color(0xFF6A3DF0), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
            Text(frases[i] + ".".repeat(dots), color = Color(0xFF55555F), fontSize = 15.sp)
        }
    }
}
