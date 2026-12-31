package com.lobito.app

import com.lobito.core.ui.theme.LobitoColors

import com.lobito.core.ui.theme.LobitoTheme
import com.lobito.core.ui.R as CoreR

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.lobito.core.ui.BaseActivity
import com.lobito.core.ui.GoldenRingView
import com.lobito.core.ui.ParticleBackgroundView
import com.lobito.core.utils.LocaleHelper
import com.lobito.core.utils.ProfileManager
import kotlinx.coroutines.delay

private val Purple = LobitoColors.PurpleGlow
private val LightPurple = LobitoColors.PurpleSoft

class WelcomeActivity : BaseActivity() {
    private var selectedPhotoUri by mutableStateOf<Uri?>(null)
    private var showApiKey by mutableStateOf(false)

    private val getContent = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            selectedPhotoUri = it
            try { contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (e: Exception) { android.util.Log.w("Lobito","Error no critico", e) }
        }
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.onAttach(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.apply {
            @Suppress("DEPRECATION")
            clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS)
            addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
            statusBarColor = Color.TRANSPARENT
            navigationBarColor = Color.TRANSPARENT
        }
        window.decorView
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.insetsController?.let {
                it.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                it.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
        }
        supportActionBar?.hide()
        val complete = ProfileManager.isProfileComplete(this)
        setContent {
            LobitoTheme(darkTheme = true) {
                WelcomeScreen(
                    isComplete = complete,
                    photoUri = selectedPhotoUri,
                    onPickPhoto = { getContent.launch("image/*") },
                    onSave = { name ->
                        ProfileManager.saveProfile(this, name, null, selectedPhotoUri?.toString())
                    },
                    onGoMain = { goToMain() }
                )
                if (showApiKey) ApiKeyDialog(
                    onSave = { key ->
                        ProfileManager.saveGeminiApiKey(this, key)
                        Toast.makeText(this,"¡Motor LobitoCortex Vinculado!", Toast.LENGTH_SHORT).show()
                        showApiKey = false
                        goToMain()
                    },
                    onExit = { finishAffinity() }
                )
            }
        }
    }

    private fun goToMain() {
        if (!ProfileManager.hasGeminiApiKey(this)) showApiKey = true
        else {
            startActivity(Intent(this, MainActivity::class.java))
            @Suppress("DEPRECATION") overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            finish()
        }
    }
}

@Composable
private fun Typewriter(text: String, startDelay: Long, color: ComposeColor, fontSize: Int = 14, blinkAfter: Boolean = false) {
    var shown by remember(text) { mutableStateOf("") }
    var done by remember(text) { mutableStateOf(false) }
    LaunchedEffect(text) {
        delay(startDelay)
        for (i in 0..text.length) { shown = text.substring(0, i); delay(55) }
        done = true
    }
    val alpha = if (blinkAfter && done) {
        val t = rememberInfiniteTransition(label ="blink")
        t.animateFloat(1f, 0.25f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label ="a").value
    } else 1f
    Text(shown, color = color, fontSize = fontSize.sp, fontFamily = FontFamily.Monospace,
        letterSpacing = 0.7.sp, modifier = Modifier.alpha(alpha))
}

@Composable
private fun FadeUp(delayMs: Long, content: @Composable () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(delayMs); visible = true }
    AnimatedVisibility(visible, enter = fadeIn(tween(600)) + slideInVertically(tween(600)) { it / 3 }) { content() }
}

@Composable
private fun LogoWithRing(size: Int, logoSize: Int, pulse: Boolean = false) {
    var scale by remember { mutableStateOf(0.6f) }
    LaunchedEffect(Unit) { animate(0.6f, 1f, animationSpec = tween(700)) { v, _ -> scale = v } }
    val pulseScale = if (pulse) {
        val t = rememberInfiniteTransition(label ="pulse")
        t.animateFloat(1f, 1.05f, infiniteRepeatable(tween(1200), RepeatMode.Reverse), label ="p").value
    } else 1f
    Box(Modifier.size(size.dp).scale(scale * pulseScale), contentAlignment = Alignment.Center) {
        AndroidView(factory = { GoldenRingView(it) }, modifier = Modifier.fillMaxSize())
        Image(painterResource(R.drawable.lobito_central), null, Modifier.size((logoSize*1.12f).dp).clip(CircleShape), contentScale = ContentScale.Crop)
    }
}

