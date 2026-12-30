package com.lobito.app

import com.lobito.core.ui.theme.LobitoColors

import com.lobito.core.ui.theme.LobitoTheme
import com.lobito.core.ui.R as CoreR

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.WindowManager
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.lobito.core.ui.BaseActivity
import com.lobito.core.ui.SettingsActivity
import com.lobito.core.utils.LocaleHelper
import com.lobito.core.utils.ProfileManager
import com.lobito.feature.chat.AIChatActivity
import com.lobito.feature.chat.LobitoSensorManager
import com.lobito.feature.clima.ClimaLauncher
import com.lobito.feature.resolvr.ResolvRActivity
import com.lobito.feature.web.DownloadActivity
import com.lobito.feature.web.ProtectionManagerActivity
import com.lobito.feature.web.WebViewActivity
import com.lobito.system.sensors.SensorConsentDialog
import com.lobito.system.sensors.SensorConsentManager
import com.lobito.system.sensors.SensorManager
import dagger.hilt.android.AndroidEntryPoint
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : BaseActivity() {
    private val PREFS_NAME = "LobitoPrefs"
    private val WALLPAPER_INDEX_KEY = "WP_Index"
    private val LOCATION_PERMISSION_CODE = 1001
    private val TIEMPO_ROTACION = 15 * 60 * 1000L
    private var isGhostMode by mutableStateOf(false)
    private var clockMode by mutableStateOf(0)
    private var currentWallpaperIndex = 0
    private var wallpaperRes by mutableStateOf(CoreR.drawable.bg_bosque_lago)
    private var photoFile: File? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var isListening = false
    private var lastLat: Double? = null
    private var lastLon: Double? = null
    private lateinit var sensorManager: LobitoSensorManager
    private var messageIndex = 0
    private var bubbleText by mutableStateOf("Iniciando rastreo...")
    private var bubbleAlpha by mutableStateOf(1f)
    private var searchText by mutableStateOf("")
    private var searchHint by mutableStateOf("Rastrear en el bosque...")
    private var greeting by mutableStateOf("Cargando saludo...")
    private var avatarUri by mutableStateOf<String?>(null)

    private data class LobitoMessage(val messageText: String, val action: () -> Unit)
    private val lobitoMessages: List<LobitoMessage> by lazy {
        val name = ProfileManager.getUserFirstName(this)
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
    private val wallpapers = intArrayOf(CoreR.drawable.bg_bosque_profundo, CoreR.drawable.bg_bosque_lobito,
        CoreR.drawable.bg_bosque_lago, R.drawable.search_bar_bg, CoreR.drawable.welcome_gradient)

    override fun attachBaseContext(newBase: Context) { super.attachBaseContext(LocaleHelper.onAttach(newBase)) }

    private val cameraLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) photoFile?.let { startAnalysis(Uri.fromFile(it)) }
    }
    private val galleryLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) result.data?.data?.let { startAnalysis(it) }
    }
    internal fun handleGalleryUri(uri: Uri) = startAnalysis(uri)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.apply {
            addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
            statusBarColor = Color.TRANSPARENT; navigationBarColor = Color.TRANSPARENT
        }
        supportActionBar?.hide()
        initGPS(); initSensorsWithConsent(); actualizarFondoPantalla(); initSpeechRecognizer()
        setContent {
            LobitoTheme(darkTheme = true) { MainScreen() }
        }
        startLobitoMessages(); iniciarRotacionAutomatica()
    }

    @Composable
    private fun MainScreen() {
        val haptic = LocalHapticFeedback.current
        var now by remember { mutableStateOf(Date()) }
        LaunchedEffect(Unit) { while (true) { now = Date(); delay(1000) } }
        val clockText = remember(now, clockMode) {
            SimpleDateFormat(when (clockMode) { 1 -> "HH:mm"; 2 -> "E, d MMM"; else -> "hh:mm" },
                Locale.getDefault()).format(now)
        }
        val alpha by animateFloatAsState(bubbleAlpha, tween(400), label = "bubble")
        Box(Modifier.fillMaxSize().background(ComposeColor.Black)) {
            Image(painterResource(wallpaperRes), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Column(Modifier.padding(start = 28.dp, top = 80.dp, end = 100.dp)) {
                Text(clockText, color = ComposeColor.White, fontSize = 85.sp, fontWeight = FontWeight.Thin,
                    modifier = Modifier.clickable { clockMode = (clockMode + 1) % 3 })
                Text(greeting, color = ComposeColor.White, fontSize = 24.sp)
                Spacer(Modifier.height(30.dp))
                Text(bubbleText, color = LobitoColors.White80, fontSize = 18.sp, lineHeight = 22.sp,
                    style = TextStyle(shadow = Shadow(LobitoColors.Black50,
                        androidx.compose.ui.geometry.Offset(1f, 1f), 2f)),
                    modifier = Modifier.alpha(alpha).clickable {
                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                        bubbleAlpha = 0.25f
                        lifecycleScope.launch {
                            delay(100); bubbleAlpha = 1f
                            val idx = (messageIndex - 1 + lobitoMessages.size) % lobitoMessages.size
                            lobitoMessages[idx].action()
                        }
                    })
            }
            Column(Modifier.align(Alignment.CenterEnd).padding(end = 15.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                IslandButton(android.R.drawable.ic_menu_day) { openClima() }
                Spacer(Modifier.height(16.dp))
                IslandButton(android.R.drawable.ic_dialog_dialer) {
                    LobitoHubDialog().show(supportFragmentManager, "LobitoHub")
                }
            }
            Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .padding(horizontal = 20.dp).padding(bottom = 40.dp).height(60.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f).height(55.dp)
                    .background(LobitoColors.White90, RoundedCornerShape(28.dp))
                    .padding(horizontal = 15.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        if (searchText.isEmpty()) Text(searchHint, color = LobitoColors.GrayMid, fontSize = 16.sp)
                        BasicTextField(searchText, { searchText = it }, singleLine = true,
                            textStyle = TextStyle(color = LobitoColors.Gray333, fontSize = 16.sp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { performSearch(searchText) },
                                onGo = { performSearch(searchText) }),
                            modifier = Modifier.fillMaxWidth())
                    }
                    Icon(painterResource(R.drawable.ic_mic), null, tint = LobitoColors.Gray444,
                        modifier = Modifier.size(24.dp).clickable { startVoiceSearch() })
                }
                Spacer(Modifier.width(12.dp))
                Box(Modifier.size(55.dp).clip(CircleShape).border(2.dp, ComposeColor.White, CircleShape)
                    .clickable {
                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                        startActivity(Intent(this@MainActivity, SettingsActivity::class.java))
                    }, contentAlignment = Alignment.Center) {
                    val uri = avatarUri
                    if (uri == null) Image(painterResource(R.drawable.ic_user), null, Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop)
                    else AndroidView(factory = { ImageView(it).apply { scaleType = ImageView.ScaleType.CENTER_CROP } },
                        update = { it.setImageURI(Uri.parse(uri)) }, modifier = Modifier.fillMaxSize())
                }
            }
        }
    }

    @Composable
    private fun IslandButton(iconRes: Int, onClick: () -> Unit) {
        Box(Modifier.size(65.dp).shadow(8.dp, CircleShape)
            .background(LobitoColors.Black60, CircleShape).clickable { onClick() },
            contentAlignment = Alignment.Center) {
            Icon(painterResource(iconRes), null, tint = ComposeColor.White, modifier = Modifier.size(30.dp))
        }
    }

    private fun openClima() {
        val locManager = getSystemService(Context.LOCATION_SERVICE) as android.location.LocationManager
        val currentLoc = try {
            locManager.getLastKnownLocation(android.location.LocationManager.GPS_PROVIDER)
                ?: locManager.getLastKnownLocation(android.location.LocationManager.NETWORK_PROVIDER)
        } catch (e: SecurityException) { null }
        currentLoc?.let { lastLat = it.latitude; lastLon = it.longitude }
        ClimaLauncher.abrirDashboard(this, lastLat ?: 4.6097, lastLon ?: -74.0817)
    }

    private fun initGPS() {
        sensorManager = LobitoSensorManager(this)
        val locationListener = object : android.location.LocationListener {
            override fun onLocationChanged(location: android.location.Location) {
                lastLat = location.latitude; lastLon = location.longitude
            }
            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(p0: String?, p1: Int, p2: Bundle?) {}
            override fun onProviderEnabled(p0: String) {}
            override fun onProviderDisabled(p0: String) {}
        }
        if (checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED) {
            sensorManager.startLocationUpdates()
            val locManager = getSystemService(Context.LOCATION_SERVICE) as android.location.LocationManager
            val lastKnown = locManager.getLastKnownLocation(android.location.LocationManager.GPS_PROVIDER)
                ?: locManager.getLastKnownLocation(android.location.LocationManager.NETWORK_PROVIDER)
            lastKnown?.let { lastLat = it.latitude; lastLon = it.longitude }
            locManager.requestLocationUpdates(android.location.LocationManager.GPS_PROVIDER, 5000L, 10f, locationListener)
        } else requestPermissions(arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION), LOCATION_PERMISSION_CODE)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == LOCATION_PERMISSION_CODE && grantResults.isNotEmpty() &&
            grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) sensorManager.startLocationUpdates()
    }

    private fun openChat() { startActivity(Intent(this, AIChatActivity::class.java)) }
    private fun openNews() { startActivity(Intent(this, com.lobito.feature.web.NewsActivity::class.java)) }
    private fun openVoice() { startActivity(Intent(this, com.lobito.feature.chat.VoiceCallActivity::class.java)) }
    private fun openHistory() { startActivity(Intent(this, com.lobito.feature.web.HistoryActivity::class.java)) }
    private fun openDownloads() { startActivity(Intent(this, DownloadActivity::class.java)) }
    private fun openProtection() { startActivity(Intent(this, ProtectionManagerActivity::class.java)) }
    private fun openResolvR() { startActivity(Intent(this, ResolvRActivity::class.java)) }
    private fun openBookmarks() { startActivity(Intent(this, com.lobito.feature.web.BookmarkActivity::class.java)) }

    private fun openWeb(url: String?) {
        startActivity(Intent(this, WebViewActivity::class.java).apply {
            val targetUrl = url ?: if (isGhostMode) "file:///android_asset/pages/incognito.html" else null
            targetUrl?.let { putExtra("EXTRA_URL", it) }
            putExtra("EXTRA_INCOGNITO", isGhostMode)
        })
    }
    private fun activateGhostMode() {
        isGhostMode = true; searchHint = "Rastreo privado activo..."
        startActivity(Intent(this, WebViewActivity::class.java).apply {
            putExtra("EXTRA_URL", "file:///android_asset/pages/incognito.html")
            putExtra("EXTRA_INCOGNITO", true)
        })
    }
    private fun cycleWallpaper() {
        currentWallpaperIndex = (currentWallpaperIndex + 1) % wallpapers.size
        wallpaperRes = wallpapers[currentWallpaperIndex]
        getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putInt(WALLPAPER_INDEX_KEY, currentWallpaperIndex).apply()
    }
    fun openCamera() {
        try {
            val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
            photoFile = File.createTempFile("lobito_vision_", ".jpg",
                getExternalFilesDir(android.os.Environment.DIRECTORY_PICTURES))
            val uri = FileProvider.getUriForFile(this, "${packageName}.provider", photoFile!!)
            intent.putExtra(MediaStore.EXTRA_OUTPUT, uri)
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            cameraLauncher.launch(intent)
        } catch (e: Exception) { Toast.makeText(this, "Error al abrir cámara: ${e.message}", Toast.LENGTH_LONG).show() }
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
            override fun onReadyForSpeech(p: Bundle?) { isListening = true; searchHint = "Escuchando al lobo..." }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(r: Float) {}
            override fun onBufferReceived(b: ByteArray?) {}
            override fun onEndOfSpeech() { isListening = false
                searchHint = if (isGhostMode) "Rastreo privado activo..." else "Rastrear en el bosque..." }
            override fun onError(e: Int) { isListening = false }
            override fun onResults(r: Bundle?) { isListening = false
                r?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let { searchText = it } }
            override fun onPartialResults(r: Bundle?) {
                r?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let { searchText = it } }
            override fun onEvent(t: Int, p: Bundle?) {}
        })
    }
    private fun startVoiceSearch() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) return
        speechRecognizer?.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        })
        searchText = ""
    }
    private fun loadMiniProfile() {
        val firstName = ProfileManager.getUserFirstName(this)
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        greeting = when (hour) {
            in 5..11 -> "Buen día, $firstName"
            in 12..18 -> "Buenas tardes, $firstName"
            else -> "Buenas noches, $firstName"
        }
        avatarUri = ProfileManager.getUserPhoto(this)
    }
    fun actualizarFondoPantalla() {
        val customRes = getSharedPreferences("lobito_prefs", Context.MODE_PRIVATE).getInt("saved_custom_res", -1)
        if (customRes != -1) wallpaperRes = customRes
        else {
            currentWallpaperIndex = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getInt(WALLPAPER_INDEX_KEY, 0)
            wallpaperRes = wallpapers[currentWallpaperIndex]
        }
    }
    private var rotacionJob: kotlinx.coroutines.Job? = null
    private fun iniciarRotacionAutomatica() {
        if (rotacionJob?.isActive == true) return
        rotacionJob = lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (true) { delay(TIEMPO_ROTACION); cycleWallpaper() }
            }
        }
    }
    private fun startLobitoMessages() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (true) {
                    bubbleAlpha = 0f; delay(400)
                    val msg = lobitoMessages[messageIndex % lobitoMessages.size]; messageIndex++
                    bubbleAlpha = 1f; bubbleText = ""
                    for (i in 0..msg.messageText.length) {
                        bubbleText = msg.messageText.substring(0, i); delay(38)
                    }
                    delay(9000)
                }
            }
        }
    }
    override fun onResume() { super.onResume(); loadMiniProfile(); actualizarFondoPantalla() }
    override fun onPause() {
        super.onPause()
        if (isListening) { speechRecognizer?.stopListening(); isListening = false }
    }
    override fun onDestroy() {
        speechRecognizer?.destroy()
        if (::sensorManager.isInitialized) sensorManager.stopLocationUpdates()
        super.onDestroy()
    }
    private fun startAnalysis(uri: Uri) {
        val mimeType = contentResolver.getType(uri) ?: ""
        if (mimeType.startsWith("image/") || uri.toString().contains("lobito_vision_")) {
            startActivity(Intent(this, ImageAnalysisActivity::class.java).apply {
                putExtra("image_uri", uri.toString()) })
        } else {
            startActivity(Intent(this, AIChatActivity::class.java).apply {
                putExtra("file_uri", uri.toString()); putExtra("file_mime", mimeType) })
            Toast.makeText(this, "Procesando documento en Chat...", Toast.LENGTH_SHORT).show()
        }
    }
    private fun initSensorsWithConsent() {
        if (!SensorConsentManager.isConsentShown(this)) {
            SensorConsentDialog.show(this) { accepted -> if (accepted) SensorManager(this).start() }
        } else if (SensorConsentManager.anyEnabled(this)) SensorManager(this).start()
    }
}
