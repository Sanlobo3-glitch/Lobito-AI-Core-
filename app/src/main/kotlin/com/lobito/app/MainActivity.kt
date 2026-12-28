package com.lobito.app

import com.lobito.app.ui.ModelDownloadActivity
import com.lobito.core.ai.ModelDownloadManager
import com.lobito.feature.clima.ClimaLauncher
import com.lobito.feature.chat.VoiceCallActivity
import com.lobito.feature.web.DownloadActivity
import com.lobito.feature.web.ProtectionManagerActivity
import com.lobito.core.ui.SettingsActivity
import com.lobito.feature.chat.AIChatActivity
import com.lobito.feature.web.WebViewActivity
import com.lobito.core.ui.BaseActivity
import com.lobito.feature.chat.LobitoSensorManager
import com.lobito.system.sensors.SensorConsentDialog
import com.lobito.system.sensors.SensorConsentManager
import com.lobito.system.sensors.SensorManager
import com.lobito.feature.resolvr.ResolvRActivity
import dagger.hilt.android.AndroidEntryPoint
import android.content.Context
import android.content.Intent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.ActivityResultLauncher
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.WindowManager
import android.view.animation.AlphaAnimation
import android.view.animation.Animation
import android.view.inputmethod.EditorInfo
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import com.lobito.core.utils.ProfileManager
import com.lobito.core.utils.LocaleHelper
import java.io.File
import java.util.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.lifecycleScope

@AndroidEntryPoint
class MainActivity : BaseActivity() {
    private val PREFS_NAME            = "LobitoPrefs"
    private val WALLPAPER_INDEX_KEY   = "WP_Index"
    private val REQUEST_IMAGE_CAPTURE = 101
    private val REQUEST_GALLERY_PICK  = 102
    private val LOCATION_PERMISSION_CODE = 1001
    private val TIEMPO_ROTACION       = 15 * 60 * 1000L
    private val wallpaperHandler      = Handler(Looper.getMainLooper())
    private var wallpaperRunnable: Runnable? = null
    private var isGhostMode           = false
    private var clockMode             = 0
    private var currentWallpaperIndex = 0
    private var photoFile: File?      = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var isListening           = false
    private var lastLat: Double? = null
    private var lastLon: Double? = null
    private lateinit var sensorManager: LobitoSensorManager
    private lateinit var tvLobitoBubble:  TextView
    private val bubbleHandler     = Handler(Looper.getMainLooper())
    private val typewriterHandler = Handler(Looper.getMainLooper())
    private var messageIndex = 0

    private data class LobitoMessage(val messageText: String, val action: () -> Unit)

    private val lobitoMessages: List<LobitoMessage> by lazy {
        val name = ProfileManager.getUserFirstName(this) ?: "Richard"
        listOf(
            LobitoMessage("Soy Lobito AI, más que un asistente, soy tu compañero.") { openChat() },
            LobitoMessage("¡Hola $name! ¿En qué puedo ayudarte hoy?") { openChat() },
            LobitoMessage("¿Rastreamos algo en la web? Toca aquí y vamos.") { openWeb(null) },
            LobitoMessage("🎙️ ¿Cansado de escribir? ¡Hablemos por voz!") { openVoice() },
            LobitoMessage("📸 ¿Quieres que analice una imagen? Cámara lista.") { openCamera() },
            LobitoMessage("📰 Tus noticias del día están esperando.") { openNews() },
            LobitoMessage("✨ ¿Cambiamos el fondo de pantalla?") { cycleWallpaper() },
            LobitoMessage("🕵️ Modo incógnito: navega sin dejar rastro.") { activateGhostMode() },
            LobitoMessage("🛡️ ¿Sabes cuántos rastreadores he bloqueado hoy?") { openProtection() },
            LobitoMessage("⚖️ ¿Problemas legales o financieros? ResolvR ayuda.") { openResolvR() },
            LobitoMessage("📂 Aquí están tus archivos descargados.") { openDownloads() },
            LobitoMessage("⭐ Aquí están tus favoritos guardados.") { openBookmarks() },
            LobitoMessage("🕐 Tu historial de navegación, ordenado y listo.") { openHistory() }
        )
    }

    private val wallpapers = intArrayOf(
        R.drawable.bg_bosque_profundo,
        R.drawable.bg_bosque_lobito,
        R.drawable.bg_bosque_lago,
        R.drawable.search_bar_bg,
        R.drawable.welcome_gradient
    )

