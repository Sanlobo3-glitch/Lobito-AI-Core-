package com.lobito.feature.chat
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val Violeta = Color(0xFF6A3DF0)
private val Magenta = Color(0xFFB14BF4)
private val Cian = Color(0xFF38BDF8)
private val Rosa = Color(0xFFF472B6)

@Composable
fun LobitoOrb(active: Boolean, modifier: Modifier = Modifier) {
    var t by remember { mutableFloatStateOf(0f) }
    var speed by remember { mutableFloatStateOf(0.6f) }
    LaunchedEffect(active) {
        while (true) {
            val target = if (active) 3.2f else 0.6f
            speed += (target - speed) * 0.04f
            t += speed
            delay(16)
        }
    }
    Canvas(modifier) {
        val c = center
        val r = size.minDimension / 2f
        val breath = 1f + 0.03f * sin(t * 0.045f)
        val glow = if (active) 0.55f else 0.32f
        // Halo exterior que respira
        drawCircle(Brush.radialGradient(listOf(Violeta.copy(alpha = glow), Magenta.copy(alpha = glow * 0.35f), Color.Transparent), c, r), r * breath, c)
        // Anillos orbitales punteados
        rotate(t * 0.55f, c) {
            drawCircle(Cian.copy(alpha = .55f), r * 0.86f, c, style = Stroke(r * 0.012f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(r * 0.05f, r * 0.035f))))
        }
        rotate(-t * 0.38f, c) {
            drawCircle(Magenta.copy(alpha = .5f), r * 0.74f, c, style = Stroke(r * 0.014f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(r * 0.012f, r * 0.045f))))
        }
        // Arcos de energia
        rotate(t * 1.15f, c) {
            drawArc(Brush.sweepGradient(listOf(Color.Transparent, Cian, Color.Transparent)), -40f, 130f, false, Offset(c.x - r * 0.66f, c.y - r * 0.66f), Size(r * 1.32f, r * 1.32f), style = Stroke(r * 0.028f, cap = StrokeCap.Round))
        }
        rotate(-t * 0.9f, c) {
            drawArc(Brush.sweepGradient(listOf(Color.Transparent, Rosa, Color.Transparent)), 120f, 110f, false, Offset(c.x - r * 0.60f, c.y - r * 0.60f), Size(r * 1.20f, r * 1.20f), style = Stroke(r * 0.024f, cap = StrokeCap.Round))
        }
        // Nucleo vivo
        val coreR = r * 0.50f * breath
        drawCircle(Brush.radialGradient(listOf(Color.White, Color(0xFFC4B5FD), Violeta, Color(0xFF2E1065)), Offset(c.x - coreR * 0.35f, c.y - coreR * 0.4f), coreR * 1.55f), coreR, c)
        // Remolinos internos
        rotate(t * 1.6f, c) {
            drawArc(Color.White.copy(alpha = .65f), 0f, 95f, false, Offset(c.x - coreR * 0.68f, c.y - coreR * 0.68f), Size(coreR * 1.36f, coreR * 1.36f), style = Stroke(r * 0.02f, cap = StrokeCap.Round))
            drawArc(Cian.copy(alpha = .8f), 180f, 70f, false, Offset(c.x - coreR * 0.68f, c.y - coreR * 0.68f), Size(coreR * 1.36f, coreR * 1.36f), style = Stroke(r * 0.02f, cap = StrokeCap.Round))
        }
        rotate(-t * 2.1f, c) {
            drawArc(Magenta.copy(alpha = .75f), 40f, 80f, false, Offset(c.x - coreR * 0.42f, c.y - coreR * 0.42f), Size(coreR * 0.84f, coreR * 0.84f), style = Stroke(r * 0.018f, cap = StrokeCap.Round))
        }
        // Brillo especular
        drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = .95f), Color.Transparent), Offset(c.x - coreR * 0.38f, c.y - coreR * 0.45f), coreR * 0.42f), coreR * 0.42f, Offset(c.x - coreR * 0.38f, c.y - coreR * 0.45f))
        // Particulas orbitando
        for (i in 0 until 16) {
            val orbit = r * (0.70f + (i % 4) * 0.07f)
            val dir = if (i % 2 == 0) 1f else -1f
            val ang = (t * dir * (0.7f + (i % 5) * 0.22f) + i * 47f) * PI.toFloat() / 180f
            val p = Offset(c.x + orbit * cos(ang), c.y + orbit * sin(ang) * 0.96f)
            val tw = 0.45f + 0.55f * (0.5f + 0.5f * sin(t * 0.12f + i * 1.7f))
            val col = listOf(Cian, Magenta, Rosa, Color.White)[i % 4]
            drawCircle(col.copy(alpha = tw * 0.35f), r * 0.035f, p)
            drawCircle(col.copy(alpha = tw), r * 0.014f, p)
        }
    }
}
