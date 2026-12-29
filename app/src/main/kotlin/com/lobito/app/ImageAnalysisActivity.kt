package com.lobito.app

import com.lobito.core.ui.theme.LobitoColors

import com.lobito.core.ui.theme.LobitoTheme
import com.lobito.core.ui.R as CoreR

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.WindowManager
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.lobito.app.vision.VisionRequestBuilder
import com.lobito.app.vision.VisionTTSController
import com.lobito.core.database.LobitoTelemetryManager
import com.lobito.core.ui.BaseActivity
import com.lobito.core.utils.LocaleHelper
import com.lobito.feature.web.LobitoOverlayManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ImageAnalysisActivity : BaseActivity(), TextToSpeech.OnInitListener {

    private lateinit var ttsCtrl: VisionTTSController
    private lateinit var reqBuilder: VisionRequestBuilder

    private var currentImageUri: Uri? = null
    private var cleanTextResponse: String = ""

    private val responseState = mutableStateOf("")
    private val islandVisible = mutableStateOf(false)
    private val imageUriState = mutableStateOf<Uri?>(null)

    private val CURRENT_MODEL = "gemini-2.5-flash"

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.onAttach(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        supportActionBar?.hide()

        ttsCtrl = VisionTTSController(this)
        ttsCtrl.init()

        reqBuilder = VisionRequestBuilder(
            context = this,
            model = CURRENT_MODEL,
            telemetry = LobitoTelemetryManager(this),
            onResult = { text ->
                cleanTextResponse = text
                runOnUiThread {
                    LobitoOverlayManager.hide(this)
                    responseState.value = text
                    islandVisible.value = true
                }
            },
            onError = { msg ->
                runOnUiThread {
                    LobitoOverlayManager.hide(this)
                    LobitoOverlayManager.showTimedMessage(
                        this, getString(R.string.vision_error_retry)
                    )
                    responseState.value =
                        "${getString(R.string.vision_error_prefix)} $msg"
                }
            }
        )

        intent.getStringExtra("image_uri")?.let {
            currentImageUri = Uri.parse(it)
            imageUriState.value = currentImageUri
        }

        setContent {
            LobitoTheme(darkTheme = true) { AnalysisScreen()             }
        }

        if (currentImageUri != null) {
            processRequest(getString(R.string.vision_default_query))
        }
    }

    private fun processRequest(query: String) {
        val userQuery = query.ifEmpty { getString(R.string.vision_default_query) }
        islandVisible.value = false
        LobitoOverlayManager.startStreaming(this, getString(R.string.vision_processing))
        lifecycleScope.launch(Dispatchers.IO) {
            reqBuilder.process(userQuery, currentImageUri)
        }
    }

    @Composable
    private fun AnalysisScreen() {
        var input by remember { mutableStateOf("") }
        val response by responseState
        val showIsland by islandVisible
        val uri by imageUriState

        Box(Modifier.fillMaxSize().background(Color.Black)) {

            if (uri != null) {
                AndroidView(
                    factory = { ctx ->
                        ImageView(ctx).apply { scaleType = ImageView.ScaleType.CENTER_CROP }
                    },
                    update = { it.setImageURI(uri) },
                    modifier = Modifier.fillMaxSize()
                )
            }

            Box(
                Modifier.fillMaxSize()
                    .background(LobitoColors.Black60)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                SelectionContainer {
                    Text(
                        text = response.ifEmpty { "Lobito analizando..." },
                        color = if (response.isEmpty()) LobitoColors.White80 else Color.White,
                        fontSize = 16.sp,
                        lineHeight = 19.sp,
                        modifier = Modifier.padding(top = 100.dp, bottom = 150.dp)
                    )
                }
            }

            Image(
                painter = painterResource(android.R.drawable.ic_menu_close_clear_cancel),
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(16.dp)
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(LobitoColors.Black40)
                    .clickable { finish() }
                    .padding(8.dp)
            )

            Column(
                Modifier.align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (showIsland) {
                    Row(
                        Modifier.padding(bottom = 12.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(LobitoColors.SurfaceCard80)
                            .padding(6.dp)
                    ) {
                        IslandButton(CoreR.drawable.ic_copy) {
                            val cb = getSystemService(Context.CLIPBOARD_SERVICE)
                                as ClipboardManager
                            cb.setPrimaryClip(
                                ClipData.newPlainText("Lobito AI", cleanTextResponse)
                            )
                            Toast.makeText(
                                this@ImageAnalysisActivity,
                                getString(R.string.vision_copied), Toast.LENGTH_SHORT
                            ).show()
                        }
                        IslandButton(android.R.drawable.ic_menu_share) {
                            val i = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, cleanTextResponse)
                            }
                            startActivity(
                                Intent.createChooser(
                                    i, getString(R.string.vision_share_title)
                                )
                            )
                        }
                        IslandButton(CoreR.drawable.ic_volume_up) {
                            ttsCtrl.speak(cleanTextResponse)
                        }
                    }
                }

                Row(
                    Modifier.fillMaxWidth()
                        .background(LobitoColors.SurfaceCard80)
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextField(
                        value = input,
                        onValueChange = { input = it },
                        placeholder = {
                            Text("Escribe a Lobito...", color = LobitoColors.White80)
                        },
                        maxLines = 4,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = {
                            processRequest(input)
                        }),
                        colors = TextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Image(
                        painter = painterResource(android.R.drawable.ic_menu_send),
                        contentDescription = null,
                        modifier = Modifier.size(48.dp)
                            .clickable { processRequest(input) }
                            .padding(10.dp)
                    )
                }
            }
        }
    }

    @Composable
    private fun IslandButton(iconRes: Int, onClick: () -> Unit) {
        Image(
            painter = painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier.size(44.dp).clickable { onClick() }.padding(10.dp)
        )
    }

    override fun onInit(status: Int) = ttsCtrl.onInit(status)

    override fun onDestroy() {
        ttsCtrl.destroy()
        super.onDestroy()
    }
}
