package com.lobito.feature.chat

import android.app.ActivityManager
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.lifecycleScope
import com.lobito.core.ui.ArcProgressView
import com.lobito.core.ui.BaseActivity
import com.lobito.core.ui.MatrixRainView
import com.lobito.core.ui.theme.LobitoTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

private val Verde = Color(0xFF00FF88)
private const val T_USER = 0; private const val T_BOT = 1
private const val T_SYSTEM = 2; private const val T_ERROR = 3
private data class Line(val text: String, val type: Int)

@AndroidEntryPoint
class AIEngineerActivity : BaseActivity() {
    private val viewModel: AIEngineerViewModel by viewModels()
    private val lines = mutableStateListOf<Line>()
    private var cpuPct by mutableStateOf(40)
    private var ramPct by mutableStateOf(0)
    private var ramText by mutableStateOf("2.2GB")
    private var cpuArc: ArcProgressView? = null
    private var ramArc: ArcProgressView? = null
    private val ramHandler = Handler(Looper.getMainLooper())
    private val ramRunnable = object : Runnable {
        override fun run() { updateSystemStats(); ramHandler.postDelayed(this, 2000) }
    }

    private fun add(text: String, type: Int) { lines.add(Line(text, type)) }
    private fun updateLast(text: String) {
        val i = lines.indexOfLast { it.type == T_BOT }
        if (i >= 0) lines[i] = Line(text, T_BOT) else add(text, T_BOT)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        add(">>> LOBITO CORTEX INICIADO", T_SYSTEM)
        add(">>> Gemini Pro activo · RAG habilitado · DNA listo", T_SYSTEM)
        setContent { LobitoTheme { CortexScreen() } }
    }

