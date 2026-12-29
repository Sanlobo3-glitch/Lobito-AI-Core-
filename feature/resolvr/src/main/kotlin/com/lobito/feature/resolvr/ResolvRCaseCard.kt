package com.lobito.feature.resolvr

import com.lobito.core.ui.theme.LobitoColors

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import com.lobito.core.database.CaseEntity

private val LobitoBorder = LobitoColors.SurfaceCard2
private val LobitoGold   = LobitoColors.GoldSoft

@Composable
fun ResolvRCaseCard(
    case: CaseEntity,
    onClick: () -> Unit
) {
    val severityColor = when (case.riskLevel) {
        "Crítico" -> LobitoColors.RedAlert
        "Alto"    -> LobitoColors.RedSoft
        "Medio"   -> LobitoColors.GoldSoft
        else      -> LobitoColors.GreenSoft
    }
    val severityIcon = when (case.riskLevel) {
        "Crítico" -> "🚨"
        "Alto"    -> "⚖️"
        "Medio"   -> "💰"
        else      -> "🛡️"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clickable { onClick() },
        shape  = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = LobitoColors.SurfaceCard),
        border = BorderStroke(1.dp, LobitoBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(severityColor.copy(alpha = 0.15f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = severityIcon, fontSize = 18.sp)
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = case.title,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            color = severityColor.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = case.riskLevel.uppercase(),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                color = severityColor,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = severityColor.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "CASO IA",
                                color = severityColor,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(text = "⏱ Sincronizado", color = LobitoColors.TextMuted, fontSize = 11.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LinearProgressIndicator(
                progress   = 0.65f,
                modifier   = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                color      = severityColor,
                trackColor = LobitoBorder
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = "Análisis completo listo", color = LobitoColors.TextMuted, fontSize = 11.sp)
                Text(text = "+250 XP", color = LobitoGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
