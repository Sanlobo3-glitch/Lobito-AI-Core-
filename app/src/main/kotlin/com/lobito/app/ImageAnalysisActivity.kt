package com.lobito.app

import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.View
import android.view.WindowManager
import android.widget.*
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.lobito.app.vision.ImageAnalysisController
import com.lobito.app.vision.VisionRequestBuilder
import com.lobito.app.vision.VisionResponseRenderer
import com.lobito.app.vision.VisionTTSController
import com.lobito.core.database.LobitoTelemetryManager
import com.lobito.core.ui.BaseActivity
import com.lobito.core.utils.LocaleHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ImageAnalysisActivity : BaseActivity(), TextToSpeech.OnInitListener {

    private lateinit var renderer:    VisionResponseRenderer
    private lateinit var ttsCtrl:     VisionTTSController
    private lateinit var reqBuilder:  VisionRequestBuilder
    private lateinit var btnCtrl:     ImageAnalysisController

    private var currentImageUri:   Uri?    = null
    private var cleanTextResponse: String  = ""

    private val CURRENT_MODEL = "gemini-2.5-flash"

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.onAttach(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)

        setContentView(R.layout.activity_image_analysis)
        supportActionBar?.hide()

        val rootLayout   = findViewById<View>(android.R.id.content)
        val responseText = findViewById<TextView>(R.id.lobito_analysis_text)
        val inputUser    = findViewById<EditText>(R.id.input_user_query)
        val actionIsland = findViewById<View>(R.id.action_island)
        val telemetry    = LobitoTelemetryManager(this)

        responseText.setTextIsSelectable(true)
        responseText.isFocusable         = true
        responseText.isFocusableInTouchMode = true

        // ── Controllers ───────────────────────────────────
        renderer = VisionResponseRenderer(this, rootLayout, responseText, inputUser, actionIsland)
        renderer.applyTheme()

        ttsCtrl = VisionTTSController(this)
        ttsCtrl.init()

        reqBuilder = VisionRequestBuilder(
            context   = this,
            model     = CURRENT_MODEL,
            telemetry = telemetry,
            onResult  = { text ->
                cleanTextResponse = text
                runOnUiThread { renderer.showResult(text) }
            },
            onError   = { msg ->
                runOnUiThread {
                    renderer.showError(
                        msg,
                        getString(R.string.vision_error_prefix),
                        getString(R.string.vision_error_retry)
                    )
                }
            }
        )

        btnCtrl = ImageAnalysisController(
            activity      = this,
            inputUser     = inputUser,
            ttsController = ttsCtrl,
            getResponse   = { cleanTextResponse },
            onSend        = { query -> processRequest(query) }
        )
        btnCtrl.setupButtons()

        // ── Imagen inicial ────────────────────────────────
        val imageUriString = intent.getStringExtra("image_uri")
        if (imageUriString != null) {
            currentImageUri = Uri.parse(imageUriString)
            findViewById<ImageView>(R.id.image_taken_preview).setImageURI(currentImageUri)
            processRequest(getString(R.string.vision_default_query))
        }
    }

    private fun processRequest(query: String) {
        val userQuery = query.ifEmpty { getString(R.string.vision_default_query) }
        renderer.showLoading(getString(R.string.vision_processing))
        lifecycleScope.launch(Dispatchers.IO) {
            reqBuilder.process(userQuery, currentImageUri)
        }
    }

    override fun onInit(status: Int) = ttsCtrl.onInit(status)

    override fun onDestroy() {
        ttsCtrl.destroy()
        super.onDestroy()
    }
}