    private lateinit var mainClock:    TextClock
    private lateinit var searchInput:  EditText
    private lateinit var imgFondoMain: ImageView
    private lateinit var imgAvatar:    ImageView
    private lateinit var tvSaludo:     TextView

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.onAttach(newBase))
    }


    // ── Activity Result Launchers (reemplaza startActivityForResult deprecado) ──
    private val cameraLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            photoFile?.let { startAnalysis(Uri.fromFile(it)) }
        }
    }

    private val galleryLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            result.data?.data?.let { startAnalysis(it) }
        }
    }

    // Llamado desde LobitoHubDialog via GetContent launcher
    internal fun handleGalleryUri(uri: Uri) = startAnalysis(uri)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.apply {
            addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
            statusBarColor     = Color.TRANSPARENT
            navigationBarColor = Color.TRANSPARENT
        }
        setContentView(R.layout.activity_main)
        supportActionBar?.hide()
        initGPS()
        initSensorsWithConsent()
        mainClock        = findViewById(R.id.main_clock)
        searchInput      = findViewById(R.id.search_input)
        imgFondoMain     = findViewById(R.id.img_fondo_main)
        imgAvatar        = findViewById(R.id.img_main_avatar)
        tvLobitoBubble   = findViewById(R.id.tv_lobito_bubble)
        tvSaludo         = findViewById(R.id.tv_saludo_dinamico)
        setupNavigation()
        setupSearch()
        setupClockToggle()
        actualizarFondoPantalla()
        initSpeechRecognizer()
        startLobitoMessages()
    }

    private fun initGPS() {
        sensorManager = LobitoSensorManager(this)
        val locationListener = object : android.location.LocationListener {
            override fun onLocationChanged(location: android.location.Location) {
                lastLat = location.latitude
                lastLon = location.longitude
            }
            override fun onStatusChanged(p0: String?, p1: Int, p2: Bundle?) {}
            override fun onProviderEnabled(p0: String) {}
            override fun onProviderDisabled(p0: String) {}
        }
        if (checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            sensorManager.startLocationUpdates()
            val locManager = getSystemService(Context.LOCATION_SERVICE) as android.location.LocationManager
            val lastKnown = locManager.getLastKnownLocation(android.location.LocationManager.GPS_PROVIDER)
                ?: locManager.getLastKnownLocation(android.location.LocationManager.NETWORK_PROVIDER)
            lastKnown?.let {
                lastLat = it.latitude
                lastLon = it.longitude
            }
            locManager.requestLocationUpdates(android.location.LocationManager.GPS_PROVIDER, 5000L, 10f, locationListener)
        } else {
            requestPermissions(arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION), LOCATION_PERMISSION_CODE)
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == LOCATION_PERMISSION_CODE && grantResults.isNotEmpty() && grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            sensorManager.startLocationUpdates()
        }
    }

    private fun setupNavigation() {
        findViewById<View>(R.id.btn_clima_island)?.setOnClickListener {
            val locManager = getSystemService(Context.LOCATION_SERVICE) as android.location.LocationManager
            val currentLoc = locManager.getLastKnownLocation(android.location.LocationManager.GPS_PROVIDER)
                ?: locManager.getLastKnownLocation(android.location.LocationManager.NETWORK_PROVIDER)
            currentLoc?.let {
                lastLat = it.latitude
                lastLon = it.longitude
            }
            val lat = lastLat ?: 4.6097
            val lon = lastLon ?: -74.0817
            ClimaLauncher.abrirDashboard(this, lat, lon)
        }
        findViewById<View>(R.id.btn_lobito_hub)?.setOnClickListener {
            LobitoHubDialog().show(supportFragmentManager, "LobitoHub")
        }
        findViewById<View>(R.id.btn_mic_search)?.setOnClickListener { startVoiceSearch() }
        imgAvatar.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        tvLobitoBubble.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            val flash = AlphaAnimation(1f, 0.25f).apply {
                duration = 80; repeatCount = 1
                repeatMode = android.view.animation.Animation.REVERSE
            }
            it.startAnimation(flash)
            Handler(Looper.getMainLooper()).postDelayed({
                val idx = (messageIndex - 1 + lobitoMessages.size) % lobitoMessages.size
                lobitoMessages[idx].action()
            }, 100L)
        }
    }

    private fun openChat()      { startActivity(Intent(this, AIChatActivity::class.java)) }
    private fun openNews()      { startActivity(Intent(this, com.lobito.feature.web.NewsActivity::class.java)) }
    private fun openVoice()     { startActivity(Intent(this, com.lobito.feature.chat.VoiceCallActivity::class.java)) }
    private fun openHistory()   { startActivity(Intent(this, com.lobito.feature.web.HistoryActivity::class.java)) }
    private fun openDownloads() { startActivity(Intent(this, DownloadActivity::class.java)) }
    private fun openProtection(){ startActivity(Intent(this, ProtectionManagerActivity::class.java)) }
    private fun openResolvR()   { startActivity(Intent(this, ResolvRActivity::class.java)) }
    private fun openBookmarks() {
        startActivity(Intent(this, com.lobito.feature.web.BookmarkActivity::class.java))
    }

    private fun openWeb(url: String?) {
        startActivity(Intent(this, WebViewActivity::class.java).apply {
            val targetUrl = url ?: if (isGhostMode) "file:///android_asset/pages/incognito.html" else null
            targetUrl?.let { putExtra("EXTRA_URL", it) }
            putExtra("EXTRA_INCOGNITO", isGhostMode)
        })
    }

    private fun activateGhostMode() {
        isGhostMode = true
        searchInput.setHint("Rastreo privado activo...")
        startActivity(Intent(this, WebViewActivity::class.java).apply {
            putExtra("EXTRA_URL", "file:///android_asset/pages/incognito.html")
            putExtra("EXTRA_INCOGNITO", true)
        })
    }

    private fun cycleWallpaper() {
        currentWallpaperIndex = (currentWallpaperIndex + 1) % wallpapers.size
        imgFondoMain.setImageResource(wallpapers[currentWallpaperIndex])
        getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putInt(WALLPAPER_INDEX_KEY, currentWallpaperIndex).apply()
    }

    fun openCamera() {
        try {
            val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
            photoFile = File.createTempFile("lobito_vision_", ".jpg", getExternalFilesDir(android.os.Environment.DIRECTORY_PICTURES))
            val uri = FileProvider.getUriForFile(this, "${packageName}.provider", photoFile!!)
            intent.putExtra(MediaStore.EXTRA_OUTPUT, uri)
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            cameraLauncher.launch(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "Error al abrir cámara: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun setupSearch() {
        searchInput.imeOptions = EditorInfo.IME_ACTION_SEARCH
        searchInput.setRawInputType(android.text.InputType.TYPE_CLASS_TEXT)
        searchInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_GO) {
                performSearch(searchInput.text.toString()); true
            } else false
        }
    }

    private fun performSearch(query: String) {
        if (query.isNotBlank()) {
            val url = if (query.contains(".") && !query.contains(" ")) {
                if (query.startsWith("http")) query else "https://$query"
            } else "https://www.google.com/search?q=${Uri.encode(query)}"
            openWeb(url)
        }
    }

    private fun initSpeechRecognizer() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) return
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(p: Bundle?) { isListening = true; searchInput.setHint("Escuchando al lobo...") }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(r: Float) {}
            override fun onBufferReceived(b: ByteArray?) {}
            override fun onEndOfSpeech() { isListening = false; searchInput.setHint(if (isGhostMode) "Rastreo privado activo..." else "Rastrear en el bosque...") }
            override fun onError(e: Int) { isListening = false }
            override fun onResults(r: Bundle?) { isListening = false; r?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let { searchInput.setText(it) } }
            override fun onPartialResults(r: Bundle?) { r?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let { searchInput.setText(it) } }
            override fun onEvent(t: Int, p: Bundle?) {}
        })
    }

    private fun startVoiceSearch() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) return
        speechRecognizer?.startListening(
            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            }
        )
        searchInput.setText("")
    }

    private fun setupClockToggle() {
        mainClock.setOnClickListener {
            clockMode = (clockMode + 1) % 3
            mainClock.format12Hour = when (clockMode) {
                1    -> "HH:mm"
                2    -> "E, d MMM"
                else -> "hh:mm"
            }
        }
    }

    private fun loadMiniProfile() {
        val firstName = ProfileManager.getUserFirstName(this) ?: "Richard"
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        tvSaludo.text = when (hour) {
            in 5..11  -> "Buen día, $firstName"
            in 12..18 -> "Buenas tardes, $firstName"
            else      -> "Buenas noches, $firstName"
        }
        ProfileManager.getUserPhoto(this)?.let { imgAvatar.setImageURI(Uri.parse(it)) }
    }

    fun actualizarFondoPantalla() {
        val hubPrefs = getSharedPreferences("lobito_prefs", Context.MODE_PRIVATE)
        val customRes = hubPrefs.getInt("saved_custom_res", -1)

        if (customRes != -1) {
            imgFondoMain.setImageResource(customRes)
        } else {
            val savedIndex = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getInt(WALLPAPER_INDEX_KEY, 0)
            currentWallpaperIndex = savedIndex
            imgFondoMain.setImageResource(wallpapers[currentWallpaperIndex])
        }
    }

    private fun iniciarRotacionAutomatica() {
        // Corrutina acoplada al ciclo de vida — sin Runnable anónimo ni context leak
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (true) {
                    delay(TIEMPO_ROTACION)
                    cycleWallpaper()
                }
            }
        }
    }

    private fun detenerRotacionAutomatica() {
        // lifecycleScope se cancela automáticamente en onPause/onDestroy
    }

    private fun typewriterEffect(tv: TextView, text: String, onDone: () -> Unit) {
        tv.text = ""
        var index = 0
        val typeRunnable = object : Runnable {
            override fun run() {
                if (index <= text.length) {
                    tv.text = text.substring(0, index)
                    index++
                    typewriterHandler.postDelayed(this, 38L)
                } else { onDone() }
            }
        }
        typewriterHandler.post(typeRunnable)
    }

    private fun startLobitoMessages() {
        var cycleRunnable: Runnable? = null
        cycleRunnable = Runnable {
            val fadeOut = AlphaAnimation(1f, 0f).apply { duration = 400 }
            fadeOut.setAnimationListener(object : Animation.AnimationListener {
                override fun onAnimationStart(a: Animation?) {}
                override fun onAnimationRepeat(a: Animation?) {}
                override fun onAnimationEnd(a: Animation?) {
                    val msg = lobitoMessages[messageIndex % lobitoMessages.size]
                    messageIndex++
                    typewriterEffect(tvLobitoBubble, msg.messageText) {
                        cycleRunnable?.let { bubbleHandler.postDelayed(it, 9000L) }
                    }
                }
            })
            tvLobitoBubble.startAnimation(fadeOut)
        }
        bubbleHandler.post(cycleRunnable)
    }

    override fun onResume() {
        super.onResume()
        loadMiniProfile()
        actualizarFondoPantalla()
        iniciarRotacionAutomatica()
    }

    override fun onPause() {
        super.onPause()
        if (isListening) { speechRecognizer?.stopListening(); isListening = false }
        detenerRotacionAutomatica()
    }

    override fun onDestroy() {
        bubbleHandler.removeCallbacksAndMessages(null)
        typewriterHandler.removeCallbacksAndMessages(null)
        wallpaperHandler.removeCallbacksAndMessages(null)
        detenerRotacionAutomatica()
        speechRecognizer?.destroy()
        if (::sensorManager.isInitialized) sensorManager.stopLocationUpdates()
        super.onDestroy()
    }

    private fun startAnalysis(uri: Uri) {
        val mimeType = contentResolver.getType(uri) ?: ""
        if (mimeType.startsWith("image/") || uri.toString().contains("lobito_vision_")) {
            val intent = Intent(this, ImageAnalysisActivity::class.java).apply {
                putExtra("image_uri", uri.toString())
            }
            startActivity(intent)
        } else {
            val chatIntent = Intent(this, com.lobito.feature.chat.AIChatActivity::class.java)
            chatIntent.putExtra("file_uri", uri.toString())
            chatIntent.putExtra("file_mime", mimeType)
            startActivity(chatIntent)
            Toast.makeText(this, "Procesando documento en Chat...", Toast.LENGTH_SHORT).show()
        }
    }


    private fun initSensorsWithConsent() {
        if (!SensorConsentManager.isConsentShown(this)) {
            SensorConsentDialog.show(this) { accepted ->
                if (accepted) SensorManager(this).start()
            }
        } else if (SensorConsentManager.anyEnabled(this)) {
            SensorManager(this).start()
        }
    }
}
