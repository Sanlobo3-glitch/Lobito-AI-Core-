package com.lobito.feature.chat

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.lobito.core.ai.LobitoAIRouter
import com.lobito.core.utils.IntelligenceParser
import com.lobito.feature.chat.R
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
        setContentView(R.layout.activity_voice_call)

        val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager

        statusController = VoiceCallStatusController(
            txtStatus  = findViewById(R.id.txt_call_status),
            pulseView  = findViewById(R.id.lobito_pulse),
            audioManager = audioManager
        )

        ttsController = VoiceCallTtsController(
            context          = this,
            txtTranscript    = findViewById(R.id.txt_transcript),
            statusController = statusController,
            onTtsDone        = { startListening() }
        )

        speechController = VoiceCallSpeechController(
            context          = this,
            txtTranscript    = findViewById(R.id.txt_transcript),
            statusController = statusController,
            onResult         = { text -> dispatchVoiceMessage(text) }
        )

        webSearchController = VoiceCallWebSearchController(
            ghostWebView     = findViewById(R.id.ghost_webview_voice),
            cardGhostMonitor = findViewById(R.id.cardGhostMonitor),
            statusController = statusController,
            onScrapingDone   = { data -> viewModel.processScrapedData(data) },
            onSearchTimeout  = { viewModel.sendMessage(webSearchController.pendingUserText, isGemini3 = false) }
        )

        findViewById<ImageButton>(R.id.btn_close_call).setOnClickListener { finish() }
        findViewById<FloatingActionButton>(R.id.btn_end_call).setOnClickListener { finish() }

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
                            if (offline) "🤖 IA local pensando..." else "Lobito pensando...", 1.5f
                        )
                    }
                } else {
                    val lastMsg = viewModel.messages.value.lastOrNull { !it.isUser }
                    if (lastMsg != null) {
                        if (lastMsg.text == "LOBITO_ERROR_RETRY") {
                            statusController.setStatus("Error de conexión. Reintentando...", 1.0f)
                            mainHandler.postDelayed({ startListening() }, 2000)
                        } else {
                            ttsController.speak(lastMsg.text)
                        }
                    } else {
                        if (!webSearchController.isWebSearchPending)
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
        } else {
            viewModel.sendMessage(text, isGemini3 = flagG3, isHidden = false)
        }
    }

    private fun startListening() {
        speechController.startListening(webSearchController.isWebSearchPending)
    }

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