@Composable
private fun WelcomeScreen(isComplete: Boolean, photoUri: Uri?, onPickPhoto: () -> Unit,
                          onSave: (String) -> Unit, onGoMain: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Brush.linearGradient(
        listOf(LobitoColors.GradientA, LobitoColors.GradientB, LobitoColors.GradientC)))) {
        AndroidView(factory = { ParticleBackgroundView(it) }, modifier = Modifier.fillMaxSize())
        if (isComplete) Splash(onGoMain) else Register(photoUri, onPickPhoto, onSave, onGoMain)
    }
}

@Composable
private fun Splash(onGoMain: () -> Unit) {
    var pulse by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(900); pulse = true; delay(4300); onGoMain() }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.weight(0.55f))
        LogoWithRing(280, 180, pulse)
        FadeUp(600) { Text("Lobito AI", color = ComposeColor.White, fontSize = 38.sp,
            fontWeight = FontWeight.Light, letterSpacing = 4.5.sp) }
        FadeUp(1100) { Text("Rápido · Intuitivo · Tuyo", color = LightPurple, fontSize = 15.sp, letterSpacing = 3.sp) }
        Spacer(Modifier.weight(1f))
        Typewriter(stringResource(R.string.sync_message), 2200, LobitoColors.White53, blinkAfter = true)
        Spacer(Modifier.height(72.dp))
    }
}

