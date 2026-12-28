package com.lobito.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContracts
import android.provider.MediaStore
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

import com.lobito.feature.chat.AIChatActivity
import com.lobito.feature.chat.VoiceCallActivity
import com.lobito.feature.web.WebViewActivity
import com.lobito.feature.clima.ClimaLauncher
import com.lobito.feature.resolvr.ResolvRActivity
import com.lobito.feature.web.DownloadActivity
import com.lobito.core.ui.SettingsActivity
import com.lobito.feature.web.NewsActivity
import com.lobito.feature.web.TabManagerActivity
import com.lobito.feature.web.ProtectionManagerActivity
import com.lobito.feature.web.BookmarkActivity
import com.lobito.feature.web.HistoryActivity
import com.lobito.app.ui.ModelDownloadActivity

class LobitoHubDialog : BottomSheetDialogFragment() {

    private val galleryLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri ?: return@registerForActivityResult
        (activity as? MainActivity)?.handleGalleryUri(uri)
    }
    // REQUEST_GALLERY_PICK eliminado — usar galleryLauncher.launch()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val view = inflater.inflate(R.layout.dialog_lobito_hub, container, false)

        view.findViewById<View>(R.id.card_lobito_chat)?.setOnClickListener { startActivity(Intent(requireContext(), AIChatActivity::class.java)); dismiss() }
        view.findViewById<View>(R.id.card_voice_call)?.setOnClickListener { startActivity(Intent(requireContext(), VoiceCallActivity::class.java)); dismiss() }
        view.findViewById<View>(R.id.card_analisis_imagen)?.setOnClickListener {
            val act = activity
            if (act != null) {
                try {
                    val m = act.javaClass.getMethod("openCamera")
                    m.invoke(act)
                } catch (e: Exception) {
                    Toast.makeText(requireContext(), "Error al abrir cámara", Toast.LENGTH_SHORT).show()
                }
            }
            dismiss()
        }
        view.findViewById<View>(R.id.card_galeria)?.setOnClickListener {
            try {
                galleryLauncher.launch("image/*")
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error al abrir la galería", Toast.LENGTH_SHORT).show()
            }
            dismiss()
        }

        view.findViewById<View>(R.id.card_fondos_pantalla)?.setOnClickListener {
            startActivity(Intent(requireContext(), WallpaperGalleryActivity::class.java))
            dismiss()
        }

        view.findViewById<View>(R.id.card_clima)?.setOnClickListener { ClimaLauncher.abrirDashboard(requireContext(), null, null); dismiss() }
        view.findViewById<View>(R.id.card_resolvr)?.setOnClickListener { startActivity(Intent(requireContext(), ResolvRActivity::class.java)); dismiss() }
        view.findViewById<View>(R.id.card_descargas)?.setOnClickListener { startActivity(Intent(requireContext(), DownloadActivity::class.java)); dismiss() }
        view.findViewById<View>(R.id.card_ajustes)?.setOnClickListener { startActivity(Intent(requireContext(), SettingsActivity::class.java)); dismiss() }
        view.findViewById<View>(R.id.card_navegador_web)?.setOnClickListener { startActivity(Intent(requireContext(), WebViewActivity::class.java)); dismiss() }
        view.findViewById<View>(R.id.card_noticias)?.setOnClickListener { startActivity(Intent(requireContext(), NewsActivity::class.java)); dismiss() }
        view.findViewById<View>(R.id.card_pestanas)?.setOnClickListener { startActivity(Intent(requireContext(), TabManagerActivity::class.java)); dismiss() }
        view.findViewById<View>(R.id.card_bloqueador)?.setOnClickListener { startActivity(Intent(requireContext(), ProtectionManagerActivity::class.java)); dismiss() }
        view.findViewById<View>(R.id.card_favoritos)?.setOnClickListener { startActivity(Intent(requireContext(), BookmarkActivity::class.java)); dismiss() }
        view.findViewById<View>(R.id.card_historial)?.setOnClickListener { startActivity(Intent(requireContext(), HistoryActivity::class.java)); dismiss() }

        view.findViewById<View>(R.id.card_fantasma)?.setOnClickListener {
            val intent = Intent(requireContext(), WebViewActivity::class.java)
            intent.putExtra("EXTRA_URL", "file:///android_asset/pages/incognito.html")
            intent.putExtra("EXTRA_INCOGNITO", true)
            startActivity(intent)
            dismiss()
        }

        // 🛡️ REEMPLAZO PREMIUM SOBERANO: Apertura de la suite corporativa "Acerca de" versión 2.0.1
        view.findViewById<View>(R.id.card_acerca)?.setOnClickListener { 
            startActivity(Intent(requireContext(), AboutActivity::class.java))
            dismiss() 
        }
        
        
        view.findViewById<View>(R.id.card_ia_local)?.setOnClickListener {
            startActivity(Intent(requireContext(), ModelDownloadActivity::class.java))
            dismiss()
        }

        view.findViewById<View>(R.id.btn_close_hub)?.setOnClickListener { dismiss() }

        return view
    }

    override fun getTheme(): Int = R.style.BottomSheetDialogTheme
}
