package com.lobito.core.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.View
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import com.lobito.core.network.LobitoHttpClient
import com.lobito.core.utils.LobitoConfig
import com.lobito.core.utils.LocaleHelper
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

class AiAssistantDialog(
    context: Context,
    private val webContent: String
) : BottomSheetDialog(context), TextToSpeech.OnInitListener {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var lastQuery = ""
    private var tts: TextToSpeech? = null
    private var currentFullText = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.dialog_ai_assistant)

        val tvResponse  = findViewById<TextView>(R.id.tv_ai_response)
        val progressBar = findViewById<ProgressBar>(R.id.progress_ai_analysis)
        val btnRetry    = findViewById<MaterialButton>(R.id.btn_retry_ai)
        val etInput     = findViewById<EditText>(R.id.et_mini_chat_input)
        val btnSend     = findViewById<View>(R.id.btn_send_mini_chat)
        val btnClose    = findViewById<View>(R.id.btn_close_ai)
        val btnAudio    = findViewById<ImageButton>(R.id.btn_audio_lai)
        val btnCopy     = findViewById<ImageButton>(R.id.btn_copy_lai)
        val btnShare    = findViewById<ImageButton>(R.id.btn_share_lai)

        tts = TextToSpeech(context, this)
        tvResponse?.setTextIsSelectable(true)

        btnCopy?.setOnClickListener {
            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cb.setPrimaryClip(ClipData.newPlainText("Lobito AI", currentFullText))
            Toast.makeText(context, "Copiado al portapapeles", Toast.LENGTH_SHORT).show()
        }

        btnShare?.setOnClickListener {
            context.startActivity(Intent.createChooser(
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, currentFullText)
                }, "Compartir con Lobito"
            ))
        }

        btnAudio?.setOnClickListener {
            if (currentFullText.isNotEmpty())
                tts?.speak(currentFullText, TextToSpeech.QUEUE_FLUSH, null, "LobitoTTS")
        }

        btnClose?.setOnClickListener { dismiss() }

        btnRetry?.setOnClickListener {
            performAnalysis(lastQuery, tvResponse, progressBar, btnRetry)
        }

        btnSend?.setOnClickListener {
            val query = etInput?.text?.toString()?.trim() ?: return@setOnClickListener
            if (query.isNotEmpty()) {
                etInput.text.clear()
                tvResponse?.append("\n\n● Tú: $query\n")
                performAnalysis(query, tvResponse, progressBar, btnRetry)
            }
        }

        performAnalysis(
            "Haz un resumen breve y claro de este contenido web.",
            tvResponse, progressBar, btnRetry
        )
    }

    private fun performAnalysis(
        query: String,
        textView: TextView?,
        loader: ProgressBar?,
        retryBtn: MaterialButton?
    ) {
        lastQuery = query
        loader?.visibility = View.VISIBLE
        retryBtn?.visibility = View.GONE
        currentFullText = ""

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

                loader?.visibility = View.GONE
                currentFullText = text
                text.forEach { char ->
                    textView?.append(char.toString())
                    delay(8)
                }

            } catch (e: Exception) {
                loader?.visibility = View.GONE
                retryBtn?.visibility = View.VISIBLE
                textView?.append("\n[Error de conexión. Reintenta]\n")
            }
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS)
            tts?.language = Locale(LocaleHelper.getLanguage(context))
    }

    override fun onStop() {
        scope.cancel()
        tts?.stop()
        tts?.shutdown()
        super.onStop()
    }
}