@Composable
private fun Register(photoUri: Uri?, onPickPhoto: () -> Unit, onSave: (String) -> Unit, onGoMain: () -> Unit) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var name by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var photoHint by remember { mutableStateOf("Toca para elegir tu foto") }
    var savedLabel by remember { mutableStateOf<String?>(null) }
    var showLang by remember { mutableStateOf(false) }
    var shake by remember { mutableStateOf(0) }
    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(shake) {
        if (shake > 0) repeat(4) {
            shakeOffset.animateTo(12f, tween(60)); shakeOffset.animateTo(-12f, tween(60))
        }.also { shakeOffset.animateTo(0f, tween(60)) }
    }
    val errEmpty = stringResource(R.string.error_name_empty)
    val errShort = stringResource(R.string.error_name_short)
    val changing = stringResource(R.string.changing_photo)
    val welcomePrefix = stringResource(R.string.welcome_prefix)

    fun save() {
        val n = name.trim()
        when {
            n.isEmpty() -> { error = errEmpty; shake++ }
            n.length < 2 -> error = errShort
            else -> { error = null; onSave(n); savedLabel ="$welcomePrefix, ${n.split("").first()}!"}
        }
    }
    LaunchedEffect(savedLabel) { if (savedLabel!= null) { delay(900); onGoMain() } }

    Column(Modifier.fillMaxSize().padding(horizontal = 36.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(64.dp))
        LogoWithRing(160, 100)
        FadeUp(500) { Text("Bienvenido al bosque", color = ComposeColor.White, fontSize = 28.sp,
            fontWeight = FontWeight.Light, letterSpacing = 2.2.sp) }
        Spacer(Modifier.height(8.dp))
        Typewriter(stringResource(R.string.adventure_start), 900, LobitoColors.White53)
        Spacer(Modifier.height(32.dp))
        FadeUp(2000) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val code = LocaleHelper.getLanguage(context)
                val info = LocaleHelper.getSupportedLanguage(code)
                Row(Modifier.fillMaxWidth().height(52.dp)
.background(LobitoColors.Gray1A, RoundedCornerShape(26.dp))
.clickable { showLang = true }.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(CoreR.string.settings_language), color = LobitoColors.GrayAAA,
                        fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Text("${info?.flag?:""} ${info?.nativeName?: code}", color = Purple,
                        fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(8.dp))
                    Icon(painterResource(R.drawable.ic_settings), null, tint = LobitoColors.Gray555,
                        modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.height(16.dp))
                Box(Modifier.size(120.dp).clip(CircleShape).border(3.dp, Purple, CircleShape)
.clickable { haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                        photoHint = changing; onPickPhoto() }, contentAlignment = Alignment.Center) {
                    if (photoUri == null) Image(painterResource(R.drawable.ic_user), null, Modifier.fillMaxSize())
                    else AndroidView(factory = { ImageView(it).apply { scaleType = ImageView.ScaleType.CENTER_CROP } },
                        update = { it.setImageURI(photoUri) }, modifier = Modifier.fillMaxSize())
                }
                Spacer(Modifier.height(6.dp))
                Text(photoHint, color = LobitoColors.White33, fontSize = 12.sp)
                Spacer(Modifier.height(28.dp))
                OutlinedTextField(
                    value = name, onValueChange = { name = it; error = null },
                    placeholder = { Text("¿Cómo te llamas, Alfa?", color = LobitoColors.White33) },
                    isError = error!= null,
                    supportingText = error?.let { { Text(it) } },
                    singleLine = true, shape = RoundedCornerShape(28.dp),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { save() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = ComposeColor.White, unfocusedTextColor = ComposeColor.White,
                        focusedBorderColor = Purple, unfocusedBorderColor = LobitoColors.White20),
                    modifier = Modifier.fillMaxWidth().offset(x = shakeOffset.value.dp))
            }
        }
        Spacer(Modifier.height(16.dp))
        FadeUp(2400) {
            Button(onClick = { save() }, enabled = savedLabel == null,
                colors = ButtonDefaults.buttonColors(containerColor = Purple),
                modifier = Modifier.fillMaxWidth().height(56.dp)) {
                Text(savedLabel?:"Comenzar", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showLang) {
        val langs = LocaleHelper.SUPPORTED_LANGUAGES
        val current = LocaleHelper.getLanguage(context)
        AlertDialog(onDismissRequest = { showLang = false },
            title = { Text("${stringResource(CoreR.string.language_select_title)}") },
            text = { LazyColumn(Modifier.heightIn(max = 400.dp)) {
                items(langs) { lang ->
                    Row(Modifier.fillMaxWidth().clickable {
                        LocaleHelper.setLocale(context, lang.code)
                        showLang = false
                        val intent = Intent(context, WelcomeActivity::class.java)
                        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        context.startActivity(intent)
                    }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(lang.code == current, onClick = null)
                        Text("${lang.flag}  ${lang.nativeName}  (${lang.englishName})")
                    }
                }
            } },
            confirmButton = { TextButton(onClick = { showLang = false }) { Text("OK") } })
    }
}

@Composable
private fun ApiKeyDialog(onSave: (String) -> Unit, onExit: () -> Unit) {
    val context = LocalContext.current
    var key by remember { mutableStateOf("") }
    var invalid by remember { mutableStateOf(false) }
    AlertDialog(onDismissRequest = {},
        title = { Text("Configuración de IA") },
        text = { Column {
            Text("Para activar los motores cognitivos de LobitoAI, por favor introduce tu Gemini API Key:")
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(key, { key = it; invalid = false }, placeholder = { Text("AIzaSy...") },
                singleLine = true, isError = invalid,
                supportingText = if (invalid) ({ Text("API Key inválida o muy corta") }) else null,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))
            Text("¿No tienes una clave? Consíguela gratis aquí",
                color = LobitoColors.BlueGoogle, textDecoration = TextDecoration.Underline,
                modifier = Modifier.clickable {
                    try { context.startActivity(Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://aistudio.google.com/app/apikey?hl=es-419"))) }
                    catch (e: Exception) { Toast.makeText(context,"No se pudo abrir el navegador", Toast.LENGTH_SHORT).show() }
                })
        } },
        confirmButton = { TextButton(onClick = {
            val k = key.trim(); if (k.length < 20) invalid = true else onSave(k)
        }) { Text("Activar") } },
        dismissButton = { TextButton(onClick = onExit) { Text("Salir") } })
}
