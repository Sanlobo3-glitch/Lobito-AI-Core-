package com.lobito.core.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.lobito.core.network.LobitoHttpClient
import com.lobito.core.ui.theme.LobitoTheme
import com.lobito.core.utils.LobitoConfig
import com.lobito.core.utils.LocaleHelper
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

private val Violeta = Color(0xFF8A2BE2)

class AiAssistantDialog(
    context: Context,
    private val webContent: String
) : BottomSheetDialog(context), TextToSpeech.OnInitListener {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var lastQuery = ""
    private var tts: TextToSpeech? = null
    private var currentFullText = ""
    private var responseText by mutableStateOf("Analizando...")
    private var loading by mutableStateOf(false)
    private var showRetry by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(context, this)
        val composeView = ComposeView(context).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            (context as? ComponentActivity)?.let { act ->
                setViewTreeLifecycleOwner(act)
                setViewTreeViewModelStoreOwner(act)
                setViewTreeSavedStateRegistryOwner(act)
            }
            setContent { LobitoTheme { Contenido() } }
        }
        setContentView(composeView)
        performAnalysis("Haz un resumen breve y claro de este contenido web.")
    }

    @Composable
    private fun Contenido() {
        var input by remember { mutableStateOf("") }
        val scroll = rememberScrollState()
        LaunchedEffect(responseText) { scroll.animateScrollTo(scroll.maxValue) }
        Surface(Modifier.fillMaxWidth().padding(8.dp), shape = RoundedCornerShape(28.dp),
            color = Color.White, shadowElevation = 12.dp) {
            Column(Modifier.height(550.dp).padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Asistente LAI", Modifier.weight(1f), fontWeight = FontWeight.Bold,
                        color = Color(0xFF1A1A1A), fontSize = 18.sp)
                    Icono(R.drawable.ic_volume_up, Violeta) {
                        if (currentFullText.isNotEmpty())
                            tts?.speak(currentFullText, TextToSpeech.QUEUE_FLUSH, null, "LobitoTTS")
                    }
                    Icono(R.drawable.ic_copy, Violeta) {
                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cb.setPrimaryClip(ClipData.newPlainText("Lobito AI", currentFullText))
                        Toast.makeText(context, "Copiado al portapapeles", Toast.LENGTH_SHORT).show()
                    }
                    Icono(R.drawable.ic_share, Violeta) {
                        context.startActivity(Intent.createChooser(
                            Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"; putExtra(Intent.EXTRA_TEXT, currentFullText)
                            }, "Compartir con Lobito"))
                    }
                    Icono(R.drawable.ic_close, Color(0xFFD32F2F)) { dismiss() }
                }
                if (loading) LinearProgressIndicator(Modifier.fillMaxWidth(), color = Violeta)
                if (showRetry) Button({ performAnalysis(lastQuery) },
                    Modifier.align(Alignment.CenterHorizontally).height(36.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6200EE)),
                    shape = RoundedCornerShape(20.dp)) { Text("Reintentar", fontSize = 12.sp) }
                SelectionContainer(Modifier.weight(1f).padding(vertical = 8.dp)) {
                    Text(responseText, Modifier.fillMaxSize().verticalScroll(scroll),
                        color = Color(0xFF333333), fontSize = 15.sp, lineHeight = 19.sp)
                }
                Row(Modifier.fillMaxWidth()
                    .background(Color(0xFFF5F5F5), RoundedCornerShape(24.dp)).padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    TextField(input, { input = it }, Modifier.weight(1f),
                        placeholder = { Text("Pregunta a Lobito...") },
                        textStyle = TextStyle(color = Color.Black, fontSize = 15.sp),
                        colors = TextFieldDefaults.colors(focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent))
                    IconButton(onClick = {
                        val query = input.trim()
                        if (query.isNotEmpty()) {
                            input = ""; responseText += "\n\n● Tú: $query\n"
                            performAnalysis(query)
                        }
                    }, Modifier.size(44.dp)) {
                        Icon(painterResource(R.drawable.ic_send), null, tint = Color(0xFFA070FF))
                    }
                }
            }
        }
    }

    @Composable
    private fun Icono(res: Int, tint: Color, onClick: () -> Unit) {
        IconButton(onClick, Modifier.size(32.dp)) {
            Icon(painterResource(res), null, tint = tint)
        }
    }

    private fun performAnalysis(query: String) {
        lastQuery = query; loading = true; showRetry = false; currentFullText = ""
        scope.launch {
            try {
                val prompt = "${LobitoConfig.SYSTEM_INSTRUCTION}\n\nContenido web:\n${webContent.take(3000)}\n\nPregunta: $query"
                val body = JSONObject().apply {
                    put("contents", JSONArray().apply {
                        put(JSONObject().apply {
                            put("role", "user")
                            put("parts", JSONArray().apply {
                                put(JSONObject().apply { put("text", prompt as String) })
                            })
                        })
                    })
                }.toString()
                val response = withContext(Dispatchers.IO) {
                    LobitoHttpClient.postAdvanced(context, body, LobitoConfig.MODEL_CHAT)
                }
                val text = try {
                    JSONObject(response).getJSONArray("candidates").getJSONObject(0)
                        .getJSONObject("content").getJSONArray("parts").getJSONObject(0)
                        .getString("text")
                } catch (e: Exception) { "No se pudo analizar la página." }
                loading = false; currentFullText = text
                text.forEach { char -> responseText += char; delay(8) }
            } catch (e: Exception) {
                loading = false; showRetry = true
                responseText += "\n[Error de conexión. Reintenta]\n"
            }
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS)
            tts?.language = Locale(LocaleHelper.getLanguage(context))
    }

    override fun onStop() {
        scope.cancel(); tts?.stop(); tts?.shutdown(); super.onStop()
    }
}
