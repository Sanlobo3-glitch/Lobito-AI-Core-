package com.lobito.feature.resolvr

import com.lobito.core.ui.theme.LobitoColors

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lobito.core.database.CaseEntity
import com.lobito.core.utils.ProfileManager

private val LobitoGold    = LobitoColors.GoldSoft
private val LobitoBg      = LobitoColors.BgBlack
private val LobitoSurface = LobitoColors.BgDeep

@Composable
fun ResolvRScreen(
    cases: List<CaseEntity>,
    totalXP: Int,
    onDeleteCase: (Long) -> Unit,
    onLaunchChat: () -> Unit
) {
    val context      = LocalContext.current
    val operatorName = ProfileManager.getUserName(context).ifBlank { "Usuario Core" }

    var selectedCase by remember { mutableStateOf<CaseEntity?>(null) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick        = onLaunchChat,
                containerColor = LobitoGold,
                contentColor   = Color.Black,
                shape          = RoundedCornerShape(14.dp),
                modifier       = Modifier.padding(bottom = 16.dp, end = 8.dp)
            ) {
                Row(
                    modifier          = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "💬 AUDITAR CASO", fontSize = 12.sp, fontWeight = FontWeight.Black)
                }
            }
        },
        containerColor = LobitoBg
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(LobitoBg)
        ) {
            // ── Header ────────────────────────────────────────────
            Surface(color = LobitoSurface) {
                ResolvRHeader(
                    operatorName = operatorName,
                    totalXP      = totalXP
                )
            }

            // ── Lista de casos ────────────────────────────────────
            LazyColumn(
                modifier      = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 16.dp, bottom = 80.dp)
            ) {
                item {
                    Row(
                        modifier              = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment     = Alignment.CenterVertically
                    ) {
                        Text(text = "Casos de Resolución", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(text = "ID: lobito_progress_active", color = LobitoColors.TextMuted, fontSize = 11.sp)
                    }
                }

                items(cases) { case ->
                    ResolvRCaseCard(
                        case    = case,
                        onClick = { selectedCase = case }
                    )
                }
            }
        }

        // ── Diálogo detalle ───────────────────────────────────────
        selectedCase?.let { case ->
            ResolvRCaseDialog(
                case      = case,
                onDismiss = { selectedCase = null },
                onDelete  = onDeleteCase
            )
        }
    }
}
