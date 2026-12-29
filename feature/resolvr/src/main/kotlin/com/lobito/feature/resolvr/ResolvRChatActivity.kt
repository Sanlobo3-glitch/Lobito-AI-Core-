package com.lobito.feature.resolvr

import com.lobito.core.ui.theme.LobitoColors

import com.lobito.core.ui.theme.LobitoTheme

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import dagger.hilt.android.AndroidEntryPoint
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@AndroidEntryPoint
class ResolvRChatActivity : ComponentActivity() {
    private val viewModel: ResolvRChatViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            LobitoTheme(darkTheme = true) {
            ResolvRChatScreen(viewModel = viewModel, onBack = { finish() })
                    }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResolvRChatScreen(viewModel: ResolvRChatViewModel, onBack: () -> Unit) {
    val messages by viewModel.messages.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val lobitoGold = LobitoColors.GoldSoft
    val lobitoBg = LobitoColors.BgBlack
    val lobitoSurface = LobitoColors.BgDeep
    val lobitoBorder = LobitoColors.SurfaceCard2

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(lobitoBg)
    ) {
        // Barra Superior - Material 3 Experimental corregido con OptIn
        TopAppBar(
            title = { 
                Text(
                    text = "AUDITORÍA DE CASOS IA", 
                    color = Color.White, 
                    fontSize = 15.sp, 
                    fontWeight = FontWeight.Bold
                ) 
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = lobitoSurface),
            navigationIcon = {
                TextButton(onClick = onBack) {
                    Text("◀ VOLVER", color = lobitoGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        )

        // Cuerpo del chat
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(messages) { msg ->
                val alignment = if (msg.isUser) Alignment.End else Alignment.Start
                val bgBubble = if (msg.isUser) LobitoColors.SurfaceCard else LobitoColors.Surface233
                val textResponseColor = if (msg.isUser) Color.White else LobitoColors.GrayLight
                val borderStroke = if (msg.isUser) lobitoGold.copy(alpha = 0.3f) else lobitoBorder

                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = alignment) {
                    Surface(
                        color = bgBubble,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, borderStroke),
                        modifier = Modifier.widthIn(max = 300.dp)
                    ) {
                        Text(
                            text = msg.text,
                            color = textResponseColor,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            if (isLoading) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Start
                    ) {
                        CircularProgressIndicator(color = lobitoGold, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Lobito analizando el riesgo...", color = LobitoColors.TextMuted, fontSize = 12.sp)
                    }
                }
            }
        }

        // Entrada de Texto Inferior
        Surface(
            color = lobitoSurface,
            border = BorderStroke(1.dp, lobitoBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("Escribe tu conflicto aquí...", color = LobitoColors.TextMuted, fontSize = 13.sp) },
                    modifier = Modifier.weight(1f),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = LobitoColors.SurfaceCard,
                        unfocusedContainerColor = LobitoColors.SurfaceCard,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    shape = RoundedCornerShape(8.dp),
                    maxLines = 3
                )
                
                Spacer(modifier = Modifier.width(8.dp))
                
                Button(
                    onClick = {
                        if (inputText.isNotBlank()) {
                            viewModel.sendMessage(inputText)
                            inputText = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = lobitoGold),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text("ENVIAR", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
