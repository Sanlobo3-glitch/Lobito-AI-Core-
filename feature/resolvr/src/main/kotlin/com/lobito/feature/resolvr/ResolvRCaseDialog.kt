package com.lobito.feature.resolvr

import com.lobito.core.ui.theme.LobitoColors

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lobito.core.database.CaseEntity

private val LobitoGold = LobitoColors.GoldSoft

@Composable
fun ResolvRCaseDialog(
    case: CaseEntity,
    onDismiss: () -> Unit,
    onDelete: (Long) -> Unit
) {
    val severityColor = when (case.riskLevel) {
        "Crítico" -> LobitoColors.RedAlert
        "Alto"    -> LobitoColors.RedSoft
        "Medio"   -> LobitoColors.GoldSoft
        else      -> LobitoColors.GreenSoft
    }

    AlertDialog(
        onDismissRequest  = onDismiss,
        containerColor    = LobitoColors.BgDeep,
        textContentColor  = Color.White,
        titleContentColor = Color.White,
        shape             = RoundedCornerShape(16.dp),
        tonalElevation    = 8.dp,
        title = {
            Text(text = case.title, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        },
        text = {
            LazyColumn(
                modifier            = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "Nivel de Riesgo: ", color = LobitoColors.TextMuted, fontSize = 13.sp)
                        Surface(
                            color = severityColor.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text     = case.riskLevel.uppercase(),
                                color    = severityColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                item {
                    Column {
                        Text(
                            text       = "DIAGNÓSTICO DE IA",
                            color      = severityColor,
                            fontSize   = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(LobitoColors.SurfaceCard, RoundedCornerShape(8.dp))
                                .padding(10.dp)
                        ) {
                            Text(text = case.diagnosis, color = Color.White, fontSize = 13.sp, lineHeight = 18.sp)
                        }
                    }
                }

                item {
                    Column {
                        Text(
                            text       = "PLAN DE ACCIÓN RECOMENDADO",
                            color      = LobitoColors.GreenSoft,
                            fontSize   = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(LobitoColors.SurfaceCard, RoundedCornerShape(8.dp))
                                .padding(10.dp)
                        ) {
                            Text(
                                text       = case.recommendation,
                                color      = LobitoColors.GrayLight,
                                fontSize   = 13.sp,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "ENTENDIDO", color = LobitoGold, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = { onDelete(case.id); onDismiss() }) {
                Text(text = "ELIMINAR CASO", color = LobitoColors.RedAlert)
            }
        }
    )
}
