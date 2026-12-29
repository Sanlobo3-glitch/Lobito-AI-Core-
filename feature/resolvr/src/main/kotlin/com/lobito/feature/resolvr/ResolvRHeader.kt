package com.lobito.feature.resolvr

import com.lobito.core.ui.theme.LobitoColors

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val LobitoGold   = LobitoColors.GoldSoft
private val LobitoBorder = LobitoColors.SurfaceCard2

@Composable
fun ResolvRHeader(
    operatorName: String,
    totalXP: Int
) {
    val currentLevel    = (totalXP / 500) + 1
    val progressInLevel = totalXP % 500

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp)
    ) {
        Row(
            modifier            = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment   = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text       = "OPERADOR CORE",
                    color      = LobitoColors.TextMuted,
                    fontSize   = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text       = operatorName,
                    color      = Color.White,
                    fontSize   = 20.sp,
                    fontWeight = FontWeight.Black
                )
            }

            Surface(
                color  = LobitoGold.copy(alpha = 0.15f),
                shape  = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, LobitoGold.copy(alpha = 0.4f))
            ) {
                Text(
                    text     = "LVL $currentLevel",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    color    = LobitoGold,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        LinearProgressIndicator(
            progress   = { progressInLevel.toFloat() / 500f },
            modifier   = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
            color      = LobitoGold,
            trackColor = LobitoBorder
        )

        Row(
            modifier              = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = "$totalXP XP Totales", color = LobitoColors.TextMuted, fontSize = 11.sp)
            Text(text = "${500 - progressInLevel} XP para LVL ${currentLevel + 1}", color = LobitoColors.TextMuted, fontSize = 11.sp)
        }
    }
}
