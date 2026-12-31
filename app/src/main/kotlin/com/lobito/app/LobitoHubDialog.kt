package com.lobito.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.lobito.core.ui.SettingsActivity
import com.lobito.core.ui.R as CoreR
import com.lobito.core.ui.theme.LobitoTheme
import com.lobito.feature.chat.AIChatActivity
import com.lobito.feature.chat.VoiceCallActivity
import com.lobito.feature.clima.ClimaLauncher
import com.lobito.feature.resolvr.ResolvRActivity
import com.lobito.feature.web.*

private data class HubItem(val icono: Int, val titulo: String, val color: Color, val accion: () -> Unit)

class LobitoHubDialog : BottomSheetDialogFragment() {

    private val galleryLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri ?: return@registerForActivityResult
        (activity as? MainActivity)?.handleGalleryUri(uri)
    }

    private fun ir(clase: Class<*>) { startActivity(Intent(requireContext(), clase)); dismiss() }
    private fun clima() { ClimaLauncher.abrirDashboard(requireContext(), null, null); dismiss() }
    private fun camara() {
        try { activity?.javaClass?.getMethod("openCamera")?.invoke(activity) }
        catch (e: Exception) { Toast.makeText(requireContext(), "Error al abrir cámara", Toast.LENGTH_SHORT).show() }
        dismiss()
    }
    private fun galeria() {
        try { galleryLauncher.launch("image/*") }
        catch (e: Exception) { Toast.makeText(requireContext(), "Error al abrir la galería", Toast.LENGTH_SHORT).show() }
        dismiss()
    }
    private fun fantasma() {
        startActivity(Intent(requireContext(), WebViewActivity::class.java).apply {
            putExtra("EXTRA_URL", "file:///android_asset/pages/incognito.html")
            putExtra("EXTRA_INCOGNITO", true)
        }); dismiss()
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent { LobitoTheme { Contenido() } }
        }

    @Composable
    private fun Contenido() {
        val items = listOf(
        HubItem(CoreR.drawable.ic_ai_chat, "Lobito AI Chat", Color(0xFF3A2A4A)) { ir(AIChatActivity::class.java) },
        HubItem(CoreR.drawable.ic_globe, "Navegador Web", Color(0xFF1A365D)) { ir(WebViewActivity::class.java) },
        HubItem(CoreR.drawable.ic_call, "Llamada de Voz", Color(0xFF1E3A24)) { ir(VoiceCallActivity::class.java) },
        HubItem(CoreR.drawable.ic_camera, "Analizar Imagen", Color(0xFF4A3B2C)) { camara() },
        HubItem(CoreR.drawable.ic_sun, "Clima", Color(0xFF2B4C7E)) { clima() },
        HubItem(CoreR.drawable.ic_news_paper, "Noticias", Color(0xFF9B1C31)) { ir(NewsActivity::class.java) },
        HubItem(CoreR.drawable.ic_gallery, "Análisis de Galería", Color(0xFF1D63B8)) { galeria() },
        HubItem(CoreR.drawable.ic_palette, "Fondos de Pantalla", Color(0xFFB8860B)) { ir(WallpaperGalleryActivity::class.java) },
        HubItem(CoreR.drawable.ic_tabs, "Gestor Pestañas", Color(0xFFD35400)) { ir(TabManagerActivity::class.java) },
        HubItem(CoreR.drawable.ic_download, "Descargas", Color(0xFF0E6655)) { ir(DownloadActivity::class.java) },
        HubItem(CoreR.drawable.ic_shield, "Bloqueador", Color(0xFF27AE60)) { ir(ProtectionManagerActivity::class.java) },
        HubItem(CoreR.drawable.ic_incognito_overlay, "Modo Fantasma", Color(0xFF6C3483)) { fantasma() },
        HubItem(CoreR.drawable.ic_star, "Favoritos", Color(0xFFD4AC0D)) { ir(BookmarkActivity::class.java) },
        HubItem(CoreR.drawable.ic_history, "Historial", Color(0xFF2980B9)) { ir(HistoryActivity::class.java) },
        HubItem(CoreR.drawable.ic_settings, "Ajustes", Color(0xFF922B21)) { ir(SettingsActivity::class.java) },
        HubItem(CoreR.drawable.ic_security, "ResolvR", Color(0xFFA04000)) { ir(ResolvRActivity::class.java) },
        HubItem(CoreR.drawable.ic_check_circle, "Acerca de", Color(0xFF7B241C)) { ir(AboutActivity::class.java) }
        )
        Column(Modifier.fillMaxWidth().background(Color(0xFF121212)).padding(16.dp)) {
            Box(Modifier.size(40.dp, 4.dp).align(Alignment.CenterHorizontally)
                .background(Color(0xFF444444), RoundedCornerShape(2.dp)))
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth().padding(bottom = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Lobito Hub", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("Tu centro de control", color = Color(0xFFAAAAAA), fontSize = 14.sp)
                }
                IconButton(onClick = { dismiss() }) {
                    Icon(painterResource(android.R.drawable.ic_menu_close_clear_cancel), null, tint = Color.White)
                }
            }
            LazyVerticalGrid(GridCells.Fixed(2), Modifier.heightIn(max = 560.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(items) { item ->
                    Surface(Modifier.fillMaxWidth().clickable { item.accion() },
                        shape = RoundedCornerShape(16.dp), color = item.color) {
                        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(painterResource(item.icono), null, Modifier.size(34.dp), tint = Color.White)
                            Spacer(Modifier.height(8.dp))
                            Text(item.titulo, color = Color.White, fontWeight = FontWeight.Bold,
                                fontSize = 15.sp, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
    }

    override fun getTheme(): Int = R.style.BottomSheetDialogTheme
}
