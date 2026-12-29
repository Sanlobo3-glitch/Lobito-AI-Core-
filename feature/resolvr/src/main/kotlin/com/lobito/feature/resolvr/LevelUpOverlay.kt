package com.lobito.feature.resolvr

import com.lobito.core.ui.theme.LobitoColors

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val LobitoGold = LobitoColors.GoldSoft
private val LobitoBg   = LobitoColors.SurfaceNavy

@Composable
fun LevelUpOverlay(
    level: Int,
    title: String,
    onDismiss: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue    = 1f,
        animationSpec  = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness    = Spring.StiffnessMedium
        ),
        label = "levelUpScale"
    )

    LaunchedEffect(level) {
        delay(3500)
        onDismiss()
    }

    Box(
        modifier           = Modifier
            .fillMaxSize()
            .background(LobitoColors.Black60)
            .clickable { onDismiss() },
        contentAlignment   = Alignment.Center
    ) {
        Card(
            modifier  = Modifier
                .width(280.dp)
                .scale(scale)
                .clickable { /* consumir click */ },
            shape     = RoundedCornerShape(20.dp),
            colors    = CardDefaults.cardColors(containerColor = LobitoBg),
            border    = BorderStroke(2.dp, LobitoGold),
            elevation = CardDefaults.cardElevation(16.dp)
        ) {
            Column(
                modifier              = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                horizontalAlignment   = Alignment.CenterHorizontally
            ) {
                Text(text = "⭐", fontSize = 48.sp)

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text          = "¡NIVEL ALCANZADO!",
                    color         = LobitoGold,
                    fontSize      = 12.sp,
                    fontWeight    = FontWeight.Bold,
                    letterSpacing = 2.sp
                )

                Text(
                    text       = level.toString(),
                    color      = Color.White,
                    fontSize   = 72.sp,
                    fontWeight = FontWeight.Black,
                    lineHeight = 72.sp
                )

                Text(
                    text       = title,
                    color      = LobitoGold,
                    fontSize   = 20.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign  = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick  = onDismiss,
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    colors   = ButtonDefaults.buttonColors(containerColor = LobitoGold),
                    shape    = RoundedCornerShape(22.dp)
                ) {
                    Text(
                        text          = "CONTINUAR",
                        color         = LobitoColors.BgBlack,
                        fontWeight    = FontWeight.Black,
                        letterSpacing = 1.sp
                    )
                }
            }
        }
    }
}
