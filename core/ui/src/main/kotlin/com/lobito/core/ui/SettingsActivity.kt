package com.lobito.core.ui

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.webkit.WebStorage
import android.webkit.WebView
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lobito.core.ui.theme.LobitoTheme
import com.lobito.core.utils.LobitoPrefs
import com.lobito.core.utils.LocaleHelper
import com.lobito.core.utils.ProfileManager

private val Violeta = Color(0xFFA070FF)
private val Cian = Color(0xFF00D9FF)

class SettingsActivity : BaseActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        setContent { LobitoTheme { SettingsScreen(onFinish = { finish() }) } }
    }
}

@Composable
private fun SettingsScreen(onFinish: () -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current
    fun toast(msg: String, largo: Boolean = false) =
        Toast.makeText(context, msg, if (largo) Toast.LENGTH_LONG else Toast.LENGTH_SHORT).show()
    fun haptic(tipo: Int) = view.performHapticFeedback(tipo)

    var nombre by remember { mutableStateOf(ProfileManager.getUserName(context)) }
    var bio by remember { mutableStateOf(ProfileManager.getUserBio(context)) }
    var foto by remember { mutableStateOf(ProfileManager.getUserPhoto(context)) }
    var buscador by remember {
        mutableStateOf(LobitoPrefs.getString(context, "search_engine", "Google", LobitoPrefs.SETTINGS))
    }
    var adblock by remember {
        mutableStateOf(LobitoPrefs.getBoolean(context, "adblock_enabled", true, LobitoPrefs.SETTINGS))
    }
    var oscuro by remember {
        mutableStateOf(AppCompatDelegate.getDefaultNightMode() == AppCompatDelegate.MODE_NIGHT_YES)
    }
    var dialogoBuscador by remember { mutableStateOf(false) }
    var dialogoIdioma by remember { mutableStateOf(false) }

    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            context.contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            foto = it.toString()
            ProfileManager.saveUserPhoto(context, it.toString())
        }
    }

    val bitmap = remember(foto) {
        foto?.takeIf { it.isNotEmpty() }?.let {
            try {
                context.contentResolver.openInputStream(Uri.parse(it))?.use { s -> BitmapFactory.decodeStream(s) }
            } catch (e: Exception) { null }
        }
    }
    val langInfo = LocaleHelper.getSupportedLanguage(LocaleHelper.getLanguage(context))

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Box(Modifier.fillMaxWidth().background(Color(0xFF1A1A1A)).padding(16.dp)) {
            Text("Configuración de Lobito", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 40.dp)) {
            // Perfil
            Column(
                Modifier.fillMaxWidth().background(Color(0xFF121212)).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box {
                    if (bitmap != null) {
                        Image(bitmap.asImageBitmap(), null, Modifier.size(120.dp).clip(CircleShape)
                            .border(3.dp, Violeta, CircleShape), contentScale = ContentScale.Crop)
                    } else {
                        Image(painterResource(R.drawable.ic_user), null, Modifier.size(120.dp)
                            .clip(CircleShape).border(3.dp, Violeta, CircleShape), contentScale = ContentScale.Crop)
                    }
                    FloatingActionButton(
                        onClick = { pickImage.launch("image/*") },
                        modifier = Modifier.align(Alignment.BottomEnd).size(40.dp),
                        containerColor = Violeta, contentColor = Color.White, shape = CircleShape
                    ) { Icon(painterResource(R.drawable.ic_camera), null, Modifier.size(20.dp)) }
                }
                TextField(nombre, { nombre = it }, placeholder = { Text("Tu Nombre", color = Color(0x66FFFFFF)) },
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                    textStyle = LocalTextStyle.current.copy(textAlign = TextAlign.Center, color = Color.White),
                    colors = TextFieldDefaults.colors(focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent))
                TextField(bio, { bio = it }, placeholder = { Text("Biografía del sistema", color = Color(0x66FFFFFF)) },
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = LocalTextStyle.current.copy(textAlign = TextAlign.Center, color = Color(0xFFBBBBBB), fontSize = 14.sp),
                    colors = TextFieldDefaults.colors(focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent))
                Button(onClick = {
                    ProfileManager.saveProfile(context, nombre, bio, ProfileManager.getUserPhoto(context))
                    haptic(HapticFeedbackConstants.CONFIRM); toast("✅ Sincronizado"); onFinish()
                }, modifier = Modifier.padding(top = 12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Violeta),
                    shape = RoundedCornerShape(24.dp)) { Text("Guardar Perfil") }
            }

            Text("NÚCLEO CORTEX", color = Color(0x44FFFFFF), fontSize = 12.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 20.dp, top = 20.dp))
            Card(onClick = {
                haptic(HapticFeedbackConstants.LONG_PRESS)
                try {
                    context.startActivity(Intent(context, Class.forName("com.lobito.feature.chat.AIEngineerActivity")))
                } catch (e: Exception) { toast("⚠️ Consola no disponible") }
            }, modifier = Modifier.fillMaxWidth().padding(16.dp), shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0A191E))) {
                Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(R.drawable.ic_ai_brain), null, Modifier.size(38.dp), tint = Cian)
                    Text("CONSOLA DE INGENIERÍA", color = Cian, fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 16.dp))
                }
            }

            Column(Modifier.padding(horizontal = 16.dp)) {
                FilaSwitch("Modo Oscuro Neón", oscuro) {
                    oscuro = it
                    AppCompatDelegate.setDefaultNightMode(
                        if (it) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO)
                }
                Fila("Motor Gemini", "Gemini 2.5 Flash Activo", Cian) { toast("Motor: Gemini 2.5 Flash Activo") }
                Fila("Buscador Predeterminado", buscador ?: "Google", Cian) {
                    haptic(HapticFeedbackConstants.VIRTUAL_KEY); dialogoBuscador = true
                }
                Fila("Idioma del Sistema (Language)",
                    "${langInfo?.flag ?: "🌐"} ${langInfo?.nativeName ?: LocaleHelper.getLanguage(context)}", Violeta) {
                    dialogoIdioma = true
                }
                FilaSwitch("AdBlock (Escudo Activo)", adblock) {
                    adblock = it
                    LobitoPrefs.saveBoolean(context, "adblock_enabled", it, LobitoPrefs.SETTINGS)
                    toast(if (it) "Activado" else "Desactivado")
                }
                Fila("🛡️ Ver Dominios Bloqueados") {
                    haptic(HapticFeedbackConstants.VIRTUAL_KEY)
                    try {
                        context.startActivity(Intent().setClassName(
                            context.packageName, "com.lobito.feature.web.ProtectionManagerActivity"))
                    } catch (e: Exception) { toast("⚠️ No disponible") }
                }
                Fila("🧹 Limpiar Caché") {
                    haptic(HapticFeedbackConstants.CONFIRM)
                    WebView(context).clearCache(true); WebStorage.getInstance().deleteAllData()
                    toast("🧹 Datos purgados")
                }
                Fila("🚀 Exportar Auditoría") {
                    haptic(HapticFeedbackConstants.CONFIRM)
                    try {
                        val clase = Class.forName("com.lobito.feature.chat.LobitoReportExporter")
                        val metodo = clase.getMethod("saveReportToPublicDownloads", Context::class.java)
                        toast(metodo.invoke(null, context) as String, largo = true)
                    } catch (e: Exception) { toast("⚠️ Exportador no disponible") }
                }
                Fila("🗑️ Limpiar Historial", colorTitulo = Color(0xFFFF4444)) {
                    haptic(HapticFeedbackConstants.VIRTUAL_KEY); toast("🗑️ Registros de rendimiento borrados")
                }
            }
        }
    }

    if (dialogoBuscador) {
        val motores = listOf("Google", "DuckDuckGo", "Bing", "Yahoo")
        AlertDialog(onDismissRequest = { dialogoBuscador = false },
            title = { Text("Buscador Predeterminado") },
            text = { Column { motores.forEach { m ->
                Text(m, Modifier.fillMaxWidth().clickable {
                    LobitoPrefs.saveString(context, "search_engine", m, LobitoPrefs.SETTINGS)
                    buscador = m; dialogoBuscador = false
                }.padding(vertical = 12.dp))
            } } },
            confirmButton = {})
    }
    if (dialogoIdioma) {
        val langs = LocaleHelper.SUPPORTED_LANGUAGES
        val actual = LocaleHelper.getLanguage(context)
        AlertDialog(onDismissRequest = { dialogoIdioma = false },
            title = { Text("🌍 Selector de Idioma") },
            text = { Column { langs.forEach { l ->
                Row(Modifier.fillMaxWidth().clickable {
                    LocaleHelper.setLocale(context, l.code); dialogoIdioma = false
                    try {
                        val restart = Intent().setClassName(context.packageName, "${context.packageName}.MainActivity")
                        restart.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                        context.startActivity(restart); onFinish(); Runtime.getRuntime().exit(0)
                    } catch (e: Exception) { onFinish() }
                }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = l.code == actual, onClick = null)
                    Text("${l.flag}  ${l.nativeName}", Modifier.padding(start = 8.dp))
                }
            } } },
            confirmButton = {})
    }
}

@Composable
private fun Fila(titulo: String, subtitulo: String? = null, colorSub: Color = Cian,
                 colorTitulo: Color = Color.Unspecified, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable { onClick() }.padding(12.dp)) {
        Text(titulo, color = if (colorTitulo == Color.Unspecified)
            MaterialTheme.colorScheme.onBackground else colorTitulo)
        if (subtitulo != null) Text(subtitulo, color = colorSub, fontSize = 12.sp)
    }
}

@Composable
private fun FilaSwitch(titulo: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(titulo, Modifier.weight(1f), color = MaterialTheme.colorScheme.onBackground)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