    @Composable
    private fun CortexScreen() {
        var input by remember { mutableStateOf("") }
        var indexing by remember { mutableStateOf(false) }
        var muted by remember { mutableStateOf(false) }
        val listState = rememberLazyListState()

        LaunchedEffect(lines.size, lines.lastOrNull()?.text) {
            if (lines.isNotEmpty()) listState.animateScrollToItem(lines.size - 1)
        }
        LaunchedEffect(Unit) {
            launch { viewModel.isIndexing.collect { indexing = it
                if (it) add(">>> Procesando", T_BOT) } }
            launch { viewModel.isMuted.collect { muted = it } }
        }

        fun send() {
            val text = input.trim(); if (text.isEmpty()) return
            input = ""; add("$ $text", T_USER)
            viewModel.executeEngineeringCommand(text,
                onUpdate = { p -> runOnUiThread { updateLast(p) } },
                onComplete = { f -> runOnUiThread { updateLast(f) } })
        }

        Box(Modifier.fillMaxSize().background(Color.Black)) {
            AndroidView(factory = { MatrixRainView(it) },
                Modifier.fillMaxSize().alpha(0.2f))
            Column(Modifier.fillMaxSize()) {
                // Header
                Row(Modifier.fillMaxWidth().background(Color(0xAA000000)).padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("CPU", color = Verde, fontSize = 8.sp)
                        AndroidView(factory = { ArcProgressView(it).also { v -> cpuArc = v } },
                            Modifier.size(35.dp), update = { it.progress = cpuPct.toFloat() })
                        Text("$cpuPct%", color = Color.White, fontSize = 10.sp)
                    }
                    Row(Modifier.weight(2f), horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically) {
                        Text("狼 LOBITO CORTEX", color = Verde, fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        IconButton(onClick = { viewModel.toggleMute() },
                            Modifier.size(30.dp).alpha(if (muted) 0.4f else 1f)) {
                            Icon(painterResource(android.R.drawable.ic_btn_speak_now), "Toggle Voice", tint = Verde)
                        }
                    }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("RAM", color = Verde, fontSize = 8.sp)
                        AndroidView(factory = { ArcProgressView(it).also { v -> ramArc = v } },
                            Modifier.size(35.dp), update = { it.progress = ramPct.toFloat() })
                        Text(ramText, color = Color.White, fontSize = 10.sp)
                    }
                }
                // Terminal
                SelectionContainer(Modifier.weight(1f)) {
                    LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                        items(lines) { line ->
                            Text(line.text, fontFamily = FontFamily.Monospace, fontSize = 13.sp,
                                color = when (line.type) {
                                    T_USER -> Color(0xFF00BBFF); T_BOT -> Color(0xFFE0E0E0)
                                    T_SYSTEM -> Verde; T_ERROR -> Color(0xFFFF4444)
                                    else -> Color.White
                                },
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp))
                        }
                    }
                }
                // Input
                Column(Modifier.fillMaxWidth().background(Color(0xDD000000)).padding(8.dp)) {
                    TextField(input, { input = it }, modifier = Modifier.fillMaxWidth()
                        .heightIn(max = 120.dp).background(Color(0x2200FF88)),
                        placeholder = { Text("Terminal...", color = Color(0x4400FF88),
                            fontFamily = FontFamily.Monospace) },
                        textStyle = TextStyle(color = Verde, fontFamily = FontFamily.Monospace, fontSize = 14.sp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { send() }),
                        colors = TextFieldDefaults.colors(focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent))
                    Row(Modifier.fillMaxWidth().height(45.dp).padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        Boton("SEND", Verde, Color.Black, Modifier.weight(1f), enabled = !indexing) { send() }
                        Boton("PASTE", Color(0xFF0088FF), Color.White, Modifier.weight(1f)) {
                            val cb = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val text = cb.primaryClip?.getItemAt(0)?.text?.toString() ?: ""
                            if (text.isNotEmpty()) input = text
                            else Toast.makeText(this@AIEngineerActivity, "Portapapeles vacío", Toast.LENGTH_SHORT).show()
                        }
                        Boton("EXP", Color(0xFFFFCC00), Color.Black, Modifier.weight(1f)) {
                            add(">>> Exportando reporte DNA...", T_SYSTEM)
                            lifecycleScope.launch {
                                try {
                                    LobitoReportExporter.generateFullAudit(application)
                                    LobitoReportExporter.saveReportToPublicDownloads(applicationContext)
                                    add(">>> Reporte exportado a /storage/emulated/0/Lobito/", T_SYSTEM)
                                } catch (e: Exception) { add(">>> ERROR exportando: ${e.message}", T_ERROR) }
                            }
                        }
                        Boton("CLR", Color(0xFFFF4444), Color.White, Modifier.weight(1f)) {
                            lines.clear(); add(">>> Terminal limpiada", T_SYSTEM)
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun Boton(texto: String, fondo: Color, textoColor: Color,
                      modifier: Modifier, enabled: Boolean = true, onClick: () -> Unit) {
        Button(onClick, modifier.fillMaxHeight(), enabled = enabled,
            colors = ButtonDefaults.buttonColors(containerColor = fondo, contentColor = textoColor),
            contentPadding = PaddingValues(0.dp)) { Text(texto, fontSize = 10.sp) }
    }

    private fun updateSystemStats() {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo(); am.getMemoryInfo(info)
        val usedMb = (info.totalMem - info.availMem) / 1048576
        val totalMb = info.totalMem / 1048576
        ramPct = ((usedMb.toFloat() / totalMb) * 100).toInt()
        ramText = "${usedMb / 1024}GB"
        try {
            val stat = java.io.File("/proc/stat").readLines().firstOrNull() ?: ""
            val parts = stat.trim().split(" +".toRegex()).drop(1).take(7).map { it.toLong() }
            val idle = parts[3]; val total = parts.sum()
            cpuPct = if (total > 0) (100 - (idle * 100 / total)).toInt().coerceIn(0, 100) else 0
        } catch (_: Exception) { android.util.Log.w("Lobito", "Error no critico") }
    }

    override fun onResume() { super.onResume(); ramHandler.post(ramRunnable) }
    override fun onPause() { super.onPause(); ramHandler.removeCallbacks(ramRunnable) }
}
