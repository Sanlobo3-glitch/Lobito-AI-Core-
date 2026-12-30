package com.lobito.feature.chat

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.webkit.WebView
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.lobito.core.ai.LobitoAIRouter
import com.lobito.core.ui.theme.LobitoTheme
import com.lobito.core.utils.IntelligenceParser
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@AndroidEntryPoint
class VoiceCallActivity : AppCompatActivity() {
    private val viewModel: AIChatViewModel by viewModels()
    private val mainHandler = Handler(Looper.getMainLooper())
    private lateinit var statusController: VoiceCallStatusController
    private lateinit var ttsController: VoiceCallTtsController
    private lateinit var speechController: VoiceCallSpeechController
    private lateinit var webSearchController: VoiceCallWebSearchController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        // Views que los controladores manipulan, creadas en código (sin XML)
        val txtStatus = TextView(this).apply {
            text = "Conectado"; setTextColor(AndroidColor.parseColor("#BB86FC"))
            textSize = 19f; typeface = android.graphics.Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
        }
        val pulseView = ImageView(this).apply {
            setImageResource(com.lobito.core.ui.R.drawable.lobito_central)
            setColorFilter(AndroidColor.parseColor("#BB86FC")); alpha = 0.85f
        }
        val txtTranscript = TextView(this).apply {
            text = "..."; setTextColor(AndroidColor.parseColor("#99FFFFFF"))
            textSize = 17f; gravity = Gravity.CENTER; setPadding(0, 0, 0, 0)
        }
        val ghostWebView = WebView(this)
        val cardGhostMonitor = FrameLayout(this).apply {
            setBackgroundColor(AndroidColor.parseColor("#1E1E24")); setPadding(4, 4, 4, 4)
            visibility = View.GONE
            addView(ghostWebView, FrameLayout.LayoutParams(-1, -1))
        }

        val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        statusController = VoiceCallStatusController(txtStatus, pulseView, audioManager)
        ttsController = VoiceCallTtsController(this, txtTranscript, statusController) { startListening() }
        speechController = VoiceCallSpeechController(this, txtTranscript, statusController) { dispatchVoiceMessage(it) }
        webSearchController = VoiceCallWebSearchController(
            ghostWebView, cardGhostMonitor, statusController,
            onScrapingDone = { data -> viewModel.processScrapedData(data) },
            onSearchTimeout = { viewModel.sendMessage(webSearchController.pendingUserText, isGemini3 = false) }
        )

        setContent {
            LobitoTheme {
                Box(Modifier.fillMaxSize().background(Color(0xFF0A0A0F))) {
                    Box(Modifier.size(200.dp).align(Alignment.Center)
                        .alpha(0.2f).background(Color(0xFFBB86FC), CircleShape))
                    AndroidView(factory = { pulseView },
                        Modifier.size(160.dp).align(Alignment.Center))
                    Column(Modifier.align(Alignment.TopCenter).padding(top = 60.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("LOBITO AI VOICE", color = Color.White, fontSize = 12.sp,
                            fontWeight = FontWeight.Bold, letterSpacing = 3.sp,
                            modifier = Modifier.alpha(0.5f))
                        AndroidView(factory = { txtStatus }, Modifier.padding(top = 10.dp))
                    }
                    AndroidView(factory = { txtTranscript },
                        Modifier.fillMaxWidth().align(Alignment.BottomCenter)
                            .padding(bottom = 170.dp, start = 32.dp, end = 32.dp))
                    AndroidView(factory = { cardGhostMonitor },
                        Modifier.fillMaxWidth().height(320.dp).align(Alignment.BottomCenter))
                    IconButton(onClick = { finish() },
                        Modifier.align(Alignment.TopEnd).padding(16.dp).size(48.dp)) {
                        Icon(painterResource(android.R.drawable.ic_menu_close_clear_cancel),
                            null, tint = Color.White)
                    }
                    FloatingActionButton(onClick = { finish() },
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 64.dp),
                        containerColor = Color(0xFFFF4444), contentColor = Color.White,
                        shape = CircleShape) {
                        Icon(painterResource(android.R.drawable.ic_menu_call), null,
                            Modifier.rotate(135f))
                    }
                }
            }
        }

        webSearchController.setup()
        ttsController.init()
        observeViewModel()
        checkPermissions()
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            viewModel.isLoading.collectLatest { loading ->
                if (loading) {
                    if (!webSearchController.isWebSearchPending) {
                        val offline = !LobitoAIRouter.isNetworkAvailable(this@VoiceCallActivity)
                        statusController.setStatus(
                            if (offline) "🤖 IA local pensando..." else "Lobito pensando...", 1.5f)
                    }
                } else {
                    val lastMsg = viewModel.messages.value.lastOrNull { !it.isUser }
                    if (lastMsg != null) {
                        if (lastMsg.text == "LOBITO_ERROR_RETRY") {
                            statusController.setStatus("Error de conexión. Reintentando...", 1.0f)
                            mainHandler.postDelayed({ startListening() }, 2000)
                        } else ttsController.speak(lastMsg.text)
                    } else if (!webSearchController.isWebSearchPending) {
                        statusController.setStatus("En espera", 1.0f)
                    }
                }
            }
        }
    }

    private fun dispatchVoiceMessage(rawText: String) {
        val (text, flagG3, _) = IntelligenceParser.extractFlags(rawText)
        val cmd = IntelligenceParser.parseCommand(text)
        if (cmd?.startsWith("action_web_search:") == true && LobitoAIRouter.isNetworkAvailable(this)) {
            val query = cmd.substringAfter("action_web_search:").trim()
            viewModel.saveUserMessageOnly(text)
            webSearchController.startSearch(query, text)
        } else viewModel.sendMessage(text, isGemini3 = flagG3, isHidden = false)
    }

    private fun startListening() = speechController.startListening(webSearchController.isWebSearchPending)

    private fun checkPermissions() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 101)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        webSearchController.removeCallbacks()
        statusController.muteSystemSounds(false)
        ttsController.shutdown()
        speechController.destroy()
    }
}
